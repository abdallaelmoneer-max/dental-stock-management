import { useCallback, useEffect, useMemo, useState } from "react";
import {
  activateLicenseLifetime as repoActivateLicense,
  addCustomer as repoAddCustomer,
  addCustomerPayment as repoAddCustomerPayment,
  batchUpdateProductCosts as repoBatchUpdateProductCosts,
  convertProformaToFinal as repoConvertProforma,
  createInvoice as repoCreateInvoice,
  deleteCompanyAsFounder as repoDeleteCompanyAsFounder,
  deleteCustomerPayment as repoDeleteCustomerPayment,
  deleteProduct as repoDeleteProduct,
  ensureLicenseExistsForCompany,
  ensureOwnerAccountRecord,
  extendLicenseTrial as repoExtendTrial,
  fetchAllCompanyTeamsForFounder,
  fetchAllLicensesFromServer,
  getInviteCodeActive,
  observeAllLicenses,
  observeCompany,
  observeCustomerPayments,
  observeCustomers,
  observeInvoiceCosts,
  observeInvoices,
  observeLicenseRecord,
  observeMembers,
  observePlatformSalesConfig,
  observeProductCostDetails,
  observeProducts,
  restoreInvoice as repoRestoreInvoice,
  savePlatformSalesConfig as repoSaveSalesConfig,
  saveProduct as repoSaveProduct,
  setInviteCodeActive as repoSetInviteActive,
  setLicenseLocked as repoSetLicenseLocked,
  setMemberActive as repoSetMemberActive,
  softDeleteInvoice as repoSoftDeleteInvoice,
  updateBaseCurrency as repoUpdateBaseCurrency,
  updateCompanySettings as repoUpdateCompanySettings,
  updateCustomerPhone as repoUpdateCustomerPhone,
  updateEgpExchangeRate as repoUpdateEgpRate,
  updateExchangeRate as repoUpdateRate,
  updateExpiryAlertDays as repoUpdateExpiryAlertDays,
  updateInvoiceCurrency as repoUpdateInvoiceCurrency,
  updateInvoicePaymentStatus as repoUpdatePaymentStatus,
} from "../lib/repository";
import { friendlyCloudErrorAr } from "../lib/errors";
import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_EXPIRY_ALERT_DAYS,
  DEFAULT_USD_RATE,
  fmtNum,
  formatTimestampLabel,
  FOUNDER_EMAIL,
  getCurrentQty,
  getExpiryStatus,
  InvoiceFilters,
  InvoiceTypes,
  isLicenseBlocked,
  normalizeExpiryDate,
  PaymentMethods,
  StockStatus,
  type AnyCurrency,
  type AppTab,
  type CartItem,
  type CloudInvoiceCostDoc,
  type CloudInvoiceDoc,
  type CloudProductDoc,
  type CompanyMember,
  type CustomerDebtSummary,
  type CustomerPayment,
  type CustomerRecord,
  type ForeignCurrency,
  type Invoice,
  type LicenseRecord,
  type PlatformSalesConfig,
  type Product,
  type ProductCostDetail,
  type UserCompanyMembership,
} from "../types/models";

interface UseWorkspaceParams {
  membership: UserCompanyMembership;
  userUid: string;
  userEmail: string;
  userDisplayName: string;
  onToast: (msg: string, tone?: "info" | "success" | "error") => void;
}

