package id.bri.mitrapemberdaya.core.network

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Kontrak REST backend (docs/04-api-spec.md). MVP = mode mock: interface ini TIDAK dipanggil;
 * repository default memakai Room + seed. Disiapkan untuk jalur production.
 */
interface MitraApi {

    @GET("partners/me/debtors")
    suspend fun getDebtors(): List<DebtorDto>

    @GET("debtors/{id}")
    suspend fun getDebtor(@Path("id") id: Long): DebtorDto

    @GET("debtors/{id}/visits")
    suspend fun getVisits(@Path("id") id: Long): List<VisitDto>

    @POST("debtors/{id}/visits")
    suspend fun postVisit(@Path("id") id: Long, @Body visit: VisitDto): VisitDto

    @GET("debtors/{id}/business-updates")
    suspend fun getBusinessUpdates(@Path("id") id: Long): List<BusinessUpdateDto>

    @POST("debtors/{id}/business-updates")
    suspend fun postBusinessUpdate(@Path("id") id: Long, @Body update: BusinessUpdateDto): BusinessUpdateDto

    @GET("partners/me/incentives")
    suspend fun getIncentives(@Query("period") period: String): List<IncentiveEntryDto>

    companion object {
        const val BASE_URL = "https://api.mitrapemberdaya.internal/v1/"
    }
}
