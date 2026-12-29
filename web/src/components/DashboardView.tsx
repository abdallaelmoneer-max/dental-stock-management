import { useEffect, useMemo, useState } from "react";
import {
  AlertTriangle,
  Archive,
  ArrowLeftRight,
  Check,
  Edit3,
  FilePlus2,
  MessageCircle,
  Package,
  Phone,
  Search,
  ShoppingCart,
  TrendingUp,
  UserPlus,
  Users,
  Wallet,
} from "lucide-react";
import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_USD_RATE,
  fmtCurrency,
  fmtNum,
  getCostSdg,
  getCurrentQty,
  getStockStatus,
  LicenseStatus,
  remainingTrialDays,
  StockStatus,
  type CustomerRecord,
  type ForeignCurrency,
  type Invoice,
  type LicenseRecord,
  type Product,
} from "../types/models";
import { openWhatsApp, sanitizePhoneForWhatsApp } from "../lib/shareInvoice";
import { ModalShell } from "./BrandUI";
import { CustomerFormModal } from "./CustomerFormModal";
import { MonthlySalesChart } from "./MonthlySalesChart";

export function DashboardView({
  exchangeRate,
  egpExchangeRate,
  baseCurrency,
  products,
  invoices,
  customerRecords,
  archivedCount,
  teamCount,
  inviteCode,
  totalReceivablesUsd,
  debtorsCount,
  licenseRecord,
  cartItemCount,
  cartIsProforma,
  onOpenTeam,
  onOpenDebts,
  onViewArchivedInvoices,
  onUpdateRate,
  onUpdateEgpRate,
  onUpdateBaseCurrency,
  onAddCustomer,
  onUpdateCustomerPhone,
  onStartNewSale,
  onStartProforma,
  onResumeCart,
  onViewProformaInvoices,
  onViewLowStock,
  onViewOutStock,
  onViewAllInventory,
}: {
  exchangeRate: number;
  egpExchangeRate: number;
  baseCurrency: ForeignCurrency;
  products: Product[];
  invoices: Invoice[];
  customerRecords: CustomerRecord[];
  archivedCount: number;
  teamCount: number;
  inviteCode: string;
  totalReceivablesUsd: number;
  debtorsCount: number;
  licenseRecord: LicenseRecord | null;
  cartItemCount: number;
  cartIsProforma: boolean;
  onOpenTeam: () => void;
  onOpenDebts: () => void;
  onViewArchivedInvoices: () => void;
  onUpdateRate: (rate: number) => void;
  onUpdateEgpRate: (rate: number) => void;
  onUpdateBaseCurrency: (curr: ForeignCurrency) => void;
  onAddCustomer: (name: string, phone: string) => void;
  onUpdateCustomerPhone: (customerName: string, phone: string) => void | Promise<void>;
  onStartNewSale: () => void;
  onStartProforma: () => void;
  onResumeCart: () => void;
  onViewProformaInvoices: () => void;
  onViewLowStock: () => void;
  onViewOutStock: () => void;
  onViewAllInventory: () => void;
}) {
  const safeUsdRate = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
  const safeEgpRate = egpExchangeRate > 0 ? egpExchangeRate : DEFAULT_EGP_RATE;
  const activeRate = baseCurrency === "EGP" ? safeEgpRate : safeUsdRate;
  const refSymbol = CurrencyCodes.symbol(baseCurrency);
  const refShort = CurrencyCodes.shortLabelAr(baseCurrency);

  const [usdDraft, setUsdDraft] = useState(String(safeUsdRate));
  const [egpDraft, setEgpDraft] = useState(String(safeEgpRate));
  const [usdError, setUsdError] = useState<string | null>(null);
  const [egpError, setEgpError] = useState<string | null>(null);
  const [confirmJump, setConfirmJump] = useState<{
    currency: ForeignCurrency;
    oldRate: number;
    newRate: number;
  } | null>(null);

  const [showAddCustomer, setShowAddCustomer] = useState(false);
  const [editingCustomer, setEditingCustomer] = useState<CustomerRecord | null>(null);
  const [customerSearch, setCustomerSearch] = useState("");

  useEffect(() => {
    setUsdDraft(String(safeUsdRate));
    setUsdError(null);
  }, [safeUsdRate]);

  useEffect(() => {
    setEgpDraft(String(safeEgpRate));
    setEgpError(null);
  }, [safeEgpRate]);

  const parsedUsdDraft = Number.parseFloat(usdDraft);
  const parsedEgpDraft = Number.parseFloat(egpDraft);
  const usdDirty =
    Number.isFinite(parsedUsdDraft) &&
    Math.abs(parsedUsdDraft - safeUsdRate) > 0.001;
  const egpDirty =
    Number.isFinite(parsedEgpDraft) &&
    Math.abs(parsedEgpDraft - safeEgpRate) > 0.001;

  const submitRate = (currency: ForeignCurrency) => {
    const raw = currency === "USD" ? usdDraft.trim() : egpDraft.trim();
    const parsed = Number.parseFloat(raw);
    const oldRate = currency === "USD" ? safeUsdRate : safeEgpRate;
    const setErr = currency === "USD" ? setUsdError : setEgpError;
    if (!raw || !Number.isFinite(parsed) || parsed <= 0) {
      setErr("أدخل سعر صرف صحيح أكبر من صفر");
      return;
    }
    setErr(null);
    if (oldRate > 0 && Math.abs(parsed - oldRate) / oldRate > 0.3) {
      setConfirmJump({ currency, oldRate, newRate: parsed });
      return;
    }
    if (currency === "USD") onUpdateRate(parsed);
    else onUpdateEgpRate(parsed);
  };

  const finalInvoices = invoices.filter((i) => i.isFinal);
  const proformaCount = invoices.filter((i) => i.isProforma).length;

  const totalSalesSdg = finalInvoices.reduce(
    (s, i) => s + (i.netTotalSdg > 0 ? i.netTotalSdg : i.netTotalUsd * safeUsdRate),
    0
  );
  const totalProfitSdg = finalInvoices.reduce(
    (s, i) => s + (i.netProfitSdg !== 0 ? i.netProfitSdg : i.netProfitUsd * safeUsdRate),
    0
  );
  const totalSalesRef =
    baseCurrency === "EGP"
      ? safeEgpRate > 0
        ? totalSalesSdg / safeEgpRate
        : 0
      : finalInvoices.reduce((s, i) => s + i.netTotalUsd, 0);
  const totalProfitRef =
    baseCurrency === "EGP"
      ? safeEgpRate > 0
        ? totalProfitSdg / safeEgpRate
        : 0
      : finalInvoices.reduce((s, i) => s + i.netProfitUsd, 0);

  const inventoryCostSdg = products.reduce(
    (s, p) => s + getCurrentQty(p) * getCostSdg(p, safeUsdRate, safeEgpRate),
    0
  );
  const inventoryCostRef = activeRate > 0 ? inventoryCostSdg / activeRate : 0;

  const totalReceivablesSdg = totalReceivablesUsd * safeUsdRate;
  const totalReceivablesRef =
    baseCurrency === "EGP"
      ? safeEgpRate > 0
        ? totalReceivablesSdg / safeEgpRate
        : 0
      : totalReceivablesUsd;

  const lowStockCount = products.filter(
    (p) => getStockStatus(p) === StockStatus.LOW
  ).length;
  const outStockCount = products.filter(
    (p) => getStockStatus(p) === StockStatus.OUT
  ).length;
  const trialDays = remainingTrialDays(licenseRecord);

  const filteredCustomers = useMemo(() => {
    const q = customerSearch.trim().toLowerCase();
    if (!q) return customerRecords;
    return customerRecords.filter(
      (c) =>
        c.name.toLowerCase().includes(q) ||
        c.phone.toLowerCase().includes(q)
    );
  }, [customerRecords, customerSearch]);

  const existingNames = useMemo(
    () => customerRecords.map((c) => c.name),
    [customerRecords]
  );

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-4 p-4 pb-28 md:p-6 md:pb-8">
      {/* Hero Financial Summary Card */}
      <div className="a2-header-gradient relative overflow-hidden rounded-[28px] border border-[#00A9CE]/40 p-5 text-white shadow-lg md:p-7">
        <div className="flex flex-col gap-5 md:flex-row md:items-center md:justify-between">
          <div className="space-y-2">
            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-full bg-white/15 px-3 py-1 text-xs font-bold backdrop-blur-xs">
                صافي المبيعات ({finalInvoices.length} فاتورة نهائية)
              </span>
              <span className="rounded-full bg-[#00A9CE]/25 px-3 py-1 text-xs font-bold text-[#DFF7FC]">
                1 {refSymbol} = {fmtNum(activeRate)} ج.س
              </span>
              {licenseRecord?.status === LicenseStatus.TRIAL && (
                <span className="rounded-full bg-[#FFCA6B]/25 px-3 py-1 text-xs font-extrabold text-[#FFE5AC]">
                  تجريبي: {trialDays} يوم متبقي
                </span>
              )}
              {licenseRecord?.status === LicenseStatus.ACTIVE && (
                <span className="rounded-full bg-[#2FD1B4]/25 px-3 py-1 text-xs font-extrabold text-[#C7F7ED]">
                  ترخيص مفعّل مدى الحياة
                </span>
              )}
            </div>
            <p className="text-3xl font-extrabold tracking-tight md:text-4xl">
              {fmtCurrency(totalSalesRef, baseCurrency)}
            </p>
            <p className="text-xs font-semibold text-white/80">
              المعادل بسعر اليوم: {fmtNum(totalSalesRef * activeRate)} ج.س
            </p>
          </div>

          <div className="flex flex-col gap-2.5 sm:flex-row md:flex-col md:min-w-[240px]">
            <div className="rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur-xs">
              <div className="flex items-center gap-2 text-xs text-[#9EF0E0]">
                <TrendingUp className="h-4 w-4" />
                <span className="font-bold">صافي الربح المحقق</span>
              </div>
              <p className="mt-1 text-xl font-extrabold">
                {fmtCurrency(totalProfitRef, baseCurrency)}
              </p>
              <p className="text-[11px] text-white/75">
                ≈ {fmtNum(totalProfitRef * activeRate)} ج.س
              </p>
            </div>
          </div>
        </div>

        {/* Primary Quick Actions */}
        <div className="mt-5 grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
          <button
            type="button"
            onClick={onStartNewSale}
            className="press-spring flex min-h-[52px] items-center justify-center gap-2 rounded-full bg-white px-5 text-sm font-extrabold text-[#0B1C2C] shadow-sm cursor-pointer"
          >
            <ShoppingCart className="h-4 w-4" />
            <span>فاتورة مبيعات جديدة</span>
          </button>
          <button
            type="button"
            onClick={onStartProforma}
            className="press-spring flex min-h-[52px] items-center justify-center gap-2 rounded-full border border-[#00A9CE]/70 bg-[#00A9CE]/20 px-5 text-sm font-extrabold text-[#E8F9FD] cursor-pointer"
          >
            <FilePlus2 className="h-4 w-4" />
            <span>فاتورة مبدئية (عرض سعر)</span>
          </button>
          {cartItemCount > 0 && (
            <button
              type="button"
              onClick={onResumeCart}
              className="press-spring flex min-h-[52px] items-center justify-center gap-2 rounded-full border border-white/30 bg-white/15 px-5 text-sm font-bold text-white cursor-pointer sm:col-span-2 lg:col-span-1"
            >
              <span>
                استكمال السلة ({cartItemCount}{" "}
                {cartIsProforma ? "مبدئية" : "نهائية"})
              </span>
            </button>
          )}
        </div>
      </div>

      {/* Prominent Debt Ledger + Team + Archive Strip */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <button
          type="button"
          onClick={onOpenDebts}
          className="expressive-card expressive-card-interactive flex min-h-[76px] items-center justify-between rounded-3xl px-5 py-4 text-right cursor-pointer"
          style={{
            background: "var(--low-bg)",
            color: "var(--low-fg)",
            borderColor: "var(--low-fg)",
          }}
        >
          <div className="flex items-center gap-3">
            <Wallet className="h-6 w-6" />
            <div>
              <p className="text-xs font-bold opacity-90">
                الديون والآجل ({debtorsCount} عميل)
              </p>
              <p className="text-base font-extrabold">
                {fmtCurrency(totalReceivablesRef, baseCurrency)}
              </p>
            </div>
          </div>
          <span className="text-xs font-extrabold underline">فتح</span>
        </button>

        <button
          type="button"
          onClick={onOpenTeam}
          className="expressive-card expressive-card-interactive flex min-h-[76px] items-center justify-between rounded-3xl px-5 py-4 text-right cursor-pointer"
          style={{
            background: "var(--proforma-bg)",
            color: "var(--proforma-fg)",
            borderColor: "var(--proforma-accent)",
          }}
        >
          <div className="flex items-center gap-3">
            <Users className="h-6 w-6" />
            <div>
              <p className="text-xs font-bold opacity-85">
                الإدارة • {teamCount} أدمن
              </p>
              <p className="font-latin text-base font-extrabold tracking-widest">
                {inviteCode ? `كود: ${inviteCode}` : "إدارة الفريق"}
              </p>
            </div>
          </div>
          <span className="text-xs font-extrabold underline">عرض</span>
        </button>

        <button
          type="button"
          onClick={onViewArchivedInvoices}
          className="expressive-card expressive-card-interactive flex min-h-[76px] items-center justify-between rounded-3xl px-5 py-4 text-right cursor-pointer"
          style={
            archivedCount > 0
              ? {
                  background: "var(--out-bg)",
                  color: "var(--out-fg)",
                  borderColor: "var(--out-fg)",
                }
              : undefined
          }
        >
          <div className="flex items-center gap-3">
            <Archive className="h-6 w-6" />
            <div>
              <p className="text-xs font-bold opacity-85">أرشيف المحذوفات</p>
              <p className="text-base font-extrabold">
                {archivedCount} فاتورة محفوظة
              </p>
            </div>
          </div>
          <span className="text-xs font-extrabold underline">فتح</span>
        </button>
      </div>

      {/* Bento KPI Grid */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <KpiCard
          title="قيمة المخزون (تكلفة)"
          value={fmtCurrency(inventoryCostRef, baseCurrency)}
          sub={`≈ ${fmtNum(inventoryCostSdg)} ج.س • ${products.length} صنف`}
          icon={<Package className="h-5 w-5" />}
          onClick={onViewAllInventory}
        />
        <KpiCard
          title={`الآجل (مثبّت بـ ${refShort})`}
          value={fmtCurrency(totalReceivablesRef, baseCurrency)}
          sub={`≈ ${fmtNum(totalReceivablesSdg)} ج.س بسعر اليوم`}
          icon={<Wallet className="h-5 w-5" />}
          tone="low"
          onClick={onOpenDebts}
        />
        <KpiCard
          title="فواتير مبدئية"
          value={`${proformaCount}`}
          sub="عروض أسعار لم تُخصم بعد"
          icon={<FilePlus2 className="h-5 w-5" />}
          tone="gold"
          onClick={onViewProformaInvoices}
        />
        <KpiCard
          title="تنبيهات المخزون"
          value={`${lowStockCount} منخفض • ${outStockCount} منتهي`}
          sub="اضغط لمراجعة الأصناف"
          icon={<AlertTriangle className="h-5 w-5" />}
          tone={outStockCount > 0 ? "out" : lowStockCount > 0 ? "low" : "in"}
          onClick={outStockCount > 0 ? onViewOutStock : onViewLowStock}
        />
      </div>

      {/* Monthly Sales & Profit Recharts Chart */}
      <MonthlySalesChart
        invoices={invoices}
        baseCurrency={baseCurrency}
        usdRate={safeUsdRate}
        egpRate={safeEgpRate}
      />

      {/* Refined Dual Reference Currency & Exchange Rates + Unified Customer Directory */}
      <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
        {/* Dual Exchange Rate Card */}
        <div className="expressive-card flex flex-col gap-3.5 rounded-3xl p-5">
          <div className="flex items-center gap-2.5">
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
              style={{
                background: "var(--primary-container)",
                color: "var(--on-primary-container)",
              }}
            >
              <ArrowLeftRight className="h-5 w-5" />
            </div>
            <div>
              <h3 className="text-sm font-extrabold">
                العملة المرجعية وأسعار الصرف
              </h3>
              <p className="text-xs" style={{ color: "var(--text-secondary)" }}>
                اختر العملة النشطة واضبط كل سعر صرف في حقله المنفصل بدقة.
              </p>
            </div>
          </div>

          {/* Segmented Base Currency Toggle */}
          <div
            className="grid grid-cols-2 gap-1.5 rounded-2xl border p-1"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--border-subtle)",
            }}
          >
            {(["USD", "EGP"] as const).map((curr) => {
              const isActive = baseCurrency === curr;
              return (
                <button
                  key={curr}
                  type="button"
                  onClick={() => {
                    if (!isActive) onUpdateBaseCurrency(curr);
                  }}
                  className="press-spring flex min-h-[44px] items-center justify-center gap-1.5 rounded-xl px-3 text-xs font-extrabold cursor-pointer"
                  style={{
                    background: isActive ? "var(--primary)" : "transparent",
                    color: isActive
                      ? "var(--on-primary)"
                      : "var(--text-primary)",
                  }}
                >
                  {isActive && <Check className="h-3.5 w-3.5" />}
                  <span>
                    {curr === "USD" ? "دولار (USD $)" : "جنيه مصري (EGP ج.م)"}
                  </span>
                </button>
              );
            })}
          </div>

          {/* USD Equation Row */}
          <RateEquationBox
            currency="USD"
            label="الدولار الأمريكي"
            equationPrefix="1 $ ="
            isActive={baseCurrency === "USD"}
            draft={usdDraft}
            savedRate={safeUsdRate}
            dirty={usdDirty}
            error={usdError}
            onDraftChange={(v) => {
              setUsdDraft(v);
              setUsdError(null);
            }}
            onSave={() => submitRate("USD")}
          />

          {/* EGP Equation Row */}
          <RateEquationBox
            currency="EGP"
            label="الجنيه المصري"
            equationPrefix="1 ج.م ="
            isActive={baseCurrency === "EGP"}
            draft={egpDraft}
            savedRate={safeEgpRate}
            dirty={egpDirty}
            error={egpError}
            onDraftChange={(v) => {
              setEgpDraft(v);
              setEgpError(null);
            }}
            onSave={() => submitRate("EGP")}
          />
        </div>

        {/* Unified Customer Directory */}
        <div className="expressive-card flex flex-col gap-3 rounded-3xl p-5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <div
                className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
                style={{
                  background: "var(--in-bg)",
                  color: "var(--in-fg)",
                }}
              >
                <UserPlus className="h-5 w-5" />
              </div>
              <div>
                <h3 className="text-sm font-extrabold">
                  دليل العملاء ({customerRecords.length})
                </h3>
                <p
                  className="text-xs"
                  style={{ color: "var(--text-secondary)" }}
                >
                  أضف عميلاً أو عدّل رقم الواتساب للمراسلة المباشرة.
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setShowAddCustomer(true)}
              className="press-spring flex min-h-[44px] items-center gap-1.5 rounded-full px-4 text-xs font-extrabold cursor-pointer"
              style={{
                background: "var(--primary)",
                color: "var(--on-primary)",
              }}
            >
              <UserPlus className="h-4 w-4" />
              <span>إضافة عميل جديد</span>
            </button>
          </div>

          {customerRecords.length > 5 && (
            <div className="relative">
              <Search
                className="pointer-events-none absolute top-1/2 right-3.5 h-4 w-4 -translate-y-1/2"
                style={{ color: "var(--text-secondary)" }}
              />
              <input
                type="text"
                value={customerSearch}
                onChange={(e) => setCustomerSearch(e.target.value)}
                placeholder="ابحث بالاسم أو رقم الهاتف..."
                className="min-h-[42px] w-full rounded-full border pr-10 pl-4 text-xs font-semibold outline-none"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            </div>
          )}

          {filteredCustomers.length === 0 ? (
            <div
              className="flex min-h-[120px] flex-col items-center justify-center rounded-2xl border border-dashed p-4 text-center text-xs"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-secondary)",
              }}
            >
              {customerRecords.length === 0
                ? "لا يوجد عملاء بعد. اضغط «إضافة عميل جديد» للبدء."
                : "لا توجد نتائج مطابقة للبحث."}
            </div>
          ) : (
            <div className="flex max-h-[270px] flex-col gap-2 overflow-y-auto pl-0.5">
              {filteredCustomers.map((c) => {
                const waDigits = sanitizePhoneForWhatsApp(c.phone);
                return (
                  <div
                    key={c.docId}
                    className="flex items-center justify-between gap-2 rounded-2xl border px-3.5 py-2.5"
                    style={{
                      background: "var(--bg-surface-low)",
                      borderColor: "var(--border-subtle)",
                    }}
                  >
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-extrabold">{c.name}</p>
                      <p
                        className="flex items-center gap-1 text-[11px] font-semibold"
                        style={{
                          color: c.phone
                            ? "var(--text-secondary)"
                            : "var(--low-fg)",
                        }}
                      >
                        <Phone className="h-3 w-3 shrink-0" />
                        <span dir={c.phone ? "ltr" : "rtl"} className={c.phone ? "font-latin" : ""}>
                          {c.phone || "بدون رقم واتساب"}
                        </span>
                      </p>
                    </div>
                    <div className="flex shrink-0 items-center gap-1">
                      {waDigits.length >= 9 && (
                        <button
                          type="button"
                          aria-label={`فتح واتساب ${c.name}`}
                          onClick={() => openWhatsApp(c.phone, "")}
                          className="tap-target flex items-center justify-center rounded-full text-[#128C7E] hover:bg-[#128C7E]/10 cursor-pointer"
                        >
                          <MessageCircle className="h-4 w-4" />
                        </button>
                      )}
                      <button
                        type="button"
                        aria-label={`تعديل رقم ${c.name}`}
                        onClick={() => setEditingCustomer(c)}
                        className="tap-target flex items-center justify-center rounded-full hover:bg-black/5 cursor-pointer"
                        style={{ color: "var(--primary)" }}
                      >
                        <Edit3 className="h-4 w-4" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {showAddCustomer && (
        <CustomerFormModal
          existingNames={existingNames}
          onSave={onAddCustomer}
          onClose={() => setShowAddCustomer(false)}
        />
      )}

      {editingCustomer && (
        <CustomerFormModal
          isEditing
          initialName={editingCustomer.name}
          initialPhone={editingCustomer.phone}
          onSave={async (_name, phone) => {
            await onUpdateCustomerPhone(editingCustomer.name, phone);
          }}
          onClose={() => setEditingCustomer(null)}
        />
      )}

      {confirmJump && (
        <ModalShell
          title="تأكيد تغيير كبير في سعر الصرف"
          onClose={() => setConfirmJump(null)}
          maxWidth="max-w-sm"
        >
          <div className="flex flex-col gap-4">
            <p className="text-sm leading-relaxed">
              السعر الجديد لـ{" "}
              <strong>{CurrencyCodes.labelAr(confirmJump.currency)}</strong>{" "}
              يختلف بأكثر من <strong>30%</strong> عن السعر الحالي:
            </p>
            <div
              className="rounded-2xl p-3 text-center text-sm font-extrabold"
              style={{
                background: "var(--low-bg)",
                color: "var(--low-fg)",
              }}
            >
              {fmtNum(confirmJump.oldRate)} ← {fmtNum(confirmJump.newRate)} ج.س
            </div>
            <div className="flex gap-2.5">
              <button
                type="button"
                onClick={() => setConfirmJump(null)}
                className="min-h-[48px] flex-1 rounded-full border text-sm font-bold cursor-pointer"
                style={{ borderColor: "var(--border-subtle)" }}
              >
                إلغاء
              </button>
              <button
                type="button"
                onClick={() => {
                  if (confirmJump.currency === "USD") {
                    onUpdateRate(confirmJump.newRate);
                  } else {
                    onUpdateEgpRate(confirmJump.newRate);
                  }
                  setConfirmJump(null);
                }}
                className="min-h-[48px] flex-1 rounded-full text-sm font-extrabold cursor-pointer"
                style={{
                  background: "var(--primary)",
                  color: "var(--on-primary)",
                }}
              >
                تأكيد الحفظ
              </button>
            </div>
          </div>
        </ModalShell>
      )}
    </div>
  );
}

function RateEquationBox({
  currency,
  label,
  equationPrefix,
  isActive,
  draft,
  savedRate,
  dirty,
  error,
  onDraftChange,
  onSave,
}: {
  currency: ForeignCurrency;
  label: string;
  equationPrefix: string;
  isActive: boolean;
  draft: string;
  savedRate: number;
  dirty: boolean;
  error: string | null;
  onDraftChange: (v: string) => void;
  onSave: () => void;
}) {
  const numericPreview = Number.parseFloat(draft);
  const previewRate =
    Number.isFinite(numericPreview) && numericPreview > 0
      ? numericPreview
      : savedRate;
  const symbol = CurrencyCodes.symbol(currency);

  return (
    <div
      className="flex flex-col gap-2 rounded-2xl border-[1.5px] p-3.5 transition"
      style={{
        background: isActive
          ? "color-mix(in srgb, var(--primary) 9%, var(--bg-card))"
          : "var(--bg-surface-low)",
        borderColor: error
          ? "var(--out-fg)"
          : isActive
            ? "color-mix(in srgb, var(--primary) 55%, transparent)"
            : "var(--border-subtle)",
      }}
    >
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs font-extrabold">{label}</span>
        {isActive && (
          <span
            className="rounded-full px-2.5 py-0.5 text-[10px] font-extrabold"
            style={{
              background: "var(--primary)",
              color: "var(--on-primary)",
            }}
          >
            النشط حالياً
          </span>
        )}
      </div>

      <div className="flex items-center gap-2">
        <span
          className="font-latin shrink-0 text-sm font-extrabold"
          style={{ color: isActive ? "var(--primary)" : "var(--text-secondary)" }}
        >
          {equationPrefix}
        </span>
        <input
          type="number"
          step="any"
          dir="ltr"
          value={draft}
          onChange={(e) => onDraftChange(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter" && dirty) onSave();
          }}
          className="font-latin min-h-[44px] min-w-0 flex-1 rounded-xl border px-3 text-sm font-extrabold outline-none"
          style={{
            background: "var(--bg-card)",
            borderColor: error
              ? "var(--out-fg)"
              : isActive
                ? "color-mix(in srgb, var(--primary) 45%, transparent)"
                : "var(--border-subtle)",
            color: "var(--text-primary)",
          }}
        />
        <span className="shrink-0 text-xs font-bold" style={{ color: "var(--text-secondary)" }}>
          ج.س
        </span>
        <button
          type="button"
          disabled={!dirty}
          onClick={onSave}
          className="press-spring min-h-[44px] shrink-0 rounded-full px-4 text-xs font-extrabold cursor-pointer disabled:opacity-40"
          style={{
            background: isActive ? "var(--primary)" : "var(--text-primary)",
            color: "var(--on-primary)",
          }}
        >
          حفظ
        </button>
      </div>

      {error ? (
        <p className="text-[11px] font-bold" style={{ color: "var(--out-fg)" }}>
          {error}
        </p>
      ) : (
        <p
          className="text-[11px] font-semibold"
          style={{ color: "var(--text-secondary)" }}
        >
          معاينة: <strong className="font-latin">100 {symbol}</strong> ={" "}
          <strong>{fmtNum(100 * previewRate)} ج.س</strong>
        </p>
      )}
    </div>
  );
}

function KpiCard({
  title,
  value,
  sub,
  icon,
  tone = "default",
  onClick,
}: {
  title: string;
  value: string;
  sub: string;
  icon: React.ReactNode;
  tone?: "default" | "in" | "low" | "out" | "gold";
  onClick: () => void;
}) {
  const iconStyle =
    tone === "in"
      ? { background: "var(--in-bg)", color: "var(--in-fg)" }
      : tone === "low"
        ? { background: "var(--low-bg)", color: "var(--low-fg)" }
        : tone === "out"
          ? { background: "var(--out-bg)", color: "var(--out-fg)" }
          : tone === "gold"
            ? { background: "var(--proforma-bg)", color: "var(--proforma-fg)" }
            : {
                background: "var(--primary-container)",
                color: "var(--on-primary-container)",
              };

  return (
    <button
      type="button"
      onClick={onClick}
      className="expressive-card expressive-card-interactive flex flex-col items-start gap-2.5 rounded-3xl p-4 text-right cursor-pointer"
    >
      <div
        className="flex h-10 w-10 items-center justify-center rounded-xl"
        style={iconStyle}
      >
        {icon}
      </div>
      <div>
        <p
          className="text-xs font-bold"
          style={{ color: "var(--text-secondary)" }}
        >
          {title}
        </p>
        <p className="mt-0.5 text-lg font-extrabold">{value}</p>
        <p
          className="mt-0.5 text-[11px]"
          style={{ color: "var(--text-secondary)" }}
        >
          {sub}
        </p>
      </div>
    </button>
  );
}
