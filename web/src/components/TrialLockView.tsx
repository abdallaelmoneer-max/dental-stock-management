import { useState } from "react";
import { CheckCircle2, Copy, Lock, LogOut, MessageCircle } from "lucide-react";
import {
  buildActivationRequestMessage,
  openWhatsApp,
} from "../lib/shareInvoice";
import {
  LicensePlans,
  type LicenseRecord,
  type PlatformSalesConfig,
} from "../types/models";
import { A2LogoBadge } from "./BrandUI";

const POST_TRIAL_PACKAGES = [
  {
    id: LicensePlans.STANDARD_LIFETIME,
    title: "باقة البداية",
    audience: "للموردين الأفراد والمخزن الواحد",
    features: [
      "إدارة المخزون والتسعيرة والآجل بالدولار ($)",
      "فواتير PDF بشعارك ومشاركتها عبر واتساب",
      "عمل كامل دون إنترنت ومزامنة تلقائية",
    ],
    popular: false,
  },
  {
    id: LicensePlans.PRO_LIFETIME,
    title: "باقة الأعمال",
    audience: "للشركات والفرق متعددة الأدمنز",
    features: [
      "كل مزايا باقة البداية + عدد غير محدود من الأدمنز",
      "مزامنة فورية بين الأندرويد والويب",
      "دفتر ديون وبنكك متقدم وأرشيف الفواتير",
    ],
    popular: true,
  },
  {
    id: LicensePlans.CUSTOM_APP,
    title: "الباقة الخاصة بشركتك",
    audience: "للشركات الكبرى والعلامات المستقلة",
    features: [
      "هوية وتطبيق خاص باسم وشعار شركتك",
      "إعداد وتدريب مخصص للفريق",
      "أولوية في الدعم والتحديثات",
    ],
    popular: false,
  },
] as const;

