package id.bri.mitrapemberdaya.core.database

import androidx.room.TypeConverter
import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.BusinessType
import id.bri.mitrapemberdaya.core.model.IncentiveType
import id.bri.mitrapemberdaya.core.model.PartnerType
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import id.bri.mitrapemberdaya.core.model.SyncStatus

/** Menyimpan enum sebagai String (sesuai docs/03-data-model.md: kolom "String enum"). */
class Converters {
    @TypeConverter fun partnerType(v: PartnerType): String = v.name
    @TypeConverter fun toPartnerType(v: String): PartnerType = PartnerType.valueOf(v)

    @TypeConverter fun businessType(v: BusinessType): String = v.name
    @TypeConverter fun toBusinessType(v: String): BusinessType = BusinessType.valueOf(v)

    @TypeConverter fun statusDebitur(v: StatusDebitur): String = v.name
    @TypeConverter fun toStatusDebitur(v: String): StatusDebitur = StatusDebitur.valueOf(v)

    @TypeConverter fun businessCondition(v: BusinessCondition): String = v.name
    @TypeConverter fun toBusinessCondition(v: String): BusinessCondition = BusinessCondition.valueOf(v)

    @TypeConverter fun incentiveType(v: IncentiveType): String = v.name
    @TypeConverter fun toIncentiveType(v: String): IncentiveType = IncentiveType.valueOf(v)

    @TypeConverter fun syncStatus(v: SyncStatus): String = v.name
    @TypeConverter fun toSyncStatus(v: String): SyncStatus = SyncStatus.valueOf(v)
}
