export function friendlyCloudErrorAr(err: unknown): string {
  const msg =
    err instanceof Error
      ? err.message
      : typeof err === "string"
        ? err
        : "حدث خطأ غير متوقع";
  const lower = msg.toLowerCase();

  if (lower.includes("permission-denied") || lower.includes("permission_denied") || lower.includes("permission denied")) {
    return "ليس لديك صلاحية لتنفيذ هذه العملية داخل الشركة";
  }
  if (lower.includes("unavailable") || lower.includes("network") || lower.includes("offline")) {
    return "تعذر الاتصال بالخادم — تحقق من اتصال الإنترنت وحاول مجدداً";
  }
  if (lower.includes("not-found") || lower.includes("not_found") || lower.includes("not found")) {
    return "البيانات المطلوبة غير موجودة";
  }
  if (lower.includes("already-exists") || lower.includes("already_exists")) {
    return "هذا السجل موجود بالفعل";
  }
  if (lower.includes("invite_inactive")) {
    return "كود الدعوة غير نشط حالياً — تواصل مع أحد الأدمنز";
  }
  if (lower.includes("invite_not_found")) {
    return "كود الشركة غير صحيح — تأكد من الأحرف الستة وحاول مجدداً";
  }
  if (lower.includes("insufficient_stock")) {
    const detail = msg.split("insufficient_stock:")[1]?.trim();
    return detail || "الكمية المتوفرة في المخزون غير كافية";
  }
  if (lower.includes("account_deactivated")) {
    return "تم إيقاف هذا الحساب من قبل مؤسس الشركة";
  }
  if (lower.includes("popup-closed-by-user")) {
    return "تم إغلاق نافذة تسجيل الدخول قبل الإكمال";
  }
  if (lower.includes("unauthorized-domain")) {
    return "النطاق غير مضاف في Authorized domains داخل Firebase Authentication";
  }
  return msg || "حدث خطأ أثناء الاتصال بالخادم";
}
