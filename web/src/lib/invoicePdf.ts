import html2canvas from "html2canvas";
import { jsPDF } from "jspdf";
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
  InvoiceTypes,
  PaymentMethods,
  type Invoice,
} from "../types/models";
import { openWhatsApp } from "./shareInvoice";

function escapeHtml(raw: string): string {
  return raw
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function mixWithWhite(hex: string, ratio: number): string {
  const m = /^#([0-9a-fA-F]{6})$/.exec(hex.trim());
  if (!m) return "#EEF3F8";
  const r = Math.round(parseInt(m[1].slice(0, 2), 16) * (1 - ratio) + 255 * ratio);
  const g = Math.round(parseInt(m[1].slice(2, 4), 16) * (1 - ratio) + 255 * ratio);
  const b = Math.round(parseInt(m[1].slice(4, 6), 16) * (1 - ratio) + 255 * ratio);
  return `rgb(${r}, ${g}, ${b})`;
}

export interface InvoicePdfOptions {
  inv: Invoice;
  companyName: string;
  logoDataUrl?: string;
  primaryColorHex?: string;
  accentColorHex?: string;
  liveRate: number;
  egpRate?: number;
  customerPhone?: string;
  bankakAccountNumber?: string;
  bankakAccountName?: string;
}

function resolveCompanySlug(name: string): string {
  const cleaned = name
    .trim()
    .replace(/[^a-zA-Z0-9\u0600-\u06FF_-]+/g, "_")
    .replace(/^_+|_+$/g, "")
    .slice(0, 24);
  return cleaned || "Invoice";
}

function buildInvoiceDomNode(opts: InvoicePdfOptions): HTMLDivElement {
  const { inv, liveRate } = opts;
  const isProforma = inv.isProforma;
  const isCredit = !isProforma && inv.paymentStatus === PaymentMethods.CREDIT;
  const currency = inv.invoiceCurrency;
  const isForeign = currency !== "SDG";
  const currencyLabel = CurrencyCodes.symbol(currency);
  const currencyLabelFull = CurrencyCodes.labelAr(currency);
  const safeCompany = opts.companyName.trim() || "فاتورة";
  const primaryHex = /^#[0-9a-fA-F]{6}$/.test(opts.primaryColorHex || "")
    ? opts.primaryColorHex!
    : "#0C4C5E";
  // Unified brand color across both Proforma and Final invoices (only title/badge text & Bankak box differ)
  const activeHex = primaryHex;
  const softActive = mixWithWhite(activeHex, 0.87);
  const rate = liveRate > 0 ? liveRate : inv.exchangeRateSnapshot;
  const safeEgpRate = opts.egpRate && opts.egpRate > 0 ? opts.egpRate : DEFAULT_EGP_RATE;
  const subForeign = getInvoiceForeignSubtotal(inv, rate, safeEgpRate);
  const discForeign = getInvoiceForeignDiscount(inv, rate, safeEgpRate);
  const netForeign = getInvoiceForeignTotal(inv, rate, safeEgpRate);
  const netSdg = getInvoiceLiveSdg(inv, rate, safeEgpRate);
  const subSdg = inv.subtotalSdg > 0 ? inv.subtotalSdg : inv.subtotalUsd * rate;
  const discSdg = inv.discountSdg > 0 ? inv.discountSdg : inv.discountUsd * rate;

  const initials = safeCompany
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0])
    .join("")
    .toUpperCase() || "IN";

  const validLogo =
    opts.logoDataUrl &&
    opts.logoDataUrl.startsWith("data:image/") &&
    opts.logoDataUrl.includes(";base64,")
      ? opts.logoDataUrl
      : "";

  const logoHtml = validLogo
    ? `<img src="${validLogo}" alt="${escapeHtml(safeCompany)}" style="height:68px;max-width:112px;object-fit:contain;border-radius:10px;border:1.5px solid ${activeHex};padding:4px;background:#fff;margin-left:14px;" />`
    : `<div style="background:${activeHex};color:#fff;font-weight:900;font-size:22px;padding:14px 18px;border-radius:12px;margin-left:14px;border:2px solid ${activeHex};">${escapeHtml(initials)}</div>`;

  const noticeHtml = isProforma
    ? `<div style="background:${softActive};border:1.2px solid ${activeHex};color:#0B1C2C;padding:10px 14px;border-radius:10px;margin-bottom:14px;font-size:12px;">
        <b>ملاحظة:</b> هذه فاتورة مبدئية (عرض سعر) للعلم والتسعير فقط ولم يُخصم من المخزون بعد. يرجى التحويل لتأكيد الطلب وإصدار الفاتورة النهائية.
      </div>`
    : isCredit
      ? `<div style="background:#FFF4E0;border:1.2px solid #C87B12;color:#0B1C2C;padding:10px 14px;border-radius:10px;margin-bottom:14px;font-size:12px;">
          <b>تنبيه الآجل:</b> قيمة هذه الفاتورة مسجلة كدين آجل بعملة ${escapeHtml(currencyLabelFull)}، وتُسوّى بسعر الصرف يوم السداد.
        </div>`
      : "";

  const rowsHtml = inv.lines
    .map((l, idx) => {
      const lineTotal = getInvoiceLineDisplayAmount(inv, l, rate, safeEgpRate);
      const unitVal = l.qty > 0 ? lineTotal / l.qty : 0;
      const dir = currency === "USD" ? "ltr" : "rtl";
      return `
      <tr style="background:${idx % 2 === 1 ? "#F8FAFC" : "#FFFFFF"};">
        <td style="border:1px solid #CAD8E4;padding:9px 8px;text-align:right;">${idx + 1}</td>
        <td style="border:1px solid #CAD8E4;padding:9px 8px;text-align:right;direction:ltr;">${escapeHtml(l.code)}</td>
        <td style="border:1px solid #CAD8E4;padding:9px 8px;text-align:right;font-weight:700;">${escapeHtml(l.name)}</td>
        <td style="border:1px solid #CAD8E4;padding:9px 8px;text-align:center;font-weight:700;">${l.qty}</td>
        <td style="border:1px solid #CAD8E4;padding:9px 8px;text-align:left;direction:${dir};">${fmtCurrency(unitVal, currency)}</td>
        <td style="border:1px solid #CAD8E4;padding:9px 8px;text-align:left;font-weight:700;direction:${dir};">${fmtCurrency(lineTotal, currency)}</td>
      </tr>`;
    })
    .join("");

  const remForeign = getInvoiceForeignRemaining(inv, rate, safeEgpRate);
  const paidForeign = Math.max(0, netForeign - remForeign);
  const numDir = currency === "USD" ? "ltr" : "rtl";
  const creditRows =
    isCredit && remForeign > 0.01
      ? `<tr>
          <td style="border:1px solid #CAD8E4;padding:8px 10px;">المدفوع مقدماً (${currencyLabel})</td>
          <td style="border:1px solid #CAD8E4;padding:8px 10px;text-align:left;direction:${numDir};">${fmtCurrency(paidForeign, currency)}</td>
        </tr>
        <tr>
          <td style="border:1px solid #CAD8E4;padding:8px 10px;font-weight:800;">المتبقي آجل (${currencyLabel})</td>
          <td style="border:1px solid #CAD8E4;padding:8px 10px;text-align:left;font-weight:800;direction:${numDir};">${fmtCurrency(remForeign, currency)}</td>
        </tr>`
      : "";

  const bankakRefHtml = !isProforma && inv.bankakRef
    ? `<p style="margin:6px 0 0 0;"><b>رقم عملية بنكك:</b> ${escapeHtml(inv.bankakRef)}</p>`
    : "";

  // STRICT RULE: Company Bankak payment account box is shown ONLY on PROFORMA invoices.
  // Once converted to FINAL, it is completely omitted from print & PDF.
  const bNo = (opts.bankakAccountNumber || "").trim();
  const bName = (opts.bankakAccountName || "").trim();
  const proformaBankakBoxHtml =
    isProforma && (bNo || bName)
      ? `<div style="margin-top:20px;background:${softActive};border:2px solid ${activeHex};border-radius:12px;padding:14px 16px;">
          <div style="font-size:13px;font-weight:800;color:${activeHex};margin-bottom:6px;">بيانات السداد عبر بنكك (للتحويل الفوري بالجنيه السوداني)</div>
          ${bNo ? `<div style="font-size:19px;font-weight:900;color:${activeHex};letter-spacing:1px;direction:ltr;display:inline-block;background:#fff;border:1.4px solid ${activeHex};padding:5px 14px;border-radius:8px;">${escapeHtml(bNo)}</div>` : ""}
          ${bName ? `<p style="margin:7px 0 0 0;font-size:13px;color:#0B1C2C;"><b>باسم:</b> ${escapeHtml(bName)}</p>` : ""}
          ${isForeign ? `<p style="margin:7px 0 0 0;font-size:12px;color:#0B1C2C;"><b>المبلغ المعادل للتحويل اليوم:</b> ${fmtNum(netSdg)} ج.س</p>` : ""}
          <p style="margin:6px 0 0 0;font-size:11px;color:#526577;">يرجى إرسال إشعار التحويل لتأكيد الطلب وإصدار الفاتورة النهائية.</p>
        </div>`
      : "";

  const wrapper = document.createElement("div");
  wrapper.dir = "rtl";
  wrapper.style.position = "fixed";
  wrapper.style.left = "0";
  wrapper.style.top = "0";
  wrapper.style.width = "794px";
  wrapper.style.background = "#ffffff";
  wrapper.style.color = "#0B1C2C";
  wrapper.style.padding = "28px";
  wrapper.style.fontFamily = "'Cairo', 'IBM Plex Sans Arabic', sans-serif";
  wrapper.style.boxSizing = "border-box";
  wrapper.style.pointerEvents = "none";
  wrapper.style.zIndex = "-1";
  wrapper.style.opacity = "1";

  wrapper.innerHTML = `
    <div style="display:flex;align-items:center;justify-content:space-between;border-bottom:3px solid ${activeHex};padding-bottom:14px;margin-bottom:18px;">
      <div style="display:flex;align-items:center;">
        ${logoHtml}
        <div>
          <h2 style="margin:0;color:${activeHex};font-size:21px;font-weight:900;">${escapeHtml(safeCompany)}</h2>
          <p style="margin:4px 0 0 0;color:#526577;font-size:13px;">${isProforma ? "فاتورة مبدئية / عرض سعر (Proforma Invoice)" : "فاتورة مبيعات (Sales Invoice)"}</p>
        </div>
      </div>
      <div style="background:${softActive};color:${activeHex};border:1.5px solid ${activeHex};padding:6px 16px;border-radius:999px;font-weight:800;font-size:13px;">
        ${isProforma ? "فاتورة مبدئية" : "فاتورة مبيعات"}
      </div>
    </div>
    ${noticeHtml}
    <div style="display:flex;justify-content:space-between;background:#F5F7FA;border:1px solid #DCE4EC;padding:12px 16px;border-radius:10px;margin-bottom:14px;font-size:13px;line-height:1.6;">
      <div>
        <p style="margin:0;"><b>رقم الفاتورة:</b> ${escapeHtml(inv.invoiceNo)}</p>
        <p style="margin:4px 0 0 0;"><b>اسم العميل:</b> ${escapeHtml(inv.customerName)}</p>
        ${bankakRefHtml}
      </div>
      <div>
        <p style="margin:0;"><b>التاريخ:</b> ${escapeHtml(inv.date)}</p>
        <p style="margin:4px 0 0 0;"><b>${isProforma ? "عملة العرض" : "طريقة الدفع"}:</b> ${escapeHtml(isProforma ? currencyLabelFull : inv.paymentStatus)}</p>
      </div>
    </div>
    <table style="width:100%;border-collapse:collapse;font-size:13px;">
      <thead>
        <tr>
          <th style="background:${activeHex};color:#fff;border:1px solid #CAD8E4;padding:9px 8px;text-align:right;">م</th>
          <th style="background:${activeHex};color:#fff;border:1px solid #CAD8E4;padding:9px 8px;text-align:right;">كود الصنف</th>
          <th style="background:${activeHex};color:#fff;border:1px solid #CAD8E4;padding:9px 8px;text-align:right;">اسم الصنف</th>
          <th style="background:${activeHex};color:#fff;border:1px solid #CAD8E4;padding:9px 8px;text-align:center;">الكمية</th>
          <th style="background:${activeHex};color:#fff;border:1px solid #CAD8E4;padding:9px 8px;text-align:left;">سعر الوحدة (${currencyLabel})</th>
          <th style="background:${activeHex};color:#fff;border:1px solid #CAD8E4;padding:9px 8px;text-align:left;">الإجمالي (${currencyLabel})</th>
        </tr>
      </thead>
      <tbody>${rowsHtml}</tbody>
    </table>
    <table style="margin-top:18px;width:380px;margin-right:auto;border-collapse:collapse;font-size:13px;">
      <tr>
        <td style="border:1px solid #CAD8E4;padding:8px 10px;">الإجمالي قبل الخصم (${currencyLabel})</td>
        <td style="border:1px solid #CAD8E4;padding:8px 10px;text-align:left;direction:${numDir};">${isForeign ? fmtCurrency(subForeign, currency) : `${fmtNum(subSdg)} ج.س`}</td>
      </tr>
      <tr>
        <td style="border:1px solid #CAD8E4;padding:8px 10px;">الخصم (${currencyLabel})</td>
        <td style="border:1px solid #CAD8E4;padding:8px 10px;text-align:left;direction:${numDir};">${isForeign ? fmtCurrency(discForeign, currency) : `${fmtNum(discSdg)} ج.س`}</td>
      </tr>
      <tr style="background:${softActive};font-weight:900;font-size:15px;">
        <td style="border:1.5px solid ${activeHex};color:${activeHex};padding:10px;">${isProforma ? `الإجمالي التقديري الصافي (${currencyLabel})` : `الصافي النهائي (${currencyLabel})`}</td>
        <td style="border:1.5px solid ${activeHex};padding:10px;text-align:left;direction:${numDir};">${isForeign ? fmtCurrency(netForeign, currency) : `${fmtNum(netSdg)} ج.س`}</td>
      </tr>
      ${creditRows}
    </table>
    ${proformaBankakBoxHtml}
    <div style="margin-top:28px;display:flex;justify-content:space-between;font-size:12px;color:#526577;">
      <div>توقيع / ختم الشركة: ____________________</div>
      <div>توقيع المستلم: ____________________</div>
    </div>
    <div style="margin-top:20px;text-align:center;color:#526577;font-size:12px;border-top:2px solid ${activeHex};padding-top:12px;">
      شكراً لتعاملكم معنا — ${escapeHtml(safeCompany)}
    </div>
  `;

  return wrapper;
}

