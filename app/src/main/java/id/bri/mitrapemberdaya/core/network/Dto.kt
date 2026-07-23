package id.bri.mitrapemberdaya.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DTO kontrak backend (docs/04-api-spec.md). Belum dipakai di MVP (mode mock),
 * disiapkan agar swap ke backend nyata tidak menyentuh ViewModel.
 */
@Serializable
data class DebtorDto(
    val id: Long,
    val name: String,
    @SerialName("business_name") val businessName: String,
    @SerialName("business_type") val businessType: String,
    val plafon: Long,
    @SerialName("disbursed_at") val disbursedAt: Long,
    val status: String,
    @SerialName("graduation_score") val graduationScore: Int,
    @SerialName("last_visit_at") val lastVisitAt: Long? = null,
    @SerialName("recommended_at") val recommendedAt: Long? = null,
)

@Serializable
data class VisitDto(
    val id: Long,
    @SerialName("debtor_id") val debtorId: Long,
    @SerialName("visited_at") val visitedAt: Long,
    val lat: Double? = null,
    val lng: Double? = null,
    val verified: Boolean = false,
    val note: String? = null,
)

@Serializable
data class BusinessUpdateDto(
    val id: Long,
    @SerialName("debtor_id") val debtorId: Long,
    @SerialName("period_month") val periodMonth: String,
    val revenue: Long,
    val cost: Long,
    val employees: Int,
    val condition: String,
    val note: String? = null,
)

@Serializable
data class IncentiveEntryDto(
    val type: String,
    val amount: Long,
    val period: String,
    @SerialName("ref_id") val refId: Long? = null,
)

@Serializable
data class ApiError(
    val code: String,
    val message: String,
)
