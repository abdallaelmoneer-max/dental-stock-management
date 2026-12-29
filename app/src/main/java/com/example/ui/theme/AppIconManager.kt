package com.example.ui.theme

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import kotlin.math.sqrt

data class AppIconOption(
    val id: String,
    val labelAr: String,
    val aliasClassName: String,
    val primaryHex: String,
    val accentHex: String,
    val gradientStartHex: String,
    val gradientEndHex: String
)

object AppIconManager {
    val options: List<AppIconOption> = listOf(
        AppIconOption(
            id = "ocean",
            labelAr = "DentStock",
            aliasClassName = "com.example.LauncherOcean",
            primaryHex = "#0C4C5E",
            accentHex = "#00A9CE",
            gradientStartHex = "#00A9CE",
            gradientEndHex = "#0B1C2C"
        ),
        AppIconOption(
            id = "emerald",
            labelAr = "زمردي طبي",
            aliasClassName = "com.example.LauncherEmerald",
            primaryHex = "#0E6B5C",
            accentHex = "#C89A3D",
            gradientStartHex = "#168F7B",
            gradientEndHex = "#063B32"
        ),
        AppIconOption(
            id = "navy",
            labelAr = "كحلي ملكي",
            aliasClassName = "com.example.LauncherNavy",
            primaryHex = "#1E3A6D",
            accentHex = "#D4A449",
            gradientStartHex = "#2C5194",
            gradientEndHex = "#0E1E3C"
        ),
        AppIconOption(
            id = "tiffany",
            labelAr = "تيفاني حديث",
            aliasClassName = "com.example.LauncherTiffany",
            primaryHex = "#0E7490",
            accentHex = "#E07A5F",
            gradientStartHex = "#1996B8",
            gradientEndHex = "#074050"
        ),
        AppIconOption(
            id = "burgundy",
            labelAr = "عنابي راقٍ",
            aliasClassName = "com.example.LauncherBurgundy",
            primaryHex = "#7C2D3D",
            accentHex = "#C89F52",
            gradientStartHex = "#A33B50",
            gradientEndHex = "#46151F"
        ),
        AppIconOption(
            id = "violet",
            labelAr = "بنفسجي تقني",
            aliasClassName = "com.example.LauncherViolet",
            primaryHex = "#4F468E",
            accentHex = "#D9A441",
            gradientStartHex = "#685DB5",
            gradientEndHex = "#292352"
        ),
        AppIconOption(
            id = "olive",
            labelAr = "زيتوني هادئ",
            aliasClassName = "com.example.LauncherOlive",
            primaryHex = "#3F6212",
            accentHex = "#C28E36",
            gradientStartHex = "#57831C",
            gradientEndHex = "#213509"
        ),
        AppIconOption(
            id = "slate",
            labelAr = "رمادي داكن",
            aliasClassName = "com.example.LauncherSlate",
            primaryHex = "#2C3E50",
            accentHex = "#C99A3B",
            gradientStartHex = "#415B74",
            gradientEndHex = "#16212B"
        )
    )

    val defaultOption: AppIconOption get() = options.first()

    /** Finds the closest adaptive launcher icon theme to any uploaded logo's extracted primary color. */
    fun nearestIconForPrimaryHex(primaryHex: String?): AppIconOption {
        val target = parseHexInt(primaryHex) ?: return defaultOption
        val tr = AndroidColor.red(target)
        val tg = AndroidColor.green(target)
        val tb = AndroidColor.blue(target)
        return options.minByOrNull { option ->
            val c = parseHexInt(option.primaryHex) ?: target
            val dr = (tr - AndroidColor.red(c)).toDouble()
            val dg = (tg - AndroidColor.green(c)).toDouble()
            val db = (tb - AndroidColor.blue(c)).toDouble()
            sqrt(dr * dr * 0.30 + dg * dg * 0.59 + db * db * 0.11)
        } ?: defaultOption
    }

