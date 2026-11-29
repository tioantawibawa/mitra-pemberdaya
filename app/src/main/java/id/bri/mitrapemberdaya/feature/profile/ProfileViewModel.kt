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
    val suspendedPending: Int = 0,
    val syncing: Boolean = false,
    val loading: Boolean = true,
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: MitraRepository,
    prefs: AppPreferences,
) : ViewModel() {

    private val syncing = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val error = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val partnerIdFlow = prefs.loggedInPartnerIdFlow.map { it ?: 1L }

    val uiState: StateFlow<ProfileUiState> = partnerIdFlow.flatMapLatest { partnerId ->
        combine(
            repository.observePartner(partnerId),
            repository.observePendingSyncCount(),
            syncing,
            error,
            repository.observeSuspendedPendingCount(),
        ) { partner, pending, busy, failure, suspended ->
            ProfileUiState(partner = partner, pendingSync = pending, syncing = busy, error = failure, suspendedPending = suspended, loading = false)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun sync(onDone: (SyncSummary) -> Unit) {
        if (syncing.value) return
        syncing.value = true
        error.value = null
        viewModelScope.launch {
            try { onDone(repository.syncLocalRecords()) }
            catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                error.value = if (e is IllegalStateException) e.message else "Belum terkirim. Periksa koneksi atau masuk kembali; catatan tetap tersimpan."
            } finally { syncing.value = false }
        }
    }
}
