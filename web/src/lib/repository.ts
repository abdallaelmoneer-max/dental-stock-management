import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  getDocsFromServer,
  increment,
  onSnapshot,
  runTransaction,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  writeBatch,
  type Unsubscribe,
} from "firebase/firestore";
import { db } from "./firebase";
import { safeDisplayName, safeId } from "./safeId";
import {
  CompanyRole,
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_EXPIRY_ALERT_DAYS,
  DEFAULT_USD_RATE,
  InvoiceTypes,
  LicensePlans,
  LicenseStatus,
  normalizeExpiryDate,
  PaymentMethods,
  todayString,
  TRIAL_DURATION_DAYS,
  type AnyCurrency,
  type CartItem,
  type CloudInvoiceCostDoc,
  type CloudInvoiceDoc,
  type CloudProductDoc,
  type CompanyDoc,
  type CompanyMember,
  type CustomerPayment,
  type CustomerRecord,
  type ForeignCurrency,
  type Invoice,
  type LicenseRecord,
  type PlatformSalesConfig,
  type ProductCostDetail,
  type UserCompanyMembership,
} from "../types/models";

function requireDb() {
  if (!db) {
    throw new Error("إعدادات Firebase غير مكتملة — أضف قيم ملف .env.local");
  }
  return db;
}

const companiesCol = () => collection(requireDb(), "companies");
const inviteCodesCol = () => collection(requireDb(), "invite_codes");
const membershipsCol = (uid: string) =>
  collection(requireDb(), "user_memberships", uid, "companies");
const companyDocRef = (companyId: string) => doc(requireDb(), "companies", companyId);
const membersCol = (companyId: string) =>
  collection(requireDb(), "companies", companyId, "members");
const productsCol = (companyId: string) =>
  collection(requireDb(), "companies", companyId, "products");
const productCostsCol = (companyId: string) =>
  collection(requireDb(), "companies", companyId, "product_costs");
const customersCol = (companyId: string) =>
  collection(requireDb(), "companies", companyId, "customers");
const customerPaymentsCol = (companyId: string) =>
  collection(requireDb(), "companies", companyId, "customer_payments");
const invoicesCol = (companyId: string) =>
  collection(requireDb(), "companies", companyId, "invoices");
const invoiceCostsCol = (companyId: string) =>
  collection(requireDb(), "companies", companyId, "invoice_costs");
const licenseRegistryCol = () => collection(requireDb(), "license_registry");
const licenseDocRef = (companyId: string) =>
  doc(requireDb(), "license_registry", companyId);
const salesConfigDocRef = () => doc(requireDb(), "platform_config", "sales");
const ownerAccountDocRef = (uid: string) =>
  doc(requireDb(), "owner_accounts", uid);

function generateInviteCode(): string {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = new Uint8Array(6);
  crypto.getRandomValues(bytes);
  return Array.from(bytes)
    .map((b) => alphabet[b % alphabet.length])
    .join("");
}

function randomId(prefix: string, len = 16): string {
  const hex = Array.from(crypto.getRandomValues(new Uint8Array(Math.ceil(len / 2))))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("")
    .slice(0, len);
  return `${prefix}_${hex}`;
}

function toMs(val: unknown): number {
  if (!val) return 0;
  if (typeof val === "number" && Number.isFinite(val)) return val;
  if (val instanceof Date) return val.getTime();
  if (typeof val === "object") {
    if ("toMillis" in val && typeof (val as Timestamp).toMillis === "function") {
      return (val as Timestamp).toMillis();
    }
    if ("seconds" in val && typeof (val as { seconds: unknown }).seconds === "number") {
      return (val as { seconds: number }).seconds * 1000;
    }
  }
  return 0;
}

function mapLicenseDoc(id: string, d: Record<string, unknown>): LicenseRecord {
  return {
    companyId: String(d.companyId || id),
    companyName: String(d.companyName || ""),
    ownerUid: String(d.ownerUid || ""),
    ownerEmail: String(d.ownerEmail || ""),
    ownerName: String(d.ownerName || ""),
    status: String(d.status || LicenseStatus.TRIAL),
    planType: String(d.planType || LicensePlans.TRIAL),
    trialStartedAtMs: toMs(d.createdAt),
    trialEndsAtMs: toMs(d.trialEndsAt),
    activatedAtMs: d.activatedAt ? toMs(d.activatedAt) : null,
    bankakRef: String(d.bankakRef || ""),
    amountPaidSdg: Number(d.amountPaidSdg || 0),
    notes: String(d.notes || ""),
    updatedAtMs: toMs(d.updatedAt),
  };
}

// ---------- Real-Time Observers ----------

export function observeUserCompanies(
  uid: string,
  onData: (items: UserCompanyMembership[]) => void,
  onError: (err: unknown) => void
): Unsubscribe {
  return onSnapshot(
    membershipsCol(uid),
    (snapshot) => {
      const list: UserCompanyMembership[] = snapshot.docs
        .map((d) => {
          const data = d.data();
          return {
            companyId: String(data.companyId || d.id),
            companyName: String(data.companyName || ""),
            role: String(data.role || CompanyRole.ADMIN),
            inviteCode: String(data.inviteCode || ""),
            ceoUid: String(data.ceoUid || ""),
            isActive: data.isActive !== false,
            joinedAt: data.joinedAt ?? null,
          };
        })
        .sort((a, b) => Number(b.isActive) - Number(a.isActive));
      onData(list);
    },
    onError
  );
}

export function observeCompany(
  companyId: string,
  onData: (company: CompanyDoc | null) => void,
  onPendingChange?: (hasPending: boolean) => void
): Unsubscribe {
  return onSnapshot(
    companyDocRef(companyId),
    { includeMetadataChanges: true },
    (snap) => {
      onPendingChange?.(snap.metadata.hasPendingWrites);
      if (!snap.exists()) {
        onData(null);
        return;
      }
      const d = snap.data();
      const rawRate = Number(d.exchangeRate || 0);
      const rawEgpRate = Number(d.egpExchangeRate || 0);
      const rawAlertDays = Math.round(Number(d.expiryAlertDays || 0));
      const clampedAlertDays =
        rawAlertDays >= 1 && rawAlertDays <= 365
          ? rawAlertDays
          : DEFAULT_EXPIRY_ALERT_DAYS;
      onData({
        id: snap.id,
        name: String(d.name || ""),
        inviteCode: String(d.inviteCode || ""),
        exchangeRate: rawRate > 0 ? rawRate : DEFAULT_USD_RATE,
        egpExchangeRate: rawEgpRate > 0 ? rawEgpRate : DEFAULT_EGP_RATE,
        baseCurrency: CurrencyCodes.normalizeForeign(String(d.baseCurrency || "USD")),
        currency: String(d.currency || "SDG"),
        expiryAlertDays: clampedAlertDays,
        ownerUid: String(d.ownerUid || ""),
        logoDataUrl: String(d.logoDataUrl || ""),
        primaryColorHex: String(d.primaryColorHex || ""),
        accentColorHex: String(d.accentColorHex || ""),
        bankakAccountNumber: String(d.bankakAccountNumber || ""),
        bankakAccountName: String(d.bankakAccountName || ""),
      });
    },
    () => onData(null)
  );
}

