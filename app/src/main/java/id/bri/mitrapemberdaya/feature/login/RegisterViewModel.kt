package id.bri.mitrapemberdaya.feature.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val region: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val loading: Boolean = false,
    val error: String? = null,
)

/** Validasi lokal (selaras dengan server/src/validate.js). Null = valid. */
object RegisterValidator {
    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")

    fun validate(s: RegisterUiState): String? = when {
        s.name.trim().length < 3 -> "Nama minimal 3 karakter."
        !EMAIL.matches(s.email.trim()) -> "Format email tidak valid."
        s.password.length < 8 -> "Kata sandi minimal 8 karakter."
        s.password != s.confirmPassword -> "Konfirmasi kata sandi tidak sama."
        else -> null
    }
}

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState

    fun update(block: RegisterUiState.() -> RegisterUiState) =
        _uiState.update { it.block().copy(error = null) }

    fun register(onDone: () -> Unit) {
        val s = _uiState.value
        if (s.loading) return
        RegisterValidator.validate(s)?.let { msg ->
            _uiState.update { it.copy(error = msg) }
            return
        }
        _uiState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            auth.register(s.name, s.email, s.password, s.phone, s.region)
                .onSuccess { onDone() }
                .onFailure { e -> _uiState.update { it.copy(loading = false, error = e.message) } }
        }
    }
}
