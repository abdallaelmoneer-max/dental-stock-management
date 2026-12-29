package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class BrandPaletteHex(
    val primaryHex: String,
    val accentHex: String
)

data class ProcessedCompanyLogo(
    val dataUrl: String,
    val bitmap: Bitmap,
    val primaryHex: String,
    val accentHex: String
)

object BrandDefaults {
    const val PRIMARY_HEX = "#0C4C5E"
    const val ACCENT_HEX = "#008B74"
}

/** Pre-curated harmonious accent presets users can choose from if they want to tweak extracted colors. */
val CuratedBrandPresets: List<Pair<String, BrandPaletteHex>> = listOf(
    "DentStock" to BrandPaletteHex("#0C4C5E", "#008B74"),
    "زمردي طبي" to BrandPaletteHex("#0E6B5C", "#C89A3D"),
    "كحلي ملكي" to BrandPaletteHex("#1E3A6D", "#D4A449"),
    "تيفاني حديث" to BrandPaletteHex("#0E7490", "#E07A5F"),
    "عنابي راقٍ" to BrandPaletteHex("#7C2D3D", "#C89F52"),
    "بنفسجي تقني" to BrandPaletteHex("#4F468E", "#D9A441"),
    "زيتوني هادئ" to BrandPaletteHex("#3F6212", "#C28E36"),
    "رمادي داكن" to BrandPaletteHex("#2C3E50", "#C99A3B")
)

private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

fun isValidHexColor(hex: String?): Boolean =
    !hex.isNullOrBlank() && HEX_COLOR_REGEX.matches(hex.trim())

fun normalizeHexColor(hex: String?, fallback: String): String {
    val trimmed = hex?.trim().orEmpty()
    return if (HEX_COLOR_REGEX.matches(trimmed)) trimmed.uppercase(Locale.US) else fallback
}

fun parseHexColor(hex: String?, fallback: Color): Color {
    val trimmed = hex?.trim().orEmpty()
    if (!HEX_COLOR_REGEX.matches(trimmed)) return fallback
    return runCatching { Color(AndroidColor.parseColor(trimmed)) }.getOrDefault(fallback)
}

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
    val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
    val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
    return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
}

fun intColorToHex(argb: Int): String =
    String.format(Locale.US, "#%06X", argb and 0xFFFFFF)

private fun hueDistance(h1: Float, h2: Float): Float {
    val diff = abs(h1 - h2) % 360f
    return if (diff > 180f) 360f - diff else diff
}

/**
 * Adjusts a color's value/saturation iteratively until it achieves the requested WCAG contrast ratio
 * against [backgroundArgb]. Preserves the original hue so the theme always feels derived from the logo.
 */
fun ensureContrastAgainstArgb(
    colorArgb: Int,
    backgroundArgb: Int,
    minContrast: Double = 4.6,
    darken: Boolean = true,
    maxSaturation: Float = 0.80f
): Int {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(colorArgb, hsv)
    hsv[1] = hsv[1].coerceAtMost(maxSaturation)
    var candidate = AndroidColor.HSVToColor(hsv)
    if (ColorUtils.calculateContrast(candidate, backgroundArgb) >= minContrast) {
        return candidate
    }
    var step = 0
    while (step < 32) {
        if (darken) {
            hsv[2] = (hsv[2] - 0.03f).coerceAtLeast(0.10f)
            // Slightly calm saturation when very bright hues (yellow/lime/cyan) are deepened
            if (hsv[0] in 45f..170f && hsv[2] < 0.65f) {
                hsv[1] = (hsv[1] - 0.01f).coerceAtLeast(0.32f)
            }
        } else {
            hsv[2] = (hsv[2] + 0.03f).coerceAtMost(0.96f)
            if (hsv[2] > 0.84f) {
                hsv[1] = (hsv[1] - 0.025f).coerceAtLeast(0.22f)
            }
        }
        candidate = AndroidColor.HSVToColor(hsv)
        if (ColorUtils.calculateContrast(candidate, backgroundArgb) >= minContrast) {
            return candidate
        }
        step++
    }
    return candidate
}

/** Picks whichever of white or deep ink gives higher true WCAG contrast against [backgroundArgb]. */
fun bestReadableForegroundArgb(backgroundArgb: Int): Int {
    val darkInk = AndroidColor.rgb(14, 23, 34)
    val whiteContrast = ColorUtils.calculateContrast(AndroidColor.WHITE, backgroundArgb)
    val darkContrast = ColorUtils.calculateContrast(darkInk, backgroundArgb)
    return if (whiteContrast >= darkContrast) AndroidColor.WHITE else darkInk
}

