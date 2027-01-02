package com.example.data

import java.text.NumberFormat
import java.util.Locale

const val FOUNDER_EMAIL = "abdallamoneer31@gmail.com"
const val DEFAULT_USD_RATE = 2600.0
const val DEFAULT_EGP_RATE = 52.0
const val DEFAULT_EXPIRY_ALERT_DAYS = 60
const val TRIAL_DURATION_DAYS = 14L

enum class ExpiryStatus {
    NONE,
    VALID,
    EXPIRING_SOON,
    EXPIRED
}

object ExpiryDateUtils {
    private val isoRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun normalize(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (isoRegex.matches(trimmed)) trimmed else ""
    }

    fun formatMillis(millis: Long): String {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun parseToUtcMillis(raw: String?): Long? {
        val norm = normalize(raw)
        if (norm.isEmpty()) return null
        val parts = norm.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return try {
            java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                isLenient = false
                set(y, m - 1, d, 0, 0, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.timeInMillis
        } catch (_: Exception) {
            null
        }
    }

    fun daysUntil(raw: String?): Int? {
        val targetMillis = parseToUtcMillis(raw) ?: return null
        val todayCal = java.util.Calendar.getInstance()
        val todayUtc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            set(
                todayCal.get(java.util.Calendar.YEAR),
                todayCal.get(java.util.Calendar.MONTH),
                todayCal.get(java.util.Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        return ((targetMillis - todayUtc) / 86_400_000L).toInt()
    }

    fun statusOf(raw: String?, alertDays: Int = DEFAULT_EXPIRY_ALERT_DAYS): ExpiryStatus {
        val days = daysUntil(raw) ?: return ExpiryStatus.NONE
        val safeWindow = alertDays.coerceIn(1, 365)
        return when {
            days < 0 -> ExpiryStatus.EXPIRED
            days <= safeWindow -> ExpiryStatus.EXPIRING_SOON
            else -> ExpiryStatus.VALID
        }
    }
}

object CurrencyCodes {
    const val SDG = "SDG"
    const val USD = "USD"
    const val EGP = "EGP"

    val foreignChoices = listOf(USD, EGP)

    fun normalizeForeign(raw: String?): String =
        if (raw.equals(EGP, ignoreCase = true)) EGP else USD

    fun normalizeAny(raw: String?): String = when {
        raw.equals(EGP, ignoreCase = true) -> EGP
        raw.equals(USD, ignoreCase = true) -> USD
        else -> SDG
    }

    fun symbol(code: String): String = when (normalizeAny(code)) {
        USD -> "$"
        EGP -> "ج.م"
        else -> "ج.س"
    }

    fun labelAr(code: String): String = when (normalizeAny(code)) {
        USD -> "دولار ($)"
        EGP -> "جنيه مصري (ج.م)"
        else -> "جنيه سوداني (ج.س)"
    }

    fun shortLabelAr(code: String): String = when (normalizeAny(code)) {
        USD -> "دولار"
        EGP -> "ج.م"
        else -> "ج.س"
    }

    fun rateFor(code: String, usdRate: Double, egpRate: Double): Double = when (normalizeAny(code)) {
        USD -> if (usdRate > 0.0) usdRate else DEFAULT_USD_RATE
        EGP -> if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
        else -> 1.0
    }
}

data class Product(
    val code: String,
    val name: String,
    val category: String,
    val manualQty: Int,
    val soldQty: Int,
    val reorderLevel: Int,
    val costEgp: Double,
    val sellSdg: Double,
    val costUsd: Double = costEgp,
    val sellUsd: Double = 0.0,
    val costCurrency: String = CurrencyCodes.USD,
    val costAmount: Double = 0.0,
    val expiryDate: String = ""
) {
    val currentQty: Int get() = (manualQty - soldQty).coerceAtLeast(0)
    val normalizedExpiryDate: String get() = ExpiryDateUtils.normalize(expiryDate)
    fun daysUntilExpiry(): Int? = ExpiryDateUtils.daysUntil(expiryDate)
    fun expiryStatus(alertDays: Int = DEFAULT_EXPIRY_ALERT_DAYS): ExpiryStatus =
        ExpiryDateUtils.statusOf(expiryDate, alertDays)
    val effectiveCostCurrency: String get() = CurrencyCodes.normalizeForeign(costCurrency)
    val effectiveCostUsd: Double get() = if (costUsd > 0.0) costUsd else costEgp
    val effectiveCostAmount: Double
        get() = when {
            costAmount > 0.0 -> costAmount
            effectiveCostCurrency == CurrencyCodes.EGP && costEgp > 0.0 -> costEgp
            else -> effectiveCostUsd
        }

    fun effectiveSellUsd(rate: Double): Double = when {
        sellUsd > 0.0 -> sellUsd
        rate > 0.0 -> sellSdg / rate
        else -> 0.0
    }

    fun effectiveSellSdg(rate: Double): Double = when {
        sellUsd > 0.0 && rate > 0.0 -> sellUsd * rate
        else -> sellSdg
    }

    fun costInSdg(usdRate: Double, egpRate: Double): Double {
        val safeUsd = if (usdRate > 0.0) usdRate else DEFAULT_USD_RATE
        val safeEgp = if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
        return if (effectiveCostCurrency == CurrencyCodes.EGP) {
            effectiveCostAmount * safeEgp
        } else {
            effectiveCostAmount * safeUsd
        }
    }

    fun costInRef(refCurrency: String, usdRate: Double, egpRate: Double): Double {
        val target = CurrencyCodes.normalizeForeign(refCurrency)
        if (effectiveCostCurrency == target) return effectiveCostAmount
        val rate = CurrencyCodes.rateFor(target, usdRate, egpRate)
        return if (rate > 0.0) costInSdg(usdRate, egpRate) / rate else 0.0
    }

    fun sellInSdg(usdRate: Double): Double = if (sellSdg > 0.0) sellSdg else effectiveSellSdg(usdRate)
    fun costSdg(rate: Double): Double = effectiveCostUsd * rate
    fun unitProfitUsd(rate: Double): Double = effectiveSellUsd(rate) - effectiveCostUsd
    fun unitProfitSdg(rate: Double): Double = effectiveSellSdg(rate) - costSdg(rate)
    fun unitProfitInSdg(usdRate: Double, egpRate: Double): Double =
        sellInSdg(usdRate) - costInSdg(usdRate, egpRate)
    fun totalCostUsd(): Double = currentQty * effectiveCostUsd
    fun totalRetailUsd(rate: Double): Double = currentQty * effectiveSellUsd(rate)
    fun totalCostSdg(rate: Double): Double = currentQty * costSdg(rate)
    fun totalCostInSdg(usdRate: Double, egpRate: Double): Double = currentQty * costInSdg(usdRate, egpRate)
    fun totalRetailSdg(rate: Double): Double = currentQty * effectiveSellSdg(rate)
    val totalRetailSdg: Double get() = currentQty * sellSdg

    val stockStatus: String
        get() = when {
            currentQty <= 0 -> STATUS_OUT
            currentQty <= reorderLevel -> STATUS_LOW
            else -> STATUS_IN
        }

    companion object {
        const val STATUS_ALL = "الكل"
        const val STATUS_IN = "متوفر"
        const val STATUS_LOW = "منخفض"
        const val STATUS_OUT = "منتهي"
        const val STATUS_EXPIRING_SOON = "قريب الانتهاء"
        const val STATUS_EXPIRED = "منتهي الصلاحية"
    }
}

data class CartItem(
    val product: Product,
    val qty: Int
)

data class InvoiceLine(
    val code: String,
    val name: String,
    val qty: Int,
    val unitSellSdg: Double,
    val unitCostSdg: Double,
    val unitSellUsd: Double = 0.0,
    val unitCostUsd: Double = 0.0
) {
    val lineTotalSdg: Double get() = qty * unitSellSdg
    val lineCostSdg: Double get() = qty * unitCostSdg
    fun resolvedUnitSellUsd(rate: Double): Double =
        if (unitSellUsd > 0.0) unitSellUsd else if (rate > 0.0) unitSellSdg / rate else 0.0
    fun lineTotalUsd(rate: Double): Double = qty * resolvedUnitSellUsd(rate)
}

object InvoiceTypes {
    const val FINAL = "FINAL"
    const val PROFORMA = "PROFORMA"

    fun labelAr(type: String): String = when (type) {
        PROFORMA -> "فاتورة مبدئية"
        else -> "فاتورة مبيعات"
    }
}

object InvoiceFilters {
    const val ALL = "الكل"
    const val FINAL = "نهائية"
    const val PROFORMA = "مبدئية"
    const val ARCHIVE = "المحذوفة"
    val all = listOf(ALL, FINAL, PROFORMA)
    val ceoAll = listOf(ALL, FINAL, PROFORMA, ARCHIVE)
}

data class Invoice(
    val invoiceNo: String,
    val date: String,
    val customerName: String,
    val paymentStatus: String,
    val discountSdg: Double,
    val exchangeRateSnapshot: Double,
    val invoiceType: String = InvoiceTypes.FINAL,
    val lines: List<InvoiceLine>,
    val docId: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val isDeleted: Boolean = false,
    val deletedAtLabel: String = "",
    val deletedByName: String = "",
    val costOverrideSdg: Double? = null,
    val showFinancials: Boolean = true,
    val customerPhone: String = "",
    val subtotalUsd: Double = 0.0,
    val discountUsd: Double = 0.0,
    val netTotalUsd: Double = 0.0,
    val paidAmountUsd: Double = 0.0,
    val paidAmountSdg: Double = 0.0,
    val bankakRef: String = "",
    val invoiceCurrency: String = "",
    val referenceCurrency: String = CurrencyCodes.USD,
    val referenceRateSnapshot: Double = 0.0,
    val subtotalRef: Double = 0.0,
    val discountRef: Double = 0.0,
    val netTotalRef: Double = 0.0,
    val paidAmountRef: Double = 0.0
) {
    val isProforma: Boolean get() = invoiceType == InvoiceTypes.PROFORMA
    val isFinal: Boolean get() = !isProforma
    val effectiveReferenceCurrency: String get() = CurrencyCodes.normalizeForeign(referenceCurrency)
    val effectiveInvoiceCurrency: String
        get() = when {
            invoiceCurrency.isNotBlank() -> CurrencyCodes.normalizeAny(invoiceCurrency)
            paymentStatus == PaymentMethods.CREDIT -> CurrencyCodes.USD
            else -> CurrencyCodes.USD
        }
    val isForeignCurrency: Boolean get() = effectiveInvoiceCurrency != CurrencyCodes.SDG
    val subtotalSdg: Double get() = lines.sumOf { it.lineTotalSdg }
    val netTotalSdg: Double get() = (subtotalSdg - discountSdg).coerceAtLeast(0.0)
    val totalCostSdg: Double get() = costOverrideSdg ?: lines.sumOf { it.lineCostSdg }
    val netProfitSdg: Double get() = netTotalSdg - totalCostSdg

    val effectiveSubtotalUsd: Double
        get() = if (subtotalUsd > 0.0) subtotalUsd else if (exchangeRateSnapshot > 0.0) subtotalSdg / exchangeRateSnapshot else 0.0
    val effectiveDiscountUsd: Double
        get() = if (discountUsd > 0.0 || subtotalUsd > 0.0) discountUsd else if (exchangeRateSnapshot > 0.0) discountSdg / exchangeRateSnapshot else 0.0
    val effectiveNetTotalUsd: Double
        get() = if (netTotalUsd > 0.0) netTotalUsd else (effectiveSubtotalUsd - effectiveDiscountUsd).coerceAtLeast(0.0)
    val netProfitUsd: Double
        get() = if (exchangeRateSnapshot > 0.0) netProfitSdg / exchangeRateSnapshot else 0.0
    val remainingUsd: Double
        get() = if (paymentStatus == PaymentMethods.CREDIT) {
            (effectiveNetTotalUsd - paidAmountUsd).coerceAtLeast(0.0)
        } else 0.0

    fun displayRate(usdRate: Double, egpRate: Double): Double =
        when (effectiveInvoiceCurrency) {
            CurrencyCodes.EGP -> if (egpRate > 0.0) egpRate else if (referenceRateSnapshot > 0.0) referenceRateSnapshot else DEFAULT_EGP_RATE
            CurrencyCodes.USD -> if (usdRate > 0.0) usdRate else if (exchangeRateSnapshot > 0.0) exchangeRateSnapshot else DEFAULT_USD_RATE
            else -> 1.0
        }

    fun effectiveSubtotalForeign(usdRate: Double, egpRate: Double): Double {
        if (effectiveInvoiceCurrency == CurrencyCodes.EGP) {
            if (subtotalRef > 0.0 && effectiveReferenceCurrency == CurrencyCodes.EGP) return subtotalRef
            val r = if (referenceRateSnapshot > 0.0) referenceRateSnapshot else if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
            return if (r > 0.0) subtotalSdg / r else 0.0
        }
        return effectiveSubtotalUsd
    }

    fun effectiveDiscountForeign(usdRate: Double, egpRate: Double): Double {
        if (effectiveInvoiceCurrency == CurrencyCodes.EGP) {
            if ((discountRef > 0.0 || subtotalRef > 0.0) && effectiveReferenceCurrency == CurrencyCodes.EGP) return discountRef
            val r = if (referenceRateSnapshot > 0.0) referenceRateSnapshot else if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
            return if (r > 0.0) discountSdg / r else 0.0
        }
        return effectiveDiscountUsd
    }

    fun effectiveNetTotalForeign(usdRate: Double, egpRate: Double): Double {
        if (effectiveInvoiceCurrency == CurrencyCodes.EGP) {
            if (netTotalRef > 0.0 && effectiveReferenceCurrency == CurrencyCodes.EGP) return netTotalRef
            val r = if (referenceRateSnapshot > 0.0) referenceRateSnapshot else if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
            return if (r > 0.0) netTotalSdg / r else 0.0
        }
        return effectiveNetTotalUsd
    }

    fun effectiveRemainingForeign(usdRate: Double, egpRate: Double): Double {
        if (paymentStatus != PaymentMethods.CREDIT) return 0.0
        if (effectiveInvoiceCurrency == CurrencyCodes.EGP) {
            val net = effectiveNetTotalForeign(usdRate, egpRate)
            val paid = if (paidAmountRef > 0.0 && effectiveReferenceCurrency == CurrencyCodes.EGP) paidAmountRef else 0.0
            return (net - paid).coerceAtLeast(0.0)
        }
        return remainingUsd
    }

    fun liveTotalSdg(liveRate: Double): Double =
        if (liveRate > 0.0) effectiveNetTotalUsd * liveRate else netTotalSdg

    fun liveTotalSdg(usdRate: Double, egpRate: Double): Double =
        when (effectiveInvoiceCurrency) {
            CurrencyCodes.EGP -> effectiveNetTotalForeign(usdRate, egpRate) * displayRate(usdRate, egpRate)
            CurrencyCodes.USD -> effectiveNetTotalUsd * displayRate(usdRate, egpRate)
            else -> if (netTotalSdg > 0.0) netTotalSdg else if (usdRate > 0.0) effectiveNetTotalUsd * usdRate else 0.0
        }

    fun liveRemainingSdg(liveRate: Double): Double =
        if (liveRate > 0.0) remainingUsd * liveRate else 0.0

    fun liveRemainingSdg(usdRate: Double, egpRate: Double): Double =
        if (effectiveInvoiceCurrency == CurrencyCodes.EGP) {
            effectiveRemainingForeign(usdRate, egpRate) * displayRate(usdRate, egpRate)
        } else {
            liveRemainingSdg(usdRate)
        }

    fun lineUnitDisplayAmount(line: InvoiceLine, usdRate: Double, egpRate: Double): Double =
        when (effectiveInvoiceCurrency) {
            CurrencyCodes.EGP -> {
                val r = if (referenceRateSnapshot > 0.0 && effectiveReferenceCurrency == CurrencyCodes.EGP) {
                    referenceRateSnapshot
                } else {
                    if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
                }
                if (r > 0.0) line.unitSellSdg / r else 0.0
            }
            CurrencyCodes.USD -> line.resolvedUnitSellUsd(exchangeRateSnapshot)
            else -> {
                if (effectiveReferenceCurrency == CurrencyCodes.EGP && line.unitSellSdg > 0.0) {
                    line.unitSellSdg
                } else if (usdRate > 0.0 && line.unitSellUsd > 0.0) {
                    line.unitSellUsd * usdRate
                } else {
                    line.unitSellSdg
                }
            }
        }

    fun lineDisplayAmount(line: InvoiceLine, usdRate: Double, egpRate: Double): Double =
        when (effectiveInvoiceCurrency) {
            CurrencyCodes.EGP -> {
                val r = if (referenceRateSnapshot > 0.0 && effectiveReferenceCurrency == CurrencyCodes.EGP) {
                    referenceRateSnapshot
                } else {
                    if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
                }
                if (r > 0.0) line.lineTotalSdg / r else 0.0
            }
            CurrencyCodes.USD -> line.lineTotalUsd(exchangeRateSnapshot)
            else -> {
                if (effectiveReferenceCurrency == CurrencyCodes.EGP && line.lineTotalSdg > 0.0) {
                    line.lineTotalSdg
                } else if (usdRate > 0.0 && line.unitSellUsd > 0.0) {
                    line.unitSellUsd * line.qty * usdRate
                } else {
                    line.lineTotalSdg
                }
            }
        }

    val equivalentEgp: Double
        get() = effectiveNetTotalUsd
}

data class CustomerRecord(
    val docId: String = "",
    val name: String = "",
    val phone: String = "",
    val notes: String = ""
)

data class CustomerPayment(
    val docId: String = "",
    val customerName: String = "",
    val invoiceNo: String = "",
    val amountUsd: Double = 0.0,
    val amountSdg: Double = 0.0,
    val paymentCurrency: String = "SDG",
    val exchangeRateUsed: Double = DEFAULT_USD_RATE,
    val method: String = PaymentMethods.BANKAK,
    val bankakRef: String = "",
    val date: String = "",
    val note: String = "",
    val createdByName: String = ""
)

data class CustomerDebtSummary(
    val customerName: String,
    val phone: String,
    val totalCreditUsd: Double,
    val initialPaidOnCreditUsd: Double,
    val ledgerPaidUsd: Double,
    val creditInvoicesCount: Int,
    val payments: List<CustomerPayment>
) {
    val totalPaidUsd: Double get() = initialPaidOnCreditUsd + ledgerPaidUsd
    val remainingUsd: Double get() = (totalCreditUsd - totalPaidUsd).coerceAtLeast(0.0)
    val hasDebt: Boolean get() = remainingUsd > 0.01
    fun remainingSdg(liveRate: Double): Double = remainingUsd * liveRate
}

sealed class ConvertProformaResult {
    data class Success(val newInvoiceNo: String) : ConvertProformaResult()
    data class InsufficientStock(val message: String) : ConvertProformaResult()
    data class NotFound(val invoiceNo: String) : ConvertProformaResult()
}

enum class AppTab(val labelAr: String) {
    DASHBOARD("الرئيسية"),
    NEW_SALE("فاتورة جديدة"),
    INVENTORY("المخزون"),
    INVOICES("الفواتير")
}

object PaymentMethods {
    const val CASH = "نقدي"
    const val BANKAK = "بنكك"
    const val CREDIT = "آجل"
    val all = listOf(CASH, BANKAK, CREDIT)
}

object LicenseStatus {
    const val TRIAL = "TRIAL"
    const val ACTIVE = "ACTIVE"
    const val LOCKED = "LOCKED"
    const val EXPIRED = "EXPIRED"

    fun labelAr(status: String): String = when (status) {
        ACTIVE -> "مفعّل مدى الحياة"
        LOCKED -> "مغلق إدارياً"
        EXPIRED -> "انتهت التجربة"
        else -> "تجربة مجانية"
    }
}

object LicensePlans {
    const val TRIAL = "TRIAL"
    const val STANDARD_LIFETIME = "STANDARD_LIFETIME"
    const val PRO_LIFETIME = "PRO_LIFETIME"
    const val CUSTOM_APP = "CUSTOM_APP"

    fun labelAr(plan: String): String = when (plan) {
        STANDARD_LIFETIME -> "امتلاك دائم (أساسي)"
        PRO_LIFETIME -> "امتلاك دائم (متقدم)"
        CUSTOM_APP -> "نسخة مخصصة بهوية الشركة"
        else -> "تجربة مجانية 14 يوم"
    }

    val paidPlans = listOf(STANDARD_LIFETIME, PRO_LIFETIME, CUSTOM_APP)
}

data class LicenseRecord(
    val companyId: String = "",
    val companyName: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val ownerName: String = "",
    val status: String = LicenseStatus.TRIAL,
    val planType: String = LicensePlans.TRIAL,
    val trialEndsAtMillis: Long = 0L,
    val activatedAtMillis: Long = 0L,
    val bankakRef: String = "",
    val amountPaidSdg: Double = 0.0,
    val amountPaidUsd: Double = 0.0,
    val notes: String = ""
) {
    val isActiveLifetime: Boolean get() = status == LicenseStatus.ACTIVE
    val isLockedByAdmin: Boolean get() = status == LicenseStatus.LOCKED
    fun remainingDays(nowMillis: Long = System.currentTimeMillis()): Long {
        if (isActiveLifetime || trialEndsAtMillis <= 0L) return TRIAL_DURATION_DAYS
        val diff = trialEndsAtMillis - nowMillis
        if (diff <= 0L) return 0L
        return ((diff + 86_399_999L) / 86_400_000L).coerceAtLeast(1L)
    }
    fun isExpiredOrLocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isActiveLifetime) return false
        if (isLockedByAdmin || status == LicenseStatus.EXPIRED) return true
        return trialEndsAtMillis > 0L && nowMillis > trialEndsAtMillis
    }
}

data class PlatformSalesConfig(
    val founderWhatsapp: String = "",
    val bankakAccountInfo: String = "",
    val pricingNote: String = "امتلاك دائم لمرة واحدة عبر بنكك"
)

fun fmtNum(value: Double): String =
    NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (value % 1.0 == 0.0) 0 else 2
    }.format(value)

fun fmtUsd(value: Double): String {
    val formatted = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }.format(value)
    return "$$formatted"
}

fun fmtCurrency(value: Double, currencyCode: String): String = when (CurrencyCodes.normalizeAny(currencyCode)) {
    CurrencyCodes.USD -> fmtUsd(value)
    CurrencyCodes.EGP -> "${fmtNum(value)} ج.م"
    else -> "${fmtNum(value)} ج.س"
}
