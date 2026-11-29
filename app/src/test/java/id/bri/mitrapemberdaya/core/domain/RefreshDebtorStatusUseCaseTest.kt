package id.bri.mitrapemberdaya.core.domain

import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit test bagian murni [RefreshDebtorStatusUseCase.computeDerived] — agregasi status & skor
 * dari data debitur (tanpa DB). Melengkapi [DomainRulesTest].
 */
class RefreshDebtorStatusUseCaseTest {

    private val now = 1_700_000_000_000L
    private fun daysAgo(d: Int) = now - d * DomainRules.DAY_MS

    @Test
    fun `kandidat graduasi menghasilkan skor 74 dan status SEHAT`() {
        val derived = RefreshDebtorStatusUseCase.computeDerived(
            completedSteps = 10,
            totalSteps = 12,
            updatesNewestFirst = listOf(
                10_000_000L to BusinessCondition.STABIL,
                9_500_000L to BusinessCondition.STABIL,
                9_000_000L to BusinessCondition.STABIL,
            ),
            visitTimestamps = listOf(daysAgo(8), daysAgo(40)),
            now = now,
        )
        assertEquals(74, derived.score)
        assertEquals(StatusDebitur.SEHAT, derived.status)
    }

    @Test
    fun `omzet turun lebih 30 persen memicu status SINYAL`() {
        val derived = RefreshDebtorStatusUseCase.computeDerived(
            completedSteps = 5,
            totalSteps = 12,
            updatesNewestFirst = listOf(
                7_000_000L to BusinessCondition.TURUN,   // turun 36% dari 11jt
                11_000_000L to BusinessCondition.STABIL,
                12_000_000L to BusinessCondition.STABIL,
            ),
            visitTimestamps = listOf(daysAgo(5)),
            now = now,
        )
        assertEquals(StatusDebitur.SINYAL, derived.status)
    }

    @Test
    fun `tanpa kunjungan skor nol dan sinyal perlu pendampingan`() {
        val derived = RefreshDebtorStatusUseCase.computeDerived(
            completedSteps = 0,
            totalSteps = 12,
            updatesNewestFirst = emptyList(),
            visitTimestamps = emptyList(),
            now = now,
        )
        assertEquals(0, derived.score)
        assertEquals(StatusDebitur.SINYAL, derived.status)
    }
}
