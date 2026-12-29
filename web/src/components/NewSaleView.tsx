import { useMemo, useState } from "react";
import {
  CheckCircle2,
  Loader2,
  Minus,
  Plus,
  Search,
  ShoppingBag,
  Trash2,
  UserPlus,
  X,
} from "lucide-react";
import {
  fmtNum,
  fmtUsd,
  getCurrentQty,
  getEffectiveSellUsd,
  getStockStatus,
  InvoiceTypes,
  PaymentMethods,
  type CartItem,
  type Product,
} from "../types/models";
import { ModalShell, StockStatusPill } from "./BrandUI";

export function NewSaleView({
  products,
  customers,
  exchangeRate,
  invoiceType,
  selectedCustomer,
  paymentMethod,
  discountText,
  initialPaidText,
  bankakRefText,
  cart,
  isSaving,
  onInvoiceTypeChange,
  onSelectCustomer,
  onAddCustomer,
  onSelectPaymentMethod,
  onDiscountChange,
  onInitialPaidChange,
  onBankakRefChange,
  onIncrementItem,
  onDecrementItem,
  onSetItemQuantity,
  onRemoveItem,
  onClearCart,
  onSaveInvoice,
}: {
  products: Product[];
  customers: string[];
  exchangeRate: number;
  invoiceType: string;
  selectedCustomer: string;
  paymentMethod: string;
  discountText: string;
  initialPaidText: string;
  bankakRefText: string;
  cart: CartItem[];
  isSaving: boolean;
  onInvoiceTypeChange: (t: string) => void;
  onSelectCustomer: (c: string) => void;
  onAddCustomer: (c: string, phone: string) => void;
  onSelectPaymentMethod: (m: string) => void;
  onDiscountChange: (v: string) => void;
  onInitialPaidChange: (v: string) => void;
  onBankakRefChange: (v: string) => void;
  onIncrementItem: (p: Product) => void;
  onDecrementItem: (code: string) => void;
  onSetItemQuantity: (p: Product, qty: number) => void;
  onRemoveItem: (code: string) => void;
  onClearCart: () => void;
  onSaveInvoice: () => void;
}) {
  const [search, setSearch] = useState("");
  const [category, setCategory] = useState("الكل");
  const [showAddCustomer, setShowAddCustomer] = useState(false);
  const [newCustomer, setNewCustomer] = useState("");
  const [newCustomerPhone, setNewCustomerPhone] = useState("");

  const isProforma = invoiceType === InvoiceTypes.PROFORMA;
  const categories = useMemo(
    () => ["الكل", ...Array.from(new Set(products.map((p) => p.category))).sort()],
    [products]
  );

  const filteredProducts = useMemo(() => {
    const q = search.trim().toLowerCase();
    return products.filter((p) => {
      const matchSearch =
        !q ||
        p.name.toLowerCase().includes(q) ||
        p.code.toLowerCase().includes(q) ||
        p.category.toLowerCase().includes(q);
      const matchCat = category === "الكل" || p.category === category;
      return matchSearch && matchCat;
    });
  }, [products, search, category]);

  const cartMap = useMemo(
    () => new Map(cart.map((i) => [i.product.code, i.qty])),
    [cart]
  );
  const safeRate = exchangeRate > 0 ? exchangeRate : 1;
  const subtotalUsd = cart.reduce(
    (s, i) => s + getEffectiveSellUsd(i.product, safeRate) * i.qty,
    0
  );
  const subtotalSdg = subtotalUsd * safeRate;
  const discountSdg = Math.max(0, Number.parseFloat(discountText) || 0);
  const discountUsd = discountSdg / safeRate;
  const netTotalSdg = Math.max(0, subtotalSdg - discountSdg);
  const netTotalUsd = Math.max(0, subtotalUsd - discountUsd);
  const paidSdg =
    paymentMethod === PaymentMethods.CREDIT
      ? Math.min(netTotalSdg, Math.max(0, Number.parseFloat(initialPaidText) || 0))
      : 0;
  const remainingSdg = Math.max(0, netTotalSdg - paidSdg);
  const totalCostUsd = cart.reduce(
    (s, i) => s + (i.product.costUsd || 0) * i.qty,
    0
  );
  const netProfitUsd = netTotalUsd - totalCostUsd;
  const isProfit = netProfitUsd >= -0.005;

  return (
    <div className="mx-auto grid w-full max-w-7xl grid-cols-1 gap-4 p-4 pb-28 lg:grid-cols-12 lg:p-6 lg:pb-8">
      {/* Product Catalog */}
      <div className="flex flex-col gap-3 lg:col-span-7 xl:col-span-8">
        <div className="grid grid-cols-2 gap-2.5">
          {[
            { id: InvoiceTypes.FINAL, label: "فاتورة مبيعات نهائية" },
            { id: InvoiceTypes.PROFORMA, label: "فاتورة مبدئية (عرض سعر)" },
          ].map((opt) => {
            const active = invoiceType === opt.id;
            return (
              <button
                key={opt.id}
                type="button"
                onClick={() => onInvoiceTypeChange(opt.id)}
                className="press-spring min-h-[48px] rounded-full border px-3 text-xs font-extrabold sm:text-sm cursor-pointer"
                style={
                  active
                    ? opt.id === InvoiceTypes.PROFORMA
                      ? {
                          background: "var(--proforma-bg)",
                          color: "var(--proforma-fg)",
                          borderColor: "var(--proforma-accent)",
                        }
                      : {
                          background: "var(--primary)",
                          color: "var(--on-primary)",
                          borderColor: "var(--primary)",
                        }
                    : {
                        background: "var(--bg-card)",
                        color: "var(--text-primary)",
                        borderColor: "var(--border-subtle)",
                      }
                }
              >
                {opt.label}
              </button>
            );
          })}
        </div>

        <div className="relative">
          <Search
            className="pointer-events-none absolute top-1/2 right-4 h-5 w-5 -translate-y-1/2"
            style={{ color: "var(--text-secondary)" }}
          />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="بحث بالاسم، الكود، أو الفئة..."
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

        <div className="flex gap-2 overflow-x-auto pb-1">
          {categories.map((cat) => {
            const active = category === cat;
            return (
              <button
                key={cat}
                type="button"
                onClick={() => setCategory(cat)}
                className="shrink-0 min-h-[40px] rounded-full border px-4 text-xs font-bold cursor-pointer"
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
                {cat}
              </button>
            );
          })}
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          {filteredProducts.map((p) => {
            const avail = getCurrentQty(p);
            const inCart = cartMap.get(p.code) ?? 0;
            const outOfStock = !isProforma && avail <= 0;
            const sellUsd = getEffectiveSellUsd(p, exchangeRate);
            return (
              <div
                key={p.code}
                className={`expressive-card flex flex-col gap-3 rounded-3xl p-4 ${outOfStock ? "opacity-60" : ""}`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0 flex-1">
                    <span
                      className="font-latin inline-block rounded-lg px-2 py-0.5 text-[11px] font-bold"
                      style={{
                        background: "var(--primary-container)",
                        color: "var(--on-primary-container)",
                      }}
                    >
                      {p.code}
                    </span>
                    <h3 className="mt-1 truncate text-sm font-extrabold">
                      {p.name}
                    </h3>
                    <p
                      className="font-latin text-[11px]"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      {p.category} • المتوفر: {avail}
                    </p>
                  </div>
                  <StockStatusPill status={getStockStatus(p)} />
                </div>

                <div className="flex items-center justify-between gap-2">
                  <div>
                    <p
                      className="text-base font-extrabold"
                      style={{ color: "var(--primary)" }}
                    >
                      {fmtNum(sellUsd * safeRate)} ج.س
                    </p>
                    <p
                      className="font-latin text-[11px]"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      داخلي: {fmtUsd(sellUsd)}
                    </p>
                  </div>

                  {inCart > 0 ? (
                    <div
                      className="flex min-h-[46px] items-center gap-1 rounded-full border px-1"
                      style={{
                        background: "var(--bg-surface-container)",
                        borderColor: "var(--primary)",
                      }}
                    >
                      <button
                        type="button"
                        onClick={() => onDecrementItem(p.code)}
                        aria-label="إنقاص الكمية"
                        className="flex h-9 w-9 items-center justify-center rounded-full bg-white text-[#0B1C2C] cursor-pointer"
                      >
                        <Minus className="h-4 w-4" />
                      </button>
                      <input
                        type="number"
                        min={0}
                        value={inCart}
                        onFocus={(e) => e.currentTarget.select()}
                        onChange={(e) => {
                          const v = parseInt(e.target.value, 10);
                          if (!Number.isNaN(v)) onSetItemQuantity(p, v);
                        }}
                        className="font-latin w-11 bg-transparent text-center text-sm font-extrabold outline-none"
                      />
                      <button
                        type="button"
                        onClick={() => onIncrementItem(p)}
                        aria-label="زيادة الكمية"
                        className="flex h-9 w-9 items-center justify-center rounded-full cursor-pointer"
                        style={{
                          background: "var(--primary)",
                          color: "var(--on-primary)",
                        }}
                      >
                        <Plus className="h-4 w-4" />
                      </button>
                    </div>
                  ) : (
                    <button
                      type="button"
                      disabled={outOfStock}
                      onClick={() => onIncrementItem(p)}
                      className="press-spring flex min-h-[46px] items-center gap-1.5 rounded-full px-5 text-xs font-extrabold cursor-pointer disabled:opacity-45"
                      style={{
                        background: "var(--primary)",
                        color: "var(--on-primary)",
                      }}
                    >
                      <Plus className="h-4 w-4" />
                      <span>إضافة</span>
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Checkout Dock (SDG Primary for Customers + Internal USD Profit/Loss) */}
      <div className="lg:col-span-5 xl:col-span-4">
        <div className="expressive-card flex flex-col gap-4 rounded-[28px] p-5 lg:sticky lg:top-24">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <ShoppingBag
                className="h-5 w-5"
                style={{ color: "var(--primary)" }}
              />
              <h2 className="text-base font-extrabold">
                السلة ({cart.reduce((s, i) => s + i.qty, 0)})
              </h2>
            </div>
            {cart.length > 0 && (
              <button
                type="button"
                onClick={onClearCart}
                className="text-xs font-bold cursor-pointer"
                style={{ color: "var(--out-fg)" }}
              >
                تفريغ
              </button>
            )}
          </div>

          <div className="flex flex-col gap-1.5">
            <label
              className="text-xs font-bold"
              style={{ color: "var(--text-secondary)" }}
            >
              العميل
            </label>
            <div className="flex gap-2">
              <select
                value={selectedCustomer}
                onChange={(e) => onSelectCustomer(e.target.value)}
                className="min-h-[48px] flex-1 rounded-2xl border px-3 text-sm font-semibold outline-none"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              >
                {customers.length === 0 && (
                  <option value="">لا يوجد عملاء</option>
                )}
                {customers.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
              <button
                type="button"
                onClick={() => setShowAddCustomer(true)}
                aria-label="إضافة عميل جديد"
                className="tap-target flex items-center justify-center rounded-2xl border cursor-pointer"
                style={{
                  background: "var(--primary-container)",
                  color: "var(--on-primary-container)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <UserPlus className="h-5 w-5" />
              </button>
            </div>
          </div>

          <div className="flex flex-col gap-1.5">
            <label
              className="text-xs font-bold"
              style={{ color: "var(--text-secondary)" }}
            >
              {isProforma ? "طريقة الدفع المقترحة" : "طريقة الدفع"}
            </label>
            <div className="grid grid-cols-3 gap-2">
              {PaymentMethods.all.map((m) => {
                const active = paymentMethod === m;
                return (
                  <button
                    key={m}
                    type="button"
                    onClick={() => onSelectPaymentMethod(m)}
                    className="min-h-[44px] rounded-full border text-xs font-bold cursor-pointer"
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
                    {m}
                  </button>
                );
              })}
            </div>
          </div>

          {paymentMethod === PaymentMethods.CREDIT && (
            <div className="flex items-center justify-between gap-3">
              <label
                className="text-xs font-bold"
                style={{ color: "var(--text-secondary)" }}
              >
                مدفوع مقدماً (ج.س)
              </label>
              <input
                type="number"
                step="1"
                min={0}
                value={initialPaidText}
                onChange={(e) => onInitialPaidChange(e.target.value)}
                className="font-latin min-h-[42px] w-36 rounded-2xl border px-3 text-left text-sm font-bold outline-none"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            </div>
          )}

          {(paymentMethod === PaymentMethods.BANKAK ||
            paymentMethod === PaymentMethods.CREDIT) && (
            <input
              type="text"
              value={bankakRefText}
              onChange={(e) => onBankakRefChange(e.target.value)}
              placeholder="رقم عملية بنكك (اختياري)"
              className="font-latin min-h-[42px] w-full rounded-2xl border px-3.5 text-xs font-bold outline-none"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
          )}

          {cart.length > 0 && (
            <div
              className="flex max-h-56 flex-col gap-2 overflow-y-auto border-y py-3"
              style={{ borderColor: "var(--border-subtle)" }}
            >
              {cart.map((item) => {
                const u = getEffectiveSellUsd(item.product, exchangeRate);
                return (
                  <div
                    key={item.product.code}
                    className="flex items-center justify-between gap-2 text-xs"
                  >
                    <div className="min-w-0 flex-1">
                      <p className="truncate font-bold">{item.product.name}</p>
                      <p style={{ color: "var(--text-secondary)" }}>
                        {item.qty} × {fmtNum(u * safeRate)} = {fmtNum(item.qty * u * safeRate)} ج.س
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => onRemoveItem(item.product.code)}
                      aria-label="إزالة الصنف"
                      className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full cursor-pointer"
                      style={{ color: "var(--out-fg)" }}
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                );
              })}
            </div>
          )}

          <div className="flex items-center justify-between gap-3">
            <label
              className="text-xs font-bold"
              style={{ color: "var(--text-secondary)" }}
            >
              الخصم (ج.س)
            </label>
            <input
              type="number"
              step="1"
              min={0}
              value={discountText}
              onChange={(e) => onDiscountChange(e.target.value)}
              className="font-latin min-h-[42px] w-36 rounded-2xl border px-3 text-left text-sm font-bold outline-none"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
          </div>

          <div
            className="rounded-2xl p-4"
            style={{
              background: "var(--primary-container)",
              color: "var(--on-primary-container)",
            }}
          >
            <div className="flex justify-between text-xs font-semibold opacity-85">
              <span>الإجمالي قبل الخصم</span>
              <span>{fmtNum(subtotalSdg)} ج.س</span>
            </div>
            {discountSdg > 0 && (
              <div className="mt-1 flex justify-between text-xs font-semibold opacity-85">
                <span>الخصم</span>
                <span>- {fmtNum(discountSdg)} ج.س</span>
              </div>
            )}
            <div className="mt-1.5 flex items-baseline justify-between">
              <span className="text-sm font-bold">
                {isProforma ? "الإجمالي التقديري" : "الصافي النهائي"}
              </span>
              <span className="text-xl font-extrabold">
                {fmtNum(netTotalSdg)} ج.س
              </span>
            </div>
            {paymentMethod === PaymentMethods.CREDIT && paidSdg > 0 && (
              <p className="mt-1 text-xs font-extrabold">
                المتبقي آجل: {fmtNum(remainingSdg)} ج.س
              </p>
            )}
          </div>

          {/* Internal-only USD Profit / Loss readout (never printed on invoices/PDF/WhatsApp) */}
          <div
            className="rounded-2xl border px-3.5 py-2.5 text-xs"
            style={{
              background: isProfit ? "var(--in-bg)" : "var(--out-bg)",
              borderColor: isProfit
                ? "color-mix(in srgb, var(--in-fg) 25%, transparent)"
                : "color-mix(in srgb, var(--out-fg) 25%, transparent)",
              color: isProfit ? "var(--in-fg)" : "var(--out-fg)",
            }}
          >
            <div className="flex items-center justify-between gap-2 font-bold">
              <span>حساب داخلي للشركة فقط</span>
              <span className="font-latin text-[11px] opacity-80">
                سعر الصرف: {fmtNum(safeRate)} ج.س/$
              </span>
            </div>
            <div className="mt-1.5 flex items-center justify-between gap-2 font-latin">
              <span className="text-[11px] font-semibold opacity-90">
                التكلفة: {fmtUsd(totalCostUsd)} • البيع: {fmtUsd(netTotalUsd)}
              </span>
              <span className="text-sm font-extrabold">
                {isProfit ? "+" : "-"}
                {fmtUsd(Math.abs(netProfitUsd))}{" "}
                <span className="font-sans text-[11px]">
                  ({isProfit ? "ربح" : "خسارة"})
                </span>
              </span>
            </div>
          </div>

          <button
            type="button"
            disabled={isSaving || cart.length === 0}
            onClick={onSaveInvoice}
            className="press-spring flex min-h-[54px] w-full items-center justify-center gap-2 rounded-full text-sm font-extrabold shadow-md cursor-pointer disabled:opacity-50"
            style={{
              background: isProforma ? "#00A9CE" : "var(--primary)",
              color: "#FFFFFF",
            }}
          >
            {isSaving ? (
              <Loader2 className="h-5 w-5 animate-spin" />
            ) : (
              <CheckCircle2 className="h-5 w-5" />
            )}
            <span>
              {isProforma ? "حفظ فاتورة مبدئية" : "حفظ الفاتورة وخصم المخزون"}
            </span>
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
              value={newCustomer}
              onChange={(e) => setNewCustomer(e.target.value)}
              placeholder="مثال: عيادة النور للأسنان"
              className="min-h-[50px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
            <input
              type="tel"
              dir="ltr"
              value={newCustomerPhone}
              onChange={(e) => setNewCustomerPhone(e.target.value)}
              placeholder="رقم واتساب (اختياري: 0912345678)"
              className="font-latin min-h-[48px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
            <button
              type="button"
              disabled={!newCustomer.trim()}
              onClick={() => {
                onAddCustomer(newCustomer.trim(), newCustomerPhone.trim());
                setNewCustomer("");
                setNewCustomerPhone("");
                setShowAddCustomer(false);
              }}
              className="press-spring min-h-[48px] w-full rounded-full text-sm font-bold cursor-pointer disabled:opacity-50"
              style={{
                background: "var(--primary)",
                color: "var(--on-primary)",
              }}
            >
              إضافة واختيار
            </button>
          </div>
        </ModalShell>
      )}
    </div>
  );
}
