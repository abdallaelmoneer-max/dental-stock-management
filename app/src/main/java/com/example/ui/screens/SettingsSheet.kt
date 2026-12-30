package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyCodes
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.UserCompanyMembership
import com.example.data.fmtNum
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.LiveIconButton
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors
import kotlin.math.abs

enum class AppThemeMode(val prefValue: String, val labelAr: String, val shortLabelAr: String) {
    SYSTEM("system", "تلقائي (حسب النظام)", "النظام"),
    LIGHT("light", "الوضع الفاتح", "فاتح"),
    DARK("dark", "الوضع الداكن", "داكن");

    companion object {
        fun fromPref(raw: String?): AppThemeMode =
            entries.firstOrNull { it.prefValue == raw } ?: SYSTEM
    }
}

enum class SettingsSection {
    NONE,
    CURRENCY,
    EXPIRY,
    APPEARANCE,
    ACCOUNT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    companyName: String,
    userEmail: String,
    userDisplayName: String,
    isOwner: Boolean,
    companies: List<UserCompanyMembership>,
    activeCompanyId: String,
    canCreateNewCompany: Boolean,
    exchangeRate: Double,
    egpExchangeRate: Double,
    baseCurrency: String,
    expiryAlertDays: Int,
    themeMode: AppThemeMode,
    inviteCode: String = "",
    isCeo: Boolean = true,
    initialExpandedSection: SettingsSection = SettingsSection.NONE,
    onExpandedSectionChange: (SettingsSection) -> Unit = {},
    onThemeModeChange: (AppThemeMode) -> Unit,
    onUpdateBaseCurrency: (String) -> Unit,
    onUpdateUsdRate: (Double) -> Unit,
    onUpdateEgpRate: (Double) -> Unit,
    onUpdateExpiryAlertDays: (Int) -> Unit,
    onOpenBranding: () -> Unit,
    onOpenTeam: () -> Unit,
    onSelectCompany: (String) -> Unit,
    onAddOrJoinCompany: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var expandedSection by remember(initialExpandedSection) { mutableStateOf(initialExpandedSection) }

    val normBase = CurrencyCodes.normalizeForeign(baseCurrency)
    val isUsdActive = normBase == CurrencyCodes.USD
    val safeUsdRate = if (exchangeRate > 0.0) exchangeRate else 1.0
    val safeEgpRate = if (egpExchangeRate > 0.0) egpExchangeRate else DEFAULT_EGP_RATE

    var usdRateText by remember(exchangeRate) { mutableStateOf(fmtNum(exchangeRate).replace(",", "")) }
    var egpRateText by remember(egpExchangeRate) { mutableStateOf(fmtNum(egpExchangeRate).replace(",", "")) }
    var pendingRateConfirm by remember { mutableStateOf<Pair<String, Double>?>(null) }
    var alertDaysText by remember(expiryAlertDays) { mutableStateOf(expiryAlertDays.toString()) }

    val usdDirty = usdRateText.replace(",", "").trim().toDoubleOrNull()?.let { abs(it - exchangeRate) > 0.001 } ?: false
    val egpDirty = egpRateText.replace(",", "").trim().toDoubleOrNull()?.let { abs(it - egpExchangeRate) > 0.001 } ?: false
    val previewUsd = usdRateText.replace(",", "").trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: safeUsdRate
    val previewEgp = egpRateText.replace(",", "").trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: safeEgpRate

    val parsedAlertDays = alertDaysText.trim().toIntOrNull()
    val alertDaysDirty = parsedAlertDays != null && parsedAlertDays in 1..365 && parsedAlertDays != expiryAlertDays

    val currencySummary = if (isUsdActive) {
        "USD ($) • 1 $ = ${fmtNum(safeUsdRate)} ج.س"
    } else {
        "EGP (ج.م) • 1 ج.م = ${fmtNum(safeEgpRate)} ج.س"
    }
    val roleShort = if (isOwner) "مالك الشركة" else "منضم بكود"
    val accountSummary = listOf(userEmail.ifBlank { userDisplayName }, roleShort)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    fun toggleSection(target: SettingsSection) {
        val next = if (expandedSection == target) SettingsSection.NONE else target
        expandedSection = next
        onExpandedSectionChange(next)
    }

