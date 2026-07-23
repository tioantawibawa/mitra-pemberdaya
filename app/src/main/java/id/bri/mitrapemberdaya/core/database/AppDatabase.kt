package id.bri.mitrapemberdaya.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import id.bri.mitrapemberdaya.core.database.dao.BusinessUpdateDao
import id.bri.mitrapemberdaya.core.database.dao.CoachingDao
import id.bri.mitrapemberdaya.core.database.dao.DebtorDao
import id.bri.mitrapemberdaya.core.database.dao.IncentiveDao
import id.bri.mitrapemberdaya.core.database.dao.PartnerDao
import id.bri.mitrapemberdaya.core.database.dao.VisitDao
import id.bri.mitrapemberdaya.core.database.entity.BusinessUpdateEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingModuleEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingProgressEntity
import id.bri.mitrapemberdaya.core.database.entity.CoachingStepEntity
import id.bri.mitrapemberdaya.core.database.entity.DebtorEntity
import id.bri.mitrapemberdaya.core.database.entity.IncentiveLedgerEntity
import id.bri.mitrapemberdaya.core.database.entity.PartnerEntity
import id.bri.mitrapemberdaya.core.database.entity.VisitEntity

@Database(
    entities = [
        PartnerEntity::class,
        DebtorEntity::class,
        VisitEntity::class,
        BusinessUpdateEntity::class,
        CoachingModuleEntity::class,
        CoachingStepEntity::class,
        CoachingProgressEntity::class,
        IncentiveLedgerEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun partnerDao(): PartnerDao
    abstract fun debtorDao(): DebtorDao
    abstract fun visitDao(): VisitDao
    abstract fun businessUpdateDao(): BusinessUpdateDao
    abstract fun coachingDao(): CoachingDao
    abstract fun incentiveDao(): IncentiveDao

    companion object {
        const val NAME = "mitra_pemberdaya.db"
    }
}
