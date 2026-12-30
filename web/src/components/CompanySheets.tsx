import { useState } from "react";
import {
  Building2,
  CheckCircle2,
  Copy,
  Landmark,
  LogOut,
  PlusCircle,
  Share2,
  User,
} from "lucide-react";
import { shareTextSmart } from "../lib/shareInvoice";
import {
  fmtUsd,
  type CompanyMember,
  type Invoice,
  type UserCompanyMembership,
} from "../types/models";
import { ModalShell } from "./BrandUI";

export function CompanySwitcherModal({
  companies,
  activeCompanyId,
  userEmail,
  canCreateNewCompany = true,
  onSelectCompany,
  onAddOrJoinCompany,
  onEditSettings,
  onSignOut,
  onClose,
}: {
  companies: UserCompanyMembership[];
  activeCompanyId: string;
  userEmail: string;
  canCreateNewCompany?: boolean;
  onSelectCompany: (id: string) => void;
  onAddOrJoinCompany: () => void;
  onEditSettings?: () => void;
  onSignOut: () => void;
  onClose: () => void;
}) {
  return (
    <ModalShell
      title="الشركات والفروع"
      subtitle={userEmail}
      onClose={onClose}
      maxWidth="max-w-md"
    >
      <div className="flex flex-col gap-3">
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
              className="press-spring flex min-h-[64px] w-full items-center gap-3 rounded-2xl border p-3.5 text-right transition cursor-pointer disabled:opacity-50"
              style={{
                background: selected
                  ? "var(--primary-container)"
                  : "var(--bg-surface-low)",
                borderColor: selected ? "var(--primary)" : "var(--border-subtle)",
              }}
            >
              <div
                className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl"
                style={{
                  background: "var(--proforma-bg)",
                  color: "var(--proforma-fg)",
                }}
              >
                <Building2 className="h-5 w-5" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-extrabold">
                  {cmp.companyName}
                </p>
                <p
                  className="text-xs font-semibold"
                  style={{
                    color: cmp.isActive
                      ? "var(--text-secondary)"
                      : "var(--out-fg)",
                  }}
                >
                  {cmp.isActive ? "أدمن • صلاحية كاملة" : "حساب موقوف"}
                </p>
              </div>
              {selected && (
                <CheckCircle2
                  className="h-5 w-5 shrink-0"
                  style={{ color: "var(--primary)" }}
                />
              )}
            </button>
          );
        })}

        {onEditSettings && (
          <button
            type="button"
            onClick={() => {
              onClose();
              onEditSettings();
            }}
            className="press-spring flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full border text-sm font-bold cursor-pointer"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--primary)",
              color: "var(--primary)",
            }}
          >
            <Landmark className="h-4 w-4" />
            <span>تخصيص الشركة وحساب بنكك</span>
          </button>
        )}

        {!canCreateNewCompany && (
          <p
            className="text-center text-[11px] font-semibold leading-relaxed"
            style={{ color: "var(--text-secondary)" }}
          >
            يُسمح بإنشاء شركة واحدة فقط لكل بريد إلكتروني خلال الفترة التجريبية.
            يُفتح خيار إضافة فروع أو شركات جديدة بعد تفعيل الاشتراك المدفوع.
          </p>
        )}

        <button
          type="button"
          onClick={() => {
            onClose();
            onAddOrJoinCompany();
          }}
          className="press-spring mt-1 flex min-h-[50px] w-full items-center justify-center gap-2 rounded-full text-sm font-bold cursor-pointer"
          style={{
            background: "var(--primary)",
            color: "var(--on-primary)",
          }}
        >
          <PlusCircle className="h-5 w-5" />
          <span>
            {canCreateNewCompany
              ? "إنشاء فرع جديد أو الانضمام بكود"
              : "انضمام بكود أو ترقية لإضافة فرع"}
          </span>
        </button>

        <button
          type="button"
          onClick={() => {
            onClose();
            onSignOut();
          }}
          className="press-spring flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full border text-sm font-bold cursor-pointer"
          style={{
            borderColor: "var(--border-subtle)",
            color: "var(--out-fg)",
          }}
        >
          <LogOut className="h-4 w-4" />
          <span>تسجيل الخروج</span>
        </button>
      </div>
    </ModalShell>
  );
}

