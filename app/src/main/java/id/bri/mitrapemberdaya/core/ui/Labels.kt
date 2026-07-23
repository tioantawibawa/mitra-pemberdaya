package id.bri.mitrapemberdaya.core.ui

import id.bri.mitrapemberdaya.core.model.BusinessCondition
import id.bri.mitrapemberdaya.core.model.BusinessType
import id.bri.mitrapemberdaya.core.model.PartnerType

fun BusinessType.label(): String = when (this) {
    BusinessType.WARUNG -> "Warung"
    BusinessType.PERTANIAN -> "Pertanian"
    BusinessType.DAGANG -> "Dagang"
    BusinessType.JASA -> "Jasa"
    BusinessType.PRODUKSI -> "Produksi"
}

fun BusinessCondition.label(): String = when (this) {
    BusinessCondition.NAIK -> "Naik"
    BusinessCondition.STABIL -> "Stabil"
    BusinessCondition.TURUN -> "Turun"
}

fun PartnerType.label(): String = when (this) {
    PartnerType.ALUMNI_MENTOR -> "Alumni Mentor"
    PartnerType.AGEN_PEMBERDAYA -> "Agen Pemberdaya"
    PartnerType.LEMBAGA -> "Lembaga Mitra"
}
