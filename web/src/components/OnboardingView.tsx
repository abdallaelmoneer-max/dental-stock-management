import { useState } from "react";
import { ArrowRight, Building2, Loader2, Lock, LogOut, UserPlus } from "lucide-react";
import { A2LogoBadge } from "./BrandUI";

export function OnboardingView({
  userEmail,
  userDisplayName,
  canGoBack,
  isSubmitting,
  errorMessage,
  canCreateNewCompany = true,
  onContactUpgradeWhatsApp,
  onCreateCompany,
  onJoinCompany,
  onBack,
  onSignOut,
}: {
  userEmail: string;
  userDisplayName: string;
  canGoBack: boolean;
  isSubmitting: boolean;
  errorMessage: string | null;
  canCreateNewCompany?: boolean;
  onContactUpgradeWhatsApp?: () => void;
  onCreateCompany: (
    companyName: string,
    bankakAccountNumber: string,
    bankakAccountName: string
  ) => void;
  onJoinCompany: (inviteCode: string) => void;
  onBack: () => void;
  onSignOut: () => void;
}) {
  const [mode, setMode] = useState<"CREATE" | "JOIN">("CREATE");
  const [companyName, setCompanyName] = useState("");
  const [bankakAccountNumber, setBankakAccountNumber] = useState("");
  const [bankakAccountName, setBankakAccountName] = useState("");
  const [inviteCode, setInviteCode] = useState("");

  return (
    <div className="aurora-canvas flex min-h-screen items-center justify-center p-5">
      <div className="flex w-full max-w-lg flex-col gap-4">
        <div className="flex items-center justify-between">
          {canGoBack ? (
            <button
              type="button"
              onClick={onBack}
              className="tap-target flex items-center justify-center rounded-full border cursor-pointer"
              style={{
                borderColor: "var(--border-subtle)",
                background: "var(--bg-card)",
              }}
              aria-label="رجوع"
            >
              <ArrowRight className="h-5 w-5" />
            </button>
          ) : (
            <A2LogoBadge width={62} height={40} />
          )}
          <button
            type="button"
            onClick={onSignOut}
            disabled={isSubmitting}
            className="flex min-h-[48px] items-center gap-1.5 rounded-full px-4 text-sm font-bold cursor-pointer"
            style={{ color: "var(--primary)" }}
          >
            <LogOut className="h-4 w-4" />
            <span>خروج</span>
          </button>
        </div>

        <div className="text-center">
          <h1 className="text-2xl font-extrabold">
            {userDisplayName ? `مرحباً ${userDisplayName}` : "إعداد الشركة"}
          </h1>
          {userEmail && (
            <p
              className="font-latin mt-1 text-xs"
              style={{ color: "var(--text-secondary)" }}
            >
              {userEmail}
            </p>
          )}
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={() => setMode("CREATE")}
            className="press-spring flex min-h-[50px] items-center justify-center gap-2 rounded-full border px-4 text-sm font-bold cursor-pointer"
            style={{
              background:
                mode === "CREATE"
                  ? "var(--primary-container)"
                  : "var(--bg-card)",
              color:
                mode === "CREATE"
                  ? "var(--on-primary-container)"
                  : "var(--text-primary)",
              borderColor:
                mode === "CREATE" ? "var(--primary)" : "var(--border-subtle)",
            }}
          >
            {canCreateNewCompany ? (
              <Building2 className="h-4 w-4" />
            ) : (
              <Lock className="h-4 w-4" />
            )}
            <span>
              {canGoBack ? "شركة / فرع جديد" : "إنشاء شركة (بالإيميل)"}
            </span>
          </button>
          <button
            type="button"
            onClick={() => setMode("JOIN")}
            className="press-spring flex min-h-[50px] items-center justify-center gap-2 rounded-full border px-4 text-sm font-bold cursor-pointer"
            style={{
              background:
                mode === "JOIN" ? "var(--primary-container)" : "var(--bg-card)",
              color:
                mode === "JOIN"
                  ? "var(--on-primary-container)"
                  : "var(--text-primary)",
              borderColor:
                mode === "JOIN" ? "var(--primary)" : "var(--border-subtle)",
            }}
          >
            <UserPlus className="h-4 w-4" />
            <span>انضمام كفرد بكود</span>
          </button>
        </div>

        <div className="expressive-card flex flex-col gap-4 rounded-[28px] p-6">
          {mode === "CREATE" ? (
            !canCreateNewCompany ? (
              <div className="flex flex-col items-center gap-3 py-2 text-center">
                <div
                  className="flex h-14 w-14 items-center justify-center rounded-full"
                  style={{
                    background: "var(--proforma-bg)",
                    color: "var(--proforma-fg)",
                  }}
                >
                  <Lock className="h-7 w-7" />
                </div>
                <h2 className="text-base font-extrabold">
                  شركة واحدة لكل بريد إلكتروني
                </h2>
                <p
                  className="text-xs leading-relaxed"
                  style={{ color: "var(--text-secondary)" }}
                >
                  لقد قمت بالفعل بإنشاء شركة بهذا البريد الإلكتروني. خلال الفترة
                  التجريبية يُسمح بإنشاء شركة واحدة فقط لكل إيميل، وبعد تفعيل باقة
                  الاشتراك المدفوعة يُفتح لك خيار إضافة أكثر من فرع أو شركة.
                </p>
                {onContactUpgradeWhatsApp && (
                  <button
                    type="button"
                    onClick={onContactUpgradeWhatsApp}
                    className="press-spring min-h-[48px] w-full rounded-full bg-[#1B8A5A] px-4 text-sm font-extrabold text-white cursor-pointer"
                  >
                    تواصل عبر واتساب لتفعيل الباقة
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => setMode("JOIN")}
                  className="min-h-[46px] w-full rounded-full border px-4 text-xs font-bold cursor-pointer"
                  style={{
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-primary)",
                  }}
                >
                  أو انضم إلى شركة قائمة بكود دعوة
                </button>
              </div>
            ) : (
            <>
              <div>
                <h2 className="text-base font-extrabold">
                  {canGoBack
                    ? "إضافة شركة أو فرع جديد"
                    : "تسجيل شركة جديدة باسمك (بالإيميل)"}
                </h2>
                <p
                  className="mt-1 text-xs leading-relaxed"
                  style={{ color: "var(--text-secondary)" }}
                >
                  {canGoBack
                    ? "أضف فرعاً أو شركة إضافية مرتبطة بحسابك، وسيتم توليد كود دعوة مستقل لفريق العمل."
                    : "سيتم ربط الشركة بحساب Google الحالي كمالك، مع توليد كود دعوة من 6 أحرف لإضافة أفراد الفريق لاحقاً."}
                </p>
              </div>
              <input
                type="text"
                value={companyName}
                onChange={(e) => setCompanyName(e.target.value)}
                placeholder="مثال: شركة النيل لمستلزمات الأسنان - الخرطوم"
                className="min-h-[52px] w-full rounded-2xl border px-4 text-sm font-semibold outline-none focus:border-[#008B74]"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
              <div
                className="flex flex-col gap-2.5 rounded-2xl border p-3.5"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                }}
              >
                <div>
                  <p className="text-xs font-extrabold">
                    بيانات حساب بنكك للشركة (اختياري)
                  </p>
                  <p
                    className="mt-0.5 text-[11px]"
                    style={{ color: "var(--text-secondary)" }}
                  >
                    تظهر أسفل الفاتورة المبدئية PDF فقط، وتُخفى تلقائياً بعد تحويلها
                    لفاتورة نهائية.
                  </p>
                </div>
                <input
                  type="text"
                  inputMode="numeric"
                  value={bankakAccountNumber}
                  onChange={(e) => setBankakAccountNumber(e.target.value.slice(0, 60))}
                  placeholder="رقم حساب بنكك (مثال: 1234567)"
                  className="font-latin min-h-[48px] w-full rounded-xl border px-3.5 text-sm font-semibold outline-none focus:border-[#008B74]"
                  style={{
                    background: "var(--bg-card)",
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-primary)",
                  }}
                />
                <input
                  type="text"
                  value={bankakAccountName}
                  onChange={(e) => setBankakAccountName(e.target.value.slice(0, 120))}
                  placeholder="باسم منو؟ (اسم صاحب الحساب)"
                  className="min-h-[48px] w-full rounded-xl border px-3.5 text-sm font-semibold outline-none focus:border-[#008B74]"
                  style={{
                    background: "var(--bg-card)",
                    borderColor: "var(--border-subtle)",
                    color: "var(--text-primary)",
                  }}
                />
              </div>
              <button
                type="button"
                disabled={isSubmitting || companyName.trim().length < 2}
                onClick={() =>
                  onCreateCompany(
                    companyName,
                    bankakAccountNumber.trim(),
                    bankakAccountName.trim()
                  )
                }
                className="press-spring flex min-h-[52px] w-full items-center justify-center gap-2 rounded-full text-sm font-bold cursor-pointer disabled:opacity-50"
                style={{
                  background: "var(--primary)",
                  color: "var(--on-primary)",
                }}
              >
                {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
                <span>إنشاء الشركة والبدء</span>
              </button>
            </>
            )
          ) : (
            <>
              <div>
                <h2 className="text-base font-extrabold">
                  الانضمام كفرد إلى شركة قائمة
                </h2>
                <p
                  className="mt-1 text-xs leading-relaxed"
                  style={{ color: "var(--text-secondary)" }}
                >
                  أدخل كود الدعوة المكون من 6 أحرف الذي حصلت عليه من مالك الشركة
                  للانضمام مباشرة والعمل ضمن الفريق.
                </p>
              </div>
              <input
                type="text"
                value={inviteCode}
                onChange={(e) =>
                  setInviteCode(
                    e.target.value
                      .toUpperCase()
                      .replace(/[^A-Z0-9]/g, "")
                      .slice(0, 6)
                  )
                }
                placeholder="مثال: A2K9X4"
                dir="ltr"
                className="font-latin min-h-[54px] w-full rounded-2xl border px-4 text-center text-xl font-extrabold tracking-[0.25em] outline-none focus:border-[#155B87]"
                style={{
                  background: "var(--bg-surface-low)",
                  borderColor: "var(--border-subtle)",
                  color: "var(--text-primary)",
                }}
              />
              <button
                type="button"
                disabled={isSubmitting || inviteCode.length !== 6}
                onClick={() => onJoinCompany(inviteCode)}
                className="press-spring flex min-h-[52px] w-full items-center justify-center gap-2 rounded-full text-sm font-bold cursor-pointer disabled:opacity-50"
                style={{
                  background: "var(--primary)",
                  color: "var(--on-primary)",
                }}
              >
                {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
                <span>انضمام للشركة</span>
              </button>
            </>
          )}

          {errorMessage && (
            <div
              className="rounded-2xl border px-4 py-3 text-center text-xs font-bold"
              style={{
                background: "var(--out-bg)",
                color: "var(--out-fg)",
                borderColor: "var(--out-fg)",
              }}
            >
              {errorMessage}
            </div>
          )}
        </div>

        {canGoBack && (
          <button
            type="button"
            onClick={onBack}
            className="min-h-[48px] w-full rounded-full border text-sm font-bold cursor-pointer"
            style={{
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          >
            العودة إلى الشركة الحالية
          </button>
        )}
      </div>
    </div>
  );
}
