import type { Timestamp } from "firebase/firestore";

export const FOUNDER_EMAIL = "abdallamoneer31@gmail.com";
export const DEFAULT_USD_RATE = 2600;
export const DEFAULT_EGP_RATE = 52;
export const DEFAULT_EXPIRY_ALERT_DAYS = 60;
export const TRIAL_DURATION_DAYS = 14;

export type ForeignCurrency = "USD" | "EGP";
export type AnyCurrency = "SDG" | "USD" | "EGP";

export const CurrencyCodes = {
  SDG: "SDG" as const,
  USD: "USD" as const,
  EGP: "EGP" as const,
  foreignChoices: ["USD", "EGP"] as const,
  normalizeForeign(raw?: string | null): ForeignCurrency {
    return String(raw || "").toUpperCase() === "EGP" ? "EGP" : "USD";
  },
  normalizeAny(raw?: string | null): AnyCurrency {
    const up = String(raw || "").toUpperCase();
    if (up === "EGP") return "EGP";
    if (up === "USD") return "USD";
    return "SDG";
  },
  symbol(code: string): string {
    const n = CurrencyCodes.normalizeAny(code);
    if (n === "USD") return "$";
    if (n === "EGP") return "ج.م";
    return "ج.س";
  },
  labelAr(code: string): string {
    const n = CurrencyCodes.normalizeAny(code);
    if (n === "USD") return "دولار ($)";
    if (n === "EGP") return "جنيه مصري (ج.م)";
    return "جنيه سوداني (ج.س)";
  },
  shortLabelAr(code: string): string {
    const n = CurrencyCodes.normalizeAny(code);
    if (n === "USD") return "دولار";
    if (n === "EGP") return "ج.م";
    return "ج.س";
  },
  rateFor(code: string, usdRate: number, egpRate: number): number {
    const n = CurrencyCodes.normalizeAny(code);
    if (n === "USD") return usdRate > 0 ? usdRate : DEFAULT_USD_RATE;
    if (n === "EGP") return egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
    return 1;
  },
};

export const CompanyRole = {
  ADMIN: "ADMIN",
  CEO: "CEO",
  SALESMAN: "SALESMAN",
  labelAr(role: string): string {
    return role === "CEO" || role === "ADMIN" ? "أدمن" : "أدمن";
  },
} as const;

export const InvoiceTypes = {
  FINAL: "FINAL",
  PROFORMA: "PROFORMA",
  labelAr(type: string): string {
    return type === "PROFORMA" ? "فاتورة مبدئية" : "فاتورة مبيعات";
  },
} as const;

export const InvoiceFilters = {
  ALL: "الكل",
  FINAL: "نهائية",
  PROFORMA: "مبدئية",
  ARCHIVE: "المحذوفة",
  all: ["الكل", "نهائية", "مبدئية", "المحذوفة"] as const,
};

export const StockStatus = {
  ALL: "الكل",
  IN: "متوفر",
  LOW: "منخفض",
  OUT: "منتهي",
  EXPIRING_SOON: "قريب الانتهاء",
  EXPIRED: "منتهي الصلاحية",
  all: ["الكل", "متوفر", "منخفض", "منتهي", "قريب الانتهاء", "منتهي الصلاحية"] as const,
} as const;

export type ExpiryStatus = "NONE" | "VALID" | "EXPIRING_SOON" | "EXPIRED";

export const PaymentMethods = {
  CASH: "نقدي",
  BANKAK: "بنكك",
  CREDIT: "آجل",
  all: ["نقدي", "بنكك", "آجل"] as const,
};

export const LicenseStatus = {
  TRIAL: "TRIAL",
  ACTIVE: "ACTIVE",
  LOCKED: "LOCKED",
  labelAr(status: string): string {
    if (status === "ACTIVE") return "مفعّل مدى الحياة";
    if (status === "LOCKED") return "مقفل";
    return "فترة تجريبية";
  },
} as const;

