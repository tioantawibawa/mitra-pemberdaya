package id.bri.mitrapemberdaya.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.POST

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val phone: String = "",
    val region: String = "",
    @SerialName("partner_type") val partnerType: String = "ALUMNI_MENTOR",
)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class PartnerDto(
    val id: Long,
    val email: String,
    val name: String,
    val phone: String = "",
    val region: String = "",
    @SerialName("partner_type") val partnerType: String = "ALUMNI_MENTOR",
)

@Serializable
data class AuthResponse(val token: String, val partner: PartnerDto)

/** Auth ke backend VPS (server/ — docs/07-backend-vps.md). Respons error: [ApiError]. */
interface AuthApi {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse
}