export async function generateInvoicePdfBlob(opts: InvoicePdfOptions): Promise<{
  blob: Blob;
  fileName: string;
}> {
  const node = buildInvoiceDomNode(opts);
  document.body.appendChild(node);
  try {
    if (document.fonts && document.fonts.ready) {
      await document.fonts.ready;
    }
    const imgs = Array.from(node.querySelectorAll("img"));
    await Promise.all(
      imgs.map(
        (img) =>
          img.complete
            ? Promise.resolve()
            : new Promise<void>((resolve) => {
                img.onload = () => resolve();
                img.onerror = () => resolve();
              })
      )
    );
    await new Promise<void>((resolve) =>
      requestAnimationFrame(() => requestAnimationFrame(() => resolve()))
    );
    const canvas = await html2canvas(node, {
      scale: 2,
      backgroundColor: "#ffffff",
      useCORS: true,
      logging: false,
      scrollX: 0,
      scrollY: 0,
      windowWidth: 794,
    });
    if (canvas.width === 0 || canvas.height === 0) {
      throw new Error("Empty invoice canvas");
    }
    const pdf = new jsPDF({
      orientation: "portrait",
      unit: "pt",
      format: "a4",
    });
    const pageW = pdf.internal.pageSize.getWidth();
    const pageH = pdf.internal.pageSize.getHeight();
    const imgW = pageW;
    const imgH = (canvas.height * imgW) / canvas.width;
    const imgData = canvas.toDataURL("image/png");

    let heightLeft = imgH;
    let position = 0;
    pdf.addImage(imgData, "PNG", 0, position, imgW, imgH, undefined, "FAST");
    heightLeft -= pageH;

    while (heightLeft > 4) {
      position = heightLeft - imgH;
      pdf.addPage();
      pdf.addImage(imgData, "PNG", 0, position, imgW, imgH, undefined, "FAST");
      heightLeft -= pageH;
    }

    const safeCompanySlug = resolveCompanySlug(opts.companyName || "Invoice");
    const safePart = opts.inv.invoiceNo.replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 32);
    const fileName = `${safeCompanySlug}_${safePart}.pdf`;
    const blob = pdf.output("blob");
    return { blob, fileName };
  } finally {
    node.remove();
  }
}

