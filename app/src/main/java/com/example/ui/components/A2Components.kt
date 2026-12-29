package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import android.util.Base64
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CurrencyCodes
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.Invoice
import com.example.data.InvoiceTypes
import com.example.data.PaymentMethods
import com.example.data.Product
import com.example.data.fmtCurrency
import com.example.data.fmtNum
import com.example.data.fmtUsd
import com.example.ui.theme.BrandDefaults
import com.example.ui.util.WhatsAppHelper
import com.example.ui.theme.CompanyLogoCodec
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors
import com.example.ui.theme.normalizeHexColor
import java.io.ByteArrayOutputStream

/**
 * Atmospheric radial aurora canvas behind screens — brings a calm, luminous
 * Material 3 Expressive depth while staying faithful to A2's Ocean Blue & Gold palette.
 */
@Composable
fun ExpressiveAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val a2 = LocalA2Colors.current
    val bg = MaterialTheme.colorScheme.background
    val blueAlpha = if (a2.isDark) 0.24f else 0.14f
    val cyanAlpha = if (a2.isDark) 0.16f else 0.11f
    val goldAlpha = if (a2.isDark) 0.12f else 0.12f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(a2.auroraBlue.copy(alpha = blueAlpha), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.08f),
                    radius = w * 0.95f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(a2.auroraGold.copy(alpha = goldAlpha), Color.Transparent),
                    center = Offset(w * 0.10f, h * 0.22f),
                    radius = w * 0.72f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(a2.auroraCyan.copy(alpha = cyanAlpha), Color.Transparent),
                    center = Offset(w * 0.52f, h * 0.94f),
                    radius = w * 0.92f
                )
            )
        }
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground
        ) {
            content()
        }
    }
}

@Composable
fun expressiveCardColor(): Color {
    val a2 = LocalA2Colors.current
    return if (a2.isDark) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
}

@Composable
fun expressiveCardBorder(alphaMultiplier: Float = 1f): BorderStroke {
    val a2 = LocalA2Colors.current
    val base = if (a2.isDark) Color.White.copy(alpha = 0.08f * alphaMultiplier)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f * alphaMultiplier)
    return BorderStroke(1.dp, base)
}

/**
 * Dynamic company logo badge: displays the uploaded company logo when present,
 * or a crisp branded monogram derived from the company name in the company's primary color.
 */
@Composable
fun CompanyLogoBadge(
    logoDataUrl: String?,
    companyName: String,
    width: Dp = 64.dp,
    height: Dp = 42.dp,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val a2 = LocalA2Colors.current
    val resolvedBorder = borderColor ?: a2.brandAccentBright.copy(alpha = 0.85f)
    val decodedBitmap = remember(logoDataUrl) {
        CompanyLogoCodec.decodeDataUrl(logoDataUrl)
    }

    Surface(
        modifier = modifier.size(width = width, height = height),
        shape = RoundedCornerShape(14.dp),
        color = if (decodedBitmap != null) Color.White else a2.brandPrimary,
        border = BorderStroke(1.dp, resolvedBorder),
        shadowElevation = 3.dp
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = if (companyName.isNotBlank()) "شعار $companyName" else "شعار الشركة",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        } else {
            val initials = remember(companyName) { CompanyLogoCodec.companyInitials(companyName) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(a2.brandDark, a2.brandBright)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    fontFamily = JakartaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (height.value * 0.42f).coerceIn(13f, 28f).sp,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun A2LogoBadge(
    width: Dp = 64.dp,
    height: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val a2 = LocalA2Colors.current
    Surface(
        modifier = modifier.size(width = width, height = height),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, a2.brandAccentBright.copy(alpha = 0.82f)),
        shadowElevation = 3.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.dentstock_logo),
            contentDescription = "DentStock logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun rememberPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.88f
): Float {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    return scale
}

@Composable
fun Modifier.livePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier {
    val scale = rememberPressScale(interactionSource, pressedScale)
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun rememberBounceScale(trigger: Any?): Float {
    val anim = remember { Animatable(1f) }
    val firstRun = remember { booleanArrayOf(true) }
    LaunchedEffect(trigger) {
        if (firstRun[0]) {
            firstRun[0] = false
            return@LaunchedEffect
        }
        anim.snapTo(1.24f)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }
    return anim.value
}

@Composable
fun LiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val a2 = LocalA2Colors.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interactionSource, pressedScale = 0.91f)
    val selectBounce = rememberBounceScale(selected)
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        leadingIcon = leadingIcon,
        shape = CircleShape,
        interactionSource = interactionSource,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = if (a2.isDark) {
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            },
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = if (a2.isDark) {
                Color.White.copy(alpha = 0.09f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
            },
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = if (a2.isDark) 0.45f else 0.25f),
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp
        ),
        modifier = modifier.graphicsLayer {
            val combined = pressScale * (if (selected) selectBounce else 1f)
            scaleX = combined
            scaleY = combined
        }
    )
}

