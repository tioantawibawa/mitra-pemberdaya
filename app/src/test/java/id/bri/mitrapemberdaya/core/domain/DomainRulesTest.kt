package id.bri.mitrapemberdaya.core.domain

import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test aturan bisnis inti (PRD §5): skor graduasi, label, sinyal dini, status.
 * Memenuhi "Definisi Selesai" — logika non-UI teruji.
 */
class DomainRulesTest {

    private val naik = List(3) { BusinessCondition.NAIK }
    private val stabil = List(3) { BusinessCondition.STABIL }

    @Test
    fun `skor maksimal saat semua komponen penuh`() {
        val score = DomainRules.graduationScore(
            completedSteps = 12, totalSteps = 12,
            recentConditions = naik, visitsLast90Days = 3, businessUpdateCount = 3,
        )
        assertEquals(100, score)
    }

    @Test
    fun `skor nol saat tidak ada data`() {
        val score = DomainRules.graduationScore(
            completedSteps = 0, totalSteps = 12,
            recentConditions = emptyList(), visitsLast90Days = 0, businessUpdateCount = 0,
        )
        assertEquals(0, score)
    }

    @Test
    fun `kandidat graduasi Bu Wati bernilai 74`() {
        // 10 langkah, tren stabil, 2 kunjungan 90 hari, 3 update — sesuai seed demo.
        val score = DomainRules.graduationScore(
            completedSteps = 10, totalSteps = 12,
            recentConditions = stabil, visitsLast90Days = 2, businessUpdateCount = 3,
        )
        assertEquals(74, score)
        assertTrue(DomainRules.isReadyForRecommendation(score))
        assertEquals(GraduationLabel.SIAP_DIREKOMENDASIKAN, DomainRules.graduationLabel(score))
    }

    @Test
    fun `rincian komponen skor konsisten dengan total`() {
        val b = DomainRules.scoreBreakdown(
            completedSteps = 10, totalSteps = 12,
            recentConditions = stabil, visitsLast90Days = 2, businessUpdateCount = 3,
        )
        assertEquals(33, b.modulePoints) // 40 * 10/12
        assertEquals(18, b.trendPoints)  // 30 * 0.6
        assertEquals(13, b.visitPoints)  // 20 * 2/3
        assertEquals(10, b.dataPoints)   // 10 * 1.0
        assertEquals(74, b.total)
        assertEquals(b.total, DomainRules.graduationScore(10, 12, stabil, 2, 3))
    }

    @Test
    fun `label mengikuti ambang`() {
        assertEquals(GraduationLabel.PEMBINAAN_AWAL, DomainRules.graduationLabel(20))
        assertEquals(GraduationLabel.BERKEMBANG, DomainRules.graduationLabel(50))
        assertEquals(GraduationLabel.SIAP_DIREKOMENDASIKAN, DomainRules.graduationLabel(70))
    }

    @Test
    fun `sinyal saat omzet turun lebih dari 30 persen`() {
        val signal = DomainRules.hasEarlySignal(
            revenuesNewestFirst = listOf(7_000_000, 11_000_000), // turun 36%
            conditionsNewestFirst = stabil,
            daysSinceLastVisit = 5,
        )
        assertTrue(signal)
    }

    @Test
    fun `sinyal saat kondisi turun dua kali berturut-turut`() {
        val signal = DomainRules.hasEarlySignal(
            revenuesNewestFirst = listOf(9_000_000, 9_000_000),
            conditionsNewestFirst = listOf(
                BusinessCondition.TURUN, BusinessCondition.TURUN, BusinessCondition.STABIL,
            ),
            daysSinceLastVisit = 5,
        )
        assertTrue(signal)
    }

    @Test
    fun `sinyal saat lebih dari 30 hari tanpa kunjungan`() {
        val signal = DomainRules.hasEarlySignal(
            revenuesNewestFirst = listOf(9_000_000, 9_000_000),
            conditionsNewestFirst = stabil,
            daysSinceLastVisit = 31,
        )
        assertTrue(signal)
    }

    @Test
    fun `tidak ada sinyal untuk kondisi sehat`() {
        val signal = DomainRules.hasEarlySignal(
            revenuesNewestFirst = listOf(10_000_000, 9_500_000),
            conditionsNewestFirst = naik,
            daysSinceLastVisit = 5,
        )
        assertFalse(signal)
    }

    @Test
    fun `evaluateSignals melaporkan persen penurunan omzet`() {
        val signals = DomainRules.evaluateSignals(
            revenuesNewestFirst = listOf(7_000_000, 11_000_000), // turun 36%
            conditionsNewestFirst = stabil,
            daysSinceLastVisit = 5,
        )
        assertEquals(36, signals.revenueDropPercent)
        assertNull(signals.daysWithoutVisit)
        assertTrue(signals.any)
    }

    @Test
    fun `evaluateSignals melaporkan hari tanpa kunjungan`() {
        val signals = DomainRules.evaluateSignals(
            revenuesNewestFirst = listOf(9_000_000, 9_000_000),
            conditionsNewestFirst = naik,
            daysSinceLastVisit = 31,
        )
        assertEquals(31, signals.daysWithoutVisit)
        assertNull(signals.revenueDropPercent)
    }

    @Test
    fun `computeIncentive menjumlahkan fee dan success tanpa penalti`() {
        val summary = DomainRules.computeIncentive(
            cappedVerifiedVisits = 9,
            graduatedCount = 1,
            lancarCount = 7,
            cohortSize = 12,
            signalWithoutFollowUp = 0,
        )
        assertEquals(225_000L, summary.feeKunjungan)   // 25.000 × 9
        assertEquals(100_000L, summary.successGraduasi) // 100.000 × 1
        assertEquals(350_000L, summary.successLancar)   // 50.000 × 7
        assertEquals(0L, summary.penalti)
        assertEquals(675_000L, summary.total)
    }

    @Test
    fun `computeIncentive memotong success fee 50 persen saat penalti`() {
        val summary = DomainRules.computeIncentive(
            cappedVerifiedVisits = 4,
            graduatedCount = 0,
            lancarCount = 4,
            cohortSize = 10,
            signalWithoutFollowUp = 2, // 20% > 10%
        )
        assertEquals(100_000L, summary.penalti) // 50% × (0 + 200.000)
        assertEquals(100_000L + 200_000L - 100_000L, summary.total)
    }

    @Test
    fun `status SINYAL saat ada sinyal apapun skornya`() {
        assertEquals(
            StatusDebitur.SINYAL,
            DomainRules.computeStatus(score = 90, daysSinceLastVisit = 5, hasSignal = true),
        )
    }

    @Test
    fun `status PERHATIAN saat skor di bawah 40`() {
        assertEquals(
            StatusDebitur.PERHATIAN,
            DomainRules.computeStatus(score = 30, daysSinceLastVisit = null, hasSignal = false),
        )
    }

    @Test
    fun `status PERHATIAN saat 15 sampai 30 hari tanpa kunjungan`() {
        assertEquals(
            StatusDebitur.PERHATIAN,
            DomainRules.computeStatus(score = 60, daysSinceLastVisit = 20, hasSignal = false),
        )
    }

    @Test
    fun `status SEHAT untuk debitur bugar`() {
        assertEquals(
            StatusDebitur.SEHAT,
            DomainRules.computeStatus(score = 74, daysSinceLastVisit = 8, hasSignal = false),
        )
    }
}
