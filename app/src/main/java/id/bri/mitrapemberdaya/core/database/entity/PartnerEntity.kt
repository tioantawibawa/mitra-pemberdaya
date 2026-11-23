package id.bri.mitrapemberdaya.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.PartnerType
import id.bri.mitrapemberdaya.core.model.SyncStatus

/** Mitra Pembina — docs/03-data-model.md §1 (partner). */
@Entity(tableName = "partner")
data class PartnerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: PartnerType,
    val region: String,
    val phone: String,
    /** Email akun (login). Null untuk data lama/seed tanpa akun. */
    val email: String? = null,
    val certifiedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
