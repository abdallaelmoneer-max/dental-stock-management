package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.A2DentalTheme
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.AppIconOption
import com.example.ui.theme.BrandDefaults
import com.example.ui.theme.CompanyLogoCodec
import com.example.ui.theme.LocalA2Colors
import com.example.ui.theme.bestReadableForegroundArgb
import com.example.ui.theme.ensureContrastAgainstArgb
import com.example.ui.theme.extractBrandColorsFromBitmap
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch

/**
 * Crisp Compose preview of the adaptive DMS launcher icon matching any AppIconOption gradient.
 * Mirrors res/drawable/ic_dms_icon_foreground.xml so the preview matches the actual home-screen icon.
 */
@Composable
fun AdaptiveAppIconPreview(
    gradientStart: Color,
    gradientEnd: Color,
    accentColor: Color,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(size * 0.28f),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(gradientStart, gradientEnd),
                    start = Offset.Zero,
                    end = Offset(this.size.width, this.size.height)
                )
            )
            val s = this.size.width / 108f
            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = 30f,
                    center = Offset(54f, 54f)
                )
                val toothPath = Path().apply {
                    moveTo(54f, 35f)
                    cubicTo(59.8f, 31.2f, 68.5f, 31.8f, 72.2f, 37.5f)
                    cubicTo(75.2f, 42.2f, 74.1f, 48.6f, 71.9f, 55.2f)
                    cubicTo(70.3f, 59.9f, 68.9f, 66.2f, 67.3f, 72.1f)
                    cubicTo(66.5f, 75.1f, 63.4f, 76.3f, 61.1f, 74.8f)
                    cubicTo(59.4f, 73.7f, 58.6f, 71.4f, 58.0f, 68.6f)
                    cubicTo(57.2f, 64.8f, 56.3f, 61.0f, 54.0f, 61.0f)
                    cubicTo(51.7f, 61.0f, 50.8f, 64.8f, 50.0f, 68.6f)
                    cubicTo(49.4f, 71.4f, 48.6f, 73.7f, 46.9f, 74.8f)
                    cubicTo(44.6f, 76.3f, 41.5f, 75.1f, 40.7f, 72.1f)
                    cubicTo(39.1f, 66.2f, 37.7f, 59.9f, 36.1f, 55.2f)
                    cubicTo(33.9f, 48.6f, 32.8f, 42.2f, 35.8f, 37.5f)
                    cubicTo(39.5f, 31.8f, 48.2f, 31.2f, 54f, 35f)
                    close()
                }
                drawPath(toothPath, color = Color.White)

                val sparklePath = Path().apply {
                    moveTo(73.5f, 27.5f)
                    lineTo(75.2f, 32.3f)
                    lineTo(80.0f, 34.0f)
                    lineTo(75.2f, 35.7f)
                    lineTo(73.5f, 40.5f)
                    lineTo(71.8f, 35.7f)
                    lineTo(67.0f, 34.0f)
                    lineTo(71.8f, 32.3f)
                    close()
                }
                drawPath(sparklePath, color = accentColor)
                drawCircle(color = accentColor, radius = 2.6f, center = Offset(34f, 30f))
            }
        }
    }
}

/**
 * 2-row adaptive launcher icon picker grid matching the 8 manifest activity-aliases.
 */