/** Softens clashing/neon secondary hues so primary + accent always feel compatible and refined. */
private fun harmonizeAccentHsv(primaryHsv: FloatArray, candidateAccentHsv: FloatArray?): FloatArray {
    val ph = primaryHsv[0]
    if (candidateAccentHsv != null && hueDistance(candidateAccentHsv[0], ph) >= 28f) {
        val ah = candidateAccentHsv[0]
        // Keep authentic accent hue from the logo, temper overly neon saturation & harsh luminance
        val maxSat = if (ah in 35f..160f) 0.72f else 0.76f
        val sat = candidateAccentHsv[1].coerceIn(0.36f, maxSat)
        val value = when {
            ah in 45f..75f -> candidateAccentHsv[2].coerceIn(0.46f, 0.64f) // Yellow/gold: calm richness
            ah in 75f..170f -> candidateAccentHsv[2].coerceIn(0.40f, 0.58f) // Greens/teals
            else -> candidateAccentHsv[2].coerceIn(0.44f, 0.68f)
        }
        return floatArrayOf(ah, sat, value)
    }

    // Harmonious executive fallback when logo is single-hue or monochrome
    return when {
        ph in 165f..285f -> floatArrayOf(40f, 0.62f, 0.62f) // Warm muted champagne gold for blues/purples
        ph in 20f..68f -> floatArrayOf(206f, 0.68f, 0.44f)  // Deep ocean slate for golds/oranges
        ph in 68f..165f -> floatArrayOf(42f, 0.58f, 0.58f)  // Soft amber gold for medical greens
        else -> floatArrayOf(40f, 0.56f, 0.60f)             // Refined brass gold for reds/burgundies
    }
}

/**
 * Extracts a visually balanced primary + accent hex pair directly from a logo Bitmap.
 * Ignores transparent, near-white background, and near-black pixels, then buckets hues
 * weighted by saturation so even small colorful brand marks drive the theme cleanly.
 */
