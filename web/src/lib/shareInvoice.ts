import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  fmtCurrency,
  fmtNum,
  getInvoiceForeignDiscount,
  getInvoiceForeignRemaining,
  getInvoiceForeignSubtotal,
  getInvoiceForeignTotal,
  getInvoiceLineDisplayAmount,
  getInvoiceLiveSdg,
  PaymentMethods,
  type CustomerDebtSummary,
  type Invoice,
} from "../types/models";

export function sanitizePhoneForWhatsApp(raw: string): string {
  const digits = raw.replace(/\D+/g, "");
  if (!digits) return "";
  if (digits.startsWith("00")) return digits.slice(2);
  if (digits.startsWith("249") && digits.length >= 12) return digits;
  if (digits.startsWith("0") && digits.length === 10) return `249${digits.slice(1)}`;
  if ((digits.startsWith("9") || digits.startsWith("1")) && digits.length === 9) {
    return `249${digits}`;
  }
  return digits;
}

export function openWhatsApp(phone: string, message: string): void {
  const cleaned = sanitizePhoneForWhatsApp(phone);
  const encoded = encodeURIComponent(message);
  const url = cleaned
    ? `https://wa.me/${cleaned}?text=${encoded}`
    : `https://wa.me/?text=${encoded}`;
  window.open(url, "_blank", "noopener,noreferrer");
}

export function buildInvoiceShareText(
  inv: Invoice,
  companyName: string,
  liveRate: number,
  egpRate = DEFAULT_EGP_RATE
): string {
  const brand = companyName.trim() || "DentStock";
  const isProforma = inv.isProforma;
  const isCredit = !isProforma && inv.paymentStatus === PaymentMethods.CREDIT;
  const currency = inv.invoiceCurrency;
  const isForeign = currency !== "SDG";
  const header = isProforma ? "عرض سعر / فاتورة مبدئية" : "فاتورة مبيعات";
  const rate = liveRate > 0 ? liveRate : inv.exchangeRateSnapshot;
  const safeEgpRate = egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
  const currLabel = CurrencyCodes.labelAr(currency);
  const subForeign = getInvoiceForeignSubtotal(inv, rate, safeEgpRate);
  const discForeign = getInvoiceForeignDiscount(inv, rate, safeEgpRate);
  const netForeign = getInvoiceForeignTotal(inv, rate, safeEgpRate);
  const netSdg = getInvoiceLiveSdg(inv, rate, safeEgpRate);
  const subSdg = inv.subtotalSdg > 0 ? inv.subtotalSdg : inv.subtotalUsd * rate;
  const discSdg = inv.discountSdg > 0 ? inv.discountSdg : inv.discountUsd * rate;

  const lines: string[] = [
    brand,
    `${header}: ${inv.invoiceNo}`,
    `التاريخ: ${inv.date}`,
    `العميل: ${inv.customerName}`,
    isProforma ? `عملة العرض: ${currLabel}` : `طريقة الدفع: ${inv.paymentStatus}`,
    "━━━━━━━━━━━━━━━━━━",
  ];
  inv.lines.forEach((line, idx) => {
    const amount = getInvoiceLineDisplayAmount(inv, line, rate, safeEgpRate);
    lines.push(`${idx + 1}. ${line.name} ×${line.qty} = ${fmtCurrency(amount, currency)}`);
  });
  lines.push("━━━━━━━━━━━━━━━━━━");
  if (isForeign) {
    lines.push(`الإجمالي قبل الخصم: ${fmtCurrency(subForeign, currency)}`);
    if (discForeign > 0) {
      lines.push(`الخصم: ${fmtCurrency(discForeign, currency)}`);
    }
    lines.push(`الصافي النهائي: ${fmtCurrency(netForeign, currency)}`);
    if (isProforma) {
      lines.push(`المعادل للتحويل الفوري اليوم عبر بنكك: ${fmtNum(netSdg)} ج.س`);
    }
    const remForeign = getInvoiceForeignRemaining(inv, rate, safeEgpRate);
    if (isCredit && remForeign > 0.01) {
      const paidForeign = Math.max(0, netForeign - remForeign);
      lines.push(`المدفوع مقدماً: ${fmtCurrency(paidForeign, currency)}`);
      lines.push(`المتبقي آجل: ${fmtCurrency(remForeign, currency)}`);
    }
  } else {
    lines.push(`الإجمالي قبل الخصم: ${fmtNum(subSdg)} ج.س`);
    if (discSdg > 0) {
      lines.push(`الخصم: ${fmtNum(discSdg)} ج.س`);
    }
    lines.push(`الصافي النهائي: ${fmtNum(netSdg)} ج.س`);
  }
  if (!isProforma && inv.bankakRef) {
    lines.push(`رقم عملية بنكك: ${inv.bankakRef}`);
  }
  if (isProforma) {
    lines.push("ملاحظة: هذه فاتورة مبدئية (عرض سعر) للعلم والتسعير فقط ولم يُخصم من المخزون.");
  } else if (isCredit) {
    lines.push(`ملاحظة: الرصيد المتبقي مسجل كدين آجل (${currLabel}) ويُسوّى بسعر الصرف يوم السداد.`);
  }
  lines.push("شكراً لتعاملكم معنا • DentStock");
  return lines.join("\n");
}

