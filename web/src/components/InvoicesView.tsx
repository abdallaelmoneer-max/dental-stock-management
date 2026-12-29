import { useMemo, useState } from "react";
import {
  CheckCircle2,
  Copy,
  Edit3,
  Landmark,
  Loader2,
  MessageCircle,
  Printer,
  ReceiptText,
  RotateCcw,
  Share2,
  Trash2,
  Wallet,
} from "lucide-react";
import { shareInvoicePdfToWhatsApp } from "../lib/invoicePdf";
import {
  buildInvoiceShareText,
  shareTextSmart,
} from "../lib/shareInvoice";
import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_USD_RATE,
  fmtCurrency,
  fmtNum,
  getInvoiceForeignDiscount,
  getInvoiceForeignRemaining,
  getInvoiceForeignSubtotal,
  getInvoiceForeignTotal,
  getInvoiceLineDisplayAmount,
  getInvoiceLiveSdg,
  InvoiceFilters,
  PaymentMethods,
  type AnyCurrency,
  type CompanyMember,
  type ForeignCurrency,
  type Invoice,
} from "../types/models";
import {
  A2LogoBadge,
  EmptyStateCard,
  InvoiceTypePill,
  ModalShell,
} from "./BrandUI";

export function InvoicesView({
  companyName,
  logoDataUrl = "",
  primaryColorHex = "",
  accentColorHex = "",
  bankakAccountNumber = "",
  bankakAccountName = "",
  exchangeRate,
  egpRate,
  baseCurrency,
  customerPhoneLookup,
  invoices,
  archivedInvoices,
  members,
  invoiceFilter,
  adminFilterUid,
  activeInvoiceNo,
  onFilterChange,
  onAdminFilterChange,
  onSelectInvoice,
  onOpenDebts,
  onUpdatePaymentStatus,
  onUpdateInvoiceCurrency,
  onConvertProforma,
  onEditInCart,
  onSoftDelete,
  onRestore,
  onStartNewSale,
  onStartProforma,
  onToast,
}: {
  companyName: string;
  logoDataUrl?: string;
  primaryColorHex?: string;
  accentColorHex?: string;
  bankakAccountNumber?: string;
  bankakAccountName?: string;
  exchangeRate: number;
  egpRate: number;
  baseCurrency: ForeignCurrency;
  customerPhoneLookup: (customerName: string) => string;
  invoices: Invoice[];
  archivedInvoices: Invoice[];
  members: CompanyMember[];
  invoiceFilter: string;
  adminFilterUid: string | null;
  activeInvoiceNo: string | null;
  onFilterChange: (f: string) => void;
  onAdminFilterChange: (uid: string | null) => void;
  onSelectInvoice: (no: string) => void;
  onOpenDebts: () => void;
  onUpdatePaymentStatus: (inv: Invoice, status: string) => void;
  onUpdateInvoiceCurrency: (inv: Invoice, currency: AnyCurrency) => void;
  onConvertProforma: (inv: Invoice, payment: string, bankakRef?: string) => void;
  onEditInCart: (inv: Invoice) => void;
  onSoftDelete: (inv: Invoice) => void;
  onRestore: (inv: Invoice) => void;
  onStartNewSale: () => void;
  onStartProforma: () => void;
  onToast: (msg: string, tone?: "info" | "success" | "error") => void;
}) {
  const [convertTarget, setConvertTarget] = useState<Invoice | null>(null);
  const [convertPayment, setConvertPayment] = useState<string>(
    PaymentMethods.BANKAK
  );
  const [convertBankakRef, setConvertBankakRef] = useState("");
  const [deleteTarget, setDeleteTarget] = useState<Invoice | null>(null);
  const [isGeneratingPdf, setIsGeneratingPdf] = useState(false);

  const brandName = companyName.trim() || "فاتورة";
  // Unified brand color across both Proforma and Final invoices (only title/badge text & Bankak box differ)
  const resolvedPrimaryHex = /^#[0-9a-fA-F]{6}$/.test(primaryColorHex)
    ? primaryColorHex
    : "";
  const proformaAccent = resolvedPrimaryHex || "var(--primary)";
  const proformaTintBg = resolvedPrimaryHex
    ? `${resolvedPrimaryHex}18`
    : "var(--primary-container)";

  const counts: Record<string, number> = {
    [InvoiceFilters.ALL]: invoices.length,
    [InvoiceFilters.FINAL]: invoices.filter((i) => i.isFinal).length,
    [InvoiceFilters.PROFORMA]: invoices.filter((i) => i.isProforma).length,
    [InvoiceFilters.ARCHIVE]: archivedInvoices.length,
  };

  const filtered = useMemo(() => {
    const base =
      invoiceFilter === InvoiceFilters.ARCHIVE
        ? archivedInvoices
        : invoiceFilter === InvoiceFilters.FINAL
          ? invoices.filter((i) => i.isFinal)
          : invoiceFilter === InvoiceFilters.PROFORMA
            ? invoices.filter((i) => i.isProforma)
            : invoices;
    return adminFilterUid
      ? base.filter((i) => i.createdByUid === adminFilterUid)
      : base;
  }, [invoices, archivedInvoices, invoiceFilter, adminFilterUid]);

  const selected =
    filtered.find((i) => i.invoiceNo === activeInvoiceNo) ?? filtered[0] ?? null;

  const safeUsdRate = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
  const safeEgpRate = egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;

  const formatInvAmount = (inv: Invoice): string => {
    const curr = inv.invoiceCurrency;
    if (curr === "SDG") {
      return `${fmtNum(getInvoiceLiveSdg(inv, safeUsdRate, safeEgpRate))} ج.س`;
    }
    return fmtCurrency(getInvoiceForeignTotal(inv, safeUsdRate, safeEgpRate), curr);
  };

  const handleShare = async (inv: Invoice) => {
    const text = buildInvoiceShareText(inv, brandName, safeUsdRate, safeEgpRate);
    const result = await shareTextSmart(`${brandName} — ${inv.invoiceNo}`, text);
    if (result === "copied") {
      onToast("تم نسخ نص الفاتورة للمشاركة", "success");
    }
  };

  const handleWhatsAppPdf = async (inv: Invoice) => {
    if (isGeneratingPdf) return;
    setIsGeneratingPdf(true);
    try {
      const resolvedPhone = inv.customerPhone || customerPhoneLookup(inv.customerName);
      const outcome = await shareInvoicePdfToWhatsApp({
        inv,
        companyName: brandName,
        logoDataUrl,
        primaryColorHex,
        accentColorHex,
        liveRate: safeUsdRate,
        egpRate: safeEgpRate,
        customerPhone: resolvedPhone,
        bankakAccountNumber,
        bankakAccountName,
      });
      if (outcome === "downloaded") {
        onToast("تم تنزيل ملف PDF للفاتورة وفتح محادثة واتساب لإرفاقه", "success");
      }
    } catch {
      onToast("تعذر إنشاء ملف PDF حالياً", "error");
    } finally {
      setIsGeneratingPdf(false);
    }
  };

  return (
    <div className="mx-auto flex w-full max-w-5xl flex-col gap-3.5 p-4 pb-28 md:p-6 md:pb-8">
      <div className="no-print flex flex-col gap-2.5">
        <div className="flex gap-2 overflow-x-auto pb-1">
          {InvoiceFilters.all.map((f) => {
            const active = invoiceFilter === f;
            const isArchive = f === InvoiceFilters.ARCHIVE;
            return (
              <button
                key={f}
                type="button"
                onClick={() => onFilterChange(f)}
                className="shrink-0 min-h-[42px] rounded-full border px-4 text-xs font-bold cursor-pointer"
                style={{
                  background: active
                    ? "var(--primary-container)"
                    : "var(--bg-card)",
                  color: active
                    ? "var(--on-primary-container)"
                    : isArchive && (counts[f] ?? 0) > 0
                      ? "var(--out-fg)"
                      : "var(--text-primary)",
                  borderColor: active
                    ? "var(--primary)"
                    : "var(--border-subtle)",
                }}
              >
                {f} ({counts[f] ?? 0})
              </button>
            );
          })}
        </div>

        {members.length > 1 && (
          <div className="flex gap-2 overflow-x-auto pb-1">
            <button
              type="button"
              onClick={() => onAdminFilterChange(null)}
              className="shrink-0 min-h-[38px] rounded-full border px-3.5 text-xs font-semibold cursor-pointer"
              style={{
                background:
                  adminFilterUid === null
                    ? "var(--primary-container)"
                    : "var(--bg-surface-low)",
                borderColor:
                  adminFilterUid === null
                    ? "var(--primary)"
                    : "var(--border-subtle)",
              }}
            >
              كل الإدارة
            </button>
            {members.map((m) => (
              <button
                key={m.uid}
                type="button"
                onClick={() => onAdminFilterChange(m.uid)}
                className="shrink-0 min-h-[38px] rounded-full border px-3.5 text-xs font-semibold cursor-pointer"
                style={{
                  background:
                    adminFilterUid === m.uid
                      ? "var(--primary-container)"
                      : "var(--bg-surface-low)",
                  borderColor:
                    adminFilterUid === m.uid
                      ? "var(--primary)"
                      : "var(--border-subtle)",
                }}
              >
                {m.displayName}
              </button>
            ))}
          </div>
        )}
      </div>

      {filtered.length === 0 ? (
        <EmptyStateCard
          icon={<ReceiptText className="h-7 w-7" />}
          title={
            invoiceFilter === InvoiceFilters.ARCHIVE
              ? "أرشيف المحذوفات فارغ"
              : invoiceFilter === InvoiceFilters.PROFORMA
                ? "لا توجد فواتير مبدئية بعد"
                : "لا توجد فواتير محفوظة بعد"
          }
          description={
            invoiceFilter === InvoiceFilters.ARCHIVE
              ? "أي فاتورة يقوم أحد الأدمنز بحذفها ستظهر هنا محفوظة ويمكن استعادتها."
              : "ابدأ بإنشاء فاتورة جديدة لتظهر هنا وتكون متاحة للإرسال عبر واتساب والطباعة."
          }
          actionLabel={
            invoiceFilter === InvoiceFilters.PROFORMA
              ? "إنشاء فاتورة مبدئية"
              : "إنشاء فاتورة جديدة"
          }
          onAction={
            invoiceFilter === InvoiceFilters.PROFORMA
              ? onStartProforma
              : onStartNewSale
          }
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-12">
          <div className="no-print flex flex-col gap-2 lg:col-span-4">
            <select
              value={selected?.invoiceNo ?? ""}
              onChange={(e) => onSelectInvoice(e.target.value)}
              className="min-h-[50px] w-full rounded-2xl border px-3.5 text-sm font-bold lg:hidden"
              style={{
                background: "var(--bg-card)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            >
              {filtered.map((inv) => (
                <option key={inv.docId} value={inv.invoiceNo}>
                  {inv.invoiceNo} • {inv.customerName} ({formatInvAmount(inv)})
                </option>
              ))}
            </select>

            <div className="hidden max-h-[70vh] flex-col gap-2 overflow-y-auto pl-1 lg:flex">
              {filtered.map((inv) => {
                const active = selected?.docId === inv.docId;
                return (
                  <button
                    key={inv.docId}
                    type="button"
                    onClick={() => onSelectInvoice(inv.invoiceNo)}
                    className="press-spring flex flex-col gap-1 rounded-2xl border p-3.5 text-right cursor-pointer"
                    style={{
                      background: active
                        ? "var(--primary-container)"
                        : "var(--bg-card)",
                      borderColor: active
                        ? "var(--primary)"
                        : "var(--border-subtle)",
                    }}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-latin text-xs font-extrabold">
                        {inv.invoiceNo}
                      </span>
                      <span
                        className="font-latin text-[11px]"
                        style={{ color: "var(--text-secondary)" }}
                      >
                        {inv.date}
                      </span>
                    </div>
                    <p className="truncate text-sm font-bold">
                      {inv.customerName}
                    </p>
                    <div className="flex items-center justify-between text-xs font-bold">
                      <span style={{ color: "var(--primary)" }}>
                        {formatInvAmount(inv)}
                      </span>
                      <span style={{ color: "var(--text-secondary)" }}>
                        {inv.isProforma
                          ? `مبدئية (${CurrencyCodes.shortLabelAr(inv.invoiceCurrency)})`
                          : inv.paymentStatus}
                      </span>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {selected && (
            <div className="flex flex-col gap-3 lg:col-span-8">
              <div className="expressive-card print-only-sheet flex flex-col gap-4 rounded-[28px] p-5 md:p-7">
                <div className="flex items-center gap-3.5">
                  <A2LogoBadge
                    width={74}
                    height={54}
                    logoDataUrl={logoDataUrl}
                    companyName={brandName}
                  />
                  <div className="flex flex-col gap-1">
                    <h2
                      className="text-base font-extrabold"
                      style={{ color: "var(--primary)" }}
                    >
                      {brandName}
                    </h2>
                    <p className="print-muted text-xs font-semibold">
                      {selected.isProforma
                        ? "فاتورة مبدئية / عرض سعر"
                        : "فاتورة مبيعات"}
                    </p>
                    <InvoiceTypePill invoiceType={selected.invoiceType} />
                  </div>
                </div>

                {selected.isDeleted && (
                  <div
                    className="no-print rounded-2xl border px-4 py-3 text-xs font-bold"
                    style={{
                      background: "var(--out-bg)",
                      color: "var(--out-fg)",
                      borderColor: "var(--out-fg)",
                    }}
                  >
                    <p>فاتورة محذوفة (محفوظة في أرشيف المحذوفات)</p>
                    {(selected.deletedByName || selected.deletedAtLabel) && (
                      <p className="mt-0.5 opacity-85">
                        {[
                          selected.deletedByName
                            ? `بواسطة: ${selected.deletedByName}`
                            : null,
                          selected.deletedAtLabel || null,
                        ]
                          .filter(Boolean)
                          .join(" • ")}
                      </p>
                    )}
                  </div>
                )}

                <div
                  className="print-surface grid grid-cols-1 gap-2 rounded-2xl p-4 sm:grid-cols-2"
                  style={{ background: "var(--bg-surface-container)" }}
                >
                  <p className="text-sm font-extrabold">
                    رقم الفاتورة:{" "}
                    <span className="font-latin">{selected.invoiceNo}</span>
                  </p>
                  <p
                    className="print-muted font-latin text-xs font-semibold sm:text-left"
                    style={{ color: "var(--text-secondary)" }}
                  >
                    {selected.date}
                  </p>
                  <p className="text-sm font-bold">
                    العميل: {selected.customerName}
                  </p>
                  <p className="text-xs font-semibold sm:text-left">
                    {selected.isProforma ? "عملة العرض:" : "حالة الدفع:"}{" "}
                    <strong>
                      {selected.isProforma
                        ? CurrencyCodes.labelAr(selected.invoiceCurrency)
                        : selected.paymentStatus}
                    </strong>
                  </p>
                  {!selected.isProforma && selected.bankakRef && (
                    <p
                      className="font-latin text-xs font-bold sm:col-span-2"
                      style={{ color: "var(--primary)" }}
                    >
                      رقم عملية بنكك: {selected.bankakRef}
                    </p>
                  )}
                  {selected.createdByName && (
                    <p
                      className="no-print text-xs sm:col-span-2"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      أُصدرت بواسطة: {selected.createdByName}
                    </p>
                  )}
                  {selected.isProforma ? (
                    <div className="no-print flex flex-wrap gap-1.5 pt-1 sm:col-span-2">
                      {(
                        [
                          "SDG",
                          selected.invoiceCurrency === "EGP"
                            ? "EGP"
                            : selected.invoiceCurrency === "USD"
                              ? "USD"
                              : baseCurrency,
                        ] as const
                      ).map((code) => (
                        <button
                          key={code}
                          type="button"
                          onClick={() => {
                            if (selected.invoiceCurrency !== code) {
                              onUpdateInvoiceCurrency(selected, code);
                            }
                          }}
                          className="min-h-[38px] rounded-full border px-3.5 text-xs font-bold cursor-pointer"
                          style={{
                            background:
                              selected.invoiceCurrency === code
                                ? "var(--primary-container)"
                                : "var(--bg-card)",
                            borderColor:
                              selected.invoiceCurrency === code
                                ? "var(--primary)"
                                : "var(--border-subtle)",
                          }}
                        >
                          {CurrencyCodes.labelAr(code)}
                        </button>
                      ))}
                    </div>
                  ) : (
                    <div className="no-print flex flex-wrap gap-1.5 pt-1 sm:col-span-2">
                      {PaymentMethods.all.map((m) => (
                        <button
                          key={m}
                          type="button"
                          onClick={() => {
                            if (selected.paymentStatus !== m) {
                              onUpdatePaymentStatus(selected, m);
                            }
                          }}
                          className="min-h-[38px] rounded-full border px-3.5 text-xs font-bold cursor-pointer"
                          style={{
                            background:
                              selected.paymentStatus === m
                                ? "var(--primary-container)"
                                : "var(--bg-card)",
                            borderColor:
                              selected.paymentStatus === m
                                ? "var(--primary)"
                                : "var(--border-subtle)",
                          }}
                        >
                          {m}
                        </button>
                      ))}
                    </div>
                  )}
                </div>

                {selected.isFinal &&
                  selected.paymentStatus === PaymentMethods.CREDIT && (
                    <div
                      className="no-print flex flex-wrap items-center justify-between gap-2 rounded-2xl border px-4 py-3 text-xs font-bold"
                      style={{
                        background: "var(--low-bg)",
                        color: "var(--low-fg)",
                        borderColor: "var(--low-fg)",
                      }}
                    >
                      <span>
                        الرصيد الآجل:{" "}
                        <strong>
                          {fmtCurrency(
                            getInvoiceForeignRemaining(selected, safeUsdRate, safeEgpRate),
                            selected.invoiceCurrency === "SDG"
                              ? selected.referenceCurrency
                              : selected.invoiceCurrency
                          )}
                        </strong>{" "}
                        <span className="opacity-80">
                          (المعادل اليوم:{" "}
                          {fmtNum(getInvoiceLiveSdg(selected, safeUsdRate, safeEgpRate))} ج.س)
                        </span>
                      </span>
                      <button
                        type="button"
                        onClick={onOpenDebts}
                        className="flex items-center gap-1 rounded-full bg-white px-3 py-1.5 text-xs font-extrabold text-[#B26300] cursor-pointer"
                      >
                        <Wallet className="h-3.5 w-3.5" />
                        <span>دفتر الديون</span>
                      </button>
                    </div>
                  )}

                {(() => {
                  const currency = selected.invoiceCurrency;
                  const curLabel = CurrencyCodes.symbol(currency);
                  const dirClass = currency === "USD" ? "font-latin" : "";
                  return (
                <div className="overflow-x-auto">
                  <table className="w-full border-collapse text-sm">
                    <thead>
                      <tr
                        className="border-b text-xs"
                        style={{
                          borderColor: "var(--border-subtle)",
                          color: "var(--text-secondary)",
                        }}
                      >
                        <th className="py-2 pr-2 text-right font-bold">الصنف</th>
                        <th className="py-2 text-center font-bold">الكمية</th>
                        <th className="py-2 text-center font-bold">السعر ({curLabel})</th>
                        <th className="py-2 pl-2 text-left font-bold">الإجمالي ({curLabel})</th>
                      </tr>
                    </thead>
                    <tbody>
                      {selected.lines.map((l, idx) => {
                        const lineAmt = getInvoiceLineDisplayAmount(selected, l, safeUsdRate, safeEgpRate);
                        const unitAmt = l.qty > 0 ? lineAmt / l.qty : 0;
                        return (
                          <tr
                            key={`${l.code}-${idx}`}
                            className="border-b"
                            style={{ borderColor: "var(--border-subtle)" }}
                          >
                            <td className="py-2.5 pl-2">
                              <p className="font-bold">
                                {idx + 1}. {l.name}
                              </p>
                              <p
                                className="font-latin text-[11px]"
                                style={{ color: "var(--text-secondary)" }}
                              >
                                {l.code}
                              </p>
                            </td>
                            <td className="py-2.5 text-center font-bold">
                              {l.qty}
                            </td>
                            <td className={`py-2.5 text-center ${dirClass}`}>
                              {fmtCurrency(unitAmt, currency)}
                            </td>
                            <td className={`py-2.5 text-left font-extrabold ${dirClass}`}>
                              {fmtCurrency(lineAmt, currency)}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
                  );
                })()}

                {(() => {
                  const currency = selected.invoiceCurrency;
                  const isForeign = currency !== "SDG";
                  const dirClass = currency === "USD" ? "font-latin" : "";
                  const subDisplay = isForeign
                    ? getInvoiceForeignSubtotal(selected, safeUsdRate, safeEgpRate)
                    : selected.subtotalSdg > 0
                      ? selected.subtotalSdg
                      : selected.subtotalUsd * safeUsdRate;
                  const discDisplay = isForeign
                    ? getInvoiceForeignDiscount(selected, safeUsdRate, safeEgpRate)
                    : selected.discountSdg > 0
                      ? selected.discountSdg
                      : selected.discountUsd * safeUsdRate;
                  const netDisplay = isForeign
                    ? getInvoiceForeignTotal(selected, safeUsdRate, safeEgpRate)
                    : getInvoiceLiveSdg(selected, safeUsdRate, safeEgpRate);
                  const liveSdg = getInvoiceLiveSdg(selected, safeUsdRate, safeEgpRate);
                  const isProfit = selected.netProfitUsd >= 0;
                  const internalCurr = selected.referenceCurrency || baseCurrency;
                  const internalRate = CurrencyCodes.rateFor(internalCurr, safeUsdRate, safeEgpRate);
                  const internalTotal = internalRate > 0 ? liveSdg / internalRate : selected.netTotalUsd;
                  const internalProfit =
                    internalCurr === "EGP"
                      ? safeEgpRate > 0
                        ? (selected.netProfitSdg || selected.netProfitUsd * safeUsdRate) / safeEgpRate
                        : 0
                      : selected.netProfitUsd;
                  return (
                  <div className="flex flex-col gap-2">
                    <div className="flex justify-between text-sm">
                      <span
                        className="print-muted"
                        style={{ color: "var(--text-secondary)" }}
                      >
                        الإجمالي قبل الخصم
                      </span>
                      <span className={`font-bold ${dirClass}`}>
                        {fmtCurrency(subDisplay, currency)}
                      </span>
                    </div>
                    <div className="flex justify-between text-sm">
                      <span
                        className="print-muted"
                        style={{ color: "var(--text-secondary)" }}
                      >
                        الخصم
                      </span>
                      <span className={`font-bold ${dirClass}`}>
                        {fmtCurrency(discDisplay, currency)}
                      </span>
                    </div>
                    <div
                      className="print-surface flex flex-col gap-1 rounded-2xl border px-4 py-3.5"
                      style={{
                        background: "var(--primary-container)",
                        borderColor: "transparent",
                        color: "var(--on-primary-container)",
                      }}
                    >
                      <div className="flex items-center justify-between">
                        <span className="text-sm font-extrabold">
                          {selected.isProforma
                            ? "الإجمالي التقديري الصافي"
                            : "الصافي النهائي"}
                        </span>
                        <span className={`text-xl font-extrabold ${dirClass}`}>
                          {fmtCurrency(netDisplay, currency)}
                        </span>
                      </div>
                      {selected.isProforma && isForeign && (
                        <p className="text-xs font-bold opacity-85">
                          المعادل للتحويل الفوري اليوم ببنكك: {fmtNum(liveSdg)} ج.س
                        </p>
                      )}
                    </div>
                    <div
                      className="no-print rounded-2xl p-3 text-xs"
                      style={{
                        background: isProfit ? "var(--in-bg)" : "var(--out-bg)",
                        color: isProfit ? "var(--in-fg)" : "var(--out-fg)",
                      }}
                    >
                      <p className="text-[11px] font-semibold opacity-80">
                        حساب داخلي للشركة فقط (لا يظهر في الفاتورة أو PDF)
                      </p>
                      <p className="mt-0.5 font-semibold">
                        الإجمالي المرجعي: {fmtCurrency(internalTotal, internalCurr)} • سعر الصرف:{" "}
                        {fmtNum(internalRate)} ج.س
                      </p>
                      <p className="mt-0.5 text-sm font-extrabold">
                        {selected.isProforma
                          ? `${isProfit ? "ربح متوقع" : "خسارة متوقعة"} عند التأكيد: ${fmtCurrency(internalProfit, internalCurr)}`
                          : `${isProfit ? "ربح الفاتورة" : "خسارة الفاتورة"}: ${fmtCurrency(internalProfit, internalCurr)}`}
                      </p>
                    </div>
                  </div>
                  );
                })()}

                {/* STRICT RULE: Company Bankak payment box shown ONLY on PROFORMA invoices (hidden on FINAL print/PDF) */}
                {selected.isProforma &&
                  (bankakAccountNumber.trim() || bankakAccountName.trim()) && (
                    <div
                      className="print-surface rounded-2xl border-2 p-4"
                      style={{
                        background: proformaTintBg,
                        borderColor: proformaAccent,
                        color: "var(--text-primary)",
                      }}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <div
                          className="flex items-center gap-2 text-xs font-extrabold"
                          style={{ color: proformaAccent }}
                        >
                          <Landmark className="h-4 w-4" />
                          <span>بيانات السداد عبر بنكك</span>
                        </div>
                        {bankakAccountNumber.trim() && (
                          <button
                            type="button"
                            onClick={async () => {
                              try {
                                await navigator.clipboard.writeText(
                                  bankakAccountNumber.trim()
                                );
                                onToast("تم نسخ رقم حساب بنكك", "success");
                              } catch {
                                onToast("تعذر النسخ التلقائي", "error");
                              }
                            }}
                            className="no-print flex min-h-[36px] items-center gap-1 rounded-full bg-white/80 px-3 text-[11px] font-bold text-[#0B1C2C] cursor-pointer"
                          >
                            <Copy className="h-3.5 w-3.5" />
                            <span>نسخ</span>
                          </button>
                        )}
                      </div>
                      {bankakAccountNumber.trim() && (
                        <p
                          className="font-latin mt-1.5 inline-block rounded-lg border bg-white/95 px-3 py-1 text-lg font-extrabold tracking-wide"
                          style={{
                            borderColor: proformaAccent,
                            color: proformaAccent,
                          }}
                        >
                          {bankakAccountNumber.trim()}
                        </p>
                      )}
                      {bankakAccountName.trim() && (
                        <p className="mt-1.5 text-xs font-bold">
                          باسم: {bankakAccountName.trim()}
                        </p>
                      )}
                      {selected.invoiceCurrency !== "SDG" && (
                        <p className="mt-1.5 text-xs font-extrabold" style={{ color: proformaAccent }}>
                          المبلغ المعادل للتحويل اليوم:{" "}
                          {fmtNum(getInvoiceLiveSdg(selected, safeUsdRate, safeEgpRate))} ج.س
                        </p>
                      )}
                      <p className="mt-1 text-[11px] opacity-85">
                        يرجى إرسال إشعار التحويل لتأكيد الطلب وإصدار الفاتورة
                        النهائية.
                      </p>
                    </div>
                  )}

                <p
                  className="print-muted pt-2 text-center text-xs"
                  style={{ color: "var(--text-secondary)" }}
                >
                  شكراً لتعاملكم معنا — {brandName}
                </p>
              </div>

              <div className="no-print flex flex-col gap-2.5">
                <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
                  <button
                    type="button"
                    disabled={isGeneratingPdf}
                    onClick={() => handleWhatsAppPdf(selected)}
                    className="press-spring flex min-h-[50px] items-center justify-center gap-2 rounded-full bg-[#128C7E] text-sm font-extrabold text-white cursor-pointer disabled:opacity-60"
                  >
                    {isGeneratingPdf ? (
                      <>
                        <Loader2 className="h-4 w-4 animate-spin" />
                        <span>جاري التجهيز...</span>
                      </>
                    ) : (
                      <>
                        <MessageCircle className="h-4 w-4" />
                        <span>واتساب PDF</span>
                      </>
                    )}
                  </button>
                  <button
                    type="button"
                    onClick={() => window.print()}
                    className="press-spring flex min-h-[50px] items-center justify-center gap-2 rounded-full text-sm font-extrabold cursor-pointer"
                    style={{
                      background: "var(--primary)",
                      color: "var(--on-primary)",
                    }}
                  >
                    <Printer className="h-4 w-4" />
                    <span>طباعة / PDF</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => handleShare(selected)}
                    className="press-spring flex min-h-[50px] items-center justify-center gap-2 rounded-full border text-sm font-bold cursor-pointer"
                    style={{
                      background: "var(--bg-card)",
                      borderColor: "var(--border-subtle)",
                    }}
                  >
                    <Share2 className="h-4 w-4" />
                    <span>مشاركة / نسخ</span>
                  </button>
                </div>

                {selected.isDeleted ? (
                  <button
                    type="button"
                    onClick={() => onRestore(selected)}
                    className="press-spring flex min-h-[50px] w-full items-center justify-center gap-2 rounded-full bg-[#008B74] text-sm font-extrabold text-white cursor-pointer"
                  >
                    <RotateCcw className="h-4 w-4" />
                    <span>استعادة الفاتورة إلى المبيعات</span>
                  </button>
                ) : selected.isProforma ? (
                  <>
                    <button
                      type="button"
                      onClick={() => {
                        setConvertPayment(PaymentMethods.BANKAK);
                        setConvertBankakRef(selected.bankakRef || "");
                        setConvertTarget(selected);
                      }}
                      className="press-spring flex min-h-[50px] w-full items-center justify-center gap-2 rounded-full bg-[#008B74] text-sm font-extrabold text-white cursor-pointer"
                    >
                      <CheckCircle2 className="h-4 w-4" />
                      <span>تحويل إلى فاتورة مبيعات نهائية</span>
                    </button>
                    <div className="grid grid-cols-2 gap-2.5">
                      <button
                        type="button"
                        onClick={() => onEditInCart(selected)}
                        className="press-spring flex min-h-[48px] items-center justify-center gap-1.5 rounded-full border text-xs font-bold cursor-pointer"
                        style={{ borderColor: "var(--border-subtle)" }}
                      >
                        <Edit3 className="h-4 w-4" />
                        <span>نسخ للسلة</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => setDeleteTarget(selected)}
                        className="press-spring flex min-h-[48px] items-center justify-center gap-1.5 rounded-full border text-xs font-bold cursor-pointer"
                        style={{
                          borderColor: "var(--out-fg)",
                          color: "var(--out-fg)",
                        }}
                      >
                        <Trash2 className="h-4 w-4" />
                        <span>نقل للأرشيف</span>
                      </button>
                    </div>
                  </>
                ) : (
                  <button
                    type="button"
                    onClick={() => setDeleteTarget(selected)}
                    className="press-spring flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full border text-xs font-bold cursor-pointer"
                    style={{
                      borderColor: "var(--out-fg)",
                      color: "var(--out-fg)",
                    }}
                  >
                    <Trash2 className="h-4 w-4" />
                    <span>حذف الفاتورة (تُحفظ في الأرشيف)</span>
                  </button>
                )}
              </div>
            </div>
          )}
        </div>
      )}

      {convertTarget && (
        <ModalShell
          title="تحويل إلى فاتورة مبيعات نهائية"
          onClose={() => setConvertTarget(null)}
          maxWidth="max-w-sm"
        >
          <div className="flex flex-col gap-3">
            <p className="text-sm leading-relaxed">
              سيتم اعتماد الفاتورة المبدئية{" "}
              <strong className="font-latin">{convertTarget.invoiceNo}</strong>{" "}
              وخصم الكميات تلقائياً من المخزون، وستُطبع الفاتورة النهائية نظيفة
              بدون رقم حساب بنكك.
            </p>
            <div className="grid grid-cols-3 gap-2">
              {PaymentMethods.all.map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setConvertPayment(m)}
                  className="min-h-[44px] rounded-full border text-xs font-bold cursor-pointer"
                  style={{
                    background:
                      convertPayment === m
                        ? "var(--primary-container)"
                        : "var(--bg-surface-low)",
                    borderColor:
                      convertPayment === m
                        ? "var(--primary)"
                        : "var(--border-subtle)",
                  }}
                >
                  {m}
                </button>
              ))}
            </div>
            {convertPayment === PaymentMethods.BANKAK && (
              <input
                type="text"
                value={convertBankakRef}
                onChange={(e) => setConvertBankakRef(e.target.value.slice(0, 80))}
                placeholder="رقم إشعار بنكك (اختياري)"
                className="font-latin min-h-[48px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none focus:border-[#008B74]"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            )}
            <button
              type="button"
              onClick={() => {
                onConvertProforma(
                  convertTarget,
                  convertPayment,
                  convertBankakRef.trim()
                );
                setConvertTarget(null);
              }}
              className="min-h-[48px] w-full rounded-full bg-[#008B74] text-sm font-extrabold text-white cursor-pointer"
            >
              تأكيد التحويل
            </button>
          </div>
        </ModalShell>
      )}

      {deleteTarget && (
        <ModalShell
          title="نقل الفاتورة إلى الأرشيف"
          onClose={() => setDeleteTarget(null)}
          maxWidth="max-w-sm"
        >
          <div className="flex flex-col gap-4">
            <p className="text-sm leading-relaxed">
              هل تريد حذف الفاتورة{" "}
              <strong className="font-latin">{deleteTarget.invoiceNo}</strong>{" "}
              من المبيعات النشطة؟ ستبقى محفوظة على الخادم داخل أرشيف المحذوفات
              ولن تُفقد البيانات.
            </p>
            <div className="flex gap-2.5">
              <button
                type="button"
                onClick={() => setDeleteTarget(null)}
                className="min-h-[48px] flex-1 rounded-full border text-sm font-bold cursor-pointer"
                style={{ borderColor: "var(--border-subtle)" }}
              >
                إلغاء
              </button>
              <button
                type="button"
                onClick={() => {
                  onSoftDelete(deleteTarget);
                  setDeleteTarget(null);
                }}
                className="min-h-[48px] flex-1 rounded-full bg-[#C22D2D] text-sm font-bold text-white cursor-pointer"
              >
                نقل للأرشيف
              </button>
            </div>
          </div>
        </ModalShell>
      )}
    </div>
  );
}
