package com.example.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils

@Immutable
data class A2SemanticColors(
    val isDark: Boolean,
    val inStockFg: Color,
    val inStockBg: Color,
    val lowStockFg: Color,
    val lowStockBg: Color,
    val outOfStockFg: Color,
    val outOfStockBg: Color,
    val proformaBg: Color,
    val proformaFg: Color,
    val proformaAccent: Color,
    val auroraBlue: Color,
    val auroraCyan: Color,
    val auroraGold: Color,
    val glassRim: Color,
    // Dynamic company brand tokens derived from the uploaded logo (or preset)
    val brandPrimaryHex: String = BrandDefaults.PRIMARY_HEX,
    val brandAccentHex: String = BrandDefaults.ACCENT_HEX,
    val brandDeep: Color = BrandOceanDeep,
    val brandDark: Color = BrandOceanDark,
    val brandPrimary: Color = BrandOceanBlue,
    val brandBright: Color = BrandOceanBright,
    val brandSoft: Color = BrandSkyCerulean,
    val brandAccent: Color = BrandGoldAccent,
    val brandAccentBright: Color = BrandChampagneGold,
    val brandAccentContainer: Color = BrandGoldContainer,
    val onBrandAccentContainer: Color = OnBrandGoldContainer
)

private val LightSemanticColors = A2SemanticColors(
    isDark = false,
    inStockFg = StatusInStock,
    inStockBg = StatusInStockBg,
    lowStockFg = StatusLowStock,
    lowStockBg = StatusLowStockBg,
    outOfStockFg = StatusOutOfStock,
    outOfStockBg = StatusOutOfStockBg,
    proformaBg = BrandGoldContainer,
    proformaFg = OnBrandGoldContainer,
    proformaAccent = BrandGoldAccent,
    auroraBlue = AuroraLightBlue,
    auroraCyan = AuroraLightCyan,
    auroraGold = AuroraLightGold,
    glassRim = Color.White.copy(alpha = 0.85f)
)

private val DarkSemanticColors = A2SemanticColors(
    isDark = true,
    inStockFg = StatusInStockDark,
    inStockBg = StatusInStockBgDark,
    lowStockFg = StatusLowStockDark,
    lowStockBg = StatusLowStockBgDark,
    outOfStockFg = StatusOutOfStockDark,
    outOfStockBg = StatusOutOfStockBgDark,
    proformaBg = BrandGoldContainerDark,
    proformaFg = OnBrandGoldContainerDark,
    proformaAccent = BrandChampagneGold,
    auroraBlue = AuroraDarkBlue,
    auroraCyan = AuroraDarkCyan,
    auroraGold = AuroraDarkGold,
    glassRim = Color.White.copy(alpha = 0.11f)
)

val LocalA2Colors = staticCompositionLocalOf { LightSemanticColors }

private fun shiftColor(base: Color, satMul: Float = 1f, satClamp: ClosedFloatingPointRange<Float> = 0f..1f, valSet: Float): Color {
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(
        (base.red * 255).toInt(),
        (base.green * 255).toInt(),
        (base.blue * 255).toInt(),
        hsv
    )
    hsv[1] = (hsv[1] * satMul).coerceIn(satClamp.start, satClamp.endInclusive)
    hsv[2] = valSet.coerceIn(0f, 1f)
    return Color(AndroidColor.HSVToColor(hsv))
}

private fun blendColors(from: Color, to: Color, ratio: Float): Color =
    Color(ColorUtils.blendARGB(from.toArgb(), to.toArgb(), ratio.coerceIn(0f, 1f)))

private fun readableOnColor(bg: Color): Color =
    Color(bestReadableForegroundArgb(bg.toArgb()))

private fun ensureContrast(
    fg: Color,
    bg: Color,
    minContrast: Double,
    darken: Boolean,
    maxSaturation: Float = 0.80f
): Color = Color(
    ensureContrastAgainstArgb(
        colorArgb = fg.toArgb(),
        backgroundArgb = bg.toArgb(),
        minContrast = minContrast,
        darken = darken,
        maxSaturation = maxSaturation
    )
)

