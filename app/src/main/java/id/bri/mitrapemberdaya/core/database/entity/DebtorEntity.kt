package id.bri.mitrapemberdaya.core.database.entity

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import id.bri.mitrapemberdaya.core.model.BusinessType
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import id.bri.mitrapemberdaya.core.model.SyncStatus

/**
 * Debitur Binaan — docs/03-data-model.md §1 (debtor).
 * [status] & [graduationScore] bersifat derived; di-refresh oleh use case (PRD §5).
 */
@Serializable
@Entity(
    tableName = "debtor",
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
data class DebtorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val partnerId: Long,
    val name: String,
    val businessName: String,
    val businessType: BusinessType,
    val loanProduct: String,
    val plafon: Long,
    val disbursedAt: Long,
    val address: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val status: StatusDebitur = StatusDebitur.SEHAT,
    val graduationScore: Int = 0,
    val recommendedAt: Long? = null,
    val activeAssignment: Boolean = true,
    val graduationStage: String = "NONE",
    val graduatedAt: Long? = null,
    val paymentConfirmedPeriod: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL,
)
