package id.bri.mitrapemberdaya.core.database.dao

/** Proyeksi kunjungan terakhir per debitur (untuk Beranda). */
data class DebtorLastVisit(
    val debtorId: Long,
    val lastVisitAt: Long?,
)