@Composable
fun LiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.82f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_btn_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (isPressed) -8f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_btn_rot"
    )
    IconButton(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationZ = rotation
        },
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun LiveFilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(),
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "filled_icon_btn_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (isPressed) 10f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "filled_icon_btn_rot"
    )
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationZ = rotation
        },
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun LiveFilledTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledTonalIconButtonColors(),
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tonal_icon_btn_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (isPressed) -10f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tonal_icon_btn_rot"
    )
    FilledTonalIconButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            rotationZ = rotation
        },
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val a2 = LocalA2Colors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.955f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "kpi_card_scale"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "kpi_icon_scale"
    )

    val cardShape = RoundedCornerShape(26.dp)
    val cardModifier = if (onClick != null) {
        modifier
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = cardShape,
        color = expressiveCardColor(),
        tonalElevation = if (a2.isDark) 2.dp else 1.dp,
        shadowElevation = if (a2.isDark) 0.dp else 2.dp,
        border = expressiveCardBorder()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle accent corner glow
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (a2.isDark) 0.14f else 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(0f, 0f),
                            radius = 280f
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = if (a2.isDark) 0.28f else 0.18f),
                                        accentColor.copy(alpha = if (a2.isDark) 0.14f else 0.08f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (subtitle != null) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = if (a2.isDark) 0.19f else 0.11f)
                        ) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun InvoiceTypePill(
    invoiceType: String,
    modifier: Modifier = Modifier
) {
    val a2 = LocalA2Colors.current
    val isProforma = invoiceType == InvoiceTypes.PROFORMA
    val bg by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primaryContainer,
        label = "invoice_pill_bg"
    )
    val fg = MaterialTheme.colorScheme.onPrimaryContainer
    val iconTint = MaterialTheme.colorScheme.primary
    val icon = if (isProforma) Icons.Default.Description else Icons.Default.Verified
    val label = if (isProforma) "مبدئية • عرض سعر" else "مبيعات نهائية"

    val iconBounce = rememberBounceScale(invoiceType)
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, iconTint.copy(alpha = if (a2.isDark) 0.42f else 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        scaleX = iconBounce
                        scaleY = iconBounce
                    }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun StockStatusPill(
    status: String,
    modifier: Modifier = Modifier
) {
    val a2 = LocalA2Colors.current
    val (fg, bg) = when (status) {
        Product.STATUS_IN -> a2.inStockFg to a2.inStockBg
        Product.STATUS_LOW -> a2.lowStockFg to a2.lowStockBg
        else -> a2.outOfStockFg to a2.outOfStockBg
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = if (a2.isDark) 0.28f else 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val a2 = LocalA2Colors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = expressiveCardColor(),
        tonalElevation = if (a2.isDark) 2.dp else 1.dp,
        border = expressiveCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                val interaction = remember { MutableInteractionSource() }
                Button(
                    onClick = onAction,
                    interactionSource = interaction,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .livePressScale(interaction, 0.94f)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

object InvoicePrintHelper {
    // Hold active WebView reference until onPageFinished hands it to PrintManager so GC cannot discard it mid-load.
    private var activePrintWebView: WebView? = null

    private fun resolveCompanyFileSlug(companyName: String): String {
        val cleaned = companyName.trim()
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]+"), "_")
            .trim('_')
            .take(24)
        return cleaned.ifBlank { "Invoice" }
    }

    private fun buildInvoiceHtml(
        inv: Invoice,
        companyName: String,
        logoDataUrl: String,
        primaryColorHex: String,
        accentColorHex: String,
        liveRate: Double,
        egpRate: Double,
        bankakAccountNumber: String,
        bankakAccountName: String
    ): String {
        val isProforma = inv.isProforma
        val isCredit = inv.paymentStatus == PaymentMethods.CREDIT
        val currency = inv.effectiveInvoiceCurrency
        val isForeign = currency != CurrencyCodes.SDG
        val currencyLabel = CurrencyCodes.symbol(currency)
        val safeCompanyName = companyName.trim().ifBlank { "فاتورة" }
        val brandPrimaryHex = normalizeHexColor(primaryColorHex, BrandDefaults.PRIMARY_HEX)
        // Unified brand color across both Proforma and Final invoices (only title/badge text & Bankak box differ)
        val activeHex = brandPrimaryHex
        val softActiveTint = mixHexWithWhite(activeHex, 0.87f)
        val effectiveUsdRate = if (liveRate > 0.0) liveRate else inv.exchangeRateSnapshot
        val effectiveEgpRate = if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE

        val docSubtitle = if (isProforma) {
            "فاتورة مبدئية / عرض سعر (Proforma Invoice)"
        } else {
            "فاتورة مبيعات (Sales Invoice)"
        }
        val noticeHtml = when {
            isProforma && isForeign -> """
                <div style="background:$softActiveTint;border:1.2px solid $activeHex;color:#0B1C2C;padding:10px 14px;border-radius:10px;margin-bottom:14px;font-size:12px;">
                    <b>ملاحظة:</b> هذه فاتورة مبدئية (عرض سعر) مُسعّرة بـ ${escapeHtml(CurrencyCodes.labelAr(currency))}، وتُسوّى بسعر الصرف يوم السداد، ولم يُخصم من المخزون بعد.
                </div>
            """.trimIndent()
            isProforma -> """
                <div style="background:$softActiveTint;border:1.2px solid $activeHex;color:#0B1C2C;padding:10px 14px;border-radius:10px;margin-bottom:14px;font-size:12px;">
                    <b>ملاحظة:</b> هذه فاتورة مبدئية (عرض سعر) للعلم والتسعير فقط ولم يُخصم من المخزون بعد. يرجى التحويل لتأكيد الطلب وإصدار الفاتورة النهائية.
                </div>
            """.trimIndent()
            isCredit -> """
                <div style="background:#FFF4E0;border:1.2px solid #C87B12;color:#0B1C2C;padding:10px 14px;border-radius:10px;margin-bottom:14px;font-size:12px;">
                    <b>تنبيه الآجل:</b> قيمة هذه الفاتورة مسجلة كدين آجل بـ ${escapeHtml(CurrencyCodes.labelAr(currency))}، وتُسوّى بسعر الصرف يوم السداد.
                </div>
            """.trimIndent()
            else -> ""
        }

        val resolvedLogoDataUri = logoDataUrl.takeIf { it.startsWith("data:image/") && it.contains(";base64,") }
        val initials = CompanyLogoCodec.companyInitials(safeCompanyName)
        val logoHtml = if (resolvedLogoDataUri != null) {
            """<img src="$resolvedLogoDataUri" alt="${escapeHtml(safeCompanyName)}" style="height:68px;max-width:110px;object-fit:contain;margin-left:16px;border-radius:10px;border:1.5px solid $activeHex;padding:3px;background:#ffffff;" />"""
        } else {
            """<div class="logo">${escapeHtml(initials)}</div>"""
        }

        val rowsHtml = inv.lines.mapIndexed { idx, l ->
            val uAmt = inv.lineDisplayAmount(l, effectiveUsdRate, effectiveEgpRate)
            val tAmt = uAmt * l.qty
            val uText = fmtCurrency(uAmt, currency)
            val tText = fmtCurrency(tAmt, currency)
            """
            <tr>
                <td>${idx + 1}</td>
                <td dir="ltr">${escapeHtml(l.code)}</td>
                <td>${escapeHtml(l.name)}</td>
                <td>${l.qty}</td>
                <td dir="${if (currency == CurrencyCodes.USD) "ltr" else "rtl"}">$uText</td>
                <td dir="${if (currency == CurrencyCodes.USD) "ltr" else "rtl"}">$tText</td>
            </tr>
            """.trimIndent()
        }.joinToString("")

        val escapedCompanyName = escapeHtml(safeCompanyName)
        val subDisplay = if (isForeign) inv.effectiveSubtotalForeign(effectiveUsdRate, effectiveEgpRate) else inv.effectiveSubtotalUsd * effectiveUsdRate
        val discDisplay = if (isForeign) inv.effectiveDiscountForeign(effectiveUsdRate, effectiveEgpRate) else inv.effectiveDiscountUsd * effectiveUsdRate
        val netDisplay = if (isForeign) inv.effectiveNetTotalForeign(effectiveUsdRate, effectiveEgpRate) else inv.liveTotalSdg(effectiveUsdRate, effectiveEgpRate)
        val remForeign = inv.effectiveRemainingForeign(effectiveUsdRate, effectiveEgpRate)
        val paidForeign = (netDisplay - remForeign).coerceAtLeast(0.0)
        val valDir = if (currency == CurrencyCodes.USD) "ltr" else "rtl"

        val creditSummaryHtml = if (!isProforma && isCredit && remForeign > 0.01) {
            """
            <tr><td>المدفوع مقدماً ($currencyLabel)</td><td dir="$valDir">${fmtCurrency(paidForeign, currency)}</td></tr>
            <tr><td><b>المتبقي دين آجل ($currencyLabel)</b></td><td dir="$valDir"><b>${fmtCurrency(remForeign, currency)}</b></td></tr>
            """.trimIndent()
        } else ""
        val bankakRefHtml = if (!isProforma && inv.bankakRef.isNotBlank()) {
            """<p style="margin:6px 0 0 0;"><b>رقم عملية بنكك:</b> ${escapeHtml(inv.bankakRef)}</p>"""
        } else ""

        // STRICT RULE: Company Bankak payment account box is shown ONLY on PROFORMA invoices.
        // Once converted to FINAL, it is completely removed from print & shared PDFs.
        val cleanBankakNo = bankakAccountNumber.trim()
        val cleanBankakName = bankakAccountName.trim()
        val sdgTransferEq = inv.liveTotalSdg(effectiveUsdRate, effectiveEgpRate)
        val proformaBankakBoxHtml = if (isProforma && (cleanBankakNo.isNotBlank() || cleanBankakName.isNotBlank())) {
            val numberRow = if (cleanBankakNo.isNotBlank()) {
                """<div style="font-size:18px;font-weight:900;color:$activeHex;letter-spacing:1px;direction:ltr;display:inline-block;background:#ffffff;border:1.4px solid $activeHex;padding:5px 14px;border-radius:8px;margin-top:4px;">${escapeHtml(cleanBankakNo)}</div>"""
            } else ""
            val holderRow = if (cleanBankakName.isNotBlank()) {
                """<p style="margin:6px 0 0 0;font-size:13px;color:#0B1C2C;"><b>باسم:</b> ${escapeHtml(cleanBankakName)}</p>"""
            } else ""
            """
            <div style="margin-top:20px;background:$softActiveTint;border:2px solid $activeHex;border-radius:12px;padding:14px 16px;">
                <div style="font-size:13px;font-weight:800;color:$activeHex;margin-bottom:4px;">بيانات السداد عبر بنكك (للتحويل الفوري بالجنيه السوداني)</div>
                $numberRow
                $holderRow
                ${if (isForeign) """<p style="margin:7px 0 0 0;font-size:12px;color:#0B1C2C;"><b>المبلغ المعادل للتحويل اليوم:</b> ${fmtNum(sdgTransferEq)} ج.س</p>""" else ""}
                <p style="margin:6px 0 0 0;font-size:11px;color:#526577;">يرجى إرسال إشعار التحويل لتأكيد الطلب وإصدار الفاتورة النهائية.</p>
            </div>
            """.trimIndent()
        } else ""

        val metaSecondRow = if (isProforma) {
            """<p style="margin:0;"><b>عملة العرض:</b> ${escapeHtml(CurrencyCodes.labelAr(currency))}</p>"""
        } else {
            """<p style="margin:0;"><b>طريقة الدفع:</b> ${escapeHtml(inv.paymentStatus)}</p>"""
        }

        return """
            <html dir="rtl" lang="ar">
            <head>
                <meta charset="utf-8"/>
                <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
                <style>
                    * { box-sizing: border-box; }
                    body { font-family: sans-serif; padding: 24px; margin: 0; color: #0B1C2C; background: #ffffff; }
                    .header { display: flex; align-items: center; justify-content: space-between; border-bottom: 3px solid $activeHex; padding-bottom: 14px; margin-bottom: 18px; }
                    .brand { display: flex; align-items: center; }
                    .logo { background: $activeHex; color: #fff; font-weight: 900; font-size: 24px; padding: 14px 18px; border-radius: 12px; margin-left: 14px; border: 2px solid $activeHex; }
                    .badge { background: $softActiveTint; color: #0B1C2C; border: 1.5px solid $activeHex; padding: 6px 14px; border-radius: 999px; font-weight: bold; font-size: 13px; white-space: nowrap; }
                    .meta { display: flex; justify-content: space-between; background: #F5F7FA; border: 1px solid #DCE4EC; padding: 12px 16px; border-radius: 10px; margin-bottom: 14px; font-size: 13px; }
                    table { width: 100%; border-collapse: collapse; margin-top: 12px; }
                    th, td { border: 1px solid #CAD8E4; padding: 9px 8px; text-align: right; font-size: 13px; }
                    th { background: $activeHex; color: white; }
                    tr:nth-child(even) td { background: #F8FAFC; }
                    .totals { margin-top: 18px; width: 370px; max-width: 100%; margin-right: auto; }
                    .totals tr.net td { background: $softActiveTint; color: #0B1C2C; font-weight: bold; font-size: 15px; border-top: 2px solid $activeHex; border-bottom: 1.5px solid $activeHex; }
                    .stamp-box { margin-top: 26px; display: flex; justify-content: space-between; font-size: 12px; color: #526577; }
                    .footer { margin-top: 20px; text-align: center; color: #526577; font-size: 12px; border-top: 2px solid $activeHex; padding-top: 12px; }
                </style>
            </head>
            <body>
                <div class="header">
                    <div class="brand">
                        $logoHtml
                        <div>
                            <h2 style="margin:0;color:$activeHex;">$escapedCompanyName</h2>
                            <p style="margin:4px 0 0 0;color:#526577;">$docSubtitle</p>
                        </div>
                    </div>
                    <div class="badge">${if (isProforma) "فاتورة مبدئية" else "فاتورة مبيعات"}</div>
                </div>
                $noticeHtml
                <div class="meta">
                    <div>
                        <p style="margin:0 0 6px 0;"><b>رقم الفاتورة:</b> ${escapeHtml(inv.invoiceNo)}</p>
                        <p style="margin:0;"><b>اسم العميل:</b> ${escapeHtml(inv.customerName)}</p>
                        $bankakRefHtml
                    </div>
                    <div>
                        <p style="margin:0 0 6px 0;"><b>التاريخ:</b> ${escapeHtml(inv.date)}</p>
                        $metaSecondRow
                    </div>
                </div>
                <table>
                    <tr><th>م</th><th>كود الصنف</th><th>اسم الصنف</th><th>الكمية</th><th>سعر الوحدة ($currencyLabel)</th><th>الإجمالي ($currencyLabel)</th></tr>
                    $rowsHtml
                </table>
                <table class="totals">
                    <tr><td>الإجمالي قبل الخصم ($currencyLabel)</td><td dir="$valDir">${fmtCurrency(subDisplay, currency)}</td></tr>
                    <tr><td>الخصم ($currencyLabel)</td><td dir="$valDir">${fmtCurrency(discDisplay, currency)}</td></tr>
                    <tr class="net"><td>${if (isProforma) "الإجمالي التقديري الصافي ($currencyLabel)" else "الصافي النهائي ($currencyLabel)"}</td><td dir="$valDir">${fmtCurrency(netDisplay, currency)}</td></tr>
                    $creditSummaryHtml
                </table>
                $proformaBankakBoxHtml
                <div class="stamp-box">
                    <div>توقيع / ختم الشركة: ____________________</div>
                    <div>توقيع المستلم: ____________________</div>
                </div>
                <div class="footer">شكراً لتعاملكم معنا — $escapedCompanyName</div>
            </body>
            </html>
        """.trimIndent()
    }

    fun printInvoicePdf(
        context: Context,
        inv: Invoice,
        companyName: String = "",
        logoDataUrl: String = "",
        primaryColorHex: String = BrandDefaults.PRIMARY_HEX,
        accentColorHex: String = BrandDefaults.ACCENT_HEX,
        liveRate: Double = inv.exchangeRateSnapshot,
        bankakAccountNumber: String = "",
        bankakAccountName: String = "",
        egpRate: Double = DEFAULT_EGP_RATE
    ) {
        val safeCompanyName = companyName.trim().ifBlank { "فاتورة" }
        val html = buildInvoiceHtml(
            inv = inv,
            companyName = safeCompanyName,
            logoDataUrl = logoDataUrl,
            primaryColorHex = primaryColorHex,
            accentColorHex = accentColorHex,
            liveRate = liveRate,
            egpRate = egpRate,
            bankakAccountNumber = bankakAccountNumber,
            bankakAccountName = bankakAccountName
        )

        val webView = WebView(context)
        activePrintWebView = webView
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val safePrefix = resolveCompanyFileSlug(safeCompanyName)
                    val jobName = "${safePrefix}_${inv.invoiceNo}"
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                }
                activePrintWebView = null
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
    }

    /**
     * Generates a crisp, guaranteed non-empty PDF invoice natively using PdfDocument + Canvas + StaticLayout
     * (never relies on a detached WebView frame). Uses the customized company name first, applies the brand
     * accent color across PROFORMA invoices, stamps the uploaded company logo, includes the Bankak payment
     * box strictly on PROFORMA invoices, and shares directly to WhatsApp via FileProvider.
     */
    fun shareInvoicePdfToWhatsApp(
        context: Context,
        inv: Invoice,
        companyName: String = "",
        logoDataUrl: String = "",
        primaryColorHex: String = BrandDefaults.PRIMARY_HEX,
        accentColorHex: String = BrandDefaults.ACCENT_HEX,
        liveRate: Double = inv.exchangeRateSnapshot,
        bankakAccountNumber: String = "",
        bankakAccountName: String = "",
        customerPhone: String = "",
        egpRate: Double = DEFAULT_EGP_RATE,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        val mainHandler = Handler(Looper.getMainLooper())
        val safeCompanyName = companyName.trim().ifBlank { "فاتورة" }

        Thread {
            val result = runCatching {
                val pdfFile = generateNativeInvoicePdfFile(
                    context = appContext,
                    inv = inv,
                    safeCompanyName = safeCompanyName,
                    logoDataUrl = logoDataUrl,
                    primaryColorHex = primaryColorHex,
                    accentColorHex = accentColorHex,
                    liveRate = liveRate,
                    egpRate = egpRate,
                    bankakAccountNumber = bankakAccountNumber,
                    bankakAccountName = bankakAccountName
                )
                if (!pdfFile.exists() || pdfFile.length() == 0L) {
                    throw IllegalStateException("PDF file is empty")
                }
                pdfFile
            }

            mainHandler.post {
                result.onSuccess { pdfFile ->
                    runCatching {
                        val uri = FileProvider.getUriForFile(
                            appContext,
                            "${appContext.packageName}.fileprovider",
                            pdfFile
                        )
                        val docLabel = InvoiceTypes.labelAr(inv.invoiceType)
                        val caption = buildString {
                            append("$safeCompanyName — $docLabel رقم ${inv.invoiceNo}")
                            if (inv.isProforma && bankakAccountNumber.isNotBlank()) {
                                append("\nبيانات حساب بنكك موضحة أسفل ملف PDF المرفق.")
                            }
                        }
                        val baseIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "$safeCompanyName — $docLabel ${inv.invoiceNo}")
                            putExtra(Intent.EXTRA_TEXT, caption)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val normalizedPhone = WhatsAppHelper.sanitizePhoneForWhatsApp(customerPhone)
                        if (normalizedPhone.isNotBlank()) {
                            baseIntent.putExtra("jid", "$normalizedPhone@s.whatsapp.net")
                        }

                        val pm = context.packageManager
                        val whatsappPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
                        }
                        if (whatsappPkg != null) {
                            baseIntent.setPackage(whatsappPkg)
                            baseIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching {
                                context.startActivity(baseIntent)
                            }.onFailure {
                                baseIntent.setPackage(null)
                                val chooser = Intent.createChooser(baseIntent, "مشاركة $safeCompanyName PDF").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(chooser)
                            }
                        } else {
                            val chooser = Intent.createChooser(baseIntent, "مشاركة $safeCompanyName PDF").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(chooser)
                        }
                        onComplete()
                    }.onFailure { err ->
                        onError("تعذر مشاركة ملف PDF: ${err.localizedMessage.orEmpty()}")
                    }
                }.onFailure { err ->
                    onError("تعذر تجهيز ملف PDF: ${err.localizedMessage.orEmpty()}")
                }
            }
        }.start()
    }

    private fun generateNativeInvoicePdfFile(
        context: Context,
        inv: Invoice,
        safeCompanyName: String,
        logoDataUrl: String,
        primaryColorHex: String,
        accentColorHex: String,
        liveRate: Double,
        egpRate: Double,
        bankakAccountNumber: String,
        bankakAccountName: String
    ): File {
        val pageW = 595
        val pageH = 842
        val margin = 28f
        val contentW = pageW - margin * 2f

        val isProforma = inv.isProforma
        val isCredit = inv.paymentStatus == PaymentMethods.CREDIT
        val currency = inv.effectiveInvoiceCurrency
        val isForeign = currency != CurrencyCodes.SDG
        val currencyLabel = CurrencyCodes.symbol(currency)
        val brandPrimary = parseColorSafe(primaryColorHex, BrandDefaults.PRIMARY_HEX)
        // Unified brand color across both Proforma and Final invoices
        val activeColor = brandPrimary
        val softActive = mixColorWithWhiteInt(activeColor, 0.88f)
        val inkColor = AndroidColor.rgb(11, 28, 44)
        val mutedColor = AndroidColor.rgb(82, 101, 119)
        val borderColor = AndroidColor.rgb(202, 216, 228)
        val metaBg = AndroidColor.rgb(245, 247, 250)
        val altRowBg = AndroidColor.rgb(248, 250, 252)
        val effectiveUsdRate = if (liveRate > 0.0) liveRate else inv.exchangeRateSnapshot
        val effectiveEgpRate = if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        fun makeTextPaint(
            sizeSp: Float,
            color: Int,
            bold: Boolean = false
        ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizeSp
            this.color = color
            typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

        fun buildLayout(
            text: String,
            paint: TextPaint,
            width: Float,
            align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            rtl: Boolean = true
        ): StaticLayout {
            val safeW = width.toInt().coerceAtLeast(1)
            val dir = if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
                .setAlignment(align)
                .setTextDirection(dir)
                .setLineSpacing(2f, 1.08f)
                .setIncludePad(false)
                .build()
        }

        fun drawStatic(
            canvas: AndroidCanvas,
            layout: StaticLayout,
            x: Float,
            y: Float
        ) {
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
        }

        // Safely prepare software logo bitmap if uploaded
        val rawLogo = runCatching { CompanyLogoCodec.decodeDataUrl(logoDataUrl) }.getOrNull()
        val logoBitmap = rawLogo?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }?.let { src ->
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                src.config == Bitmap.Config.HARDWARE
            ) {
                runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
            } else {
                src
            }
        }

        // Table columns in RTL order (right -> left): #, code, name, qty, unit, total
        val colWIndex = 28f
        val colWCode = 76f
        val colWName = 205f
        val colWQty = 48f
        val colWUnit = 90f
        val colWTotal = contentW - (colWIndex + colWCode + colWName + colWQty + colWUnit) // ~92f

        val colRightTotal = margin + colWTotal
        val colLeftTotal = margin
        val colLeftUnit = colRightTotal
        val colLeftQty = colLeftUnit + colWUnit
        val colLeftName = colLeftQty + colWQty
        val colLeftCode = colLeftName + colWName
        val colLeftIndex = colLeftCode + colWCode

        fun drawTableHeader(canvas: AndroidCanvas, startY: Float): Float {
            val h = 24f
            fillPaint.color = activeColor
            canvas.drawRect(margin, startY, pageW - margin, startY + h, fillPaint)
            val hp = makeTextPaint(8.8f, AndroidColor.WHITE, bold = true)
            val ty = startY + 6.5f
            drawStatic(canvas, buildLayout("م", hp, colWIndex - 4f, Layout.Alignment.ALIGN_CENTER), colLeftIndex + 2f, ty)
            drawStatic(canvas, buildLayout("كود الصنف", hp, colWCode - 6f, Layout.Alignment.ALIGN_CENTER), colLeftCode + 3f, ty)
            drawStatic(canvas, buildLayout("اسم الصنف", hp, colWName - 10f, Layout.Alignment.ALIGN_NORMAL), colLeftName + 5f, ty)
            drawStatic(canvas, buildLayout("الكمية", hp, colWQty - 4f, Layout.Alignment.ALIGN_CENTER), colLeftQty + 2f, ty)
            drawStatic(canvas, buildLayout("السعر ($currencyLabel)", hp, colWUnit - 6f, Layout.Alignment.ALIGN_CENTER), colLeftUnit + 3f, ty)
            drawStatic(canvas, buildLayout("الإجمالي ($currencyLabel)", hp, colWTotal - 6f, Layout.Alignment.ALIGN_CENTER), colLeftTotal + 3f, ty)
            return startY + h
        }

        val pdfDocument = PdfDocument()
        try {
            var pageNum = 1
            var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            canvas.drawColor(AndroidColor.WHITE)

            // Top brand bar
            fillPaint.color = activeColor
            canvas.drawRect(0f, 0f, pageW.toFloat(), 6f, fillPaint)

            var y = margin + 4f

            // Logo on right side (RTL start)
            val logoBoxW = 68f
            val logoBoxH = 58f
            val logoLeft = pageW - margin - logoBoxW
            val logoRect = RectF(logoLeft, y, logoLeft + logoBoxW, y + logoBoxH)
            if (logoBitmap != null && !logoBitmap.isRecycled) {
                fillPaint.color = AndroidColor.WHITE
                canvas.drawRoundRect(logoRect, 10f, 10f, fillPaint)
                strokePaint.color = activeColor
                strokePaint.strokeWidth = 1.4f
                canvas.drawRoundRect(logoRect, 10f, 10f, strokePaint)

                val pad = 5f
                val iw = (logoBoxW - pad * 2f).coerceAtLeast(1f)
                val ih = (logoBoxH - pad * 2f).coerceAtLeast(1f)
                val scale = minOf(iw / logoBitmap.width.toFloat(), ih / logoBitmap.height.toFloat())
                val dw = logoBitmap.width * scale
                val dh = logoBitmap.height * scale
                val dl = logoRect.centerX() - dw / 2f
                val dt = logoRect.centerY() - dh / 2f
                canvas.drawBitmap(
                    logoBitmap,
                    Rect(0, 0, logoBitmap.width, logoBitmap.height),
                    RectF(dl, dt, dl + dw, dt + dh),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                )
            } else {
                fillPaint.color = activeColor
                canvas.drawRoundRect(logoRect, 10f, 10f, fillPaint)
                val initPaint = makeTextPaint(20f, AndroidColor.WHITE, bold = true)
                val initLayout = buildLayout(CompanyLogoCodec.companyInitials(safeCompanyName), initPaint, logoBoxW, Layout.Alignment.ALIGN_CENTER, rtl = false)
                drawStatic(canvas, initLayout, logoLeft, y + (logoBoxH - initLayout.height) / 2f)
            }

            // Invoice type pill on left side (RTL end)
            val badgeLabel = if (isProforma) "فاتورة مبدئية" else "فاتورة مبيعات"
            val badgeW = 104f
            val badgeH = 26f
            val badgeRect = RectF(margin, y + 12f, margin + badgeW, y + 12f + badgeH)
            fillPaint.color = softActive
            canvas.drawRoundRect(badgeRect, 13f, 13f, fillPaint)
            strokePaint.color = activeColor
            strokePaint.strokeWidth = 1.4f
            canvas.drawRoundRect(badgeRect, 13f, 13f, strokePaint)
            val badgePaint = makeTextPaint(9.5f, activeColor, bold = true)
            val badgeLayout = buildLayout(badgeLabel, badgePaint, badgeW, Layout.Alignment.ALIGN_CENTER)
            drawStatic(canvas, badgeLayout, margin, badgeRect.top + (badgeH - badgeLayout.height) / 2f)

            // Customized Company Name (FIRST & PRIMARY heading) + subtitle
            val titleX = margin + badgeW + 10f
            val titleMaxW = (logoLeft - 12f) - titleX
            val titlePaint = makeTextPaint(16.5f, activeColor, bold = true)
            val titleLayout = buildLayout(safeCompanyName, titlePaint, titleMaxW, Layout.Alignment.ALIGN_NORMAL)
            drawStatic(canvas, titleLayout, titleX, y + 4f)

            val docSubtitle = if (isProforma) {
                "فاتورة مبدئية / عرض سعر (Proforma Invoice)"
            } else {
                "فاتورة مبيعات (Sales Invoice)"
            }
            val subPaint = makeTextPaint(9.2f, mutedColor, bold = false)
            val subLayout = buildLayout(docSubtitle, subPaint, titleMaxW, Layout.Alignment.ALIGN_NORMAL)
            drawStatic(canvas, subLayout, titleX, y + 8f + titleLayout.height)

            y += maxOf(logoBoxH, (titleLayout.height + subLayout.height + 12f)) + 10f

            // Header divider rule in active color (accent for proforma)
            fillPaint.color = activeColor
            canvas.drawRect(margin, y, pageW - margin, y + 2.5f, fillPaint)
            y += 12f

            // Optional Proforma / Credit notice
            if (isProforma) {
                val notePaint = makeTextPaint(8.8f, inkColor, bold = false)
                val noteText = if (isForeign) {
                    "ملاحظة: هذه فاتورة مبدئية (عرض سعر) مُسعّرة بـ ${CurrencyCodes.labelAr(currency)} وتُسوّى بسعر الصرف يوم السداد، ولم يُخصم من المخزون بعد."
                } else {
                    "ملاحظة: هذه فاتورة مبدئية (عرض سعر) للعلم والتسعير فقط ولم يُخصم من المخزون بعد. يرجى التحويل لتأكيد الطلب وإصدار الفاتورة النهائية."
                }
                val noteLayout = buildLayout(noteText, notePaint, contentW - 22f)
                val boxH = noteLayout.height + 14f
                fillPaint.color = softActive
                canvas.drawRoundRect(RectF(margin, y, pageW - margin, y + boxH), 8f, 8f, fillPaint)
                strokePaint.color = activeColor
                strokePaint.strokeWidth = 1.1f
                canvas.drawRoundRect(RectF(margin, y, pageW - margin, y + boxH), 8f, 8f, strokePaint)
                drawStatic(canvas, noteLayout, margin + 11f, y + 7f)
                y += boxH + 10f
            } else if (isCredit) {
                val notePaint = makeTextPaint(8.8f, inkColor, bold = false)
                val noteText = "تنبيه الآجل: قيمة هذه الفاتورة مسجلة كدين آجل بـ ${CurrencyCodes.labelAr(currency)}، وتُسوّى بسعر الصرف يوم السداد."
                val noteLayout = buildLayout(noteText, notePaint, contentW - 22f)
                val boxH = noteLayout.height + 14f
                fillPaint.color = AndroidColor.rgb(255, 244, 224)
                canvas.drawRoundRect(RectF(margin, y, pageW - margin, y + boxH), 8f, 8f, fillPaint)
                strokePaint.color = AndroidColor.rgb(200, 123, 18)
                strokePaint.strokeWidth = 1.1f
                canvas.drawRoundRect(RectF(margin, y, pageW - margin, y + boxH), 8f, 8f, strokePaint)
                drawStatic(canvas, noteLayout, margin + 11f, y + 7f)
                y += boxH + 10f
            }

            // Metadata box
            val metaPad = 11f
            val halfW = (contentW - metaPad * 3f) / 2f
            val metaPaint = makeTextPaint(9.2f, inkColor)
            val rightMeta = buildString {
                append("رقم الفاتورة: ${inv.invoiceNo}\n")
                append("اسم العميل: ${inv.customerName}")
                if (!isProforma && inv.bankakRef.isNotBlank()) append("\nرقم عملية بنكك: ${inv.bankakRef}")
            }
            val leftMeta = buildString {
                append("التاريخ: ${inv.date}\n")
                if (isProforma) append("عملة العرض: ${CurrencyCodes.labelAr(currency)}")
                else append("طريقة الدفع: ${inv.paymentStatus}")
            }
            val rightMetaLayout = buildLayout(rightMeta, metaPaint, halfW)
            val leftMetaLayout = buildLayout(leftMeta, metaPaint, halfW)
            val metaH = maxOf(rightMetaLayout.height, leftMetaLayout.height) + metaPad * 2f
            val metaRect = RectF(margin, y, pageW - margin, y + metaH)
            fillPaint.color = metaBg
            canvas.drawRoundRect(metaRect, 8f, 8f, fillPaint)
            strokePaint.color = borderColor
            strokePaint.strokeWidth = 0.9f
            canvas.drawRoundRect(metaRect, 8f, 8f, strokePaint)
            drawStatic(canvas, rightMetaLayout, margin + halfW + metaPad * 2f, y + metaPad)
            drawStatic(canvas, leftMetaLayout, margin + metaPad, y + metaPad)
            y += metaH + 14f

            // Helper to start continuation page when space runs out
            fun startNewPage() {
                pdfDocument.finishPage(page)
                pageNum++
                page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                canvas.drawColor(AndroidColor.WHITE)
                fillPaint.color = activeColor
                canvas.drawRect(0f, 0f, pageW.toFloat(), 5f, fillPaint)
                y = margin
            }

            // Table
            y = drawTableHeader(canvas, y)
            val cellPaint = makeTextPaint(8.8f, inkColor)
            val cellBoldPaint = makeTextPaint(8.8f, inkColor, bold = true)
            inv.lines.forEachIndexed { idx, line ->
                val uAmt = inv.lineDisplayAmount(line, effectiveUsdRate, effectiveEgpRate)
                val unitText = fmtCurrency(uAmt, currency)
                val totText = fmtCurrency(uAmt * line.qty, currency)
                val idxL = buildLayout("${idx + 1}", cellPaint, colWIndex - 4f, Layout.Alignment.ALIGN_CENTER, rtl = false)
                val codeL = buildLayout(line.code, cellPaint, colWCode - 6f, Layout.Alignment.ALIGN_CENTER, rtl = false)
                val nameL = buildLayout(line.name, cellBoldPaint, colWName - 10f, Layout.Alignment.ALIGN_NORMAL)
                val qtyL = buildLayout("${line.qty}", cellBoldPaint, colWQty - 4f, Layout.Alignment.ALIGN_CENTER, rtl = false)
                val unitL = buildLayout(unitText, cellPaint, colWUnit - 6f, Layout.Alignment.ALIGN_CENTER, rtl = false)
                val totL = buildLayout(totText, cellBoldPaint, colWTotal - 6f, Layout.Alignment.ALIGN_CENTER, rtl = false)
                val rowH = maxOf(22f, nameL.height + 10f, codeL.height + 10f)

                if (y + rowH > pageH - margin - 52f) {
                    startNewPage()
                    y = drawTableHeader(canvas, y)
                }

                fillPaint.color = if (idx % 2 == 1) altRowBg else AndroidColor.WHITE
                canvas.drawRect(margin, y, pageW - margin, y + rowH, fillPaint)
                strokePaint.color = borderColor
                strokePaint.strokeWidth = 0.7f
                canvas.drawRect(margin, y, pageW - margin, y + rowH, strokePaint)
                listOf(colRightTotal, colLeftQty, colLeftName, colLeftCode, colLeftIndex).forEach { vx ->
                    canvas.drawLine(vx, y, vx, y + rowH, strokePaint)
                }

                drawStatic(canvas, idxL, colLeftIndex + 2f, y + (rowH - idxL.height) / 2f)
                drawStatic(canvas, codeL, colLeftCode + 3f, y + (rowH - codeL.height) / 2f)
                drawStatic(canvas, nameL, colLeftName + 5f, y + (rowH - nameL.height) / 2f)
                drawStatic(canvas, qtyL, colLeftQty + 2f, y + (rowH - qtyL.height) / 2f)
                drawStatic(canvas, unitL, colLeftUnit + 3f, y + (rowH - unitL.height) / 2f)
                drawStatic(canvas, totL, colLeftTotal + 3f, y + (rowH - totL.height) / 2f)
                y += rowH
            }

            y += 14f

            // Totals Table (left aligned in RTL)
            val totalsW = 290f
            val valColW = 112f
            val lblColW = totalsW - valColW
            val tX = margin
            val totRows = mutableListOf<Triple<String, String, Boolean>>()
            if (isForeign) {
                val subF = inv.effectiveSubtotalForeign(effectiveUsdRate, effectiveEgpRate)
                val discF = inv.effectiveDiscountForeign(effectiveUsdRate, effectiveEgpRate)
                val netF = inv.effectiveNetTotalForeign(effectiveUsdRate, effectiveEgpRate)
                totRows += Triple("الإجمالي قبل الخصم ($currencyLabel)", fmtCurrency(subF, currency), false)
                totRows += Triple("الخصم ($currencyLabel)", fmtCurrency(discF, currency), false)
                totRows += Triple(if (isProforma) "الإجمالي التقديري الصافي ($currencyLabel)" else "الصافي النهائي ($currencyLabel)", fmtCurrency(netF, currency), true)
                val remF = inv.effectiveRemainingForeign(effectiveUsdRate, effectiveEgpRate)
                if (!isProforma && isCredit && remF > 0.01) {
                    val paidF = (netF - remF).coerceAtLeast(0.0)
                    totRows += Triple("المدفوع مقدماً ($currencyLabel)", fmtCurrency(paidF, currency), false)
                    totRows += Triple("المتبقي دين آجل ($currencyLabel)", fmtCurrency(remF, currency), false)
                }
            } else {
                totRows += Triple("الإجمالي قبل الخصم (ج.س)", "${fmtNum(inv.effectiveSubtotalUsd * effectiveUsdRate)} ج.س", false)
                totRows += Triple("الخصم (ج.س)", "${fmtNum(inv.effectiveDiscountUsd * effectiveUsdRate)} ج.س", false)
                totRows += Triple(if (isProforma) "الإجمالي التقديري الصافي (ج.س)" else "الصافي النهائي (ج.س)", "${fmtNum(inv.liveTotalSdg(effectiveUsdRate, effectiveEgpRate))} ج.س", true)
            }
            val estTotalsH = totRows.size * 26f
            if (y + estTotalsH > pageH - margin - 60f) startNewPage()

            totRows.forEach { (label, value, isNet) ->
                val rh = if (isNet) 28f else 23f
                fillPaint.color = if (isNet) softActive else AndroidColor.WHITE
                canvas.drawRect(tX, y, tX + totalsW, y + rh, fillPaint)
                strokePaint.color = if (isNet) activeColor else borderColor
                strokePaint.strokeWidth = if (isNet) 1.5f else 0.8f
                canvas.drawRect(tX, y, tX + totalsW, y + rh, strokePaint)
                canvas.drawLine(tX + valColW, y, tX + valColW, y + rh, strokePaint)

                val lp = makeTextPaint(if (isNet) 9.8f else 8.8f, if (isNet) activeColor else inkColor, bold = isNet)
                val vp = makeTextPaint(if (isNet) 10.6f else 8.9f, inkColor, bold = isNet)
                val ll = buildLayout(label, lp, lblColW - 10f, Layout.Alignment.ALIGN_NORMAL)
                val vl = buildLayout(value, vp, valColW - 10f, Layout.Alignment.ALIGN_CENTER, rtl = !value.startsWith("$"))
                drawStatic(canvas, ll, tX + valColW + 5f, y + (rh - ll.height) / 2f)
                drawStatic(canvas, vl, tX + 5f, y + (rh - vl.height) / 2f)
                y += rh
            }

            // STRICT RULE: Company Bankak payment box ONLY on PROFORMA invoices, styled with accent color
            val cleanBankakNo = bankakAccountNumber.trim()
            val cleanBankakName = bankakAccountName.trim()
            if (isProforma && (cleanBankakNo.isNotBlank() || cleanBankakName.isNotBlank())) {
                y += 16f
                val bTitleP = makeTextPaint(10f, activeColor, bold = true)
                val bNumP = makeTextPaint(13.5f, activeColor, bold = true)
                val bSubP = makeTextPaint(9.4f, inkColor, bold = true)
                val bHintP = makeTextPaint(8.2f, mutedColor)
                val bTitleL = buildLayout("بيانات السداد عبر بنكك (للتحويل الفوري بالجنيه السوداني)", bTitleP, contentW - 28f)
                val bNumL = if (cleanBankakNo.isNotBlank()) buildLayout(cleanBankakNo, bNumP, 220f, Layout.Alignment.ALIGN_CENTER, rtl = false) else null
                val bHolderL = if (cleanBankakName.isNotBlank()) buildLayout("باسم: $cleanBankakName", bSubP, contentW - 28f) else null
                val bEqL = if (isForeign) buildLayout("المبلغ المعادل للتحويل اليوم: ${fmtNum(inv.liveTotalSdg(effectiveUsdRate, effectiveEgpRate))} ج.س", bSubP, contentW - 28f) else null
                val bHintL = buildLayout("يرجى إرسال إشعار التحويل لتأكيد الطلب وإصدار الفاتورة النهائية.", bHintP, contentW - 28f)

                val boxH = 14f + bTitleL.height +
                    (if (bNumL != null) bNumL.height + 18f else 0f) +
                    (if (bHolderL != null) bHolderL.height + 8f else 0f) +
                    (if (bEqL != null) bEqL.height + 8f else 0f) +
                    bHintL.height + 16f
                if (y + boxH > pageH - margin - 52f) startNewPage()

                val boxRect = RectF(margin, y, pageW - margin, y + boxH)
                fillPaint.color = softActive
                canvas.drawRoundRect(boxRect, 10f, 10f, fillPaint)
                strokePaint.color = activeColor
                strokePaint.strokeWidth = 1.9f
                canvas.drawRoundRect(boxRect, 10f, 10f, strokePaint)

                var by = y + 10f
                drawStatic(canvas, bTitleL, margin + 14f, by)
                by += bTitleL.height + 6f
                if (bNumL != null) {
                    val pillW = 200f
                    val pillH = bNumL.height + 10f
                    val pillX = pageW - margin - 14f - pillW
                    val pillRect = RectF(pillX, by, pillX + pillW, by + pillH)
                    fillPaint.color = AndroidColor.WHITE
                    canvas.drawRoundRect(pillRect, 7f, 7f, fillPaint)
                    strokePaint.color = activeColor
                    strokePaint.strokeWidth = 1.2f
                    canvas.drawRoundRect(pillRect, 7f, 7f, strokePaint)
                    drawStatic(canvas, bNumL, pillX, by + 5f)
                    by += pillH + 7f
                }
                if (bHolderL != null) {
                    drawStatic(canvas, bHolderL, margin + 14f, by)
                    by += bHolderL.height + 6f
                }
                if (bEqL != null) {
                    drawStatic(canvas, bEqL, margin + 14f, by)
                    by += bEqL.height + 6f
                }
                drawStatic(canvas, bHintL, margin + 14f, by)
                y += boxH
            }

            // Signatures & Footer
            y += 22f
            if (y + 56f > pageH - margin) startNewPage()
            val sigPaint = makeTextPaint(8.8f, mutedColor)
            val sigRight = buildLayout("توقيع / ختم الشركة: ___________________", sigPaint, contentW / 2f - 10f, Layout.Alignment.ALIGN_NORMAL)
            val sigLeft = buildLayout("توقيع المستلم: ___________________", sigPaint, contentW / 2f - 10f, Layout.Alignment.ALIGN_OPPOSITE)
            drawStatic(canvas, sigRight, margin + contentW / 2f + 10f, y)
            drawStatic(canvas, sigLeft, margin, y)
            y += maxOf(sigRight.height, sigLeft.height) + 18f

            fillPaint.color = activeColor
            canvas.drawRect(margin, y, pageW - margin, y + 1.8f, fillPaint)
            y += 8f
            val footerPaint = makeTextPaint(9f, mutedColor, bold = true)
            val footerLayout = buildLayout("شكراً لتعاملكم معنا — $safeCompanyName", footerPaint, contentW, Layout.Alignment.ALIGN_CENTER)
            drawStatic(canvas, footerLayout, margin, y)

            pdfDocument.finishPage(page)

            val cacheFolder = File(context.cacheDir, "shared_invoices").apply { mkdirs() }
            cacheFolder.listFiles()?.sortedByDescending { it.lastModified() }?.drop(9)?.forEach {
                runCatching { it.delete() }
            }
            val safeCompanyFile = resolveCompanyFileSlug(safeCompanyName)
            val safeInvFile = inv.invoiceNo.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
            val pdfFile = File(cacheFolder, "${safeCompanyFile}_${safeInvFile}.pdf")
            FileOutputStream(pdfFile).use { fos -> pdfDocument.writeTo(fos) }
            return pdfFile
        } finally {
            pdfDocument.close()
            if (logoBitmap != null && logoBitmap !== rawLogo) {
                runCatching { logoBitmap.recycle() }
            }
        }
    }

    fun shareInvoiceText(
        context: Context,
        inv: Invoice,
        companyName: String = "",
        liveRate: Double = inv.exchangeRateSnapshot,
        egpRate: Double = DEFAULT_EGP_RATE
    ) {
        val text = WhatsAppHelper.buildInvoiceMessage(
            inv = inv,
            companyName = companyName,
            liveRate = liveRate,
            egpRate = egpRate
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${companyName.trim().ifBlank { "فاتورة" }} — ${InvoiceTypes.labelAr(inv.invoiceType)} (${inv.invoiceNo})")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الفاتورة"))
    }

    private fun parseColorSafe(hex: String, fallbackHex: String): Int =
        runCatching { AndroidColor.parseColor(normalizeHexColor(hex, fallbackHex)) }
            .getOrElse { AndroidColor.parseColor(fallbackHex) }

    private fun mixColorWithWhiteInt(color: Int, whiteRatio: Float): Int {
        val r = (AndroidColor.red(color) * (1f - whiteRatio) + 255f * whiteRatio).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(color) * (1f - whiteRatio) + 255f * whiteRatio).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(color) * (1f - whiteRatio) + 255f * whiteRatio).toInt().coerceIn(0, 255)
        return AndroidColor.rgb(r, g, b)
    }

    private fun mixHexWithWhite(hex: String, whiteRatio: Float): String = runCatching {
        val c = AndroidColor.parseColor(hex)
        val r = (AndroidColor.red(c) * (1f - whiteRatio) + 255f * whiteRatio).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(c) * (1f - whiteRatio) + 255f * whiteRatio).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(c) * (1f - whiteRatio) + 255f * whiteRatio).toInt().coerceIn(0, 255)
        String.format(Locale.US, "#%02X%02X%02X", r, g, b)
    }.getOrDefault("#EEF3F8")

    private fun escapeHtml(text: String): String = TextUtils.htmlEncode(text)
}
