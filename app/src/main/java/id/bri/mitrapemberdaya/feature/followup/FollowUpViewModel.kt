package id.bri.mitrapemberdaya.feature.followup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.database.entity.FollowUpEntity
import id.bri.mitrapemberdaya.core.domain.DomainRules
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import id.bri.mitrapemberdaya.navigation.Screen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FollowUpUiState(val item: FollowUpEntity? = null, val busy: Boolean = false, val error: String? = null)

@HiltViewModel
class FollowUpViewModel @Inject constructor(
    private val repository: MitraRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val debtorId = savedStateHandle.get<Long>(Screen.ARG_DEBTOR_ID) ?: 0L
    private val busy = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    val state = combine(repository.observeFollowUp(debtorId), busy, error) { item, saving, failure ->
        FollowUpUiState(item, saving, failure)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FollowUpUiState())

    fun save(action: String, dueInDays: Int, outcome: String, completed: Boolean) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                val dueAt = if (dueInDays == 0) state.value.item?.dueAt ?: (System.currentTimeMillis()+DomainRules.DAY_MS)
                    else System.currentTimeMillis()+dueInDays*DomainRules.DAY_MS
                repository.saveFollowUp(debtorId, action, dueAt, outcome, completed)
                error.value = null
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                error.value = if (e is IllegalArgumentException) e.message else "Belum tersimpan. Silakan coba lagi."
            } finally { busy.value = false }
        }
    }
}
