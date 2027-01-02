import { useCallback, useEffect, useState } from "react";
import {
  getRedirectResult,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut as firebaseSignOut,
  type User,
} from "firebase/auth";
import {
  ArrowRight,
  ChevronDown,
  CloudOff,
  Download,
  Home,
  Loader2,
  Package,
  ReceiptText,
  RefreshCw,
  Settings,
  ShieldCheck,
} from "lucide-react";
import {
  auth,
  googleProvider,
  isFirebaseConfigured,
} from "./lib/firebase";
import { friendlyCloudErrorAr } from "./lib/errors";
import {
  canUserCreateAnotherCompany,
  createCompany,
  joinCompanyByInviteCode,
  observePlatformSalesConfig,
  observeUserCompanies,
} from "./lib/repository";
import { openWhatsApp } from "./lib/shareInvoice";
import { usePwaInstall } from "./hooks/usePwaInstall";
import { useWorkspace } from "./hooks/useWorkspace";
import {
  FOUNDER_EMAIL,
  InvoiceFilters,
  InvoiceTypes,
  type AppTab,
  type PlatformSalesConfig,
  type UserCompanyMembership,
} from "./types/models";
import {
  A2LogoBadge,
  ToastContainer,
  type ToastItem,
} from "./components/BrandUI";
import { AuthView } from "./components/AuthView";
import { OnboardingView } from "./components/OnboardingView";
import { DashboardView } from "./components/DashboardView";
import { NewSaleView } from "./components/NewSaleView";
import { InventoryView } from "./components/InventoryView";
import { InvoicesView } from "./components/InvoicesView";
import {
  AdminTeamModal,
  CompanyBankakModal,
  CompanySwitcherModal,
} from "./components/CompanySheets";
import { CustomerDebtsModal } from "./components/CustomerDebtsModal";
import { TrialLockView } from "./components/TrialLockView";
import { FounderConsoleModal } from "./components/FounderConsoleModal";
import {
  SettingsModal,
  type SettingsSection,
  type ThemeMode,
} from "./components/SettingsModal";

const activeCompanyKeyFor = (uid: string) => `dentstock_active_company_${uid}`;
const THEME_MODE_KEY = "dentstock_web_theme_mode";

function readInitialThemeMode(): ThemeMode {
  try {
    const saved = localStorage.getItem(THEME_MODE_KEY);
    if (saved === "light" || saved === "dark" || saved === "system") {
      return saved;
    }
  } catch {
    // ignore
  }
  return "system";
}

