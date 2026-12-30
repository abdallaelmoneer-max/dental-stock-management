package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AdaptiveAppIconPreview
import com.example.ui.components.AdaptiveLauncherIconGrid
import com.example.ui.components.CompanyLogoBadge
import com.example.ui.components.ExpressiveAuroraBackground
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.LiveIconButton
import com.example.ui.components.expressiveCardBorder
import com.example.ui.components.expressiveCardColor
import com.example.ui.theme.A2DentalTheme
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.BrandDefaults
import com.example.ui.theme.CompanyLogoCodec
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors
import com.example.ui.theme.extractBrandColorsFromBitmap
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import java.util.Locale

private val SampleCompanyNames = listOf(
    "شركة النيل لمستلزمات الأسنان",
    "دار الشفاء لطب الأسنان",
    "الخليج للمواد الطبية"
)

@Composable
fun CompanyOnboardingScreen(
    userEmail: String,
    userDisplayName: String,
    hasLocalDataToMigrate: Boolean,
    localProductCount: Int,
    localInvoiceCount: Int,
    canGoBack: Boolean,
    isSubmitting: Boolean,
    progressMessage: String,
    errorMessage: String?,
    existingCompanyName: String = "",
    canCreateNewCompany: Boolean = true,
    onContactUpgradeWhatsApp: (() -> Unit)? = null,
    onCreateCompany: (
        companyName: String,
        uploadLocalData: Boolean,
        logoDataUrl: String,
        primaryColorHex: String,
        accentColorHex: String,
        bankakAccountNumber: String,
        bankakAccountName: String
    ) -> Unit,
    onJoinCompany: (inviteCode: String) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf("CREATE") } // "CREATE" or "JOIN"
    var step by remember { mutableIntStateOf(0) } // 0: Name, 1: Logo, 2: Colors & Icon
    var companyName by remember { mutableStateOf("") }
    var logoDataUrl by remember { mutableStateOf("") }
    var primaryColorHex by remember { mutableStateOf(BrandDefaults.PRIMARY_HEX) }
    var accentColorHex by remember { mutableStateOf(BrandDefaults.ACCENT_HEX) }
    var bankakAccountNumber by remember { mutableStateOf("") }
    var bankakAccountName by remember { mutableStateOf("") }
    var selectedIconId by remember { mutableStateOf(AppIconManager.defaultOption.id) }
    var logoError by remember { mutableStateOf<String?>(null) }
    var isProcessingLogo by remember { mutableStateOf(false) }
    var uploadLocal by remember(hasLocalDataToMigrate) { mutableStateOf(hasLocalDataToMigrate) }
    var inviteCode by remember { mutableStateOf("") }
    var hasExtractedFromLogo by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingLogo = true
            logoError = null
            val result = CompanyLogoCodec.processPickedImageUri(context, uri)
            isProcessingLogo = false
            result.onSuccess { processed ->
                logoDataUrl = processed.dataUrl
                primaryColorHex = processed.primaryHex
                accentColorHex = processed.accentHex
                selectedIconId = AppIconManager.nearestIconForPrimaryHex(processed.primaryHex).id
                hasExtractedFromLogo = true
            }.onFailure { err ->
                logoError = err.message ?: "تعذر معالجة الشعار المختار"
            }
        }
    }

    val resolvedPrimary = normalizeHexColor(primaryColorHex, BrandDefaults.PRIMARY_HEX)
    val resolvedAccent = normalizeHexColor(accentColorHex, BrandDefaults.ACCENT_HEX)

    // Entire screen smoothly re-themes live as the user uploads a logo or taps a palette!
    A2DentalTheme(
        primaryColorHex = if (mode == "CREATE") resolvedPrimary else null,
        accentColorHex = if (mode == "CREATE") resolvedAccent else null
    ) {
        val a2 = LocalA2Colors.current
        val animPrimary by animateColorAsState(
            targetValue = MaterialTheme.colorScheme.primary,
            animationSpec = tween(320),
            label = "wiz_primary"
        )
        val animOnPrimary by animateColorAsState(
            targetValue = MaterialTheme.colorScheme.onPrimary,
            animationSpec = tween(320),
            label = "wiz_on_primary"
        )
        val animAccent by animateColorAsState(
            targetValue = a2.brandAccent,
            animationSpec = tween(320),
            label = "wiz_accent"
        )
        val animDeep by animateColorAsState(
            targetValue = a2.brandDeep,
            animationSpec = tween(320),
            label = "wiz_deep"
        )
        val animDark by animateColorAsState(
            targetValue = a2.brandDark,
            animationSpec = tween(320),
            label = "wiz_dark"
        )
        val animHeaderPrimary by animateColorAsState(
            targetValue = a2.brandPrimary,
            animationSpec = tween(320),
            label = "wiz_header_primary"
        )
        val animAccentBright by animateColorAsState(
            targetValue = a2.brandAccentBright,
            animationSpec = tween(320),
            label = "wiz_accent_bright"
        )
        val activeIconOption = remember(selectedIconId) {
            AppIconManager.options.firstOrNull { it.id == selectedIconId } ?: AppIconManager.defaultOption
        }
        val displayError = logoError ?: errorMessage

        val pulseTransition = rememberInfiniteTransition(label = "upload_pulse")
        val pulseScale by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.045f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )

        ExpressiveAuroraBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top action bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (mode == "CREATE" && step > 0) {
                            LiveIconButton(
                                onClick = { if (!isSubmitting) step-- },
                                modifier = Modifier.testTag("onboarding_step_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "الخطوة السابقة"
                                )
                            }
                        } else if (canGoBack) {
                            TextButton(
                                onClick = onBack,
                                enabled = !isSubmitting,
                                modifier = Modifier.testTag("onboarding_skip_to_existing")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "العودة للشركة الحالية",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (existingCompanyName.isNotBlank()) "فتح $existingCompanyName" else "دخول لشركتي",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, animAccent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "DentStock",
                                    fontFamily = JakartaFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = onSignOut,
                            enabled = !isSubmitting,
                            modifier = Modifier.testTag("onboarding_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "تسجيل الخروج",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("خروج")
                        }
                    }

                    // Greeting Header with User Email Pill
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val firstName = userDisplayName.trim().substringBefore(" ")
                        Text(
                            text = if (firstName.isNotBlank()) "أهلاً بك يا $firstName 👋" else "أهلاً بك في DentStock 👋",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        if (userEmail.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = userEmail,
                                    fontFamily = JakartaFontFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Create / Join Mode Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiveFilterChip(
                            selected = mode == "CREATE",
                            onClick = { if (!isSubmitting) mode = "CREATE" },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (canCreateNewCompany) Icons.Default.AddBusiness else Icons.Default.Lock,
                                    contentDescription = "إنشاء شركة بالإيميل",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (canGoBack) "شركة / فرع جديد" else "إنشاء شركة (بالإيميل)",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_mode_create")
                        )
                        LiveFilterChip(
                            selected = mode == "JOIN",
                            onClick = { if (!isSubmitting) mode = "JOIN" },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.GroupAdd,
                                    contentDescription = "انضمام كفرد بكود",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "انضمام كفرد بكود",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_mode_join")
                        )
                    }

                    if (mode == "CREATE" && !canCreateNewCompany) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = expressiveCardColor(),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.2.dp, animAccent.copy(alpha = 0.45f)),
                            shadowElevation = if (a2.isDark) 0.dp else 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = a2.proformaBg,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "مقفل على الباقة التجريبية",
                                            tint = a2.proformaFg,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "شركة واحدة لكل بريد إلكتروني",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "لقد قمت بالفعل بإنشاء شركة بهذا البريد الإلكتروني. خلال الفترة التجريبية يُسمح بإنشاء شركة واحدة فقط لكل إيميل، وبعد تفعيل باقة الاشتراك المدفوعة يُفتح لك خيار إضافة أكثر من فرع أو شركة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (onContactUpgradeWhatsApp != null) {
                                    Button(
                                        onClick = onContactUpgradeWhatsApp,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF1B8A5A),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("onboarding_upgrade_whatsapp_button")
                                    ) {
                                        Text("تواصل عبر واتساب لتفعيل الباقة", fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { mode = "JOIN" },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("onboarding_switch_to_join_button")
                                ) {
                                    Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("أو انضم إلى شركة قائمة بكود دعوة", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else if (mode == "CREATE") {
                        // Interactive Step Progress Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("1 • الاسم", "2 • الشعار", "3 • الألوان").forEachIndexed { idx, label ->
                                val isActive = idx == step
                                val isDone = idx < step
                                val pillColor by animateColorAsState(
                                    targetValue = when {
                                        isActive -> animPrimary
                                        isDone -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    animationSpec = tween(250),
                                    label = "step_pill_$idx"
                                )
                                val pillTextColor = when {
                                    isActive -> animOnPrimary
                                    isDone -> MaterialTheme.colorScheme.onSecondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = pillColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !isSubmitting) {
                                            if (idx == 0 || companyName.trim().length >= 2) {
                                                step = idx
                                            }
                                        }
                                        .testTag("onboarding_step_pill_$idx")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isActive || isDone) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = pillTextColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Animated Interactive Card Body
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = expressiveCardColor(),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.2.dp, animAccent.copy(alpha = 0.35f)),
                            shadowElevation = if (a2.isDark) 0.dp else 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AnimatedContent(
                                targetState = step,
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInHorizontally(tween(260)) { it / 4 * dir } + fadeIn(tween(220))) togetherWith
                                        (slideOutHorizontally(tween(200)) { -it / 4 * dir } + fadeOut(tween(160)))
                                },
                                label = "onboarding_wizard_step"
                            ) { currentStep ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    when (currentStep) {
                                        0 -> {
                                            // STEP 1: "What is your company name?"
                                            Box(contentAlignment = Alignment.Center) {
                                                Surface(
                                                    shape = RoundedCornerShape(24.dp),
                                                    color = animPrimary.copy(alpha = 0.1f),
                                                    border = BorderStroke(1.5.dp, animAccent.copy(alpha = 0.45f)),
                                                    modifier = Modifier.size(86.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        CompanyLogoBadge(
                                                            logoDataUrl = logoDataUrl,
                                                            companyName = companyName,
                                                            width = 70.dp,
                                                            height = 50.dp,
                                                            borderColor = animAccent
                                                        )
                                                    }
                                                }
                                            }

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "ما اسم شركتك؟",
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "What is your company name?",
                                                    fontFamily = JakartaFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = animPrimary,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "سيظهر الاسم تلقائياً في الترويسة وعلى كل الفواتير المطبوعة وملفات PDF.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }

                                            OutlinedTextField(
                                                value = companyName,
                                                onValueChange = { companyName = it },
                                                label = { Text("اكتب اسم الشركة أو الفرع") },
                                                placeholder = { Text("مثال: شركة النيل لمستلزمات الأسنان") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(22.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = animPrimary,
                                                    focusedLabelColor = animPrimary
                                                ),
                                                enabled = !isSubmitting,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("company_name_input")
                                            )

                                            // Quick suggestion chips
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                items(SampleCompanyNames) { suggestion ->
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            animPrimary.copy(alpha = 0.25f)
                                                        ),
                                                        modifier = Modifier
                                                            .height(48.dp)
                                                            .clip(CircleShape)
                                                            .clickable { companyName = suggestion }
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier.padding(horizontal = 14.dp)
                                                        ) {
                                                            Text(
                                                                text = suggestion,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = animPrimary,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = { step = 1 },
                                                enabled = companyName.trim().length >= 2,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = animPrimary,
                                                    contentColor = animOnPrimary
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                                    .testTag("onboarding_next_to_logo_button")
                                            ) {
                                                Text("التالي — رفع الشعار", fontWeight = FontWeight.ExtraBold)
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        1 -> {
                                            // STEP 2: "What is your logo?"
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "ما هو شعارك؟",
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "What is your logo? Upload your logo",
                                                    fontFamily = JakartaFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = animPrimary,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "نحلّل شعارك تلقائياً لنستخرج ألوان شركتك ونكيّف التطبيق وأيقونته وفواتيرك.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }

                                            // Interactive pulsing logo upload dropzone
                                            Surface(
                                                shape = RoundedCornerShape(28.dp),
                                                color = animPrimary.copy(alpha = if (logoDataUrl.isBlank()) 0.07f else 0.05f),
                                                border = BorderStroke(
                                                    width = if (logoDataUrl.isBlank()) 2.dp else 2.5.dp,
                                                    color = if (logoDataUrl.isBlank()) animPrimary.copy(alpha = 0.55f) else animAccent
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(164.dp)
                                                    .graphicsLayer {
                                                        val s = if (logoDataUrl.isBlank() && !isProcessingLogo) pulseScale else 1f
                                                        scaleX = s
                                                        scaleY = s
                                                    }
                                                    .clip(RoundedCornerShape(28.dp))
                                                    .clickable(enabled = !isProcessingLogo && !isSubmitting) {
                                                        photoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                    .testTag("upload_company_logo_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                    when {
                                                        isProcessingLogo -> {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                CircularProgressIndicator(color = animPrimary)
                                                                Text(
                                                                    "جاري تحليل الشعار واستخراج الألوان...",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = animPrimary
                                                                )
                                                            }
                                                        }

                                                        logoDataUrl.isNotBlank() -> {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                CompanyLogoBadge(
                                                                    logoDataUrl = logoDataUrl,
                                                                    companyName = companyName,
                                                                    width = 112.dp,
                                                                    height = 76.dp,
                                                                    borderColor = animAccent
                                                                )
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.AutoAwesome,
                                                                        contentDescription = null,
                                                                        tint = animAccent,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                    Text(
                                                                        text = "رائع! اضغط لتغيير الشعار",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = animPrimary
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        else -> {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                                modifier = Modifier.padding(16.dp)
                                                            ) {
                                                                Surface(
                                                                    shape = CircleShape,
                                                                    color = animPrimary,
                                                                    modifier = Modifier.size(56.dp)
                                                                ) {
                                                                    Box(contentAlignment = Alignment.Center) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Upload,
                                                                            contentDescription = "ارفع شعار شركتك",
                                                                            tint = animOnPrimary,
                                                                            modifier = Modifier.size(28.dp)
                                                                        )
                                                                    }
                                                                }
                                                                Text(
                                                                    text = "اضغط لرفع شعار شركتك",
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = animPrimary
                                                                )
                                                                Text(
                                                                    text = "PNG أو JPG — سريع وآمن بدون أذونات تخزين",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Extracted Palette Feedback Banner
                                            AnimatedVisibility(
                                                visible = logoDataUrl.isNotBlank() && hasExtractedFromLogo,
                                                enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.92f)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = animPrimary.copy(alpha = 0.1f),
                                                    border = BorderStroke(1.dp, animAccent.copy(alpha = 0.45f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .clip(CircleShape)
                                                                .background(animPrimary)
                                                                .border(1.5.dp, Color.White, CircleShape)
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .clip(CircleShape)
                                                                .background(animAccent)
                                                                .border(1.5.dp, Color.White, CircleShape)
                                                        )
                                                        Text(
                                                            text = "تم استخراج ألوان شعارك وتطبيقها تلقائياً!",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        LiveIconButton(
                                                            onClick = {
                                                                logoDataUrl = ""
                                                                hasExtractedFromLogo = false
                                                            }
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.DeleteOutline,
                                                                contentDescription = "إزالة الشعار",
                                                                tint = a2.outOfStockFg,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // Live mini Invoice & Header Preview Strip
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = Color.Transparent,
                                                border = BorderStroke(1.dp, animAccentBright.copy(alpha = 0.55f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(
                                                            Brush.linearGradient(
                                                                colors = listOf(animDeep, animDark, animHeaderPrimary)
                                                            )
                                                        )
                                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    CompanyLogoBadge(
                                                        logoDataUrl = logoDataUrl,
                                                        companyName = companyName,
                                                        width = 48.dp,
                                                        height = 34.dp,
                                                        borderColor = animAccentBright
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = companyName.trim().ifBlank { "اسم شركتك" },
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color.White,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.ReceiptLong,
                                                                contentDescription = null,
                                                                tint = animAccentBright,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Text(
                                                                text = "هكذا سيظهر في الترويسة والفاتورة",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = animAccentBright,
                                                                fontSize = 10.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = { step = 2 },
                                                enabled = !isProcessingLogo,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = animPrimary,
                                                    contentColor = animOnPrimary
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                                    .testTag("onboarding_next_to_colors_button")
                                            ) {
                                                Text(
                                                    text = if (logoDataUrl.isNotBlank()) "التالي — الألوان وأيقونة التطبيق" else "تخطي الشعار والمتابعة",
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        else -> {
                                            // STEP 3: Colors & Adaptive Launcher Icon Picker
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                AdaptiveAppIconPreview(
                                                    gradientStart = parseHexColor(activeIconOption.gradientStartHex, animPrimary),
                                                    gradientEnd = parseHexColor(activeIconOption.gradientEndHex, animPrimary),
                                                    accentColor = parseHexColor(activeIconOption.accentHex, animAccent),
                                                    size = 64.dp
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "أيقونة التطبيق والألوان",
                                                        style = MaterialTheme.typography.titleLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "اختر المظهر الذي سيُطبّق داخل التطبيق وعلى أيقونة هاتفك",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            AdaptiveLauncherIconGrid(
                                                selectedIconId = activeIconOption.id,
                                                enabled = !isSubmitting,
                                                onSelectOption = { opt ->
                                                    selectedIconId = opt.id
                                                    primaryColorHex = opt.primaryHex
                                                    accentColorHex = opt.accentHex
                                                }
                                            )

                                            Text(
                                                text = "يظهر شعارك واسم شركتك بدقة داخل التطبيق وعلى فواتير PDF وفي قائمة التطبيقات الأخيرة، بينما تتكيّف أيقونة الشاشة الرئيسية تلقائياً مع أقرب لون متاح (يتطلب تغيير الصورة/الاسم الأساسي على الشاشة الرئيسية بناء نسخة مخصصة).",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            if (logoDataUrl.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val bmp = CompanyLogoCodec.decodeDataUrl(logoDataUrl)
                                                        if (bmp != null) {
                                                            val ext = extractBrandColorsFromBitmap(bmp)
                                                            primaryColorHex = ext.primaryHex
                                                            accentColorHex = ext.accentHex
                                                            selectedIconId = AppIconManager.nearestIconForPrimaryHex(ext.primaryHex).id
                                                        }
                                                    },
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("onboarding_reextract_colors_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AutoAwesome,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "إعادة استخراج وتنسيق الألوان من الشعار",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = animPrimary.copy(alpha = 0.06f),
                                                border = BorderStroke(1.dp, animPrimary.copy(alpha = 0.24f)),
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
                                                            tint = animPrimary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "بيانات حساب بنكك للشركة (اختياري)",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.ExtraBold
                                                            )
                                                            Text(
                                                                text = "تظهر أسفل الفاتورة المبدئية PDF فقط، وتُخفى تلقائياً في الفاتورة النهائية.",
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
                                                        enabled = !isSubmitting,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        shape = RoundedCornerShape(16.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("onboarding_bankak_account_number")
                                                    )
                                                    OutlinedTextField(
                                                        value = bankakAccountName,
                                                        onValueChange = { bankakAccountName = it.take(120) },
                                                        label = { Text("باسم منو؟ (اسم صاحب الحساب)") },
                                                        placeholder = { Text("مثال: شركة النيل لمستلزمات الأسنان") },
                                                        singleLine = true,
                                                        enabled = !isSubmitting,
                                                        shape = RoundedCornerShape(16.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("onboarding_bankak_account_name")
                                                    )
                                                }
                                            }

                                            if (hasLocalDataToMigrate) {
                                                Surface(
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = animPrimary.copy(alpha = 0.08f),
                                                    border = BorderStroke(1.dp, animPrimary.copy(alpha = 0.25f)),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.CloudUpload,
                                                            contentDescription = "رفع البيانات الحالية",
                                                            tint = animPrimary,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = "رفع البيانات الحالية من هذا الجهاز",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = "$localProductCount صنف و $localInvoiceCount فاتورة",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                        Switch(
                                                            checked = uploadLocal,
                                                            onCheckedChange = { uploadLocal = it },
                                                            enabled = !isSubmitting,
                                                            modifier = Modifier.testTag("migrate_local_data_switch")
                                                        )
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = {
                                                    onCreateCompany(
                                                        companyName,
                                                        uploadLocal,
                                                        logoDataUrl,
                                                        resolvedPrimary,
                                                        resolvedAccent,
                                                        bankakAccountNumber.trim(),
                                                        bankakAccountName.trim()
                                                    )
                                                },
                                                enabled = !isSubmitting && companyName.trim().length >= 2,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = animPrimary,
                                                    contentColor = animOnPrimary
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                                    .testTag("create_company_submit_button")
                                            ) {
                                                if (isSubmitting) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(20.dp),
                                                        color = animOnPrimary,
                                                        strokeWidth = 2.dp
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(progressMessage.ifBlank { "جاري التجهيز..." })
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.RocketLaunch,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("إطلاق شركتي وتطبيق الهوية", fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                        }
                                    }

                                    if (!displayError.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = a2.outOfStockBg,
                                            border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = displayError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = a2.outOfStockFg,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // JOIN EXISTING COMPANY MODE
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = expressiveCardColor(),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = expressiveCardBorder(),
                            shadowElevation = if (a2.isDark) 0.dp else 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "الانضمام إلى شركة كأدمن",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "أدخل كود الدعوة المكون من 6 أحرف للانضمام فوراً بهوية وشعار الشركة ومزامنة المخزون والفواتير.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = inviteCode,
                                    onValueChange = { raw ->
                                        inviteCode = raw.uppercase(Locale.US)
                                            .filter { it.isLetterOrDigit() }
                                            .take(6)
                                    },
                                    label = { Text("كود الشركة (6 أحرف)") },
                                    placeholder = { Text("مثال: A2K9X4") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(20.dp),
                                    enabled = !isSubmitting,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invite_code_input")
                                )

                                Button(
                                    onClick = { onJoinCompany(inviteCode) },
                                    enabled = !isSubmitting && inviteCode.length == 6,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("join_company_submit_button")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(progressMessage.ifBlank { "جاري الانضمام..." })
                                    } else {
                                        Text("انضمام للشركة", fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (!displayError.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = a2.outOfStockBg,
                                        border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = displayError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = a2.outOfStockFg,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (canGoBack && step == 0 && mode == "CREATE") {
                        OutlinedButton(
                            onClick = onBack,
                            enabled = !isSubmitting,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (existingCompanyName.isNotBlank()) "متابعة إلى $existingCompanyName" else "العودة إلى الشركة الحالية",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
