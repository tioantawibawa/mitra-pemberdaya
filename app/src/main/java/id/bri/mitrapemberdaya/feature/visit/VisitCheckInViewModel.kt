package id.bri.mitrapemberdaya.feature.visit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.database.entity.VisitEntity
import id.bri.mitrapemberdaya.core.domain.RefreshDebtorStatusUseCase
import id.bri.mitrapemberdaya.core.location.GeoPoint
import id.bri.mitrapemberdaya.core.location.LocationProvider
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import id.bri.mitrapemberdaya.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class GpsStatus { IDLE, FETCHING, OBTAINED, UNAVAILABLE }

data class VisitUiState(
    val debtorName: String = "",
    val gpsStatus: GpsStatus = GpsStatus.IDLE,
    val geoPoint: GeoPoint? = null,
    val photoPath: String? = null,
    val note: String = "",
    val saving: Boolean = false,
)

@HiltViewModel
class VisitCheckInViewModel @Inject constructor(
    private val repository: MitraRepository,
    private val locationProvider: LocationProvider,
    private val refreshDebtorStatus: RefreshDebtorStatusUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val debtorId: Long = savedStateHandle.get<Long>(Screen.ARG_DEBTOR_ID) ?: 0L
    private var partnerId: Long = 0L

    private val _uiState = MutableStateFlow(VisitUiState())
    val uiState: StateFlow<VisitUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getDebtor(debtorId)?.let { debtor ->
                partnerId = debtor.partnerId
                _uiState.update { it.copy(debtorName = debtor.businessName) }
            }
        }
    }

    fun hasLocationPermission(): Boolean = locationProvider.hasPermission()

    fun fetchLocation() {
        _uiState.update { it.copy(gpsStatus = GpsStatus.FETCHING) }
        viewModelScope.launch {
            val point = locationProvider.getCurrentLocation()
            _uiState.update {
                if (point != null) it.copy(gpsStatus = GpsStatus.OBTAINED, geoPoint = point)
                else it.copy(gpsStatus = GpsStatus.UNAVAILABLE, geoPoint = null)
            }
        }
    }

    fun onLocationDenied() {
        _uiState.update { it.copy(gpsStatus = GpsStatus.UNAVAILABLE, geoPoint = null) }
    }

    fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }

    fun onPhotoCaptured(path: String) = _uiState.update { it.copy(photoPath = path) }

    fun save(onSaved: () -> Unit) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true) }
        viewModelScope.launch {
            val point = _uiState.value.geoPoint
            repository.addVisit(
                VisitEntity(
                    debtorId = debtorId,
                    partnerId = partnerId,
                    visitedAt = System.currentTimeMillis(),
                    lat = point?.lat,
                    lng = point?.lng,
                    photoPath = _uiState.value.photoPath,
                    note = _uiState.value.note.ifBlank { null },
                    verified = false, // GPS adalah bukti lokasi; persetujuan dilakukan supervisor.
                ),
            )
            refreshDebtorStatus(debtorId)
            onSaved()
        }
    }
}