export default function App() {
  const [checkingAuth, setCheckingAuth] = useState(isFirebaseConfigured);
  const [currentUser, setCurrentUser] = useState<User | null>(null);
  const [isSigningIn, setIsSigningIn] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  const [companies, setCompanies] = useState<UserCompanyMembership[]>([]);
  const [loadingCompanies, setLoadingCompanies] = useState(false);
  const [hasLoadedCompaniesOnce, setHasLoadedCompaniesOnce] = useState(false);
  const [activeCompanyId, setActiveCompanyId] = useState<string | null>(null);
  const [showOnboarding, setShowOnboarding] = useState(false);
  const [submittingCompany, setSubmittingCompany] = useState(false);
  const [onboardingError, setOnboardingError] = useState<string | null>(null);
  const [canCreateNewCompany, setCanCreateNewCompany] = useState(true);
  const [salesConfig, setSalesConfig] = useState<PlatformSalesConfig>({
    founderEmail: FOUNDER_EMAIL,
    salesWhatsApp: "",
    bankakAccountName: "",
    bankakAccountNumber: "",
    announcementText: "",
  });

  const [toasts, setToasts] = useState<ToastItem[]>([]);
  const addToast = useCallback(
    (message: string, tone: "info" | "success" | "error" = "info") => {
      const id = Date.now() + Math.floor(Math.random() * 1000);
      setToasts((prev) => [...prev.slice(-2), { id, message, tone }]);
      window.setTimeout(() => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
      }, 3600);
    },
    []
  );

  const [themeMode, setThemeMode] = useState<ThemeMode>(readInitialThemeMode);
  const handleThemeModeChange = useCallback((mode: ThemeMode) => {
    setThemeMode(mode);
    try {
      localStorage.setItem(THEME_MODE_KEY, mode);
    } catch {
      // ignore
    }
  }, []);

  useEffect(() => {
    const apply = (mode: ThemeMode) => {
      if (mode === "system") {
        const prefersDark =
          typeof window !== "undefined" &&
          window.matchMedia("(prefers-color-scheme: dark)").matches;
        document.documentElement.dataset.theme = prefersDark ? "dark" : "light";
      } else {
        document.documentElement.dataset.theme = mode;
      }
    };
    apply(themeMode);
    if (themeMode !== "system" || typeof window === "undefined") return;
    const mq = window.matchMedia("(prefers-color-scheme: dark)");
    const listener = () => apply("system");
    if (typeof mq.addEventListener === "function") {
      mq.addEventListener("change", listener);
      return () => mq.removeEventListener("change", listener);
    }
    mq.addListener(listener);
    return () => mq.removeListener(listener);
  }, [themeMode]);

  useEffect(() => {
    if (!auth) {
      setCheckingAuth(false);
      return;
    }
    getRedirectResult(auth).catch((err) => {
      setAuthError(friendlyCloudErrorAr(err));
    });
    const unsub = onAuthStateChanged(auth, (user) => {
      setCurrentUser(user);
      setCheckingAuth(false);
      if (!user) {
        setCompanies([]);
        setActiveCompanyId(null);
        setHasLoadedCompaniesOnce(false);
        setShowOnboarding(false);
      } else {
        setHasLoadedCompaniesOnce(false);
        try {
          setActiveCompanyId(localStorage.getItem(activeCompanyKeyFor(user.uid)));
        } catch {
          setActiveCompanyId(null);
        }
      }
    });
    return () => unsub();
  }, []);

  useEffect(() => {
    if (!currentUser) return;
    setLoadingCompanies(true);
    let isFirstSnapshot = true;
    const storageKey = activeCompanyKeyFor(currentUser.uid);
    const unsub = observeUserCompanies(
      currentUser.uid,
      (list) => {
        setCompanies(list);
        setLoadingCompanies(false);
        setHasLoadedCompaniesOnce(true);
        const activeOnes = list.filter((c) => c.isActive);
        setActiveCompanyId((prev) => {
          if (prev && activeOnes.some((c) => c.companyId === prev)) return prev;
          let saved: string | null = null;
          try {
            saved = localStorage.getItem(storageKey);
          } catch {
            saved = null;
          }
          if (saved && activeOnes.some((c) => c.companyId === saved)) {
            return saved;
          }
          const next = activeOnes[0]?.companyId ?? null;
          try {
            if (next) localStorage.setItem(storageKey, next);
          } catch {
            // ignore
          }
          return next;
        });
        if (isFirstSnapshot) {
          isFirstSnapshot = false;
          setShowOnboarding(activeOnes.length === 0);
        } else if (activeOnes.length === 0) {
          setShowOnboarding(true);
        }
      },
      (err) => {
        setLoadingCompanies(false);
        setHasLoadedCompaniesOnce(true);
        addToast(friendlyCloudErrorAr(err), "error");
      }
    );
    return () => unsub();
  }, [currentUser, addToast]);

  useEffect(() => {
    if (!currentUser) {
      setCanCreateNewCompany(true);
      return;
    }
    const isFounder =
      (currentUser.email ?? "").trim().toLowerCase() ===
      FOUNDER_EMAIL.toLowerCase();
    const ownedIds = companies
      .filter((c) => c.ceoUid === currentUser.uid)
      .map((c) => c.companyId);
    let cancelled = false;
    canUserCreateAnotherCompany({
      uid: currentUser.uid,
      isPlatformFounder: isFounder,
      knownOwnedCompanyIds: ownedIds,
    }).then((allowed) => {
      if (!cancelled) setCanCreateNewCompany(allowed);
    });
    const unsubCfg = observePlatformSalesConfig(setSalesConfig);
    return () => {
      cancelled = true;
      unsubCfg();
    };
  }, [currentUser, companies]);

  const handleGoogleSignIn = async () => {
    if (!auth) return;
    setAuthError(null);
    setIsSigningIn(true);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err) {
      const code =
        typeof err === "object" && err && "code" in err
          ? String((err as { code: string }).code)
          : "";
      if (
        code === "auth/popup-blocked" ||
        code === "auth/operation-not-supported-in-this-environment"
      ) {
        await signInWithRedirect(auth, googleProvider);
        return;
      }
      setAuthError(friendlyCloudErrorAr(err));
    } finally {
      setIsSigningIn(false);
    }
  };

  const handleSignOut = async () => {
    if (!auth) return;
    const prevUid = currentUser?.uid;
    await firebaseSignOut(auth);
    if (prevUid) {
      try {
        localStorage.removeItem(activeCompanyKeyFor(prevUid));
      } catch {
        // ignore
      }
    }
  };

  const handleSelectCompany = (id: string) => {
    setActiveCompanyId(id);
    setShowOnboarding(false);
    if (currentUser) {
      try {
        localStorage.setItem(activeCompanyKeyFor(currentUser.uid), id);
      } catch {
        // ignore
      }
    }
  };

  const handleCreateCompany = async (
    name: string,
    bankakAccountNumber = "",
    bankakAccountName = ""
  ) => {
    if (!currentUser) return;
    setOnboardingError(null);
    setSubmittingCompany(true);
    try {
      const isFounder =
        (currentUser.email ?? "").trim().toLowerCase() ===
        FOUNDER_EMAIL.toLowerCase();
      const created = await createCompany({
        uid: currentUser.uid,
        displayName: currentUser.displayName,
        email: currentUser.email,
        companyName: name,
        bankakAccountNumber,
        bankakAccountName,
        isPlatformFounder: isFounder,
      });
      setCanCreateNewCompany(isFounder);
      handleSelectCompany(created.companyId);
      addToast(`تم إنشاء ${created.companyName} بنجاح`, "success");
    } catch (err) {
      setOnboardingError(friendlyCloudErrorAr(err));
    } finally {
      setSubmittingCompany(false);
    }
  };

  const handleJoinCompany = async (code: string) => {
    if (!currentUser) return;
    setOnboardingError(null);
    setSubmittingCompany(true);
    try {
      const joined = await joinCompanyByInviteCode({
        uid: currentUser.uid,
        displayName: currentUser.displayName,
        email: currentUser.email,
        rawCode: code,
      });
      handleSelectCompany(joined.companyId);
      addToast(`تم الانضمام كأدمن إلى ${joined.companyName}`, "success");
    } catch (err) {
      setOnboardingError(friendlyCloudErrorAr(err));
    } finally {
      setSubmittingCompany(false);
    }
  };

  const activeCompany =
    companies.find((c) => c.companyId === activeCompanyId && c.isActive) ??
    companies.find((c) => c.isActive) ??
    null;

  const pwa = usePwaInstall();

  let content = null;
  if (checkingAuth) {
    content = (
      <div className="aurora-canvas flex min-h-screen items-center justify-center">
        <Loader2
          className="h-9 w-9 animate-spin"
          style={{ color: "var(--primary)" }}
        />
      </div>
    );
  } else if (!currentUser) {
    content = (
      <AuthView
        isSigningIn={isSigningIn}
        isConfigured={isFirebaseConfigured}
        errorMessage={authError}
        onGoogleSignIn={handleGoogleSignIn}
      />
    );
  } else if (!hasLoadedCompaniesOnce || (loadingCompanies && companies.length === 0)) {
    content = (
      <div className="aurora-canvas flex min-h-screen flex-col items-center justify-center gap-3">
        <Loader2
          className="h-9 w-9 animate-spin"
          style={{ color: "var(--primary)" }}
        />
        <p className="text-sm font-bold">جاري التحقق من شركتك...</p>
      </div>
    );
  } else if (showOnboarding || !activeCompany) {
    content = (
      <OnboardingView
        userEmail={currentUser.email ?? ""}
        userDisplayName={currentUser.displayName ?? ""}
        canGoBack={Boolean(activeCompany)}
        isSubmitting={submittingCompany}
        errorMessage={onboardingError}
        canCreateNewCompany={canCreateNewCompany}
        onContactUpgradeWhatsApp={() => {
          const msg = `السلام عليكم فريق *DentStock*،\nأرغب في تفعيل باقة الاشتراك المدفوعة لفتح خيار إضافة أكثر من فرع أو شركة.\n• الإيميل: ${currentUser.email ?? ""}\n• الشركة الحالية: ${activeCompany?.companyName ?? ""}`;
          openWhatsApp(salesConfig.salesWhatsApp, msg);
        }}
        onCreateCompany={handleCreateCompany}
        onJoinCompany={handleJoinCompany}
        onBack={() => setShowOnboarding(false)}
        onSignOut={handleSignOut}
      />
    );
  } else {
    content = (
      <WorkspaceShell
        key={`${currentUser.uid}_${activeCompany.companyId}`}
        user={currentUser}
        companies={companies}
        activeCompany={activeCompany}
        canCreateNewCompany={canCreateNewCompany}
        themeMode={themeMode}
        onThemeModeChange={handleThemeModeChange}
        onSelectCompany={handleSelectCompany}
        onAddOrJoinCompany={() => {
          setOnboardingError(null);
          setShowOnboarding(true);
        }}
        onSignOut={handleSignOut}
        canInstallPwa={pwa.canInstall}
        onInstallPwa={async () => {
          const ok = await pwa.promptInstall();
          if (ok) addToast("تم تثبيت تطبيق DentStock بنجاح", "success");
        }}
        onToast={addToast}
      />
    );
  }

  return (
    <>
      {content}
      <ToastContainer
        toasts={toasts}
        onDismiss={(id) =>
          setToasts((prev) => prev.filter((t) => t.id !== id))
        }
      />
    </>
  );
}

