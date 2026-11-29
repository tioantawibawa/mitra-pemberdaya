package id.bri.mitrapemberdaya.feature.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.database.entity.PartnerEntity
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemoteLoginState(val email: String = "", val password: String = "", val busy: Boolean = false, val error: String? = null)

data class LoginUiState(
    val partners: List<PartnerEntity> = emptyList(),
    val selectedPartnerId: Long? = null,
    val remote: RemoteLoginState = RemoteLoginState(),
    val serverConfigured: Boolean = false,
    val canWorkOffline: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val sync: id.bri.mitrapemberdaya.core.network.PilotSync,
    private val session: id.bri.mitrapemberdaya.core.network.SecureSession,
    private val repository: MitraRepository,
    private val prefs: AppPreferences,
) : ViewModel() {

    private val remote = MutableStateFlow(RemoteLoginState())
    private val selectedId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<LoginUiState> = kotlinx.coroutines.flow.combine(
        repository.observePartners(),
        selectedId,
        remote,
    ) { partners, selected, remoteState ->
        LoginUiState(
            partners = partners,
            remote = remoteState,
            serverConfigured = sync.configured,
            canWorkOffline = session.account != null && session.token() != null,
            selectedPartnerId = selected ?: partners.firstOrNull()?.id,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoginUiState())

    fun email(value: String) { remote.value = remote.value.copy(email = value, error = null) }
    fun password(value: String) { remote.value = remote.value.copy(password = value, error = null) }
    fun offline(onDone: () -> Unit) {
        viewModelScope.launch { if (prefs.getLoggedInPartnerId() != null && session.token() != null) onDone() }
    }

    fun selectPartner(id: Long) {
        selectedId.value = id
    }

    fun login(onDone: () -> Unit) {
        if (sync.configured) {
            if (remote.value.busy) return
            remote.value = remote.value.copy(busy = true, error = null)
            viewModelScope.launch {
                try {
                    sync.login(remote.value.email, remote.value.password)
                    remote.value = remote.value.copy(password = "", busy = false)
                    onDone()
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    remote.value = remote.value.copy(busy = false, error = if (e is IllegalStateException) e.message else
                        "Tidak dapat masuk. Periksa koneksi serta email dan password Anda.")
                }
            }
            return
        }
        val id = uiState.value.selectedPartnerId ?: return
        viewModelScope.launch {
            prefs.setLoggedInPartnerId(id)
            onDone()
        }
    }
}
