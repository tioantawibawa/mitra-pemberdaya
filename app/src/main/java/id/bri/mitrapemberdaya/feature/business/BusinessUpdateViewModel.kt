package id.bri.mitrapemberdaya.feature.business

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import id.bri.mitrapemberdaya.core.domain.RefreshDebtorStatusUseCase
import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import id.bri.mitrapemberdaya.core.ui.periodeBulanIni
import id.bri.mitrapemberdaya.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BusinessFormState(
    val debtorName: String = "",
    val periodMonth: String = periodeBulanIni(),
    val revenue: String = "",
    val cost: String = "",
    val employees: String = "1",
    val condition: BusinessCondition = BusinessCondition.STABIL,
    val note: String = "",
    val saving: Boolean = false,
) {
    val revenueValid: Boolean get() = (revenue.toLongOrNull() ?: 0L) > 0L
    val costValid: Boolean get() = (cost.toLongOrNull() ?: 0L) > 0L
    val canSave: Boolean get() = revenueValid && costValid && !saving
}

@HiltViewModel
class BusinessUpdateViewModel @Inject constructor(
    private val repository: MitraRepository,
    private val refreshDebtorStatus: RefreshDebtorStatusUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val debtorId: Long = savedStateHandle.get<Long>(Screen.ARG_DEBTOR_ID) ?: 0L

    private val _state = MutableStateFlow(BusinessFormState())
    val state: StateFlow<BusinessFormState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getDebtor(debtorId)?.let { debtor ->
                _state.update { it.copy(debtorName = debtor.businessName) }
            }
        }
    }

    fun onRevenueChange(v: String) = _state.update { it.copy(revenue = v.filter(Char::isDigit)) }
    fun onCostChange(v: String) = _state.update { it.copy(cost = v.filter(Char::isDigit)) }
    fun onEmployeesChange(v: String) = _state.update { it.copy(employees = v.filter(Char::isDigit)) }
    fun onConditionChange(c: BusinessCondition) = _state.update { it.copy(condition = c) }
    fun onNoteChange(v: String) = _state.update { it.copy(note = v) }

    fun save(onSaved: () -> Unit) {
        val s = _state.value
        if (!s.canSave) return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            repository.addBusinessUpdate(
                BusinessUpdateEntity(
                    debtorId = debtorId,
                    periodMonth = s.periodMonth,
                    revenue = s.revenue.toLong(),
                    cost = s.cost.toLong(),
                    employees = s.employees.toIntOrNull() ?: 0,
                    condition = s.condition,
                    note = s.note.ifBlank { null },
                ),
            )
            refreshDebtorStatus(debtorId)
            onSaved()
        }
    }
}
