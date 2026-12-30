import { useMemo, useState } from "react";
import {
  Bar,
  CartesianGrid,
  ComposedChart,
  Line,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { BarChart3 } from "lucide-react";
import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_USD_RATE,
  fmtCurrency,
  fmtNum,
  type ForeignCurrency,
  type Invoice,
} from "../types/models";

interface MonthlyPoint {
  monthKey: string;
  label: string;
  sales: number;
  profit: number;
  count: number;
}

const AR_MONTHS = [
  "يناير",
  "فبراير",
  "مارس",
  "أبريل",
  "مايو",
  "يونيو",
  "يوليو",
  "أغسطس",
  "سبتمبر",
  "أكتوبر",
  "نوفمبر",
  "ديسمبر",
];

function buildLastSixMonths(
  invoices: Invoice[],
  currency: "SDG" | ForeignCurrency,
  usdRate: number,
  egpRate: number
): MonthlyPoint[] {
  const safeUsd = usdRate > 0 ? usdRate : DEFAULT_USD_RATE;
  const safeEgp = egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
  const now = new Date();
  const buckets: MonthlyPoint[] = [];
  const byKey = new Map<string, MonthlyPoint>();

  for (let i = 5; i >= 0; i--) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
    const y = d.getFullYear();
    const m = d.getMonth();
    const key = `${y}-${String(m + 1).padStart(2, "0")}`;
    const point: MonthlyPoint = {
      monthKey: key,
      label: AR_MONTHS[m],
      sales: 0,
      profit: 0,
      count: 0,
    };
    buckets.push(point);
    byKey.set(key, point);
  }

  for (const inv of invoices) {
    if (!inv.isFinal || inv.isDeleted) continue;
    const key = String(inv.date || "").slice(0, 7);
    const bucket = byKey.get(key);
    if (!bucket) continue;

    const salesSdg =
      inv.netTotalSdg > 0 ? inv.netTotalSdg : inv.netTotalUsd * safeUsd;
    const profitSdg =
      Number.isFinite(inv.netProfitSdg) && inv.netProfitSdg !== 0
        ? inv.netProfitSdg
        : inv.netProfitUsd * safeUsd;

    if (currency === "USD") {
      bucket.sales += inv.netTotalUsd;
      bucket.profit += inv.netProfitUsd;
    } else if (currency === "EGP") {
      bucket.sales += safeEgp > 0 ? salesSdg / safeEgp : 0;
      bucket.profit += safeEgp > 0 ? profitSdg / safeEgp : 0;
    } else {
      bucket.sales += salesSdg;
      bucket.profit += profitSdg;
    }
    bucket.count += 1;
  }

  return buckets.map((b) => ({
    ...b,
    sales: Math.round(b.sales * 100) / 100,
    profit: Math.round(b.profit * 100) / 100,
  }));
}

