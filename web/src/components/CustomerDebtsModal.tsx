import { useMemo, useState } from "react";
import {
  CheckCircle2,
  MessageCircle,
  Phone,
  Search,
  Trash2,
  Wallet,
} from "lucide-react";
import {
  buildDebtReminderMessage,
  openWhatsApp,
} from "../lib/shareInvoice";
import {
  fmtNum,
  fmtUsd,
  PaymentMethods,
  type CustomerDebtSummary,
  type CustomerPayment,
} from "../types/models";
import { ModalShell } from "./BrandUI";

export function CustomerDebtsModal({
  companyName,
  exchangeRate,
  debts,
  bankakAccountName,
  bankakAccountNumber,
  onRecordPayment,
  onDeletePayment,
  onUpdatePhone,
  onClose,
}: {
  companyName: string;
  exchangeRate: number;
  debts: CustomerDebtSummary[];
  bankakAccountName?: string;
  bankakAccountNumber?: string;
  onRecordPayment: (params: {
    customerName: string;
    paymentCurrency: "USD" | "SDG";
    amountEntered: number;
    exchangeRateUsed: number;
    method: string;
    bankakRef?: string;
    note?: string;
  }) => Promise<void>;
  onDeletePayment: (p: CustomerPayment) => Promise<void>;
  onUpdatePhone: (customerName: string, phone: string) => Promise<void>;
  onClose: () => void;
}) {
  const [search, setSearch] = useState("");
  const [selectedName, setSelectedName] = useState<string | null>(
    debts[0]?.customerName ?? null
  );
  const [payCurrency, setPayCurrency] = useState<"USD" | "SDG">("SDG");
  const [amountDraft, setAmountDraft] = useState("");
  const [rateDraft, setRateDraft] = useState(String(exchangeRate));
  const [method, setMethod] = useState<string>(PaymentMethods.BANKAK);
  const [bankakRef, setBankakRef] = useState("");
  const [note, setNote] = useState("");
  const [phoneDraft, setPhoneDraft] = useState("");
  const [editingPhone, setEditingPhone] = useState(false);

  const totalDebtUsd = useMemo(
    () => debts.reduce((s, d) => s + d.remainingUsd, 0),
    [debts]
  );

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return debts;
    return debts.filter(
      (d) =>
        d.customerName.toLowerCase().includes(q) ||
        d.phone.toLowerCase().includes(q)
    );
  }, [debts, search]);

  const active =
    filtered.find((d) => d.customerName === selectedName) ??
    filtered[0] ??
    null;

  const enteredNum = Number.parseFloat(amountDraft) || 0;
  const usedRate = Number.parseFloat(rateDraft) || exchangeRate;
  const previewUsd =
    payCurrency === "USD"
      ? enteredNum
      : usedRate > 0
        ? enteredNum / usedRate
        : 0;
  const previewSdg =
    payCurrency === "SDG" ? enteredNum : enteredNum * usedRate;

  const handleSavePayment = async () => {
    if (!active || enteredNum <= 0) return;
    await onRecordPayment({
      customerName: active.customerName,
      paymentCurrency: payCurrency,
      amountEntered: enteredNum,
      exchangeRateUsed: usedRate,
      method,
      bankakRef,
      note,
    });
    setAmountDraft("");
    setBankakRef("");
    setNote("");
  };

  return (
    <ModalShell
      title="دفتر الذمم والآجل"
      subtitle="يُعرض الرصيد وتذكير واتساب للعميل بالجنيه السوداني، ويُحفظ المعادل بالدولار داخلياً لحماية رأس المال"
      onClose={onClose}
      maxWidth="max-w-3xl"
    >
      <div className="flex flex-col gap-4">
        {/* Summary Strip */}
        <div
          className="flex flex-wrap items-center justify-between gap-3 rounded-2xl p-4"
          style={{
            background: "var(--low-bg)",
            color: "var(--low-fg)",
          }}
        >
          <div className="flex items-center gap-2.5">
            <Wallet className="h-6 w-6" />
            <div>
              <p className="text-xs font-bold opacity-85">إجمالي الآجل المتبقي</p>
              <p className="text-2xl font-extrabold">
                {fmtNum(totalDebtUsd * exchangeRate)} ج.س
              </p>
            </div>
          </div>
          <div className="text-left">
            <p className="text-xs font-bold">
              حساب داخلي ({fmtNum(exchangeRate)} ج.س/$)
            </p>
            <p className="font-latin text-base font-extrabold">
              {fmtUsd(totalDebtUsd)}
            </p>
          </div>
        </div>

        {/* Search */}
        <div className="relative">
          <Search
            className="pointer-events-none absolute top-1/2 right-3.5 h-4 w-4 -translate-y-1/2"
            style={{ color: "var(--text-secondary)" }}
          />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="بحث باسم العيادة أو الطبيب..."
            className="min-h-[44px] w-full rounded-full border pr-10 pl-4 text-sm font-semibold outline-none"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          />
        </div>

        {filtered.length === 0 ? (
          <div
            className="rounded-2xl p-8 text-center text-sm font-bold"
            style={{
              background: "var(--bg-surface-container)",
              color: "var(--text-secondary)",
            }}
          >
            لا توجد حسابات آجلة مسجّلة حالياً.
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-12">
            {/* Debtors List */}
            <div className="flex max-h-[420px] flex-col gap-2 overflow-y-auto md:col-span-5">
              {filtered.map((d) => {
                const isSelected = active?.customerName === d.customerName;
                return (
                  <button
                    key={d.customerName}
                    type="button"
                    onClick={() => {
                      setSelectedName(d.customerName);
                      setPhoneDraft(d.phone);
                      setEditingPhone(false);
                    }}
                    className="flex flex-col gap-1 rounded-2xl border p-3.5 text-right cursor-pointer"
                    style={{
                      background: isSelected
                        ? "var(--primary-container)"
                        : "var(--bg-surface-low)",
                      borderColor: isSelected
                        ? "var(--primary)"
                        : "var(--border-subtle)",
                    }}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="truncate text-sm font-extrabold">
                        {d.customerName}
                      </span>
                      <span
                        className="shrink-0 rounded-full px-2 py-0.5 text-[11px] font-extrabold"
                        style={{
                          background:
                            d.remainingUsd > 0.01
                              ? "var(--low-bg)"
                              : "var(--in-bg)",
                          color:
                            d.remainingUsd > 0.01
                              ? "var(--low-fg)"
                              : "var(--in-fg)",
                        }}
                      >
                        {d.remainingUsd > 0.01
                          ? `${fmtNum(d.remainingUsd * exchangeRate)} ج.س`
                          : "مُسدد"}
                      </span>
                    </div>
                    <p
                      className="text-[11px]"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      {d.creditInvoiceCount} فواتير آجل • داخلياً:{" "}
                      {fmtUsd(d.remainingUsd)}
                    </p>
                  </button>
                );
              })}
            </div>

            {/* Active Customer Detail & Settlement */}
            {active && (
              <div className="flex flex-col gap-3 md:col-span-7">
                <div
                  className="rounded-2xl border p-4"
                  style={{
                    background: "var(--bg-card)",
                    borderColor: "var(--border-subtle)",
                  }}
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <h3 className="text-base font-extrabold">
                        {active.customerName}
                      </h3>
                      <p
                        className="text-xs font-semibold"
                        style={{ color: "var(--text-secondary)" }}
                      >
                        إجمالي الآجل: {fmtNum(active.totalCreditInvoicedUsd * exchangeRate)} ج.س •
                        المتبقي:{" "}
                        <strong style={{ color: "var(--low-fg)" }}>
                          {fmtNum(active.remainingUsd * exchangeRate)} ج.س
                        </strong>{" "}
                        <span className="font-latin text-[11px] opacity-80">
                          (داخلياً: {fmtUsd(active.remainingUsd)})
                        </span>
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        const msg = buildDebtReminderMessage(
                          active,
                          companyName,
                          exchangeRate,
                          bankakAccountName,
                          bankakAccountNumber
                        );
                        openWhatsApp(active.phone, msg);
                      }}
                      className="press-spring flex min-h-[42px] items-center gap-1.5 rounded-full bg-[#128C7E] px-4 text-xs font-extrabold text-white cursor-pointer"
                    >
                      <MessageCircle className="h-4 w-4" />
                      <span>تذكير واتساب</span>
                    </button>
                  </div>

                  {/* Phone row */}
                  <div className="mt-3 flex items-center gap-2">
                    {editingPhone ? (
                      <>
                        <input
                          type="tel"
                          dir="ltr"
                          value={phoneDraft}
                          onChange={(e) => setPhoneDraft(e.target.value)}
                          placeholder="0912345678"
                          className="font-latin min-h-[38px] flex-1 rounded-xl border px-3 text-xs font-bold outline-none"
                          style={{
                            background: "var(--bg-surface-low)",
                            borderColor: "var(--border-subtle)",
                            color: "var(--text-primary)",
                          }}
                        />
                        <button
                          type="button"
                          onClick={async () => {
                            await onUpdatePhone(active.customerName, phoneDraft);
                            setEditingPhone(false);
                          }}
                          className="min-h-[38px] rounded-xl px-3 text-xs font-bold cursor-pointer"
                          style={{
                            background: "var(--primary)",
                            color: "var(--on-primary)",
                          }}
                        >
                          حفظ
                        </button>
                      </>
                    ) : (
                      <button
                        type="button"
                        onClick={() => {
                          setPhoneDraft(active.phone);
                          setEditingPhone(true);
                        }}
                        className="flex items-center gap-1.5 text-xs font-bold cursor-pointer"
                        style={{ color: "var(--primary)" }}
                      >
                        <Phone className="h-3.5 w-3.5" />
                        <span>
                          {active.phone
                            ? `واتساب: ${active.phone} (تعديل)`
                            : "+ إضافة رقم واتساب العميل"}
                        </span>
                      </button>
                    )}
                  </div>
                </div>

                {/* Record New Settlement */}
                <div
                  className="flex flex-col gap-2.5 rounded-2xl border p-4"
                  style={{
                    background: "var(--bg-surface-low)",
                    borderColor: "var(--border-subtle)",
                  }}
                >
                  <p className="text-xs font-extrabold">تسجيل دفعة سداد جديدة</p>
                  <div className="grid grid-cols-2 gap-2">
                    {(["SDG", "USD"] as const).map((curr) => (
                      <button
                        key={curr}
                        type="button"
                        onClick={() => setPayCurrency(curr)}
                        className="min-h-[40px] rounded-full border text-xs font-extrabold cursor-pointer"
                        style={{
                          background:
                            payCurrency === curr
                              ? "var(--primary-container)"
                              : "var(--bg-card)",
                          color:
                            payCurrency === curr
                              ? "var(--on-primary-container)"
                              : "var(--text-primary)",
                          borderColor:
                            payCurrency === curr
                              ? "var(--primary)"
                              : "var(--border-subtle)",
                        }}
                      >
                        {curr === "USD" ? "دولار ($)" : "جنيه / بنكك (ج.س)"}
                      </button>
                    ))}
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <input
                      type="number"
                      step="0.01"
                      value={amountDraft}
                      onChange={(e) => setAmountDraft(e.target.value)}
                      placeholder={
                        payCurrency === "USD" ? "المبلغ ($)" : "المبلغ (ج.س)"
                      }
                      className="font-latin min-h-[42px] rounded-xl border px-3 text-sm font-bold outline-none"
                      style={{
                        background: "var(--bg-card)",
                        borderColor: "var(--border-subtle)",
                        color: "var(--text-primary)",
                      }}
                    />
                    <input
                      type="number"
                      step="0.01"
                      value={rateDraft}
                      onChange={(e) => setRateDraft(e.target.value)}
                      placeholder="سعر الدولار اليوم"
                      className="font-latin min-h-[42px] rounded-xl border px-3 text-sm font-bold outline-none"
                      style={{
                        background: "var(--bg-card)",
                        borderColor: "var(--border-subtle)",
                        color: "var(--text-primary)",
                      }}
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <select
                      value={method}
                      onChange={(e) => setMethod(e.target.value)}
                      className="min-h-[42px] rounded-xl border px-3 text-xs font-bold outline-none"
                      style={{
                        background: "var(--bg-card)",
                        borderColor: "var(--border-subtle)",
                        color: "var(--text-primary)",
                      }}
                    >
                      <option value={PaymentMethods.BANKAK}>بنكك</option>
                      <option value={PaymentMethods.CASH}>نقدي</option>
                    </select>
                    <input
                      type="text"
                      value={bankakRef}
                      onChange={(e) => setBankakRef(e.target.value)}
                      placeholder="رقم عملية بنكك (اختياري)"
                      className="font-latin min-h-[42px] rounded-xl border px-3 text-xs font-bold outline-none"
                      style={{
                        background: "var(--bg-card)",
                        borderColor: "var(--border-subtle)",
                        color: "var(--text-primary)",
                      }}
                    />
                  </div>
                  <input
                    type="text"
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                    placeholder="ملاحظة (اختياري)"
                    className="min-h-[40px] rounded-xl border px-3 text-xs font-semibold outline-none"
                    style={{
                      background: "var(--bg-card)",
                      borderColor: "var(--border-subtle)",
                      color: "var(--text-primary)",
                    }}
                  />
                  {enteredNum > 0 && (
                    <p
                      className="text-xs font-bold"
                      style={{ color: "var(--in-fg)" }}
                    >
                      سيُخصم من الدين: {fmtUsd(previewUsd)} (يعادل{" "}
                      {fmtNum(previewSdg)} ج.س بسعر {fmtNum(usedRate)})
                    </p>
                  )}
                  <button
                    type="button"
                    disabled={enteredNum <= 0}
                    onClick={handleSavePayment}
                    className="press-spring flex min-h-[46px] items-center justify-center gap-2 rounded-full text-sm font-extrabold cursor-pointer disabled:opacity-50"
                    style={{
                      background: "var(--primary)",
                      color: "var(--on-primary)",
                    }}
                  >
                    <CheckCircle2 className="h-4 w-4" />
                    <span>تسجيل الدفعة وتحديث الرصيد</span>
                  </button>
                </div>

                {/* Payment History */}
                {active.payments.length > 0 && (
                  <div className="flex flex-col gap-1.5">
                    <p
                      className="text-xs font-extrabold"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      سجل الدفعات السابقة ({active.payments.length})
                    </p>
                    {active.payments.map((p) => (
                      <div
                        key={p.docId}
                        className="flex items-center justify-between gap-2 rounded-xl border px-3 py-2 text-xs"
                        style={{
                          background: "var(--bg-card)",
                          borderColor: "var(--border-subtle)",
                        }}
                      >
                        <div>
                          <p className="font-extrabold">
                            {fmtUsd(p.amountUsd)}{" "}
                            <span
                              className="font-semibold"
                              style={{ color: "var(--text-secondary)" }}
                            >
                              • {p.method} ({fmtNum(p.amountSdg)} ج.س بسعر{" "}
                              {fmtNum(p.exchangeRateUsed)})
                            </span>
                          </p>
                          <p
                            className="text-[11px]"
                            style={{ color: "var(--text-secondary)" }}
                          >
                            {p.date}
                            {p.bankakRef ? ` • مرجع: ${p.bankakRef}` : ""}
                            {p.note ? ` • ${p.note}` : ""}
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => onDeletePayment(p)}
                          aria-label="حذف الدفعة"
                          className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full cursor-pointer"
                          style={{ color: "var(--out-fg)" }}
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </div>
    </ModalShell>
  );
}
