package uk.ac.tees.mad.billalert.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uk.ac.tees.mad.billalert.data.local.LocalBillCache
import uk.ac.tees.mad.billalert.data.model.Bill
import uk.ac.tees.mad.billalert.data.repository.BillRepository

data class HomeUiState(
    val bills: List<Bill>     = emptyList(),
    val isLoading: Boolean    = true,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val repo: BillRepository = BillRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var cache: LocalBillCache? = null

    fun init(context: Context) {
        cache = LocalBillCache(context)
        // Show cached data immediately while network fetches
        viewModelScope.launch {
            cache!!.billsFlow.first().let { cached ->
                if (cached.isNotEmpty()) {
                    _uiState.update { it.copy(bills = cached, isLoading = false) }
                }
            }
        }
        loadBills()
        observeRealTime()
    }

    fun loadBills() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val bills = repo.getBills().sortedBy { it.dueDate }
                _uiState.update { it.copy(bills = bills, isLoading = false) }
                cache?.saveBills(bills)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Showing cached data") }
            }
        }
    }

    fun markPaid(billId: String, isPaid: Boolean) {
        viewModelScope.launch {
            try {
                repo.markPaid(billId, isPaid)
                loadBills()
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    private fun observeRealTime() {
        viewModelScope.launch {
            try {
                repo.billChangesFlow().collect { loadBills() }
            } catch (_: Exception) {}
        }
    }
}