export const LicensePlans = {
  TRIAL: "TRIAL",
  STANDARD_LIFETIME: "STANDARD_LIFETIME",
  PRO_LIFETIME: "PRO_LIFETIME",
  CUSTOM_APP: "CUSTOM_APP",
  paidPlans: [
    { id: "STANDARD_LIFETIME", label: "الباقة القياسية (تملّك مدى الحياة)" },
    { id: "PRO_LIFETIME", label: "الباقة الاحترافية (فريق + ويب + أندرويد)" },
    { id: "CUSTOM_APP", label: "باقة تطبيق خاص باسم الشركة" },
  ] as const,
  labelAr(plan: string): string {
    switch (plan) {
      case "STANDARD_LIFETIME":
        return "تملّك قياسي";
      case "PRO_LIFETIME":
        return "تملّك احترافي";
      case "CUSTOM_APP":
        return "تطبيق مخصص";
      default:
        return "تجريبي";
    }
  },
};

export type AppTab = "DASHBOARD" | "NEW_SALE" | "INVENTORY" | "INVOICES";

export interface UserCompanyMembership {
  companyId: string;
  companyName: string;
  role: string;
  inviteCode: string;
  ceoUid: string;
  isActive: boolean;
  joinedAt?: Timestamp | null;
}

export interface CompanyDoc {
  id: string;
  name: string;
  inviteCode: string;
  exchangeRate: number;
  egpExchangeRate: number;
  baseCurrency: ForeignCurrency;
  currency: string;
  expiryAlertDays: number;
  ownerUid: string;
  logoDataUrl?: string;
  primaryColorHex?: string;
  accentColorHex?: string;
  bankakAccountNumber?: string;
  bankakAccountName?: string;
}

export interface CompanyMember {
  uid: string;
  displayName: string;
  email: string;
  role: string;
  isActive: boolean;
  inviteCode: string;
}

export interface CloudProductDoc {
  docId: string;
  code: string;
  name: string;
  category: string;
  manualQty: number;
  soldQty: number;
  reorderLevel: number;
  sellUsd: number;
  sellSdg: number;
  expiryDate?: string;
  ceoUid: string;
}

export interface ProductCostDetail {
  costUsd: number;
  costCurrency: ForeignCurrency;
  costAmount: number;
}

export interface Product {
  code: string;
  name: string;
  category: string;
  manualQty: number;
  soldQty: number;
  reorderLevel: number;
  costUsd: number;
  costCurrency: ForeignCurrency;
  costAmount: number;
  sellUsd: number;
  sellSdg: number;
  expiryDate: string;
}

export function getCurrentQty(p: Product): number {
  return Math.max(0, p.manualQty - p.soldQty);
}

export function getEffectiveSellUsd(p: Product, liveRate: number): number {
  if (p.sellUsd > 0) return p.sellUsd;
  return liveRate > 0 ? p.sellSdg / liveRate : 0;
}

export function getSellSdg(p: Product, liveRate: number): number {
  if (p.sellSdg > 0) return p.sellSdg;
  return getEffectiveSellUsd(p, liveRate) * Math.max(0, liveRate);
}

export function getCostSdg(p: Product, usdRate: number, egpRate = DEFAULT_EGP_RATE): number {
  const safeUsd = usdRate > 0 ? usdRate : DEFAULT_USD_RATE;
  const safeEgp = egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
  const amount = p.costAmount > 0 ? p.costAmount : p.costUsd;
  return p.costCurrency === "EGP" ? amount * safeEgp : amount * safeUsd;
}

export function getCostInRef(
  p: Product,
  refCurrency: ForeignCurrency,
  usdRate: number,
  egpRate: number
): number {
  if (p.costCurrency === refCurrency) {
    return p.costAmount > 0 ? p.costAmount : p.costUsd;
  }
  const rate = CurrencyCodes.rateFor(refCurrency, usdRate, egpRate);
  return rate > 0 ? getCostSdg(p, usdRate, egpRate) / rate : 0;
}