const NAV_ITEMS: Array<{
  tab: AppTab;
  label: string;
  icon: typeof Home;
}> = [
  { tab: "DASHBOARD", label: "الرئيسية", icon: Home },
  { tab: "INVENTORY", label: "المخزون", icon: Package },
  { tab: "INVOICES", label: "الفواتير", icon: ReceiptText },
];

function WorkspaceShell({
  user,
  companies,
  activeCompany,
  canCreateNewCompany,
  themeMode,
  onThemeModeChange,
  onSelectCompany,
  onAddOrJoinCompany,
  onSignOut,
  canInstallPwa,
  onInstallPwa,
  onToast,
}: {
  user: User;
  companies: UserCompanyMembership[];
  activeCompany: UserCompanyMembership;
  canCreateNewCompany: boolean;
  themeMode: ThemeMode;
  onThemeModeChange: (mode: ThemeMode) => void;
  onSelectCompany: (id: string) => void;
  onAddOrJoinCompany: () => void;
  onSignOut: () => void;
  canInstallPwa: boolean;
  onInstallPwa: () => void;
  onToast: (msg: string, tone?: "info" | "success" | "error") => void;
}) {
  const ws = useWorkspace({
    membership: activeCompany,
    userUid: user.uid,
    userEmail: user.email ?? "",
    userDisplayName:
      user.displayName || user.email?.split("@")[0] || "أدمن",
    onToast,
  });

  const [showSwitcher, setShowSwitcher] = useState(false);
  const [showSettings, setShowSettings] = useState(false);
  const [returnToSettings, setReturnToSettings] = useState(false);
  const [lastSettingsSection, setLastSettingsSection] =
    useState<SettingsSection>("NONE");
  const [showCompanySettings, setShowCompanySettings] = useState(false);
  const [showTeam, setShowTeam] = useState(false);
  const [showDebts, setShowDebts] = useState(false);
  const [showFounderConsole, setShowFounderConsole] = useState(false);

  const proformaCount = ws.invoices.filter((i) => i.isProforma).length;
  const isNewSale = ws.selectedTab === "NEW_SALE";

  // Hard trial-lock gate for non-founder expired/locked companies
  if (ws.isTrialExpiredOrLocked) {
    return (
      <TrialLockView
        companyId={ws.companyId}
        companyName={ws.companyName}
        ownerEmail={user.email ?? ""}
        license={ws.licenseRecord}
        salesConfig={ws.platformSalesConfig}
        onSignOut={onSignOut}
        onToast={onToast}
      />
    );
  }

  return (
    <div className="aurora-canvas flex min-h-screen flex-col">
      {/* Expressive DentStock Brand Header */}
      <header className="no-print sticky top-0 z-30">
        <div className="a2-header-gradient">
          <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-2 px-3 sm:px-5">
            {isNewSale ? (
              <div className="flex min-w-0 items-center gap-2">
                <button
                  type="button"
                  onClick={ws.navigateBackFromNewSale}
                  aria-label="رجوع"
                  className="tap-target flex items-center justify-center rounded-full text-white hover:bg-white/15 cursor-pointer"
                >
                  <ArrowRight className="h-5 w-5" />
                </button>
                <div className="min-w-0">
                  <p className="truncate text-sm font-extrabold text-white">
                    {ws.selectedInvoiceType === InvoiceTypes.PROFORMA
                      ? "فاتورة مبدئية (عرض سعر)"
                      : "فاتورة مبيعات جديدة"}
                  </p>
                  <p className="truncate text-[11px] font-semibold text-[#BFEFFA]">
                    {ws.selectedInvoiceType === InvoiceTypes.PROFORMA
                      ? "لا يتم خصم المخزون"
                      : "يُخصم تلقائياً من المخزون عند الحفظ"}
                  </p>
                </div>
              </div>
            ) : (
              <button
                type="button"
                onClick={() => setShowSwitcher(true)}
                className="flex min-w-0 items-center gap-2.5 rounded-2xl px-1 py-1 text-right hover:bg-white/10 cursor-pointer"
              >
                <A2LogoBadge width={46} height={36} />
                <div className="min-w-0">
                  <div className="flex items-center gap-1">
                    <span className="truncate text-sm font-extrabold text-white">
                      {ws.companyName || "DentStock"}
                    </span>
                    <ChevronDown className="h-4 w-4 shrink-0 text-[#BFEFFA]" />
                  </div>
                  <span className="inline-block rounded-full bg-[#00A9CE]/90 px-2 py-0.2 text-[10px] font-extrabold text-white">
                    DentStock
                  </span>
                </div>
              </button>
            )}

            <div className="flex items-center gap-1">
              {canInstallPwa && (
                <button
                  type="button"
                  onClick={onInstallPwa}
                  title="تثبيت التطبيق"
                  className="press-spring hidden min-h-[40px] items-center gap-1.5 rounded-full bg-white/15 px-3 text-xs font-bold text-white hover:bg-white/25 sm:inline-flex cursor-pointer"
                >
                  <Download className="h-4 w-4 text-[#BFEFFA]" />
                  <span>تثبيت</span>
                </button>
              )}
              {ws.isPlatformFounder && (
                <button
                  type="button"
                  onClick={() => setShowFounderConsole(true)}
                  aria-label="لوحة تحكم المؤسس"
                  title="لوحة تحكم المؤسس"
                  className="tap-target flex items-center justify-center rounded-full text-[#FFD54F] hover:bg-white/15 cursor-pointer"
                >
                  <ShieldCheck className="h-5 w-5" />
                </button>
              )}
              <button
                type="button"
                onClick={() => setShowSettings(true)}
                aria-label="الإعدادات"
                title="الإعدادات"
                className="tap-target flex items-center justify-center rounded-full text-white hover:bg-white/15 cursor-pointer"
              >
                <Settings className="h-5 w-5" />
              </button>
            </div>
          </div>
          <div className="a2-gold-line" />
        </div>

        {/* Live Offline / Pending Sync Pill */}
        {(!ws.isOnline || ws.hasPendingWrites) && (
          <div
            className="flex items-center justify-center gap-2 px-4 py-1.5 text-xs font-extrabold"
            style={
              !ws.isOnline
                ? { background: "var(--low-bg)", color: "var(--low-fg)" }
                : {
                    background: "var(--proforma-bg)",
                    color: "var(--proforma-fg)",
                  }
            }
          >
            {!ws.isOnline ? (
              <>
                <CloudOff className="h-3.5 w-3.5" />
                <span>دون إنترنت — محفوظ محلياً وسيتزامن تلقائياً</span>
              </>
            ) : (
              <>
                <RefreshCw className="h-3.5 w-3.5 animate-spin" />
                <span>جاري مزامنة التغييرات مع الخادم...</span>
              </>
            )}
          </div>
        )}
      </header>

      <div className="flex flex-1">
        {!isNewSale && (
          <aside className="no-print hidden w-24 shrink-0 p-3 md:flex md:flex-col lg:w-56">
            <nav className="expressive-card sticky top-20 flex flex-col gap-1.5 rounded-3xl p-2">
              {NAV_ITEMS.map(({ tab, label, icon: Icon }) => {
                const active = ws.selectedTab === tab;
                return (
                  <button
                    key={tab}
                    type="button"
                    onClick={() => ws.setSelectedTab(tab)}
                    className="press-spring relative flex min-h-[52px] flex-col items-center justify-center gap-1 rounded-2xl px-3 py-2 text-xs font-bold lg:flex-row lg:justify-start lg:gap-3 lg:text-sm cursor-pointer"
                    style={{
                      background: active
                        ? "var(--primary-container)"
                        : "transparent",
                      color: active
                        ? "var(--on-primary-container)"
                        : "var(--text-secondary)",
                    }}
                  >
                    <Icon className="h-5 w-5 shrink-0" />
                    <span className="truncate">{label}</span>
                    {tab === "INVOICES" && proformaCount > 0 && (
                      <span className="rounded-full bg-[#00A9CE] px-2 py-0.5 text-[10px] font-extrabold text-white lg:mr-auto">
                        {proformaCount}
                      </span>
                    )}
                  </button>
                );
              })}
            </nav>
          </aside>
        )}

        <main className="min-w-0 flex-1">
          {ws.isLoading ? (
            <div className="flex min-h-[60vh] items-center justify-center">
              <Loader2
                className="h-9 w-9 animate-spin"
                style={{ color: "var(--primary)" }}
              />
            </div>
          ) : ws.selectedTab === "DASHBOARD" ? (
            <DashboardView
              exchangeRate={ws.exchangeRate}
              egpExchangeRate={ws.egpExchangeRate}
              baseCurrency={ws.baseCurrency}
              expiryAlertDays={ws.expiryAlertDays}
              expiredCount={ws.expiredProductsCount}
              expiringSoonCount={ws.expiringSoonProductsCount}
              products={ws.products}
              invoices={ws.invoices}
              customerRecords={ws.customerRecords}
              archivedCount={ws.archivedInvoices.length}
              teamCount={ws.members.length}
              inviteCode={ws.inviteCode}
              totalReceivablesUsd={ws.totalReceivablesUsd}
              debtorsCount={ws.debtorsCount}
              licenseRecord={ws.licenseRecord}
              cartItemCount={ws.cart.reduce((s, i) => s + i.qty, 0)}
              cartIsProforma={ws.selectedInvoiceType === InvoiceTypes.PROFORMA}
              onOpenTeam={() => setShowTeam(true)}
              onOpenDebts={() => setShowDebts(true)}
              onViewArchivedInvoices={() =>
                ws.openInvoicesWithFilter(InvoiceFilters.ARCHIVE)
              }
              onAddCustomer={(n, p) => ws.addCustomer(n, p, false)}
              onUpdateCustomerPhone={ws.updateCustomerPhone}
              onStartNewSale={() => ws.openNewSale(InvoiceTypes.FINAL)}
              onStartProforma={() => ws.openNewSale(InvoiceTypes.PROFORMA)}
              onResumeCart={() => ws.openNewSale(ws.selectedInvoiceType)}
              onViewProformaInvoices={() =>
                ws.openInvoicesWithFilter(InvoiceFilters.PROFORMA)
              }
              onViewLowStock={() => ws.openInventoryWithFilter("منخفض")}
              onViewOutStock={() => ws.openInventoryWithFilter("منتهي")}
              onViewExpiringProducts={() =>
                ws.openInventoryWithFilter("قريب الانتهاء")
              }
              onViewExpiredProducts={() =>
                ws.openInventoryWithFilter("منتهي الصلاحية")
              }
              onViewAllInventory={() => ws.openInventoryWithFilter("الكل")}
            />
          ) : ws.selectedTab === "NEW_SALE" ? (
            <NewSaleView
              products={ws.products}
              customers={ws.customers}
              exchangeRate={ws.exchangeRate}
              egpExchangeRate={ws.egpExchangeRate}
              baseCurrency={ws.baseCurrency}
              proformaCurrency={ws.proformaCurrency}
              invoiceType={ws.selectedInvoiceType}
              selectedCustomer={ws.selectedCustomer}
              paymentMethod={ws.paymentMethod}
              discountText={ws.discountText}
              initialPaidText={ws.initialPaidText}
              bankakRefText={ws.bankakRefText}
              cart={ws.cart}
              isSaving={ws.isSavingInvoice}
              onInvoiceTypeChange={ws.setInvoiceType}
              onProformaCurrencyChange={ws.setProformaCurrency}
              onSelectCustomer={ws.setSelectedCustomer}
              onAddCustomer={(n, p) => ws.addCustomer(n, p, true)}
              onSelectPaymentMethod={ws.setPaymentMethod}
              onDiscountChange={ws.setDiscountText}
              onInitialPaidChange={ws.setInitialPaidText}
              onBankakRefChange={ws.setBankakRefText}
              onIncrementItem={ws.incrementCartItem}
              onDecrementItem={ws.decrementCartItem}
              onSetItemQuantity={ws.setCartItemQuantity}
              onRemoveItem={ws.removeFromCart}
              onClearCart={ws.clearCart}
              onSaveInvoice={ws.saveCurrentInvoice}
            />
          ) : ws.selectedTab === "INVENTORY" ? (
            <InventoryView
              products={ws.products}
              exchangeRate={ws.exchangeRate}
              egpExchangeRate={ws.egpExchangeRate}
              baseCurrency={ws.baseCurrency}
              expiryAlertDays={ws.expiryAlertDays}
              statusFilter={ws.inventoryStatusFilter}
              onStatusFilterChange={ws.setInventoryStatusFilter}
              onSaveProduct={ws.saveProduct}
              onQuickRestock={ws.quickRestock}
              onDeleteProduct={ws.deleteProduct}
              onApplyShippingCosts={ws.applyShippingDistribution}
            />
          ) : (
            <InvoicesView
              companyName={ws.companyName}
              logoDataUrl={ws.logoDataUrl}
              primaryColorHex={ws.primaryColorHex}
              accentColorHex={ws.accentColorHex}
              bankakAccountNumber={ws.bankakAccountNumber}
              bankakAccountName={ws.bankakAccountName}
              exchangeRate={ws.exchangeRate}
              egpRate={ws.egpExchangeRate}
              baseCurrency={ws.baseCurrency}
              customerPhoneLookup={(name) =>
                ws.customerRecords.find((c) => c.name === name)?.phone ?? ""
              }
              invoices={ws.invoices}
              archivedInvoices={ws.archivedInvoices}
              members={ws.members}
              invoiceFilter={ws.invoiceListFilter}
              adminFilterUid={ws.invoiceAdminFilterUid}
              activeInvoiceNo={ws.activeInvoiceNo}
              onFilterChange={ws.setInvoiceListFilter}
              onAdminFilterChange={ws.setInvoiceAdminFilterUid}
              onSelectInvoice={ws.setActiveInvoiceNo}
              onOpenDebts={() => setShowDebts(true)}
              onUpdatePaymentStatus={ws.updateInvoicePaymentStatus}
              onUpdateInvoiceCurrency={ws.updateInvoiceCurrency}
              onConvertProforma={ws.convertProformaToFinal}
              onEditInCart={ws.loadInvoiceIntoCart}
              onSoftDelete={ws.softDeleteInvoice}
              onRestore={ws.restoreArchivedInvoice}
              onStartNewSale={() => ws.openNewSale(InvoiceTypes.FINAL)}
              onStartProforma={() => ws.openNewSale(InvoiceTypes.PROFORMA)}
              onToast={onToast}
            />
          )}
        </main>
      </div>

      {!isNewSale && (
        <nav className="no-print fixed inset-x-0 bottom-0 z-30 flex justify-center px-4 pb-[max(12px,env(safe-area-inset-bottom))] md:hidden">
          <div
            className="flex w-full max-w-sm items-center gap-1.5 rounded-full border p-1.5 shadow-xl"
            style={{
              background: "var(--nav-bg)",
              borderColor: "var(--nav-border)",
            }}
          >
            {NAV_ITEMS.map(({ tab, label, icon: Icon }) => {
              const active = ws.selectedTab === tab;
              return (
                <button
                  key={tab}
                  type="button"
                  onClick={() => ws.setSelectedTab(tab)}
                  className="press-spring relative flex min-h-[52px] flex-1 flex-col items-center justify-center gap-0.5 rounded-full text-[11px] font-bold cursor-pointer"
                  style={{
                    background: active
                      ? "var(--primary-container)"
                      : "transparent",
                    color: active
                      ? "var(--on-primary-container)"
                      : "var(--text-secondary)",
                  }}
                >
                  <div className="relative">
                    <Icon className="h-5 w-5" />
                    {tab === "INVOICES" && proformaCount > 0 && (
                      <span className="absolute -top-1.5 -left-2.5 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-[#00A9CE] px-1 text-[9px] font-extrabold text-white">
                        {proformaCount}
                      </span>
                    )}
                  </div>
                  <span>{label}</span>
                </button>
              );
            })}
          </div>
        </nav>
      )}

      {showSettings && (
        <SettingsModal
          companyName={ws.companyName}
          userEmail={user.email ?? ""}
          userDisplayName={
            user.displayName || user.email?.split("@")[0] || "أدمن"
          }
          isOwner={ws.isFounder}
          inviteCode={ws.inviteCode}
          companies={companies}
          activeCompanyId={activeCompany.companyId}
          canCreateNewCompany={canCreateNewCompany}
          baseCurrency={ws.baseCurrency}
          exchangeRate={ws.exchangeRate}
          egpExchangeRate={ws.egpExchangeRate}
          expiryAlertDays={ws.expiryAlertDays}
          themeMode={themeMode}
          initialExpandedSection={lastSettingsSection}
          onExpandedSectionChange={setLastSettingsSection}
          onThemeModeChange={onThemeModeChange}
          onUpdateBaseCurrency={ws.updateBaseCurrency}
          onUpdateUsdRate={ws.updateExchangeRate}
          onUpdateEgpRate={ws.updateEgpExchangeRate}
          onUpdateExpiryAlertDays={ws.updateExpiryAlertDays}
          onOpenCompanySettings={() => {
            setReturnToSettings(true);
            setShowSettings(false);
            setShowCompanySettings(true);
          }}
          onOpenTeam={() => {
            setReturnToSettings(true);
            setShowSettings(false);
            setShowTeam(true);
          }}
          onSelectCompany={onSelectCompany}
          onAddOrJoinCompany={onAddOrJoinCompany}
          onSignOut={onSignOut}
          onClose={() => {
            setShowSettings(false);
            setReturnToSettings(false);
            setLastSettingsSection("NONE");
          }}
        />
      )}

      {showSwitcher && (
        <CompanySwitcherModal
          companies={companies}
          activeCompanyId={activeCompany.companyId}
          userEmail={user.email ?? ""}
          canCreateNewCompany={canCreateNewCompany}
          onSelectCompany={onSelectCompany}
          onAddOrJoinCompany={onAddOrJoinCompany}
          onEditSettings={() => {
            setReturnToSettings(false);
            setShowCompanySettings(true);
          }}
          onSignOut={onSignOut}
          onClose={() => setShowSwitcher(false)}
        />
      )}

      {showCompanySettings && (
        <CompanyBankakModal
          companyName={ws.companyName}
          bankakAccountNumber={ws.bankakAccountNumber}
          bankakAccountName={ws.bankakAccountName}
          showBackButton={returnToSettings}
          onSave={ws.updateCompanySettings}
          onClose={() => {
            setShowCompanySettings(false);
            if (returnToSettings) {
              setReturnToSettings(false);
              setShowSettings(true);
            }
          }}
        />
      )}

      {showTeam && (
        <AdminTeamModal
          companyName={ws.companyName}
          inviteCode={ws.inviteCode}
          isInviteCodeActive={ws.isInviteCodeActive}
          members={ws.members}
          activeInvoices={ws.invoices}
          founderUid={ws.founderUid}
          isFounder={ws.isFounder}
          showBackButton={returnToSettings}
          onToggleInviteActive={ws.toggleInviteCodeActive}
          onToggleMemberActive={ws.setMemberActive}
          onToast={onToast}
          onClose={() => {
            setShowTeam(false);
            if (returnToSettings) {
              setReturnToSettings(false);
              setShowSettings(true);
            }
          }}
        />
      )}

      {showDebts && (
        <CustomerDebtsModal
          companyName={ws.companyName}
          exchangeRate={ws.exchangeRate}
          debts={ws.customerDebts}
          bankakAccountName={ws.platformSalesConfig.bankakAccountName}
          bankakAccountNumber={ws.platformSalesConfig.bankakAccountNumber}
          onRecordPayment={ws.recordCustomerPayment}
          onDeletePayment={ws.deleteCustomerPayment}
          onUpdatePhone={ws.updateCustomerPhone}
          onClose={() => setShowDebts(false)}
        />
      )}

      {showFounderConsole && ws.isPlatformFounder && (
        <FounderConsoleModal
          licenses={ws.allLicenses}
          salesConfig={ws.platformSalesConfig}
          companyTeams={ws.companyTeams}
          isLoadingTeams={ws.isLoadingCompanyTeams}
          deletingCompanyId={ws.deletingCompanyId}
          isLoading={ws.isLoadingAllLicenses}
          errorMessage={ws.allLicensesError}
          onRefresh={ws.refreshAllLicenses}
          onActivateLifetime={ws.activateLicense}
          onExtendTrial={ws.extendTrial}
          onSetLocked={ws.setLicenseLock}
          onDeleteCompany={ws.deleteCompany}
          onSaveSalesConfig={ws.saveSalesConfig}
          onToast={onToast}
          onClose={() => setShowFounderConsole(false)}
        />
      )}
    </div>
  );
}
