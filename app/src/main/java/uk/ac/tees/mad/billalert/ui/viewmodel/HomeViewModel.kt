package uk.ac.tees.mad.billalert.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uk.ac.tees.mad.billalert.data.model.Bill
import uk.ac.tees.mad.billalert.data.repository.BillRepository

data class HomeUiState(
    val bills: List<Bill>   = emptyList(),
    val isLoading: Boolean  = true,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val repo: BillRepository = BillRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadBills()
        observeRealTime()
    }

    fun loadBills() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val bills = repo.getBills()
                    .sortedBy { it.dueDate }
                _uiState.update { it.copy(bills = bills, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }
            }
        }
    }

    fun markPaid(billId: String, isPaid: Boolean) {
        viewModelScope.launch {
            try {
                repo.markPaid(billId, isPaid)
                loadBills() // refresh
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }

    private fun observeRealTime() {
        viewModelScope.launch {
            try {
                repo.billChangesFlow().collect { loadBills() }
            } catch (_: Exception) { /* silently ignore realtime errors offline */ }
        }
    }
}