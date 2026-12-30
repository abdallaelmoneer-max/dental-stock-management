package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EventBusy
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.expressiveCardBorder
import com.example.ui.components.expressiveCardColor
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors
import kotlin.math.abs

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
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.size(44.dp)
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
                            fontWeight = FontWeight.ExtraBold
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
                    Icon(Icons.Default.Close, contentDescription = "إغلاق الإعدادات")
                }
            }

            // 1. Currency & Exchange Rates
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = expressiveCardColor(),
                border = expressiveCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CurrencyExchange,
                            contentDescription = "العملة وأسعار الصرف",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "العملة المرجعية وأسعار الصرف",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "يُحفظ القديم بعملته الأصلية ويُطبّق التغيير على القادم فقط.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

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

                    // USD -> SDG Input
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

                    // EGP -> SDG Input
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

            // 2. Product Expiry Alert Window
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = expressiveCardColor(),
                border = expressiveCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventBusy,
                            contentDescription = "تنبيهات صلاحية الانتهاء",
                            tint = a2.lowStockFg
                        )
                        Column {
                            Text(
                                text = "تنبيهات صلاحية الانتهاء",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "التنبيه قبل انتهاء الصلاحية بـ $expiryAlertDays يوماً (يزامن لجميع الأجهزة).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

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

            // 3. Appearance (Dark / Light mode — local device only; NO language toggle)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = expressiveCardColor(),
                border = expressiveCardBorder()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                    contentDescription = "تبديل المظهر",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "المظهر (الوضع الليلي / النهاري)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isDarkTheme) "الوضع الليلي مفعّل على هذا الجهاز" else "الوضع النهاري مفعّل على هذا الجهاز",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
            }

            // 4. Company Customization & Team
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = expressiveCardColor(),
                border = expressiveCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "إدارة وتخصيص الشركة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenBranding()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_branding_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "تخصيص الشركة",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("تخصيص الشركة (الاسم، الشعار، الألوان، بنكك)", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenTeam()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_team_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "إدارة الفريق وكود الدعوة",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("الفريق وكود الدعوة", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 5. Account, Role Identity & Branches (strictly inside logged-in Settings)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = expressiveCardColor(),
                border = expressiveCardBorder()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isOwner) Icons.Default.VerifiedUser else Icons.Default.Person,
                                    contentDescription = "بيانات الحساب",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName.ifBlank { "مستخدم DentStock" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = if (isOwner) MaterialTheme.colorScheme.primaryContainer else a2.inStockBg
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
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (companies.size > 1) {
                        HorizontalDivider()
                        Text(
                            text = "شركاتك وفروعك (${companies.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        companies.filter { it.isActive }.forEach { cmp ->
                            val selected = cmp.companyId == activeCompanyId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = if (selected) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onSelectCompany(cmp.companyId)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cmp.companyName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (cmp.ceoUid == activeCompanyId || selected && isOwner) "فرع / شركة مسجلة" else "عضوية أدمن",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onAddOrJoinCompany()
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_add_or_join_button")
                        ) {
                            Icon(
                                imageVector = if (canCreateNewCompany) Icons.Default.AddBusiness else Icons.Default.GroupAdd,
                                contentDescription = "إضافة أو انضمام",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (canCreateNewCompany) "شركة / فرع جديد" else "انضمام بكود",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onSignOut()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = a2.outOfStockFg),
                            border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "تسجيل الخروج",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("خروج", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    pendingRateConfirm?.let { (curr, newVal) ->
        AlertDialog(
            onDismissRequest = { pendingRateConfirm = null },
            shape = RoundedCornerShape(24.dp),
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
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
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
