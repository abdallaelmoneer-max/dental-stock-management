import { useEffect, useMemo, useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Clock,
  Copy,
  Loader2,
  Lock,
  MessageCircle,
  RefreshCw,
  Settings,
  ShieldCheck,
  Trash2,
  Unlock,
  Users,
} from "lucide-react";
import { openWhatsApp, salesTemplates } from "../lib/shareInvoice";
import {
  CompanyRole,
  fmtNum,
  LicensePlans,
  LicenseStatus,
  remainingTrialDays,
  type CompanyMember,
  type LicenseRecord,
  type PlatformSalesConfig,
} from "../types/models";
import { ModalShell } from "./BrandUI";

export function FounderConsoleModal({
  licenses,
  salesConfig,
  companyTeams = {},
  isLoadingTeams = false,
  deletingCompanyId = null,
  isLoading = false,
  errorMessage = null,
  onRefresh,
  onActivateLifetime,
  onExtendTrial,
  onSetLocked,
  onDeleteCompany,
  onSaveSalesConfig,
  onToast,
  onClose,
}: {
  licenses: LicenseRecord[];
  salesConfig: PlatformSalesConfig;
  companyTeams?: Record<string, CompanyMember[]>;
  isLoadingTeams?: boolean;
  deletingCompanyId?: string | null;
  isLoading?: boolean;
  errorMessage?: string | null;
  onRefresh?: () => void;
  onActivateLifetime: (params: {
    companyId: string;
    planType: string;
    bankakRef: string;
    amountPaidSdg: number;
    notes: string;
  }) => Promise<void>;
  onExtendTrial: (companyId: string, days?: number) => Promise<void>;
  onSetLocked: (companyId: string, locked: boolean) => Promise<void>;
  onDeleteCompany?: (lic: LicenseRecord) => Promise<void>;
  onSaveSalesConfig: (cfg: PlatformSalesConfig) => Promise<void>;
  onToast: (msg: string, tone?: "info" | "success" | "error") => void;
  onClose: () => void;
}) {
  const [tab, setTab] = useState<"COMPANIES" | "SCRIPTS" | "SETTINGS">(
    "COMPANIES"
  );
  const [filter, setFilter] = useState<"ALL" | "TRIAL" | "ACTIVE" | "EXPIRED">(
    "ALL"
  );
  const [activateTarget, setActivateTarget] = useState<LicenseRecord | null>(
    null
  );
  const [deleteTarget, setDeleteTarget] = useState<LicenseRecord | null>(null);
  const [expandedTeams, setExpandedTeams] = useState<Record<string, boolean>>({});
  const [planType, setPlanType] = useState<string>(
    LicensePlans.STANDARD_LIFETIME
  );
  const [bankakRef, setBankakRef] = useState("");
  const [amountSdg, setAmountSdg] = useState("");
  const [notes, setNotes] = useState("");

  const [cfgDraft, setCfgDraft] = useState<PlatformSalesConfig>(salesConfig);

  useEffect(() => {
    if (onRefresh && (licenses.length === 0 || errorMessage)) {
      onRefresh();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const stats = useMemo(() => {
    const active = licenses.filter((l) => l.status === LicenseStatus.ACTIVE);
    const trial = licenses.filter(
      (l) => l.status === LicenseStatus.TRIAL && Date.now() <= l.trialEndsAtMs
    );
    const expired = licenses.filter(
      (l) =>
        l.status === LicenseStatus.LOCKED ||
        (l.status === LicenseStatus.TRIAL && Date.now() > l.trialEndsAtMs)
    );
    const revenueSdg = active.reduce((s, l) => s + l.amountPaidSdg, 0);
    const totalTeamMembers = licenses.reduce(
      (sum, l) => sum + (companyTeams[l.companyId]?.length ?? 0),
      0
    );
    return {
      active: active.length,
      trial: trial.length,
      expired: expired.length,
      revenueSdg,
      totalTeamMembers,
    };
  }, [licenses, companyTeams]);

  const filtered = useMemo(() => {
    return licenses.filter((l) => {
      if (filter === "ACTIVE") return l.status === LicenseStatus.ACTIVE;
      if (filter === "TRIAL")
        return l.status === LicenseStatus.TRIAL && Date.now() <= l.trialEndsAtMs;
      if (filter === "EXPIRED")
        return (
          l.status === LicenseStatus.LOCKED ||
          (l.status === LicenseStatus.TRIAL && Date.now() > l.trialEndsAtMs)
        );
      return true;
    });
  }, [licenses, filter]);

  const handleCopy = async (text: string, label: string) => {
    try {
      await navigator.clipboard.writeText(text);
      onToast(`تم نسخ ${label}`, "success");
    } catch {
      onToast("تعذر النسخ", "error");
    }
  };

  return (
    <ModalShell
      title="لوحة تحكم المؤسس — DentStock"
      subtitle="إدارة التراخيص والتفعيل بنقرة واحدة (معزولة بالكامل عن بيانات الشركات الخاصة)"
      onClose={onClose}
      maxWidth="max-w-3xl"
    >
      <div className="flex flex-col gap-4">
        {/* Tabs */}
        <div className="grid grid-cols-3 gap-2">
          {[
            { id: "COMPANIES" as const, label: "الشركات والتراخيص", icon: ShieldCheck },
            { id: "SCRIPTS" as const, label: "سكربتات المبيعات", icon: MessageCircle },
            { id: "SETTINGS" as const, label: "إعدادات بنكك وواتساب", icon: Settings },
          ].map(({ id, label, icon: Icon }) => {
            const active = tab === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setTab(id)}
                className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-full border px-2 text-xs font-extrabold cursor-pointer"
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
                <Icon className="h-4 w-4 shrink-0" />
                <span className="truncate">{label}</span>
              </button>
            );
          })}
        </div>

        {tab === "COMPANIES" && (
          <>
            {/* KPIs */}
            <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-5">
              <StatBox label="مفعّل مدى الحياة" value={String(stats.active)} tone="in" />
              <StatBox label="تجريبي نشط" value={String(stats.trial)} tone="default" />
              <StatBox label="منتهي / مقفل" value={String(stats.expired)} tone="out" />
              <StatBox
                label="أعضاء الفرق"
                value={isLoadingTeams && stats.totalTeamMembers === 0 ? "..." : String(stats.totalTeamMembers)}
                tone="default"
              />
              <StatBox label="إيراد بنكك (ج.س)" value={fmtNum(stats.revenueSdg)} tone="gold" />
            </div>

            {/* Filter Chips + Refresh */}
            <div className="flex items-center gap-2 overflow-x-auto pb-1">
              {[
                { id: "ALL" as const, label: `الكل (${licenses.length})` },
                { id: "TRIAL" as const, label: `تجريبي (${stats.trial})` },
                { id: "ACTIVE" as const, label: `مفعّل (${stats.active})` },
                { id: "EXPIRED" as const, label: `منتهي/مقفل (${stats.expired})` },
              ].map((f) => (
                <button
                  key={f.id}
                  type="button"
                  onClick={() => setFilter(f.id)}
                  className="shrink-0 min-h-[38px] rounded-full border px-4 text-xs font-bold cursor-pointer"
                  style={{
                    background:
                      filter === f.id
                        ? "var(--primary-container)"
                        : "var(--bg-card)",
                    borderColor:
                      filter === f.id
                        ? "var(--primary)"
                        : "var(--border-subtle)",
                  }}
                >
                  {f.label}
                </button>
              ))}
              {onRefresh && (
                <button
                  type="button"
                  onClick={onRefresh}
                  disabled={isLoading}
                  className="ms-auto flex shrink-0 min-h-[38px] items-center gap-1.5 rounded-full border px-3.5 text-xs font-bold cursor-pointer disabled:opacity-60"
                  style={{
                    borderColor: "var(--primary)",
                    color: "var(--primary)",
                    background: "var(--bg-card)",
                  }}
                >
                  <RefreshCw className={`h-3.5 w-3.5 ${isLoading ? "animate-spin" : ""}`} />
                  <span>تحديث</span>
                </button>
              )}
            </div>

            {errorMessage && (
              <div
                className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border px-4 py-3 text-xs font-bold"
                style={{
                  background: "var(--out-bg)",
                  color: "var(--out-fg)",
                  borderColor: "var(--out-fg)",
                }}
              >
                <span>تعذر تحميل الشركات: {errorMessage}</span>
                {onRefresh && (
                  <button
                    type="button"
                    onClick={onRefresh}
                    className="rounded-full border border-current px-3 py-1 font-extrabold cursor-pointer"
                  >
                    إعادة المحاولة
                  </button>
                )}
              </div>
            )}

            {/* Licenses List */}
            {isLoading && licenses.length === 0 ? (
              <div
                className="flex flex-col items-center justify-center gap-2 rounded-2xl p-8 text-sm font-bold"
                style={{
                  background: "var(--bg-surface-container)",
                  color: "var(--text-secondary)",
                }}
              >
                <Loader2 className="h-6 w-6 animate-spin" style={{ color: "var(--primary)" }} />
                <span>جاري جلب الشركات المسجلة من السحابة...</span>
              </div>
            ) : filtered.length === 0 ? (
              <div
                className="flex flex-col items-center gap-2 rounded-2xl p-6 text-center"
                style={{
                  background: "var(--bg-surface-container)",
                  color: "var(--text-secondary)",
                }}
              >
                <p className="text-sm font-bold">
                  {licenses.length === 0
                    ? "لا توجد شركات ظاهرة حالياً."
                    : "لا توجد شركات في هذا التصنيف حالياً."}
                </p>
                <p className="text-xs">
                  اضغط تحديث للتحقق من أحدث الشركات المسجلة على الخادم.
                </p>
                {onRefresh && (
                  <button
                    type="button"
                    onClick={onRefresh}
                    className="mt-1 flex min-h-[40px] items-center gap-1.5 rounded-full border px-4 text-xs font-bold cursor-pointer"
                    style={{
                      borderColor: "var(--primary)",
                      color: "var(--primary)",
                    }}
                  >
                    <RefreshCw className="h-3.5 w-3.5" />
                    <span>تحديث الآن</span>
                  </button>
                )}
              </div>
            ) : (
              <div className="flex max-h-[420px] flex-col gap-2.5 overflow-y-auto">
                {filtered.map((lic) => {
                  const daysLeft = remainingTrialDays(lic);
                  const expired =
                    lic.status === LicenseStatus.TRIAL && daysLeft <= 0;
                  const members = companyTeams[lic.companyId];
                  const memberCount = members?.length ?? 0;
                  const activeCount = members?.filter((m) => m.isActive).length ?? 0;
                  const isTeamExpanded = Boolean(expandedTeams[lic.companyId]);
                  const isDeleting = deletingCompanyId === lic.companyId;
                  const teamCountLabel =
                    memberCount === 0
                      ? isLoadingTeams
                        ? "جاري حساب الفريق..."
                        : "لا يوجد أعضاء"
                      : memberCount === 1
                        ? "عضو واحد"
                        : memberCount === 2
                          ? "عضوان"
                          : `${memberCount} أعضاء`;
                  return (
                    <div
                      key={lic.companyId}
                      className="flex flex-col gap-2.5 rounded-2xl border p-4"
                      style={{
                        background: "var(--bg-surface-low)",
                        borderColor: "var(--border-subtle)",
                      }}
                    >
                      <div className="flex flex-wrap items-start justify-between gap-2">
                        <div>
                          <p className="text-sm font-extrabold">
                            {lic.companyName}
                          </p>
                          <p
                            className="font-latin text-[11px]"
                            style={{ color: "var(--text-secondary)" }}
                          >
                            {lic.ownerEmail || lic.ownerName} • {lic.companyId}
                          </p>
                        </div>
                        <span
                          className="rounded-full px-3 py-1 text-[11px] font-extrabold"
                          style={
                            lic.status === LicenseStatus.ACTIVE
                              ? { background: "var(--in-bg)", color: "var(--in-fg)" }
                              : lic.status === LicenseStatus.LOCKED || expired
                                ? { background: "var(--out-bg)", color: "var(--out-fg)" }
                                : { background: "var(--proforma-bg)", color: "var(--proforma-fg)" }
                          }
                        >
                          {lic.status === LicenseStatus.ACTIVE
                            ? LicensePlans.labelAr(lic.planType)
                            : lic.status === LicenseStatus.LOCKED
                              ? "مقفل"
                              : expired
                                ? "انتهت التجربة"
                                : `تجريبي (${daysLeft} يوم)`}
                        </span>
                      </div>

                      {/* Tappable team count chip */}
                      <div className="flex flex-col gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            setExpandedTeams((prev) => ({
                              ...prev,
                              [lic.companyId]: !prev[lic.companyId],
                            }))
                          }
                          className="flex w-fit min-h-[34px] items-center gap-1.5 rounded-full border px-3 text-xs font-bold cursor-pointer"
                          style={{
                            background: "var(--bg-card)",
                            borderColor: isTeamExpanded
                              ? "var(--primary)"
                              : "var(--border-subtle)",
                            color: "var(--text-primary)",
                          }}
                        >
                          <Users className="h-3.5 w-3.5" style={{ color: "var(--primary)" }} />
                          <span>
                            الفريق: {teamCountLabel}
                            {memberCount > 0 ? ` (${activeCount} نشط)` : ""}
                          </span>
                          {isTeamExpanded ? (
                            <ChevronUp className="h-3.5 w-3.5 opacity-75" />
                          ) : (
                            <ChevronDown className="h-3.5 w-3.5 opacity-75" />
                          )}
                        </button>

                        {isTeamExpanded && (
                          <div
                            className="flex flex-col gap-1.5 rounded-xl border p-2.5"
                            style={{
                              background: "var(--bg-card)",
                              borderColor: "var(--border-subtle)",
                            }}
                          >
                            {!members || members.length === 0 ? (
                              <p
                                className="text-[11px] font-semibold"
                                style={{ color: "var(--text-secondary)" }}
                              >
                                {isLoadingTeams
                                  ? "جاري تحميل أعضاء الفريق..."
                                  : "لا توجد بيانات أعضاء لهذا الحساب."}
                              </p>
                            ) : (
                              members.map((m) => (
                                <div
                                  key={m.uid}
                                  className="flex items-center justify-between gap-2 rounded-lg px-2 py-1.5"
                                  style={{ background: "var(--bg-surface-low)" }}
                                >
                                  <div className="min-w-0">
                                    <p className="truncate text-xs font-extrabold">
                                      {m.displayName || m.email || m.uid}
                                    </p>
                                    {m.email && (
                                      <p
                                        className="font-latin truncate text-[10px]"
                                        style={{ color: "var(--text-secondary)" }}
                                      >
                                        {m.email}
                                      </p>
                                    )}
                                  </div>
                                  <span
                                    className="shrink-0 rounded-full px-2.5 py-0.5 text-[10px] font-extrabold"
                                    style={
                                      !m.isActive
                                        ? { background: "var(--out-bg)", color: "var(--out-fg)" }
                                        : m.role === CompanyRole.CEO
                                          ? { background: "var(--proforma-bg)", color: "var(--proforma-fg)" }
                                          : { background: "var(--in-bg)", color: "var(--in-fg)" }
                                    }
                                  >
                                    {!m.isActive
                                      ? "موقوف"
                                      : m.role === CompanyRole.CEO
                                        ? "مالك"
                                        : "أدمن"}
                                  </span>
                                </div>
                              ))
                            )}
                          </div>
                        )}
                      </div>

                      {lic.bankakRef && (
                        <p className="text-xs font-semibold" style={{ color: "var(--in-fg)" }}>
                          مرجع بنكك: {lic.bankakRef}
                          {lic.amountPaidSdg > 0 ? ` • ${fmtNum(lic.amountPaidSdg)} ج.س` : ""}
                        </p>
                      )}

                      <div className="flex flex-wrap items-center gap-2">
                        <button
                          type="button"
                          onClick={() => {
                            setActivateTarget(lic);
                            setPlanType(
                              lic.planType !== LicensePlans.TRIAL
                                ? lic.planType
                                : LicensePlans.STANDARD_LIFETIME
                            );
                            setBankakRef(lic.bankakRef);
                            setAmountSdg(
                              lic.amountPaidSdg > 0
                                ? String(lic.amountPaidSdg)
                                : ""
                            );
                            setNotes(lic.notes);
                          }}
                          className="flex min-h-[38px] items-center gap-1.5 rounded-full px-3.5 text-xs font-extrabold text-white cursor-pointer"
                          style={{ background: "#008B74" }}
                        >
                          <CheckCircle2 className="h-3.5 w-3.5" />
                          <span>تفعيل مدى الحياة</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => onExtendTrial(lic.companyId, 7)}
                          className="flex min-h-[38px] items-center gap-1.5 rounded-full border px-3.5 text-xs font-bold cursor-pointer"
                          style={{ borderColor: "var(--border-subtle)" }}
                        >
                          <Clock className="h-3.5 w-3.5" />
                          <span>+7 أيام</span>
                        </button>
                        <button
                          type="button"
                          onClick={() =>
                            onSetLocked(
                              lic.companyId,
                              lic.status !== LicenseStatus.LOCKED
                            )
                          }
                          className="flex min-h-[38px] items-center gap-1.5 rounded-full border px-3.5 text-xs font-bold cursor-pointer"
                          style={{
                            borderColor: "var(--out-fg)",
                            color: "var(--out-fg)",
                          }}
                        >
                          {lic.status === LicenseStatus.LOCKED ? (
                            <>
                              <Unlock className="h-3.5 w-3.5" />
                              <span>إعادة فتح</span>
                            </>
                          ) : (
                            <>
                              <Lock className="h-3.5 w-3.5" />
                              <span>قفل</span>
                            </>
                          )}
                        </button>
                        {onDeleteCompany && (
                          <button
                            type="button"
                            disabled={isDeleting}
                            onClick={() => setDeleteTarget(lic)}
                            className="ms-auto flex min-h-[38px] items-center gap-1.5 rounded-full border px-3.5 text-xs font-extrabold cursor-pointer disabled:opacity-60"
                            style={{
                              background: "var(--out-bg)",
                              borderColor: "var(--out-fg)",
                              color: "var(--out-fg)",
                            }}
                          >
                            {isDeleting ? (
                              <Loader2 className="h-3.5 w-3.5 animate-spin" />
                            ) : (
                              <Trash2 className="h-3.5 w-3.5" />
                            )}
                            <span>حذف</span>
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}

            {/* Delete Confirmation Inline */}
            {deleteTarget && onDeleteCompany && (
              <div
                className="flex flex-col gap-3 rounded-2xl border p-4"
                style={{
                  background: "var(--out-bg)",
                  borderColor: "var(--out-fg)",
                  color: "var(--out-fg)",
                }}
              >
                <div className="flex items-start gap-2.5">
                  <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" />
                  <div className="flex flex-col gap-1">
                    <p className="text-sm font-extrabold">
                      تأكيد حذف الشركة نهائياً: {deleteTarget.companyName}
                    </p>
                    <p className="text-xs font-semibold leading-relaxed opacity-90">
                      سيتم حذف سجل الشركة ({deleteTarget.ownerEmail || deleteTarget.ownerName}) والترخيص وكود الدعوة وفصل جميع أعضاء الفريق (
                      {companyTeams[deleteTarget.companyId]?.length ?? 0} عضو) عن الشركة فوراً. هذا الإجراء لا يمكن التراجع عنه.
                    </p>
                  </div>
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    disabled={deletingCompanyId === deleteTarget.companyId}
                    onClick={() => setDeleteTarget(null)}
                    className="min-h-[42px] flex-1 rounded-full border text-xs font-bold cursor-pointer disabled:opacity-60"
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
                    disabled={deletingCompanyId === deleteTarget.companyId}
                    onClick={async () => {
                      const target = deleteTarget;
                      await onDeleteCompany(target);
                      setDeleteTarget(null);
                    }}
                    className="flex min-h-[42px] flex-1 items-center justify-center gap-1.5 rounded-full bg-[#B3261E] text-xs font-extrabold text-white cursor-pointer disabled:opacity-60"
                  >
                    {deletingCompanyId === deleteTarget.companyId ? (
                      <Loader2 className="h-4 w-4 animate-spin" />
                    ) : (
                      <Trash2 className="h-4 w-4" />
                    )}
                    <span>حذف نهائي</span>
                  </button>
                </div>
              </div>
            )}

            {/* Activate Modal Inline */}
            {activateTarget && (
              <div
                className="flex flex-col gap-3 rounded-2xl border p-4"
                style={{
                  background: "var(--primary-container)",
                  borderColor: "var(--primary)",
                }}
              >
                <p className="text-sm font-extrabold">
                  تفعيل مدى الحياة لـ: {activateTarget.companyName}
                </p>
                <select
                  value={planType}
                  onChange={(e) => setPlanType(e.target.value)}
                  className="min-h-[42px] rounded-xl border px-3 text-xs font-bold"
                  style={{
                    background: "var(--bg-card)",
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-primary)",
                  }}
                >
                  {LicensePlans.paidPlans.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.label}
                    </option>
                  ))}
                </select>
                <div className="grid grid-cols-2 gap-2">
                  <input
                    type="text"
                    value={bankakRef}
                    onChange={(e) => setBankakRef(e.target.value)}
                    placeholder="رقم عملية بنكك"
                    className="font-latin min-h-[42px] rounded-xl border px-3 text-xs font-bold"
                    style={{
                      background: "var(--bg-card)",
                      borderColor: "var(--border-subtle)",
                      color: "var(--text-primary)",
                    }}
                  />
                  <input
                    type="number"
                    value={amountSdg}
                    onChange={(e) => setAmountSdg(e.target.value)}
                    placeholder="المبلغ المدفوع (ج.س)"
                    className="font-latin min-h-[42px] rounded-xl border px-3 text-xs font-bold"
                    style={{
                      background: "var(--bg-card)",
                      borderColor: "var(--border-subtle)",
                      color: "var(--text-primary)",
                    }}
                  />
                </div>
                <input
                  type="text"
                  value={notes}
                  onChange={(e) => setNotes(e.target.value)}
                  placeholder="ملاحظات داخلية (اختياري)"
                  className="min-h-[40px] rounded-xl border px-3 text-xs font-semibold"
                  style={{
                    background: "var(--bg-card)",
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-primary)",
                  }}
                />
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => setActivateTarget(null)}
                    className="min-h-[42px] flex-1 rounded-full border text-xs font-bold cursor-pointer"
                    style={{
                      background: "var(--bg-card)",
                      borderColor: "var(--border-subtle)",
                    }}
                  >
                    إلغاء
                  </button>
                  <button
                    type="button"
                    onClick={async () => {
                      await onActivateLifetime({
                        companyId: activateTarget.companyId,
                        planType,
                        bankakRef,
                        amountPaidSdg: Number.parseFloat(amountSdg) || 0,
                        notes,
                      });
                      setActivateTarget(null);
                    }}
                    className="min-h-[42px] flex-1 rounded-full bg-[#008B74] text-xs font-extrabold text-white cursor-pointer"
                  >
                    تأكيد التفعيل الفوري
                  </button>
                </div>
              </div>
            )}
          </>
        )}

        {tab === "SCRIPTS" && (
          <div className="flex max-h-[460px] flex-col gap-2.5 overflow-y-auto">
            {salesTemplates.map((tpl) => (
              <div
                key={tpl.id}
                className="flex flex-col gap-2 rounded-2xl border p-4"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <p className="text-sm font-extrabold">{tpl.title}</p>
                <p
                  className="whitespace-pre-line text-xs leading-relaxed"
                  style={{ color: "var(--text-secondary)" }}
                >
                  {tpl.text}
                </p>
                <div className="flex gap-2 pt-1">
                  <button
                    type="button"
                    onClick={() => handleCopy(tpl.text, "الرسالة")}
                    className="flex min-h-[38px] items-center gap-1.5 rounded-full border px-4 text-xs font-bold cursor-pointer"
                    style={{ borderColor: "var(--border-subtle)" }}
                  >
                    <Copy className="h-3.5 w-3.5" />
                    <span>نسخ</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => openWhatsApp("", tpl.text)}
                    className="flex min-h-[38px] items-center gap-1.5 rounded-full bg-[#128C7E] px-4 text-xs font-extrabold text-white cursor-pointer"
                  >
                    <MessageCircle className="h-3.5 w-3.5" />
                    <span>فتح في واتساب</span>
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}

        {tab === "SETTINGS" && (
          <div className="flex flex-col gap-3">
            <label className="text-xs font-bold">
              رقم واتساب المبيعات والتفعيل (مثال: 0912345678)
              <input
                type="tel"
                dir="ltr"
                value={cfgDraft.salesWhatsApp}
                onChange={(e) =>
                  setCfgDraft({ ...cfgDraft, salesWhatsApp: e.target.value })
                }
                className="font-latin mt-1 min-h-[46px] w-full rounded-2xl border px-3.5 text-sm font-bold"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            </label>
            <label className="text-xs font-bold">
              اسم صاحب حساب بنكك
              <input
                type="text"
                value={cfgDraft.bankakAccountName}
                onChange={(e) =>
                  setCfgDraft({ ...cfgDraft, bankakAccountName: e.target.value })
                }
                className="mt-1 min-h-[46px] w-full rounded-2xl border px-3.5 text-sm font-semibold"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            </label>
            <label className="text-xs font-bold">
              رقم حساب بنكك
              <input
                type="text"
                dir="ltr"
                value={cfgDraft.bankakAccountNumber}
                onChange={(e) =>
                  setCfgDraft({
                    ...cfgDraft,
                    bankakAccountNumber: e.target.value,
                  })
                }
                className="font-latin mt-1 min-h-[46px] w-full rounded-2xl border px-3.5 text-sm font-bold"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
            </label>
            <button
              type="button"
              onClick={() => onSaveSalesConfig(cfgDraft)}
              className="press-spring min-h-[48px] w-full rounded-full text-sm font-extrabold cursor-pointer"
              style={{
                background: "var(--primary)",
                color: "var(--on-primary)",
              }}
            >
              حفظ إعدادات المبيعات وبنكك
            </button>
          </div>
        )}
      </div>
    </ModalShell>
  );
}

function StatBox({
  label,
  value,
  tone,
}: {
  label: string;
  value: string;
  tone: "default" | "in" | "out" | "gold";
}) {
  const style =
    tone === "in"
      ? { background: "var(--in-bg)", color: "var(--in-fg)" }
      : tone === "out"
        ? { background: "var(--out-bg)", color: "var(--out-fg)" }
        : tone === "gold"
          ? { background: "var(--proforma-bg)", color: "var(--proforma-fg)" }
          : {
              background: "var(--primary-container)",
              color: "var(--on-primary-container)",
            };

  return (
    <div className="rounded-2xl p-3 text-center" style={style}>
      <p className="text-[11px] font-bold opacity-85">{label}</p>
      <p className="mt-0.5 text-lg font-extrabold">{value}</p>
    </div>
  );
}
