package id.bri.mitrapemberdaya.feature.incentive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.domain.PilotRules
import id.bri.mitrapemberdaya.core.domain.DomainRules
import id.bri.mitrapemberdaya.core.domain.IncentiveSummary
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import id.bri.mitrapemberdaya.core.ui.formatYearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

data class IncentiveUiState(
    val quarterLabel: String = "",
    val verifiedVisitBasis: Int = 0,
    val graduatedCount: Int = 0,
    val lancarCount: Int = 0,
    val summary: IncentiveSummary = IncentiveSummary(0, 0, 0, 0),
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class IncentiveViewModel @Inject constructor(
    private val repository: MitraRepository,
    prefs: AppPreferences,
) : ViewModel() {

    private val partnerIdFlow = prefs.loggedInPartnerIdFlow.map { it ?: 1L }

    val uiState: StateFlow<IncentiveUiState> = partnerIdFlow.flatMapLatest { partnerId ->
        val quarterStart = startOfQuarterMillis()
        combine(
            repository.observeDebtors(partnerId),
            repository.observeVisitsByPartner(partnerId),
            repository.observeLastVisitPerDebtor(),
            repository.observeFollowUps(partnerId),
        ) { debtors, visits, lastVisits, plans ->
            val now = System.currentTimeMillis()
            val lastVisitByDebtor = lastVisits.associate { it.debtorId to it.lastVisitAt }

            // Fee dasar: kunjungan terverifikasi kuartal berjalan, dibatasi 2/debitur/bulan.
            val cappedVisits = visits
                .filter { it.verified && it.visitedAt >= quarterStart && it.visitedAt <= now }
                .groupBy { it.debtorId to formatYearMonth(it.visitedAt) }
                .values
                .sumOf { minOf(it.size, DomainRules.MAX_VISIT_PER_DEBTOR_PER_MONTH) }

            val quarterEnd = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta")).apply { timeInMillis = quarterStart; add(Calendar.MONTH, 3) }.timeInMillis
            val graduated = debtors.count { PilotRules.graduationEligible(it.graduationStage, it.graduatedAt, quarterStart, quarterEnd) }
            val lancar = debtors.count { it.paymentConfirmedPeriod == currentQuarterLabel() }
            val planByDebtor = plans.associateBy { it.debtorId }
            val signalWithoutFollowUp = debtors.count { debtor ->
                debtor.status == StatusDebitur.SINYAL && planByDebtor[debtor.id]?.completedAt == null
            }

            val summary = DomainRules.computeIncentive(
                cappedVerifiedVisits = cappedVisits,
                graduatedCount = graduated,
                lancarCount = lancar,
                cohortSize = debtors.size,
                signalWithoutFollowUp = signalWithoutFollowUp,
            )

            IncentiveUiState(
                quarterLabel = currentQuarterLabel(),
                verifiedVisitBasis = cappedVisits,
                graduatedCount = graduated,
                lancarCount = lancar,
                summary = summary,
                loading = false,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IncentiveUiState())

    private fun startOfQuarterMillis(): Long = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta")).apply {
        val firstMonthOfQuarter = (get(Calendar.MONTH) / 3) * 3
        set(Calendar.MONTH, firstMonthOfQuarter)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun currentQuarterLabel(): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta"))
        val q = cal.get(Calendar.MONTH) / 3 + 1
        return "${cal.get(Calendar.YEAR)}-Q$q"
    }
}