export function MonthlySalesChart({
  invoices,
  baseCurrency,
  usdRate,
  egpRate,
}: {
  invoices: Invoice[];
  baseCurrency: ForeignCurrency;
  usdRate: number;
  egpRate: number;
}) {
  const [displayMode, setDisplayMode] = useState<"SDG" | "REF">("SDG");
  const activeCurrency: "SDG" | ForeignCurrency =
    displayMode === "REF" ? baseCurrency : "SDG";

  const data = useMemo(
    () => buildLastSixMonths(invoices, activeCurrency, usdRate, egpRate),
    [invoices, activeCurrency, usdRate, egpRate]
  );

  const hasData = useMemo(
    () => data.some((d) => d.count > 0 || d.sales > 0 || d.profit !== 0),
    [data]
  );

  const totalSales = useMemo(() => data.reduce((s, d) => s + d.sales, 0), [data]);
  const totalProfit = useMemo(() => data.reduce((s, d) => s + d.profit, 0), [data]);

  const refLabel = CurrencyCodes.shortLabelAr(baseCurrency);
  const symbol = CurrencyCodes.symbol(activeCurrency);

  return (
    <div className="expressive-card flex flex-col gap-3 rounded-3xl p-5">
      <div className="flex flex-wrap items-center justify-between gap-2.5">
        <div className="flex items-center gap-2.5">
          <div
            className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
            style={{
              background: "var(--primary-container)",
              color: "var(--on-primary-container)",
            }}
          >
            <BarChart3 className="h-5 w-5" />
          </div>
          <div>
            <h3 className="text-sm font-extrabold">
              حركة المبيعات والأرباح الشهرية
            </h3>
            <p className="text-xs" style={{ color: "var(--text-secondary)" }}>
              آخر 6 أشهر (الفواتير النهائية فقط)
            </p>
          </div>
        </div>

        <div
          className="inline-flex rounded-full border p-1"
          style={{
            background: "var(--bg-surface-low)",
            borderColor: "var(--border-subtle)",
          }}
        >
          <button
            type="button"
            onClick={() => setDisplayMode("SDG")}
            className="min-h-[34px] rounded-full px-3 text-xs font-extrabold cursor-pointer"
            style={{
              background:
                displayMode === "SDG" ? "var(--primary)" : "transparent",
              color:
                displayMode === "SDG"
                  ? "var(--on-primary)"
                  : "var(--text-secondary)",
            }}
          >
            ج.س
          </button>
          <button
            type="button"
            onClick={() => setDisplayMode("REF")}
            className="min-h-[34px] rounded-full px-3 text-xs font-extrabold cursor-pointer"
            style={{
              background:
                displayMode === "REF" ? "var(--primary)" : "transparent",
              color:
                displayMode === "REF"
                  ? "var(--on-primary)"
                  : "var(--text-secondary)",
            }}
          >
            {refLabel}
          </button>
        </div>
      </div>

      {!hasData ? (
        <div
          className="flex h-52 flex-col items-center justify-center gap-1.5 rounded-2xl border border-dashed text-center"
          style={{
            background: "var(--bg-surface-low)",
            borderColor: "var(--border-subtle)",
            color: "var(--text-secondary)",
          }}
        >
          <BarChart3 className="h-7 w-7 opacity-45" />
          <p className="text-sm font-bold">لا توجد مبيعات نهائية مسجلة بعد</p>
          <p className="text-xs">
            بمجرد حفظ أول فاتورة مبيعات نهائية سيظهر الرسم البياني الشهري هنا تلقائياً.
          </p>
        </div>
      ) : (
        <>
          <div className="flex flex-wrap items-center gap-4 text-xs font-bold">
            <span className="inline-flex items-center gap-1.5">
              <span
                className="inline-block h-2.5 w-2.5 rounded-xs"
                style={{ background: "var(--primary)" }}
              />
              <span>المبيعات:</span>
              <span className="font-latin" style={{ color: "var(--primary)" }}>
                {fmtCurrency(totalSales, activeCurrency)}
              </span>
            </span>
            <span className="inline-flex items-center gap-1.5">
              <span
                className="inline-block h-2.5 w-2.5 rounded-full"
                style={{ background: "var(--in-fg)" }}
              />
              <span>صافي الربح:</span>
              <span className="font-latin" style={{ color: "var(--in-fg)" }}>
                {fmtCurrency(totalProfit, activeCurrency)}
              </span>
            </span>
          </div>

          <div className="h-64 w-full" dir="ltr">
            <ResponsiveContainer width="100%" height="100%">
              <ComposedChart
                data={data}
                margin={{ top: 10, right: 12, left: 4, bottom: 0 }}
              >
                <CartesianGrid
                  strokeDasharray="3 3"
                  vertical={false}
                  stroke="var(--border-subtle)"
                />
                <XAxis
                  dataKey="label"
                  tick={{ fontSize: 12, fontWeight: 700, fill: "var(--text-secondary)" }}
                  axisLine={false}
                  tickLine={false}
                />
                <YAxis
                  tick={{ fontSize: 11, fontWeight: 600, fill: "var(--text-secondary)" }}
                  axisLine={false}
                  tickLine={false}
                  width={56}
                  tickFormatter={(v: number) =>
                    Math.abs(v) >= 1_000_000
                      ? `${(v / 1_000_000).toFixed(1)}M`
                      : Math.abs(v) >= 1_000
                        ? `${Math.round(v / 1_000)}k`
                        : fmtNum(v)
                  }
                />
                <Tooltip
                  cursor={{ fill: "rgba(0, 169, 206, 0.08)" }}
                  content={({ active, payload, label }) => {
                    if (!active || !payload || payload.length === 0) return null;
                    const point = payload[0]?.payload as MonthlyPoint;
                    return (
                      <div
                        dir="rtl"
                        className="rounded-2xl border px-3.5 py-2.5 text-xs shadow-lg"
                        style={{
                          background: "var(--bg-card)",
                          borderColor: "var(--border-subtle)",
                          color: "var(--text-primary)",
                        }}
                      >
                        <p className="mb-1 font-extrabold">
                          {label} ({point.count} فاتورة)
                        </p>
                        <p className="font-bold" style={{ color: "var(--primary)" }}>
                          المبيعات: {fmtCurrency(point.sales, activeCurrency)}
                        </p>
                        <p className="font-bold" style={{ color: "var(--in-fg)" }}>
                          الربح: {fmtCurrency(point.profit, activeCurrency)}
                        </p>
                        <p className="mt-0.5 text-[10px]" style={{ color: "var(--text-secondary)" }}>
                          العملة: {symbol}
                        </p>
                      </div>
                    );
                  }}
                />
                <Bar
                  dataKey="sales"
                  name="المبيعات"
                  fill="var(--primary)"
                  radius={[8, 8, 0, 0]}
                  maxBarSize={42}
                />
                <Line
                  type="monotone"
                  dataKey="profit"
                  name="الربح"
                  stroke="var(--in-fg)"
                  strokeWidth={3}
                  dot={{ r: 4, fill: "var(--in-fg)", stroke: "var(--bg-card)", strokeWidth: 2 }}
                  activeDot={{ r: 6 }}
                />
              </ComposedChart>
            </ResponsiveContainer>
          </div>
        </>
      )}
    </div>
  );
}