fun extractBrandColorsFromBitmap(bitmap: Bitmap): BrandPaletteHex {
    val sampleSize = 56
    val scaled = Bitmap.createScaledBitmap(bitmap, sampleSize, sampleSize, true)
    val pixels = IntArray(sampleSize * sampleSize)
    scaled.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
    if (scaled !== bitmap) scaled.recycle()

    val bucketCount = 36 // 10-degree hue buckets
    val weights = DoubleArray(bucketCount)
    val sumR = DoubleArray(bucketCount)
    val sumG = DoubleArray(bucketCount)
    val sumB = DoubleArray(bucketCount)
    val sumSat = DoubleArray(bucketCount)

    var neutralWeight = 0.0
    var neutralR = 0.0
    var neutralG = 0.0
    var neutralB = 0.0

    val hsv = FloatArray(3)
    for (pixel in pixels) {
        val alpha = AndroidColor.alpha(pixel)
        if (alpha < 140) continue
        val r = AndroidColor.red(pixel)
        val g = AndroidColor.green(pixel)
        val b = AndroidColor.blue(pixel)

        // Skip near-white logo backgrounds
        if (r > 236 && g > 236 && b > 236) continue

        AndroidColor.RGBToHSV(r, g, b, hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val value = hsv[2]

        // Skip pure black/near-black noise
        if (value < 0.12f) continue

        // Separate very low-saturation neutral strokes (gray/navy-black)
        if (sat < 0.16f) {
            if (value in 0.15f..0.72f) {
                val w = 0.6
                neutralWeight += w
                neutralR += r * w
                neutralG += g * w
                neutralB += b * w
            }
            continue
        }

        // Ignore ultra-bright faint pastels
        if (value > 0.94f && sat < 0.25f) continue

        val bucket = ((hue / 10f).toInt()).coerceIn(0, bucketCount - 1)
        // Favor richer brand colors slightly over muddy tones
        val w = (0.35 + sat * 1.45) * (0.55 + value * 0.45)
        weights[bucket] += w
        sumR[bucket] += r * w
        sumG[bucket] += g * w
        sumB[bucket] += b * w
        sumSat[bucket] += sat * w
    }

    // Smooth adjacent hue buckets so split tones around bucket edges win accurately
    val smoothed = DoubleArray(bucketCount)
    for (i in 0 until bucketCount) {
        val prev = (i + bucketCount - 1) % bucketCount
        val next = (i + 1) % bucketCount
        smoothed[i] = weights[i] + 0.45 * weights[prev] + 0.45 * weights[next]
    }

    val primaryBucket = smoothed.indices.maxByOrNull { smoothed[it] } ?: -1
    if (primaryBucket == -1 || weights[primaryBucket] < 2.0) {
        // Pure monochrome/grayscale logo fallback
        val primaryColor = if (neutralWeight > 2.0) {
            val r = (neutralR / neutralWeight).roundToInt().coerceIn(28, 70)
            val g = (neutralG / neutralWeight).roundToInt().coerceIn(36, 82)
            val b = (neutralB / neutralWeight).roundToInt().coerceIn(48, 98)
            AndroidColor.rgb(r, g, b)
        } else {
            AndroidColor.parseColor(BrandDefaults.PRIMARY_HEX)
        }
        return BrandPaletteHex(
            primaryHex = intColorToHex(primaryColor),
            accentHex = BrandDefaults.ACCENT_HEX
        )
    }

    fun avgColorForBucket(idx: Int): FloatArray {
        val totalW = weights[idx].coerceAtLeast(0.0001)
        val r = (sumR[idx] / totalW).roundToInt().coerceIn(0, 255)
        val g = (sumG[idx] / totalW).roundToInt().coerceIn(0, 255)
        val b = (sumB[idx] / totalW).roundToInt().coerceIn(0, 255)
        val out = FloatArray(3)
        AndroidColor.RGBToHSV(r, g, b, out)
        return out
    }

    val rawPrimaryHsv = avgColorForBucket(primaryBucket)
    // Approximate toward a richer, calmer brand tone that guarantees >= 4.9:1 contrast with white text
    val initialPrimaryHsv = floatArrayOf(
        rawPrimaryHsv[0],
        rawPrimaryHsv[1].coerceIn(0.38f, 0.80f),
        rawPrimaryHsv[2].coerceIn(0.28f, 0.56f)
    )
    val primaryArgb = ensureContrastAgainstArgb(
        colorArgb = AndroidColor.HSVToColor(initialPrimaryHsv),
        backgroundArgb = AndroidColor.WHITE,
        minContrast = 4.9,
        darken = true,
        maxSaturation = 0.80f
    )
    val primaryHsv = FloatArray(3).also { AndroidColor.colorToHSV(primaryArgb, it) }

    // Find a distinct secondary hue (>= 32° away from primary)
    var bestAccentBucket = -1
    var bestAccentScore = 0.0
    for (i in 0 until bucketCount) {
        if (weights[i] < 1.8) continue
        val candidateHsv = avgColorForBucket(i)
        if (hueDistance(candidateHsv[0], primaryHsv[0]) < 32f) continue
        val score = smoothed[i]
        if (score > bestAccentScore) {
            bestAccentScore = score
            bestAccentBucket = i
        }
    }

    val rawAccentHsv = if (bestAccentBucket != -1 && bestAccentScore >= smoothed[primaryBucket] * 0.14) {
        avgColorForBucket(bestAccentBucket)
    } else null

    val harmonizedAccentHsv = harmonizeAccentHsv(primaryHsv, rawAccentHsv)
    // Ensure accent is rich enough to read cleanly against light surfaces too (>= 3.6:1 on white)
    val accentArgb = ensureContrastAgainstArgb(
        colorArgb = AndroidColor.HSVToColor(harmonizedAccentHsv),
        backgroundArgb = AndroidColor.WHITE,
        minContrast = 3.6,
        darken = true,
        maxSaturation = 0.74f
    )
    return BrandPaletteHex(
        primaryHex = intColorToHex(primaryArgb),
        accentHex = intColorToHex(accentArgb)
    )
}

object CompanyLogoCodec {
    // Kept small enough to fit effortlessly inside Firestore's 1 MiB document limit (well under 200k rule cap)
    private const val MAX_DIMENSION_PX = 240
    private const val FALLBACK_DIMENSION_PX = 176
    private const val MAX_RAW_BYTES = 110_000
    private val bitmapCache = LruCache<String, Bitmap>(16)

    suspend fun processPickedImageUri(context: Context, uri: Uri): Result<ProcessedCompanyLogo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val decoded = decodeScaledFromUri(context, uri, maxSide = 512)
                    ?: throw IllegalArgumentException("تعذر قراءة الصورة المختارة — اختر صورة PNG أو JPG صالحة")

                val sized = scaleDownProportionally(decoded, MAX_DIMENSION_PX)
                if (sized !== decoded) decoded.recycle()

                val hasAlpha = hasMeaningfulTransparency(sized)
                var working = sized
                var dataUrl = encodeBitmapToDataUrl(working, preferPng = hasAlpha, quality = 82)

                // If PNG with transparency is too large, try smaller dimension or flatten onto white JPEG
                if (dataUrl.length > 180_000) {
                    val smaller = scaleDownProportionally(working, FALLBACK_DIMENSION_PX)
                    if (smaller !== working) working = smaller
                    dataUrl = encodeBitmapToDataUrl(working, preferPng = hasAlpha, quality = 76)
                }
                if (dataUrl.length > 180_000) {
                    val flattened = flattenOnWhite(working)
                    dataUrl = encodeBitmapToDataUrl(flattened, preferPng = false, quality = 74)
                    if (flattened !== working) flattened.recycle()
                }
                if (dataUrl.length > 195_000) {
                    throw IllegalStateException("حجم الصورة كبير جداً، يرجى اختيار شعار أصغر أو أبسط")
                }

                val palette = extractBrandColorsFromBitmap(working)
                bitmapCache.put(dataUrl, working)
                ProcessedCompanyLogo(
                    dataUrl = dataUrl,
                    bitmap = working,
                    primaryHex = palette.primaryHex,
                    accentHex = palette.accentHex
                )
            }
        }

    fun decodeDataUrl(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val cached = bitmapCache.get(dataUrl)
        if (cached != null && !cached.isRecycled) return cached
        return runCatching {
            val commaIdx = dataUrl.indexOf(',')
            val rawBase64 = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
            val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            bitmapCache.put(dataUrl, bmp)
            bmp
        }.getOrNull()
    }

    private fun decodeScaledFromUri(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > maxSide) {
                    val ratio = maxSide.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * ratio).roundToInt().coerceAtLeast(1),
                        (h * ratio).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxSide * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
    }

    private fun scaleDownProportionally(src: Bitmap, maxSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        val largest = max(w, h)
        if (largest <= maxSide) return src
        val ratio = maxSide.toFloat() / largest.toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, targetW, targetH, true)
    }

    private fun hasMeaningfulTransparency(bitmap: Bitmap): Boolean {
        if (!bitmap.hasAlpha()) return false
        val stepX = max(1, bitmap.width / 16)
        val stepY = max(1, bitmap.height / 16)
        var transparentCount = 0
        for (x in 0 until bitmap.width step stepX) {
            for (y in 0 until bitmap.height step stepY) {
                if (AndroidColor.alpha(bitmap.getPixel(x, y)) < 230) {
                    transparentCount++
                    if (transparentCount >= 4) return true
                }
            }
        }
        return false
    }

    private fun flattenOnWhite(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(AndroidColor.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)
        return out
    }

    private fun encodeBitmapToDataUrl(bitmap: Bitmap, preferPng: Boolean, quality: Int): String {
        val out = ByteArrayOutputStream()
        val mime = if (preferPng) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            "image/png"
        } else {
            val target = if (bitmap.hasAlpha()) flattenOnWhite(bitmap) else bitmap
            target.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(50, 95), out)
            if (target !== bitmap) target.recycle()
            "image/jpeg"
        }
        val bytes = out.toByteArray()
        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:$mime;base64,$base64"
    }

    fun isSafeDataUrl(dataUrl: String?): Boolean {
        if (dataUrl.isNullOrEmpty()) return true
        return dataUrl.length <= 200_000 &&
            dataUrl.startsWith("data:image/") &&
            dataUrl.contains(";base64,")
    }

    fun companyInitials(companyName: String): String {
        val trimmed = companyName.trim()
        if (trimmed.isEmpty()) return "DM"
        val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        val first = words.firstOrNull().orEmpty()
        val second = words.getOrNull(1).orEmpty()
        // If Arabic name, use first character cleanly (or first letter of first two words separated)
        val hasArabic = trimmed.any { it in '\u0600'..'\u06FF' }
        return if (hasArabic) {
            first.take(1)
        } else {
            val a = first.take(1).uppercase(Locale.US)
            val b = if (second.isNotEmpty()) second.take(1).uppercase(Locale.US)
            else first.drop(1).take(1).uppercase(Locale.US)
            (a + b).ifBlank { "DM" }
        }
    }
}
