package id.bri.mitrapemberdaya.core.repository

import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.database.dao.PartnerDao
import id.bri.mitrapemberdaya.core.database.entity.PartnerEntity
import id.bri.mitrapemberdaya.core.model.PartnerType
import id.bri.mitrapemberdaya.core.model.SyncStatus
import id.bri.mitrapemberdaya.core.network.ApiError
import id.bri.mitrapemberdaya.core.network.AuthApi
import id.bri.mitrapemberdaya.core.network.AuthResponse
import id.bri.mitrapemberdaya.core.network.LoginRequest
import id.bri.mitrapemberdaya.core.network.PartnerDto
import id.bri.mitrapemberdaya.core.network.RegisterRequest
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Register & login lewat email ke backend (PostgreSQL di VPS). Akun yang berhasil masuk
 * disalin ke Room (tabel partner) agar sesi & data tetap ada saat offline.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val partnerDao: PartnerDao,
    private val prefs: AppPreferences,
    private val json: Json,
) {
    suspend fun register(
        name: String, email: String, password: String, phone: String, region: String,
    ): Result<Unit> = call {
        api.register(RegisterRequest(name.trim(), email.trim(), password, phone.trim(), region.trim()))
    }

    suspend fun login(email: String, password: String): Result<Unit> = call {
        api.login(LoginRequest(email.trim(), password))
    }

    suspend fun logout() {
        prefs.setAuthToken(null)
        prefs.setLoggedInPartnerId(null)
    }

    private suspend fun call(block: suspend () -> AuthResponse): Result<Unit> = try {
        val res = block()
        val localId = upsertLocalPartner(res.partner)
        prefs.setAuthToken(res.token)
        prefs.setLoggedInPartnerId(localId)
        Result.success(Unit)
    } catch (e: HttpException) {
        val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val message = body?.let { runCatching { json.decodeFromString<ApiError>(it).message }.getOrNull() }
        Result.failure(AuthException(message ?: "Terjadi kesalahan (${e.code()})."))
    } catch (e: IOException) {
        Result.failure(AuthException("Tidak dapat terhubung ke server. Periksa koneksi internet."))
    }

    /** Cocokkan akun server dengan mitra lokal (mis. akun demo yang punya data seed) atau buat baru. */
    private suspend fun upsertLocalPartner(dto: PartnerDto): Long {
        val type = runCatching { PartnerType.valueOf(dto.partnerType) }.getOrDefault(PartnerType.ALUMNI_MENTOR)
        val existing = partnerDao.getByEmail(dto.email)
        val entity = (existing ?: PartnerEntity(name = dto.name, type = type, region = dto.region, phone = dto.phone))
            .copy(
                name = dto.name, type = type, region = dto.region, phone = dto.phone, email = dto.email,
                updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.SYNCED,
            )
        return if (existing != null) {
            partnerDao.update(entity)
            existing.id
        } else {
            partnerDao.insert(entity)
        }
    }
}

class AuthException(message: String) : Exception(message)
