package id.bri.mitrapemberdaya.feature.supervisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.bri.mitrapemberdaya.core.domain.DomainRules
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class LeaderRow(
    val partnerId: Long,
    val name: String,
    val region: String,
    val binaan: Int,
    val lancarPct: Double,
    val graduasi: Int,
    val outcomePerFee: Double,
)

data class LeaderboardUiState(
    val rows: List<LeaderRow> = emptyList(),
    val loading: Boolean = true,
)

private fun currentQuarter(): String {
    val c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Jakarta"))
    return "${c.get(java.util.Calendar.YEAR)}-Q${c.get(java.util.Calendar.MONTH) / 3 + 1}"
}

@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    repository: MitraRepository,
) : ViewModel() {

    val uiState: StateFlow<LeaderboardUiState> = combine(
        repository.observePartners(),
        repository.observeAllDebtors(),
    ) { partners, allDebtors ->
        val byPartner = allDebtors.groupBy { it.partnerId }
        val rows = partners.map { partner ->
            val debtors = byPartner[partner.id].orEmpty()
            val binaan = debtors.size
            val lancar = debtors.count { it.paymentConfirmedPeriod == currentQuarter() }
            val graduasi = debtors.count { it.graduationStage == "GRADUATED" }
            // Outcome per rupiah fee (mock): nilai outcome / fee proxy (binaan × fee lancar).
            val outcomeValue = DomainRules.SUCCESS_GRADUASI * graduasi + DomainRules.SUCCESS_LANCAR * lancar
            val feeProxy = maxOf(1, binaan) * DomainRules.SUCCESS_LANCAR
            LeaderRow(
                partnerId = partner.id,
                name = partner.name,
                region = partner.region,
                binaan = binaan,
                lancarPct = if (binaan > 0) lancar.toDouble() / binaan else 0.0,
                graduasi = graduasi,
                outcomePerFee = outcomeValue.toDouble() / feeProxy,
            )
        }.sortedWith(
            compareByDescending<LeaderRow> { it.outcomePerFee }.thenByDescending { it.lancarPct },
        )
        LeaderboardUiState(rows = rows, loading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LeaderboardUiState())
}
