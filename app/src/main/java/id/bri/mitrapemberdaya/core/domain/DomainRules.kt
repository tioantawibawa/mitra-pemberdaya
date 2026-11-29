package id.bri.mitrapemberdaya.core.domain

import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.StatusDebitur

/**
 * Aturan bisnis inti (skor graduasi, status, sinyal, fee) — replika lokal dari PRD §5.
 * Murni Kotlin tanpa dependensi Android agar mudah diunit-test & dikutip saat presentasi.
 * Di production perhitungan ini dilakukan server (docs/04-api-spec.md).
 */
object DomainRules {

    // ---- Bobot skor kesiapan graduasi (0–100) ----
    const val WEIGHT_MODULE = 40.0
    const val WEIGHT_TREND = 30.0
    const val WEIGHT_VISIT = 20.0
    const val WEIGHT_DATA = 10.0

    // Skor tren per kondisi usaha
    const val TREND_NAIK = 1.0
    const val TREND_STABIL = 0.6
    const val TREND_TURUN = 0.0

    const val VISIT_TARGET_90D = 3     // min(1, kunjungan_90_hari / 3)
    const val DATA_TARGET = 3          // min(1, jumlah_update_usaha / 3)
    const val RECENT_TREND_WINDOW = 3  // rata-rata 3 update terakhir

    // ---- Ambang label ----
    const val LABEL_SIAP_MIN = 70
    const val LABEL_BERKEMBANG_MIN = 40

    // ---- Rule sinyal & status (F8 / PRD §5) ----
    const val REVENUE_DROP_THRESHOLD = 0.30    // omzet turun ≥30%
    const val SIGNAL_NO_VISIT_DAYS = 30        // tidak dikunjungi >30 hari
    const val ATTENTION_NO_VISIT_MIN_DAYS = 15 // 15–30 hari → PERHATIAN
    const val DAY_MS = 24L * 60 * 60 * 1000

    // ---- Fee insentif (rupiah, mock) ----
    const val FEE_KUNJUNGAN = 25_000L
    const val MAX_VISIT_PER_DEBTOR_PER_MONTH = 2
    const val SUCCESS_GRADUASI = 100_000L
    const val SUCCESS_LANCAR = 50_000L
    const val PENALTY_SIGNAL_RATIO = 0.10      // >10% kohort SINYAL tanpa tindak lanjut
    const val PENALTY_FACTOR = 0.50            // success fee dipotong 50%

    fun trendScore(condition: BusinessCondition): Double = when (condition) {
        BusinessCondition.NAIK -> TREND_NAIK
        BusinessCondition.STABIL -> TREND_STABIL
        BusinessCondition.TURUN -> TREND_TURUN
    }

    /**
     * Skor kesiapan graduasi 0–100 (PRD §5).
     * @param completedSteps langkah modul yang selesai
     * @param totalSteps total langkah modul
     * @param recentConditions kondisi usaha, terbaru dulu (dipakai 3 teratas)
     * @param visitsLast90Days jumlah kunjungan 90 hari terakhir
     * @param businessUpdateCount jumlah update usaha tercatat
     */
    /** Rincian 4 komponen skor (rasio 0–1 masing-masing) — untuk kartu breakdown (docs/05 S3). */
    fun scoreBreakdown(
        completedSteps: Int,
        totalSteps: Int,
        recentConditions: List<BusinessCondition>,
        visitsLast90Days: Int,
        businessUpdateCount: Int,
    ): ScoreBreakdown {
        val moduleRatio = if (totalSteps > 0) completedSteps.toDouble() / totalSteps else 0.0
        val trend = recentConditions.take(RECENT_TREND_WINDOW)
            .map { trendScore(it) }
            .let { if (it.isEmpty()) 0.0 else it.average() }
        val visit = minOf(1.0, visitsLast90Days.toDouble() / VISIT_TARGET_90D)
        val data = minOf(1.0, businessUpdateCount.toDouble() / DATA_TARGET)
        return ScoreBreakdown(
            moduleRatio = moduleRatio,
            trendRatio = trend,
            visitRatio = visit,
            dataRatio = data,
        )
    }

    fun graduationScore(
        completedSteps: Int,
        totalSteps: Int,
        recentConditions: List<BusinessCondition>,
        visitsLast90Days: Int,
        businessUpdateCount: Int,
    ): Int = scoreBreakdown(
        completedSteps, totalSteps, recentConditions, visitsLast90Days, businessUpdateCount,
    ).total

    fun graduationLabel(score: Int): GraduationLabel = when {
        score >= LABEL_SIAP_MIN -> GraduationLabel.SIAP_DIREKOMENDASIKAN
        score >= LABEL_BERKEMBANG_MIN -> GraduationLabel.BERKEMBANG
        else -> GraduationLabel.PEMBINAAN_AWAL
    }

    fun isReadyForRecommendation(score: Int): Boolean = score >= LABEL_SIAP_MIN

    /** Rasio penurunan omzet dibanding update sebelumnya (0.0 jika tidak turun). */
    fun revenueDropRatio(previousRevenue: Long, currentRevenue: Long): Double {
        if (previousRevenue <= 0) return 0.0
        val drop = (previousRevenue - currentRevenue).toDouble() / previousRevenue
        return if (drop > 0) drop else 0.0
    }

    /** True jika 2 kondisi terbaru berturut-turut TURUN. [conditions] terbaru dulu. */
    fun hasConsecutiveDecline(conditions: List<BusinessCondition>): Boolean =
        conditions.size >= 2 &&
            conditions[0] == BusinessCondition.TURUN &&
            conditions[1] == BusinessCondition.TURUN

    fun daysSince(lastVisitAt: Long?, now: Long): Long? =
        lastVisitAt?.let { (now - it) / DAY_MS }

