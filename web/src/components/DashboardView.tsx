import { useEffect, useState } from "react";
import {
  AlertTriangle,
  Archive,
  ArrowLeftRight,
  FilePlus2,
  Package,
  ShoppingCart,
  TrendingUp,
  UserPlus,
  Users,
  Wallet,
} from "lucide-react";
import {
  fmtNum,
  fmtUsd,
  getCurrentQty,
  getStockStatus,
  LicenseStatus,
  remainingTrialDays,
  StockStatus,
  type Invoice,
  type LicenseRecord,
  type Product,
} from "../types/models";
import { ModalShell } from "./BrandUI";

export function DashboardView({
  exchangeRate,
  products,
  invoices,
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
  onAddCustomer,
  onStartNewSale,
  onStartProforma,
  onResumeCart,
  onViewProformaInvoices,
  onViewLowStock,
  onViewOutStock,
  onViewAllInventory,
}: {
  exchangeRate: number;
  products: Product[];
  invoices: Invoice[];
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
  onAddCustomer: (name: string, phone: string) => void;
  onStartNewSale: () => void;
  onStartProforma: () => void;
  onResumeCart: () => void;
  onViewProformaInvoices: () => void;
  onViewLowStock: () => void;
  onViewOutStock: () => void;
  onViewAllInventory: () => void;
}) {
  const [rateDraft, setRateDraft] = useState(String(exchangeRate));
  const [showAddCustomer, setShowAddCustomer] = useState(false);
  const [customerName, setCustomerName] = useState("");
  const [customerPhone, setCustomerPhone] = useState("");

  useEffect(() => {
    setRateDraft(String(exchangeRate));
  }, [exchangeRate]);

  const finalInvoices = invoices.filter((i) => i.isFinal);
  const proformaCount = invoices.filter((i) => i.isProforma).length;
  const totalSalesUsd = finalInvoices.reduce((s, i) => s + i.netTotalUsd, 0);
  const totalProfitUsd = finalInvoices.reduce((s, i) => s + i.netProfitUsd, 0);
  const inventoryCostUsd = products.reduce(
    (s, p) => s + getCurrentQty(p) * p.costUsd,
    0
  );
  const lowStockCount = products.filter(
    (p) => getStockStatus(p) === StockStatus.LOW
  ).length;
  const outStockCount = products.filter(
    (p) => getStockStatus(p) === StockStatus.OUT
  ).length;
  const trialDays = remainingTrialDays(licenseRecord);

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
                1$ = {fmtNum(exchangeRate)} ج.س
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
              {fmtUsd(totalSalesUsd)}
            </p>
            <p className="text-xs font-semibold text-white/80">
              المعادل بسعر اليوم: {fmtNum(totalSalesUsd * exchangeRate)} ج.س
            </p>
          </div>

          <div className="flex flex-col gap-2.5 sm:flex-row md:flex-col md:min-w-[240px]">
            <div className="rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur-xs">
              <div className="flex items-center gap-2 text-xs text-[#9EF0E0]">
                <TrendingUp className="h-4 w-4" />
                <span className="font-bold">صافي الربح المحقق</span>
              </div>
              <p className="mt-1 text-xl font-extrabold">
                {fmtUsd(totalProfitUsd)}
              </p>
              <p className="text-[11px] text-white/75">
                ≈ {fmtNum(totalProfitUsd * exchangeRate)} ج.س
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

      {/* Prominent USD Debt Ledger + Team + Archive Strip */}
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
                الذمم والآجل بالدولار ({debtorsCount} عميل)
              </p>
              <p className="text-base font-extrabold">
                {fmtUsd(totalReceivablesUsd)}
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

      {/* Bento KPI Grid (USD + Live SDG Equivalent) */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <KpiCard
          title="قيمة المخزون (تكلفة)"
          value={fmtUsd(inventoryCostUsd)}
          sub={`≈ ${fmtNum(inventoryCostUsd * exchangeRate)} ج.س • ${products.length} صنف`}
          icon={<Package className="h-5 w-5" />}
          onClick={onViewAllInventory}
        />
        <KpiCard
          title="الآجل (مثبّت بالدولار)"
          value={fmtUsd(totalReceivablesUsd)}
          sub={`≈ ${fmtNum(totalReceivablesUsd * exchangeRate)} ج.س بسعر اليوم`}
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

      {/* Live Market USD Rate & Quick Add Customer */}
      <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
        <div className="expressive-card flex flex-col gap-3 rounded-3xl p-5">
          <div className="flex items-center gap-2.5">
            <div
              className="flex h-10 w-10 items-center justify-center rounded-xl"
              style={{
                background: "var(--primary-container)",
                color: "var(--on-primary-container)",
              }}
            >
              <ArrowLeftRight className="h-5 w-5" />
            </div>
            <div>
              <h3 className="text-sm font-extrabold">
                سعر صرف الدولار في السوق (USD → SDG)
              </h3>
              <p
                className="text-xs"
                style={{ color: "var(--text-secondary)" }}
              >
                تتحدّث قيمة الجنيه تلقائياً مع بقاء الأسعار والآجل ثابتاً بالدولار ($).
              </p>
            </div>
          </div>
          <div className="flex gap-2.5">
            <input
              type="number"
              step="1"
              value={rateDraft}
              onChange={(e) => setRateDraft(e.target.value)}
              className="font-latin min-h-[48px] flex-1 rounded-2xl border-[1.5px] px-4 text-sm font-bold outline-none focus:border-[var(--primary)]"
              style={{
                background: "color-mix(in srgb, var(--primary) 9%, var(--bg-card))",
                borderColor: "color-mix(in srgb, var(--primary) 48%, transparent)",
                color: "var(--text-primary)",
              }}
            />
            <button
              type="button"
              onClick={() => onUpdateRate(Number.parseFloat(rateDraft))}
              className="press-spring min-h-[48px] rounded-full px-6 text-sm font-bold cursor-pointer"
              style={{
                background: "var(--primary)",
                color: "var(--on-primary)",
              }}
            >
              تحديث
            </button>
          </div>
        </div>

        <div className="expressive-card flex flex-col justify-between gap-3 rounded-3xl p-5">
          <div className="flex items-center gap-2.5">
            <div
              className="flex h-10 w-10 items-center justify-center rounded-xl"
              style={{
                background: "var(--in-bg)",
                color: "var(--in-fg)",
              }}
            >
              <UserPlus className="h-5 w-5" />
            </div>
            <div>
              <h3 className="text-sm font-extrabold">إدارة العملاء السريعة</h3>
              <p
                className="text-xs"
                style={{ color: "var(--text-secondary)" }}
              >
                أضف عيادة أو طبيب مع رقم الواتساب لإرسال الفواتير وتذكيرات الآجل.
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={() => setShowAddCustomer(true)}
            className="press-spring min-h-[48px] w-full rounded-full border text-sm font-bold cursor-pointer"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--border-subtle)",
              color: "var(--primary)",
            }}
          >
            + إضافة عميل جديد
          </button>
        </div>
      </div>

      {showAddCustomer && (
        <ModalShell
          title="إضافة عميل جديد"
          onClose={() => setShowAddCustomer(false)}
          maxWidth="max-w-sm"
        >
          <div className="flex flex-col gap-3">
            <input
              type="text"
              value={customerName}
              onChange={(e) => setCustomerName(e.target.value)}
              placeholder="مثال: د. أسامة العوض"
              className="min-h-[50px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none focus:border-[#008B74]"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
            <input
              type="tel"
              dir="ltr"
              value={customerPhone}
              onChange={(e) => setCustomerPhone(e.target.value)}
              placeholder="رقم واتساب العميل (اختياري: 0912345678)"
              className="font-latin min-h-[48px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none focus:border-[#008B74]"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
            <button
              type="button"
              disabled={!customerName.trim()}
              onClick={() => {
                onAddCustomer(customerName.trim(), customerPhone.trim());
                setCustomerName("");
                setCustomerPhone("");
                setShowAddCustomer(false);
              }}
              className="press-spring min-h-[48px] w-full rounded-full text-sm font-bold cursor-pointer disabled:opacity-50"
              style={{
                background: "var(--primary)",
                color: "var(--on-primary)",
              }}
            >
              حفظ العميل
            </button>
          </div>
        </ModalShell>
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