    fun currentIconOption(context: Context): AppIconOption {
        val pm = context.packageManager
        val pkg = context.packageName
        return options.firstOrNull { option ->
            val state = runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, option.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: defaultOption
    }

    /**
     * Switches the outside-the-app Android launcher icon via activity-alias toggling.
     * Enables the target alias FIRST before disabling others so the app never disappears from the launcher.
     */
    fun applyLauncherIconForPalette(context: Context, primaryHex: String?): AppIconOption {
        val target = nearestIconForPrimaryHex(primaryHex)
        applyLauncherIcon(context, target.id)
        return target
    }

    fun applyLauncherIcon(context: Context, iconId: String): Boolean {
        val target = options.firstOrNull { it.id == iconId } ?: defaultOption
        val pm = context.packageManager
        val pkg = context.packageName
        return runCatching {
            val targetComponent = ComponentName(pkg, target.aliasClassName)
            val targetState = pm.getComponentEnabledSetting(targetComponent)
            if (targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return@runCatching true
            }
            if (target.id == defaultOption.id && targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) {
                val anyOtherExplicitlyEnabled = options.any { other ->
                    other.id != target.id &&
                        pm.getComponentEnabledSetting(ComponentName(pkg, other.aliasClassName)) ==
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                }
                if (!anyOtherExplicitlyEnabled) return@runCatching true
            }

            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            options.forEach { other ->
                if (other.id != target.id) {
                    val otherComponent = ComponentName(pkg, other.aliasClassName)
                    val state = pm.getComponentEnabledSetting(otherComponent)
                    if (state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            otherComponent,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Updates Android's Recent Apps / Task Switcher card with the exact uploaded company logo,
     * exact company name, and harmonized primary color.
     */
    @Suppress("DEPRECATION")
    fun applyTaskSwitcherBranding(
        activity: Activity,
        companyName: String,
        logoDataUrl: String,
        primaryHex: String?,
        accentHex: String?
    ) {
        val label = companyName.trim().ifBlank { "DMS" }.take(32)
        val rawPrimary = parseHexInt(primaryHex) ?: AndroidColor.parseColor(BrandDefaults.PRIMARY_HEX)
        val barColor = ensureContrastAgainstArgb(
            colorArgb = rawPrimary,
            backgroundArgb = AndroidColor.WHITE,
            minContrast = 4.6,
            darken = true,
            maxSaturation = 0.80f
        )
        runCatching {
            val iconBitmap = renderCompanyIconBitmap(companyName, logoDataUrl, primaryHex, accentHex)
            activity.setTaskDescription(ActivityManager.TaskDescription(label, iconBitmap, barColor))
        }
    }

    /**
     * Requests a pinned home-screen shortcut displaying the company's exact uploaded logo
     * and custom name without modifying the primary DentStock launcher icon.
     */
    fun pinCompanyHomeShortcut(
        context: Context,
        companyName: String,
        logoDataUrl: String,
        primaryHex: String?,
        accentHex: String?
    ): String {
        return try {
            val supported = runCatching {
                ShortcutManagerCompat.isRequestPinShortcutSupported(context)
            }.getOrDefault(false)
            if (!supported) {
                return "واجهة الهاتف الحالية لا تدعم إضافة اختصارات مثبّتة تلقائياً."
            }
            val cleanName = companyName.trim().ifBlank { "شركتي" }
            val label = cleanName.take(25)
            val longLabel = cleanName.take(40)
            val shortcutId = "company_shortcut_${cleanName.hashCode()}_${logoDataUrl.length}"
            val bitmap = renderCompanyIconBitmap(
                companyName = cleanName,
                logoDataUrl = logoDataUrl,
                primaryHex = primaryHex,
                accentHex = accentHex,
                size = 192
            )
            // Target the active exported launcher alias so launchers never reject a non-filter activity
            val launchIntent = (context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?: Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
                .setShortLabel(label)
                .setLongLabel(longLabel)
                .setIcon(IconCompat.createWithBitmap(bitmap))
                .setIntent(launchIntent)
                .build()
            val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (ok) {
                "تم إرسال طلب إضافة اختصار «$label» إلى الشاشة الرئيسية."
            } else {
                "تعذر إضافة الاختصار حالياً. يمكنك المحاولة من إعدادات اللانشر."
            }
        } catch (_: Throwable) {
            "تعذر إضافة اختصار الشاشة الرئيسية على هذا الجهاز حالياً."
        }
    }

    /** Renders the company's exact uploaded logo (or initials fallback) inside a polished adaptive icon tile. */
    internal fun renderCompanyIconBitmap(
        companyName: String,
        logoDataUrl: String,
        primaryHex: String?,
        accentHex: String?,
        size: Int = 256
    ): Bitmap {
        val safeSize = size.coerceIn(96, 256)
        val bmp = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val primary = parseHexInt(primaryHex) ?: AndroidColor.parseColor(BrandDefaults.PRIMARY_HEX)
        val accent = parseHexInt(accentHex) ?: AndroidColor.parseColor(BrandDefaults.ACCENT_HEX)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, safeSize.toFloat(), safeSize.toFloat(),
                primary, darkenColor(primary, 0.58f), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, safeSize.toFloat(), safeSize.toFloat(), bgPaint)

        val rawLogo = runCatching { CompanyLogoCodec.decodeDataUrl(logoDataUrl) }.getOrNull()
        val logo = rawLogo?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }?.let { src ->
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                src.config == Bitmap.Config.HARDWARE
            ) {
                runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
            } else {
                src
            }
        }

        if (logo != null && !logo.isRecycled) {
            val inset = safeSize * 0.18f
            val corner = safeSize * 0.14f
            val badgeRect = RectF(inset, inset, safeSize - inset, safeSize - inset)
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
            canvas.drawRoundRect(badgeRect, corner, corner, cardPaint)
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (safeSize * 0.02f).coerceAtLeast(3f)
                color = accent
            }
            canvas.drawRoundRect(badgeRect, corner, corner, ringPaint)

            val pad = safeSize * 0.07f
            val innerW = (badgeRect.width() - pad * 2).coerceAtLeast(1f)
            val innerH = (badgeRect.height() - pad * 2).coerceAtLeast(1f)
            val scale = minOf(innerW / logo.width.toFloat(), innerH / logo.height.toFloat())
            val drawW = logo.width * scale
            val drawH = logo.height * scale
            val left = badgeRect.centerX() - drawW / 2f
            val top = badgeRect.centerY() - drawH / 2f
            canvas.drawBitmap(
                logo,
                Rect(0, 0, logo.width, logo.height),
                RectF(left, top, left + drawW, top + drawH),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
            if (logo !== rawLogo) {
                runCatching { logo.recycle() }
            }
        } else {
            val initials = CompanyLogoCodec.companyInitials(companyName)
            val radius = safeSize * 0.30f
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(44, 255, 255, 255) }
            canvas.drawCircle(safeSize / 2f, safeSize / 2f, radius, circlePaint)
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (safeSize * 0.024f).coerceAtLeast(3f)
                color = accent
            }
            canvas.drawCircle(safeSize / 2f, safeSize / 2f, radius, ringPaint)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.WHITE
                textSize = safeSize * 0.265f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }
            val yPos = safeSize / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(initials, safeSize / 2f, yPos, textPaint)
        }
        return bmp
    }

    private fun parseHexInt(hex: String?): Int? {
        val trimmed = hex?.trim().orEmpty()
        if (!isValidHexColor(trimmed)) return null
        return runCatching { AndroidColor.parseColor(trimmed) }.getOrNull()
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = (AndroidColor.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(color) * factor).toInt().coerceIn(0, 255)
        return AndroidColor.rgb(r, g, b)
    }
}

tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