export async function shareInvoicePdfToWhatsApp(
  opts: InvoicePdfOptions
): Promise<"shared" | "downloaded"> {
  const { blob, fileName } = await generateInvoicePdfBlob(opts);
  const file = new File([blob], fileName, { type: "application/pdf" });
  const docLabel = InvoiceTypes.labelAr(opts.inv.invoiceType);
  const brand = opts.companyName.trim() || "فاتورة";
  const caption =
    opts.inv.isProforma && opts.bankakAccountNumber?.trim()
      ? `${brand} — ${docLabel} رقم ${opts.inv.invoiceNo}\nبيانات حساب بنكك موضحة أسفل ملف PDF المرفق.`
      : `${brand} — ${docLabel} رقم ${opts.inv.invoiceNo}`;

  // Mobile/modern browser native PDF file sharing directly to WhatsApp
  if (
    typeof navigator !== "undefined" &&
    typeof navigator.share === "function" &&
    typeof navigator.canShare === "function" &&
    navigator.canShare({ files: [file] })
  ) {
    try {
      await navigator.share({
        files: [file],
        title: `${docLabel} — ${opts.inv.invoiceNo}`,
        text: caption,
      });
      return "shared";
    } catch (err) {
      if (err instanceof DOMException && err.name === "AbortError") {
        return "shared";
      }
    }
  }

  // Desktop fallback: download PDF and open WhatsApp chat with ready caption
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 10_000);
  openWhatsApp(opts.customerPhone || opts.inv.customerPhone, caption);
  return "downloaded";
}