    fun submitRate(curr: String, rawText: String, currentVal: Double) {
        val parsed = rawText.replace(",", "").trim().toDoubleOrNull()
        if (parsed == null || parsed <= 0.0) {
            if (curr == CurrencyCodes.EGP) onUpdateEgpRate(-1.0) else onUpdateUsdRate(-1.0)
            return
        }
        val jumpRatio = if (currentVal > 0.0) abs(parsed - currentVal) / currentVal else 0.0
        if (jumpRatio > 0.30) {
            pendingRateConfirm = curr to parsed
            return
        }
        if (curr == CurrencyCodes.EGP) onUpdateEgpRate(parsed) else onUpdateUsdRate(parsed)
        focusManager.clearFocus()
    }

    val cardBg = MaterialTheme.colorScheme.surface
    val panelBg = MaterialTheme.colorScheme.surfaceContainerLow
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "الإعدادات",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "الإعدادات",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = companyName.ifBlank { "DentStock" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                LiveIconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_close_button")
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "إغلاق الإعدادات",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Unified Opaque Settings Menu Container
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
                border = BorderStroke(1.dp, dividerColor),
                shadowElevation = if (a2.isDark) 0.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 1. Expandable: Currency & Exchange Rates
                    SettingsAccordionRow(
                        icon = Icons.Default.CurrencyExchange,
                        iconBg = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.primary,
                        title = "العملة وأسعار الصرف",
                        subtitle = currencySummary,
                        expanded = expandedSection == SettingsSection.CURRENCY,
                        testTag = "settings_row_currency",
                        onClick = { toggleSection(SettingsSection.CURRENCY) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SettingsSection.CURRENCY,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(panelBg)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "تغيير العملة أو السعر ينطبق على العمليات الجديدة فقط وتبقى الفواتير السابقة بعملتها الأصلية.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiveFilterChip(
                                    selected = isUsdActive,
                                    onClick = { if (!isUsdActive) onUpdateBaseCurrency(CurrencyCodes.USD) },
                                    label = {
                                        Text(
                                            text = if (isUsdActive) "دولار ($) • النشط" else "دولار (USD $)",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_base_currency_USD")
                                )
                                LiveFilterChip(
                                    selected = !isUsdActive,
                                    onClick = { if (isUsdActive) onUpdateBaseCurrency(CurrencyCodes.EGP) },
                                    label = {
                                        Text(
                                            text = if (!isUsdActive) "مصري (ج.م) • النشط" else "جنيه مصري (ج.م)",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_base_currency_EGP")
                                )
                            }

                            SettingsRateBox(
                                title = "1 $ (دولار) = ج.س",
                                isActive = isUsdActive,
                                value = usdRateText,
                                onValueChange = { usdRateText = it },
                                previewText = "معاينة: 100 $ = ${fmtNum(previewUsd * 100)} ج.س",
                                saveEnabled = usdDirty,
                                inputTestTag = "settings_usd_rate_input",
                                buttonTestTag = "settings_usd_rate_save",
                                onSave = { submitRate(CurrencyCodes.USD, usdRateText, exchangeRate) }
                            )

                            SettingsRateBox(
                                title = "1 ج.م (جنيه مصري) = ج.س",
                                isActive = !isUsdActive,
                                value = egpRateText,
                                onValueChange = { egpRateText = it },
                                previewText = "معاينة: 100 ج.م = ${fmtNum(previewEgp * 100)} ج.س",
                                saveEnabled = egpDirty,
                                inputTestTag = "settings_egp_rate_input",
                                buttonTestTag = "settings_egp_rate_save",
                                onSave = { submitRate(CurrencyCodes.EGP, egpRateText, egpExchangeRate) }
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // 2. Expandable: Expiry Alert Window
                    SettingsAccordionRow(
                        icon = Icons.Default.EventBusy,
                        iconBg = a2.lowStockBg,
                        iconTint = a2.lowStockFg,
                        title = "تنبيهات صلاحية الانتهاء",
                        subtitle = "قبل $expiryAlertDays يوماً",
                        expanded = expandedSection == SettingsSection.EXPIRY,
                        testTag = "settings_row_expiry",
                        onClick = { toggleSection(SettingsSection.EXPIRY) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SettingsSection.EXPIRY,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(panelBg)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "إظهار تنبيه للأصناف التي تنتهي صلاحيتها خلال المدة المحددة (مُزامَن لكل الأجهزة).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(30, 60, 90, 120).forEach { days ->
                                    val selected = expiryAlertDays == days
                                    LiveFilterChip(
                                        selected = selected,
                                        onClick = {
                                            alertDaysText = days.toString()
                                            if (expiryAlertDays != days) onUpdateExpiryAlertDays(days)
                                        },
                                        label = {
                                            Text(
                                                text = "$days يوم",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_expiry_days_$days")
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = alertDaysText,
                                    onValueChange = { alertDaysText = it.filter { ch -> ch.isDigit() }.take(3) },
                                    label = { Text("عدد أيام مخصص (1 - 365)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            parsedAlertDays?.takeIf { it in 1..365 }?.let {
                                                onUpdateExpiryAlertDays(it)
                                                focusManager.clearFocus()
                                            }
                                        }
                                    ),
                                    suffix = { Text("يوم") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_expiry_custom_input")
                                )
                                Button(
                                    onClick = {
                                        parsedAlertDays?.takeIf { it in 1..365 }?.let {
                                            onUpdateExpiryAlertDays(it)
                                            focusManager.clearFocus()
                                        }
                                    },
                                    enabled = alertDaysDirty,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("settings_expiry_custom_save")
                                ) {
                                    Text("حفظ", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    // 3. Expandable: Appearance / Theme Mode (Follow System, Light, Dark)
                    SettingsAccordionRow(
                        icon = when (themeMode) {
                            AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                            AppThemeMode.LIGHT -> Icons.Default.LightMode
                            AppThemeMode.DARK -> Icons.Default.DarkMode
                        },
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = "المظهر (الثيم)",
                        subtitle = themeMode.labelAr,
                        expanded = expandedSection == SettingsSection.APPEARANCE,
                        testTag = "settings_row_appearance",
                        onClick = { toggleSection(SettingsSection.APPEARANCE) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SettingsSection.APPEARANCE,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(panelBg)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "اختر «تلقائي» ليتبع التطبيق وضع الجهاز بين الفاتح والداكن تلقائياً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppThemeMode.entries.forEach { mode ->
                                    val selected = themeMode == mode
                                    LiveFilterChip(
                                        selected = selected,
                                        onClick = { onThemeModeChange(mode) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = when (mode) {
                                                    AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                                    AppThemeMode.LIGHT -> Icons.Default.LightMode
                                                    AppThemeMode.DARK -> Icons.Default.DarkMode
                                                },
                                                contentDescription = mode.labelAr,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = mode.shortLabelAr,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_${mode.prefValue}")
                                    )
                                }
                            }
                        }
                    }

                    if (isCeo) {
                        HorizontalDivider(color = dividerColor)

                        // 4. Navigation Row: Company Customization (returns straight back to Settings!)
                        SettingsNavigationRow(
                            icon = Icons.Default.Palette,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "تخصيص الشركة",
                            subtitle = "الاسم، الشعار، الألوان، حساب بنكك",
                            testTag = "settings_open_branding_button",
                            onClick = onOpenBranding
                        )

                        HorizontalDivider(color = dividerColor)

                        // 5. Navigation Row: Team & Invite Code (returns straight back to Settings!)
                        SettingsNavigationRow(
                            icon = Icons.Default.Groups,
                            iconBg = a2.proformaBg,
                            iconTint = a2.proformaFg,
                            title = "الفريق وكود الدعوة",
                            subtitle = if (inviteCode.isNotBlank()) "كود الدعوة: $inviteCode" else "إدارة الأدمنز والأعضاء",
                            testTag = "settings_open_team_button",
                            onClick = onOpenTeam
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    // 6. Expandable: Account & Branches
                    SettingsAccordionRow(
                        icon = if (isOwner) Icons.Default.VerifiedUser else Icons.Default.Person,
                        iconBg = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = "الحساب والفروع",
                        subtitle = accountSummary.ifBlank { "بيانات الدخول والشركات" },
                        expanded = expandedSection == SettingsSection.ACCOUNT,
                        testTag = "settings_row_account",
                        onClick = { toggleSection(SettingsSection.ACCOUNT) }
                    )
                    AnimatedVisibility(
                        visible = expandedSection == SettingsSection.ACCOUNT,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(panelBg)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = userDisplayName.ifBlank { "مستخدم DentStock" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (userEmail.isNotBlank()) {
                                    Text(
                                        text = userEmail,
                                        fontFamily = JakartaFontFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (isOwner) MaterialTheme.colorScheme.primaryContainer else a2.inStockBg,
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = if (isOwner) {
                                            "مسجل كمالك الشركة (بالإيميل)"
                                        } else {
                                            "منضم كفرد / أدمن (بكود الدعوة)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOwner) MaterialTheme.colorScheme.onPrimaryContainer else a2.inStockFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (companies.size > 1) {
                                HorizontalDivider(color = dividerColor)
                                Text(
                                    text = "شركاتك وفروعك (${companies.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                companies.filter { it.isActive }.forEach { cmp ->
                                    val selected = cmp.companyId == activeCompanyId
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else cardBg,
                                        border = BorderStroke(
                                            width = if (selected) 1.4.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else dividerColor
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onSelectCompany(cmp.companyId)
                                                onDismiss()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = cmp.companyName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "الشركة النشطة",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onDismiss()
                                    onAddOrJoinCompany()
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_add_or_join_button")
                            ) {
                                Icon(
                                    imageVector = if (canCreateNewCompany) Icons.Default.AddBusiness else Icons.Default.GroupAdd,
                                    contentDescription = "إضافة أو انضمام",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (canCreateNewCompany) "إضافة شركة / فرع جديد" else "الانضمام بكود دعوة",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Clean Sign Out Action
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = cardBg,
                    contentColor = a2.outOfStockFg
                ),
                border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("settings_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "تسجيل الخروج",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("تسجيل الخروج", fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    pendingRateConfirm?.let { (curr, newVal) ->
        AlertDialog(
            onDismissRequest = { pendingRateConfirm = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = cardBg,
            title = { Text("تأكيد تغيير سعر الصرف", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "السعر الجديد (${fmtNum(newVal)} ج.س لـ 1 ${CurrencyCodes.symbol(curr)}) يختلف بأكثر من 30% عن السعر الحالي. هل تريد اعتماده للعمليات الجديدة؟"
                )
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    onClick = {
                        if (curr == CurrencyCodes.EGP) onUpdateEgpRate(newVal) else onUpdateUsdRate(newVal)
                        pendingRateConfirm = null
                        focusManager.clearFocus()
                    }
                ) { Text("تأكيد الحفظ", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRateConfirm = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SettingsAccordionRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "settings_accordion_arrow"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = if (expanded) "طي" else "توسيع",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(22.dp)
                .rotate(arrowRotation)
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconBg,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "فتح $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsRateBox(
    title: String,
    isActive: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    previewText: String,
    saveEnabled: Boolean,
    inputTestTag: String,
    buttonTestTag: String,
    onSave: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (isActive) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "النشط حالياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSave() }),
                    suffix = { Text("ج.س") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(inputTestTag)
                )
                Button(
                    onClick = onSave,
                    enabled = saveEnabled,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag(buttonTestTag)
                ) {
                    Text("حفظ", fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = previewText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
