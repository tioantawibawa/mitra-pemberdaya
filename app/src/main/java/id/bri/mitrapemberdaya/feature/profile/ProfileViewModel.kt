package id.bri.mitrapemberdaya.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.database.entity.PartnerEntity
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import id.bri.mitrapemberdaya.core.repository.SyncSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val partner: PartnerEntity? = null,
    val pendingSync: Int = 0,
    val syncing: Boolean = false,
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: MitraRepository,
    prefs: AppPreferences,
    private val auth: id.bri.mitrapemberdaya.core.repository.AuthRepository,
) : ViewModel() {

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            auth.logout()
            onDone()
        }
    }

    private val partnerIdFlow = prefs.loggedInPartnerIdFlow.map { it ?: 1L }

    val uiState: StateFlow<ProfileUiState> = partnerIdFlow.flatMapLatest { partnerId ->
        combine(
            repository.observePartner(partnerId),
            repository.observePendingSyncCount(),
        ) { partner, pending ->
            ProfileUiState(partner = partner, pendingSync = pending, loading = false)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun sync(onDone: (SyncSummary) -> Unit) {
        viewModelScope.launch {
            val summary = repository.syncLocalRecords()
            onDone(summary)
        }
    }
}
