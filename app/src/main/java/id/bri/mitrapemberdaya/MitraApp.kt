package id.bri.mitrapemberdaya

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import id.bri.mitrapemberdaya.core.network.PilotSync
import id.bri.mitrapemberdaya.core.network.SecureSession
import id.bri.mitrapemberdaya.core.repository.MitraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import dagger.hilt.android.HiltAndroidApp
import id.bri.mitrapemberdaya.core.database.SeedDataInitializer
import id.bri.mitrapemberdaya.core.database.dao.DebtorDao
import id.bri.mitrapemberdaya.core.domain.RefreshDebtorStatusUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MitraApp : Application() {

    @Inject lateinit var sync: PilotSync
    @Inject lateinit var session: SecureSession
    @Inject lateinit var repository: MitraRepository
    @Inject lateinit var seedDataInitializer: SeedDataInitializer
    @Inject lateinit var debtorDao: DebtorDao
    @Inject lateinit var refreshDebtorStatus: RefreshDebtorStatusUseCase

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        if (sync.configured) {
            (getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager).registerDefaultNetworkCallback(
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) { syncWhenPossible() }
                })
            appScope.launch {
                repository.observePendingSyncCount().debounce(1500).collect { if (it > 0) syncWhenPossible() }
            }
        }
        appScope.launch {
            // Seed data demo sekali saat first-launch (docs/02-arsitektur.md §3).
            if (BuildConfig.PILOT_API_URL.isBlank()) seedDataInitializer.seedIfNeeded()
            // Refresh status & skor seluruh debitur saat app start (docs/03 §4).
            debtorDao.getAllIds().forEach { refreshDebtorStatus(it) }
        }
    }
    private fun syncWhenPossible() {
        if (session.token() == null) return
        appScope.launch {
            try { sync.sync() }
            catch (e: Exception) { if (e is CancellationException) throw e }
            // Kegagalan tidak mengubah status LOCAL. Profil menyediakan kirim ulang manual.
        }
    }
}