export function AdminTeamModal({
  companyName,
  inviteCode,
  isInviteCodeActive,
  members,
  activeInvoices,
  founderUid,
  isFounder,
  showBackButton = false,
  onToggleInviteActive,
  onToggleMemberActive,
  onToast,
  onClose,
}: {
  companyName: string;
  inviteCode: string;
  isInviteCodeActive: boolean;
  members: CompanyMember[];
  activeInvoices: Invoice[];
  founderUid: string;
  isFounder: boolean;
  showBackButton?: boolean;
  onToggleInviteActive: (active: boolean) => void;
  onToggleMemberActive: (member: CompanyMember, active: boolean) => void;
  onToast: (msg: string, tone?: "info" | "success" | "error") => void;
  onClose: () => void;
}) {
  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(inviteCode);
      onToast(`تم نسخ كود الدعوة: ${inviteCode}`, "success");
    } catch {
      onToast("تعذر نسخ الكود تلقائياً", "error");
    }
  };

  const handleShare = async () => {
    const text = `كود الانضمام كأدمن إلى شركة ${companyName} على نظام DentStock:\n${inviteCode}`;
    const result = await shareTextSmart("مشاركة كود الدعوة", text);
    if (result === "copied") {
      onToast(`تم نسخ رسالة الدعوة وكود: ${inviteCode}`, "success");
    }
  };

  return (
    <ModalShell
      title="إدارة الأدمنز وكود الدعوة"
      subtitle={companyName}
      showBackButton={showBackButton}
      onClose={onClose}
      maxWidth="max-w-lg"
    >
      <div className="flex flex-col gap-4">
        <div
          className="rounded-3xl border p-4"
          style={{
            background: "var(--proforma-bg)",
            color: "var(--proforma-fg)",
            borderColor: "var(--proforma-accent)",
          }}
        >
          <div className="flex items-center justify-between gap-3">
            <div>
              <p className="text-xs font-bold opacity-85">
                كود انضمام أدمن جديد (صلاحية كاملة)
              </p>
              <p className="font-latin mt-1 text-3xl font-extrabold tracking-[0.2em]">
                {inviteCode}
              </p>
            </div>
            <label className="flex cursor-pointer flex-col items-center gap-1 select-none">
              <input
                type="checkbox"
                checked={isInviteCodeActive}
                onChange={(e) => onToggleInviteActive(e.target.checked)}
                className="h-5 w-5 accent-[#008B74] cursor-pointer"
              />
              <span className="text-xs font-bold">
                {isInviteCodeActive ? "مفعّل" : "موقوف"}
              </span>
            </label>
          </div>
          <div className="mt-4 flex gap-2.5">
            <button
              type="button"
              onClick={handleCopy}
              className="press-spring flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-full border text-sm font-bold cursor-pointer"
              style={{
                background: "var(--bg-card)",
                borderColor: "var(--proforma-accent)",
                color: "var(--text-primary)",
              }}
            >
              <Copy className="h-4 w-4" />
              <span>نسخ</span>
            </button>
            <button
              type="button"
              onClick={handleShare}
              className="press-spring flex min-h-[48px] flex-1 items-center justify-center gap-2 rounded-full bg-[#008B74] text-sm font-bold text-white cursor-pointer"
            >
              <Share2 className="h-4 w-4" />
              <span>مشاركة</span>
            </button>
          </div>
        </div>

        <h3 className="text-sm font-extrabold">
          حسابات الإدارة ({members.length})
        </h3>
        <div className="flex flex-col gap-2.5">
          {members.map((member) => {
            const isMemberFounder =
              Boolean(founderUid) && member.uid === founderUid;
            const memberFinal = activeInvoices.filter(
              (i) => i.createdByUid === member.uid && i.isFinal
            );
            const salesTotal = memberFinal.reduce(
              (s, i) => s + i.netTotalUsd,
              0
            );
            return (
              <div
                key={member.uid}
                className="flex items-center gap-3 rounded-2xl border p-3.5"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <div
                  className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full"
                  style={{
                    background: isMemberFounder
                      ? "var(--proforma-bg)"
                      : "var(--primary-container)",
                    color: isMemberFounder
                      ? "var(--proforma-fg)"
                      : "var(--on-primary-container)",
                  }}
                >
                  <User className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-bold">
                    {member.displayName}
                  </p>
                  <p
                    className="truncate text-xs"
                    style={{ color: "var(--text-secondary)" }}
                  >
                    {isMemberFounder ? "المؤسس" : "أدمن"} • {memberFinal.length}{" "}
                    فاتورة • {fmtUsd(salesTotal)}
                  </p>
                </div>
                {isFounder && !isMemberFounder ? (
                  <label className="flex min-h-[48px] items-center gap-1.5 px-2 text-xs font-bold cursor-pointer">
                    <input
                      type="checkbox"
                      checked={member.isActive}
                      onChange={(e) =>
                        onToggleMemberActive(member, e.target.checked)
                      }
                      className="h-5 w-5 accent-[#008B74] cursor-pointer"
                    />
                    <span>{member.isActive ? "نشط" : "موقوف"}</span>
                  </label>
                ) : (
                  <span
                    className="rounded-full px-3 py-1 text-xs font-extrabold"
                    style={{
                      background: isMemberFounder
                        ? "var(--proforma-bg)"
                        : "var(--primary-container)",
                      color: isMemberFounder
                        ? "var(--proforma-fg)"
                        : "var(--on-primary-container)",
                    }}
                  >
                    {isMemberFounder ? "المؤسس" : "أدمن"}
                  </span>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </ModalShell>
  );
}

export function CompanyBankakModal({
  companyName,
  bankakAccountNumber,
  bankakAccountName,
  showBackButton = false,
  onSave,
  onClose,
}: {
  companyName: string;
  bankakAccountNumber: string;
  bankakAccountName: string;
  onSave: (params: {
    companyName: string;
    bankakAccountNumber: string;
    bankakAccountName: string;
  }) => Promise<void>;
  showBackButton?: boolean;
  onClose: () => void;
}) {
  const [name, setName] = useState(companyName);
  const [accountNo, setAccountNo] = useState(bankakAccountNumber);
  const [accountName, setAccountName] = useState(bankakAccountName);
  const [saving, setSaving] = useState(false);

  const handleSubmit = async () => {
    if (name.trim().length < 2) return;
    setSaving(true);
    try {
      await onSave({
        companyName: name.trim(),
        bankakAccountNumber: accountNo.trim(),
        bankakAccountName: accountName.trim(),
      });
      onClose();
    } finally {
      setSaving(false);
    }
  };

  return (
    <ModalShell
      title="تخصيص الشركة وحساب بنكك"
      subtitle="تظهر بيانات بنكك أسفل الفاتورة المبدئية PDF فقط وتُخفى في الفاتورة النهائية"
      showBackButton={showBackButton}
      onClose={onClose}
      maxWidth="max-w-md"
    >
      <div className="flex flex-col gap-3.5">
        <label className="flex flex-col gap-1.5 text-xs font-bold">
          <span>اسم الشركة</span>
          <input
            type="text"
            value={name}
            onChange={(e) => setName(e.target.value)}
            className="min-h-[48px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none focus:border-[#008B74]"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          />
        </label>
        <label className="flex flex-col gap-1.5 text-xs font-bold">
          <span>رقم حساب بنكك</span>
          <input
            type="text"
            inputMode="numeric"
            value={accountNo}
            onChange={(e) => setAccountNo(e.target.value.slice(0, 60))}
            placeholder="مثال: 1234567"
            className="font-latin min-h-[48px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none focus:border-[#008B74]"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          />
        </label>
        <label className="flex flex-col gap-1.5 text-xs font-bold">
          <span>باسم منو؟ (اسم صاحب الحساب)</span>
          <input
            type="text"
            value={accountName}
            onChange={(e) => setAccountName(e.target.value.slice(0, 120))}
            placeholder="مثال: شركة النيل لمستلزمات الأسنان"
            className="min-h-[48px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none focus:border-[#008B74]"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          />
        </label>
        <div className="mt-2 flex gap-2.5">
          <button
            type="button"
            disabled={saving}
            onClick={onClose}
            className="min-h-[48px] flex-1 rounded-full border text-sm font-bold cursor-pointer"
            style={{ borderColor: "var(--border-subtle)" }}
          >
            إلغاء
          </button>
          <button
            type="button"
            disabled={saving || name.trim().length < 2}
            onClick={handleSubmit}
            className="min-h-[48px] flex-[1.4] rounded-full bg-[#008B74] text-sm font-extrabold text-white cursor-pointer disabled:opacity-50"
          >
            {saving ? "جاري الحفظ..." : "حفظ الإعدادات"}
          </button>
        </div>
      </div>
    </ModalShell>
  );
}
