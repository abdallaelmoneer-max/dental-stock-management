import React from "react";
import { ArrowRight, X, AlertCircle, CheckCircle2, Info } from "lucide-react";
import { StockStatus } from "../types/models";

export function A2LogoBadge({
  width = 64,
  height = 40,
  logoDataUrl = "",
  companyName = "",
  borderColor,
}: {
  width?: number;
  height?: number;
  logoDataUrl?: string;
  companyName?: string;
  borderColor?: string;
}) {
  const validLogo =
    logoDataUrl &&
    logoDataUrl.startsWith("data:image/") &&
    logoDataUrl.includes(";base64,")
      ? logoDataUrl
      : "";
  const cleanName = companyName.trim();
  const initials = cleanName
    ? cleanName
        .split(/\s+/)
        .filter(Boolean)
        .slice(0, 2)
        .map((w) => w[0])
        .join("")
        .toUpperCase()
    : "";

  return (
    <div
      style={{
        width,
        height,
        borderColor: borderColor || "rgba(0, 169, 206, 0.4)",
      }}
      className="flex shrink-0 items-center justify-center rounded-2xl bg-white p-1 shadow-sm border-2 overflow-hidden"
    >
      {validLogo ? (
        <img
          src={validLogo}
          alt={cleanName || "شعار الشركة"}
          className="h-full w-full object-contain"
        />
      ) : initials ? (
        <span
          className="text-base font-black tracking-wide"
          style={{ color: borderColor || "var(--primary)" }}
        >
          {initials}
        </span>
      ) : (
        <img
          src="/icons/dentstock-logo.png"
          alt="DentStock"
          className="h-full w-full object-contain"
        />
      )}
    </div>
  );
}

export function StockStatusPill({ status }: { status: string }) {
  const style =
    status === StockStatus.IN
      ? { background: "var(--in-bg)", color: "var(--in-fg)" }
      : status === StockStatus.LOW
        ? { background: "var(--low-bg)", color: "var(--low-fg)" }
        : { background: "var(--out-bg)", color: "var(--out-fg)" };

  return (
    <span
      style={style}
      className="inline-flex shrink-0 items-center rounded-full px-3 py-1 text-xs font-bold"
    >
      {status}
    </span>
  );
}

export function InvoiceTypePill({ invoiceType }: { invoiceType: string }) {
  const isProforma = invoiceType === "PROFORMA";
  return (
    <span
      style={{
        background: "var(--primary-container)",
        color: "var(--on-primary-container)",
        borderColor: isProforma ? "var(--primary)" : "transparent",
      }}
      className="inline-flex w-fit items-center rounded-full border px-3 py-0.5 text-xs font-extrabold"
    >
      {isProforma ? "فاتورة مبدئية (عرض سعر)" : "فاتورة مبيعات نهائية"}
    </span>
  );
}

export function EmptyStateCard({
  icon,
  title,
  description,
  actionLabel,
  onAction,
}: {
  icon: React.ReactNode;
  title: string;
  description: string;
  actionLabel?: string;
  onAction?: () => void;
}) {
  return (
    <div className="expressive-card flex flex-col items-center gap-3 rounded-3xl p-8 text-center">
      <div
        className="flex h-14 w-14 items-center justify-center rounded-2xl"
        style={{
          background: "var(--primary-container)",
          color: "var(--on-primary-container)",
        }}
      >
        {icon}
      </div>
      <h3 className="text-base font-extrabold">{title}</h3>
      <p
        className="max-w-sm text-sm leading-relaxed"
        style={{ color: "var(--text-secondary)" }}
      >
        {description}
      </p>
      {actionLabel && onAction && (
        <button
          type="button"
          onClick={onAction}
          className="press-spring mt-2 inline-flex min-h-[48px] items-center justify-center rounded-full px-6 text-sm font-bold cursor-pointer"
          style={{
            background: "var(--primary)",
            color: "var(--on-primary)",
          }}
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}

export function ModalShell({
  title,
  subtitle,
  showBackButton = false,
  onClose,
  children,
  maxWidth = "max-w-lg",
}: {
  title: string;
  subtitle?: string;
  showBackButton?: boolean;
  onClose: () => void;
  children: React.ReactNode;
  maxWidth?: string;
}) {
  return (
    <div
      className="no-print fixed inset-0 z-50 flex items-end justify-center bg-black/55 p-0 sm:items-center sm:p-4"
      onClick={onClose}
    >
      <div
        className={`expressive-card flex max-h-[90vh] w-full ${maxWidth} flex-col overflow-hidden rounded-t-[28px] sm:rounded-[28px]`}
        style={{ background: "var(--bg-card)", color: "var(--text-primary)" }}
        onClick={(e) => e.stopPropagation()}
      >
        <div
          className="flex items-start justify-between gap-3 border-b px-5 py-4"
          style={{ borderColor: "var(--border-subtle)" }}
        >
          <div className="flex min-w-0 items-center gap-2">
            {showBackButton && (
              <button
                type="button"
                onClick={onClose}
                aria-label="رجوع للإعدادات"
                title="رجوع للإعدادات"
                className="tap-target flex shrink-0 items-center justify-center rounded-full hover:bg-black/5 dark:hover:bg-white/10 cursor-pointer"
                style={{ color: "var(--text-primary)" }}
              >
                <ArrowRight className="h-5 w-5" />
              </button>
            )}
            <div className="min-w-0">
              <h2 className="truncate text-lg font-extrabold">{title}</h2>
              {subtitle && (
                <p
                  className="text-xs mt-0.5"
                  style={{ color: "var(--text-secondary)" }}
                >
                  {subtitle}
                </p>
              )}
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="tap-target flex items-center justify-center rounded-full hover:bg-black/5 dark:hover:bg-white/10 cursor-pointer"
            style={{ color: "var(--text-secondary)" }}
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="overflow-y-auto p-5">{children}</div>
      </div>
    </div>
  );
}

export interface ToastItem {
  id: number;
  message: string;
  tone: "info" | "success" | "error";
}

export function ToastContainer({
  toasts,
  onDismiss,
}: {
  toasts: ToastItem[];
  onDismiss: (id: number) => void;
}) {
  if (toasts.length === 0) return null;
  return (
    <div className="no-print pointer-events-none fixed inset-x-0 bottom-24 z-50 flex flex-col items-center gap-2 px-4 md:bottom-6">
      {toasts.map((t) => {
        const colors =
          t.tone === "error"
            ? {
                bg: "var(--out-bg)",
                fg: "var(--out-fg)",
                border: "var(--out-fg)",
              }
            : t.tone === "success"
              ? {
                  bg: "var(--in-bg)",
                  fg: "var(--in-fg)",
                  border: "var(--in-fg)",
                }
              : {
                  bg: "var(--bg-card)",
                  fg: "var(--text-primary)",
                  border: "var(--border-subtle)",
                };
        return (
          <div
            key={t.id}
            style={{
              background: colors.bg,
              color: colors.fg,
              borderColor: colors.border,
            }}
            onClick={() => onDismiss(t.id)}
            className="pointer-events-auto flex max-w-md cursor-pointer items-center gap-2.5 rounded-2xl border px-4 py-3 text-sm font-bold shadow-lg"
          >
            {t.tone === "error" ? (
              <AlertCircle className="h-4 w-4 shrink-0" />
            ) : t.tone === "success" ? (
              <CheckCircle2 className="h-4 w-4 shrink-0" />
            ) : (
              <Info className="h-4 w-4 shrink-0" />
            )}
            <span>{t.message}</span>
          </div>
        );
      })}
    </div>
  );
}
