import { useMemo, useState } from "react";
import { Loader2, Search, Truck, X } from "lucide-react";
import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_USD_RATE,
  fmtCurrency,
  getCostSdg,
  getCurrentQty,
  type ForeignCurrency,
  type Product,
} from "../types/models";
import { ModalShell } from "./BrandUI";

export type ShippingAllocationMode = "BY_VALUE" | "EQUAL_PER_UNIT";

export interface ShippingCostUpdate {
  code: string;
  name: string;
  costUsd: number;
  costCurrency: ForeignCurrency;
  costAmount: number;
}

interface ShippingPreviewRow {
  product: Product;
  qty: number;
  oldCostAmount: number;
  extraPerUnitInCostCurrency: number;
  newCostAmount: number;
  newCostUsd: number;
  shareInShippingCurrency: number;
}

export function computeShippingAllocations(params: {
  selectedItems: Array<{ product: Product; qty: number }>;
  totalShippingAmount: number;
  shippingCurrency: ForeignCurrency;
  mode: ShippingAllocationMode;
  usdRate: number;
  egpRate: number;
}): { rows: ShippingPreviewRow[]; usedFallbackEqual: boolean } {
  const safeUsd = params.usdRate > 0 ? params.usdRate : DEFAULT_USD_RATE;
  const safeEgp = params.egpRate > 0 ? params.egpRate : DEFAULT_EGP_RATE;
  const shipRate = CurrencyCodes.rateFor(
    params.shippingCurrency,
    safeUsd,
    safeEgp
  );
  const safeShipping = Math.max(0, params.totalShippingAmount);
  const totalShippingSdg = safeShipping * shipRate;

  const valid = params.selectedItems.filter((i) => i.qty > 0);
  if (valid.length === 0 || safeShipping <= 0) {
    return { rows: [], usedFallbackEqual: false };
  }

  const totalPieces = valid.reduce((s, i) => s + i.qty, 0);
  const totalValueSdg = valid.reduce(
    (s, i) => s + getCostSdg(i.product, safeUsd, safeEgp) * i.qty,
    0
  );
  const usedFallbackEqual =
    params.mode === "BY_VALUE" && totalValueSdg <= 0;

  const rows: ShippingPreviewRow[] = valid.map(({ product, qty }) => {
    const prodCostCurr = CurrencyCodes.normalizeForeign(product.costCurrency);
    const prodCostRate = CurrencyCodes.rateFor(prodCostCurr, safeUsd, safeEgp);
    const unitCostSdg = getCostSdg(product, safeUsd, safeEgp);
    const lineValueSdg = unitCostSdg * qty;

    const shareSdg =
      params.mode === "BY_VALUE" && !usedFallbackEqual
        ? totalShippingSdg * (lineValueSdg / totalValueSdg)
        : totalShippingSdg * (qty / totalPieces);

    const extraUnitSdg = shareSdg / qty;
    const extraUnitInProdCurr =
      prodCostRate > 0 ? extraUnitSdg / prodCostRate : 0;
    const oldCostAmount =
      product.costAmount > 0 ? product.costAmount : product.costUsd;
    const newCostAmount = oldCostAmount + extraUnitInProdCurr;
    const newCostUsd =
      safeUsd > 0 ? (unitCostSdg + extraUnitSdg) / safeUsd : 0;
    const shareInShippingCurrency =
      shipRate > 0 ? shareSdg / shipRate : 0;

    return {
      product,
      qty,
      oldCostAmount,
      extraPerUnitInCostCurrency: extraUnitInProdCurr,
      newCostAmount,
      newCostUsd,
      shareInShippingCurrency,
    };
  });

  return { rows, usedFallbackEqual };
}

