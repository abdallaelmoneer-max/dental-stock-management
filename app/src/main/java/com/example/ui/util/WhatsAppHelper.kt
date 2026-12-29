package com.example.ui.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.CustomerDebtSummary
import com.example.data.Invoice
import com.example.data.LicenseRecord
import com.example.data.PaymentMethods
import com.example.data.fmtNum
import com.example.data.fmtUsd
import java.net.URLEncoder

data class SalesTemplate(
    val id: String,
    val title: String,
    val stage: String,
    val body: (companyName: String, ownerName: String, daysLeft: Long) -> String
)

object WhatsAppHelper {

    /** Normalizes Sudanese & international phone numbers for https://wa.me/ links. */
    fun sanitizePhoneForWhatsApp(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        return when {
            digits.startsWith("00") -> digits.removePrefix("00")
            digits.startsWith("249") && digits.length >= 12 -> digits
            digits.startsWith("0") && digits.length == 10 -> "249${digits.removePrefix("0")}"
            digits.length == 9 && (digits.startsWith("9") || digits.startsWith("1")) -> "249$digits"
            else -> digits
        }
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val cleanPhone = sanitizePhoneForWhatsApp(phone)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (cleanPhone.isNotBlank()) {
            "https://wa.me/$cleanPhone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(Intent.createChooser(fallback, "إرسال عبر واتساب").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }.onFailure {
                Toast.makeText(context, "تعذر فتح واتساب على هذا الجهاز", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "تم النسخ إلى الحافظة", Toast.LENGTH_SHORT).show()
    }

    fun buildInvoiceMessage(
        inv: Invoice,
        companyName: String,
        liveRate: Double
    ): String {
        val brand = companyName.trim().ifBlank { "DentStock" }
        val isProforma = inv.isProforma
        val isCredit = inv.paymentStatus == PaymentMethods.CREDIT
        val showUsd = isCredit
        val header = if (isProforma) "فاتورة مبدئية (عرض سعر)" else "فاتورة مبيعات"
        val effectiveRate = if (liveRate > 0.0) liveRate else inv.exchangeRateSnapshot
        val subtotalSdg = inv.effectiveSubtotalUsd * effectiveRate
        val discountSdg = inv.effectiveDiscountUsd * effectiveRate
        val totalSdg = inv.effectiveNetTotalUsd * effectiveRate
        return buildString {
            appendLine("*$brand*")
            appendLine("$header: ${inv.invoiceNo}")
            appendLine("التاريخ: ${inv.date}")
            appendLine("العميل: ${inv.customerName}")
            appendLine("${if (isProforma) "الدفع المقترح" else "طريقة الدفع"}: ${inv.paymentStatus}")
            if (inv.bankakRef.isNotBlank()) {
                appendLine("رقم عملية بنكك: ${inv.bankakRef}")
            }
            appendLine("━━━━━━━━━━━━━━")
            inv.lines.forEachIndexed { idx, line ->
                val uUsd = line.resolvedUnitSellUsd(inv.exchangeRateSnapshot)
                val lineText = if (showUsd) {
                    fmtUsd(uUsd * line.qty)
                } else {
                    "${fmtNum(uUsd * line.qty * effectiveRate)} ج.س"
                }
                appendLine("${idx + 1}. ${line.name} ×${line.qty} = $lineText")
            }
            appendLine("━━━━━━━━━━━━━━")
            if (showUsd) {
                if (inv.effectiveDiscountUsd > 0.0) {
                    appendLine("الإجمالي قبل الخصم: ${fmtUsd(inv.effectiveSubtotalUsd)}")
                    appendLine("الخصم: ${fmtUsd(inv.effectiveDiscountUsd)}")
                }
                appendLine("*الصافي النهائي: ${fmtUsd(inv.effectiveNetTotalUsd)}*")
                if (isProforma) {
                    appendLine("المعادل للتحويل الفوري اليوم عبر بنكك: ${fmtNum(totalSdg)} ج.س")
                }
                if (isCredit && inv.remainingUsd > 0.01) {
                    appendLine("المدفوع: ${fmtUsd(inv.paidAmountUsd)}")
                    appendLine("المتبقي آجل: *${fmtUsd(inv.remainingUsd)}*")
                }
            } else {
                if (discountSdg > 0.0) {
                    appendLine("الإجمالي قبل الخصم: ${fmtNum(subtotalSdg)} ج.س")
                    appendLine("الخصم: ${fmtNum(discountSdg)} ج.س")
                }
                appendLine("*الصافي النهائي: ${fmtNum(totalSdg)} ج.س*")
            }
            if (isProforma && isCredit) {
                appendLine("ملاحظة: هذه فاتورة مبدئية (عرض سعر) بنظام الآجل ومُسعّرة بالدولار وتُسوّى بسعر الصرف يوم السداد.")
            } else if (isProforma) {
                appendLine("ملاحظة: هذه فاتورة مبدئية (عرض سعر) للعلم والتسعير فقط ولم يُخصم من المخزون بعد.")
            } else if (isCredit) {
                appendLine("ملاحظة: الرصيد المتبقي مسجل كذمة آجلة بالدولار وتُسوّى بسعر الصرف يوم السداد.")
            }
            append("شكراً لتعاملكم معنا — $brand")
        }
    }

    fun buildDebtReminderMessage(
        summary: CustomerDebtSummary,
        companyName: String,
        liveRate: Double
    ): String {
        val brand = companyName.trim().ifBlank { "DentStock" }
        val totalCreditSdg = summary.totalCreditUsd * liveRate
        val totalPaidSdg = summary.totalPaidUsd * liveRate
        val remainingSdg = summary.remainingSdg(liveRate)
        return buildString {
            appendLine("السلام عليكم د./ ${summary.customerName}،")
            appendLine("تحية طيبة من *$brand* 🦷")
            appendLine()
            appendLine("تذكير لطيف بكشف الحساب الآجل:")
            appendLine("• إجمالي الآجل: ${fmtNum(totalCreditSdg)} ج.س")
            appendLine("• إجمالي المسدد: ${fmtNum(totalPaidSdg)} ج.س")
            appendLine("• *الرصيد المتبقي: ${fmtNum(remainingSdg)} ج.س*")
            appendLine()
            appendLine("يمكنكم التحويل عبر تطبيق *بنكك* وإرسال إشعار التحويل.")
            append("شاكرين تعاونكم المستمر — $brand")
        }
    }

    fun buildActivationRequestMessage(
        companyName: String,
        companyId: String,
        ownerEmail: String,
        ownerName: String,
        selectedPlanLabel: String = ""
    ): String = buildString {
        appendLine("السلام عليكم فريق *DentStock*،")
        appendLine("أرغب في تفعيل النسخة الكاملة (امتلاك دائم لمرة واحدة) لشركتي عبر بنكك.")
        if (selectedPlanLabel.isNotBlank()) {
            appendLine("• الباقة المطلوبة: *$selectedPlanLabel*")
        }
        appendLine()
        appendLine("• اسم الشركة: $companyName")
        appendLine("• معرّف الشركة: $companyId")
        if (ownerName.isNotBlank()) appendLine("• الاسم: $ownerName")
        if (ownerEmail.isNotBlank()) appendLine("• البريد الإلكتروني: $ownerEmail")
        append("أرجو تزويدي بالتفاصيل والأسعار وبيانات حساب بنكك للتفعيل الفوري.")
    }

    val salesTemplates: List<SalesTemplate> = listOf(
        SalesTemplate(
            id = "day1",
            title = "اليوم 1 — ترحيب وإعداد",
            stage = "ترحيب"
        ) { company, owner, _ ->
            buildString {
                appendLine("أهلاً أ. $owner 👋")
                appendLine("مبروك انضمام *$company* لتجربة *DentStock* المجانية لمدة 14 يوم 🦷")
                appendLine("النصيحة الأولى للبدء خلال 5 دقائق:")
                appendLine("1️⃣ اضبط سعر صرف الدولار اليوم")
                appendLine("2️⃣ أضف أهم 10 أصناف بسعرها بالدولار")
                appendLine("3️⃣ جرّب إرسال أول فاتورة واتساب لعيادة")
                append("أنا موجود لأي مساعدة في أي وقت.")
            }
        },
        SalesTemplate(
            id = "day7",
            title = "اليوم 7 — متابعة الذمم",
            stage = "قيمة"
        ) { company, owner, days ->
            buildString {
                appendLine("السلام عليكم أ. $owner،")
                appendLine("كيف ماشية تجربة *DentStock* مع فريق *$company*؟ متبقي $days يوم.")
                appendLine("أكثر ميزة بتوفر على شركات الأسنان هي *تثبيت الآجل بالدولار* — بمجرد تعديل سعر السوق، كل الذمم ومبالغ بنكك تتحدث تلقائياً بدون خسارة فرق صرف.")
                append("تحب أرسل ليك شرح سريع لكشف الحساب والتذكير عبر واتساب؟")
            }
        },
        SalesTemplate(
            id = "day12",
            title = "اليوم 12 — قبل الانتهاء بيومين",
            stage = "إغلاق"
        ) { company, owner, days ->
            buildString {
                appendLine("تحية طيبة أ. $owner،")
                appendLine("تنبيه لطيف: متبقي *$days يوم* فقط على الفترة التجريبية لـ *$company* في *DentStock*.")
                appendLine("بياناتك ومخزونك وفواتيرك محفوظة بالكامل ولن يضيع منها أي شيء.")
                appendLine("للتحويل إلى *امتلاك دائم لمرة واحدة* (بدون اشتراك شهري أو سنوي) عبر بنكك والتفعيل الفوري بضغطة زر — راسلني هنا وأرسل لك بيانات التحويل.")
            }
        },
        SalesTemplate(
            id = "day14",
            title = "اليوم 14 — رسالة التفعيل النهائي",
            stage = "تفعيل"
        ) { company, owner, _ ->
            buildString {
                appendLine("السلام عليكم أ. $owner،")
                appendLine("انتهت الفترة التجريبية لـ *$company* في *DentStock*، وكل بياناتك محفوظة بأمان.")
                appendLine("فقط حوّل قيمة الباقة لمرة واحدة عبر *بنكك* وأرسل الإشعار هنا، وخلال دقائق يتم التفعيل الدائم مدى الحياة لتطبيق الأندرويد والويب معاً.")
            }
        },
        SalesTemplate(
            id = "obj_net",
            title = "رد: الإنترنت ضعيف عندنا",
            stage = "اعتراض"
        ) { _, _, _ ->
            "الميزة في DentStock إنه مصمم للسودان: يشتغل دون إنترنت ويحفظ الفواتير والمخزون محلياً على الجهاز، وبمجرد رجوع الشبكة يزامن كل شيء تلقائياً مع الويب والأدمنز الثانيين."
        },
        SalesTemplate(
            id = "obj_price",
            title = "رد: ليه امتلاك مرة واحدة؟",
            stage = "اعتراض"
        ) { _, _, _ ->
            "بدل ما تدفع اشتراك شهري أو سنوي وتخاف التطبيق يقفل عليك، في DentStock تدفع مرة واحدة عبر بنكك وتمتلك نسختك على الأندرويد والويب مدى الحياة مع تسعير وآجل بالدولار يحمي رأس مالك من تغير الصرف."
        }
    )

    fun buildLicenseFollowUpMessage(record: LicenseRecord, template: SalesTemplate): String {
        val owner = record.ownerName.ifBlank { "الكريم" }
        val company = record.companyName.ifBlank { "شركتكم" }
        val days = record.remainingDays()
        return template.body(company, owner, days)
    }
}
