package id.bri.mitrapemberdaya.core.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val localeId: Locale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val numberFormatId: NumberFormat = NumberFormat.getNumberInstance(localeId)

/** Format rupiah tanpa desimal, mis. `Rp25.000.000` (docs/05 §1). */
fun formatRupiah(amount: Long): String = "Rp" + numberFormatId.format(amount)

/** Angka ringkas untuk StatCard (mis. 1.2jt). Dipakai pada nominal besar. */
fun formatRupiahSingkat(amount: Long): String = when {
    amount >= 1_000_000_000 -> "Rp" + trim(amount / 1_000_000_000.0) + " M"
    amount >= 1_000_000 -> "Rp" + trim(amount / 1_000_000.0) + " jt"
    amount >= 1_000 -> "Rp" + trim(amount / 1_000.0) + " rb"
    else -> formatRupiah(amount)
}

private fun trim(value: Double): String {
    val rounded = Math.round(value * 10) / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toInt().toString()
    else String.format(localeId, "%.1f", rounded)
}

/** Label bulan Indonesia dari "2026-07" → "Jul 2026". */
fun formatPeriode(periodMonth: String): String {
    val parts = periodMonth.split("-")
    if (parts.size != 2) return periodMonth
    val year = parts[0]
    val month = parts[1].toIntOrNull() ?: return periodMonth
    val name = bulanSingkat.getOrElse(month - 1) { parts[1] }
    return "$name $year"
}

private val bulanSingkat = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
)

/** Teks relatif kunjungan terakhir (docs/05 S2). */
fun formatTerakhirDikunjungi(lastVisitAt: Long?, now: Long = System.currentTimeMillis()): String {
    if (lastVisitAt == null) return "Belum pernah dikunjungi"
    val days = ((now - lastVisitAt) / (24L * 60 * 60 * 1000)).toInt()
    return when {
        days <= 0 -> "Dikunjungi hari ini"
        days == 1 -> "Dikunjungi kemarin"
        else -> "Terakhir dikunjungi $days hari lalu"
    }
}

private val dateTimeFormat = SimpleDateFormat("d MMM yyyy, HH:mm", localeId)
private val dateFormat = SimpleDateFormat("d MMM yyyy", localeId)

/** Tanggal + jam, mis. "23 Jul 2026, 14:30". */
fun formatTanggalWaktu(millis: Long): String = dateTimeFormat.format(Date(millis))

/** Tanggal saja, mis. "23 Jul 2026". */
fun formatTanggal(millis: Long): String = dateFormat.format(Date(millis))

/** Bulan berjalan dalam format periodMonth "yyyy-MM". */
fun periodeBulanIni(now: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM", localeId).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta") }.format(Date(now))

/** Bulan dari timestamp dalam format "yyyy-MM" (untuk grouping fee per bulan). */
fun formatYearMonth(millis: Long): String =
    SimpleDateFormat("yyyy-MM", localeId).apply { timeZone = java.util.TimeZone.getTimeZone("Asia/Jakarta") }.format(Date(millis))

/** Persentase bulat, mis. 0.83 → "83%". */
fun formatPersen(ratio: Double): String = "${Math.round(ratio * 100)}%"

/** Inisial (maks 2 huruf) dari nama usaha/orang untuk avatar. */
fun initials(text: String): String {
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(1).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}