export function ShippingDistributionModal({
  products,
  exchangeRate,
  egpExchangeRate,
  baseCurrency,
  onClose,
  onApply,
}: {
  products: Product[];
  exchangeRate: number;
  egpExchangeRate: number;
  baseCurrency: ForeignCurrency;
  onClose: () => void;
  onApply: (updates: ShippingCostUpdate[]) => Promise<void> | void;
}) {
  const safeUsd = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
  const safeEgp = egpExchangeRate > 0 ? egpExchangeRate : DEFAULT_EGP_RATE;

  const [shippingText, setShippingText] = useState("");
  const [shippingCurrency, setShippingCurrency] =
    useState<ForeignCurrency>(baseCurrency);
  const [mode, setMode] = useState<ShippingAllocationMode>("BY_VALUE");
  const [search, setSearch] = useState("");
  const [selectedQtyMap, setSelectedQtyMap] = useState<Record<string, string>>(
    {}
  );
  const [isApplying, setIsApplying] = useState(false);

  const totalShipping = Math.max(0, Number.parseFloat(shippingText) || 0);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return products;
    return products.filter(
      (p) =>
        p.name.toLowerCase().includes(q) ||
        p.code.toLowerCase().includes(q) ||
        p.category.toLowerCase().includes(q)
    );
  }, [products, search]);

  const selectedItems = useMemo(
    () =>
      products
        .filter((p) => p.code in selectedQtyMap)
        .map((product) => ({
          product,
          qty: Math.max(0, Number.parseInt(selectedQtyMap[product.code], 10) || 0),
        })),
    [products, selectedQtyMap]
  );

  const { rows: previewRows, usedFallbackEqual } = useMemo(
    () =>
      computeShippingAllocations({
        selectedItems,
        totalShippingAmount: totalShipping,
        shippingCurrency,
        mode,
        usdRate: safeUsd,
        egpRate: safeEgp,
      }),
    [selectedItems, totalShipping, shippingCurrency, mode, safeUsd, safeEgp]
  );

  const previewByCode = useMemo(() => {
    const map = new Map<string, ShippingPreviewRow>();
    previewRows.forEach((r) => map.set(r.product.code, r));
    return map;
  }, [previewRows]);

  const totalSelectedUnits = selectedItems.reduce((s, i) => s + i.qty, 0);
  const allFilteredSelected =
    filtered.length > 0 && filtered.every((p) => p.code in selectedQtyMap);

  const toggleProduct = (p: Product) => {
    setSelectedQtyMap((prev) => {
      const next = { ...prev };
      if (p.code in next) {
        delete next[p.code];
      } else {
        next[p.code] = String(Math.max(1, getCurrentQty(p)));
      }
      return next;
    });
  };

  const toggleSelectAll = () => {
    setSelectedQtyMap((prev) => {
      const next = { ...prev };
      if (allFilteredSelected) {
        filtered.forEach((p) => delete next[p.code]);
      } else {
        filtered.forEach((p) => {
          if (!(p.code in next)) {
            next[p.code] = String(Math.max(1, getCurrentQty(p)));
          }
        });
      }
      return next;
    });
  };

  return (
    <ModalShell
      title="توزيع تكلفة الشحن"
      subtitle="يُضاف نصيب كل قطعة تلقائياً لتكلفتها دون المساس بسعر البيع"
      onClose={onClose}
      maxWidth="max-w-xl"
    >
      <div className="flex flex-col gap-3">
        {/* Amount & currency */}
        <div className="flex items-end gap-2">
          <label className="flex-1 text-xs font-bold">
            إجمالي مبلغ الشحن ({CurrencyCodes.symbol(shippingCurrency)})
            <input
              type="number"
              step="any"
              dir="ltr"
              value={shippingText}
              onChange={(e) => setShippingText(e.target.value)}
              placeholder="0"
              className="font-latin mt-1 min-h-[46px] w-full rounded-2xl border px-3.5 text-sm font-extrabold outline-none focus:border-[#008B74]"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
          </label>
          <div className="flex gap-1.5 pb-0.5">
            {(["USD", "EGP"] as const).map((curr) => {
              const active = shippingCurrency === curr;
              return (
                <button
                  key={curr}
                  type="button"
                  onClick={() => setShippingCurrency(curr)}
                  className="min-h-[46px] rounded-2xl border px-3.5 text-xs font-extrabold cursor-pointer"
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
                  {CurrencyCodes.shortLabelAr(curr)}
                </button>
              );
            })}
          </div>
        </div>

        {/* Mode toggle */}
        <div className="grid grid-cols-2 gap-2">
          {[
            { id: "BY_VALUE" as const, label: "نسبي حسب القيمة (الأفضل)" },
            { id: "EQUAL_PER_UNIT" as const, label: "بالتساوي لكل قطعة" },
          ].map((opt) => {
            const active = mode === opt.id;
            return (
              <button
                key={opt.id}
                type="button"
                onClick={() => setMode(opt.id)}
                className="min-h-[42px] rounded-full border px-3 text-xs font-extrabold cursor-pointer"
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
                {opt.label}
              </button>
            );
          })}
        </div>

        {usedFallbackEqual && (
          <div
            className="rounded-xl px-3 py-2 text-xs font-bold"
            style={{
              background: "var(--proforma-bg)",
              color: "var(--proforma-fg)",
            }}
          >
            الأصناف المحددة بلا تكلفة حالية، تم التوزيع مؤقتاً بالتساوي لكل قطعة.
          </div>
        )}

        {/* Search + Select all */}
        <div className="flex items-center gap-2">
          <div className="relative flex-1">
            <Search
              className="pointer-events-none absolute top-1/2 right-3.5 h-4 w-4 -translate-y-1/2"
              style={{ color: "var(--text-secondary)" }}
            />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="بحث في الأصناف..."
              className="min-h-[42px] w-full rounded-full border pr-10 pl-9 text-xs font-semibold outline-none focus:border-[#008B74]"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
            {search && (
              <button
                type="button"
                onClick={() => setSearch("")}
                aria-label="مسح البحث"
                className="absolute top-1/2 left-2.5 -translate-y-1/2 cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            )}
          </div>
          <button
            type="button"
            onClick={toggleSelectAll}
            className="min-h-[42px] shrink-0 rounded-full border px-4 text-xs font-extrabold cursor-pointer"
            style={{
              borderColor: "var(--primary)",
              color: "var(--primary)",
              background: "var(--bg-card)",
            }}
          >
            {allFilteredSelected ? "مسح الكل" : "تحديد الكل"}
          </button>
        </div>

        {/* Product checklist */}
        <div
          className="flex max-h-[280px] flex-col divide-y overflow-y-auto rounded-2xl border"
          style={{
            background: "var(--bg-surface-low)",
            borderColor: "var(--border-subtle)",
          }}
        >
          {filtered.length === 0 ? (
            <p
              className="p-5 text-center text-xs font-semibold"
              style={{ color: "var(--text-secondary)" }}
            >
              لا توجد أصناف مطابقة.
            </p>
          ) : (
            filtered.map((p) => {
              const checked = p.code in selectedQtyMap;
              const preview = previewByCode.get(p.code);
              const costCurr = CurrencyCodes.normalizeForeign(p.costCurrency);
              const oldCost = p.costAmount > 0 ? p.costAmount : p.costUsd;
              return (
                <div key={p.code} className="flex flex-col gap-1.5 px-3 py-2.5">
                  <div className="flex items-center gap-2.5">
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() => toggleProduct(p)}
                      className="h-4.5 w-4.5 shrink-0 accent-[#008B74] cursor-pointer"
                    />
                    <button
                      type="button"
                      onClick={() => toggleProduct(p)}
                      className="min-w-0 flex-1 text-right cursor-pointer"
                    >
                      <p className="truncate text-xs font-extrabold">{p.name}</p>
                      <p
                        className="font-latin text-[10px]"
                        style={{ color: "var(--text-secondary)" }}
                      >
                        {p.code} • الحالي: {fmtCurrency(oldCost, costCurr)}
                      </p>
                    </button>
                    {checked && (
                      <label className="flex shrink-0 items-center gap-1.5 text-[10px] font-bold">
                        <span>الكمية</span>
                        <input
                          type="number"
                          min={1}
                          dir="ltr"
                          value={selectedQtyMap[p.code]}
                          onChange={(e) =>
                            setSelectedQtyMap((prev) => ({
                              ...prev,
                              [p.code]: e.target.value.replace(/\D/g, "").slice(0, 5),
                            }))
                          }
                          className="font-latin min-h-[36px] w-16 rounded-xl border px-2 text-center text-xs font-extrabold"
                          style={{
                            background: "var(--bg-card)",
                            borderColor: "var(--border-subtle)",
                            color: "var(--text-primary)",
                          }}
                        />
                      </label>
                    )}
                  </div>
                  {preview && (
                    <div
                      className="mr-7 rounded-xl px-2.5 py-1 text-[11px] font-bold"
                      style={{
                        background: "var(--in-bg)",
                        color: "var(--in-fg)",
                      }}
                    >
                      +{fmtCurrency(preview.extraPerUnitInCostCurrency, costCurr)} / قطعة
                      {"  ←  "}
                      التكلفة الجديدة: {fmtCurrency(preview.newCostAmount, costCurr)}
                    </div>
                  )}
                </div>
              );
            })
          )}
        </div>

        {/* Summary bar */}
        <div
          className="flex items-center justify-between rounded-2xl px-4 py-2.5 text-xs font-extrabold"
          style={{
            background: "var(--primary-container)",
            color: "var(--on-primary-container)",
          }}
        >
          <span>
            المحدد: {previewRows.length} صنف ({totalSelectedUnits} قطعة)
          </span>
          <span className="text-sm">
            {fmtCurrency(totalShipping, shippingCurrency)}
          </span>
        </div>

        {/* Actions */}
        <div className="flex gap-2.5">
          <button
            type="button"
            disabled={isApplying}
            onClick={onClose}
            className="min-h-[46px] flex-1 rounded-full border text-sm font-bold cursor-pointer disabled:opacity-60"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            إلغاء
          </button>
          <button
            type="button"
            disabled={previewRows.length === 0 || isApplying}
            onClick={async () => {
              setIsApplying(true);
              try {
                await onApply(
                  previewRows.map((r) => ({
                    code: r.product.code,
                    name: r.product.name,
                    costUsd: r.newCostUsd,
                    costCurrency: CurrencyCodes.normalizeForeign(
                      r.product.costCurrency
                    ),
                    costAmount: r.newCostAmount,
                  }))
                );
                onClose();
              } finally {
                setIsApplying(false);
              }
            }}
            className="flex min-h-[46px] flex-1 items-center justify-center gap-2 rounded-full text-sm font-extrabold cursor-pointer disabled:opacity-50"
            style={{
              background: "var(--primary)",
              color: "var(--on-primary)",
            }}
          >
            {isApplying ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Truck className="h-4 w-4" />
            )}
            <span>اعتماد وإضافة للتكلفة</span>
          </button>
        </div>
      </div>
    </ModalShell>
  );
}
