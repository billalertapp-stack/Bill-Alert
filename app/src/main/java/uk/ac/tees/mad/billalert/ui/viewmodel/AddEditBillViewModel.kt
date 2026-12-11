package uk.ac.tees.mad.billalert.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.gotrue.auth
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uk.ac.tees.mad.billalert.core.SupabaseClientProvider
import uk.ac.tees.mad.billalert.data.model.Bill
import uk.ac.tees.mad.billalert.data.model.BillCategory
import uk.ac.tees.mad.billalert.data.repository.BillRepository
import uk.ac.tees.mad.billalert.notification.NotificationScheduler
import java.util.UUID

data class AddEditUiState(
    val bill: Bill              = Bill(),
    val isLoading: Boolean      = false,
    val isSaved: Boolean        = false,
    val isDeleted: Boolean      = false,
    val errorMessage: String?   = null,
    val showDeleteDialog: Boolean = false
)

class AddEditBillViewModel(
    private val repo: BillRepository = BillRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditUiState())
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    fun loadBill(billId: String?) {
        if (billId == null) return  // create mode – defaults are fine
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val all  = repo.getBills()
                val bill = all.first { it.id == billId }
                _uiState.update { it.copy(bill = bill, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    // Field updaters
    fun onTitleChange(v: String)        = _uiState.update { it.copy(bill = it.bill.copy(title = v)) }
    fun onCategoryChange(v: BillCategory)= _uiState.update { it.copy(bill = it.bill.copy(category = v)) }
    fun onAmountChange(v: String)       = _uiState.update { it.copy(bill = it.bill.copy(amount = v.toDoubleOrNull() ?: 0.0)) }
    fun onDueDateChange(v: String)      = _uiState.update { it.copy(bill = it.bill.copy(dueDate = v)) }
    fun onReminderDaysChange(v: Int)    = _uiState.update { it.copy(bill = it.bill.copy(reminderDays = v)) }

    fun saveBill(context: Context, isEditMode: Boolean) {
        val bill = _uiState.value.bill
        if (bill.title.isBlank() || bill.dueDate.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Title and due date are required") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                if (isEditMode) {
                    repo.updateBill(bill)
                } else {
                    val newBill = bill.copy(
                        id       = UUID.randomUUID().toString(),
                        userId   = SupabaseClientProvider.client.auth.currentUserOrNull()?.id ?: return@launch,
                        category = bill.category,   // explicit — no default fallback
                        isPaid   = false
                    )
                    repo.insertBill(newBill)
                    NotificationScheduler.schedule(context, newBill)
                    _uiState.update { it.copy(bill = newBill) }
                }
                NotificationScheduler.schedule(context, _uiState.value.bill)
                _uiState.update { it.copy(isLoading = false, isSaved = true) }
            } catch (e: Exception) {
                Log.e("Add Bill", e.message.toString())
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    fun requestDelete()   = _uiState.update { it.copy(showDeleteDialog = true) }
    fun dismissDelete()   = _uiState.update { it.copy(showDeleteDialog = false) }

    fun confirmDelete(context: Context) {
        val bill = _uiState.value.bill
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                repo.deleteBill(bill.id)
                NotificationScheduler.cancel(context, bill.id)
                _uiState.update { it.copy(isLoading = false, isDeleted = true, showDeleteDialog = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message, showDeleteDialog = false) }
            }
        }
    }
}