export function observeMembers(
  companyId: string,
  founderUid: string,
  onData: (members: CompanyMember[]) => void
): Unsubscribe {
  return onSnapshot(
    membersCol(companyId),
    (snapshot) => {
      const list: CompanyMember[] = snapshot.docs
        .map((d) => {
          const data = d.data();
          return {
            uid: String(data.uid || d.id),
            displayName: String(data.displayName || "أدمن"),
            email: String(data.email || ""),
            role: String(data.role || CompanyRole.ADMIN),
            isActive: data.isActive !== false,
            inviteCode: String(data.inviteCode || ""),
          };
        })
        .sort((a, b) => {
          const af = a.uid === founderUid ? 1 : 0;
          const bf = b.uid === founderUid ? 1 : 0;
          if (af !== bf) return bf - af;
          if (a.isActive !== b.isActive) return Number(b.isActive) - Number(a.isActive);
          return a.displayName.localeCompare(b.displayName, "ar");
        });
      onData(list);
    },
    () => onData([])
  );
}

export function observeProducts(
  companyId: string,
  onData: (products: CloudProductDoc[]) => void,
  onPendingChange?: (hasPending: boolean) => void
): Unsubscribe {
  return onSnapshot(
    productsCol(companyId),
    { includeMetadataChanges: true },
    (snapshot) => {
      onPendingChange?.(snapshot.metadata.hasPendingWrites);
      const list: CloudProductDoc[] = snapshot.docs
        .map((d) => {
          const data = d.data();
          return {
            docId: d.id,
            code: String(data.code || d.id),
            name: String(data.name || ""),
            category: String(data.category || "عام"),
            manualQty: Number(data.manualQty || 0),
            soldQty: Number(data.soldQty || 0),
            reorderLevel: Number(data.reorderLevel || 0),
            sellUsd: Number(data.sellUsd || 0),
            sellSdg: Number(data.sellSdg || 0),
            expiryDate: normalizeExpiryDate(String(data.expiryDate || "")),
            ceoUid: String(data.ceoUid || ""),
          };
        })
        .sort((a, b) => a.code.localeCompare(b.code));
      onData(list);
    },
    () => onData([])
  );
}

export function observeProductCosts(
  companyId: string,
  onData: (costs: Record<string, number>) => void
): Unsubscribe {
  return onSnapshot(
    productCostsCol(companyId),
    (snapshot) => {
      const map: Record<string, number> = {};
      snapshot.docs.forEach((d) => {
        const data = d.data();
        const key = String(data.code || d.id);
        const costUsd = Number(data.costUsd || 0);
        const legacy = Number(data.costEgp || 0);
        map[key] = costUsd > 0 ? costUsd : legacy;
      });
      onData(map);
    },
    () => onData({})
  );
}

export function observeProductCostDetails(
  companyId: string,
  onData: (costs: Record<string, ProductCostDetail>) => void
): Unsubscribe {
  return onSnapshot(
    productCostsCol(companyId),
    (snapshot) => {
      const map: Record<string, ProductCostDetail> = {};
      snapshot.docs.forEach((d) => {
        const data = d.data();
        const key = String(data.code || d.id);
        const costUsd = Number(data.costUsd || 0) || Number(data.costEgp || 0);
        const costCurrency = CurrencyCodes.normalizeForeign(String(data.costCurrency || "USD"));
        const rawAmount = Number(data.costAmount || 0);
        map[key] = {
          costUsd,
          costCurrency,
          costAmount: rawAmount > 0 ? rawAmount : costUsd,
        };
      });
      onData(map);
    },
    () => onData({})
  );
}

export function observeCustomers(
  companyId: string,
  onData: (customers: CustomerRecord[]) => void
): Unsubscribe {
  return onSnapshot(
    customersCol(companyId),
    (snapshot) => {
      const list: CustomerRecord[] = [];
      const seen = new Set<string>();
      snapshot.docs.forEach((d) => {
        const data = d.data();
        const name = String(data.name || "").trim();
        if (!data.isDeleted && name && !seen.has(name)) {
          seen.add(name);
          list.push({
            docId: d.id,
            name,
            phone: String(data.phone || ""),
          });
        }
      });
      list.sort((a, b) => a.name.localeCompare(b.name, "ar"));
      onData(list);
    },
    () => onData([])
  );
}

export function observeCustomerPayments(
  companyId: string,
  onData: (payments: CustomerPayment[]) => void,
  onPendingChange?: (hasPending: boolean) => void
): Unsubscribe {
  return onSnapshot(
    customerPaymentsCol(companyId),
    { includeMetadataChanges: true },
    (snapshot) => {
      onPendingChange?.(snapshot.metadata.hasPendingWrites);
      const list: CustomerPayment[] = snapshot.docs
        .map((d) => {
          const data = d.data();
          return {
            docId: d.id,
            customerName: String(data.customerName || ""),
            invoiceNo: data.invoiceNo ? String(data.invoiceNo) : undefined,
            amountUsd: Number(data.amountUsd || 0),
            amountSdg: Number(data.amountSdg || 0),
            paymentCurrency: (data.paymentCurrency === "SDG" ? "SDG" : "USD") as
              | "USD"
              | "SDG",
            exchangeRateUsed: Number(data.exchangeRateUsed || DEFAULT_USD_RATE),
            method: String(data.method || "نقدي"),
            bankakRef: data.bankakRef ? String(data.bankakRef) : undefined,
            note: data.note ? String(data.note) : undefined,
            date: String(data.date || ""),
            createdByUid: String(data.createdByUid || ""),
            createdByName: String(data.createdByName || ""),
            createdAt: data.createdAt ?? null,
          };
        })
        .sort((a, b) => {
          const dateCmp = b.date.localeCompare(a.date);
          if (dateCmp !== 0) return dateCmp;
          return (b.createdAt?.seconds ?? 0) - (a.createdAt?.seconds ?? 0);
        });
      onData(list);
    },
    () => onData([])
  );
}