export function getUnitProfitUsd(p: Product, liveRate: number): number {
  return getEffectiveSellUsd(p, liveRate) - p.costUsd;
}

export function getUnitProfitSdg(p: Product, usdRate: number, egpRate = DEFAULT_EGP_RATE): number {
  return getSellSdg(p, usdRate) - getCostSdg(p, usdRate, egpRate);
}

export function getStockStatus(p: Product): (typeof StockStatus)["IN" | "LOW" | "OUT"] {
  const qty = getCurrentQty(p);
  if (qty <= 0) return StockStatus.OUT;
  if (qty <= p.reorderLevel) return StockStatus.LOW;
  return StockStatus.IN;
}

export function normalizeExpiryDate(raw?: string | null): string {
  const v = String(raw || "").trim();
  return /^\d{4}-\d{2}-\d{2}$/.test(v) ? v : "";
}

export function getDaysUntilExpiry(expiryDate?: string | null): number | null {
  const norm = normalizeExpiryDate(expiryDate);
  if (!norm) return null;
  const [y, m, d] = norm.split("-").map(Number);
  if (!y || !m || !d) return null;
  const targetUtc = Date.UTC(y, m - 1, d);
  const now = new Date();
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  return Math.round((targetUtc - todayUtc) / (24 * 60 * 60 * 1000));
}

export function getExpiryStatus(
  expiryDate?: string | null,
  alertDays = DEFAULT_EXPIRY_ALERT_DAYS
): ExpiryStatus {
  const days = getDaysUntilExpiry(expiryDate);
  if (days === null) return "NONE";
  if (days < 0) return "EXPIRED";
  if (days <= Math.max(1, Math.min(365, Math.round(alertDays)))) return "EXPIRING_SOON";
  return "VALID";
}

export interface CustomerRecord {
  docId: string;
  name: string;
  phone: string;
}

export interface CustomerPayment {
  docId: string;
  customerName: string;
  invoiceNo?: string;
  amountUsd: number;
  amountSdg: number;
  paymentCurrency: "USD" | "SDG";
  exchangeRateUsed: number;
  method: string;
  bankakRef?: string;
  note?: string;
  date: string;
  createdByUid: string;
  createdByName: string;
  createdAt?: Timestamp | null;
}

export interface CustomerDebtSummary {
  customerName: string;
  phone: string;
  totalCreditInvoicedUsd: number;
  totalPaidUpfrontUsd: number;
  totalLedgerPaidUsd: number;
  remainingUsd: number;
  creditInvoiceCount: number;
  payments: CustomerPayment[];
}

export interface CartItem {
  product: Product;
  qty: number;
}

export interface CloudInvoiceLine {
  code: string;
  name: string;
  qty: number;
  unitSellUsd: number;
  unitSellSdg: number;
}

export interface InvoiceLine {
  code: string;
  name: string;
  qty: number;
  unitSellUsd: number;
  unitCostUsd: number;
  lineTotalUsd: number;
  lineCostUsd: number;
  unitSellSdg: number;
  lineTotalSdg: number;
}

export interface CloudInvoiceCostDoc {
  docId: string;
  totalCostUsd: number;
  netProfitUsd: number;
  totalCostSdg: number;
  netProfitSdg: number;
}