private fun buildDynamicLightScheme(primary: Color, accent: Color): Pair<ColorScheme, A2SemanticColors> {
    val rawMid = shiftColor(primary, satMul = 0.96f, satClamp = 0.34f..0.80f, valSet = 0.48f)
    // Guarantee primary works cleanly BOTH as button fill with white text AND as text on white cards (>= 5.0:1)
    val primaryMid = ensureContrast(rawMid, Color.White, minContrast = 5.0, darken = true, maxSaturation = 0.80f)
    val primaryDeep = ensureContrast(
        shiftColor(primaryMid, satMul = 1.05f, satClamp = 0.30f..0.90f, valSet = 0.18f),
        Color.White, minContrast = 11.5, darken = true
    )
    val primaryDark = ensureContrast(
        shiftColor(primaryMid, satMul = 1.02f, satClamp = 0.32f..0.86f, valSet = 0.28f),
        Color.White, minContrast = 8.2, darken = true
    )
    val primaryBright = ensureContrast(
        shiftColor(primaryMid, satMul = 0.94f, satClamp = 0.32f..0.82f, valSet = 0.60f),
        Color.White, minContrast = 4.2, darken = true, maxSaturation = 0.78f
    )
    val primarySoft = shiftColor(primaryMid, satMul = 0.62f, satClamp = 0.22f..0.64f, valSet = 0.74f)
    val primaryContainer = blendColors(Color.White, primaryMid, 0.13f)
    val onPrimaryContainer = ensureContrast(primaryMid, primaryContainer, minContrast = 7.0, darken = true)

    // Accent on light surfaces (>= 4.5:1 against white)
    val accentCore = ensureContrast(
        shiftColor(accent, satMul = 0.92f, satClamp = 0.34f..0.76f, valSet = 0.62f),
        Color.White, minContrast = 4.6, darken = true, maxSaturation = 0.74f
    )
    // Bright accent strictly for badges/highlights INSIDE dark gradient headers (>= 4.5:1 against header)
    val accentBright = ensureContrast(
        blendColors(accent, Color(0xFFFFF8E8), 0.42f),
        primaryDark, minContrast = 4.8, darken = false, maxSaturation = 0.78f
    )
    val accentContainer = blendColors(Color.White, accentCore, 0.15f)
    val onAccentContainer = ensureContrast(accentCore, accentContainer, minContrast = 6.8, darken = true)
    val onAccentBright = readableOnColor(accentBright)

    // Subtle porcelain-tinted light surfaces keeping sharp dark body text
    val background = blendColors(Color(0xFFF6F8FB), primaryMid, 0.025f)
    val surfaceLow = blendColors(Color(0xFFFAFBFD), primaryMid, 0.018f)
    val surfaceContainer = blendColors(Color(0xFFF0F4F8), primaryMid, 0.045f)
    val surfaceHigh = blendColors(Color(0xFFE6ECF3), primaryMid, 0.065f)
    val surfaceHighest = blendColors(Color(0xFFDCE5EE), primaryMid, 0.085f)
    val outline = blendColors(Color(0xFFC5D2DF), primaryMid, 0.08f)
    val outlineVariant = blendColors(Color(0xFFDCE5EE), primaryMid, 0.06f)

    val primaryHex = colorToHex(primaryMid)
    val accentHex = colorToHex(accentCore)

    val scheme = lightColorScheme(
        primary = primaryMid,
        onPrimary = readableOnColor(primaryMid),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = accentCore,
        onSecondary = readableOnColor(accentCore),
        secondaryContainer = accentContainer,
        onSecondaryContainer = onAccentContainer,
        tertiary = primaryDark,
        onTertiary = readableOnColor(primaryDark),
        tertiaryContainer = blendColors(Color.White, primarySoft, 0.18f),
        background = background,
        onBackground = LightOnBackground,
        surface = Color.White,
        onSurface = LightOnSurface,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        surfaceVariant = surfaceContainer,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = StatusOutOfStock,
        onError = Color.White,
        errorContainer = StatusOutOfStockBg,
        onErrorContainer = StatusOutOfStock
    )

    val semantics = LightSemanticColors.copy(
        proformaBg = accentContainer,
        proformaFg = onAccentContainer,
        proformaAccent = accentCore,
        auroraBlue = primarySoft,
        auroraCyan = blendColors(Color.White, primaryBright, 0.50f),
        auroraGold = accentBright,
        brandPrimaryHex = primaryHex,
        brandAccentHex = accentHex,
        brandDeep = primaryDeep,
        brandDark = primaryDark,
        brandPrimary = primaryMid,
        brandBright = primaryBright,
        brandSoft = primarySoft,
        brandAccent = accentCore,
        brandAccentBright = accentBright,
        brandAccentContainer = accentContainer,
        onBrandAccentContainer = onAccentBright
    )
    return scheme to semantics
}

