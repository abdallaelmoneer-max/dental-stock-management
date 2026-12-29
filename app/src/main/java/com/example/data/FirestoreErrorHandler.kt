package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val auth = try {
        FirebaseAuth.getInstance()
    } catch (_: Throwable) {
        null
    }
    val user = auth?.currentUser
    val errInfo = JSONObject().apply {
        put("error", exception.message ?: exception.javaClass.simpleName)
        put("operationType", operationType.name.lowercase())
        put("path", path ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: "")
                put("email", user?.email ?: "")
                put("displayName", user?.displayName ?: "")
            }
        )
    }
    val jsonString = errInfo.toString()
    Log.e("FirestoreError", jsonString, exception)
    return jsonString
}

fun friendlyCloudErrorAr(exception: Throwable): String {
    val msg = exception.message.orEmpty().lowercase()
    return when {
        "permission_denied" in msg || "permission denied" in msg ->
            "ليس لديك صلاحية لتنفيذ هذه العملية داخل الشركة"
        "unavailable" in msg || "network" in msg || "offline" in msg ->
            "تعذر الاتصال بالخادم — تحقق من اتصال الإنترنت وحاول مجدداً"
        "not_found" in msg || "not found" in msg ->
            "البيانات المطلوبة غير موجودة"
        "already_exists" in msg ->
            "هذا السجل موجود بالفعل"
        "invite_inactive" in msg ->
            "كود الدعوة غير نشط حالياً — تواصل مع أحد الأدمنز"
        "invite_not_found" in msg ->
            "كود الشركة غير صحيح — تأكد من الأحرف الستة وحاول مجدداً"
        "insufficient_stock" in msg ->
            exception.message?.substringAfter("insufficient_stock:")?.trim().orEmpty()
                .ifBlank { "الكمية المتوفرة في المخزون غير كافية" }
        "account_deactivated" in msg ->
            "تم إيقاف هذا الحساب من قبل مؤسس الشركة"
        else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "حدث خطأ أثناء الاتصال بالخادم"
    }
}