export function observeInvoices(
  companyId: string,
  onData: (invoices: CloudInvoiceDoc[]) => void,
  onPendingChange?: (hasPending: boolean) => void
): Unsubscribe {
  return onSnapshot(
    invoicesCol(companyId),
    { includeMetadataChanges: true },
    (snapshot) => {
      onPendingChange?.(snapshot.metadata.hasPendingWrites);
      const list: CloudInvoiceDoc[] = snapshot.docs
        .map((d) => {
          const data = d.data();
          const snapRate = Number(data.exchangeRateSnapshot || 0) || DEFAULT_USD_RATE;
          const lines = Array.isArray(data.lines)
            ? data.lines.map((l: Record<string, unknown>) => {
                const unitSellSdg = Number(l.unitSellSdg || 0);
                const rawUsd = Number(l.unitSellUsd || 0);
                return {
                  code: String(l.code || ""),
                  name: String(l.name || ""),
                  qty: Number(l.qty || 0),
                  unitSellUsd: rawUsd > 0 ? rawUsd : snapRate > 0 ? unitSellSdg / snapRate : 0,
                  unitSellSdg,
                };
              })
            : [];
          const subtotalSdg = Number(data.subtotalSdg || 0);
          const netTotalSdg = Number(data.netTotalSdg || 0);
          const discountSdg = Number(data.discountSdg || 0);
          const refCurrency = CurrencyCodes.normalizeForeign(String(data.referenceCurrency || "USD"));
          const rawInvCurrency = String(data.invoiceCurrency || "").trim();
          const paymentStatus = String(data.paymentStatus || "نقدي");
          const invCurrency: AnyCurrency = rawInvCurrency
            ? CurrencyCodes.normalizeAny(rawInvCurrency)
            : paymentStatus === PaymentMethods.CREDIT
              ? refCurrency
              : CurrencyCodes.SDG;
          return {
            docId: d.id,
            invoiceNo: String(data.invoiceNo || ""),
            date: String(data.date || ""),
            customerName: String(data.customerName || ""),
            customerPhone: String(data.customerPhone || ""),
            paymentStatus,
            discountUsd: Number(data.discountUsd || 0) || (snapRate > 0 ? discountSdg / snapRate : 0),
            discountSdg,
            exchangeRateSnapshot: snapRate,
            invoiceType: String(data.invoiceType || InvoiceTypes.FINAL),
            lines,
            subtotalUsd: Number(data.subtotalUsd || 0) || (snapRate > 0 ? subtotalSdg / snapRate : 0),
            netTotalUsd: Number(data.netTotalUsd || 0) || (snapRate > 0 ? netTotalSdg / snapRate : 0),
            subtotalSdg,
            netTotalSdg,
            paidAmountUsd: Number(data.paidAmountUsd || 0),
            paidAmountSdg: Number(data.paidAmountSdg || 0),
            bankakRef: String(data.bankakRef || ""),
            invoiceCurrency: invCurrency,
            referenceCurrency: refCurrency,
            referenceRateSnapshot: Number(data.referenceRateSnapshot || 0),
            subtotalRef: Number(data.subtotalRef || 0),
            discountRef: Number(data.discountRef || 0),
            netTotalRef: Number(data.netTotalRef || 0),
            paidAmountRef: Number(data.paidAmountRef || 0),
            companyId: String(data.companyId || companyId),
            ceoUid: String(data.ceoUid || ""),
            createdByUid: String(data.createdByUid || ""),
            createdByName: String(data.createdByName || ""),
            isDeleted: data.isDeleted === true,
            deletedAt: data.deletedAt ?? null,
            deletedByName: data.deletedByName ?? null,
            createdAt: data.createdAt ?? null,
          };
        })
        .sort((a, b) => {
          const dateCmp = b.date.localeCompare(a.date);
          if (dateCmp !== 0) return dateCmp;
          const bSec = b.createdAt?.seconds ?? 0;
          const aSec = a.createdAt?.seconds ?? 0;
          if (bSec !== aSec) return bSec - aSec;
          return b.invoiceNo.localeCompare(a.invoiceNo);
        });
      onData(list);
    },
    () => onData([])
  );
}

export function observeInvoiceCosts(
  companyId: string,
  onData: (costs: Record<string, CloudInvoiceCostDoc>) => void
): Unsubscribe {
  return onSnapshot(
    invoiceCostsCol(companyId),
    (snapshot) => {
      const map: Record<string, CloudInvoiceCostDoc> = {};
      snapshot.docs.forEach((d) => {
        const data = d.data();
        const totalCostSdg = Number(data.totalCostSdg || 0);
        const netProfitSdg = Number(data.netProfitSdg || 0);
        map[d.id] = {
          docId: d.id,
          totalCostUsd: 0,
          netProfitUsd: 0,
          totalCostSdg,
          netProfitSdg,
        };
      });
      onData(map);
    },
    () => onData({})
  );
}

// ---------- License Registry & Founder Console (Zero-Trust) ----------

export function observeLicenseRecord(
  companyId: string,
  onData: (license: LicenseRecord | null) => void
): Unsubscribe {
  return onSnapshot(
    licenseDocRef(companyId),
    (snap) => {
      if (!snap.exists()) {
        onData(null);
        return;
      }
      onData(mapLicenseDoc(snap.id, snap.data()));
    },
    () => onData(null)
  );
}