private fun buildDynamicDarkScheme(primary: Color, accent: Color): Pair<ColorScheme, A2SemanticColors> {
    val primaryMid = ensureContrast(
        shiftColor(primary, satMul = 0.94f, satClamp = 0.34f..0.82f, valSet = 0.42f),
        Color.White, minContrast = 4.8, darken = true, maxSaturation = 0.80f
    )
    val primaryDeep = shiftColor(primaryMid, satMul = 1.02f, satClamp = 0.28f..0.88f, valSet = 0.15f)
    val primaryDark = shiftColor(primaryMid, satMul = 1.00f, satClamp = 0.28f..0.85f, valSet = 0.24f)
    val primaryBright = ensureContrast(
        shiftColor(primaryMid, satMul = 0.88f, satClamp = 0.30f..0.78f, valSet = 0.58f),
        Color.White, minContrast = 3.8, darken = true, maxSaturation = 0.78f
    )

    // Crisp neutral midnight surface ladder with minimal brand tint so any logo hue stays clean & readable
    val background = blendColors(Color(0xFF0B0F14), primaryDeep, 0.04f)
    val surface = blendColors(Color(0xFF131922), primaryDeep, 0.05f)
    val surfaceLowest = blendColors(Color(0xFF080B0F), primaryDeep, 0.03f)
    val surfaceLow = blendColors(Color(0xFF19212C), primaryDeep, 0.05f)
    val surfaceContainer = blendColors(Color(0xFF1F2937), primaryDeep, 0.06f)
    val surfaceHigh = blendColors(Color(0xFF263242), primaryDeep, 0.06f)
    val surfaceHighest = blendColors(Color(0xFF2E3C4E), primaryDeep, 0.07f)
    val outline = blendColors(Color(0xFF39485C), primaryMid, 0.08f)
    val outlineVariant = blendColors(Color(0xFF263242), primaryMid, 0.06f)

    // Guarantee primary & accent text/icons stay crisp against dark surfaces (>= 5.8:1)
    val primaryLuminous = ensureContrast(
        blendColors(primary, Color.White, 0.48f),
        surface, minContrast = 6.2, darken = false, maxSaturation = 0.68f
    )
    val primaryContainer = blendColors(surface, primaryMid, 0.36f)
    val onPrimaryContainer = ensureContrast(
        blendColors(Color.White, primaryLuminous, 0.20f),
        primaryContainer, minContrast = 7.2, darken = false
    )

    val accentCore = ensureContrast(
        shiftColor(accent, satMul = 0.90f, satClamp = 0.32f..0.78f, valSet = 0.68f),
        surface, minContrast = 4.8, darken = false, maxSaturation = 0.72f
    )
    val accentLuminous = ensureContrast(
        blendColors(accent, Color(0xFFFFF6E2), 0.38f),
        primaryDark, minContrast = 5.4, darken = false, maxSaturation = 0.72f
    )
    val accentContainer = blendColors(surface, accentCore, 0.28f)
    val onAccentContainer = ensureContrast(
        blendColors(Color.White, accentLuminous, 0.22f),
        accentContainer, minContrast = 7.0, darken = false
    )

    val primaryHex = colorToHex(primaryMid)
    val accentHex = colorToHex(accentCore)

    val scheme = darkColorScheme(
        primary = primaryLuminous,
        onPrimary = readableOnColor(primaryLuminous),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = accentLuminous,
        onSecondary = readableOnColor(accentLuminous),
        secondaryContainer = accentContainer,
        onSecondaryContainer = onAccentContainer,
        tertiary = primaryBright,
        onTertiary = readableOnColor(primaryBright),
        background = background,
        onBackground = DarkOnBackground,
        surface = surface,
        onSurface = DarkOnSurface,
        surfaceContainerLowest = surfaceLowest,
        surfaceContainerLow = surfaceLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        surfaceVariant = surfaceContainer,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = outline,
        outlineVariant = outlineVariant,
        error = StatusOutOfStockDark,
        onError = Color(0xFF560A0F),
        errorContainer = StatusOutOfStockBgDark,
        onErrorContainer = Color(0xFFFFDAD6)
    )

    val semantics = DarkSemanticColors.copy(
        proformaBg = accentContainer,
        proformaFg = onAccentContainer,
        proformaAccent = accentLuminous,
        auroraBlue = primaryMid,
        auroraCyan = primaryBright,
        auroraGold = shiftColor(accent, satMul = 0.68f, satClamp = 0.26f..0.64f, valSet = 0.56f),
        brandPrimaryHex = primaryHex,
        brandAccentHex = accentHex,
        brandDeep = primaryDeep,
        brandDark = primaryDark,
        brandPrimary = primaryMid,
        brandBright = primaryBright,
        brandSoft = primaryLuminous,
        brandAccent = accentCore,
        brandAccentBright = accentLuminous,
        brandAccentContainer = accentContainer,
        onBrandAccentContainer = readableOnColor(accentLuminous)
    )
    return scheme to semantics
}

// Expressive soft-squircle & pill geometry
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun A2DentalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    primaryColorHex: String? = null,
    accentColorHex: String? = null,
    content: @Composable () -> Unit
) {
    val normPrimary = normalizeHexColor(primaryColorHex, BrandDefaults.PRIMARY_HEX)
    val normAccent = normalizeHexColor(accentColorHex, BrandDefaults.ACCENT_HEX)

    val (colorScheme, semanticColors) = remember(darkTheme, normPrimary, normAccent) {
        val basePrimary = parseHexColor(normPrimary, BrandOceanBlue)
        val baseAccent = parseHexColor(normAccent, BrandGoldAccent)
        if (darkTheme) buildDynamicDarkScheme(basePrimary, baseAccent)
        else buildDynamicLightScheme(basePrimary, baseAccent)
    }

    CompositionLocalProvider(LocalA2Colors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
