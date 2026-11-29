package id.bri.mitrapemberdaya.core.network

import androidx.room.withTransaction
import id.bri.mitrapemberdaya.BuildConfig
import id.bri.mitrapemberdaya.core.database.AppDatabase
import id.bri.mitrapemberdaya.core.data.AppPreferences
import id.bri.mitrapemberdaya.core.model.SyncStatus
import id.bri.mitrapemberdaya.core.repository.SyncSummary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import okhttp3.OkHttpClient
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PilotSync @Inject constructor(
    private val db: AppDatabase,
    private val session: SecureSession,
    private val prefs: AppPreferences,
) {
    private val mutex = Mutex()
    val configured: Boolean get() = BuildConfig.PILOT_API_URL.isNotBlank()
    private val api: PilotApi by lazy {
        val client = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS)
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("X-Mitra-Client", "1").build()) }.build()
        Retrofit.Builder().baseUrl(BuildConfig.PILOT_API_URL.trimEnd('/') + "/").client(client)
            .addConverterFactory(Json { ignoreUnknownKeys = true; encodeDefaults = true }.asConverterFactory(MediaType.get("application/json")))
            .build().create(PilotApi::class.java)
    }

    suspend fun register(name: String, email: String, password: String): Unit = mutex.withLock {
        check(configured) { "Server belum dikonfigurasi." }
        api.register(PilotRegistration(name.trim(), email.trim().lowercase(), password))
    }

    suspend fun login(email: String, password: String): Unit = mutex.withLock {
        check(configured) { "Server belum dikonfigurasi." }
        val account = email.trim().lowercase()
        if (session.account != null && session.account != account) {
            check(pendingCount() == 0) { "Kirim catatan akun sebelumnya sebelum mengganti akun." }
        }
        val auth = api.login(PilotLogin(account, password))
        check(auth.role == "partner" && auth.partnerId != null) { "Gunakan akun mitra. Akun supervisor memakai dashboard web." }
        val snapshot = api.bootstrap("Bearer ${auth.token}")
        // Data demo atau akun berbeda tidak boleh tercampur dengan lembaga baru.
        if (session.account != account) withContext(Dispatchers.IO) { db.clearAllTables() }
        apply(snapshot, null)
        session.save(account, auth.token)
        prefs.setLoggedInPartnerId(auth.partnerId)
    }

    suspend fun sync(): SyncSummary = mutex.withLock {
        check(configured) { "Mode demo: catatan tersimpan di perangkat, belum dikirim ke server." }
        val token = session.token() ?: error("Silakan masuk ke akun lembaga terlebih dahulu.")
        val pid = prefs.getLoggedInPartnerId() ?: error("Silakan masuk kembali.")
        apply(api.bootstrap("Bearer $token"), null)
        val debtorIds = db.debtorDao().getByPartner(pid).map { it.id }.toSet()
        val recommendations = db.debtorDao().pendingRecommendations(pid).take(180)
        val batch = PilotBatch(
            visits = db.visitDao().pending().filter { it.debtorId in debtorIds }.take(180),
            updates = db.businessUpdateDao().pending().filter { it.debtorId in debtorIds }.take(180),
            progress = db.coachingDao().pending().filter { it.debtorId in debtorIds }.take(180),
            followUps = db.followUpDao().pending(pid).take(180),
            recommendations = recommendations.map { Recommendation(it.id) },
        )
        val result = api.sync("Bearer $token", batch)
        apply(result, batch, recommendations.associate { it.id to it.updatedAt })
        SyncSummary(batch.visits.size, batch.updates.size, batch.progress.size, batch.followUps.size, batch.recommendations.size)
    }

    private suspend fun pendingCount(): Int = db.debtorDao().observeSuspendedPendingCount().first() + db.visitDao().pending().size + db.businessUpdateDao().pending().size +
        db.coachingDao().pending().size + (prefs.getLoggedInPartnerId()?.let { db.followUpDao().pending(it).size + db.debtorDao().pendingRecommendations(it).size } ?: 0)

    private suspend fun apply(snapshot: PilotSnapshot, sent: PilotBatch?, recommendationVersions: Map<Long, Long> = emptyMap()) = db.withTransaction {
        db.debtorDao().suspendUnassigned(snapshot.debtors.map { it.id })
        sent?.visits?.forEach { db.visitDao().acknowledge(it.id, it.updatedAt) }
        sent?.updates?.forEach { db.businessUpdateDao().acknowledge(it.id, it.updatedAt) }
        sent?.progress?.forEach { db.coachingDao().acknowledge(it.id, it.updatedAt) }
        sent?.followUps?.forEach { db.followUpDao().acknowledge(it.debtorId, it.updatedAt) }
        snapshot.partners.forEach { db.partnerDao().merge(it) }
        recommendationVersions.forEach { (id, version) -> db.debtorDao().acknowledge(id, version) }
        snapshot.debtors.forEach { remote ->
            val local = db.debtorDao().getCachedById(remote.id)
            // Keep a newer offline recommendation until it has been acknowledged.
            val pending = local?.recommendedAt != null && local.syncStatus == SyncStatus.LOCAL
            db.debtorDao().merge(if (pending) remote.copy(recommendedAt=local!!.recommendedAt,
                graduationStage=local.graduationStage, syncStatus=SyncStatus.LOCAL, updatedAt=local.updatedAt) else remote.copy(activeAssignment=true, syncStatus=SyncStatus.SYNCED))
        }
        snapshot.modules.forEach { db.coachingDao().mergeModule(it) }
        snapshot.steps.forEach { db.coachingDao().mergeStep(it) }
        val pendingVisits = db.visitDao().pending().map { it.id }.toSet()
        snapshot.visits.filterNot { it.id in pendingVisits }.forEach { remote ->
            val local = db.visitDao().getByDebtor(remote.debtorId).firstOrNull { it.id == remote.id }
            db.visitDao().merge(remote.copy(photoPath=local?.photoPath, syncStatus=SyncStatus.SYNCED))
        }
        val pendingUpdates = db.businessUpdateDao().pending().map { it.id }.toSet()
        snapshot.updates.filterNot { it.id in pendingUpdates }.forEach { db.businessUpdateDao().merge(it.copy(syncStatus=SyncStatus.SYNCED)) }
        val pendingProgress = db.coachingDao().pending().map { it.debtorId to it.stepId }.toSet()
        snapshot.progress.filterNot { (it.debtorId to it.stepId) in pendingProgress }.forEach { remote ->
            val existing = db.coachingDao().getProgressByDebtor(remote.debtorId).firstOrNull { it.stepId == remote.stepId }
            db.coachingDao().merge(remote.copy(id=existing?.id ?: remote.id, syncStatus=SyncStatus.SYNCED))
        }
        snapshot.followUps.forEach { remote ->
            if (db.followUpDao().get(remote.debtorId)?.syncStatus != SyncStatus.LOCAL)
                db.followUpDao().upsert(remote.copy(syncStatus=SyncStatus.SYNCED))
        }
    }
}
