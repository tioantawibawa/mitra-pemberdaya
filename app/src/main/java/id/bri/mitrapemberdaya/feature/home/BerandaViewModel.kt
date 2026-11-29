package id.bri.mitrapemberdaya.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

data class BerandaUiState(
    val partnerName: String = "",
    val region: String = "",
    val debtors: List<DebtorEntity> = emptyList(),
    val lastVisitByDebtor: Map<Long, Long?> = emptyMap(),
    val jumlahBinaan: Int = 0,
    val kunjunganBulanIni: Int = 0,
    val proyeksiInsentif: Long = 0,
    val loading: Boolean = true,
    val pendingSync: Int = 0,
    val followUps: List<id.bri.mitrapemberdaya.core.database.entity.FollowUpEntity> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BerandaViewModel @Inject constructor(
    private val repository: MitraRepository,
    prefs: AppPreferences,
) : ViewModel() {

    private val partnerIdFlow = prefs.loggedInPartnerIdFlow.map { it ?: 1L }

    private val baseState: kotlinx.coroutines.flow.Flow<BerandaUiState> = partnerIdFlow.flatMapLatest { partnerId ->
        val monthStart = startOfMonthMillis()
        val quarter = currentQuarter()
        combine(
            repository.observePartner(partnerId),
            repository.observeDebtors(partnerId),
            repository.observeVisitCountSince(partnerId, monthStart),
            repository.observeIncentives(partnerId, quarter),
            repository.observeLastVisitPerDebtor(),
        ) { partner, debtors, visitCount, incentives, lastVisits ->
            BerandaUiState(
                partnerName = partner?.name ?: "",
                region = partner?.region ?: "",
                debtors = debtors,
                lastVisitByDebtor = lastVisits.associate { it.debtorId to it.lastVisitAt },
                jumlahBinaan = debtors.size,
                kunjunganBulanIni = visitCount,
                proyeksiInsentif = incentives.sumOf { it.amount },
                loading = false,
            )
        }
    }
    val uiState: StateFlow<BerandaUiState> = combine(baseState, partnerIdFlow.flatMapLatest { repository.observeFollowUps(it) },
        repository.observePendingSyncCount()) { base, plans, pending ->
        base.copy(followUps = plans, pendingSync = pending)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BerandaUiState())

    private fun startOfMonthMillis(): Long = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta")).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun currentQuarter(): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta"))
        val year = cal.get(Calendar.YEAR)
        val q = cal.get(Calendar.MONTH) / 3 + 1
        return "$year-Q$q"
    }
}
