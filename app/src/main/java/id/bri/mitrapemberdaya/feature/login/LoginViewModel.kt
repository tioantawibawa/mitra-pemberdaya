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

data class LoginUiState(
    val partners: List<PartnerEntity> = emptyList(),
    val selectedPartnerId: Long? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: MitraRepository,
    private val prefs: AppPreferences,
) : ViewModel() {

    private val selectedId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<LoginUiState> = kotlinx.coroutines.flow.combine(
        repository.observePartners(),
        selectedId,
    ) { partners, selected ->
        LoginUiState(
            partners = partners,
            selectedPartnerId = selected ?: partners.firstOrNull()?.id,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoginUiState())

    fun selectPartner(id: Long) {
        selectedId.value = id
    }

    fun login(onDone: () -> Unit) {
        val id = uiState.value.selectedPartnerId ?: return
        viewModelScope.launch {
            prefs.setLoggedInPartnerId(id)
            onDone()
        }
    }
}
