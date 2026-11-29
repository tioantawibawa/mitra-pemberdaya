package id.bri.mitrapemberdaya.feature.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.network.PilotSync
import id.bri.mitrapemberdaya.core.network.SecureSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import javax.inject.Inject

data class LoginUiState(
    val registering: Boolean = false, val name: String = "", val email: String = "",
    val password: String = "", val confirmation: String = "", val busy: Boolean = false,
    val error: String? = null, val message: String? = null,
    val serverConfigured: Boolean = false, val canWorkOffline: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val sync: PilotSync, private val session: SecureSession, private val prefs: AppPreferences,
) : ViewModel() {
    private val state = MutableStateFlow(LoginUiState(serverConfigured = sync.configured,
        canWorkOffline = session.account != null && session.token() != null))
    val uiState = state.asStateFlow()

    fun mode(registering: Boolean) {
        if (!state.value.busy) state.value = state.value.copy(registering = registering,
            password = "", confirmation = "", error = null, message = null)
    }
    fun name(value: String) { state.value = state.value.copy(name = value, error = null) }
    fun email(value: String) { state.value = state.value.copy(email = value, error = null) }
    fun password(value: String) { state.value = state.value.copy(password = value, error = null) }
    fun confirmation(value: String) { state.value = state.value.copy(confirmation = value, error = null) }
    fun offline(onDone: () -> Unit) {
        if (state.value.busy) return
        viewModelScope.launch { if (prefs.getLoggedInPartnerId() != null && session.token() != null) onDone() }
    }
    fun submit(onDone: () -> Unit) {
        val input = state.value
        if (input.busy) return
        val error = when {
            !sync.configured -> "Layanan akun belum terhubung. Hubungi pengelola aplikasi."
            !android.util.Patterns.EMAIL_ADDRESS.matcher(input.email.trim()).matches() -> "Masukkan alamat email yang valid."
            input.password.isEmpty() -> "Masukkan password Anda."
            input.registering && input.name.trim().length !in 2..100 -> "Nama harus terdiri dari 2–100 karakter."
            input.registering && input.password.length !in 12..1024 -> "Password minimal 12 karakter."
            input.registering && input.password != input.confirmation -> "Konfirmasi password belum sama."
            else -> null
        }
        if (error != null) { state.value = input.copy(error = error); return }
        state.value = input.copy(busy = true, error = null, message = null)
        viewModelScope.launch {
            try {
                if (input.registering) {
                    sync.register(input.name, input.email, input.password)
                    state.value = state.value.copy(registering = false, password = "", confirmation = "", busy = false,
                        message = "Akun berhasil dibuat. Silakan masuk dengan email dan password Anda.")
                } else {
                    sync.login(input.email, input.password)
                    state.value = state.value.copy(password = "", busy = false)
                    onDone()
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val message = when {
                    e is IllegalStateException -> e.message
                    e is HttpException && e.code() == 401 -> "Email atau password salah."
                    e is HttpException && e.code() == 409 -> "Akun tidak dapat didaftarkan. Jika sudah memiliki akun, pilih Masuk."
                    e is HttpException && e.code() == 429 -> "Terlalu banyak percobaan. Coba lagi dalam 15 menit."
                    e is HttpException && e.code() == 503 -> "Layanan akun belum tersedia. Hubungi pengelola."
                    else -> "Belum dapat terhubung. Periksa koneksi Anda, lalu coba lagi."
                }
                state.value = state.value.copy(busy = false, error = message)
            }
        }
    }
}
