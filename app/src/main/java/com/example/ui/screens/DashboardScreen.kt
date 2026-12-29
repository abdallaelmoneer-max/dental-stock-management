package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.Invoice
import com.example.data.Product
import com.example.data.fmtNum
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StockStatusPill
import com.example.ui.components.expressiveCardBorder
import com.example.ui.components.expressiveCardColor
import com.example.ui.components.livePressScale
import com.example.ui.components.rememberBounceScale
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalContext
import com.example.data.CurrencyCodes
import com.example.data.CustomerRecord
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.fmtCurrency
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.LiveIconButton
import com.example.ui.components.MonthlySalesChartCard
import com.example.ui.util.WhatsAppHelper
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    exchangeRate: Double,
    egpExchangeRate: Double = DEFAULT_EGP_RATE,
    baseCurrency: String = CurrencyCodes.USD,
    products: List<Product>,
    invoices: List<Invoice>,
    customers: List<String>,
    customerRecords: List<CustomerRecord> = emptyList(),
    cartItemCount: Int,
    cartIsProforma: Boolean,
    isCeo: Boolean = true,
    archivedCount: Int = 0,
    teamCount: Int = 0,
    inviteCode: String = "",
    totalReceivablesUsd: Double = 0.0,
    debtorsCount: Int = 0,
    trialDaysLeft: Long? = null,
    isLifetimeActive: Boolean = false,
    onOpenDebtsLedger: () -> Unit = {},
    onOpenTeam: () -> Unit = {},
    onOpenBranding: () -> Unit = {},
    onViewArchivedInvoices: () -> Unit = {},
    onUpdateRate: (Double) -> Unit,
    onUpdateEgpRate: (Double) -> Unit = {},
    onUpdateBaseCurrency: (String) -> Unit = {},
    onAddCustomer: (String, String) -> Unit,
    onUpdateCustomerPhone: (String, String) -> Unit = { _, _ -> },
    onStartNewSale: () -> Unit,
    onStartProformaInvoice: () -> Unit,
    onResumeCart: () -> Unit,
    onViewProformaInvoices: () -> Unit,
    onViewLowStock: () -> Unit,
    onViewOutStock: () -> Unit,
    onViewAllInventory: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val normBase = CurrencyCodes.normalizeForeign(baseCurrency)
    val safeUsdRate = if (exchangeRate > 0.0) exchangeRate else 1.0
    val safeEgpRate = if (egpExchangeRate > 0.0) egpExchangeRate else DEFAULT_EGP_RATE
    val activeBaseRate = CurrencyCodes.rateFor(normBase, safeUsdRate, safeEgpRate).coerceAtLeast(1.0)

    var usdRateText by remember(exchangeRate) { mutableStateOf(fmtNum(exchangeRate).replace(",", "")) }
    var egpRateText by remember(egpExchangeRate) { mutableStateOf(fmtNum(egpExchangeRate).replace(",", "")) }
    var pendingRateConfirm by remember { mutableStateOf<Pair<String, Double>?>(null) }

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Pair<String, String>?>(null) }
    var customerSearch by remember { mutableStateOf("") }

    fun submitRate(curr: String, rawText: String, currentVal: Double) {
        val parsed = rawText.replace(",", "").trim().toDoubleOrNull()
        if (parsed == null || parsed <= 0.0) {
            if (curr == CurrencyCodes.EGP) onUpdateEgpRate(-1.0) else onUpdateRate(-1.0)
            return
        }
        val jumpRatio = if (currentVal > 0.0) kotlin.math.abs(parsed - currentVal) / currentVal else 0.0
        if (jumpRatio > 0.30) {
            pendingRateConfirm = curr to parsed
            return
        }
        if (curr == CurrencyCodes.EGP) onUpdateEgpRate(parsed) else onUpdateRate(parsed)
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    val finalInvoices = remember(invoices) { invoices.filter { it.isFinal } }
    val proformaCount = remember(invoices) { invoices.count { it.isProforma } }
    val totalRetailSdg = remember(products, safeUsdRate) { products.sumOf { it.sellInSdg(safeUsdRate) * it.currentQty } }
    val totalCostSdg = remember(products, safeUsdRate, safeEgpRate) { products.sumOf { it.costInSdg(safeUsdRate, safeEgpRate) * it.currentQty } }
    val totalRetailBase = remember(totalRetailSdg, activeBaseRate) { totalRetailSdg / activeBaseRate }
    val totalCostBase = remember(totalCostSdg, activeBaseRate) { totalCostSdg / activeBaseRate }
    val outCount = remember(products) { products.count { it.currentQty <= 0 } }
    val lowCount = remember(products) { products.count { it.currentQty in 1..it.reorderLevel } }
    val lowOrOutProducts = remember(products) {
        products.filter { it.currentQty <= it.reorderLevel }
            .sortedBy { it.currentQty }
            .take(8)
    }
    val realizedSalesUsd = remember(finalInvoices) { finalInvoices.sumOf { it.effectiveNetTotalUsd } }
    val realizedProfitUsd = remember(finalInvoices) { finalInvoices.sumOf { it.netProfitUsd } }
    val realizedSalesSdg = remember(realizedSalesUsd, safeUsdRate) { realizedSalesUsd * safeUsdRate }
    val realizedProfitSdg = remember(realizedProfitUsd, safeUsdRate) { realizedProfitUsd * safeUsdRate }
    val realizedSalesBase = remember(realizedSalesSdg, activeBaseRate) { realizedSalesSdg / activeBaseRate }
    val realizedProfitBase = remember(realizedProfitSdg, activeBaseRate) { realizedProfitSdg / activeBaseRate }
    val totalReceivablesSdg = remember(totalReceivablesUsd, safeUsdRate) { totalReceivablesUsd * safeUsdRate }
    val totalReceivablesBase = remember(totalReceivablesSdg, activeBaseRate) { totalReceivablesSdg / activeBaseRate }
    val customerPhoneMap = remember(customerRecords) {
        customerRecords.associate { it.name.trim().lowercase() to it.phone }
    }
    val filteredCustomers = remember(customers, customerSearch, customerPhoneMap) {
        val q = customerSearch.trim()
        if (q.isEmpty()) customers
        else customers.filter { name ->
            name.contains(q, ignoreCase = true) ||
                (customerPhoneMap[name.trim().lowercase()]?.contains(q, ignoreCase = true) == true)
        }
    }
    val rateBounce = rememberBounceScale(activeBaseRate)
    val rateSpin = remember { Animatable(0f) }
    val firstRateRun = remember { booleanArrayOf(true) }
    LaunchedEffect(exchangeRate) {
        if (firstRateRun[0]) {
            firstRateRun[0] = false
            return@LaunchedEffect
        }
        rateSpin.snapTo(0f)
        rateSpin.animateTo(
            targetValue = 360f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Luminous Material 3 Expressive Aurora Hero Card
            item(key = "hero") {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color.Transparent,
                    shadowElevation = if (a2.isDark) 4.dp else 10.dp,
                    border = BorderStroke(
                        1.dp,
                        a2.brandAccentBright.copy(alpha = if (a2.isDark) 0.28f else 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        a2.brandDeep,
                                        a2.brandDark,
                                        a2.brandPrimary,
                                        a2.brandBright
                                    )
                                )
                            )
                    ) {
                        // Soft multi-bloom radial aurora highlights
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(a2.brandAccentBright.copy(alpha = 0.28f), Color.Transparent),
                                    center = Offset(size.width * 0.08f, size.height * 0.14f),
                                    radius = size.maxDimension * 0.56f
                                ),
                                radius = size.maxDimension * 0.56f,
                                center = Offset(size.width * 0.08f, size.height * 0.14f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(a2.brandSoft.copy(alpha = 0.44f), Color.Transparent),
                                    center = Offset(size.width * 0.90f, size.height * 0.85f),
                                    radius = size.maxDimension * 0.52f
                                ),
                                radius = size.maxDimension * 0.52f,
                                center = Offset(size.width * 0.90f, size.height * 0.85f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                                    center = Offset(size.width * 0.60f, size.height * 0.05f),
                                    radius = size.maxDimension * 0.38f
                                ),
                                radius = size.maxDimension * 0.38f,
                                center = Offset(size.width * 0.60f, size.height * 0.05f)
                            )
                        }

                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(a2.brandAccentBright)
                                        )
                                        Text(
                                            text = if (isCeo) "المبيعات المحققة (النهائية)" else "مبيعاتي المحققة (النهائية)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = a2.brandAccentBright,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = fmtCurrency(realizedSalesBase, normBase),
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "≈ ${fmtNum(realizedSalesSdg)} ج.س  •  ${finalInvoices.size} فاتورة",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = a2.brandAccentBright.copy(alpha = 0.94f)
                                    )
                                    if (!isLifetimeActive && trialDaysLeft != null) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "تجربة مجانية • متبقي $trialDaysLeft يوم",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                if (isCeo) {
                                    Spacer(Modifier.width(8.dp))

                                    // Frosted Pill Exchange Rate Badge (CEO only)
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, a2.brandAccentBright.copy(alpha = 0.55f)),
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = rateBounce
                                            scaleY = rateBounce
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (normBase == CurrencyCodes.EGP) "سعر المصري" else "سعر الدولار",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = a2.brandAccentBright
                                            )
                                            Text(
                                                text = fmtNum(activeBaseRate),
                                                fontFamily = JakartaFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 18.sp,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "ج.س / 1 ${CurrencyCodes.symbol(normBase)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.82f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Frosted Realized Profit Ribbon (CEO only)
                            if (isCeo) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(a2.brandAccentBright.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.TrendingUp,
                                                    contentDescription = "صافي الربح",
                                                    tint = a2.brandAccentBright,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = "صافي ربح المبيعات",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White.copy(alpha = 0.92f)
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = fmtCurrency(realizedProfitBase, normBase),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "≈ ${fmtNum(realizedProfitSdg)} ج.س",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = a2.brandAccentBright
                                            )
                                        }
                                    }
                                }
                            }

                            // Expressive Pill Primary Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val newSaleInteraction = remember { MutableInteractionSource() }
                                val proformaInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onStartNewSale,
                                    interactionSource = newSaleInteraction,
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(54.dp)
                                        .livePressScale(newSaleInteraction, 0.94f)
                                        .testTag("dashboard_quick_sale_button"),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = a2.brandAccentBright,
                                        contentColor = a2.onBrandAccentContainer
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddShoppingCart,
                                        contentDescription = "فاتورة جديدة",
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text("فاتورة جديدة", fontWeight = FontWeight.ExtraBold)
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .livePressScale(proformaInteraction, 0.94f)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = proformaInteraction,
                                            indication = androidx.compose.material3.ripple(),
                                            onClick = onStartProformaInvoice
                                        )
                                        .testTag("dashboard_proforma_button"),
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = "فاتورة مبدئية",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "فاتورة مبدئية",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional Resume Cart Banner
            if (cartItemCount > 0) {
                item(key = "resume_cart") {
                    val resumeInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livePressScale(resumeInteraction, 0.96f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = resumeInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = onResumeCart
                            ),
                        shape = RoundedCornerShape(24.dp),
                        color = a2.proformaBg,
                        border = BorderStroke(1.dp, a2.proformaAccent.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(a2.proformaAccent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCart,
                                        contentDescription = "متابعة السلة",
                                        tint = a2.proformaFg
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (cartIsProforma) {
                                            "مسودة فاتورة مبدئية غير محفوظة"
                                        } else {
                                            "لديك سلة فاتورة قيد الإعداد"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = a2.proformaFg
                                    )
                                    Text(
                                        text = "$cartItemCount قطعة — اضغط للمتابعة والحفظ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = a2.proformaFg.copy(alpha = 0.82f)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "متابعة",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // USD Receivables / Credit Ledger Shortcut Card
            item(key = "debts_ledger_shortcut") {
                val debtInteraction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .livePressScale(debtInteraction, 0.96f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = debtInteraction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onOpenDebtsLedger
                        )
                        .testTag("dashboard_debts_ledger_card"),
                    shape = RoundedCornerShape(24.dp),
                    color = if (totalReceivablesUsd > 0.01) a2.lowStockBg else expressiveCardColor(),
                    border = BorderStroke(
                        1.dp,
                        if (totalReceivablesUsd > 0.01) a2.lowStockFg.copy(alpha = 0.42f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(if (totalReceivablesUsd > 0.01) a2.lowStockFg.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = "دفتر الديون والآجل",
                                    tint = if (totalReceivablesUsd > 0.01) a2.lowStockFg else MaterialTheme.colorScheme.primary
                                )
                            }
                            Column {
                                Text(
                                    text = "الديون والآجل (${CurrencyCodes.shortLabelAr(normBase)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totalReceivablesUsd > 0.01) a2.lowStockFg else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (debtorsCount > 0) {
                                        "$debtorsCount عميل • ≈ ${fmtNum(totalReceivablesSdg)} ج.س بسعر اليوم"
                                    } else {
                                        "اضغط لتسجيل الدفعات أو تذكير العيادات عبر واتساب"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (totalReceivablesUsd > 0.01) a2.lowStockFg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = if (totalReceivablesUsd > 0.01) a2.lowStockFg else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = fmtCurrency(totalReceivablesBase, normBase),
                                fontFamily = JakartaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (totalReceivablesUsd > 0.01) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Active Proforma Quotes Shortcut Card
            if (proformaCount > 0) {
                item(key = "proforma_shortcut") {
                    val proformaCardInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .livePressScale(proformaCardInteraction, 0.96f)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = proformaCardInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = onViewProformaInvoices
                            )
                            .testTag("dashboard_proforma_summary_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = expressiveCardColor(),
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, a2.proformaAccent.copy(alpha = if (a2.isDark) 0.38f else 0.52f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(a2.proformaBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = "الفواتير المبدئية",
                                        tint = a2.proformaAccent
                                    )
                                }
                                Column {
                                    Text(
                                        text = "الفواتير المبدئية (عروض الأسعار)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "لديك $proformaCount فاتورة مبدئية جاهزة للمراجعة أو التحويل",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = a2.proformaBg
                            ) {
                                Text(
                                    text = "$proformaCount",
                                    fontFamily = JakartaFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = a2.proformaFg,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // CEO Quick Controls: Team Invite Code & Deleted Invoices Archive
            if (isCeo && inviteCode.isNotBlank()) {
                item(key = "ceo_team_archive_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(onClick = onOpenTeam)
                                .testTag("dashboard_team_button"),
                            shape = RoundedCornerShape(22.dp),
                            color = a2.proformaBg.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, a2.brandAccentBright.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "الإدارة • $teamCount أدمن",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = a2.proformaFg
                                )
                                Text(
                                    text = "كود: $inviteCode",
                                    fontFamily = JakartaFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = a2.proformaFg
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(onClick = onViewArchivedInvoices)
                                .testTag("dashboard_archive_button"),
                            shape = RoundedCornerShape(22.dp),
                            color = if (archivedCount > 0) a2.outOfStockBg else expressiveCardColor(),
                            border = if (archivedCount > 0) {
                                BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.35f))
                            } else expressiveCardBorder()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "أرشيف المحذوفات",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (archivedCount > 0) a2.outOfStockFg else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$archivedCount فاتورة محفوظة",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (archivedCount > 0) a2.outOfStockFg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenBranding)
                            .testTag("dashboard_branding_button"),
                        shape = RoundedCornerShape(20.dp),
                        color = expressiveCardColor(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "تخصيص شعار وألوان الشركة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "شعار الشركة وألوان التطبيق",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "غيّر شعارك أو اسمك ليُطبع على الفواتير و PDF فوراً",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "تخصيص",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // 2. Expressive Bento KPI Grid (CEO sees full financials; Salesman sees stock counts only)
            item(key = "kpis") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isCeo) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KpiMetricCard(
                                title = "قيمة المخزون (بيع)",
                                value = fmtCurrency(totalRetailBase, normBase),
                                subtitle = "≈ ${fmtNum(totalRetailSdg)} ج.س",
                                icon = Icons.Default.PointOfSale,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                                onClick = onViewAllInventory
                            )
                            KpiMetricCard(
                                title = "قيمة المخزون (تكلفة)",
                                value = fmtCurrency(totalCostBase, normBase),
                                subtitle = "≈ ${fmtNum(totalCostSdg)} ج.س",
                                icon = Icons.Default.AccountBalanceWallet,
                                accentColor = a2.proformaAccent,
                                modifier = Modifier.weight(1f),
                                onClick = onViewAllInventory
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiMetricCard(
                            title = "إجمالي الأصناف",
                            value = "${products.size} صنف",
                            subtitle = "المخزون",
                            icon = Icons.Default.Inventory2,
                            accentColor = a2.brandSoft,
                            modifier = Modifier.weight(1f),
                            onClick = onViewAllInventory
                        )
                        KpiMetricCard(
                            title = "منخفض أو منتهي",
                            value = "${lowCount + outCount} صنف",
                            subtitle = "$outCount منتهي",
                            icon = Icons.Default.WarningAmber,
                            accentColor = if (outCount > 0) a2.outOfStockFg else a2.lowStockFg,
                            modifier = Modifier.weight(1f),
                            onClick = if (outCount > 0) onViewOutStock else onViewLowStock
                        )
                    }
                }
            }

            // 2.5 Monthly Sales & Profit Chart (CEO only)
            if (isCeo) {
                item(key = "monthly_sales_chart") {
                    MonthlySalesChartCard(
                        invoices = invoices,
                        usdRate = safeUsdRate,
                        egpRate = safeEgpRate,
                        baseCurrency = normBase
                    )
                }
            }

            // 3. Refined Dual Reference Currency & Exchange Rate Card (CEO only)
            if (isCeo) {
                item(key = "exchange_rate") {
                    val isUsdActive = normBase == CurrencyCodes.USD
                    val usdDirty = (usdRateText.replace(",", "").trim().toDoubleOrNull()?.let { kotlin.math.abs(it - exchangeRate) > 0.001 } ?: true)
                    val egpDirty = (egpRateText.replace(",", "").trim().toDoubleOrNull()?.let { kotlin.math.abs(it - egpExchangeRate) > 0.001 } ?: true)
                    val previewUsd = usdRateText.replace(",", "").trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: safeUsdRate
                    val previewEgp = egpRateText.replace(",", "").trim().toDoubleOrNull()?.takeIf { it > 0.0 } ?: safeEgpRate

                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = expressiveCardColor(),
                        tonalElevation = if (a2.isDark) 2.dp else 1.dp,
                        border = expressiveCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CurrencyExchange,
                                        contentDescription = "سعر الصرف",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.graphicsLayer { rotationZ = rateSpin.value }
                                    )
                                }
                                Column {
                                    Text(
                                        text = "العملة المرجعية وأسعار الصرف",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "حقل مستقل لكل عملة — يتحدث الجنيه وبنكك والديون فوراً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Active Reference Currency Toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiveFilterChip(
                                    selected = isUsdActive,
                                    onClick = { if (!isUsdActive) onUpdateBaseCurrency(CurrencyCodes.USD) },
                                    label = {
                                        Text(
                                            text = if (isUsdActive) "دولار (USD $) • النشط" else "دولار (USD $)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("base_currency_USD")
                                )
                                LiveFilterChip(
                                    selected = !isUsdActive,
                                    onClick = { if (isUsdActive) onUpdateBaseCurrency(CurrencyCodes.EGP) },
                                    label = {
                                        Text(
                                            text = if (!isUsdActive) "جنيه مصري (ج.م) • النشط" else "جنيه مصري (EGP ج.م)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("base_currency_EGP")
                                )
                            }

                            // Separate USD -> SDG Equation Input
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isUsdActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isUsdActive) 1.5.dp else 1.dp,
                                    color = if (isUsdActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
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
                                            text = "1 $ (دولار) = ج.س",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isUsdActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isUsdActive) {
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
                                            value = usdRateText,
                                            onValueChange = { usdRateText = it },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("exchange_rate_input"),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = { submitRate(CurrencyCodes.USD, usdRateText, exchangeRate) }
                                            ),
                                            suffix = { Text("ج.س") }
                                        )
                                        Button(
                                            onClick = { submitRate(CurrencyCodes.USD, usdRateText, exchangeRate) },
                                            enabled = usdDirty,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .height(50.dp)
                                                .testTag("update_rate_button")
                                        ) {
                                            Text("حفظ", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(
                                        text = "معاينة: 100 $ = ${fmtNum(previewUsd * 100)} ج.س",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Separate EGP -> SDG Equation Input
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (!isUsdActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (!isUsdActive) 1.5.dp else 1.dp,
                                    color = if (!isUsdActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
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
                                            text = "1 ج.م (جنيه مصري) = ج.س",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (!isUsdActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (!isUsdActive) {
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
                                            value = egpRateText,
                                            onValueChange = { egpRateText = it },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("egp_exchange_rate_input"),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Decimal,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = { submitRate(CurrencyCodes.EGP, egpRateText, egpExchangeRate) }
                                            ),
                                            suffix = { Text("ج.س") }
                                        )
                                        Button(
                                            onClick = { submitRate(CurrencyCodes.EGP, egpRateText, egpExchangeRate) },
                                            enabled = egpDirty,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .height(50.dp)
                                                .testTag("update_egp_rate_button")
                                        ) {
                                            Text("حفظ", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(
                                        text = "معاينة: 100 ج.م = ${fmtNum(previewEgp * 100)} ج.س",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Low / Out of Stock Quick Alert Strip
            if (lowOrOutProducts.isNotEmpty()) {
                item(key = "low_stock_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تنبيهات إعادة الطلب (${lowCount + outCount})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onViewLowStock) {
                                Text("عرض المنخفض", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(lowOrOutProducts, key = { it.code }) { prod ->
                                val alertInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    modifier = Modifier
                                        .width(214.dp)
                                        .livePressScale(alertInteraction, 0.95f)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable(
                                            interactionSource = alertInteraction,
                                            indication = androidx.compose.material3.ripple(),
                                            onClick = {
                                                if (prod.currentQty <= 0) onViewOutStock() else onViewLowStock()
                                            }
                                        ),
                                    shape = RoundedCornerShape(24.dp),
                                    color = expressiveCardColor(),
                                    tonalElevation = if (a2.isDark) 2.dp else 1.dp,
                                    border = expressiveCardBorder()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = prod.code,
                                                fontFamily = JakartaFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            StockStatusPill(status = prod.stockStatus)
                                        }
                                        Text(
                                            text = prod.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "المتوفر: ${prod.currentQty} | حد الطلب: ${prod.reorderLevel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Unified Customers Directory Tonal Card
            item(key = "customers_card") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = expressiveCardColor(),
                    tonalElevation = if (a2.isDark) 2.dp else 1.dp,
                    border = expressiveCardBorder()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(a2.inStockBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = "العملاء",
                                        tint = a2.inStockFg
                                    )
                                }
                                Column {
                                    Text(
                                        text = "دليل العملاء والعيادات (${customers.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "اضغط لإضافة عميل مع رقم واتساب اختياري",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { showAddCustomerDialog = true },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("dashboard_add_customer_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("إضافة عميل جديد", fontWeight = FontWeight.ExtraBold)
                        }

                        if (customers.size > 5) {
                            OutlinedTextField(
                                value = customerSearch,
                                onValueChange = { customerSearch = it },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                                trailingIcon = {
                                    if (customerSearch.isNotEmpty()) {
                                        LiveIconButton(onClick = { customerSearch = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                        }
                                    }
                                },
                                placeholder = { Text("ابحث بالاسم أو رقم الهاتف...") },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_customer_search_input")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredCustomers.forEach { customer ->
                                val phone = customerPhoneMap[customer.trim().lowercase()].orEmpty()
                                val hasPhone = phone.isNotBlank()
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = customer,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (hasPhone) phone else "بدون رقم واتساب",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (hasPhone) a2.inStockFg else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (hasPhone) {
                                                LiveIconButton(
                                                    onClick = {
                                                        WhatsAppHelper.openWhatsApp(context, phone, "مرحباً $customer")
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Default.Chat,
                                                        contentDescription = "فتح محادثة واتساب",
                                                        tint = Color(0xFF1B8A5A)
                                                    )
                                                }
                                            }
                                            LiveIconButton(
                                                onClick = { editingCustomer = customer to phone }
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "تعديل رقم $customer",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        CustomerFormDialog(
            isEditing = false,
            existingNames = customers,
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone ->
                onAddCustomer(name, phone)
                showAddCustomerDialog = false
            }
        )
    }

    editingCustomer?.let { (name, phone) ->
        CustomerFormDialog(
            isEditing = true,
            initialName = name,
            initialPhone = phone,
            onDismiss = { editingCustomer = null },
            onSave = { _, newPhone ->
                onUpdateCustomerPhone(name, newPhone)
                editingCustomer = null
            }
        )
    }

    pendingRateConfirm?.let { (curr, newVal) ->
        AlertDialog(
            onDismissRequest = { pendingRateConfirm = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("تأكيد تغيير سعر الصرف", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "السعر الجديد (${fmtNum(newVal)} ج.س لـ 1 ${CurrencyCodes.symbol(curr)}) يختلف بأكثر من 30% عن السعر الحالي. هل تريد اعتماده؟"
                )
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    onClick = {
                        if (curr == CurrencyCodes.EGP) onUpdateEgpRate(newVal) else onUpdateRate(newVal)
                        pendingRateConfirm = null
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                ) { Text("تأكيد الحفظ", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRateConfirm = null }) { Text("إلغاء") }
            }
        )
    }
}