export function TrialLockView({
  companyId,
  companyName,
  ownerEmail,
  license,
  salesConfig,
  onSignOut,
  onToast,
}: {
  companyId: string;
  companyName: string;
  ownerEmail: string;
  license: LicenseRecord | null;
  salesConfig: PlatformSalesConfig;
  onSignOut: () => void;
  onToast: (msg: string, tone?: "info" | "success" | "error") => void;
}) {
  const [bankakRef, setBankakRef] = useState("");
  const [selectedPlanId, setSelectedPlanId] = useState<string>(
    LicensePlans.PRO_LIFETIME
  );
  const selectedPlan =
    POST_TRIAL_PACKAGES.find((p) => p.id === selectedPlanId) ??
    POST_TRIAL_PACKAGES[1];
  const isManualLock = license?.status === "LOCKED";

  const handleCopy = async (text: string, label: string) => {
    try {
      await navigator.clipboard.writeText(text);
      onToast(`تم نسخ ${label}`, "success");
    } catch {
      onToast("تعذر النسخ التلقائي", "error");
    }
  };

  return (
    <div className="aurora-canvas flex min-h-screen items-center justify-center p-4 sm:p-6">
      <div className="expressive-card flex w-full max-w-4xl flex-col items-center gap-5 rounded-[32px] p-6 text-center sm:p-8">
        <A2LogoBadge width={92} height={68} />
        <div
          className="flex h-12 w-12 items-center justify-center rounded-2xl"
          style={{
            background: "var(--out-bg)",
            color: "var(--out-fg)",
          }}
        >
          <Lock className="h-6 w-6" />
        </div>
        <div className="max-w-xl space-y-1.5">
          <h1 className="text-xl font-extrabold sm:text-2xl">
            {isManualLock
              ? "تم إيقاف ترخيص الشركة مؤقتاً"
              : "انتهت الفترة التجريبية (14 يوماً)"}
          </h1>
          <p
            className="text-sm leading-relaxed"
            style={{ color: "var(--text-secondary)" }}
          >
            بيانات <strong>{companyName}</strong> محفوظة بأمان تام ولم يُحذف أي
            صنف أو فاتورة. اختر الباقة المناسبة وتواصل معنا عبر واتساب للتفاصيل
            والتفعيل الفوري.
          </p>
        </div>

        {/* Post-trial packages banner (Strictly NO prices — contact WhatsApp for details) */}
        <div className="w-full space-y-3 text-right">
          <h2 className="text-center text-sm font-extrabold">
            باقات التفعيل بعد انتهاء التجربة
          </h2>
          <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
            {POST_TRIAL_PACKAGES.map((pkg) => {
              const isSelected = pkg.id === selectedPlanId;
              return (
                <button
                  key={pkg.id}
                  type="button"
                  onClick={() => setSelectedPlanId(pkg.id)}
                  className="press-spring flex flex-col gap-2 rounded-2xl border p-4 text-right transition cursor-pointer"
                  style={{
                    background: isSelected
                      ? "var(--primary-container)"
                      : "var(--bg-surface-low)",
                    borderColor: isSelected
                      ? "var(--primary)"
                      : pkg.popular
                        ? "#00A9CE"
                        : "var(--border-subtle)",
                    borderWidth: isSelected ? 2 : 1,
                  }}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <span className="text-sm font-extrabold">{pkg.title}</span>
                      {pkg.popular && (
                        <span className="rounded-full bg-[#008B74] px-2 py-0.5 text-[10px] font-bold text-white">
                          الأكثر طلباً
                        </span>
                      )}
                    </div>
                    {isSelected && (
                      <CheckCircle2
                        className="h-5 w-5 shrink-0"
                        style={{ color: "var(--primary)" }}
                      />
                    )}
                  </div>
                  <p
                    className="text-xs font-semibold"
                    style={{ color: "var(--text-secondary)" }}
                  >
                    {pkg.audience}
                  </p>
                  <ul className="mt-1 space-y-1.5 text-xs leading-relaxed">
                    {pkg.features.map((f) => (
                      <li key={f}>• {f}</li>
                    ))}
                  </ul>
                  <span className="mt-auto pt-2 text-[11px] font-extrabold text-[#128C7E]">
                    تواصل واتساب للتفاصيل والأسعار
                  </span>
                </button>
              );
            })}
          </div>
        </div>

        <div className="grid w-full max-w-xl grid-cols-1 gap-3">
          <div
            className="w-full rounded-2xl border p-3.5 text-right text-xs"
            style={{
              background: "var(--bg-surface-container)",
              borderColor: "var(--border-subtle)",
            }}
          >
            <div className="flex items-center justify-between gap-2">
              <span className="font-bold">معرف الشركة:</span>
              <button
                type="button"
                onClick={() => handleCopy(companyId, "معرف الشركة")}
                className="flex items-center gap-1 font-latin font-extrabold cursor-pointer"
                style={{ color: "var(--primary)" }}
              >
                <span>{companyId}</span>
                <Copy className="h-3.5 w-3.5" />
              </button>
            </div>
            {salesConfig.bankakAccountNumber && (
              <div
                className="mt-2 flex items-center justify-between gap-2 border-t pt-2"
                style={{ borderColor: "var(--border-subtle)" }}
              >
                <span className="font-bold">حساب بنكك:</span>
                <button
                  type="button"
                  onClick={() =>
                    handleCopy(salesConfig.bankakAccountNumber, "رقم حساب بنكك")
                  }
                  className="flex items-center gap-1 font-latin font-extrabold cursor-pointer"
                  style={{ color: "var(--primary)" }}
                >
                  <span>{salesConfig.bankakAccountNumber}</span>
                  <Copy className="h-3.5 w-3.5" />
                </button>
              </div>
            )}
            {salesConfig.bankakAccountName && (
              <p
                className="mt-1 text-[11px]"
                style={{ color: "var(--text-secondary)" }}
              >
                باسم: {salesConfig.bankakAccountName}
              </p>
            )}
          </div>

          <input
            type="text"
            value={bankakRef}
            onChange={(e) => setBankakRef(e.target.value)}
            placeholder="رقم عملية بنكك (اختياري قبل الإرسال)"
            className="font-latin min-h-[48px] w-full rounded-2xl border px-4 text-center text-sm font-bold outline-none"
            style={{
              background: "var(--bg-surface-low)",
              borderColor: "var(--border-subtle)",
              color: "var(--text-primary)",
            }}
          />

          <button
            type="button"
            onClick={() => {
              const msg = buildActivationRequestMessage({
                companyName,
                companyId,
                ownerEmail,
                selectedPlanLabel: selectedPlan.title,
                bankakRef,
              });
              openWhatsApp(salesConfig.salesWhatsApp, msg);
            }}
            className="press-spring flex min-h-[54px] w-full items-center justify-center gap-2 rounded-full bg-[#128C7E] px-6 text-sm font-extrabold text-white shadow-md cursor-pointer"
          >
            <MessageCircle className="h-5 w-5" />
            <span>تواصل واتساب لـ {selectedPlan.title}</span>
          </button>

          <button
            type="button"
            onClick={onSignOut}
            className="flex min-h-[44px] items-center justify-center gap-1.5 text-xs font-bold cursor-pointer"
            style={{ color: "var(--text-secondary)" }}
          >
            <LogOut className="h-4 w-4" />
            <span>تسجيل الخروج</span>
          </button>
        </div>
      </div>
    </div>
  );
}
