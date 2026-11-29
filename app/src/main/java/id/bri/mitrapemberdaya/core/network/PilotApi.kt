package id.bri.mitrapemberdaya.core.network

import id.bri.mitrapemberdaya.core.database.entity.*
import kotlinx.serialization.Serializable
import retrofit2.http.*

@Serializable data class PilotLogin(val email: String, val password: String, val mobile: Boolean = true)
@Serializable data class PilotRegistration(val name: String, val email: String, val password: String)
@Serializable data class RegistrationResult(val message: String)
@Serializable data class PilotSession(val token: String, val partnerId: Long? = null, val role: String)
@Serializable data class Recommendation(val debtorId: Long)
@Serializable data class PilotBatch(
    val visits: List<VisitEntity> = emptyList(),
    val updates: List<BusinessUpdateEntity> = emptyList(),
    val progress: List<CoachingProgressEntity> = emptyList(),
    val followUps: List<FollowUpEntity> = emptyList(),
    val recommendations: List<Recommendation> = emptyList(),
)
@Serializable data class PilotSnapshot(
    val partners: List<PartnerEntity> = emptyList(),
    val debtors: List<DebtorEntity> = emptyList(),
    val modules: List<CoachingModuleEntity> = emptyList(),
    val steps: List<CoachingStepEntity> = emptyList(),
    val visits: List<VisitEntity> = emptyList(),
    val updates: List<BusinessUpdateEntity> = emptyList(),
    val progress: List<CoachingProgressEntity> = emptyList(),
    val followUps: List<FollowUpEntity> = emptyList(),
)
interface PilotApi {
    @POST("api/register") suspend fun register(@Body registration: PilotRegistration): RegistrationResult
    @POST("api/login") suspend fun login(@Body login: PilotLogin): PilotSession
    @GET("api/bootstrap") suspend fun bootstrap(@Header("Authorization") auth: String): PilotSnapshot
    @POST("api/sync") suspend fun sync(@Header("Authorization") auth: String, @Body batch: PilotBatch): PilotSnapshot
    @POST("api/logout") suspend fun logout(@Header("Authorization") auth: String, @Body body: Map<String, String> = emptyMap())
}