export interface CloudInvoiceDoc {
  docId: string;
  invoiceNo: string;
  date: string;
  customerName: string;
  customerPhone: string;
  paymentStatus: string;
  discountUsd: number;
  discountSdg: number;
  exchangeRateSnapshot: number;
  invoiceType: string;
  lines: CloudInvoiceLine[];
  subtotalUsd: number;
  netTotalUsd: number;
  subtotalSdg: number;
  netTotalSdg: number;
  paidAmountUsd: number;
  paidAmountSdg: number;
  bankakRef: string;
  invoiceCurrency?: AnyCurrency;
  referenceCurrency?: ForeignCurrency;
  referenceRateSnapshot?: number;
  subtotalRef?: number;
  discountRef?: number;
  netTotalRef?: number;
  paidAmountRef?: number;
  companyId: string;
  ceoUid: string;
  createdByUid: string;
  createdByName: string;
  isDeleted: boolean;
  deletedAt?: Timestamp | null;
  deletedByName?: string | null;
  createdAt?: Timestamp | null;
}

export interface Invoice {
  docId: string;
  invoiceNo: string;
  date: string;
  customerName: string;
  customerPhone: string;
  paymentStatus: string;
  discountUsd: number;
  discountSdg: number;
  exchangeRateSnapshot: number;
  invoiceType: string;
  invoiceCurrency: AnyCurrency;
  referenceCurrency: ForeignCurrency;
  referenceRateSnapshot: number;
  subtotalRef: number;
  discountRef: number;
  netTotalRef: number;
  paidAmountRef: number;
  lines: InvoiceLine[];
  subtotalUsd: number;
  netTotalUsd: number;
  totalCostUsd: number;
  totalCostSdg: number;
  netProfitUsd: number;
  paidAmountUsd: number;
  paidAmountSdg: number;
  remainingUsd: number;
  bankakRef: string;
  subtotalSdg: number;
  netTotalSdg: number;
  netProfitSdg: number;
  isProforma: boolean;
  isFinal: boolean;
  createdByUid: string;
  createdByName: string;
  isDeleted: boolean;
  deletedAtLabel: string;
  deletedByName: string;
}

export function getInvoiceForeignTotal(inv: Invoice, _usdRate: number, egpRate: number): number {
  if (inv.invoiceCurrency === "EGP") {
    if (inv.netTotalRef > 0 && inv.referenceCurrency === "EGP") return inv.netTotalRef;
    const r = inv.referenceRateSnapshot > 0 ? inv.referenceRateSnapshot : egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
    return r > 0 ? inv.netTotalSdg / r : 0;
  }
  return inv.netTotalUsd;
}

export function getInvoiceForeignSubtotal(inv: Invoice, _usdRate: number, egpRate: number): number {
  if (inv.invoiceCurrency === "EGP") {
    if (inv.subtotalRef > 0 && inv.referenceCurrency === "EGP") return inv.subtotalRef;
    const r = inv.referenceRateSnapshot > 0 ? inv.referenceRateSnapshot : egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
    return r > 0 ? inv.subtotalSdg / r : 0;
  }
  return inv.subtotalUsd;
}

export function getInvoiceForeignDiscount(inv: Invoice, _usdRate: number, egpRate: number): number {
  if (inv.invoiceCurrency === "EGP") {
    if ((inv.discountRef > 0 || inv.subtotalRef > 0) && inv.referenceCurrency === "EGP") return inv.discountRef;
    const r = inv.referenceRateSnapshot > 0 ? inv.referenceRateSnapshot : egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
    return r > 0 ? inv.discountSdg / r : 0;
  }
  return inv.discountUsd;
}

export function getInvoiceLiveSdg(inv: Invoice, usdRate: number, egpRate: number): number {
  if (inv.invoiceCurrency === "EGP") {
    return getInvoiceForeignTotal(inv, usdRate, egpRate) * (egpRate > 0 ? egpRate : inv.referenceRateSnapshot || DEFAULT_EGP_RATE);
  }
  if (inv.invoiceCurrency === "USD") {
    return inv.netTotalUsd * (usdRate > 0 ? usdRate : inv.exchangeRateSnapshot || DEFAULT_USD_RATE);
  }
  return inv.netTotalSdg > 0 ? inv.netTotalSdg : inv.netTotalUsd * (usdRate > 0 ? usdRate : DEFAULT_USD_RATE);
}

