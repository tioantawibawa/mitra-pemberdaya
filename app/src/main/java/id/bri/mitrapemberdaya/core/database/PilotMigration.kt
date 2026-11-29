package id.bri.mitrapemberdaya.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE debtor ADD COLUMN activeAssignment INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE debtor ADD COLUMN graduationStage TEXT NOT NULL DEFAULT 'NONE'")
        db.execSQL("ALTER TABLE debtor ADD COLUMN graduatedAt INTEGER")
        db.execSQL("ALTER TABLE debtor ADD COLUMN paymentConfirmedPeriod TEXT")
        db.execSQL("UPDATE debtor SET graduationStage = 'RECOMMENDED' WHERE recommendedAt IS NOT NULL")
        // Koordinat pada versi demo bukan persetujuan pembayaran.
        db.execSQL("UPDATE visit SET verified = 0")
        db.execSQL("""CREATE TABLE IF NOT EXISTS business_draft (
            debtorId INTEGER NOT NULL, periodMonth TEXT NOT NULL, revenue TEXT NOT NULL,
            cost TEXT NOT NULL, employees TEXT NOT NULL, condition TEXT NOT NULL, note TEXT NOT NULL,
            PRIMARY KEY(debtorId), FOREIGN KEY(debtorId) REFERENCES debtor(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_business_draft_debtorId ON business_draft(debtorId)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS follow_up (
            debtorId INTEGER NOT NULL, partnerId INTEGER NOT NULL, action TEXT NOT NULL,
            dueAt INTEGER NOT NULL, outcome TEXT NOT NULL, completedAt INTEGER,
            updatedAt INTEGER NOT NULL, syncStatus TEXT NOT NULL, PRIMARY KEY(debtorId),
            FOREIGN KEY(debtorId) REFERENCES debtor(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_follow_up_debtorId ON follow_up(debtorId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_follow_up_partnerId ON follow_up(partnerId)")
    }
}