export async function ensureLicenseExistsForCompany(params: {
  companyId: string;
  companyName: string;
  ownerUid: string;
  ownerEmail: string;
  ownerName: string;
}): Promise<void> {
  try {
    const existing = await getDoc(licenseDocRef(params.companyId));
    if (existing.exists()) return;
    const trialEnds = Timestamp.fromMillis(
      Date.now() + TRIAL_DURATION_DAYS * 24 * 60 * 60 * 1000
    );
    await setDoc(licenseDocRef(params.companyId), {
      companyId: params.companyId,
      companyName: params.companyName.trim().slice(0, 120) || "DentStock Company",
      ownerUid: params.ownerUid,
      ownerEmail: params.ownerEmail.slice(0, 180),
      ownerName: safeDisplayName(params.ownerName, params.ownerEmail),
      status: LicenseStatus.TRIAL,
      planType: LicensePlans.TRIAL,
      trialEndsAt: trialEnds,
      bankakRef: "",
      amountPaidSdg: 0,
      amountPaidUsd: 0,
      notes: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } catch {
    // Non-fatal if offline or already exists
  }
}

function safeMapLicenseDoc(
  id: string,
  d: Record<string, unknown>
): LicenseRecord | null {
  try {
    return mapLicenseDoc(id, d);
  } catch {
    return null;
  }
}

export function observeAllLicenses(
  onData: (items: LicenseRecord[]) => void,
  onError?: (err: unknown) => void
): Unsubscribe {
  return onSnapshot(
    licenseRegistryCol(),
    (snapshot) => {
      const list = snapshot.docs
        .map((d) => safeMapLicenseDoc(d.id, d.data() as Record<string, unknown>))
        .filter((x): x is LicenseRecord => x !== null)
        .sort((a, b) => b.updatedAtMs - a.updatedAtMs);
      onData(list);
    },
    (err) => {
      // Never wipe previously loaded companies on transient errors
      onError?.(err);
    }
  );
}

export async function fetchAllLicensesFromServer(): Promise<LicenseRecord[]> {
  const snapshot = await getDocsFromServer(licenseRegistryCol());
  return snapshot.docs
    .map((d) => safeMapLicenseDoc(d.id, d.data() as Record<string, unknown>))
    .filter((x): x is LicenseRecord => x !== null)
    .sort((a, b) => b.updatedAtMs - a.updatedAtMs);
}

export async function activateLicenseLifetime(params: {
  companyId: string;
  planType: string;
  bankakRef: string;
  amountPaidSdg: number;
  notes: string;
}): Promise<void> {
  await updateDoc(licenseDocRef(params.companyId), {
    status: LicenseStatus.ACTIVE,
    planType: params.planType,
    bankakRef: params.bankakRef.trim().slice(0, 80),
    amountPaidSdg: Math.max(0, params.amountPaidSdg),
    notes: params.notes.trim().slice(0, 500),
    activatedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function extendLicenseTrial(
  companyId: string,
  extraDays = 7
): Promise<void> {
  const snap = await getDoc(licenseDocRef(companyId));
  const currentEnd = snap.exists() ? toMs(snap.data().trialEndsAt) : Date.now();
  const base = Math.max(currentEnd, Date.now());
  const nextEnd = Timestamp.fromMillis(base + extraDays * 24 * 60 * 60 * 1000);
  await updateDoc(licenseDocRef(companyId), {
    status: LicenseStatus.TRIAL,
    planType: LicensePlans.TRIAL,
    trialEndsAt: nextEnd,
    updatedAt: serverTimestamp(),
  });
}

export async function setLicenseLocked(
  companyId: string,
  locked: boolean
): Promise<void> {
  await updateDoc(licenseDocRef(companyId), {
    status: locked ? LicenseStatus.LOCKED : LicenseStatus.ACTIVE,
    updatedAt: serverTimestamp(),
  });
}

function sortFounderMembers(list: CompanyMember[]): CompanyMember[] {
  return [...list].sort((a, b) => {
    const rank = (m: CompanyMember) => {
      if (m.role === CompanyRole.CEO) return 0;
      if (m.isActive) return 1;
      return 2;
    };
    const rDiff = rank(a) - rank(b);
    if (rDiff !== 0) return rDiff;
    return (a.displayName || a.email || a.uid).localeCompare(
      b.displayName || b.email || b.uid
    );
  });
}

export async function fetchCompanyMembersForFounder(
  companyId: string
): Promise<CompanyMember[]> {
  if (!companyId) return [];
  const snap = await getDocs(membersCol(companyId));
  const list: CompanyMember[] = snap.docs.map((d) => {
    const data = d.data() as Record<string, unknown>;
    return {
      uid: String(data.uid || d.id),
      displayName: String(data.displayName || ""),
      email: String(data.email || ""),
      role: String(data.role || CompanyRole.ADMIN),
      isActive: data.isActive !== false,
      inviteCode: String(data.inviteCode || ""),
    };
  });
  return sortFounderMembers(list);
}

export async function fetchAllCompanyTeamsForFounder(
  companyIds: string[]
): Promise<Record<string, CompanyMember[]>> {
  const uniqueIds = Array.from(new Set(companyIds.filter(Boolean)));
  const entries = await Promise.all(
    uniqueIds.map(async (cid) => {
      try {
        const members = await fetchCompanyMembersForFounder(cid);
        return [cid, members] as const;
      } catch {
        return [cid, [] as CompanyMember[]] as const;
      }
    })
  );
  const result: Record<string, CompanyMember[]> = {};
  for (const [cid, members] of entries) {
    result[cid] = members;
  }
  return result;
}

export async function deleteCompanyAsFounder(
  companyId: string,
  ownerUid: string
): Promise<void> {
  if (!companyId) throw new Error("معرّف الشركة غير صالح");
  const firestore = requireDb();

  const membersSnap = await getDocs(membersCol(companyId));
  const memberUids = new Set<string>();
  const inviteCodes = new Set<string>();

  membersSnap.docs.forEach((d) => {
    const data = d.data() as Record<string, unknown>;
    const uid = String(data.uid || d.id).trim();
    if (uid) memberUids.add(uid);
    const code = String(data.inviteCode || "").trim().toUpperCase();
    if (/^[A-Z0-9]{6}$/.test(code)) inviteCodes.add(code);
  });

  if (ownerUid) {
    memberUids.add(ownerUid);
  }

  let shouldDeleteOwnerAccount = false;
  if (ownerUid) {
    try {
      const ownerSnap = await getDoc(ownerAccountDocRef(ownerUid));
      if (
        ownerSnap.exists() &&
        String(ownerSnap.data().primaryCompanyId || "") === companyId
      ) {
        shouldDeleteOwnerAccount = true;
      }
    } catch {
      shouldDeleteOwnerAccount = false;
    }
  }

  const refsToDelete = [
    ...Array.from(memberUids).map((uid) =>
      doc(firestore, "companies", companyId, "members", uid)
    ),
    ...Array.from(memberUids).map((uid) =>
      doc(firestore, "user_memberships", uid, "companies", companyId)
    ),
    ...Array.from(inviteCodes).map((code) =>
      doc(firestore, "invite_codes", code)
    ),
    companyDocRef(companyId),
    licenseDocRef(companyId),
    ...(shouldDeleteOwnerAccount && ownerUid
      ? [ownerAccountDocRef(ownerUid)]
      : []),
  ];

  const CHUNK_SIZE = 400;
  for (let i = 0; i < refsToDelete.length; i += CHUNK_SIZE) {
    const batch = writeBatch(firestore);
    const chunk = refsToDelete.slice(i, i + CHUNK_SIZE);
    for (const ref of chunk) {
      batch.delete(ref);
    }
    await batch.commit();
  }
}

export function observePlatformSalesConfig(
  onData: (config: PlatformSalesConfig) => void
): Unsubscribe {
  return onSnapshot(
    salesConfigDocRef(),
    (snap) => {
      if (!snap.exists()) {
        onData({
          founderEmail: "abdallamoneer31@gmail.com",
          salesWhatsApp: "",
          bankakAccountName: "",
          bankakAccountNumber: "",
          announcementText: "",
        });
        return;
      }
      const d = snap.data();
      onData({
        founderEmail: String(d.founderEmail || "abdallamoneer31@gmail.com"),
        salesWhatsApp: String(d.salesWhatsApp || ""),
        bankakAccountName: String(d.bankakAccountName || ""),
        bankakAccountNumber: String(d.bankakAccountNumber || ""),
        announcementText: String(d.announcementText || ""),
      });
    },
    () =>
      onData({
        founderEmail: "abdallamoneer31@gmail.com",
        salesWhatsApp: "",
        bankakAccountName: "",
        bankakAccountNumber: "",
        announcementText: "",
      })
  );
}

export async function savePlatformSalesConfig(
  config: PlatformSalesConfig
): Promise<void> {
  await setDoc(
    salesConfigDocRef(),
    {
      founderEmail: config.founderEmail.trim() || "abdallamoneer31@gmail.com",
      salesWhatsApp: config.salesWhatsApp.trim().slice(0, 40),
      bankakAccountName: config.bankakAccountName.trim().slice(0, 120),
      bankakAccountNumber: config.bankakAccountNumber.trim().slice(0, 80),
      announcementText: config.announcementText.trim().slice(0, 300),
      updatedAt: serverTimestamp(),
    },
    { merge: true }
  );
}

export async function ensureOwnerAccountRecord(params: {
  uid: string;
  email: string;
  primaryCompanyId: string;
}): Promise<void> {
  if (!params.uid || !params.primaryCompanyId) return;
  try {
    const existing = await getDoc(ownerAccountDocRef(params.uid));
    if (existing.exists()) return;
    await setDoc(ownerAccountDocRef(params.uid), {
      ownerUid: params.uid,
      ownerEmail: params.email.trim().toLowerCase().slice(0, 180),
      primaryCompanyId: params.primaryCompanyId,
      createdAt: serverTimestamp(),
    });
  } catch {
    // Non-fatal if offline or already exists
  }
}

export async function canUserCreateAnotherCompany(params: {
  uid: string;
  isPlatformFounder: boolean;
  knownOwnedCompanyIds?: string[];
}): Promise<boolean> {
  if (params.isPlatformFounder) return true;
  try {
    const ownerSnap = await getDoc(ownerAccountDocRef(params.uid));
    const primaryCompanyId = ownerSnap.exists()
      ? String(ownerSnap.data().primaryCompanyId || "")
      : "";

    const ownedIds = new Set<string>();
    if (primaryCompanyId) ownedIds.add(primaryCompanyId);
    (params.knownOwnedCompanyIds || []).forEach((id) => {
      if (id) ownedIds.add(id);
    });
    if (ownedIds.size === 0) {
      const memSnap = await getDocs(membershipsCol(params.uid));
      memSnap.docs.forEach((d) => {
        if (String(d.data().ceoUid || "") === params.uid) {
          ownedIds.add(String(d.data().companyId || d.id));
        }
      });
    }

    if (ownedIds.size === 0) return true;

    const paidPlanIds = new Set<string>(LicensePlans.paidPlans.map((p) => p.id));
    for (const cid of ownedIds) {
      try {
        const licSnap = await getDoc(licenseDocRef(cid));
        if (licSnap.exists()) {
          const data = licSnap.data();
          const status = String(data.status || "");
          const plan = String(data.planType || "");
          if (status === LicenseStatus.ACTIVE && paidPlanIds.has(plan)) {
            return true;
          }
        }
      } catch {
        // Ignore single doc error
      }
    }
    return false;
  } catch {
    return (params.knownOwnedCompanyIds || []).length === 0;
  }
}

// ---------- Company Setup & Team Onboarding ----------

export async function createCompany(params: {
  uid: string;
  displayName?: string | null;
  email?: string | null;
  companyName: string;
  bankakAccountNumber?: string;
  bankakAccountName?: string;
  isPlatformFounder?: boolean;
}): Promise<UserCompanyMembership> {
  const firestore = requireDb();
  const trimmedName = params.companyName.trim().slice(0, 120);
  if (trimmedName.length < 2) {
    throw new Error("أدخل اسم الشركة أو الفرع (حرفين على الأقل)");
  }

  const ownerSnap = await getDoc(ownerAccountDocRef(params.uid));
  const hasOwnerDoc = ownerSnap.exists();
  const primaryCompanyId = hasOwnerDoc
    ? String(ownerSnap.data().primaryCompanyId || "")
    : "";

  if (!params.isPlatformFounder) {
    const memSnap = await getDocs(membershipsCol(params.uid));
    const existingOwnedIds = new Set<string>();
    if (primaryCompanyId) existingOwnedIds.add(primaryCompanyId);
    memSnap.docs.forEach((d) => {
      if (String(d.data().ceoUid || "") === params.uid) {
        existingOwnedIds.add(String(d.data().companyId || d.id));
      }
    });
    if (existingOwnedIds.size > 0) {
      const firstId = primaryCompanyId || Array.from(existingOwnedIds)[0];
      if (!hasOwnerDoc) {
        await ensureOwnerAccountRecord({
          uid: params.uid,
          email: params.email || "",
          primaryCompanyId: firstId,
        });
      }
      const licSnap = await getDoc(licenseDocRef(firstId));
      const paidPlanIds = new Set<string>(LicensePlans.paidPlans.map((p) => p.id));
      const status = licSnap.exists() ? String(licSnap.data().status || "") : "";
      const plan = licSnap.exists() ? String(licSnap.data().planType || "") : "";
      if (!(status === LicenseStatus.ACTIVE && paidPlanIds.has(plan))) {
        throw new Error(
          "يُسمح بإنشاء شركة واحدة فقط لكل بريد إلكتروني خلال الفترة التجريبية. لإضافة فروع أو شركات أخرى، يرجى تفعيل الاشتراك المدفوع."
        );
      }
    }
  }

  let inviteCode = generateInviteCode();
  for (let i = 0; i < 8; i++) {
    const existing = await getDoc(doc(inviteCodesCol(), inviteCode));
    if (!existing.exists()) break;
    inviteCode = generateInviteCode();
  }

  const companyId = randomId("cmp", 16);
  const memberName = safeDisplayName(params.displayName, params.email);
  const batch = writeBatch(firestore);
  const trimmedBankakNo = (params.bankakAccountNumber || "").trim().slice(0, 60);
  const trimmedBankakName = (params.bankakAccountName || "").trim().slice(0, 120);

  batch.set(doc(companiesCol(), companyId), {
    name: trimmedName,
    inviteCode,
    exchangeRate: DEFAULT_USD_RATE,
    egpExchangeRate: DEFAULT_EGP_RATE,
    baseCurrency: CurrencyCodes.USD,
    currency: "SDG",
    expiryAlertDays: DEFAULT_EXPIRY_ALERT_DAYS,
    ownerUid: params.uid,
    ...(trimmedBankakNo ? { bankakAccountNumber: trimmedBankakNo } : {}),
    ...(trimmedBankakName ? { bankakAccountName: trimmedBankakName } : {}),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(inviteCodesCol(), inviteCode), {
    companyId,
    companyName: trimmedName,
    ownerUid: params.uid,
    isActive: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(membersCol(companyId), params.uid), {
    uid: params.uid,
    displayName: memberName,
    email: (params.email ?? "").slice(0, 180),
    role: CompanyRole.ADMIN,
    isActive: true,
    inviteCode,
    joinedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(membershipsCol(params.uid), companyId), {
    companyId,
    companyName: trimmedName,
    role: CompanyRole.ADMIN,
    inviteCode,
    ceoUid: params.uid,
    isActive: true,
    joinedAt: serverTimestamp(),
  });
  batch.set(licenseDocRef(companyId), {
    companyId,
    companyName: trimmedName,
    ownerUid: params.uid,
    ownerEmail: (params.email ?? "").slice(0, 180),
    ownerName: memberName,
    status: LicenseStatus.TRIAL,
    planType: LicensePlans.TRIAL,
    trialEndsAt: Timestamp.fromMillis(
      Date.now() + TRIAL_DURATION_DAYS * 24 * 60 * 60 * 1000
    ),
    bankakRef: "",
    amountPaidSdg: 0,
    amountPaidUsd: 0,
    notes: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  if (!hasOwnerDoc) {
    batch.set(ownerAccountDocRef(params.uid), {
      ownerUid: params.uid,
      ownerEmail: (params.email ?? "").trim().toLowerCase().slice(0, 180),
      primaryCompanyId: companyId,
      createdAt: serverTimestamp(),
    });
  }

  await batch.commit();

  return {
    companyId,
    companyName: trimmedName,
    role: CompanyRole.ADMIN,
    inviteCode,
    ceoUid: params.uid,
    isActive: true,
  };
}

export async function joinCompanyByInviteCode(params: {
  uid: string;
  displayName?: string | null;
  email?: string | null;
  rawCode: string;
}): Promise<UserCompanyMembership> {
  const firestore = requireDb();
  const code = params.rawCode.trim().toUpperCase();
  if (!/^[A-Z0-9]{6}$/.test(code)) {
    throw new Error("أدخل كود الشركة المكون من 6 أحرف أو أرقام");
  }

  const inviteSnap = await getDoc(doc(inviteCodesCol(), code));
  if (!inviteSnap.exists()) {
    throw new Error("invite_not_found");
  }
  const invite = inviteSnap.data();
  if (!invite.isActive) {
    throw new Error("invite_inactive");
  }

  const companyId = String(invite.companyId);
  const companyName = String(invite.companyName || "");
  const ownerUid = String(invite.ownerUid || "");

  const existingMember = await getDoc(doc(membersCol(companyId), params.uid));
  if (existingMember.exists()) {
    const member = existingMember.data();
    if (member.isActive === false) {
      throw new Error("account_deactivated");
    }
    return {
      companyId,
      companyName,
      role: String(member.role || CompanyRole.ADMIN),
      inviteCode: code,
      ceoUid: ownerUid,
      isActive: true,
    };
  }

  const memberName = safeDisplayName(params.displayName, params.email);
  const batch = writeBatch(firestore);
  batch.set(doc(membersCol(companyId), params.uid), {
    uid: params.uid,
    displayName: memberName,
    email: (params.email ?? "").slice(0, 180),
    role: CompanyRole.ADMIN,
    isActive: true,
    inviteCode: code,
    joinedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(membershipsCol(params.uid), companyId), {
    companyId,
    companyName,
    role: CompanyRole.ADMIN,
    inviteCode: code,
    ceoUid: ownerUid,
    isActive: true,
    joinedAt: serverTimestamp(),
  });
  await batch.commit();

  return {
    companyId,
    companyName,
    role: CompanyRole.ADMIN,
    inviteCode: code,
    ceoUid: ownerUid,
    isActive: true,
  };
}

// ---------- Admin Mutations ----------

export async function updateExchangeRate(companyId: string, newRate: number) {
  await updateDoc(companyDocRef(companyId), {
    exchangeRate: newRate,
    updatedAt: serverTimestamp(),
  });
}

export async function updateEgpExchangeRate(companyId: string, newRate: number) {
  await updateDoc(companyDocRef(companyId), {
    egpExchangeRate: newRate,
    updatedAt: serverTimestamp(),
  });
}

export async function updateBaseCurrency(companyId: string, baseCurrency: ForeignCurrency) {
  await updateDoc(companyDocRef(companyId), {
    baseCurrency: CurrencyCodes.normalizeForeign(baseCurrency),
    updatedAt: serverTimestamp(),
  });
}

export async function updateExpiryAlertDays(companyId: string, days: number) {
  const clamped = Math.max(1, Math.min(365, Math.round(days)));
  await updateDoc(companyDocRef(companyId), {
    expiryAlertDays: clamped,
    updatedAt: serverTimestamp(),
  });
}

export async function setInviteCodeActive(inviteCode: string, isActive: boolean) {
  await updateDoc(doc(inviteCodesCol(), inviteCode), {
    isActive,
    updatedAt: serverTimestamp(),
  });
}

export async function getInviteCodeActive(inviteCode: string): Promise<boolean> {
  try {
    const snap = await getDoc(doc(inviteCodesCol(), inviteCode));
    return snap.exists() ? snap.data().isActive !== false : true;
  } catch {
    return true;
  }
}

export async function setMemberActive(
  companyId: string,
  memberUid: string,
  isActive: boolean
) {
  const batch = writeBatch(requireDb());
  batch.update(doc(membersCol(companyId), memberUid), {
    isActive,
    updatedAt: serverTimestamp(),
  });
  batch.update(doc(membershipsCol(memberUid), companyId), {
    isActive,
  });
  await batch.commit();
}

export async function saveProduct(params: {
  companyId: string;
  ceoUid: string;
  isNew: boolean;
  code: string;
  name: string;
  category: string;
  manualQty: number;
  reorderLevel: number;
  costUsd: number;
  costCurrency?: ForeignCurrency;
  costAmount?: number;
  sellUsd: number;
  sellSdgOverride?: number;
  expiryDate?: string;
  exchangeRate: number;
}) {
  const docId = await safeId(params.code, "P");
  const batch = writeBatch(requireDb());
  const safeRate = params.exchangeRate > 0 ? params.exchangeRate : DEFAULT_USD_RATE;
  const sellSdg = Math.max(0, params.sellSdgOverride ?? (params.sellUsd * safeRate));
  const sellUsd = params.sellUsd > 0 ? params.sellUsd : safeRate > 0 ? sellSdg / safeRate : 0;
  const costUsd = Math.max(0, params.costUsd);
  const costCurrency = CurrencyCodes.normalizeForeign(params.costCurrency ?? "USD");
  const costAmount = Math.max(0, params.costAmount ?? costUsd);
  const normExpiry = normalizeExpiryDate(params.expiryDate);

  if (params.isNew) {
    batch.set(doc(productsCol(params.companyId), docId), {
      code: docId,
      name: params.name.trim().slice(0, 160),
      category: params.category.trim().slice(0, 80) || "عام",
      manualQty: Math.max(0, Math.round(params.manualQty)),
      soldQty: 0,
      reorderLevel: Math.max(0, Math.round(params.reorderLevel)),
      sellUsd,
      sellSdg,
      expiryDate: normExpiry,
      ceoUid: params.ceoUid,
      updatedAt: serverTimestamp(),
    });
  } else {
    batch.update(doc(productsCol(params.companyId), docId), {
      name: params.name.trim().slice(0, 160),
      category: params.category.trim().slice(0, 80) || "عام",
      manualQty: Math.max(0, Math.round(params.manualQty)),
      reorderLevel: Math.max(0, Math.round(params.reorderLevel)),
      sellUsd,
      sellSdg,
      expiryDate: normExpiry,
      updatedAt: serverTimestamp(),
    });
  }

  batch.set(doc(productCostsCol(params.companyId), docId), {
    code: docId,
    costUsd,
    costEgp: costUsd,
    costCurrency,
    costAmount,
    ceoUid: params.ceoUid,
    updatedAt: serverTimestamp(),
  });

  await batch.commit();
}

export async function batchUpdateProductCosts(params: {
  companyId: string;
  ceoUid: string;
  updates: Array<{
    code: string;
    costUsd: number;
    costCurrency: ForeignCurrency;
    costAmount: number;
  }>;
}): Promise<number> {
  if (params.updates.length === 0) return 0;
  const CHUNK_SIZE = 400;
  for (let i = 0; i < params.updates.length; i += CHUNK_SIZE) {
    const batch = writeBatch(requireDb());
    const chunk = params.updates.slice(i, i + CHUNK_SIZE);
    for (const u of chunk) {
      const docId = await safeId(u.code, "P");
      const costUsd = Math.max(0, u.costUsd);
      const costCurrency = CurrencyCodes.normalizeForeign(u.costCurrency);
      const costAmount = Math.max(0, u.costAmount);
      batch.set(doc(productCostsCol(params.companyId), docId), {
        code: docId,
        costUsd,
        costEgp: costUsd,
        costCurrency,
        costAmount,
        ceoUid: params.ceoUid,
        updatedAt: serverTimestamp(),
      });
    }
    await batch.commit();
  }
  return params.updates.length;
}

export async function deleteProduct(companyId: string, code: string) {
  const docId = await safeId(code, "P");
  const batch = writeBatch(requireDb());
  batch.delete(doc(productsCol(companyId), docId));
  batch.delete(doc(productCostsCol(companyId), docId));
  await batch.commit();
}

export async function addCustomer(params: {
  companyId: string;
  ceoUid: string;
  uid: string;
  name: string;
  phone?: string;
}) {
  const trimmed = params.name.trim().slice(0, 160);
  if (!trimmed) throw new Error("أدخل اسم العميل");
  const custId = await safeId(trimmed, "cust");
  await setDoc(doc(customersCol(params.companyId), custId), {
    name: trimmed,
    phone: (params.phone ?? "").trim().slice(0, 40),
    createdByUid: params.uid,
    ceoUid: params.ceoUid,
    isDeleted: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function updateCustomerPhone(params: {
  companyId: string;
  customerDocId: string;
  phone: string;
}) {
  await updateDoc(doc(customersCol(params.companyId), params.customerDocId), {
    phone: params.phone.trim().slice(0, 40),
    updatedAt: serverTimestamp(),
  });
}

export async function addCustomerPayment(params: {
  companyId: string;
  ceoUid: string;
  createdByUid: string;
  createdByName: string;
  customerName: string;
  invoiceNo?: string;
  amountUsd: number;
  amountSdg: number;
  paymentCurrency: "USD" | "SDG";
  exchangeRateUsed: number;
  method: string;
  bankakRef?: string;
  note?: string;
}) {
  const paymentId = `pay_${Date.now()}_${randomId("p", 6).slice(2)}`;
  await setDoc(doc(customerPaymentsCol(params.companyId), paymentId), {
    customerName: params.customerName.trim().slice(0, 160),
    ...(params.invoiceNo?.trim()
      ? { invoiceNo: params.invoiceNo.trim().slice(0, 40) }
      : {}),
    amountUsd: Math.max(0.01, params.amountUsd),
    amountSdg: Math.max(0, params.amountSdg),
    paymentCurrency: params.paymentCurrency,
    exchangeRateUsed: Math.max(0.01, params.exchangeRateUsed),
    method: params.method.trim().slice(0, 40) || "نقدي",
    ...(params.bankakRef?.trim()
      ? { bankakRef: params.bankakRef.trim().slice(0, 80) }
      : {}),
    ...(params.note?.trim()
      ? { note: params.note.trim().slice(0, 300) }
      : {}),
    date: todayString(),
    ceoUid: params.ceoUid,
    createdByUid: params.createdByUid,
    createdByName: safeDisplayName(params.createdByName, null),
    createdAt: serverTimestamp(),
  });
}

export async function deleteCustomerPayment(
  companyId: string,
  paymentDocId: string
) {
  await deleteDoc(doc(customerPaymentsCol(companyId), paymentDocId));
}

export async function createInvoice(params: {
  companyId: string;
  ceoUid: string;
  createdByUid: string;
  createdByName: string;
  invoiceNo: string;
  customerName: string;
  customerPhone: string;
  paymentStatus: string;
  discountUsd: number;
  paidAmountUsd: number;
  bankakRef: string;
  exchangeRate: number;
  egpRate?: number;
  invoiceCurrency?: AnyCurrency;
  referenceCurrency?: ForeignCurrency;
  cart: CartItem[];
  invoiceType: string;
}): Promise<string> {
  const firestore = requireDb();
  const isProforma = params.invoiceType === InvoiceTypes.PROFORMA;
  const invoiceId = `inv_${Date.now()}_${randomId("x", 6).slice(2)}`;
  const safeName = safeDisplayName(params.createdByName, null);
  const safeRate = params.exchangeRate > 0 ? params.exchangeRate : DEFAULT_USD_RATE;
  const safeEgpRate = params.egpRate && params.egpRate > 0 ? params.egpRate : DEFAULT_EGP_RATE;
  const refCurrency = CurrencyCodes.normalizeForeign(params.referenceCurrency ?? "USD");
  const invCurrency = CurrencyCodes.normalizeAny(params.invoiceCurrency ?? "SDG");
  const refRate = CurrencyCodes.rateFor(refCurrency, safeRate, safeEgpRate);

  const subtotalSdg = params.cart.reduce((sum, item) => {
    const unitSdg = item.product.sellSdg > 0 ? item.product.sellSdg : item.product.sellUsd * safeRate;
    return sum + unitSdg * item.qty;
  }, 0);
  const discountUsd = Math.max(0, params.discountUsd);
  const discountSdg = discountUsd * safeRate;
  const netTotalSdg = Math.max(0, subtotalSdg - discountSdg);
  const subtotalUsd = safeRate > 0 ? subtotalSdg / safeRate : 0;
  const netTotalUsd = safeRate > 0 ? netTotalSdg / safeRate : 0;
  const paidUsd = Math.min(netTotalUsd, Math.max(0, params.paidAmountUsd));
  const paidAmountSdg = paidUsd * safeRate;

  const subtotalRef = refRate > 0 ? subtotalSdg / refRate : 0;
  const discountRef = refRate > 0 ? discountSdg / refRate : 0;
  const netTotalRef = refRate > 0 ? netTotalSdg / refRate : 0;
  const paidAmountRef = refRate > 0 ? paidAmountSdg / refRate : 0;

  const totalCostSdg = params.cart.reduce((sum, item) => {
    const amount = item.product.costAmount > 0 ? item.product.costAmount : item.product.costUsd;
    const unitCostSdg = item.product.costCurrency === "EGP" ? amount * safeEgpRate : amount * safeRate;
    return sum + unitCostSdg * item.qty;
  }, 0);
  const netProfitSdg = netTotalSdg - totalCostSdg;

  const lineDocIds = await Promise.all(
    params.cart.map((item) => safeId(item.product.code, "P"))
  );

  const cloudLines = params.cart.map((item, idx) => {
    const unitSdg = item.product.sellSdg > 0 ? item.product.sellSdg : item.product.sellUsd * safeRate;
    return {
      code: lineDocIds[idx],
      name: item.product.name.trim().slice(0, 160),
      qty: item.qty,
      unitSellUsd: safeRate > 0 ? unitSdg / safeRate : 0,
      unitSellSdg: unitSdg,
    };
  });

  const invoicePayload = {
    invoiceNo: params.invoiceNo.slice(0, 40),
    date: todayString(),
    customerName: params.customerName.trim().slice(0, 160),
    customerPhone: params.customerPhone.trim().slice(0, 40),
    paymentStatus: params.paymentStatus.slice(0, 40),
    discountSdg,
    discountUsd,
    exchangeRateSnapshot: safeRate,
    invoiceCurrency: invCurrency,
    referenceCurrency: refCurrency,
    referenceRateSnapshot: refRate,
    subtotalRef,
    discountRef,
    netTotalRef,
    paidAmountRef,
    invoiceType: isProforma ? InvoiceTypes.PROFORMA : InvoiceTypes.FINAL,
    lines: cloudLines,
    subtotalSdg: Math.max(0, subtotalSdg),
    netTotalSdg: Math.max(0, netTotalSdg),
    subtotalUsd: Math.max(0, subtotalUsd),
    netTotalUsd: Math.max(0, netTotalUsd),
    paidAmountUsd: paidUsd,
    paidAmountSdg,
    bankakRef: params.bankakRef.trim().slice(0, 80),
    companyId: params.companyId,
    ceoUid: params.ceoUid,
    createdByUid: params.createdByUid,
    createdByName: safeName,
    isDeleted: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  const costPayload = {
    totalCostSdg: Math.max(0, totalCostSdg),
    netProfitSdg,
    ceoUid: params.ceoUid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  const commitOfflineBatch = async () => {
    const batch = writeBatch(firestore);
    if (!isProforma) {
      for (let i = 0; i < params.cart.length; i++) {
        batch.update(doc(productsCol(params.companyId), lineDocIds[i]), {
          soldQty: increment(params.cart[i].qty),
          updatedAt: serverTimestamp(),
        });
      }
    }
    batch.set(doc(invoicesCol(params.companyId), invoiceId), invoicePayload);
    batch.set(doc(invoiceCostsCol(params.companyId), invoiceId), costPayload);
    await batch.commit();
  };

  if (typeof navigator !== "undefined" && !navigator.onLine) {
    await commitOfflineBatch();
    return params.invoiceNo;
  }

  try {
    await runTransaction(firestore, async (tx) => {
      const productUpdates: Array<{ ref: ReturnType<typeof doc>; nextSold: number }> = [];

      if (!isProforma) {
        for (let i = 0; i < params.cart.length; i++) {
          const item = params.cart[i];
          const ref = doc(productsCol(params.companyId), lineDocIds[i]);
          const snap = await tx.get(ref);
          if (!snap.exists()) {
            throw new Error(
              `insufficient_stock: الصنف ${item.product.name} غير موجود في المخزون`
            );
          }
          const data = snap.data();
          const manualQty = Number(data.manualQty || 0);
          const soldQty = Number(data.soldQty || 0);
          const available = Math.max(0, manualQty - soldQty);
          if (item.qty > available) {
            throw new Error(
              `insufficient_stock: الكمية المتوفرة من ${item.product.name} هي ${available} فقط`
            );
          }
          productUpdates.push({ ref, nextSold: soldQty + item.qty });
        }
      }

      for (const u of productUpdates) {
        tx.update(u.ref, {
          soldQty: u.nextSold,
          updatedAt: serverTimestamp(),
        });
      }

      tx.set(doc(invoicesCol(params.companyId), invoiceId), invoicePayload);
      tx.set(doc(invoiceCostsCol(params.companyId), invoiceId), costPayload);
    });
  } catch (err) {
    const msg = err instanceof Error ? err.message : "";
    if (msg.includes("insufficient_stock")) throw err;
    // If network dropped mid-flight, persist safely offline using atomic batch + increment
    await commitOfflineBatch();
  }

  return params.invoiceNo;
}

export async function updateCompanySettings(params: {
  companyId: string;
  inviteCode: string;
  updatedByUid: string;
  companyName: string;
  bankakAccountNumber: string;
  bankakAccountName: string;
}): Promise<void> {
  const firestore = requireDb();
  const trimmedName = params.companyName.trim().slice(0, 120);
  if (trimmedName.length < 2) {
    throw new Error("أدخل اسم الشركة (حرفين على الأقل)");
  }
  const batch = writeBatch(firestore);
  batch.update(companyDocRef(params.companyId), {
    name: trimmedName,
    bankakAccountNumber: params.bankakAccountNumber.trim().slice(0, 60),
    bankakAccountName: params.bankakAccountName.trim().slice(0, 120),
    updatedAt: serverTimestamp(),
  });
  if (params.inviteCode.length === 6) {
    batch.update(doc(inviteCodesCol(), params.inviteCode), {
      companyName: trimmedName,
      updatedAt: serverTimestamp(),
    });
  }
  if (params.updatedByUid) {
    batch.update(doc(membershipsCol(params.updatedByUid), params.companyId), {
      companyName: trimmedName,
    });
  }
  await batch.commit();
}

export async function convertProformaToFinal(params: {
  companyId: string;
  invoice: Invoice;
  newInvoiceNo: string;
  paymentStatus: string;
  bankakRef?: string;
}): Promise<string> {
  const firestore = requireDb();
  const docId = params.invoice.docId;
  if (!docId) throw new Error("تعذر تحديد معرف الفاتورة على الخادم");

  const prodIds = await Promise.all(
    params.invoice.lines.map((l) => safeId(l.code, "P"))
  );

  await runTransaction(firestore, async (tx) => {
    const productUpdates: Array<{ ref: ReturnType<typeof doc>; nextSold: number }> = [];

    for (let i = 0; i < params.invoice.lines.length; i++) {
      const line = params.invoice.lines[i];
      const ref = doc(productsCol(params.companyId), prodIds[i]);
      const snap = await tx.get(ref);
      if (!snap.exists()) {
        throw new Error(`insufficient_stock: الصنف ${line.name} غير موجود في المخزون`);
      }
      const data = snap.data();
      const manualQty = Number(data.manualQty || 0);
      const soldQty = Number(data.soldQty || 0);
      const available = Math.max(0, manualQty - soldQty);
      if (line.qty > available) {
        throw new Error(
          `insufficient_stock: الكمية المتوفرة من ${line.name} هي ${available} فقط (المطلوب ${line.qty})`
        );
      }
      productUpdates.push({ ref, nextSold: soldQty + line.qty });
    }

    for (const u of productUpdates) {
      tx.update(u.ref, {
        soldQty: u.nextSold,
        updatedAt: serverTimestamp(),
      });
    }

    const trimmedRef = (params.bankakRef || "").trim().slice(0, 80);
    const nextCurrency: AnyCurrency =
      params.invoice.invoiceCurrency === CurrencyCodes.SDG &&
      params.paymentStatus !== PaymentMethods.CREDIT
        ? CurrencyCodes.SDG
        : CurrencyCodes.USD;
    tx.update(doc(invoicesCol(params.companyId), docId), {
      invoiceNo: params.newInvoiceNo.slice(0, 40),
      date: todayString(),
      paymentStatus: params.paymentStatus.slice(0, 40),
      invoiceCurrency: nextCurrency,
      invoiceType: InvoiceTypes.FINAL,
      ...(trimmedRef ? { bankakRef: trimmedRef } : {}),
      updatedAt: serverTimestamp(),
    });
  });

  return params.newInvoiceNo;
}

export async function updateInvoicePaymentStatus(
  companyId: string,
  invoiceDocId: string,
  newStatus: string,
  _referenceCurrency: ForeignCurrency = "USD"
) {
  const nextCurrency: AnyCurrency = CurrencyCodes.USD;
  await updateDoc(doc(invoicesCol(companyId), invoiceDocId), {
    paymentStatus: newStatus.slice(0, 40),
    invoiceCurrency: nextCurrency,
    updatedAt: serverTimestamp(),
  });
}

export async function updateInvoiceCurrency(
  companyId: string,
  invoiceDocId: string,
  newCurrency: AnyCurrency
) {
  const norm = CurrencyCodes.normalizeAny(newCurrency);
  if (norm !== CurrencyCodes.SDG) {
    await updateDoc(doc(invoicesCol(companyId), invoiceDocId), {
      invoiceCurrency: norm,
      referenceCurrency: norm,
      updatedAt: serverTimestamp(),
    });
  } else {
    await updateDoc(doc(invoicesCol(companyId), invoiceDocId), {
      invoiceCurrency: norm,
      updatedAt: serverTimestamp(),
    });
  }
}

export async function softDeleteInvoice(params: {
  companyId: string;
  invoiceDocId: string;
  deletedByUid: string;
  deletedByName: string;
}) {
  await updateDoc(doc(invoicesCol(params.companyId), params.invoiceDocId), {
    isDeleted: true,
    deletedAt: serverTimestamp(),
    deletedByUid: params.deletedByUid,
    deletedByName: safeDisplayName(params.deletedByName, null),
    updatedAt: serverTimestamp(),
  });
}

export async function restoreInvoice(companyId: string, invoiceDocId: string) {
  await updateDoc(doc(invoicesCol(companyId), invoiceDocId), {
    isDeleted: false,
    restoredAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function permanentlyDeleteInvoiceAndRestoreStock(params: {
  companyId: string;
  invoice: Invoice;
}) {
  const firestore = requireDb();
  const docId = params.invoice.docId;
  if (!docId) return;

  const prodIds = await Promise.all(
    params.invoice.lines.map((l) => safeId(l.code, "P"))
  );

  await runTransaction(firestore, async (tx) => {
    if (params.invoice.isFinal && !params.invoice.isDeleted) {
      for (let i = 0; i < params.invoice.lines.length; i++) {
        const line = params.invoice.lines[i];
        const ref = doc(productsCol(params.companyId), prodIds[i]);
        const snap = await tx.get(ref);
        if (snap.exists()) {
          const soldQty = Number(snap.data().soldQty || 0);
          tx.update(ref, {
            soldQty: Math.max(0, soldQty - line.qty),
            updatedAt: serverTimestamp(),
          });
        }
      }
    }
    tx.delete(doc(invoicesCol(params.companyId), docId));
    tx.delete(doc(invoiceCostsCol(params.companyId), docId));
  });
}
