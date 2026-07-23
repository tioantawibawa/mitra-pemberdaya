package id.bri.mitrapemberdaya.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.IncentiveType
import id.bri.mitrapemberdaya.core.model.SyncStatus

/** Buku Insentif Mitra — docs/03-data-model.md §1 (incentive_ledger). [amount] penalti negatif. */
@Entity(
    tableName = "incentive_ledger",
    foreignKeys = [
        ForeignKey(
            entity = PartnerEntity::class,
            parentColumns = ["id"],
            childColumns = ["partnerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("partnerId")],
)
data class IncentiveLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val partnerId: Long,
    val type: IncentiveType,
    val amount: Long,
    val refId: Long? = null,
    val period: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
