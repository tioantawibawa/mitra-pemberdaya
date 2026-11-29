package id.bri.mitrapemberdaya.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Draf mentah dipisah dari observasi usaha yang telah dikonfirmasi pengguna. */
@Entity(tableName = "business_draft", foreignKeys = [ForeignKey(entity = DebtorEntity::class,
    parentColumns = ["id"], childColumns = ["debtorId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["debtorId"], unique = true)])
data class BusinessDraftEntity(
    @PrimaryKey val debtorId: Long,
    val periodMonth: String,
    val revenue: String,
    val cost: String,
    val employees: String,
    val condition: String,
    val note: String,
)
