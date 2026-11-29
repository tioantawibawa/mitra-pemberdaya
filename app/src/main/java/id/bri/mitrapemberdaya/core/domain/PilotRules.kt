package id.bri.mitrapemberdaya.core.domain

object PilotRules {
    fun graduationEligible(stage: String, graduatedAt: Long?, periodStart: Long, periodEnd: Long): Boolean =
        stage == "GRADUATED" && graduatedAt != null && graduatedAt >= periodStart && graduatedAt < periodEnd

    fun validateFollowUp(action: String, outcome: String, completed: Boolean) {
        require(action.trim().length in 3..500) { "Pilih atau tulis tindakan (3–500 karakter)." }
        require(!completed || outcome.trim().length in 3..1000) { "Tuliskan hasil tindakan (3–1000 karakter)." }
    }

    fun taskReason(hasSignal: Boolean, daysSinceVisit: Long?, dueAt: Long?, now: Long): String = when {
        dueAt != null && dueAt < now -> "Tindak lanjut melewati tenggat"
        hasSignal -> "Sinyal usaha perlu ditangani"
        daysSinceVisit == null -> "Belum pernah dikunjungi"
        else -> "$daysSinceVisit hari sejak kunjungan terakhir"
    }
}
