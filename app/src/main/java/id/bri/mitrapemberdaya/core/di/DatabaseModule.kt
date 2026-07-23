package id.bri.mitrapemberdaya.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.bri.mitrapemberdaya.core.database.AppDatabase
import id.bri.mitrapemberdaya.core.database.dao.BusinessUpdateDao
import id.bri.mitrapemberdaya.core.database.dao.CoachingDao
import id.bri.mitrapemberdaya.core.database.dao.DebtorDao
import id.bri.mitrapemberdaya.core.database.dao.IncentiveDao
import id.bri.mitrapemberdaya.core.database.dao.PartnerDao
import id.bri.mitrapemberdaya.core.database.dao.VisitDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            // MVP: skema masih berkembang. Migrasi nyata = TODO production.
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun providePartnerDao(db: AppDatabase): PartnerDao = db.partnerDao()
    @Provides fun provideDebtorDao(db: AppDatabase): DebtorDao = db.debtorDao()
    @Provides fun provideVisitDao(db: AppDatabase): VisitDao = db.visitDao()
    @Provides fun provideBusinessUpdateDao(db: AppDatabase): BusinessUpdateDao = db.businessUpdateDao()
    @Provides fun provideCoachingDao(db: AppDatabase): CoachingDao = db.coachingDao()
    @Provides fun provideIncentiveDao(db: AppDatabase): IncentiveDao = db.incentiveDao()
}