export function buildDebtReminderMessage(
  summary: CustomerDebtSummary,
  companyName: string,
  liveRate: number,
  bankakAccountName?: string,
  bankakAccountNumber?: string
): string {
  const brand = companyName.trim() || "DentStock";
  const sdgEq = summary.remainingUsd * Math.max(0, liveRate);
  const lines = [
    `السلام عليكم ${summary.customerName}،`,
    `تذكير ودي من ${brand} بخصوص الرصيد الآجل:`,
    "━━━━━━━━━━━━━━━━━━",
    `إجمالي الرصيد المتبقي: ${fmtNum(sdgEq)} ج.س`,
  ];
  if (bankakAccountNumber?.trim()) {
    lines.push(
      `التحويل عبر بنكك: ${bankakAccountNumber.trim()}${bankakAccountName?.trim() ? ` (${bankakAccountName.trim()})` : ""}`
    );
  }
  lines.push("يرجى إرسال إشعار التحويل أو رقم العملية بعد السداد لتحديث الحساب فوراً.");
  lines.push("شكراً لتعاونكم الدائم معنا!");
  return lines.join("\n");
}

export function buildActivationRequestMessage(params: {
  companyName: string;
  companyId: string;
  ownerEmail: string;
  selectedPlanLabel?: string;
  bankakRef?: string;
}): string {
  const lines = [
    "السلام عليكم فريق DentStock،",
    "أرغب في تفعيل ترخيص النظام (تملّك مدى الحياة).",
  ];
  if (params.selectedPlanLabel?.trim()) {
    lines.push(`الباقة المطلوبة: ${params.selectedPlanLabel.trim()}`);
  }
  lines.push(
    `اسم الشركة: ${params.companyName || "غير محدد"}`,
    `معرف الشركة: ${params.companyId}`,
    `البريد الإلكتروني: ${params.ownerEmail}`
  );
  if (params.bankakRef?.trim()) {
    lines.push(`رقم عملية بنكك: ${params.bankakRef.trim()}`);
  }
  lines.push("أرجو تزويدي بالتفاصيل والأسعار وبيانات حساب بنكك للتفعيل الفوري.");
  return lines.join("\n");
}

export const salesTemplates = [
  {
    id: "day1",
    title: "اليوم 1 — رسالة ترحيب وتجربة",
    text: "أهلاً بك! تم تفعيل نسختك التجريبية المجانية لمدة 14 يوماً من DentStock لإدارة مستلزمات الأسنان.\n• تسعيرة وآجل مثبّت بالدولار ($) مع تحويل تلقائي بسعر السوق اليومي\n• فواتير وتذكيرات واتساب بضغطة واحدة\n• يعمل بدون إنترنت ويتزامن تلقائياً مع الكمبيوتر والهاتف.",
  },
  {
    id: "day7",
    title: "اليوم 7 — متابعة منتصف التجربة",
    text: "السلام عليكم، كيف كانت تجربتكم مع DentStock خلال الأسبوع الأول؟ هل واجهتم أي صعوبة في إدخال الأصناف أو تسجيل المديونيات بالدولار؟ أنا جاهز لمساعدتكم وتخصيص النظام لطريقة عملكم.",
  },
  {
    id: "day12",
    title: "اليوم 12 — تنبيه قبل انتهاء التجربة",
    text: "تحية طيبة! تبقّى يومان فقط على انتهاء الفترة التجريبية لنظام DentStock. لضمان عدم توقف الفواتير وحماية حسابات العملاء والمخزون، يمكنكم تفعيل نسخة التملّك مدى الحياة دفعة واحدة عبر بنكك.",
  },
  {
    id: "day14",
    title: "اليوم 14 — عرض التفعيل الفوري",
    text: "انتهت الفترة التجريبية لنظام DentStock، وكل بياناتكم محفوظة بأمان تام. لتفعيل الملكية الكاملة مدى الحياة (أندرويد + ويب) راسلوني برقم عملية بنكك وسيتم التفعيل فوراً خلال دقيقة.",
  },
  {
    id: "obj_price",
    title: "رد على اعتراض السعر",
    text: "القيمة تُدفع مرة واحدة مدى الحياة بدون اشتراكات شهرية! فرق سعر صرف واحد على فاتورة آجل محمية بالدولار يغطي قيمة النظام بالكامل ويحمي رأس مالك من تقلبات السوق.",
  },
  {
    id: "obj_net",
    title: "رد على اعتراض ضعف الإنترنت",
    text: "تم تصميم DentStock خصيصاً لبيئة السودان؛ يعمل أوفلاين بالكامل، تحفظ فواتيرك ومبيعاتك على الجهاز، وبمجرد توفر الشبكة تتم المزامنة تلقائياً مع كل الشركاء والموقع.",
  },
];

export async function shareTextSmart(
  title: string,
  text: string
): Promise<"shared" | "copied"> {
  if (typeof navigator !== "undefined" && typeof navigator.share === "function") {
    try {
      await navigator.share({ title, text });
      return "shared";
    } catch (err) {
      if (err instanceof DOMException && err.name === "AbortError") {
        return "shared";
      }
    }
  }
  await navigator.clipboard.writeText(text);
  return "copied";
}
