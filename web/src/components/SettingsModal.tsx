import { useEffect, useState } from "react";
import {
  ArrowLeftRight,
  Building2,
  CalendarClock,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronLeft,
  Landmark,
  LogOut,
  Monitor,
  Moon,
  PlusCircle,
  Sun,
  UserCheck,
  Users,
} from "lucide-react";
import {
  CurrencyCodes,
  DEFAULT_EGP_RATE,
  DEFAULT_EXPIRY_ALERT_DAYS,
  DEFAULT_USD_RATE,
  fmtNum,
  type ForeignCurrency,
  type UserCompanyMembership,
} from "../types/models";
import { ModalShell } from "./BrandUI";

export type ThemeMode = "system" | "light" | "dark";
export type SettingsSection =
  | "NONE"
  | "CURRENCY"
  | "EXPIRY"
  | "APPEARANCE"
  | "ACCOUNT";

export function SettingsModal({
  companyName,
  userEmail,
  userDisplayName,
  isOwner,
  inviteCode,
  companies,
  activeCompanyId,
  canCreateNewCompany,
  baseCurrency,
  exchangeRate,
  egpExchangeRate,
  expiryAlertDays,
  themeMode,
  initialExpandedSection = "NONE",
  onExpandedSectionChange,
  onThemeModeChange,
  onUpdateBaseCurrency,
  onUpdateUsdRate,
  onUpdateEgpRate,
  onUpdateExpiryAlertDays,
  onOpenCompanySettings,
  onOpenTeam,
  onSelectCompany,
  onAddOrJoinCompany,
  onSignOut,
  onClose,
}: {
  companyName: string;
  userEmail: string;
  userDisplayName: string;
  isOwner: boolean;
  inviteCode: string;
  companies: UserCompanyMembership[];
  activeCompanyId: string;
  canCreateNewCompany: boolean;
  baseCurrency: ForeignCurrency;
  exchangeRate: number;
  egpExchangeRate: number;
  expiryAlertDays: number;
  themeMode: ThemeMode;
  initialExpandedSection?: SettingsSection;
  onExpandedSectionChange?: (section: SettingsSection) => void;
  onThemeModeChange: (mode: ThemeMode) => void;
  onUpdateBaseCurrency: (curr: ForeignCurrency) => void;
  onUpdateUsdRate: (rate: number) => void;
  onUpdateEgpRate: (rate: number) => void;
  onUpdateExpiryAlertDays: (days: number) => void;
  onOpenCompanySettings: () => void;
  onOpenTeam: () => void;
  onSelectCompany: (id: string) => void;
  onAddOrJoinCompany: () => void;
  onSignOut: () => void;
  onClose: () => void;
}) {
  const [expanded, setExpanded] = useState<SettingsSection>(
    initialExpandedSection
  );

  useEffect(() => {
    setExpanded(initialExpandedSection);
  }, [initialExpandedSection]);

  const safeUsdRate = exchangeRate > 0 ? exchangeRate : DEFAULT_USD_RATE;
  const safeEgpRate = egpExchangeRate > 0 ? egpExchangeRate : DEFAULT_EGP_RATE;
  const safeAlertDays =
    expiryAlertDays >= 1 && expiryAlertDays <= 365
      ? Math.round(expiryAlertDays)
      : DEFAULT_EXPIRY_ALERT_DAYS;

  const [usdDraft, setUsdDraft] = useState(String(safeUsdRate));
  const [egpDraft, setEgpDraft] = useState(String(safeEgpRate));
  const [usdError, setUsdError] = useState<string | null>(null);
  const [egpError, setEgpError] = useState<string | null>(null);
  const [alertDraft, setAlertDraft] = useState(String(safeAlertDays));
  const [alertError, setAlertError] = useState<string | null>(null);
  const [confirmJump, setConfirmJump] = useState<{
    currency: ForeignCurrency;
    oldRate: number;
    newRate: number;
  } | null>(null);

  useEffect(() => {
    setUsdDraft(String(safeUsdRate));
    setUsdError(null);
  }, [safeUsdRate]);

  useEffect(() => {
    setEgpDraft(String(safeEgpRate));
    setEgpError(null);
  }, [safeEgpRate]);

  useEffect(() => {
    setAlertDraft(String(safeAlertDays));
    setAlertError(null);
  }, [safeAlertDays]);

  const parsedUsdDraft = Number.parseFloat(usdDraft);
  const parsedEgpDraft = Number.parseFloat(egpDraft);
  const parsedAlertDraft = Number.parseInt(alertDraft, 10);

  const usdDirty =
    Number.isFinite(parsedUsdDraft) &&
    Math.abs(parsedUsdDraft - safeUsdRate) > 0.001;
  const egpDirty =
    Number.isFinite(parsedEgpDraft) &&
    Math.abs(parsedEgpDraft - safeEgpRate) > 0.001;
  const alertDirty =
    Number.isFinite(parsedAlertDraft) && parsedAlertDraft !== safeAlertDays;

  const currencySummary =
    baseCurrency === "USD"
      ? `USD ($) • 1 $ = ${fmtNum(safeUsdRate)} ج.س`
      : `EGP (ج.م) • 1 ج.م = ${fmtNum(safeEgpRate)} ج.س`;

  const themeSummary =
    themeMode === "system"
      ? "حسب النظام (تلقائي)"
      : themeMode === "dark"
        ? "الوضع الداكن"
        : "الوضع الفاتح";

  const roleShort = isOwner ? "مالك الشركة" : "منضم بكود";
  const accountSummary = [userEmail || userDisplayName, roleShort]
    .filter(Boolean)
    .join(" • ");

  const toggle = (target: SettingsSection) => {
    setExpanded((prev) => {
      const next = prev === target ? "NONE" : target;
      onExpandedSectionChange?.(next);
      return next;
    });
  };

  const submitRate = (currency: ForeignCurrency) => {
    const raw = currency === "USD" ? usdDraft.trim() : egpDraft.trim();
    const parsed = Number.parseFloat(raw);
    const oldRate = currency === "USD" ? safeUsdRate : safeEgpRate;
    const setErr = currency === "USD" ? setUsdError : setEgpError;
    if (!raw || !Number.isFinite(parsed) || parsed <= 0) {
      setErr("أدخل سعر صرف صحيح أكبر من صفر");
      return;
    }
    setErr(null);
    if (oldRate > 0 && Math.abs(parsed - oldRate) / oldRate > 0.3) {
      setConfirmJump({ currency, oldRate, newRate: parsed });
      return;
    }
    if (currency === "USD") onUpdateUsdRate(parsed);
    else onUpdateEgpRate(parsed);
  };

  const submitAlertDays = (rawDays?: number) => {
    const parsed = rawDays ?? Number.parseInt(alertDraft.trim(), 10);
    if (!Number.isFinite(parsed) || parsed < 1 || parsed > 365) {
      setAlertError("أدخل عدداً صحيحاً بين 1 و 365 يوماً");
      return;
    }
    setAlertError(null);
    setAlertDraft(String(parsed));
    onUpdateExpiryAlertDays(parsed);
  };

  return (
    <ModalShell
      title="الإعدادات"
      subtitle={companyName || "DentStock"}
      onClose={onClose}
      maxWidth="max-w-lg"
    >
      <div className="flex flex-col gap-4">
        {/* Unified Opaque List Menu */}
        <div
          className="overflow-hidden rounded-3xl border shadow-xs"
          style={{
            background: "var(--bg-card)",
            borderColor: "var(--border-subtle)",
          }}
        >
          {/* 1. Expandable: Appearance / Theme Mode */}
          <AccordionRow
            icon={
              themeMode === "dark" ? (
                <Moon className="h-5 w-5" />
              ) : themeMode === "light" ? (
                <Sun className="h-5 w-5" />
              ) : (
                <Monitor className="h-5 w-5" />
              )
            }
            iconStyle={{
              background: "var(--primary-container)",
              color: "var(--on-primary-container)",
            }}
            title="المظهر (الثيم)"
            subtitle={themeSummary}
            expanded={expanded === "APPEARANCE"}
            onClick={() => toggle("APPEARANCE")}
          />
          {expanded === "APPEARANCE" && (
            <div
              className="flex flex-col gap-3 border-t p-4"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
              }}
            >
              <p
                className="text-xs leading-relaxed"
                style={{ color: "var(--text-secondary)" }}
              >
                يتبع التطبيق إعدادات النظام تلقائياً، أو يمكنك تثبيت الوضع
                الفاتح أو الداكن.
              </p>
              <div
                className="grid grid-cols-3 gap-1.5 rounded-2xl border p-1"
                style={{
                  background: "var(--bg-card)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                {(
                  [
                    { mode: "system", label: "النظام", Icon: Monitor },
                    { mode: "light", label: "فاتح", Icon: Sun },
                    { mode: "dark", label: "داكن", Icon: Moon },
                  ] as const
                ).map(({ mode, label, Icon }) => {
                  const isActive = themeMode === mode;
                  return (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => onThemeModeChange(mode)}
                      className="press-spring flex min-h-[48px] flex-col items-center justify-center gap-1 rounded-xl px-2 py-1.5 text-xs font-extrabold cursor-pointer"
                      style={{
                        background: isActive ? "var(--primary)" : "transparent",
                        color: isActive
                          ? "var(--on-primary)"
                          : "var(--text-primary)",
                      }}
                    >
                      <Icon className="h-4 w-4" />
                      <span>{label}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {/* 2. Expandable: Currency & Exchange Rates */}
          <div
            className="border-t"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            <AccordionRow
              icon={<ArrowLeftRight className="h-5 w-5" />}
              iconStyle={{
                background: "var(--primary-container)",
                color: "var(--on-primary-container)",
              }}
              title="العملة وأسعار الصرف"
              subtitle={currencySummary}
              expanded={expanded === "CURRENCY"}
              onClick={() => toggle("CURRENCY")}
            />
            {expanded === "CURRENCY" && (
              <div
                className="flex flex-col gap-3 border-t p-4"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <p
                  className="text-xs leading-relaxed"
                  style={{ color: "var(--text-secondary)" }}
                >
                  تغيير العملة أو السعر ينطبق على الفواتير والأصناف الجديدة فقط
                  مع الاحتفاظ بالقديم كما هو.
                </p>

                <div
                  className="grid grid-cols-2 gap-1.5 rounded-2xl border p-1"
                  style={{
                    background: "var(--bg-card)",
                    borderColor: "var(--border-subtle)",
                  }}
                >
                  {(["USD", "EGP"] as const).map((curr) => {
                    const isActive = baseCurrency === curr;
                    return (
                      <button
                        key={curr}
                        type="button"
                        onClick={() => {
                          if (!isActive) onUpdateBaseCurrency(curr);
                        }}
                        className="press-spring flex min-h-[48px] items-center justify-center gap-1.5 rounded-xl px-3 text-xs font-extrabold cursor-pointer"
                        style={{
                          background: isActive
                            ? "var(--primary)"
                            : "transparent",
                          color: isActive
                            ? "var(--on-primary)"
                            : "var(--text-primary)",
                        }}
                      >
                        {isActive && <Check className="h-3.5 w-3.5" />}
                        <span>
                          {curr === "USD" ? "دولار (USD $)" : "جنيه مصري (ج.م)"}
                        </span>
                      </button>
                    );
                  })}
                </div>

                <RateEquationField
                  currency="USD"
                  label="الدولار الأمريكي"
                  equationPrefix="1 $ ="
                  isActive={baseCurrency === "USD"}
                  draft={usdDraft}
                  savedRate={safeUsdRate}
                  dirty={usdDirty}
                  error={usdError}
                  onDraftChange={(v) => {
                    setUsdDraft(v);
                    setUsdError(null);
                  }}
                  onSave={() => submitRate("USD")}
                />

                <RateEquationField
                  currency="EGP"
                  label="الجنيه المصري"
                  equationPrefix="1 ج.م ="
                  isActive={baseCurrency === "EGP"}
                  draft={egpDraft}
                  savedRate={safeEgpRate}
                  dirty={egpDirty}
                  error={egpError}
                  onDraftChange={(v) => {
                    setEgpDraft(v);
                    setEgpError(null);
                  }}
                  onSave={() => submitRate("EGP")}
                />
              </div>
            )}
          </div>

          {/* 3. Expandable: Expiry Alert Window */}
          <div
            className="border-t"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            <AccordionRow
              icon={<CalendarClock className="h-5 w-5" />}
              iconStyle={{
                background: "var(--low-bg)",
                color: "var(--low-fg)",
              }}
              title="تنبيهات صلاحية الانتهاء"
              subtitle={`قبل ${safeAlertDays} يوماً`}
              expanded={expanded === "EXPIRY"}
              onClick={() => toggle("EXPIRY")}
            />
            {expanded === "EXPIRY" && (
              <div
                className="flex flex-col gap-3 border-t p-4"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <p
                  className="text-xs"
                  style={{ color: "var(--text-secondary)" }}
                >
                  إظهار تنبيه للأصناف التي تنتهي خلال {safeAlertDays} يوماً أو
                  أقل.
                </p>

                <div className="grid grid-cols-4 gap-1.5">
                  {[30, 60, 90, 120].map((preset) => {
                    const active = safeAlertDays === preset;
                    return (
                      <button
                        key={preset}
                        type="button"
                        onClick={() => submitAlertDays(preset)}
                        className="press-spring min-h-[48px] rounded-xl border text-xs font-extrabold cursor-pointer"
                        style={{
                          background: active
                            ? "var(--primary)"
                            : "var(--bg-card)",
                          color: active
                            ? "var(--on-primary)"
                            : "var(--text-primary)",
                          borderColor: active
                            ? "var(--primary)"
                            : "var(--border-subtle)",
                        }}
                      >
                        {preset} يوم
                      </button>
                    );
                  })}
                </div>

                <div className="flex items-center gap-2">
                  <span
                    className="shrink-0 text-xs font-bold"
                    style={{ color: "var(--text-secondary)" }}
                  >
                    مدة مخصصة:
                  </span>
                  <input
                    type="number"
                    min={1}
                    max={365}
                    dir="ltr"
                    value={alertDraft}
                    onChange={(e) => {
                      setAlertDraft(e.target.value);
                      setAlertError(null);
                    }}
                    onKeyDown={(e) => {
                      if (e.key === "Enter") submitAlertDays();
                    }}
                    className="font-latin min-h-[48px] min-w-0 flex-1 rounded-xl border px-3 text-sm font-extrabold outline-none"
                    style={{
                      background: "var(--bg-card)",
                      borderColor: alertError
                        ? "var(--out-fg)"
                        : "var(--border-subtle)",
                      color: "var(--text-primary)",
                    }}
                  />
                  <span
                    className="shrink-0 text-xs font-bold"
                    style={{ color: "var(--text-secondary)" }}
                  >
                    يوم
                  </span>
                  <button
                    type="button"
                    disabled={!alertDirty}
                    onClick={() => submitAlertDays()}
                    className="press-spring min-h-[48px] shrink-0 rounded-full px-4 text-xs font-extrabold cursor-pointer disabled:opacity-40"
                    style={{
                      background: "var(--primary)",
                      color: "var(--on-primary)",
                    }}
                  >
                    حفظ
                  </button>
                </div>
                {alertError && (
                  <p
                    className="text-[11px] font-bold"
                    style={{ color: "var(--out-fg)" }}
                  >
                    {alertError}
                  </p>
                )}
              </div>
            )}
          </div>

          {/* 4. Navigation Row: Company Customization (returns straight back here) */}
          <div
            className="border-t"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            <NavRow
              icon={<Landmark className="h-5 w-5" />}
              iconStyle={{
                background: "var(--primary-container)",
                color: "var(--on-primary-container)",
              }}
              title="تخصيص الشركة"
              subtitle="الاسم وحساب بنكك"
              onClick={onOpenCompanySettings}
            />
          </div>

          {/* 5. Navigation Row: Team & Invite Code (returns straight back here) */}
          <div
            className="border-t"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            <NavRow
              icon={<Users className="h-5 w-5" />}
              iconStyle={{
                background: "var(--proforma-bg)",
                color: "var(--proforma-fg)",
              }}
              title="الفريق وكود الدعوة"
              subtitle={
                inviteCode
                  ? `كود الدعوة: ${inviteCode}`
                  : "إدارة الأدمنز والأعضاء"
              }
              onClick={onOpenTeam}
            />
          </div>

          {/* 6. Expandable: Account & Branches */}
          <div
            className="border-t"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            <AccordionRow
              icon={<UserCheck className="h-5 w-5" />}
              iconStyle={{
                background: "var(--bg-surface-container)",
                color: "var(--text-primary)",
              }}
              title="الحساب والفروع"
              subtitle={accountSummary || "بيانات الدخول والشركات"}
              expanded={expanded === "ACCOUNT"}
              onClick={() => toggle("ACCOUNT")}
            />
            {expanded === "ACCOUNT" && (
              <div
                className="flex flex-col gap-3 border-t p-4"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <div className="min-w-0">
                  <p className="truncate text-sm font-extrabold">
                    {userDisplayName || "مستخدم DentStock"}
                  </p>
                  {userEmail && (
                    <p
                      className="font-latin truncate text-xs"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      {userEmail}
                    </p>
                  )}
                  <span
                    className="mt-2 inline-flex items-center rounded-full px-2.5 py-0.5 text-[11px] font-extrabold"
                    style={{
                      background: isOwner
                        ? "var(--primary-container)"
                        : "var(--in-bg)",
                      color: isOwner
                        ? "var(--on-primary-container)"
                        : "var(--in-fg)",
                    }}
                  >
                    {isOwner
                      ? "مسجل كمالك الشركة (بالإيميل)"
                      : "منضم كفرد / أدمن (بكود الدعوة)"}
                  </span>
                </div>

                {companies.length > 1 && (
                  <div
                    className="flex flex-col gap-1.5 border-t pt-3"
                    style={{ borderColor: "var(--border-subtle)" }}
                  >
                    <p
                      className="text-[11px] font-bold"
                      style={{ color: "var(--text-secondary)" }}
                    >
                      تبديل الشركة أو الفرع:
                    </p>
                    {companies.map((cmp) => {
                      const selected = cmp.companyId === activeCompanyId;
                      return (
                        <button
                          key={cmp.companyId}
                          type="button"
                          disabled={!cmp.isActive}
                          onClick={() => {
                            onSelectCompany(cmp.companyId);
                            onClose();
                          }}
                          className="press-spring flex min-h-[48px] w-full items-center gap-2.5 rounded-2xl border px-3 text-right cursor-pointer disabled:opacity-50"
                          style={{
                            background: selected
                              ? "var(--primary-container)"
                              : "var(--bg-card)",
                            borderColor: selected
                              ? "var(--primary)"
                              : "var(--border-subtle)",
                            color: "var(--text-primary)",
                          }}
                        >
                          <Building2
                            className="h-4 w-4 shrink-0"
                            style={{ color: "var(--primary)" }}
                          />
                          <span className="min-w-0 flex-1 truncate text-xs font-extrabold">
                            {cmp.companyName}
                          </span>
                          {selected && (
                            <CheckCircle2
                              className="h-4 w-4 shrink-0"
                              style={{ color: "var(--primary)" }}
                            />
                          )}
                        </button>
                      );
                    })}
                  </div>
                )}

                <button
                  type="button"
                  onClick={() => {
                    onClose();
                    onAddOrJoinCompany();
                  }}
                  className="press-spring flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full text-xs font-extrabold cursor-pointer"
                  style={{
                    background: "var(--primary)",
                    color: "var(--on-primary)",
                  }}
                >
                  <PlusCircle className="h-4 w-4" />
                  <span>
                    {canCreateNewCompany
                      ? "إضافة شركة / فرع جديد"
                      : "الانضمام بكود دعوة"}
                  </span>
                </button>
              </div>
            )}
          </div>
        </div>

        {/* Clean Sign Out Action */}
        <button
          type="button"
          onClick={() => {
            onClose();
            onSignOut();
          }}
          className="press-spring flex min-h-[50px] w-full items-center justify-center gap-2 rounded-full border text-sm font-extrabold cursor-pointer"
          style={{
            background: "var(--bg-card)",
            borderColor: "var(--out-fg)",
            color: "var(--out-fg)",
          }}
        >
          <LogOut className="h-4 w-4" />
          <span>تسجيل الخروج</span>
        </button>
      </div>

      {confirmJump && (
        <ModalShell
          title="تأكيد تغيير كبير في سعر الصرف"
          onClose={() => setConfirmJump(null)}
          maxWidth="max-w-sm"
        >
          <div className="flex flex-col gap-4">
            <p className="text-sm leading-relaxed">
              السعر الجديد لـ{" "}
              <strong>{CurrencyCodes.labelAr(confirmJump.currency)}</strong>{" "}
              يختلف بأكثر من <strong>30%</strong> عن السعر الحالي:
            </p>
            <div
              className="rounded-2xl p-3 text-center text-sm font-extrabold"
              style={{
                background: "var(--low-bg)",
                color: "var(--low-fg)",
              }}
            >
              {fmtNum(confirmJump.oldRate)} ← {fmtNum(confirmJump.newRate)} ج.س
            </div>
            <div className="flex gap-2.5">
              <button
                type="button"
                onClick={() => setConfirmJump(null)}
                className="min-h-[48px] flex-1 rounded-full border text-sm font-bold cursor-pointer"
                style={{
                  background: "var(--bg-card)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              >
                إلغاء
              </button>
              <button
                type="button"
                onClick={() => {
                  if (confirmJump.currency === "USD") {
                    onUpdateUsdRate(confirmJump.newRate);
                  } else {
                    onUpdateEgpRate(confirmJump.newRate);
                  }
                  setConfirmJump(null);
                }}
                className="min-h-[48px] flex-1 rounded-full text-sm font-extrabold cursor-pointer"
                style={{
                  background: "var(--primary)",
                  color: "var(--on-primary)",
                }}
              >
                تأكيد الحفظ
              </button>
            </div>
          </div>
        </ModalShell>
      )}
    </ModalShell>
  );
}

function AccordionRow({
  icon,
  iconStyle,
  title,
  subtitle,
  expanded,
  onClick,
}: {
  icon: React.ReactNode;
  iconStyle: React.CSSProperties;
  title: string;
  subtitle: string;
  expanded: boolean;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex min-h-[68px] w-full items-center gap-3 px-4 py-3 text-right transition-colors hover:brightness-95 cursor-pointer"
      style={{
        background: expanded ? "var(--bg-surface-low)" : "var(--bg-card)",
        color: "var(--text-primary)",
      }}
    >
      <span
        className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
        style={iconStyle}
      >
        {icon}
      </span>
      <span className="min-w-0 flex-1">
        <span className="block truncate text-sm font-extrabold">{title}</span>
        <span
          className="block truncate text-xs font-semibold"
          style={{ color: "var(--text-secondary)" }}
        >
          {subtitle}
        </span>
      </span>
      <ChevronDown
        className={`h-5 w-5 shrink-0 transition-transform duration-200 ${
          expanded ? "rotate-180" : ""
        }`}
        style={{ color: "var(--text-secondary)" }}
      />
    </button>
  );
}

function NavRow({
  icon,
  iconStyle,
  title,
  subtitle,
  onClick,
}: {
  icon: React.ReactNode;
  iconStyle: React.CSSProperties;
  title: string;
  subtitle: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex min-h-[68px] w-full items-center gap-3 px-4 py-3 text-right transition-colors hover:brightness-95 cursor-pointer"
      style={{
        background: "var(--bg-card)",
        color: "var(--text-primary)",
      }}
    >
      <span
        className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
        style={iconStyle}
      >
        {icon}
      </span>
      <span className="min-w-0 flex-1">
        <span className="block truncate text-sm font-extrabold">{title}</span>
        <span
          className="block truncate text-xs font-semibold"
          style={{ color: "var(--text-secondary)" }}
        >
          {subtitle}
        </span>
      </span>
      <ChevronLeft
        className="h-5 w-5 shrink-0"
        style={{ color: "var(--text-secondary)" }}
      />
    </button>
  );
}

function RateEquationField({
  currency,
  label,
  equationPrefix,
  isActive,
  draft,
  savedRate,
  dirty,
  error,
  onDraftChange,
  onSave,
}: {
  currency: ForeignCurrency;
  label: string;
  equationPrefix: string;
  isActive: boolean;
  draft: string;
  savedRate: number;
  dirty: boolean;
  error: string | null;
  onDraftChange: (v: string) => void;
  onSave: () => void;
}) {
  const numericPreview = Number.parseFloat(draft);
  const previewRate =
    Number.isFinite(numericPreview) && numericPreview > 0
      ? numericPreview
      : savedRate;
  const symbol = CurrencyCodes.symbol(currency);

  return (
    <div
      className="flex flex-col gap-2 rounded-2xl border-[1.5px] p-3"
      style={{
        background: "var(--bg-card)",
        borderColor: error
          ? "var(--out-fg)"
          : isActive
            ? "var(--primary)"
            : "var(--border-subtle)",
      }}
    >
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs font-extrabold">{label}</span>
        {isActive && (
          <span
            className="rounded-full px-2.5 py-0.5 text-[10px] font-extrabold"
            style={{
              background: "var(--primary)",
              color: "var(--on-primary)",
            }}
          >
            النشط حالياً
          </span>
        )}
      </div>

      <div className="flex items-center gap-2">
        <span
          className="font-latin shrink-0 text-sm font-extrabold"
          style={{
            color: isActive ? "var(--primary)" : "var(--text-secondary)",
          }}
        >
          {equationPrefix}
        </span>
        <input
          type="number"
          step="any"
          dir="ltr"
          value={draft}
          onChange={(e) => onDraftChange(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter" && dirty) onSave();
          }}
          className="font-latin min-h-[48px] min-w-0 flex-1 rounded-xl border px-3 text-sm font-extrabold outline-none"
          style={{
            background: "var(--bg-surface-low)",
            borderColor: error
              ? "var(--out-fg)"
              : isActive
                ? "var(--primary)"
                : "var(--border-subtle)",
            color: "var(--text-primary)",
          }}
        />
        <span
          className="shrink-0 text-xs font-bold"
          style={{ color: "var(--text-secondary)" }}
        >
          ج.س
        </span>
        <button
          type="button"
          disabled={!dirty}
          onClick={onSave}
          className="press-spring min-h-[48px] shrink-0 rounded-full px-4 text-xs font-extrabold cursor-pointer disabled:opacity-40"
          style={{
            background: isActive ? "var(--primary)" : "var(--text-primary)",
            color: "var(--on-primary)",
          }}
        >
          حفظ
        </button>
      </div>

      {error ? (
        <p className="text-[11px] font-bold" style={{ color: "var(--out-fg)" }}>
          {error}
        </p>
      ) : (
        <p
          className="text-[11px] font-semibold"
          style={{ color: "var(--text-secondary)" }}
        >
          معاينة: <strong className="font-latin">100 {symbol}</strong> ={" "}
          <strong>{fmtNum(100 * previewRate)} ج.س</strong>
        </p>
      )}
    </div>
  );
}