export function getInvoiceForeignRemaining(inv: Invoice, usdRate: number, egpRate: number): number {
  if (inv.paymentStatus !== PaymentMethods.CREDIT) return 0;
  if (inv.invoiceCurrency === "EGP") {
    const net = getInvoiceForeignTotal(inv, usdRate, egpRate);
    const paid = inv.paidAmountRef > 0 && inv.referenceCurrency === "EGP" ? inv.paidAmountRef : 0;
    return Math.max(0, net - paid);
  }
  return inv.remainingUsd;
}

export function getInvoiceLineDisplayAmount(
  inv: Invoice,
  line: InvoiceLine,
  usdRate: number,
  egpRate: number
): number {
  if (inv.invoiceCurrency === "EGP") {
    const r = inv.referenceCurrency === "EGP" && inv.referenceRateSnapshot > 0
      ? inv.referenceRateSnapshot
      : egpRate > 0 ? egpRate : DEFAULT_EGP_RATE;
    return r > 0 ? line.lineTotalSdg / r : 0;
  }
  if (inv.invoiceCurrency === "USD") {
    return line.lineTotalUsd;
  }
  return line.lineTotalSdg > 0 ? line.lineTotalSdg : line.lineTotalUsd * (usdRate > 0 ? usdRate : DEFAULT_USD_RATE);
}

export interface LicenseRecord {
  companyId: string;
  companyName: string;
  ownerUid: string;
  ownerEmail: string;
  ownerName: string;
  status: string;
  planType: string;
  trialStartedAtMs: number;
  trialEndsAtMs: number;
  activatedAtMs?: number | null;
  bankakRef: string;
  amountPaidSdg: number;
  notes: string;
  updatedAtMs: number;
}

export interface PlatformSalesConfig {
  founderEmail: string;
  salesWhatsApp: string;
  bankakAccountName: string;
  bankakAccountNumber: string;
  announcementText: string;
}

export function fmtNum(value: number): string {
  const safe = Number.isFinite(value) ? value : 0;
  return new Intl.NumberFormat("en-US", {
    maximumFractionDigits: Math.abs(safe % 1) < 0.005 ? 0 : 2,
  }).format(safe);
}

export function fmtUsd(value: number): string {
  const safe = Number.isFinite(value) ? value : 0;
  return `$${new Intl.NumberFormat("en-US", {
    minimumFractionDigits: Math.abs(safe % 1) < 0.005 ? 0 : 2,
    maximumFractionDigits: 2,
  }).format(safe)}`;
}

export function fmtCurrency(value: number, code: string): string {
  const n = CurrencyCodes.normalizeAny(code);
  if (n === "USD") return fmtUsd(value);
  if (n === "EGP") return `${fmtNum(value)} ج.م`;
  return `${fmtNum(value)} ج.س`;
}

export function todayString(): string {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function formatTimestampLabel(ts?: Timestamp | null): string {
  if (!ts) return "";
  try {
    const d = ts.toDate();
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    const hh = String(d.getHours()).padStart(2, "0");
    const mm = String(d.getMinutes()).padStart(2, "0");
    return `${y}-${m}-${day} ${hh}:${mm}`;
  } catch {
    return "";
  }
}

export function remainingTrialDays(license?: LicenseRecord | null): number {
  if (!license || license.status !== LicenseStatus.TRIAL) return 0;
  const diff = license.trialEndsAtMs - Date.now();
  if (diff <= 0) return 0;
  return Math.ceil(diff / (24 * 60 * 60 * 1000));
}

export function isLicenseBlocked(license?: LicenseRecord | null): boolean {
  if (!license) return false;
  if (license.status === LicenseStatus.ACTIVE) return false;
  if (license.status === LicenseStatus.LOCKED) return true;
  if (license.status === LicenseStatus.TRIAL) {
    return Date.now() > license.trialEndsAtMs;
  }
  return false;
}
