import { useMemo, useState } from "react";
import {
  AlertTriangle,
  Archive,
  CalendarClock,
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
  DEFAULT_EXPIRY_ALERT_DAYS,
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
import { CustomerFormModal } from "./CustomerFormModal";
import { MonthlySalesChart } from "./MonthlySalesChart";

export function DashboardView({
  exchangeRate,
  egpExchangeRate,
  baseCurrency,
  expiryAlertDays = DEFAULT_EXPIRY_ALERT_DAYS,
  expiredCount = 0,
  expiringSoonCount = 0,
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
  onAddCustomer,
  onUpdateCustomerPhone,
  onStartNewSale,
  onStartProforma,
  onResumeCart,
  onViewProformaInvoices,
  onViewLowStock,
  onViewOutStock,
  onViewExpiringProducts,
  onViewExpiredProducts,
  onViewAllInventory,
}: {
  exchangeRate: number;
  egpExchangeRate: number;
  baseCurrency: ForeignCurrency;
  expiryAlertDays?: number;
  expiredCount?: number;
  expiringSoonCount?: number;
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
  onAddCustomer: (name: string, phone: string) => void;
  onUpdateCustomerPhone: (customerName: string, phone: string) => void | Promise<void>;
  onStartNewSale: () => void;
  onStartProforma: () => void;
  onResumeCart: () => void;
  onViewProformaInvoices: () => void;
  onViewLowStock: () => void;
  onViewOutStock: () => void;
  onViewExpiringProducts: () => void;
  onViewExpiredProducts: () => void;
  onViewAllInventory: () => void;
}) {
  const safeUsdRate = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
  const safeEgpRate = egpExchangeRate > 0 ? egpExchangeRate : DEFAULT_EGP_RATE;
  const activeRate = baseCurrency === "EGP" ? safeEgpRate : safeUsdRate;
  const refSymbol = CurrencyCodes.symbol(baseCurrency);
  const refShort = CurrencyCodes.shortLabelAr(baseCurrency);

  const [showAddCustomer, setShowAddCustomer] = useState(false);
  const [editingCustomer, setEditingCustomer] = useState<CustomerRecord | null>(null);
  const [customerSearch, setCustomerSearch] = useState("");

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
      {/* Hero Financial Summary Card — Clean Opaque Surface */}
      <div
        className="overflow-hidden rounded-[24px] border shadow-xs"
        style={{
          background: "var(--bg-card)",
          borderColor: "var(--border-subtle)",
        }}
      >
        <div className="h-1 w-full" style={{ background: "var(--primary)" }} />
        <div className="p-5 md:p-6">
          <div className="flex items-start justify-between gap-4">
            <div className="min-w-0 space-y-1.5">
              <div className="flex flex-wrap items-center gap-2">
                <span
                  className="inline-block h-2 w-2 rounded-full"
                  style={{ background: "var(--primary)" }}
                />
                <span
                  className="text-xs font-bold"
                  style={{ color: "var(--text-secondary)" }}
                >
                  المبيعات المحققة (النهائية)
                </span>
              </div>
              <p
                className="text-3xl font-extrabold tracking-tight md:text-4xl"
                style={{ color: "var(--text-primary)" }}
              >
                {fmtCurrency(totalSalesRef, baseCurrency)}
              </p>
              <p
                className="text-xs font-semibold"
                style={{ color: "var(--text-secondary)" }}
              >
                ≈ {fmtNum(totalSalesRef * activeRate)} ج.س •{" "}
                {finalInvoices.length} فاتورة
              </p>
              {(licenseRecord?.status === LicenseStatus.TRIAL ||
                licenseRecord?.status === LicenseStatus.ACTIVE) && (
                <span
                  className="mt-1 inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-bold"
                  style={{
                    background: "var(--bg-surface-low)",
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-secondary)",
                  }}
                >
                  <span
                    className="h-1.5 w-1.5 rounded-full"
                    style={{ background: "var(--primary)" }}
                  />
                  {licenseRecord.status === LicenseStatus.TRIAL
                    ? `تجربة مجانية • متبقي ${trialDays} يوم`
                    : "ترخيص مفعّل مدى الحياة"}
                </span>
              )}
            </div>

            <div
              className="shrink-0 rounded-2xl border px-3.5 py-2.5 text-center"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
              }}
            >
              <p
                className="text-[11px] font-semibold"
                style={{ color: "var(--text-secondary)" }}
              >
                {baseCurrency === "EGP" ? "سعر المصري" : "سعر الدولار"}
              </p>
              <p
                className="font-latin text-lg font-extrabold"
                style={{ color: "var(--text-primary)" }}
              >
                {fmtNum(activeRate)}
              </p>
              <p
                className="text-[10px] font-semibold"
                style={{ color: "var(--text-secondary)" }}
              >
                ج.س / 1 {refSymbol}
              </p>
            </div>
          </div>

          {/* Flat Net Profit Ribbon */}
          <div
            className="mt-4 flex items-center justify-between gap-3 rounded-2xl px-4 py-3"
            style={{ background: "var(--bg-surface-low)" }}
          >
            <div className="flex items-center gap-2.5">
              <div
                className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl"
                style={{
                  background: "var(--primary-container)",
                  color: "var(--on-primary-container)",
                }}
              >
                <TrendingUp className="h-4 w-4" />
              </div>
              <span
                className="text-sm font-bold"
                style={{ color: "var(--text-primary)" }}
              >
                صافي ربح المبيعات
              </span>
            </div>
            <div className="text-left">
              <p
                className="text-base font-extrabold"
                style={{ color: "var(--text-primary)" }}
              >
                {fmtCurrency(totalProfitRef, baseCurrency)}
              </p>
              <p
                className="text-[11px] font-semibold"
                style={{ color: "var(--text-secondary)" }}
              >
                ≈ {fmtNum(totalProfitRef * activeRate)} ج.س
              </p>
            </div>
          </div>

          {/* Strictly Equal, Balanced Primary & Secondary Actions */}
          <div className="mt-4 grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={onStartNewSale}
              className="press-spring flex min-h-[52px] items-center justify-center gap-2 rounded-2xl px-4 text-sm font-extrabold cursor-pointer"
              style={{
                background: "var(--primary)",
                color: "var(--on-primary)",
              }}
            >
              <ShoppingCart className="h-4 w-4 shrink-0" />
              <span className="truncate">فاتورة جديدة</span>
            </button>
            <button
              type="button"
              onClick={onStartProforma}
              className="press-spring flex min-h-[52px] items-center justify-center gap-2 rounded-2xl border px-4 text-sm font-bold cursor-pointer"
              style={{
                background: "var(--bg-surface-high)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            >
              <FilePlus2 className="h-4 w-4 shrink-0" />
              <span className="truncate">فاتورة مبدئية</span>
            </button>
          </div>
          {cartItemCount > 0 && (
            <button
              type="button"
              onClick={onResumeCart}
              className="press-spring mt-2.5 flex min-h-[48px] w-full items-center justify-center gap-2 rounded-2xl border px-4 text-sm font-bold cursor-pointer"
              style={{
                background: "var(--proforma-bg)",
                borderColor: "var(--proforma-accent)",
                color: "var(--proforma-fg)",
              }}
            >
              <span>
                استكمال السلة ({cartItemCount}{" "}
                {cartIsProforma ? "مبدئية" : "نهائية"})
              </span>
            </button>
          )}
        </div>
      </div>

      {/* Prominent Debt Ledger + Team + Archive Strip (Harmonized Opaque Cards) */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <button
          type="button"
          onClick={onOpenDebts}
          className="expressive-card expressive-card-interactive flex min-h-[76px] items-center justify-between rounded-2xl px-4 py-3.5 text-right cursor-pointer"
          style={
            totalReceivablesUsd > 0.01
              ? {
                  background: "var(--low-bg)",
                  color: "var(--low-fg)",
                  borderColor: "var(--low-fg)",
                }
              : undefined
          }
        >
          <div className="flex items-center gap-3">
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
              style={
                totalReceivablesUsd > 0.01
                  ? { background: "transparent", color: "var(--low-fg)" }
                  : {
                      background: "var(--bg-surface-low)",
                      color: "var(--primary)",
                    }
              }
            >
              <Wallet className="h-5 w-5" />
            </div>
            <div>
              <p
                className="text-xs font-bold"
                style={{
                  color:
                    totalReceivablesUsd > 0.01
                      ? "var(--low-fg)"
                      : "var(--text-secondary)",
                }}
              >
                الديون والآجل ({debtorsCount} عميل)
              </p>
              <p className="text-base font-extrabold">
                {fmtCurrency(totalReceivablesRef, baseCurrency)}
              </p>
            </div>
          </div>
          <span
            className="text-xs font-extrabold underline"
            style={{
              color:
                totalReceivablesUsd > 0.01
                  ? "var(--low-fg)"
                  : "var(--text-secondary)",
            }}
          >
            فتح
          </span>
        </button>

        <button
          type="button"
          onClick={onOpenTeam}
          className="expressive-card expressive-card-interactive flex min-h-[76px] items-center justify-between rounded-2xl px-4 py-3.5 text-right cursor-pointer"
        >
          <div className="flex items-center gap-3">
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
              style={{
                background: "var(--bg-surface-low)",
                color: "var(--primary)",
              }}
            >
              <Users className="h-5 w-5" />
            </div>
            <div>
              <p
                className="text-xs font-bold"
                style={{ color: "var(--text-secondary)" }}
              >
                الإدارة • {teamCount} أدمن
              </p>
              <p
                className="font-latin text-base font-extrabold tracking-widest"
                style={{ color: "var(--primary)" }}
              >
                {inviteCode ? `كود: ${inviteCode}` : "إدارة الفريق"}
              </p>
            </div>
          </div>
          <span
            className="text-xs font-extrabold underline"
            style={{ color: "var(--text-secondary)" }}
          >
            عرض
          </span>
        </button>

        <button
          type="button"
          onClick={onViewArchivedInvoices}
          className="expressive-card expressive-card-interactive flex min-h-[76px] items-center justify-between rounded-2xl px-4 py-3.5 text-right cursor-pointer"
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
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
              style={
                archivedCount > 0
                  ? { background: "transparent", color: "var(--out-fg)" }
                  : {
                      background: "var(--bg-surface-low)",
                      color: "var(--text-secondary)",
                    }
              }
            >
              <Archive className="h-5 w-5" />
            </div>
            <div>
              <p
                className="text-xs font-bold"
                style={{
                  color:
                    archivedCount > 0
                      ? "var(--out-fg)"
                      : "var(--text-secondary)",
                }}
              >
                أرشيف المحذوفات
              </p>
              <p className="text-base font-extrabold">
                {archivedCount} فاتورة محفوظة
              </p>
            </div>
          </div>
          <span
            className="text-xs font-extrabold underline"
            style={{
              color:
                archivedCount > 0 ? "var(--out-fg)" : "var(--text-secondary)",
            }}
          >
            فتح
          </span>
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

      {/* Conditional Expiry Alert Card */}
      {(expiredCount > 0 || expiringSoonCount > 0) && (
        <button
          type="button"
          onClick={() =>
            expiredCount > 0
              ? onViewExpiredProducts()
              : onViewExpiringProducts()
          }
          className="expressive-card expressive-card-interactive flex min-h-[72px] w-full items-center justify-between gap-3 rounded-3xl border px-5 py-3.5 text-right cursor-pointer"
          style={
            expiredCount > 0
              ? {
                  background: "var(--out-bg)",
                  color: "var(--out-fg)",
                  borderColor: "var(--out-fg)",
                }
              : {
                  background: "var(--low-bg)",
                  color: "var(--low-fg)",
                  borderColor: "var(--low-fg)",
                }
          }
        >
          <div className="flex items-center gap-3">
            <div
              className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
              style={{ background: "var(--bg-card)" }}
            >
              <CalendarClock className="h-5 w-5" />
            </div>
            <div>
              <p className="text-sm font-extrabold">
                تنبيه صلاحية الأصناف
              </p>
              <p className="text-xs font-bold">
                {expiredCount > 0 && `${expiredCount} منتهي الصلاحية`}
                {expiredCount > 0 && expiringSoonCount > 0 && " • "}
                {expiringSoonCount > 0 &&
                  `${expiringSoonCount} ينتهي خلال ${expiryAlertDays} يوم`}
              </p>
            </div>
          </div>
          <span className="shrink-0 text-xs font-extrabold underline">
            مراجعة المخزون
          </span>
        </button>
      )}

      {/* Monthly Sales & Profit Recharts Chart */}
      <MonthlySalesChart
        invoices={invoices}
        baseCurrency={baseCurrency}
        usdRate={safeUsdRate}
        egpRate={safeEgpRate}
      />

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