@Composable
fun AdaptiveLauncherIconGrid(
    selectedIconId: String,
    enabled: Boolean = true,
    onSelectOption: (AppIconOption) -> Unit
) {
    val isDark = LocalA2Colors.current.isDark
    val surfaceBgArgb = MaterialTheme.colorScheme.surfaceContainerLow.toArgb()
    val rows = remember { AppIconManager.options.chunked(4) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        rows.forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { option ->
                    val isSelected = option.id == selectedIconId
                    val startColor = remember(option.gradientStartHex) {
                        parseHexColor(option.gradientStartHex, Color(0xFF1E7AB0))
                    }
                    val endColor = remember(option.gradientEndHex) {
                        parseHexColor(option.gradientEndHex, Color(0xFF0A324D))
                    }
                    val accentColor = remember(option.accentHex) {
                        parseHexColor(option.accentHex, Color(0xFFB98F3B))
                    }
                    val primaryColor = remember(option.primaryHex) {
                        parseHexColor(option.primaryHex, Color(0xFF155B87))
                    }
                    val readableLabelColor = remember(option.primaryHex, isDark, surfaceBgArgb) {
                        Color(
                            ensureContrastAgainstArgb(
                                colorArgb = primaryColor.toArgb(),
                                backgroundArgb = surfaceBgArgb,
                                minContrast = 4.6,
                                darken = !isDark,
                                maxSaturation = if (isDark) 0.65f else 0.80f
                            )
                        )
                    }
                    val checkTint = remember(option.accentHex) {
                        Color(bestReadableForegroundArgb(accentColor.toArgb()))
                    }
                    val cardBorderColor by animateColorAsState(
                        targetValue = if (isSelected) readableLabelColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        animationSpec = tween(220),
                        label = "icon_border"
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            readableLabelColor.copy(alpha = if (isDark) 0.16f else 0.10f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, cardBorderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = enabled) { onSelectOption(option) }
                            .testTag("launcher_icon_option_${option.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                AdaptiveAppIconPreview(
                                    gradientStart = startColor,
                                    gradientEnd = endColor,
                                    accentColor = accentColor,
                                    size = 46.dp
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accentColor,
                                        border = BorderStroke(1.5.dp, Color.White),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.TopEnd)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "مختار",
                                                tint = checkTint,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = option.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) readableLabelColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable logo upload + automatic color extraction + adaptive launcher icon selector.
 * Uses the zero-permission Android Photo Picker (ActivityResultContracts.PickVisualMedia).
 */
@Composable
fun CompanyBrandingEditor(
    companyName: String,
    logoDataUrl: String,
    primaryColorHex: String,
    accentColorHex: String,
    selectedIconId: String = AppIconManager.nearestIconForPrimaryHex(primaryColorHex).id,
    enabled: Boolean = true,
    onLogoChanged: (newDataUrl: String, extractedPrimaryHex: String?, extractedAccentHex: String?) -> Unit,
    onPaletteChanged: (primaryHex: String, accentHex: String, iconId: String?) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val a2 = LocalA2Colors.current
    var isProcessingLogo by remember { mutableStateOf(false) }

    val resolvedPrimaryHex = normalizeHexColor(primaryColorHex, BrandDefaults.PRIMARY_HEX)
    val resolvedAccentHex = normalizeHexColor(accentColorHex, BrandDefaults.ACCENT_HEX)
    val animPrimary by animateColorAsState(
        targetValue = a2.brandPrimary,
        animationSpec = tween(280),
        label = "brand_primary_anim"
    )
    val animDeep by animateColorAsState(
        targetValue = a2.brandDeep,
        animationSpec = tween(280),
        label = "brand_deep_anim"
    )
    val animDark by animateColorAsState(
        targetValue = a2.brandDark,
        animationSpec = tween(280),
        label = "brand_dark_anim"
    )
    val animAccentBright by animateColorAsState(
        targetValue = a2.brandAccentBright,
        animationSpec = tween(280),
        label = "brand_accent_bright_anim"
    )
    val activeIconOption = remember(selectedIconId, resolvedPrimaryHex) {
        AppIconManager.options.firstOrNull { it.id == selectedIconId }
            ?: AppIconManager.nearestIconForPrimaryHex(resolvedPrimaryHex)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingLogo = true
            val result = CompanyLogoCodec.processPickedImageUri(context, uri)
            isProcessingLogo = false
            result.onSuccess { processed ->
                onLogoChanged(processed.dataUrl, processed.primaryHex, processed.accentHex)
            }.onFailure { err ->
                onError(err.message ?: "تعذر معالجة الشعار المختار")
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live side-by-side preview: Header + Adaptive Home Screen Icon
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, animAccentBright.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(animDeep, animDark, animPrimary)
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompanyLogoBadge(
                        logoDataUrl = logoDataUrl,
                        companyName = companyName,
                        width = 58.dp,
                        height = 40.dp,
                        borderColor = animAccentBright
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = companyName.trim().ifBlank { "اسم شركتك لمستلزمات الأسنان" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "معاينة داخل التطبيق وخارجه",
                            style = MaterialTheme.typography.labelSmall,
                            color = animAccentBright
                        )
                    }
                    AnimatedContent(
                        targetState = activeIconOption.id,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.85f))
                        },
                        label = "launcher_preview_switch"
                    ) { iconId ->
                        val opt = AppIconManager.options.firstOrNull { it.id == iconId } ?: activeIconOption
                        AdaptiveAppIconPreview(
                            gradientStart = parseHexColor(opt.gradientStartHex, animPrimary),
                            gradientEnd = parseHexColor(opt.gradientEndHex, animDeep),
                            accentColor = parseHexColor(opt.accentHex, animAccentBright),
                            size = 42.dp
                        )
                    }
                }
            }
        }

        // Upload / Auto / Remove Logo Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = enabled && !isProcessingLogo,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("upload_company_logo_button")
            ) {
                if (isProcessingLogo) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("جاري التحليل...")
                } else {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "رفع شعار الشركة",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (logoDataUrl.isNotBlank()) "تغيير الشعار" else "رفع شعار الشركة",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (logoDataUrl.isNotBlank()) {
                TextButton(
                    onClick = {
                        val bmp = CompanyLogoCodec.decodeDataUrl(logoDataUrl)
                        if (bmp != null) {
                            val extracted = extractBrandColorsFromBitmap(bmp)
                            val matchedIcon = AppIconManager.nearestIconForPrimaryHex(extracted.primaryHex)
                            onPaletteChanged(extracted.primaryHex, extracted.accentHex, matchedIcon.id)
                        }
                    },
                    enabled = enabled && !isProcessingLogo,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reextract_logo_colors_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "استخراج الألوان من الشعار",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("تلقائي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                LiveIconButton(
                    onClick = { onLogoChanged("", null, null) },
                    enabled = enabled && !isProcessingLogo,
                    modifier = Modifier.testTag("remove_company_logo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "إزالة الشعار",
                        tint = LocalA2Colors.current.outOfStockFg,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Extracted / Selected color indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = "أيقونة التطبيق والألوان",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "أيقونة التطبيق التكيفية وألوان الهوية:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(a2.brandAccent)
                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        }

        // Adaptive Launcher Icon 4x2 Grid
        AdaptiveLauncherIconGrid(
            selectedIconId = activeIconOption.id,
            enabled = enabled,
            onSelectOption = { opt ->
                onPaletteChanged(opt.primaryHex, opt.accentHex, opt.id)
            }
        )

        Text(
            text = "يظهر شعارك واسم شركتك بدقة داخل التطبيق وعلى فواتير PDF وفي قائمة التطبيقات الأخيرة، بينما تتكيّف أيقونة الشاشة الرئيسية تلقائياً مع أقرب لون متاح (يتطلب تغيير الصورة/الاسم الأساسي على الشاشة الرئيسية بناء نسخة مخصصة).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyBrandingSheet(
    currentName: String,
    currentLogoDataUrl: String,
    currentPrimaryHex: String,
    currentAccentHex: String,
    currentBankakAccountNumber: String = "",
    currentBankakAccountName: String = "",
    showBackButton: Boolean = false,
    onSave: (
        newName: String,
        logoDataUrl: String,
        primaryColorHex: String,
        accentColorHex: String,
        bankakAccountNumber: String,
        bankakAccountName: String,
        onComplete: (Boolean) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val parentIsDark = LocalA2Colors.current.isDark
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(currentName) { mutableStateOf(currentName) }
    var logoDataUrl by remember(currentLogoDataUrl) { mutableStateOf(currentLogoDataUrl) }
    var primaryHex by remember(currentPrimaryHex) {
        mutableStateOf(normalizeHexColor(currentPrimaryHex, BrandDefaults.PRIMARY_HEX))
    }
    var accentHex by remember(currentAccentHex) {
        mutableStateOf(normalizeHexColor(currentAccentHex, BrandDefaults.ACCENT_HEX))
    }
    var bankakAccountNumber by remember(currentBankakAccountNumber) {
        mutableStateOf(currentBankakAccountNumber)
    }
    var bankakAccountName by remember(currentBankakAccountName) {
        mutableStateOf(currentBankakAccountName)
    }
    var selectedIconId by remember(currentPrimaryHex) {
        mutableStateOf(AppIconManager.nearestIconForPrimaryHex(currentPrimaryHex).id)
    }
    var shortcutFeedback by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        A2DentalTheme(
            darkTheme = parentIsDark,
            primaryColorHex = primaryHex,
            accentColorHex = accentHex
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showBackButton) {
                        LiveIconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            modifier = Modifier.testTag("branding_back_to_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع للإعدادات"
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "هوية الشركة",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "هوية الشركة والشعار والأيقونة",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "ألوان متناسقة ومقروءة تُطبّق على التطبيق و PDF وقائمة التطبيقات الأخيرة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("اسم الشركة أو الفرع") },
                    placeholder = { Text("مثال: شركة النيل لمستلزمات الأسنان") },
                    singleLine = true,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("branding_company_name_input")
                )

                CompanyBrandingEditor(
                    companyName = name,
                    logoDataUrl = logoDataUrl,
                    primaryColorHex = primaryHex,
                    accentColorHex = accentHex,
                    selectedIconId = selectedIconId,
                    enabled = !isSaving,
                    onLogoChanged = { newUrl, extPrimary, extAccent ->
                        logoDataUrl = newUrl
                        errorMsg = null
                        if (extPrimary != null) {
                            primaryHex = extPrimary
                            selectedIconId = AppIconManager.nearestIconForPrimaryHex(extPrimary).id
                        }
                        if (extAccent != null) accentHex = extAccent
                    },
                    onPaletteChanged = { newPrimary, newAccent, iconId ->
                        primaryHex = newPrimary
                        accentHex = newAccent
                        selectedIconId = iconId ?: AppIconManager.nearestIconForPrimaryHex(newPrimary).id
                        errorMsg = null
                    },
                    onError = { errorMsg = it }
                )

                // Company Bankak account info (shown strictly on Proforma / preliminary PDFs)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = "حساب بنكك للشركة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "بيانات حساب بنكك للشركة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "تُطبع أسفل الفاتورة المبدئية فقط وتُخفى تلقائياً عند تحويلها لفاتورة نهائية.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedTextField(
                            value = bankakAccountNumber,
                            onValueChange = { bankakAccountNumber = it.take(60) },
                            label = { Text("رقم حساب بنكك") },
                            placeholder = { Text("مثال: 1234567") },
                            singleLine = true,
                            enabled = !isSaving,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("branding_bankak_account_number")
                        )
                        OutlinedTextField(
                            value = bankakAccountName,
                            onValueChange = { bankakAccountName = it.take(120) },
                            label = { Text("باسم منو؟ (اسم صاحب الحساب)") },
                            placeholder = { Text("مثال: شركة النيل لمستلزمات الأسنان") },
                            singleLine = true,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("branding_bankak_account_name")
                        )
                    }
                }

                // Restored custom Home-Screen Shortcut feature using the company's uploaded logo & name
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "اختصار خاص بشركتك على الشاشة الرئيسية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "تبقى أيقونة التطبيق الأساسية بشعار DentStock، ويمكنك إضافة اختصار باسم وشعار شركتك المخصّص للوصول السريع.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                shortcutFeedback = runCatching {
                                    AppIconManager.pinCompanyHomeShortcut(
                                        context = context,
                                        companyName = name.trim().ifBlank { currentName },
                                        logoDataUrl = logoDataUrl,
                                        primaryHex = primaryHex,
                                        accentHex = accentHex
                                    )
                                }.getOrDefault("تعذر إضافة اختصار الشاشة الرئيسية على هذا الجهاز حالياً.")
                            },
                            enabled = !isSaving,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("add_company_home_shortcut_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddToHomeScreen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "إضافة اختصار للشاشة الرئيسية",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!shortcutFeedback.isNullOrBlank()) {
                            Text(
                                text = shortcutFeedback.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    val a2 = LocalA2Colors.current
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = a2.outOfStockBg,
                        border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = a2.outOfStockFg,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("إلغاء")
                    }
                    Button(
                        onClick = {
                            if (name.trim().length < 2) {
                                errorMsg = "أدخل اسم الشركة (حرفين على الأقل)"
                                return@Button
                            }
                            isSaving = true
                            onSave(
                                name.trim(),
                                logoDataUrl,
                                primaryHex,
                                accentHex,
                                bankakAccountNumber.trim(),
                                bankakAccountName.trim()
                            ) { ok ->
                                isSaving = false
                                if (ok) {
                                    onDismiss()
                                }
                            }
                        },
                        enabled = !isSaving && name.trim().length >= 2,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("save_branding_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جاري الحفظ...")
                        } else {
                            Text("حفظ الهوية وحساب بنكك", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
