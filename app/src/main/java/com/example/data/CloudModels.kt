package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import java.text.SimpleDateFormat
import java.util.Locale

object CompanyRole {
    const val ADMIN = "ADMIN"
    const val CEO = "CEO"
    const val SALESMAN = "SALESMAN"

    fun labelAr(role: String): String = when (role) {
        CEO, ADMIN -> "أدمن"
        else -> "أدمن"
    }
}

@Keep
@IgnoreExtraProperties
data class UserCompanyMembership(
    @DocumentId val docId: String = "",
    val companyId: String = "",
    val companyName: String = "",
    val role: String = CompanyRole.ADMIN,
    val inviteCode: String = "",
    val ceoUid: String = "",
    @get:PropertyName("isActive")
    @PropertyName("isActive")
    val isActive: Boolean = true,
    val joinedAt: Timestamp? = null
) {
    /** All active members share full Admin access. */
    val isCeo: Boolean get() = isActive
}

@Keep
@IgnoreExtraProperties
data class CompanyDoc(
    @DocumentId val docId: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val exchangeRate: Double = DEFAULT_USD_RATE,
    val egpExchangeRate: Double = DEFAULT_EGP_RATE,
    val baseCurrency: String = CurrencyCodes.USD,
    val expiryAlertDays: Int = DEFAULT_EXPIRY_ALERT_DAYS,
    val currency: String = "SDG",
    val ownerUid: String = "",
    val logoDataUrl: String = "",
    val primaryColorHex: String = "",
    val accentColorHex: String = "",
    val bankakAccountNumber: String = "",
    val bankakAccountName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InviteCodeDoc(
    @DocumentId val code: String = "",
    val companyId: String = "",
    val companyName: String = "",
    val ownerUid: String = "",
    @get:PropertyName("isActive")
    @PropertyName("isActive")
    val isActive: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanyMember(
    @DocumentId val docId: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = CompanyRole.ADMIN,
    @get:PropertyName("isActive")
    @PropertyName("isActive")
    val isActive: Boolean = true,
    val inviteCode: String = "",
    val joinedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isCeo: Boolean get() = role == CompanyRole.CEO
}

@Keep
@IgnoreExtraProperties
data class CloudProduct(
    @DocumentId val docId: String = "",
    val code: String = "",
    val name: String = "",
    val category: String = "",
    val manualQty: Long = 0L,
    val soldQty: Long = 0L,
    val reorderLevel: Long = 0L,
    val sellSdg: Double = 0.0,
    val sellUsd: Double? = null,
    val expiryDate: String = "",
    val ceoUid: String = "",
    val updatedAt: Timestamp? = null
) {
    fun toProduct(
        costUsd: Double = 0.0,
        liveRate: Double = DEFAULT_USD_RATE,
        costCurrency: String = CurrencyCodes.USD,
        costAmount: Double = costUsd
    ): Product {
        val resolvedSellUsd = sellUsd?.takeIf { it > 0.0 }
            ?: if (liveRate > 0.0) sellSdg / liveRate else 0.0
        val resolvedSellSdg = if (sellSdg > 0.0) {
            sellSdg
        } else if (sellUsd != null && sellUsd > 0.0 && liveRate > 0.0) {
            sellUsd * liveRate
        } else {
            0.0
        }
        val normCurrency = CurrencyCodes.normalizeForeign(costCurrency)
        val resolvedAmount = if (costAmount > 0.0) costAmount else costUsd
        return Product(
            code = code.ifBlank { docId },
            name = name,
            category = category,
            manualQty = manualQty.toInt(),
            soldQty = soldQty.toInt(),
            reorderLevel = reorderLevel.toInt(),
            costEgp = costUsd,
            sellSdg = resolvedSellSdg,
            costUsd = costUsd,
            sellUsd = resolvedSellUsd,
            costCurrency = normCurrency,
            costAmount = resolvedAmount,
            expiryDate = ExpiryDateUtils.normalize(expiryDate)
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudProductCost(
    @DocumentId val docId: String = "",
    val code: String = "",
    val costEgp: Double = 0.0,
    val costUsd: Double? = null,
    val costCurrency: String? = null,
    val costAmount: Double? = null,
    val ceoUid: String = "",
    val updatedAt: Timestamp? = null
) {
    val effectiveCostUsd: Double get() = costUsd?.takeIf { it >= 0.0 } ?: costEgp
    val effectiveCostCurrency: String get() = CurrencyCodes.normalizeForeign(costCurrency)
    val effectiveCostAmount: Double get() = costAmount?.takeIf { it >= 0.0 } ?: effectiveCostUsd
}

@Keep
@IgnoreExtraProperties
data class CloudCustomer(
    @DocumentId val docId: String = "",
    val name: String = "",
    val phone: String = "",
    val notes: String = "",
    val createdByUid: String = "",
    val ceoUid: String = "",
    @get:PropertyName("isDeleted")
    @PropertyName("isDeleted")
    val isDeleted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toRecord(): CustomerRecord = CustomerRecord(
        docId = docId,
        name = name,
        phone = phone,
        notes = notes
    )
}

@Keep
@IgnoreExtraProperties
data class CloudCustomerPayment(
    @DocumentId val docId: String = "",
    val customerName: String = "",
    val invoiceNo: String? = null,
    val amountUsd: Double = 0.0,
    val amountSdg: Double = 0.0,
    val paymentCurrency: String = "SDG",
    val exchangeRateUsed: Double = DEFAULT_USD_RATE,
    val method: String = PaymentMethods.BANKAK,
    val bankakRef: String? = null,
    val date: String = "",
    val note: String? = null,
    val ceoUid: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val createdAt: Timestamp? = null
) {
    fun toModel(): CustomerPayment = CustomerPayment(
        docId = docId,
        customerName = customerName,
        invoiceNo = invoiceNo.orEmpty(),
        amountUsd = amountUsd,
        amountSdg = amountSdg,
        paymentCurrency = paymentCurrency,
        exchangeRateUsed = exchangeRateUsed,
        method = method,
        bankakRef = bankakRef.orEmpty(),
        date = date,
        note = note.orEmpty(),
        createdByName = createdByName
    )
}

@Keep
@IgnoreExtraProperties
data class CloudInvoiceLine(
    val code: String = "",
    val name: String = "",
    val qty: Long = 0L,
    val unitSellSdg: Double = 0.0,
    val unitSellUsd: Double? = null
)

@Keep
@IgnoreExtraProperties
data class CloudInvoiceCost(
    @DocumentId val docId: String = "",
    val totalCostSdg: Double = 0.0,
    val netProfitSdg: Double = 0.0,
    val ceoUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudInvoice(
    @DocumentId val docId: String = "",
    val invoiceNo: String = "",
    val date: String = "",
    val customerName: String = "",
    val customerPhone: String? = null,
    val paymentStatus: String = PaymentMethods.CASH,
    val discountSdg: Double = 0.0,
    val exchangeRateSnapshot: Double = DEFAULT_USD_RATE,
    val invoiceType: String = InvoiceTypes.FINAL,
    val lines: List<CloudInvoiceLine> = emptyList(),
    val subtotalSdg: Double = 0.0,
    val netTotalSdg: Double = 0.0,
    val subtotalUsd: Double? = null,
    val discountUsd: Double? = null,
    val netTotalUsd: Double? = null,
    val paidAmountUsd: Double? = null,
    val paidAmountSdg: Double? = null,
    val bankakRef: String? = null,
    val invoiceCurrency: String? = null,
    val referenceCurrency: String? = null,
    val referenceRateSnapshot: Double? = null,
    val subtotalRef: Double? = null,
    val discountRef: Double? = null,
    val netTotalRef: Double? = null,
    val paidAmountRef: Double? = null,
    val companyId: String = "",
    val ceoUid: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    @get:PropertyName("isDeleted")
    @PropertyName("isDeleted")
    val isDeleted: Boolean = false,
    val deletedAt: Timestamp? = null,
    val deletedByUid: String? = null,
    val deletedByName: String? = null,
    val restoredAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toInvoice(
        isCeo: Boolean,
        productCostsUsd: Map<String, Double>,
        costSnapshot: CloudInvoiceCost?
    ): Invoice {
        val safeRate = if (exchangeRateSnapshot > 0.0) exchangeRateSnapshot else DEFAULT_USD_RATE
        val mappedLines = lines.map { line ->
            val unitCostUsd = if (isCeo) productCostsUsd[line.code] ?: 0.0 else 0.0
            val unitCostSdg = if (isCeo) {
                if (unitCostUsd > 0.0) unitCostUsd * safeRate
                else if (costSnapshot != null && subtotalSdg > 0.0) {
                    (line.unitSellSdg / subtotalSdg) * costSnapshot.totalCostSdg
                } else 0.0
            } else 0.0
            val resolvedUnitSellUsd = line.unitSellUsd?.takeIf { it > 0.0 }
                ?: if (safeRate > 0.0) line.unitSellSdg / safeRate else 0.0
            InvoiceLine(
                code = line.code,
                name = line.name,
                qty = line.qty.toInt(),
                unitSellSdg = line.unitSellSdg,
                unitCostSdg = unitCostSdg,
                unitSellUsd = resolvedUnitSellUsd,
                unitCostUsd = unitCostUsd
            )
        }

        val deletedLabel = deletedAt?.toDate()?.let { d ->
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(d)
        }.orEmpty()

        val computedTotalCost = mappedLines.sumOf { it.lineCostSdg }
        val finalCostOverride = if (isCeo && costSnapshot != null && computedTotalCost <= 0.0) {
            costSnapshot.totalCostSdg
        } else {
            null
        }

        val resolvedSubtotalUsd = subtotalUsd?.takeIf { it >= 0.0 }
            ?: (subtotalSdg / safeRate)
        val resolvedDiscountUsd = discountUsd?.takeIf { it >= 0.0 }
            ?: (discountSdg / safeRate)
        val resolvedNetUsd = netTotalUsd?.takeIf { it >= 0.0 }
            ?: (resolvedSubtotalUsd - resolvedDiscountUsd).coerceAtLeast(0.0)

        val resolvedRefCurrency = CurrencyCodes.normalizeForeign(referenceCurrency)
        val resolvedInvoiceCurrency = when {
            !invoiceCurrency.isNullOrBlank() -> CurrencyCodes.normalizeAny(invoiceCurrency)
            paymentStatus == PaymentMethods.CREDIT -> resolvedRefCurrency
            else -> CurrencyCodes.SDG
        }

        return Invoice(
            invoiceNo = invoiceNo,
            date = date,
            customerName = customerName,
            paymentStatus = paymentStatus,
            discountSdg = discountSdg,
            exchangeRateSnapshot = safeRate,
            invoiceType = invoiceType,
            lines = mappedLines,
            docId = docId,
            createdByUid = createdByUid,
            createdByName = createdByName,
            isDeleted = isDeleted,
            deletedAtLabel = deletedLabel,
            deletedByName = deletedByName.orEmpty(),
            costOverrideSdg = finalCostOverride,
            showFinancials = isCeo,
            customerPhone = customerPhone.orEmpty(),
            subtotalUsd = resolvedSubtotalUsd,
            discountUsd = resolvedDiscountUsd,
            netTotalUsd = resolvedNetUsd,
            paidAmountUsd = paidAmountUsd ?: 0.0,
            paidAmountSdg = paidAmountSdg ?: 0.0,
            bankakRef = bankakRef.orEmpty(),
            invoiceCurrency = resolvedInvoiceCurrency,
            referenceCurrency = resolvedRefCurrency,
            referenceRateSnapshot = referenceRateSnapshot ?: 0.0,
            subtotalRef = subtotalRef ?: 0.0,
            discountRef = discountRef ?: 0.0,
            netTotalRef = netTotalRef ?: 0.0,
            paidAmountRef = paidAmountRef ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudLicenseRecord(
    @DocumentId val docId: String = "",
    val companyId: String = "",
    val companyName: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val ownerName: String = "",
    val status: String = LicenseStatus.TRIAL,
    val planType: String = LicensePlans.TRIAL,
    val trialEndsAt: Timestamp? = null,
    val activatedAt: Timestamp? = null,
    val bankakRef: String? = null,
    val amountPaidSdg: Double? = null,
    val amountPaidUsd: Double? = null,
    val notes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toModel(): LicenseRecord = LicenseRecord(
        companyId = companyId.ifBlank { docId },
        companyName = companyName,
        ownerUid = ownerUid,
        ownerEmail = ownerEmail,
        ownerName = ownerName,
        status = status,
        planType = planType,
        trialEndsAtMillis = trialEndsAt?.toDate()?.time ?: 0L,
        activatedAtMillis = activatedAt?.toDate()?.time ?: 0L,
        bankakRef = bankakRef.orEmpty(),
        amountPaidSdg = amountPaidSdg ?: 0.0,
        amountPaidUsd = amountPaidUsd ?: 0.0,
        notes = notes.orEmpty()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudPlatformSalesConfig(
    @DocumentId val docId: String = "",
    val founderWhatsapp: String = "",
    val bankakAccountInfo: String = "",
    val pricingNote: String = "امتلاك دائم لمرة واحدة عبر بنكك"
) {
    fun toModel(): PlatformSalesConfig = PlatformSalesConfig(
        founderWhatsapp = founderWhatsapp,
        bankakAccountInfo = bankakAccountInfo,
        pricingNote = pricingNote
    )
}