    /**
     * Rincian sinyal dini (F8): omzet turun ≥30%, >30 hari tanpa kunjungan,
     * atau kondisi "turun" 2x berturut-turut. [revenuesNewestFirst] & [conditionsNewestFirst].
     */
    fun evaluateSignals(
        revenuesNewestFirst: List<Long>,
        conditionsNewestFirst: List<BusinessCondition>,
        daysSinceLastVisit: Long?,
    ): EarlySignals {
        val dropRatio = if (revenuesNewestFirst.size >= 2) {
            revenueDropRatio(revenuesNewestFirst[1], revenuesNewestFirst[0])
        } else {
            0.0
        }
        val revenueDropPercent = if (dropRatio >= REVENUE_DROP_THRESHOLD) {
            Math.round(dropRatio * 100).toInt()
        } else {
            null
        }
        val daysWithoutVisit = if (daysSinceLastVisit != null && daysSinceLastVisit > SIGNAL_NO_VISIT_DAYS) {
            daysSinceLastVisit.toInt()
        } else {
            null
        }
        return EarlySignals(
            revenueDropPercent = revenueDropPercent,
            daysWithoutVisit = daysWithoutVisit,
            decliningTwice = hasConsecutiveDecline(conditionsNewestFirst),
            neverVisited = daysSinceLastVisit == null,
        )
    }

    fun hasEarlySignal(
        revenuesNewestFirst: List<Long>,
        conditionsNewestFirst: List<BusinessCondition>,
        daysSinceLastVisit: Long?,
    ): Boolean = evaluateSignals(revenuesNewestFirst, conditionsNewestFirst, daysSinceLastVisit).any

    /**
     * Estimasi insentif kuartal (mock, PRD §5). [cappedVerifiedVisits] sudah dibatasi 2/debitur/bulan;
     * [signalWithoutFollowUp] = debitur SINYAL tanpa kunjungan tindak lanjut.
     */
    fun computeIncentive(
        cappedVerifiedVisits: Int,
        graduatedCount: Int,
        lancarCount: Int,
        cohortSize: Int,
        signalWithoutFollowUp: Int,
    ): IncentiveSummary {
        val feeKunjungan = FEE_KUNJUNGAN * cappedVerifiedVisits
        val successGraduasi = SUCCESS_GRADUASI * graduatedCount
        val successLancar = SUCCESS_LANCAR * lancarCount
        val successGross = successGraduasi + successLancar
        val penalti = if (cohortSize > 0 &&
            signalWithoutFollowUp.toDouble() / cohortSize > PENALTY_SIGNAL_RATIO
        ) {
            (successGross * PENALTY_FACTOR).toLong()
        } else {
            0L
        }
        return IncentiveSummary(
            feeKunjungan = feeKunjungan,
            successGraduasi = successGraduasi,
            successLancar = successLancar,
            penalti = penalti,
        )
    }

    /** Status debitur (PRD §5): SINYAL > PERHATIAN > SEHAT. */
    fun computeStatus(score: Int, daysSinceLastVisit: Long?, hasSignal: Boolean): StatusDebitur = when {
        hasSignal -> StatusDebitur.SINYAL
        score < LABEL_BERKEMBANG_MIN ||
            (daysSinceLastVisit != null &&
                daysSinceLastVisit in ATTENTION_NO_VISIT_MIN_DAYS.toLong()..SIGNAL_NO_VISIT_DAYS.toLong()
                ) -> StatusDebitur.PERHATIAN
        else -> StatusDebitur.SEHAT
    }
}

/** Label kesiapan graduasi untuk ditampilkan di UI (docs/05 S3). */
enum class GraduationLabel(val display: String) {
    PEMBINAAN_AWAL("Pembinaan Awal"),
    BERKEMBANG("Berkembang"),
    SIAP_DIREKOMENDASIKAN("Siap Direkomendasikan"),
}

/**
 * Rincian skor graduasi per komponen. [total] = jumlah berbobot (0–100),
 * dan tiap `*Points` = kontribusi poin komponen (untuk bar mini di UI).
 */
data class ScoreBreakdown(
    val moduleRatio: Double,
    val trendRatio: Double,
    val visitRatio: Double,
    val dataRatio: Double,
) {
    val modulePoints: Int get() = (DomainRules.WEIGHT_MODULE * moduleRatio).toInt()
    val trendPoints: Int get() = (DomainRules.WEIGHT_TREND * trendRatio).toInt()
    val visitPoints: Int get() = (DomainRules.WEIGHT_VISIT * visitRatio).toInt()
    val dataPoints: Int get() = (DomainRules.WEIGHT_DATA * dataRatio).toInt()

    val total: Int get() = (
        DomainRules.WEIGHT_MODULE * moduleRatio +
            DomainRules.WEIGHT_TREND * trendRatio +
            DomainRules.WEIGHT_VISIT * visitRatio +
            DomainRules.WEIGHT_DATA * dataRatio
        ).toInt().coerceIn(0, 100)
}

/** Rincian sinyal dini yang memicu (F8). Semua null/false = tidak ada sinyal. */
data class EarlySignals(
    val revenueDropPercent: Int?,
    val daysWithoutVisit: Int?,
    val decliningTwice: Boolean,
    val neverVisited: Boolean = false,
) {
    val any: Boolean get() = revenueDropPercent != null || daysWithoutVisit != null || decliningTwice || neverVisited
}

/** Ringkasan insentif kuartal per tipe (rupiah). [penalti] positif = nilai potongan. */
data class IncentiveSummary(
    val feeKunjungan: Long,
    val successGraduasi: Long,
    val successLancar: Long,
    val penalti: Long,
) {
    val successGross: Long get() = successGraduasi + successLancar
    val total: Long get() = feeKunjungan + successGross - penalti
}
