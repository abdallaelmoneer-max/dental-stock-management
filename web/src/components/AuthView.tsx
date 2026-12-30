import type { ReactNode } from "react";
import { Cloud, Loader2, LogIn, ShieldCheck, Users } from "lucide-react";
import { A2LogoBadge } from "./BrandUI";

export function AuthView({
  isSigningIn,
  isConfigured,
  errorMessage,
  onGoogleSignIn,
}: {
  isSigningIn: boolean;
  isConfigured: boolean;
  errorMessage: string | null;
  onGoogleSignIn: () => void;
}) {
  return (
    <div className="aurora-canvas flex min-h-screen items-center justify-center p-5">
      <div className="flex w-full max-w-md flex-col items-center gap-5">
        <div className="a2-header-gradient relative w-full overflow-hidden rounded-[32px] border border-[#00A9CE]/40 p-7 text-center shadow-xl">
          <div className="flex flex-col items-center gap-3">
            <A2LogoBadge width={116} height={84} />
            <h1 className="text-2xl font-extrabold text-white">
              DentStock
            </h1>
            <p className="text-xs font-semibold tracking-wide text-[#BFEFFA]">
              نظام مستلزمات الأسنان والمخزون • ويب وأندرويد
            </p>
          </div>
        </div>

        <div className="expressive-card flex w-full flex-col gap-4 rounded-[28px] p-5">
          <h2 className="text-base font-extrabold">
            سجّل الدخول لإدارة شركتك وحساباتك بذكاء
          </h2>
          <BenefitRow
            icon={<Users className="h-5 w-5" />}
            title="دعم الدولار ($) والجنيه المصري (ج.م)"
            subtitle="ثبّت أسعار الصرف والآجل بمرونة وتحكّم في عملتك المرجعية من الإعدادات."
          />
          <BenefitRow
            icon={<Cloud className="h-5 w-5" />}
            title="تنبيهات الصلاحية ومزامنة فورية"
            subtitle="تتبّع تواريخ انتهاء الأصناف مع مزامنة تلقائية بين الهاتف والكمبيوتر."
          />
          <BenefitRow
            icon={<ShieldCheck className="h-5 w-5" />}
            title="دخول مباشر للشركة المسجلة"
            subtitle="إذا سبق لك التسجيل بنفس البريد فسيتم فتح شركتك مباشرة دون إعادة الإعداد."
          />
        </div>

        {!isConfigured && (
          <div
            className="w-full rounded-2xl border p-4 text-center text-xs leading-relaxed font-semibold"
            style={{
              background: "var(--low-bg)",
              color: "var(--low-fg)",
              borderColor: "var(--low-fg)",
            }}
          >
            إعدادات Firebase Web SDK غير مكتملة بعد. أضف قيم{" "}
            <span className="font-latin font-bold">VITE_FIREBASE_API_KEY</span>{" "}
            و <span className="font-latin font-bold">VITE_FIREBASE_APP_ID</span>{" "}
            في ملف <span className="font-latin font-bold">.env.local</span> ثم
            أعد البناء.
          </div>
        )}

        {errorMessage && (
          <div
            className="w-full rounded-2xl border px-4 py-3 text-center text-xs font-bold"
            style={{
              background: "var(--out-bg)",
              color: "var(--out-fg)",
              borderColor: "var(--out-fg)",
            }}
          >
            {errorMessage}
          </div>
        )}

        <button
          type="button"
          onClick={onGoogleSignIn}
          disabled={isSigningIn || !isConfigured}
          className="press-spring flex min-h-[56px] w-full items-center justify-center gap-2.5 rounded-full px-6 text-sm font-extrabold shadow-md cursor-pointer disabled:opacity-55"
          style={{
            background: "var(--primary)",
            color: "var(--on-primary)",
          }}
        >
          {isSigningIn ? (
            <>
              <Loader2 className="h-5 w-5 animate-spin" />
              <span>جاري تسجيل الدخول...</span>
            </>
          ) : (
            <>
              <LogIn className="h-5 w-5" />
              <span>تسجيل الدخول بحساب Google</span>
            </>
          )}
        </button>

        <p
          className="text-center text-xs"
          style={{ color: "var(--text-secondary)" }}
        >
          سيتم فتح شركتك تلقائياً إن كنت مسجلاً مسبقاً • يدعم الجوال والكمبيوتر
        </p>
      </div>
    </div>
  );
}

function BenefitRow({
  icon,
  title,
  subtitle,
}: {
  icon: ReactNode;
  title: string;
  subtitle: string;
}) {
  return (
    <div className="flex items-start gap-3">
      <div
        className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl"
        style={{
          background: "var(--primary-container)",
          color: "var(--on-primary-container)",
        }}
      >
        {icon}
      </div>
      <div className="flex-1">
        <p className="text-sm font-bold">{title}</p>
        <p
          className="text-xs leading-relaxed"
          style={{ color: "var(--text-secondary)" }}
        >
          {subtitle}
        </p>
      </div>
    </div>
  );
}