export function useWorkspace({
  membership,
  userUid,
  userEmail,
  userDisplayName,
  onToast,
}: UseWorkspaceParams) {
  const companyId = membership.companyId;
  const ceoUid = membership.ceoUid;

  const [isLoading, setIsLoading] = useState(true);
  const [selectedTab, setSelectedTab] = useState<AppTab>("DASHBOARD");
  const [previousTab, setPreviousTab] = useState<AppTab>("DASHBOARD");

  const [isOnline, setIsOnline] = useState(
    typeof navigator !== "undefined" ? navigator.onLine : true
  );
  const [pendingFlags, setPendingFlags] = useState({
    company: false,
    products: false,
    invoices: false,
    payments: false,
  });
  const hasPendingWrites =
    pendingFlags.company ||
    pendingFlags.products ||
    pendingFlags.invoices ||
    pendingFlags.payments;

  const [companyName, setCompanyName] = useState(membership.companyName);
  const [inviteCode, setInviteCode] = useState(membership.inviteCode);
  const [isInviteCodeActive, setIsInviteCodeActive] = useState(true);
  const [exchangeRate, setExchangeRate] = useState(DEFAULT_USD_RATE);
  const [egpExchangeRate, setEgpExchangeRate] = useState(DEFAULT_EGP_RATE);
  const [baseCurrency, setBaseCurrency] = useState<ForeignCurrency>("USD");
  const [expiryAlertDays, setExpiryAlertDays] = useState<number>(DEFAULT_EXPIRY_ALERT_DAYS);
  const [proformaCurrency, setProformaCurrency] = useState<AnyCurrency>("USD");
  const [founderUid, setFounderUid] = useState(membership.ceoUid);
  const [logoDataUrl, setLogoDataUrl] = useState("");
  const [primaryColorHex, setPrimaryColorHex] = useState("");
  const [accentColorHex, setAccentColorHex] = useState("");
  const [bankakAccountNumber, setBankakAccountNumber] = useState("");
  const [bankakAccountName, setBankakAccountName] = useState("");

  const [rawProducts, setRawProducts] = useState<CloudProductDoc[]>([]);
  const [productCostDetails, setProductCostDetails] = useState<Record<string, ProductCostDetail>>({});
  const [customerRecords, setCustomerRecords] = useState<CustomerRecord[]>([]);
  const [customerPayments, setCustomerPayments] = useState<CustomerPayment[]>([]);
  const [rawInvoices, setRawInvoices] = useState<CloudInvoiceDoc[]>([]);
  const [invoiceCosts, setInvoiceCosts] = useState<
    Record<string, CloudInvoiceCostDoc>
  >({});
  const [members, setMembers] = useState<CompanyMember[]>([]);

  // Licensing & Founder console state
  const [licenseRecord, setLicenseRecord] = useState<LicenseRecord | null>(null);
  const [allLicenses, setAllLicenses] = useState<LicenseRecord[]>([]);
  const [isLoadingAllLicenses, setIsLoadingAllLicenses] = useState(false);
  const [allLicensesError, setAllLicensesError] = useState<string | null>(null);
  const [companyTeams, setCompanyTeams] = useState<Record<string, CompanyMember[]>>({});
  const [isLoadingCompanyTeams, setIsLoadingCompanyTeams] = useState(false);
  const [deletingCompanyId, setDeletingCompanyId] = useState<string | null>(null);
  const [platformSalesConfig, setPlatformSalesConfig] =
    useState<PlatformSalesConfig>({
      founderEmail: FOUNDER_EMAIL,
      salesWhatsApp: "",
      bankakAccountName: "",
      bankakAccountNumber: "",
      announcementText: "",
    });

  const [inventoryStatusFilter, setInventoryStatusFilter] = useState<string>(
    StockStatus.ALL
  );
  const [invoiceListFilter, setInvoiceListFilter] = useState<string>(
    InvoiceFilters.ALL
  );
  const [invoiceAdminFilterUid, setInvoiceAdminFilterUid] = useState<
    string | null
  >(null);
  const [activeInvoiceNo, setActiveInvoiceNo] = useState<string | null>(null);

  // Cart state (USD-anchored)
  const [selectedInvoiceType, setSelectedInvoiceType] = useState<string>(
    InvoiceTypes.FINAL
  );
  const [cart, setCart] = useState<CartItem[]>([]);
  const [selectedCustomer, setSelectedCustomer] = useState("");
  const [paymentMethod, setPaymentMethod] = useState<string>(
    PaymentMethods.CASH
  );
  const [discountText, setDiscountText] = useState("0");
  const [initialPaidText, setInitialPaidText] = useState("0");
  const [bankakRefText, setBankakRefText] = useState("");
  const [isSavingInvoice, setIsSavingInvoice] = useState(false);

  const currentUserName = userDisplayName.trim() || "أدمن";
  const isFounder = Boolean(founderUid && userUid === founderUid);
  const isPlatformFounder =
    userEmail.trim().toLowerCase() === FOUNDER_EMAIL.toLowerCase();
  const isTrialExpiredOrLocked =
    !isPlatformFounder && isLicenseBlocked(licenseRecord);

  useEffect(() => {
    const onOnline = () => setIsOnline(true);
    const onOffline = () => setIsOnline(false);
    window.addEventListener("online", onOnline);
    window.addEventListener("offline", onOffline);
    return () => {
      window.removeEventListener("online", onOnline);
      window.removeEventListener("offline", onOffline);
    };
  }, []);

  useEffect(() => {
    setIsLoading(true);
    let productsReady = false;
    let invoicesReady = false;
    const checkDone = () => {
      if (productsReady && invoicesReady) setIsLoading(false);
    };

    const unsubs = [
      observeCompany(
        companyId,
        (cmp) => {
          if (!cmp) return;
          if (cmp.name) setCompanyName(cmp.name);
          if (cmp.inviteCode) setInviteCode(cmp.inviteCode);
          if (cmp.ownerUid) setFounderUid(cmp.ownerUid);
          if (cmp.exchangeRate > 0) setExchangeRate(cmp.exchangeRate);
          if (cmp.egpExchangeRate > 0) setEgpExchangeRate(cmp.egpExchangeRate);
          const nextBase = CurrencyCodes.normalizeForeign(cmp.baseCurrency);
          setBaseCurrency(nextBase);
          if (cmp.expiryAlertDays >= 1 && cmp.expiryAlertDays <= 365) {
            setExpiryAlertDays(cmp.expiryAlertDays);
          }
          setProformaCurrency((prev) => (prev === "SDG" ? "SDG" : nextBase));
          setLogoDataUrl(cmp.logoDataUrl ?? "");
          setPrimaryColorHex(cmp.primaryColorHex ?? "");
          setAccentColorHex(cmp.accentColorHex ?? "");
          setBankakAccountNumber(cmp.bankakAccountNumber ?? "");
          setBankakAccountName(cmp.bankakAccountName ?? "");
        },
        (p) => setPendingFlags((prev) => ({ ...prev, company: p }))
      ),
      observeProducts(
        companyId,
        (list) => {
          setRawProducts(list);
          productsReady = true;
          checkDone();
        },
        (p) => setPendingFlags((prev) => ({ ...prev, products: p }))
      ),
      observeProductCostDetails(companyId, setProductCostDetails),
      observeCustomers(companyId, (list) => {
        setCustomerRecords(list);
        setSelectedCustomer((prev) =>
          prev && list.some((c) => c.name === prev) ? prev : list[0]?.name ?? ""
        );
      }),
      observeCustomerPayments(
        companyId,
        setCustomerPayments,
        (p) => setPendingFlags((prev) => ({ ...prev, payments: p }))
      ),
      observeInvoices(
        companyId,
        (list) => {
          setRawInvoices(list);
          invoicesReady = true;
          checkDone();
        },
        (p) => setPendingFlags((prev) => ({ ...prev, invoices: p }))
      ),
      observeInvoiceCosts(companyId, setInvoiceCosts),
      observeMembers(companyId, founderUid || ceoUid, setMembers),
      observeLicenseRecord(companyId, setLicenseRecord),
      observePlatformSalesConfig(setPlatformSalesConfig),
    ];

    ensureLicenseExistsForCompany({
      companyId,
      companyName: membership.companyName,
      ownerUid: membership.ceoUid || userUid,
      ownerEmail: userEmail,
      ownerName: currentUserName,
    });

    if (membership.ceoUid === userUid) {
      ensureOwnerAccountRecord({
        uid: userUid,
        email: userEmail,
        primaryCompanyId: companyId,
      });
    }

    if (membership.inviteCode) {
      getInviteCodeActive(membership.inviteCode).then(setIsInviteCodeActive);
    }

    return () => {
      unsubs.forEach((u) => u());
    };
  }, [
    companyId,
    ceoUid,
    founderUid,
    membership.inviteCode,
    membership.companyName,
    membership.ceoUid,
    userUid,
    userEmail,
    currentUserName,
  ]);

  const loadAllCompanyTeams = useCallback(
    async (companyIds: string[]) => {
      if (!isPlatformFounder) return;
      if (companyIds.length === 0) {
        setCompanyTeams({});
        return;
      }
      setIsLoadingCompanyTeams(true);
      try {
        const map = await fetchAllCompanyTeamsForFounder(companyIds);
        setCompanyTeams(map);
      } finally {
        setIsLoadingCompanyTeams(false);
      }
    },
    [isPlatformFounder]
  );

  // Dedicated founder-only license registry listener (never torn down by company metadata changes)
  useEffect(() => {
    if (!isPlatformFounder) return;
    setIsLoadingAllLicenses(true);
    setAllLicensesError(null);
    const unsub = observeAllLicenses(
      (list) => {
        setAllLicenses(list);
        setIsLoadingAllLicenses(false);
        setAllLicensesError(null);
        void loadAllCompanyTeams(list.map((l) => l.companyId));
      },
      (err) => {
        setIsLoadingAllLicenses(false);
        setAllLicensesError(friendlyCloudErrorAr(err));
      }
    );
    return () => unsub();
  }, [isPlatformFounder, loadAllCompanyTeams]);

  const refreshAllLicenses = useCallback(async () => {
    if (!isPlatformFounder) return;
    setIsLoadingAllLicenses(true);
    setAllLicensesError(null);
    try {
      const list = await fetchAllLicensesFromServer();
      setAllLicenses(list);
      await loadAllCompanyTeams(list.map((l) => l.companyId));
    } catch (err) {
      setAllLicensesError(friendlyCloudErrorAr(err));
    } finally {
      setIsLoadingAllLicenses(false);
    }
  }, [isPlatformFounder, loadAllCompanyTeams]);

  const customers = useMemo(
    () => customerRecords.map((c) => c.name),
    [customerRecords]
  );

  const productCosts = useMemo(() => {
    const map: Record<string, number> = {};
    Object.entries(productCostDetails).forEach(([code, d]) => {
      map[code] =
        d.costCurrency === "EGP" && exchangeRate > 0
          ? (d.costAmount * egpExchangeRate) / exchangeRate
          : d.costUsd;
    });
    return map;
  }, [productCostDetails, exchangeRate, egpExchangeRate]);

  const products: Product[] = useMemo(
    () =>
      rawProducts.map((p) => {
        const effUsd =
          p.sellUsd > 0
            ? p.sellUsd
            : exchangeRate > 0
              ? p.sellSdg / exchangeRate
              : 0;
        const detail = productCostDetails[p.code];
        const costCurrency = detail?.costCurrency ?? "USD";
        const costAmount = detail?.costAmount ?? 0;
        return {
          code: p.code,
          name: p.name,
          category: p.category,
          manualQty: p.manualQty,
          soldQty: p.soldQty,
          reorderLevel: p.reorderLevel,
          sellUsd: effUsd,
          sellSdg: p.sellSdg > 0 ? p.sellSdg : effUsd * exchangeRate,
          costUsd: productCosts[p.code] ?? 0,
          costCurrency,
          costAmount,
          expiryDate: normalizeExpiryDate(p.expiryDate),
        };
      }),
    [rawProducts, productCosts, productCostDetails, exchangeRate]
  );

  const expiredProductsCount = useMemo(
    () =>
      products.filter(
        (p) => getExpiryStatus(p.expiryDate, expiryAlertDays) === "EXPIRED"
      ).length,
    [products, expiryAlertDays]
  );

  const expiringSoonProductsCount = useMemo(
    () =>
      products.filter(
        (p) => getExpiryStatus(p.expiryDate, expiryAlertDays) === "EXPIRING_SOON"
      ).length,
    [products, expiryAlertDays]
  );

  const { invoices, archivedInvoices } = useMemo(() => {
    const mapped: Invoice[] = rawInvoices.map((inv) => {
      const costSnap = invoiceCosts[inv.docId];
      const snapRate = inv.exchangeRateSnapshot > 0 ? inv.exchangeRateSnapshot : exchangeRate;
      const lines = inv.lines.map((l) => {
        const unitSellUsd =
          l.unitSellUsd > 0
            ? l.unitSellUsd
            : snapRate > 0
              ? l.unitSellSdg / snapRate
              : 0;
        const costUsd = productCosts[l.code] ?? 0;
        let unitCostUsd = costUsd;
        if (unitCostUsd <= 0 && costSnap && inv.subtotalSdg > 0 && snapRate > 0) {
          unitCostUsd =
            ((l.unitSellSdg / inv.subtotalSdg) * costSnap.totalCostSdg) / snapRate;
        }
        const unitSellSdg = l.unitSellSdg > 0 ? l.unitSellSdg : unitSellUsd * exchangeRate;
        return {
          code: l.code,
          name: l.name,
          qty: l.qty,
          unitSellUsd,
          unitCostUsd,
          lineTotalUsd: l.qty * unitSellUsd,
          lineCostUsd: l.qty * unitCostUsd,
          unitSellSdg,
          lineTotalSdg: l.qty * unitSellSdg,
        };
      });
      const subtotalUsd = lines.reduce((s, l) => s + l.lineTotalUsd, 0);
      const subtotalSdgRaw = lines.reduce((s, l) => s + l.lineTotalSdg, 0);
      const discountUsd = inv.discountUsd > 0 ? inv.discountUsd : snapRate > 0 ? inv.discountSdg / snapRate : 0;
      const discountSdg = inv.discountSdg > 0 ? inv.discountSdg : discountUsd * exchangeRate;
      const netTotalUsd = Math.max(0, subtotalUsd - discountUsd);
      const computedCostUsd = lines.reduce((s, l) => s + l.lineCostUsd, 0);
      const totalCostUsd =
        computedCostUsd > 0
          ? computedCostUsd
          : snapRate > 0
            ? (costSnap?.totalCostSdg ?? 0) / snapRate
            : 0;
      const totalCostSdg =
        costSnap && costSnap.totalCostSdg > 0
          ? costSnap.totalCostSdg
          : totalCostUsd * snapRate;
      const netTotalSdg = Math.max(0, subtotalSdgRaw - discountSdg);
      const netProfitSdg = netTotalSdg - totalCostSdg;
      const netProfitUsd = netTotalUsd - totalCostUsd;
      const paidUsd = Math.min(netTotalUsd, Math.max(0, inv.paidAmountUsd));
      const remainingUsd = Math.max(0, netTotalUsd - paidUsd);
      const isProforma = inv.invoiceType === InvoiceTypes.PROFORMA;
      const refCurrency = CurrencyCodes.normalizeForeign(inv.referenceCurrency ?? "USD");
      const invCurrency = inv.invoiceCurrency
        ? CurrencyCodes.normalizeAny(inv.invoiceCurrency)
        : inv.paymentStatus === PaymentMethods.CREDIT
          ? refCurrency
          : CurrencyCodes.SDG;

      return {
        docId: inv.docId,
        invoiceNo: inv.invoiceNo,
        date: inv.date,
        customerName: inv.customerName,
        customerPhone: inv.customerPhone,
        paymentStatus: inv.paymentStatus,
        discountUsd,
        discountSdg,
        exchangeRateSnapshot: snapRate,
        invoiceType: inv.invoiceType,
        invoiceCurrency: invCurrency,
        referenceCurrency: refCurrency,
        referenceRateSnapshot: inv.referenceRateSnapshot ?? 0,
        subtotalRef: inv.subtotalRef ?? 0,
        discountRef: inv.discountRef ?? 0,
        netTotalRef: inv.netTotalRef ?? 0,
        paidAmountRef: inv.paidAmountRef ?? 0,
        lines,
        subtotalUsd,
        netTotalUsd,
        totalCostUsd,
        totalCostSdg,
        netProfitUsd,
        paidAmountUsd: paidUsd,
        paidAmountSdg: inv.paidAmountSdg,
        remainingUsd,
        bankakRef: inv.bankakRef,
        subtotalSdg: subtotalSdgRaw,
        netTotalSdg,
        netProfitSdg,
        isProforma,
        isFinal: !isProforma,
        createdByUid: inv.createdByUid,
        createdByName: inv.createdByName,
        isDeleted: inv.isDeleted,
        deletedAtLabel: formatTimestampLabel(inv.deletedAt),
        deletedByName: inv.deletedByName ?? "",
      };
    });

    return {
      invoices: mapped.filter((i) => !i.isDeleted),
      archivedInvoices: mapped.filter((i) => i.isDeleted),
    };
  }, [rawInvoices, productCosts, invoiceCosts, exchangeRate]);

  // Customer USD-anchored credit debt ledger
  const customerDebts: CustomerDebtSummary[] = useMemo(() => {
    const phoneMap = new Map(customerRecords.map((c) => [c.name, c.phone]));
    const creditInvs = invoices.filter(
      (i) => i.isFinal && i.paymentStatus === PaymentMethods.CREDIT
    );
    const names = new Set<string>([
      ...creditInvs.map((i) => i.customerName),
      ...customerPayments.map((p) => p.customerName),
    ]);

    return Array.from(names)
      .filter((n) => n.trim().length > 0)
      .map((name) => {
        const custInvs = creditInvs.filter((i) => i.customerName === name);
        const custPays = customerPayments.filter((p) => p.customerName === name);
        const totalCreditInvoicedUsd = custInvs.reduce(
          (s, i) => s + i.netTotalUsd,
          0
        );
        const totalPaidUpfrontUsd = custInvs.reduce(
          (s, i) => s + i.paidAmountUsd,
          0
        );
        const totalLedgerPaidUsd = custPays.reduce((s, p) => s + p.amountUsd, 0);
        const remainingUsd = Math.max(
          0,
          totalCreditInvoicedUsd - totalPaidUpfrontUsd - totalLedgerPaidUsd
        );
        const fallbackPhone =
          custInvs.find((i) => i.customerPhone)?.customerPhone ?? "";
        return {
          customerName: name,
          phone: phoneMap.get(name) || fallbackPhone,
          totalCreditInvoicedUsd,
          totalPaidUpfrontUsd,
          totalLedgerPaidUsd,
          remainingUsd,
          creditInvoiceCount: custInvs.length,
          payments: custPays,
        };
      })
      .sort((a, b) => b.remainingUsd - a.remainingUsd);
  }, [customerRecords, invoices, customerPayments]);

  const totalReceivablesUsd = useMemo(
    () => customerDebts.reduce((s, d) => s + d.remainingUsd, 0),
    [customerDebts]
  );
  const debtorsCount = useMemo(
    () => customerDebts.filter((d) => d.remainingUsd > 0.01).length,
    [customerDebts]
  );

  // Keep cart synced with latest stock
  useEffect(() => {
    setCart((prev) => {
      if (prev.length === 0) return prev;
      const byCode = new Map(products.map((p) => [p.code, p]));
      const isProforma = selectedInvoiceType === InvoiceTypes.PROFORMA;
      return prev
        .map((item) => {
          const latest = byCode.get(item.product.code);
          if (!latest) return null;
          if (isProforma) return { product: latest, qty: item.qty };
          const avail = getCurrentQty(latest);
          const clamped = Math.min(item.qty, avail);
          return clamped > 0 ? { product: latest, qty: clamped } : null;
        })
        .filter((x): x is CartItem => x !== null);
    });
  }, [products, selectedInvoiceType]);

  const nextInvoiceNo = useCallback(
    (type: string) => {
      const prefix = type === InvoiceTypes.PROFORMA ? "PRF" : "INV";
      const all = [...invoices, ...archivedInvoices];
      let maxNum = 0;
      for (const inv of all) {
        if (inv.invoiceNo.startsWith(`${prefix}-`)) {
          const parsed = parseInt(inv.invoiceNo.slice(prefix.length + 1), 10);
          if (!Number.isNaN(parsed) && parsed > maxNum) maxNum = parsed;
        }
      }
      const next = maxNum + 1;
      const candidate = `${prefix}-${String(next).padStart(4, "0")}`;
      if (!all.some((i) => i.invoiceNo === candidate)) return candidate;
      return `${candidate}-${Math.floor(10 + Math.random() * 89)}`;
    },
    [invoices, archivedInvoices]
  );

  // Navigation helpers
  const openNewSale = useCallback(
    (type: string = InvoiceTypes.FINAL) => {
      if (selectedTab !== "NEW_SALE") setPreviousTab(selectedTab);
      setSelectedInvoiceType(type);
      setSelectedTab("NEW_SALE");
    },
    [selectedTab]
  );

  const navigateBackFromNewSale = useCallback(() => {
    setSelectedTab(previousTab === "NEW_SALE" ? "DASHBOARD" : previousTab);
  }, [previousTab]);

  const openInventoryWithFilter = useCallback((status: string) => {
    setInventoryStatusFilter(status);
    setSelectedTab("INVENTORY");
  }, []);

  const openInvoicesWithFilter = useCallback((filter: string) => {
    setInvoiceListFilter(filter);
    setSelectedTab("INVOICES");
  }, []);

  // Cart mutations
  const setInvoiceType = useCallback(
    (type: string) => {
      setSelectedInvoiceType(type);
      if (type === InvoiceTypes.FINAL) {
        let adjusted = 0;
        setCart((prev) =>
          prev
            .map((item) => {
              const clamped = Math.min(item.qty, getCurrentQty(item.product));
              if (clamped !== item.qty) adjusted++;
              return clamped > 0 ? { ...item, qty: clamped } : null;
            })
            .filter((x): x is CartItem => x !== null)
        );
        if (adjusted > 0) {
          onToast("تم تعديل كميات بعض الأصناف لتطابق المتوفر في المخزون");
        }
      }
    },
    [onToast]
  );

  const incrementCartItem = useCallback(
    (product: Product) => {
      const isProforma = selectedInvoiceType === InvoiceTypes.PROFORMA;
      setCart((prev) => {
        const existing = prev.find((i) => i.product.code === product.code);
        const curQty = existing?.qty ?? 0;
        if (!isProforma && getCurrentQty(product) - curQty <= 0) {
          onToast(`لا توجد كمية إضافية متوفرة من ${product.name}`, "error");
          return prev;
        }
        if (!existing) return [...prev, { product, qty: 1 }];
        return prev.map((i) =>
          i.product.code === product.code ? { ...i, qty: i.qty + 1 } : i
        );
      });
    },
    [selectedInvoiceType, onToast]
  );

  const decrementCartItem = useCallback((productCode: string) => {
    setCart((prev) =>
      prev
        .map((i) =>
          i.product.code === productCode ? { ...i, qty: i.qty - 1 } : i
        )
        .filter((i) => i.qty > 0)
    );
  }, []);

  const setCartItemQuantity = useCallback(
    (product: Product, requestedQty: number) => {
      const isProforma = selectedInvoiceType === InvoiceTypes.PROFORMA;
      if (requestedQty <= 0) {
        setCart((prev) => prev.filter((i) => i.product.code !== product.code));
        return;
      }
      const avail = getCurrentQty(product);
      if (!isProforma && avail <= 0) {
        onToast(`الصنف ${product.name} غير متوفر حالياً في المخزون`, "error");
        return;
      }
      let finalQty = requestedQty;
      if (!isProforma && requestedQty > avail) {
        finalQty = avail;
        onToast(`تم ضبط الكمية إلى المتوفر (${avail}) من ${product.name}`);
      }
      setCart((prev) => {
        const exists = prev.some((i) => i.product.code === product.code);
        if (!exists) return [...prev, { product, qty: finalQty }];
        return prev.map((i) =>
          i.product.code === product.code ? { ...i, qty: finalQty } : i
        );
      });
    },
    [selectedInvoiceType, onToast]
  );

  const removeFromCart = useCallback((code: string) => {
    setCart((prev) => prev.filter((i) => i.product.code !== code));
  }, []);

  const clearCart = useCallback(() => {
    setCart([]);
    setDiscountText("0");
    setInitialPaidText("0");
    setBankakRefText("");
  }, []);

  const loadInvoiceIntoCart = useCallback(
    (invoice: Invoice) => {
      const byCode = new Map(products.map((p) => [p.code, p]));
      const items: CartItem[] = [];
      for (const line of invoice.lines) {
        const p = byCode.get(line.code);
        if (p) items.push({ product: p, qty: line.qty });
      }
      const safeRate = exchangeRate > 0 ? exchangeRate : 1;
      const discSdg = Math.round((invoice.discountUsd || 0) * safeRate);
      const paidSdg = Math.round((invoice.paidAmountUsd || 0) * safeRate);
      setPreviousTab("INVOICES");
      setSelectedInvoiceType(InvoiceTypes.PROFORMA);
      setSelectedCustomer(invoice.customerName);
      setPaymentMethod(invoice.paymentStatus);
      setDiscountText(String(discSdg));
      setInitialPaidText(String(paidSdg));
      setBankakRefText(invoice.bankakRef || "");
      setCart(items);
      setSelectedTab("NEW_SALE");
      onToast(`تم نسخ أصناف ${invoice.invoiceNo} إلى السلة`);
    },
    [products, exchangeRate, onToast]
  );

  // Cloud mutations
  const updateExchangeRate = async (newRate: number) => {
    if (!(newRate > 0)) {
      onToast("أدخل سعر صرف دولار صحيح أكبر من صفر", "error");
      return;
    }
    try {
      await repoUpdateRate(companyId, newRate);
      onToast(
        `تم تحديث سعر صرف الدولار إلى ${fmtNum(newRate)} ج.س/$`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const updateEgpExchangeRate = async (newRate: number) => {
    if (!(newRate > 0)) {
      onToast("أدخل سعر صرف جنيه مصري صحيح أكبر من صفر", "error");
      return;
    }
    try {
      await repoUpdateEgpRate(companyId, newRate);
      onToast(
        `تم تحديث سعر صرف الجنيه المصري إلى ${fmtNum(newRate)} ج.س/ج.م`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const updateBaseCurrency = async (next: ForeignCurrency) => {
    const norm = CurrencyCodes.normalizeForeign(next);
    try {
      await repoUpdateBaseCurrency(companyId, norm);
      setBaseCurrency(norm);
      setProformaCurrency((prev) => (prev === "SDG" ? "SDG" : norm));
      onToast(`تم اعتماد ${CurrencyCodes.labelAr(norm)} كعملة مرجعية نشطة`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const updateExpiryAlertDays = async (days: number) => {
    const clamped = Math.max(1, Math.min(365, Math.round(days)));
    try {
      await repoUpdateExpiryAlertDays(companyId, clamped);
      setExpiryAlertDays(clamped);
      onToast(`تم ضبط تنبيه الصلاحية إلى قبل ${clamped} يوم`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const addCustomer = async (
    name: string,
    phone = "",
    selectAfter = false
  ) => {
    const trimmed = name.trim();
    if (!trimmed) return;
    try {
      await repoAddCustomer({
        companyId,
        ceoUid,
        uid: userUid,
        name: trimmed,
        phone,
      });
      if (selectAfter) setSelectedCustomer(trimmed);
      onToast(`تمت إضافة العميل: ${trimmed}`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const updateCustomerPhone = async (customerName: string, phone: string) => {
    const record = customerRecords.find((c) => c.name === customerName);
    try {
      if (record) {
        await repoUpdateCustomerPhone({
          companyId,
          customerDocId: record.docId,
          phone,
        });
      } else {
        await repoAddCustomer({
          companyId,
          ceoUid,
          uid: userUid,
          name: customerName,
          phone,
        });
      }
      onToast("تم حفظ رقم الواتساب للعميل", "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const recordCustomerPayment = async (params: {
    customerName: string;
    paymentCurrency: "USD" | "SDG";
    amountEntered: number;
    exchangeRateUsed: number;
    method: string;
    bankakRef?: string;
    note?: string;
  }) => {
    if (!(params.amountEntered > 0)) {
      onToast("أدخل مبلغ سداد أكبر من صفر", "error");
      return;
    }
    const rate = params.exchangeRateUsed > 0 ? params.exchangeRateUsed : exchangeRate;
    const amountUsd =
      params.paymentCurrency === "USD"
        ? params.amountEntered
        : params.amountEntered / rate;
    const amountSdg =
      params.paymentCurrency === "SDG"
        ? params.amountEntered
        : params.amountEntered * rate;
    try {
      await repoAddCustomerPayment({
        companyId,
        ceoUid,
        createdByUid: userUid,
        createdByName: currentUserName,
        customerName: params.customerName,
        amountUsd,
        amountSdg,
        paymentCurrency: params.paymentCurrency,
        exchangeRateUsed: rate,
        method: params.method,
        bankakRef: params.bankakRef,
        note: params.note,
      });
      onToast(`تم تسجيل دفعة سداد للعميل ${params.customerName}`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const deleteCustomerPayment = async (payment: CustomerPayment) => {
    try {
      await repoDeleteCustomerPayment(companyId, payment.docId);
      onToast("تم حذف الدفعة وتحديث الرصيد", "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const saveProduct = async (params: {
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
  }) => {
    const normCurrency = CurrencyCodes.normalizeForeign(params.costCurrency ?? baseCurrency);
    const amount = params.costAmount ?? params.costUsd;
    const safeUsdRate = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
    const safeEgpRate = egpExchangeRate > 0 ? egpExchangeRate : DEFAULT_EGP_RATE;
    const resolvedCostUsd =
      normCurrency === "EGP" ? (amount * safeEgpRate) / safeUsdRate : amount;
    try {
      await repoSaveProduct({
        companyId,
        ceoUid,
        exchangeRate: safeUsdRate,
        ...params,
        costUsd: resolvedCostUsd,
        costCurrency: normCurrency,
        costAmount: amount,
        expiryDate: normalizeExpiryDate(params.expiryDate),
      });
      onToast(`تم حفظ الصنف: ${params.name}`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const quickRestock = async (product: Product, addUnits: number) => {
    if (addUnits <= 0) return;
    await saveProduct({
      isNew: false,
      code: product.code,
      name: product.name,
      category: product.category,
      manualQty: product.manualQty + addUnits,
      reorderLevel: product.reorderLevel,
      costUsd: product.costUsd,
      costCurrency: product.costCurrency,
      costAmount: product.costAmount,
      sellUsd: product.sellUsd,
      sellSdgOverride: product.sellSdg,
      expiryDate: product.expiryDate,
    });
  };

  const applyShippingDistribution = async (
    updates: Array<{
      code: string;
      name: string;
      costUsd: number;
      costCurrency: ForeignCurrency;
      costAmount: number;
    }>
  ) => {
    if (updates.length === 0) return;
    try {
      const count = await repoBatchUpdateProductCosts({
        companyId,
        ceoUid,
        updates,
      });
      onToast(`تم توزيع الشحن وتحديث تكلفة ${count} صنف بنجاح`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const deleteProduct = async (product: Product) => {
    try {
      await repoDeleteProduct(companyId, product.code);
      setCart((prev) => prev.filter((i) => i.product.code !== product.code));
      onToast(`تم حذف الصنف: ${product.name}`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const saveCurrentInvoice = async () => {
    if (isSavingInvoice) return;
    if (cart.length === 0) {
      onToast("السلة فارغة — أضف أصنافاً أولاً", "error");
      return;
    }
    if (!selectedCustomer.trim()) {
      onToast("اختر العميل أولاً", "error");
      return;
    }
    const isProforma = selectedInvoiceType === InvoiceTypes.PROFORMA;
    const invNo = nextInvoiceNo(selectedInvoiceType);
    const safeRate = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
    const safeEgpRate = egpExchangeRate > 0 ? egpExchangeRate : DEFAULT_EGP_RATE;
    const discountSdg = Math.max(0, Number.parseFloat(discountText) || 0);
    const discountUsd = discountSdg / safeRate;
    const paidAmountSdg =
      !isProforma && paymentMethod === PaymentMethods.CREDIT
        ? Math.max(0, Number.parseFloat(initialPaidText) || 0)
        : 0;
    const paidAmountUsd = paidAmountSdg / safeRate;
    const resolvedPaymentStatus = isProforma ? PaymentMethods.CASH : paymentMethod;
    const resolvedInvoiceCurrency: AnyCurrency = isProforma
      ? proformaCurrency === "SDG"
        ? "SDG"
        : "USD"
      : "USD";
    const customerPhone =
      customerRecords.find((c) => c.name === selectedCustomer)?.phone ?? "";

    setIsSavingInvoice(true);
    try {
      const createdNo = await repoCreateInvoice({
        companyId,
        ceoUid,
        createdByUid: userUid,
        createdByName: currentUserName,
        invoiceNo: invNo,
        customerName: selectedCustomer,
        customerPhone,
        paymentStatus: resolvedPaymentStatus,
        discountUsd,
        paidAmountUsd,
        bankakRef: isProforma ? "" : bankakRefText,
        exchangeRate: safeRate,
        egpRate: safeEgpRate,
        invoiceCurrency: resolvedInvoiceCurrency,
        referenceCurrency: baseCurrency,
        cart,
        invoiceType: selectedInvoiceType,
      });
      setCart([]);
      setDiscountText("0");
      setInitialPaidText("0");
      setBankakRefText("");
      setInvoiceListFilter(
        selectedInvoiceType === InvoiceTypes.PROFORMA
          ? InvoiceFilters.PROFORMA
          : InvoiceFilters.FINAL
      );
      setActiveInvoiceNo(createdNo);
      setSelectedTab("INVOICES");
      onToast(
        isOnline
          ? selectedInvoiceType === InvoiceTypes.PROFORMA
            ? `تم حفظ الفاتورة المبدئية ${createdNo}`
            : `تم حفظ الفاتورة ${createdNo} وخصم المخزون`
          : `تم حفظ ${createdNo} محلياً وستتزامن تلقائياً عند توفر الإنترنت`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    } finally {
      setIsSavingInvoice(false);
    }
  };

  const updateCompanySettings = async (params: {
    companyName: string;
    bankakAccountNumber: string;
    bankakAccountName: string;
  }) => {
    try {
      await repoUpdateCompanySettings({
        companyId,
        inviteCode,
        updatedByUid: userUid,
        companyName: params.companyName,
        bankakAccountNumber: params.bankakAccountNumber,
        bankakAccountName: params.bankakAccountName,
      });
      setCompanyName(params.companyName.trim());
      setBankakAccountNumber(params.bankakAccountNumber.trim());
      setBankakAccountName(params.bankakAccountName.trim());
      onToast("تم حفظ اسم الشركة وبيانات حساب بنكك", "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const convertProformaToFinal = async (
    invoice: Invoice,
    newPaymentStatus: string,
    bankakRef?: string
  ) => {
    const newNo = nextInvoiceNo(InvoiceTypes.FINAL);
    try {
      const createdNo = await repoConvertProforma({
        companyId,
        invoice,
        newInvoiceNo: newNo,
        paymentStatus: newPaymentStatus,
        bankakRef,
      });
      setInvoiceListFilter(InvoiceFilters.FINAL);
      setActiveInvoiceNo(createdNo);
      onToast(
        `تم تحويلها إلى فاتورة نهائية ${createdNo} وخصم المخزون`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const updateInvoicePaymentStatus = async (
    invoice: Invoice,
    newStatus: string
  ) => {
    try {
      await repoUpdatePaymentStatus(
        companyId,
        invoice.docId,
        newStatus,
        "USD"
      );
      onToast(
        `تم تحديث حالة الدفع للفاتورة ${invoice.invoiceNo} إلى ${newStatus}`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const updateInvoiceCurrency = async (
    invoice: Invoice,
    newCurrency: AnyCurrency
  ) => {
    try {
      await repoUpdateInvoiceCurrency(companyId, invoice.docId, newCurrency);
      onToast(
        `تم تغيير عملة الفاتورة المبدئية إلى ${CurrencyCodes.labelAr(newCurrency)}`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const softDeleteInvoice = async (invoice: Invoice) => {
    try {
      await repoSoftDeleteInvoice({
        companyId,
        invoiceDocId: invoice.docId,
        deletedByUid: userUid,
        deletedByName: currentUserName,
      });
      onToast(
        `تم نقل الفاتورة ${invoice.invoiceNo} إلى أرشيف المحذوفات`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const restoreArchivedInvoice = async (invoice: Invoice) => {
    try {
      await repoRestoreInvoice(companyId, invoice.docId);
      setInvoiceListFilter(
        invoice.isProforma ? InvoiceFilters.PROFORMA : InvoiceFilters.FINAL
      );
      setActiveInvoiceNo(invoice.invoiceNo);
      onToast(`تمت استعادة الفاتورة ${invoice.invoiceNo} بنجاح`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const toggleInviteCodeActive = async (active: boolean) => {
    if (!inviteCode) return;
    try {
      await repoSetInviteActive(inviteCode, active);
      setIsInviteCodeActive(active);
      onToast(
        active ? "تم تفعيل كود الدعوة" : "تم إيقاف كود الدعوة مؤقتاً",
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const setMemberActive = async (member: CompanyMember, isActive: boolean) => {
    if (!isFounder || member.uid === founderUid) return;
    try {
      await repoSetMemberActive(companyId, member.uid, isActive);
      onToast(
        isActive
          ? `تم تفعيل حساب ${member.displayName}`
          : `تم إيقاف حساب ${member.displayName}`,
        "success"
      );
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  // Founder Console actions
  const activateLicense = async (params: {
    companyId: string;
    planType: string;
    bankakRef: string;
    amountPaidSdg: number;
    notes: string;
  }) => {
    try {
      await repoActivateLicense(params);
      onToast("تم تفعيل ترخيص الشركة مدى الحياة بنجاح", "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const extendTrial = async (targetCompanyId: string, days = 7) => {
    try {
      await repoExtendTrial(targetCompanyId, days);
      onToast(`تم تمديد الفترة التجريبية ${days} أيام`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const setLicenseLock = async (targetCompanyId: string, locked: boolean) => {
    try {
      await repoSetLicenseLocked(targetCompanyId, locked);
      onToast(locked ? "تم قفل حساب الشركة" : "تم إعادة فتح حساب الشركة", "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  const deleteCompany = async (lic: LicenseRecord) => {
    if (!isPlatformFounder) {
      onToast("عفواً، حذف الشركات متاح لحساب المؤسس فقط", "error");
      return;
    }
    setDeletingCompanyId(lic.companyId);
    try {
      await repoDeleteCompanyAsFounder(lic.companyId, lic.ownerUid);
      setAllLicenses((prev) => prev.filter((l) => l.companyId !== lic.companyId));
      setCompanyTeams((prev) => {
        const next = { ...prev };
        delete next[lic.companyId];
        return next;
      });
      onToast(`تم حذف الشركة "${lic.companyName}" نهائياً`, "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    } finally {
      setDeletingCompanyId(null);
    }
  };

  const saveSalesConfig = async (cfg: PlatformSalesConfig) => {
    try {
      await repoSaveSalesConfig(cfg);
      onToast("تم حفظ إعدادات التواصل وبنكك للمبيعات", "success");
    } catch (e) {
      onToast(friendlyCloudErrorAr(e), "error");
    }
  };

  return {
    isLoading,
    isOnline,
    hasPendingWrites,
    selectedTab,
    setSelectedTab,
    companyId,
    companyName,
    inviteCode,
    isInviteCodeActive,
    exchangeRate,
    egpExchangeRate,
    baseCurrency,
    expiryAlertDays,
    expiredProductsCount,
    expiringSoonProductsCount,
    proformaCurrency,
    setProformaCurrency,
    founderUid,
    logoDataUrl,
    primaryColorHex,
    accentColorHex,
    bankakAccountNumber,
    bankakAccountName,
    isFounder,
    isPlatformFounder,
    licenseRecord,
    isTrialExpiredOrLocked,
    allLicenses,
    isLoadingAllLicenses,
    allLicensesError,
    companyTeams,
    isLoadingCompanyTeams,
    deletingCompanyId,
    refreshAllLicenses,
    deleteCompany,
    platformSalesConfig,
    products,
    customers,
    customerRecords,
    customerPayments,
    customerDebts,
    totalReceivablesUsd,
    debtorsCount,
    invoices,
    archivedInvoices,
    members,
    inventoryStatusFilter,
    setInventoryStatusFilter,
    invoiceListFilter,
    setInvoiceListFilter,
    invoiceAdminFilterUid,
    setInvoiceAdminFilterUid,
    activeInvoiceNo,
    setActiveInvoiceNo,
    selectedInvoiceType,
    setInvoiceType,
    cart,
    selectedCustomer,
    setSelectedCustomer,
    paymentMethod,
    setPaymentMethod,
    discountText,
    setDiscountText,
    initialPaidText,
    setInitialPaidText,
    bankakRefText,
    setBankakRefText,
    isSavingInvoice,
    openNewSale,
    navigateBackFromNewSale,
    openInventoryWithFilter,
    openInvoicesWithFilter,
    incrementCartItem,
    decrementCartItem,
    setCartItemQuantity,
    removeFromCart,
    clearCart,
    loadInvoiceIntoCart,
    updateExchangeRate,
    updateEgpExchangeRate,
    updateBaseCurrency,
    updateExpiryAlertDays,
    updateCompanySettings,
    addCustomer,
    updateCustomerPhone,
    recordCustomerPayment,
    deleteCustomerPayment,
    saveProduct,
    quickRestock,
    applyShippingDistribution,
    deleteProduct,
    saveCurrentInvoice,
    convertProformaToFinal,
    updateInvoicePaymentStatus,
    updateInvoiceCurrency,
    softDeleteInvoice,
    restoreArchivedInvoice,
    toggleInviteCodeActive,
    setMemberActive,
    activateLicense,
    extendTrial,
    setLicenseLock,
    saveSalesConfig,
  };
}
