import { useMemo, useState } from "react";
import { CalendarClock, Package, Plus, Search, Trash2, Truck, X } from "lucide-react";
import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_EXPIRY_ALERT_DAYS,
  DEFAULT_USD_RATE,
  fmtCurrency,
  fmtNum,
  getCostSdg,
  getCurrentQty,
  getDaysUntilExpiry,
  getEffectiveSellUsd,
  getExpiryStatus,
  getStockStatus,
  getUnitProfitSdg,
  normalizeExpiryDate,
  StockStatus,
  type ForeignCurrency,
  type Product,
} from "../types/models";
import { EmptyStateCard, ModalShell, StockStatusPill } from "./BrandUI";
import {
  ShippingDistributionModal,
  type ShippingCostUpdate,
} from "./ShippingDistributionModal";

export function InventoryView({
  products,
  exchangeRate,
  egpExchangeRate,
  baseCurrency,
  expiryAlertDays = DEFAULT_EXPIRY_ALERT_DAYS,
  statusFilter,
  onStatusFilterChange,
  onSaveProduct,
  onQuickRestock,
  onDeleteProduct,
  onApplyShippingCosts,
}: {
  products: Product[];
  exchangeRate: number;
  egpExchangeRate: number;
  baseCurrency: ForeignCurrency;
  expiryAlertDays?: number;
  statusFilter: string;
  onStatusFilterChange: (s: string) => void;
  onSaveProduct: (params: {
    isNew: boolean;
    code: string;
    name: string;
    category: string;
    manualQty: number;
    reorderLevel: number;
    costUsd: number;
    costCurrency: ForeignCurrency;
    costAmount: number;
    sellUsd: number;
    sellSdgOverride?: number;
    expiryDate?: string;
  }) => void;
  onQuickRestock: (p: Product, delta: number) => void;
  onDeleteProduct: (p: Product) => void;
  onApplyShippingCosts?: (updates: ShippingCostUpdate[]) => Promise<void> | void;
}) {
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("الكل");
  const [editing, setEditing] = useState<Product | null>(null);
  const [addingNew, setAddingNew] = useState(false);
  const [showShippingModal, setShowShippingModal] = useState(false);

  const categories = useMemo(
    () => ["الكل", ...Array.from(new Set(products.map((p) => p.category))).sort()],
    [products]
  );

  const statusCounts = useMemo(
    () => ({
      [StockStatus.ALL]: products.length,
      [StockStatus.IN]: products.filter((p) => getStockStatus(p) === StockStatus.IN)
        .length,
      [StockStatus.LOW]: products.filter(
        (p) => getStockStatus(p) === StockStatus.LOW
      ).length,
      [StockStatus.OUT]: products.filter(
        (p) => getStockStatus(p) === StockStatus.OUT
      ).length,
      [StockStatus.EXPIRING_SOON]: products.filter(
        (p) => getExpiryStatus(p.expiryDate, expiryAlertDays) === "EXPIRING_SOON"
      ).length,
      [StockStatus.EXPIRED]: products.filter(
        (p) => getExpiryStatus(p.expiryDate, expiryAlertDays) === "EXPIRED"
      ).length,
    }),
    [products, expiryAlertDays]
  );

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return products.filter((p) => {
      const mSearch =
        !q ||
        p.name.toLowerCase().includes(q) ||
        p.code.toLowerCase().includes(q) ||
        p.category.toLowerCase().includes(q);
      const mStatus =
        statusFilter === StockStatus.ALL
          ? true
          : statusFilter === StockStatus.EXPIRING_SOON
            ? getExpiryStatus(p.expiryDate, expiryAlertDays) === "EXPIRING_SOON"
            : statusFilter === StockStatus.EXPIRED
              ? getExpiryStatus(p.expiryDate, expiryAlertDays) === "EXPIRED"
              : getStockStatus(p) === statusFilter;
      const mCat = category === "الكل" || p.category === category;
      return mSearch && mStatus && mCat;
    });
  }, [products, search, statusFilter, category, expiryAlertDays]);

  const suggestedCode = useMemo(() => {
    let maxNum = products.length;
    for (const p of products) {
      if (p.code.startsWith("DS-")) {
        const n = parseInt(p.code.slice(3), 10);
        if (!Number.isNaN(n) && n > maxNum) maxNum = n;
      }
    }
    return `DS-${String(maxNum + 1).padStart(3, "0")}`;
  }, [products]);

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-col gap-3.5 p-4 pb-28 md:p-6 md:pb-8">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative flex-1">
          <Search
            className="pointer-events-none absolute top-1/2 right-4 h-5 w-5 -translate-y-1/2"
            style={{ color: "var(--text-secondary)" }}
          />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="بحث في المخزون بالاسم، الكود، أو الفئة..."
            className="min-h-[50px] w-full rounded-full border pr-12 pl-12 text-sm font-semibold outline-none focus:border-[#008B74]"
            style={{
              background: "var(--bg-card)",
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          />
          {search && (
            <button
              type="button"
              onClick={() => setSearch("")}
              aria-label="مسح البحث"
              className="tap-target absolute top-1/2 left-1 flex -translate-y-1/2 items-center justify-center rounded-full cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        <div className="flex shrink-0 items-center gap-2">
          {products.length > 0 && onApplyShippingCosts && (
            <button
              type="button"
              onClick={() => setShowShippingModal(true)}
              className="press-spring flex min-h-[50px] shrink-0 items-center justify-center gap-2 rounded-full border px-4 text-xs font-extrabold sm:text-sm cursor-pointer"
              style={{
                background: "var(--primary-container)",
                color: "var(--on-primary-container)",
                borderColor: "var(--border-subtle)",
              }}
            >
              <Truck className="h-4 w-4" />
              <span>توزيع الشحن</span>
            </button>
          )}
          <button
            type="button"
            onClick={() => setAddingNew(true)}
            className="press-spring flex min-h-[50px] shrink-0 items-center justify-center gap-2 rounded-full px-6 text-sm font-extrabold shadow-sm cursor-pointer"
            style={{
              background: "var(--primary)",
              color: "var(--on-primary)",
            }}
          >
            <Plus className="h-5 w-5" />
            <span>صنف جديد</span>
          </button>
        </div>
      </div>

      {/* Status Chips */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {StockStatus.all.map((st) => {
          const active = statusFilter === st;
          return (
            <button
              key={st}
              type="button"
              onClick={() => onStatusFilterChange(st)}
              className="shrink-0 min-h-[42px] rounded-full border px-4 text-xs font-bold cursor-pointer"
              style={{
                background: active
                  ? "var(--primary-container)"
                  : "var(--bg-card)",
                color: active
                  ? "var(--on-primary-container)"
                  : "var(--text-primary)",
                borderColor: active
                  ? "var(--primary)"
                  : "var(--border-subtle)",
              }}
            >
              {st} ({statusCounts[st] ?? 0})
            </button>
          );
        })}
      </div>

      {/* Category Chips */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {categories.map((cat) => {
          const active = category === cat;
          return (
            <button
              key={cat}
              type="button"
              onClick={() => setCategory(cat)}
              className="shrink-0 min-h-[38px] rounded-full border px-3.5 text-xs font-semibold cursor-pointer"
              style={{
                background: active
                  ? "var(--primary-container)"
                  : "var(--bg-surface-low)",
                color: active
                  ? "var(--on-primary-container)"
                  : "var(--text-secondary)",
                borderColor: active
                  ? "var(--primary)"
                  : "var(--border-subtle)",
              }}
            >
              {cat}
            </button>
          );
        })}
      </div>

      {filtered.length === 0 ? (
        <EmptyStateCard
          icon={<Package className="h-7 w-7" />}
          title="لا توجد أصناف مطابقة"
          description="جرّب تعديل كلمة البحث أو إعادة ضبط الفلاتر لعرض جميع الأصناف."
          actionLabel="إعادة ضبط الفلاتر"
          onAction={() => {
            setSearch("");
            setCategory("الكل");
            onStatusFilterChange(StockStatus.ALL);
          }}
        />
      ) : (
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
          {filtered.map((p) => {
            const sellSdgVal = getEffectiveSellUsd(p, exchangeRate) * exchangeRate;
            const costSdgVal = getCostSdg(p, exchangeRate, egpExchangeRate);
            const profitSdg = getUnitProfitSdg(p, exchangeRate, egpExchangeRate);
            const costCurr = p.costCurrency || "USD";
            const costAmt = p.costAmount > 0 ? p.costAmount : p.costUsd;
            const costCurrRate = CurrencyCodes.rateFor(costCurr, exchangeRate, egpExchangeRate);
            const profitInCostCurr = costCurrRate > 0 ? profitSdg / costCurrRate : 0;
            const expiryStatus = getExpiryStatus(p.expiryDate, expiryAlertDays);
            const daysLeft = getDaysUntilExpiry(p.expiryDate);
            return (
              <button
                key={p.code}
                type="button"
                onClick={() => setEditing(p)}
                className="expressive-card expressive-card-interactive flex flex-col gap-3 rounded-[26px] p-4 text-right cursor-pointer"
              >
                <div className="flex w-full items-start justify-between gap-2">
                  <div className="flex min-w-0 items-center gap-2.5">
                    <span
                      className="font-latin shrink-0 rounded-xl px-2.5 py-1 text-[11px] font-extrabold"
                      style={{
                        background: "var(--primary-container)",
                        color: "var(--on-primary-container)",
                      }}
                    >
                      {p.code}
                    </span>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-extrabold">{p.name}</p>
                      <p
                        className="font-latin truncate text-[11px]"
                        style={{ color: "var(--text-secondary)" }}
                      >
                        {p.category}
                      </p>
                    </div>
                  </div>
                  <StockStatusPill status={getStockStatus(p)} />
                </div>

                {expiryStatus !== "NONE" && (
                  <div
                    className="flex w-fit items-center gap-1.5 rounded-full px-2.5 py-1 text-[11px] font-extrabold"
                    style={
                      expiryStatus === "EXPIRED"
                        ? { background: "var(--out-bg)", color: "var(--out-fg)" }
                        : expiryStatus === "EXPIRING_SOON"
                          ? { background: "var(--low-bg)", color: "var(--low-fg)" }
                          : { background: "var(--in-bg)", color: "var(--in-fg)" }
                    }
                  >
                    <CalendarClock className="h-3.5 w-3.5 shrink-0" />
                    <span>
                      {expiryStatus === "EXPIRED"
                        ? `منتهي الصلاحية (${p.expiryDate})`
                        : expiryStatus === "EXPIRING_SOON"
                          ? daysLeft === 0
                            ? `ينتهي اليوم (${p.expiryDate})`
                            : `ينتهي خلال ${daysLeft} يوم (${p.expiryDate})`
                          : `صالح حتى ${p.expiryDate}`}
                    </span>
                  </div>
                )}

                <div
                  className="grid w-full grid-cols-3 gap-1 rounded-2xl px-3 py-2 text-center text-[11px]"
                  style={{ background: "var(--bg-surface-container)" }}
                >
                  <div>
                    <p style={{ color: "var(--text-secondary)" }}>الحالي</p>
                    <p className="font-extrabold">{getCurrentQty(p)}</p>
                  </div>
                  <div>
                    <p style={{ color: "var(--text-secondary)" }}>مدخل</p>
                    <p className="font-bold">{p.manualQty}</p>
                  </div>
                  <div>
                    <p style={{ color: "var(--text-secondary)" }}>مباع</p>
                    <p className="font-bold">{p.soldQty}</p>
                  </div>
                </div>

                <div className="flex w-full items-center justify-between gap-2">
                  <div>
                    <p
                      className="text-sm font-extrabold"
                      style={{ color: "var(--primary)" }}
                    >
                      البيع: {fmtNum(sellSdgVal)} ج.س
                    </p>
                    <p
                      className="text-[11px]"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      التكلفة: {fmtNum(costSdgVal)} ج.س
                    </p>
                    <p
                      className="text-[10px] opacity-80"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      تكلفة محفوظة: {fmtCurrency(costAmt, costCurr)}
                    </p>
                  </div>
                  <div
                    className="rounded-2xl px-3 py-1.5 text-left"
                    style={{
                      background: profitSdg >= 0 ? "var(--in-bg)" : "var(--out-bg)",
                      color: profitSdg >= 0 ? "var(--in-fg)" : "var(--out-fg)",
                    }}
                  >
                    <p className="text-[10px] font-bold opacity-85">
                      {profitSdg >= 0 ? "ربح القطعة (داخلي)" : "خسارة القطعة (داخلي)"}
                    </p>
                    <p className="text-xs font-extrabold">
                      {fmtCurrency(profitInCostCurr, costCurr)}
                    </p>
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      )}

      {(editing || addingNew) && (
        <ProductEditorModal
          product={editing}
          suggestedCode={suggestedCode}
          exchangeRate={exchangeRate}
          egpExchangeRate={egpExchangeRate}
          baseCurrency={baseCurrency}
          onClose={() => {
            setEditing(null);
            setAddingNew(false);
          }}
          onQuickRestock={(delta) => {
            if (editing) onQuickRestock(editing, delta);
            setEditing(null);
          }}
          onDelete={(prod) => {
            onDeleteProduct(prod);
            setEditing(null);
          }}
          onSave={(params) => {
            onSaveProduct(params);
            setEditing(null);
            setAddingNew(false);
          }}
        />
      )}

      {showShippingModal && onApplyShippingCosts && (
        <ShippingDistributionModal
          products={products}
          exchangeRate={exchangeRate}
          egpExchangeRate={egpExchangeRate}
          baseCurrency={baseCurrency}
          onClose={() => setShowShippingModal(false)}
          onApply={onApplyShippingCosts}
        />
      )}
    </div>
  );
}

function ProductEditorModal({
  product,
  suggestedCode,
  exchangeRate,
  egpExchangeRate,
  baseCurrency,
  onClose,
  onQuickRestock,
  onDelete,
  onSave,
}: {
  product: Product | null;
  suggestedCode: string;
  exchangeRate: number;
  egpExchangeRate: number;
  baseCurrency: ForeignCurrency;
  onClose: () => void;
  onQuickRestock: (delta: number) => void;
  onDelete: (p: Product) => void;
  onSave: (params: {
    isNew: boolean;
    code: string;
    name: string;
    category: string;
    manualQty: number;
    reorderLevel: number;
    costUsd: number;
    costCurrency: ForeignCurrency;
    costAmount: number;
    sellUsd: number;
    sellSdgOverride?: number;
    expiryDate?: string;
  }) => void;
}) {
  const DENTAL_CATEGORIES = [
    "Restorative",
    "Prosthodontics",
    "Periodontics",
    "Endodontics",
    "Surgery",
    "Orthodontics",
    "Preventive",
    "Pedodontics",
    "Sterilization",
    "General",
  ];
  function autoClassifyDentalCategory(rawName: string): string | null {
    const n = rawName.trim().toLowerCase();
    if (n.length < 3) return null;
    if (/(endo|k-file|h-file|rotary|gutta|paper point|sealer|mta|dycal|edta|eugenol|apex|gates|spreader|pulp|canal|fiber post|metal post|farmacrosol|calcium hydroxide|zoe)/.test(n)) return "Endodontics";
    if (/(surg|forcep|elevator|scalpel|blade|suture|needle|syringe|anesthes|lidoc|mepivac|articain|hemosta|bone|implant|extraction|chisel)/.test(n)) return "Surgery";
    if (/(prostho|crown|bridge|impression|alginate|silicone|putty|denture|acrylic|bite|wax|tray|cement|temporary|temp )/.test(n)) return "Prosthodontics";
    if (/(perio|scaler|curette|probe|gingiv|chlorhex|retraction|flap|ultrasonic)/.test(n)) return "Periodontics";
    if (/(ortho|bracket|archwire|wire|ligature|elastic|molar band|retainer)/.test(n)) return "Orthodontics";
    if (/(composite|flowable|bond|etch|gic|glass ionomer|matrix|wedge|polish|strip|disc|core|rubber dam|amalgam|varnish)/.test(n)) return "Restorative";
    if (/(steril|autoclave|pouch|glove|mask|bib|suction|disinfect|gauze|cotton|saliva ejector)/.test(n)) return "Sterilization";
    if (/(fluoride|sealant|prophy|brushing|prevent)/.test(n)) return "Preventive";
    if (/(pedo|ssc|stainless steel crown|pulpotomy)/.test(n)) return "Pedodontics";
    return null;
  }

  const [code, setCode] = useState(product?.code ?? suggestedCode);
  const [name, setName] = useState(product?.name ?? "");
  const [cat, setCat] = useState(product?.category?.trim() || "Restorative");
  const [catManual, setCatManual] = useState(Boolean(product));
  const categoryOptions = Array.from(new Set([...DENTAL_CATEGORIES, cat])).filter(Boolean);
  const [qty, setQty] = useState(String(product?.manualQty ?? 0));
  const preservedReorder = product?.reorderLevel ?? 2;
  const safeUsdRate = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
  const safeEgpRate = egpExchangeRate > 0 ? egpExchangeRate : DEFAULT_EGP_RATE;
  const [costCurrency, setCostCurrency] = useState<ForeignCurrency>(
    product ? CurrencyCodes.normalizeForeign(product.costCurrency) : baseCurrency
  );
  const initialCostVal = product
    ? product.costAmount > 0
      ? product.costAmount
      : product.costUsd
    : 0;
  const [costInput, setCostInput] = useState(
    initialCostVal > 0 ? String(Math.round(initialCostVal * 100) / 100) : ""
  );
  const [sellSdg, setSellSdg] = useState(
    product
      ? (() => {
          const s = getEffectiveSellUsd(product, safeUsdRate) * safeUsdRate;
          return s > 0 ? String(Math.round(s * 100) / 100) : "";
        })()
      : ""
  );
  const [expiryDate, setExpiryDate] = useState(
    normalizeExpiryDate(product?.expiryDate)
  );
  const [confirmDelete, setConfirmDelete] = useState(false);

  const activeCostRate = costCurrency === "EGP" ? safeEgpRate : safeUsdRate;
  const costAmountNum = Number.parseFloat(costInput) || 0;
  const costSdgNum = costAmountNum * activeCostRate;
  const costUsdNum = safeUsdRate > 0 ? costSdgNum / safeUsdRate : 0;
  const sellSdgNum = Number.parseFloat(sellSdg) || 0;
  const sellUsdNum = safeUsdRate > 0 ? sellSdgNum / safeUsdRate : 0;
  const sellInCostCurr = activeCostRate > 0 ? sellSdgNum / activeCostRate : 0;
  const previewProfitSdg = sellSdgNum - costSdgNum;
  const previewProfitCostCurr = sellInCostCurr - costAmountNum;

  const fieldCls =
    "min-h-[46px] w-full rounded-2xl border px-3.5 text-sm font-semibold outline-none focus:border-[#008B74]";
  const fieldStyle = {
    background: "var(--bg-surface-low)",
    borderColor: "var(--border-subtle)",
    color: "var(--text-primary)",
  };

  if (confirmDelete && product) {
    return (
      <ModalShell
        title="تأكيد حذف الصنف"
        onClose={() => setConfirmDelete(false)}
        maxWidth="max-w-sm"
      >
        <div className="flex flex-col gap-4">
          <p className="text-sm leading-relaxed">
            هل أنت متأكد من حذف الصنف <strong>{product.name}</strong> نهائياً؟
          </p>
          <div className="flex gap-2.5">
            <button
              type="button"
              onClick={() => setConfirmDelete(false)}
              className="min-h-[48px] flex-1 rounded-full border text-sm font-bold cursor-pointer"
              style={{ borderColor: "var(--border-subtle)" }}
            >
              إلغاء
            </button>
            <button
              type="button"
              onClick={() => onDelete(product)}
              className="min-h-[48px] flex-1 rounded-full bg-[#C22D2D] text-sm font-bold text-white cursor-pointer"
            >
              حذف نهائي
            </button>
          </div>
        </div>
      </ModalShell>
    );
  }

  return (
    <ModalShell
      title={product ? `تعديل ${product.name}` : "إضافة صنف جديد"}
      onClose={onClose}
      maxWidth="max-w-md"
    >
      <div className="flex flex-col gap-3">
        {product && (
          <div
            className="rounded-2xl p-3"
            style={{ background: "var(--bg-surface-container)" }}
          >
            <p
              className="mb-2 text-xs font-bold"
              style={{ color: "var(--text-secondary)" }}
            >
              توريد سريع للمخزون (الحالي: {getCurrentQty(product)}):
            </p>
            <div className="grid grid-cols-3 gap-2">
              {[1, 5, 10].map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => onQuickRestock(d)}
                  className="press-spring min-h-[42px] rounded-full text-sm font-extrabold cursor-pointer"
                  style={{
                    background: "var(--primary-container)",
                    color: "var(--on-primary-container)",
                  }}
                >
                  +{d}
                </button>
              ))}
            </div>
          </div>
        )}

        <label className="text-xs font-bold">
          كود الصنف
          <input
            type="text"
            value={code}
            disabled={Boolean(product)}
            onChange={(e) => setCode(e.target.value)}
            className={`font-latin mt-1 ${fieldCls} disabled:opacity-60`}
            style={fieldStyle}
          />
        </label>
        <label className="text-xs font-bold">
          اسم الصنف
          <input
            type="text"
            value={name}
            onChange={(e) => {
              const nextName = e.target.value;
              setName(nextName);
              if (!catManual) {
                const auto = autoClassifyDentalCategory(nextName);
                if (auto) setCat(auto);
              }
            }}
            className={`mt-1 ${fieldCls}`}
            style={fieldStyle}
          />
        </label>
        <label className="text-xs font-bold">
          نوع / تصنيف المادة
          <select
            value={cat}
            onChange={(e) => {
              setCat(e.target.value);
              setCatManual(true);
            }}
            className={`font-latin mt-1 ${fieldCls}`}
            style={fieldStyle}
          >
            {categoryOptions.map((option) => (
              <option key={option} value={option}>
                {option}
              </option>
            ))}
          </select>
        </label>
        <label className="text-xs font-bold">
          إجمالي الكمية المدخلة
          <input
            type="number"
            value={qty}
            onChange={(e) => setQty(e.target.value)}
            className={`font-latin mt-1 ${fieldCls}`}
            style={fieldStyle}
          />
        </label>
        <div className="flex flex-col gap-1">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold">
              تاريخ انتهاء الصلاحية (اختياري)
            </span>
            {expiryDate && (
              <button
                type="button"
                onClick={() => setExpiryDate("")}
                className="text-[11px] font-extrabold cursor-pointer"
                style={{ color: "var(--out-fg)" }}
              >
                مسح التاريخ
              </button>
            )}
          </div>
          <input
            type="date"
            dir="ltr"
            value={expiryDate}
            onChange={(e) => setExpiryDate(e.target.value)}
            className={`font-latin ${fieldCls}`}
            style={fieldStyle}
          />
        </div>
        <div className="flex flex-col gap-1.5">
          <span className="text-xs font-bold">عملة التكلفة</span>
          <div className="grid grid-cols-2 gap-2">
            {(["USD", "EGP"] as const).map((c) => {
              const active = costCurrency === c;
              return (
                <button
                  key={c}
                  type="button"
                  onClick={() => setCostCurrency(c)}
                  className="min-h-[42px] rounded-full border text-xs font-extrabold cursor-pointer"
                  style={{
                    background: active
                      ? "var(--primary-container)"
                      : "var(--bg-surface-low)",
                    color: active
                      ? "var(--on-primary-container)"
                      : "var(--text-primary)",
                    borderColor: active
                      ? "var(--primary)"
                      : "var(--border-subtle)",
                  }}
                >
                  {CurrencyCodes.labelAr(c)}
                </button>
              );
            })}
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          <label className="text-xs font-bold">
            سعر التكلفة ({CurrencyCodes.symbol(costCurrency)})
            <input
              type="number"
              step="any"
              value={costInput}
              onChange={(e) => setCostInput(e.target.value)}
              placeholder="0"
              className={`font-latin mt-1 ${fieldCls}`}
              style={fieldStyle}
            />
          </label>
          <label className="text-xs font-bold">
            سعر البيع للعميل (ج.س)
            <input
              type="number"
              step="any"
              value={sellSdg}
              onChange={(e) => setSellSdg(e.target.value)}
              placeholder="0"
              className={`font-latin mt-1 ${fieldCls}`}
              style={fieldStyle}
            />
          </label>
        </div>

        <div
          className="rounded-2xl p-3 text-xs font-bold"
          style={{
            background:
              previewProfitSdg >= 0 ? "var(--in-bg)" : "var(--out-bg)",
            color: previewProfitSdg >= 0 ? "var(--in-fg)" : "var(--out-fg)",
          }}
        >
          <p className="text-[11px] font-semibold opacity-85">
            حساب داخلي (1 {CurrencyCodes.symbol(costCurrency)} = {fmtNum(activeCostRate)} ج.س) — لا يظهر للعميل
          </p>
          <p className="mt-0.5 font-semibold">
            التكلفة: {fmtCurrency(costAmountNum, costCurrency)} ({fmtNum(costSdgNum)} ج.س) • البيع:{" "}
            {fmtCurrency(sellInCostCurr, costCurrency)}
          </p>
          <p className="mt-0.5 text-sm font-extrabold">
            {previewProfitSdg >= 0 ? "ربح القطعة" : "خسارة القطعة"}:{" "}
            {fmtCurrency(previewProfitCostCurr, costCurrency)} ({fmtNum(previewProfitSdg)} ج.س)
          </p>
        </div>

        <div className="mt-1 flex gap-2.5">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[48px] flex-1 rounded-full border text-sm font-bold cursor-pointer"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            إلغاء
          </button>
          <button
            type="button"
            disabled={!code.trim() || !name.trim()}
            onClick={() =>
              onSave({
                isNew: !product,
                code: code.trim(),
                name: name.trim(),
                category: cat.trim() || "General",
                manualQty: parseInt(qty, 10) || 0,
                reorderLevel: preservedReorder,
                costUsd: costUsdNum,
                costCurrency,
                costAmount: costAmountNum,
                sellUsd: sellUsdNum,
                sellSdgOverride: sellSdgNum > 0 ? sellSdgNum : undefined,
                expiryDate: normalizeExpiryDate(expiryDate),
              })
            }
            className="min-h-[48px] flex-1 rounded-full text-sm font-extrabold cursor-pointer disabled:opacity-50"
            style={{
              background: "var(--primary)",
              color: "var(--on-primary)",
            }}
          >
            حفظ
          </button>
        </div>

        {product && (
          <button
            type="button"
            onClick={() => setConfirmDelete(true)}
            className="mt-1 flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full border text-sm font-bold cursor-pointer"
            style={{
              borderColor: "var(--out-fg)",
              color: "var(--out-fg)",
            }}
          >
            <Trash2 className="h-4 w-4" />
            <span>حذف الصنف</span>
          </button>
        )}
      </div>
    </ModalShell>
  );
}
