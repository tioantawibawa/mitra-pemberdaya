package id.bri.mitrapemberdaya.core.database.entity

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.PartnerType
import id.bri.mitrapemberdaya.core.model.SyncStatus

/** Mitra Pembina — docs/03-data-model.md §1 (partner). */
@Serializable
@Entity(tableName = "partner")
data class PartnerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: PartnerType,
    val region: String,
    val phone: String,
    val certifiedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
