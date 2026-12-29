import { useEffect, useMemo, useRef, useState } from "react";
import { AlertTriangle, CheckCircle2, Phone, UserPlus } from "lucide-react";
import { sanitizePhoneForWhatsApp } from "../lib/shareInvoice";
import { ModalShell } from "./BrandUI";

export function CustomerFormModal({
  isEditing = false,
  initialName = "",
  initialPhone = "",
  existingNames = [],
  onSave,
  onClose,
}: {
  isEditing?: boolean;
  initialName?: string;
  initialPhone?: string;
  existingNames?: string[];
  onSave: (name: string, phone: string) => void | Promise<void>;
  onClose: () => void;
}) {
  const [name, setName] = useState(initialName);
  const [phone, setPhone] = useState(initialPhone);
  const [saving, setSaving] = useState(false);
  const nameRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!isEditing) {
      setTimeout(() => nameRef.current?.focus(), 60);
    }
  }, [isEditing]);

  const trimmedName = name.trim();
  const isDuplicate = useMemo(() => {
    if (!trimmedName) return false;
    if (isEditing && trimmedName.toLowerCase() === initialName.trim().toLowerCase()) {
      return false;
    }
    return existingNames.some(
      (n) => n.trim().toLowerCase() === trimmedName.toLowerCase()
    );
  }, [trimmedName, existingNames, isEditing, initialName]);

  const waDigits = useMemo(() => sanitizePhoneForWhatsApp(phone), [phone]);
  const canSave = trimmedName.length > 0 && (!isDuplicate || isEditing) && !saving;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!canSave) return;
    setSaving(true);
    try {
      await onSave(trimmedName, phone.trim());
      onClose();
    } finally {
      setSaving(false);
    }
  };

  return (
    <ModalShell
      title={isEditing ? "تعديل رقم واتساب العميل" : "إضافة عميل جديد"}
      subtitle={
        isEditing
          ? "سيُستخدم هذا الرقم لفتح محادثة واتساب مباشرة عند مشاركة الفواتير أو التذكيرات"
          : "أدخل اسم العميل ورقم الواتساب اختيارياً في خطوة واحدة سريعة"
      }
      onClose={onClose}
      maxWidth="max-w-md"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        {isEditing ? (
          <div
            className="rounded-2xl border px-3.5 py-2.5"
            style={{
              background: "var(--primary-container)",
              borderColor: "color-mix(in srgb, var(--primary) 25%, transparent)",
            }}
          >
            <p className="text-[11px] font-bold" style={{ color: "var(--text-secondary)" }}>
              العميل
            </p>
            <p className="text-sm font-extrabold">{initialName}</p>
          </div>
        ) : (
          <label className="flex flex-col gap-1.5">
            <span className="text-xs font-extrabold">اسم العميل أو العيادة</span>
            <input
              ref={nameRef}
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="مثال: د. أحمد عثمان / عيادة الابتسامة"
              className="min-h-[48px] w-full rounded-2xl border px-3.5 text-sm font-bold outline-none"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: isDuplicate ? "var(--out-fg)" : "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
            {isDuplicate && (
              <span
                className="flex items-center gap-1.5 text-[11px] font-bold"
                style={{ color: "var(--out-fg)" }}
              >
                <AlertTriangle className="h-3.5 w-3.5 shrink-0" />
                هذا الاسم مسجّل مسبقاً — اختر اسماً مختلفاً أو عدّل رقمه من القائمة
              </span>
            )}
          </label>
        )}

        <div className="flex flex-col gap-1.5">
          <span className="flex items-center gap-1.5 text-xs font-extrabold">
            <Phone className="h-3.5 w-3.5" style={{ color: "var(--primary)" }} />
            <span>رقم الواتساب (اختياري)</span>
          </span>
          <div className="flex items-center gap-2">
            <input
              type="tel"
              dir="ltr"
              value={phone}
              onChange={(e) =>
                setPhone(e.target.value.replace(/[^\d+\s-]/g, "").slice(0, 20))
              }
              placeholder="912345678"
              className="font-latin min-h-[48px] flex-1 rounded-2xl border px-3.5 text-sm font-bold outline-none"
              style={{
                background: "var(--bg-surface-low)",
                borderColor: "var(--border-subtle)",
                color: "var(--text-primary)",
              }}
            />
            <span
              dir="ltr"
              className="font-latin flex min-h-[48px] shrink-0 items-center justify-center rounded-2xl border px-3 text-sm font-extrabold"
              style={{
                background: "color-mix(in srgb, var(--primary) 10%, transparent)",
                borderColor: "color-mix(in srgb, var(--primary) 35%, transparent)",
                color: "var(--primary)",
              }}
            >
              +249
            </span>
          </div>

          {waDigits.length >= 9 ? (
            <div
              className="flex items-center gap-1.5 rounded-xl px-3 py-2 text-[11px] font-bold"
              style={{
                background: "var(--in-bg)",
                color: "var(--in-fg)",
              }}
            >
              <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
              <span>
                سيُفتح واتساب:{" "}
                <strong dir="ltr" className="font-latin">
                  {waDigits}
                </strong>
              </span>
            </div>
          ) : !phone.trim() ? (
            <p className="text-[11px]" style={{ color: "var(--text-secondary)" }}>
              يمكنك الحفظ الآن وإضافة الرقم أو تعديله لاحقاً في أي وقت.
            </p>
          ) : null}
        </div>

        <div className="mt-1 flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[48px] rounded-2xl px-4 text-xs font-bold cursor-pointer"
            style={{ color: "var(--text-secondary)" }}
          >
            إلغاء
          </button>
          <button
            type="submit"
            disabled={!canSave}
            className="press-spring flex min-h-[48px] items-center gap-2 rounded-2xl px-5 text-sm font-extrabold cursor-pointer disabled:opacity-50"
            style={{
              background: "var(--primary)",
              color: "var(--on-primary)",
            }}
          >
            <UserPlus className="h-4 w-4" />
            <span>{isEditing ? "حفظ الرقم" : "حفظ العميل"}</span>
          </button>
        </div>
      </form>
    </ModalShell>
  );
}
