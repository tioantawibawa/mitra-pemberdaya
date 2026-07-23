package id.bri.mitrapemberdaya

import android.app.Application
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

    @Inject lateinit var seedDataInitializer: SeedDataInitializer
    @Inject lateinit var debtorDao: DebtorDao
    @Inject lateinit var refreshDebtorStatus: RefreshDebtorStatusUseCase

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            // Seed data demo sekali saat first-launch (docs/02-arsitektur.md §3).
            seedDataInitializer.seedIfNeeded()
            // Refresh status & skor seluruh debitur saat app start (docs/03 §4).
            debtorDao.getAllIds().forEach { refreshDebtorStatus(it) }
        }
    }
}
