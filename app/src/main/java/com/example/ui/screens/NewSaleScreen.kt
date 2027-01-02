package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CartItem
import com.example.data.CurrencyCodes
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.InvoiceTypes
import com.example.data.PaymentMethods
import com.example.data.Product
import com.example.data.fmtCurrency
import com.example.data.fmtNum
import com.example.ui.components.CustomerFormDialog
import com.example.ui.components.LiveFilledIconButton
import com.example.ui.components.LiveFilledTonalIconButton
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.LiveIconButton
import com.example.ui.components.expressiveCardBorder
import com.example.ui.components.expressiveCardColor
import com.example.ui.components.livePressScale
import com.example.ui.components.rememberBounceScale
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSaleScreen(
    products: List<Product>,
    customers: List<String>,
    exchangeRate: Double = 2600.0,
    egpExchangeRate: Double = DEFAULT_EGP_RATE,
    baseCurrency: String = CurrencyCodes.USD,
    proformaCurrency: String = CurrencyCodes.SDG,
    invoiceType: String,
    selectedCustomer: String,
    paymentMethod: String,
    discountText: String,
    initialPaidText: String = "",
    bankakRefText: String = "",
    cart: List<CartItem>,
    onInvoiceTypeChange: (String) -> Unit,
    onProformaCurrencyChange: (String) -> Unit = {},
    onSelectCustomer: (String) -> Unit,
    onAddCustomer: (String, String) -> Unit,
    onSelectPaymentMethod: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onInitialPaidChange: (String) -> Unit = {},
    onBankakRefChange: (String) -> Unit = {},
    onIncrementItem: (Product) -> Unit,
    onDecrementItem: (String) -> Unit,
    onSetItemQuantity: (Product, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onSaveInvoice: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val isProforma = invoiceType == InvoiceTypes.PROFORMA
    val normBase = CurrencyCodes.normalizeForeign(baseCurrency)
    val effectiveProformaCurrency = if (proformaCurrency == CurrencyCodes.SDG) CurrencyCodes.SDG else normBase
    var customerExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyInStock by remember { mutableStateOf(false) }
    var cartExpanded by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    val filteredProducts = remember(products, searchQuery, onlyInStock, isProforma) {
        products.filter { prod ->
            val matchesSearch = searchQuery.isBlank() ||
                prod.name.contains(searchQuery, ignoreCase = true) ||
                prod.code.contains(searchQuery, ignoreCase = true) ||
                prod.category.contains(searchQuery, ignoreCase = true)
            val matchesStock = !onlyInStock || prod.currentQty > 0
            matchesSearch && matchesStock
        }
    }

    val safeRate = if (exchangeRate > 0.0) exchangeRate else 1.0
    val safeEgpRate = if (egpExchangeRate > 0.0) egpExchangeRate else DEFAULT_EGP_RATE
    val activeBaseRate = CurrencyCodes.rateFor(normBase, safeRate, safeEgpRate)
    val subtotalSdg = cart.sumOf { it.product.sellInSdg(safeRate) * it.qty }
    val subtotalUsd = subtotalSdg / safeRate
    val discountSdg = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountUsd = discountSdg / safeRate
    val netTotalSdg = (subtotalSdg - discountSdg).coerceAtLeast(0.0)
    val netTotalUsd = (subtotalUsd - discountUsd).coerceAtLeast(0.0)
    val netTotalBase = if (activeBaseRate > 0.0) netTotalSdg / activeBaseRate else 0.0
    val totalCostSdg = cart.sumOf { it.product.costInSdg(safeRate, safeEgpRate) * it.qty }
    val totalCostBase = if (activeBaseRate > 0.0) totalCostSdg / activeBaseRate else 0.0
    val netProfitSdg = netTotalSdg - totalCostSdg
    val netProfitUsd = netProfitSdg / safeRate
    val netProfitBase = if (activeBaseRate > 0.0) netProfitSdg / activeBaseRate else 0.0
    val totalPieces = cart.sumOf { it.qty }
    val cartBounce = rememberBounceScale(totalPieces)
    val chevronRotation by animateFloatAsState(
        targetValue = if (cartExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cart_chevron_rotation"
    )

    val softFieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        unfocusedBorderColor = Color.Transparent
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val maxCartHeight = (maxHeight * 0.28f).coerceIn(84.dp, 220.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 10.dp,
                        bottom = 16.dp
                    )
                ) {
                    // 1. Expressive Pill Segmented Mode Toggle: Final Sale vs Proforma Quote
                    item(key = "header_mode_toggle") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                                border = expressiveCardBorder(0.75f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    InvoiceModeSegment(
                                        selected = !isProforma,
                                        label = "فاتورة مبيعات",
                                        icon = Icons.Default.Verified,
                                        activeBg = MaterialTheme.colorScheme.primary,
                                        activeFg = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mode_final_invoice"),
                                        onClick = { onInvoiceTypeChange(InvoiceTypes.FINAL) }
                                    )
                                    InvoiceModeSegment(
                                        selected = isProforma,
                                        label = "فاتورة مبدئية",
                                        icon = Icons.Default.Description,
                                        activeBg = a2.brandAccentBright,
                                        activeFg = a2.onBrandAccentContainer,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("mode_proforma_invoice"),
                                        onClick = { onInvoiceTypeChange(InvoiceTypes.PROFORMA) }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = isProforma,
                                enter = expandVertically(),
                                exit = shrinkVertically()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = a2.proformaBg,
                                    border = BorderStroke(1.dp, a2.proformaAccent.copy(alpha = 0.40f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = a2.proformaAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "عرض سعر مبدئي — لا يخصم من المخزون ويمكن إدخال أي كمية أو تحويله لفاتورة نهائية لاحقاً.",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = a2.proformaFg
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Expressive Customer, Payment & Discount Card
                    item(key = "header_customer_card") {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = expressiveCardColor(),
                            tonalElevation = if (a2.isDark) 2.dp else 1.dp,
                            border = expressiveCardBorder()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ExposedDropdownMenuBox(
                                        expanded = customerExpanded,
                                        onExpandedChange = { customerExpanded = !customerExpanded },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = selectedCustomer,
                                            onValueChange = {},
                                            readOnly = true,
                                            singleLine = true,
                                            shape = RoundedCornerShape(20.dp),
                                            colors = softFieldColors,
                                            label = { Text("اسم العميل / العيادة") },
                                            trailingIcon = {
                                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerExpanded)
                                            },
                                            modifier = Modifier
                                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                                .fillMaxWidth()
                                                .testTag("sale_customer_dropdown")
                                        )
                                        ExposedDropdownMenu(
                                            expanded = customerExpanded,
                                            onDismissRequest = { customerExpanded = false }
                                        ) {
                                            customers.forEach { cust ->
                                                DropdownMenuItem(
                                                    text = { Text(cust) },
                                                    onClick = {
                                                        onSelectCustomer(cust)
                                                        customerExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    LiveFilledTonalIconButton(
                                        onClick = { showAddCustomerDialog = true },
                                        modifier = Modifier
                                            .size(52.dp)
                                            .testTag("sale_add_customer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PersonAdd,
                                            contentDescription = "إضافة عميل جديد"
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isProforma) {
                                        LiveFilterChip(
                                            selected = effectiveProformaCurrency == CurrencyCodes.SDG,
                                            onClick = { onProformaCurrencyChange(CurrencyCodes.SDG) },
                                            label = { Text("جنيه سوداني (ج.س)", fontWeight = FontWeight.Bold) },
                                            modifier = Modifier.testTag("proforma_currency_SDG")
                                        )
                                        LiveFilterChip(
                                            selected = effectiveProformaCurrency == CurrencyCodes.USD,
                                            onClick = { onProformaCurrencyChange(CurrencyCodes.USD) },
                                            label = { Text(CurrencyCodes.shortLabelAr(CurrencyCodes.USD), fontWeight = FontWeight.Bold) },
                                            modifier = Modifier.testTag("proforma_currency_USD")
                                        )
                                    } else {
                                        PaymentMethods.all.forEach { method ->
                                            LiveFilterChip(
                                                selected = paymentMethod == method,
                                                onClick = { onSelectPaymentMethod(method) },
                                                label = { Text(method, fontWeight = FontWeight.Medium) },
                                                modifier = Modifier.testTag("payment_chip_$method")
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    OutlinedTextField(
                                        value = discountText,
                                        onValueChange = onDiscountChange,
                                        label = { Text("الخصم (ج.س)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(18.dp),
                                        colors = softFieldColors,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                            imeAction = ImeAction.Done
                                        ),
                                        modifier = Modifier
                                            .width(126.dp)
                                            .testTag("sale_discount_input")
                                    )
                                }

                                if (isProforma && effectiveProformaCurrency != CurrencyCodes.SDG) {
                                    Text(
                                        text = "ستصدر الفاتورة المبدئية بـ ${CurrencyCodes.labelAr(effectiveProformaCurrency)} مع إظهار المعادل للتحويل الفوري اليوم ببنكك (${fmtNum(netTotalSdg)} ج.س).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (!isProforma && (paymentMethod == PaymentMethods.BANKAK || paymentMethod == PaymentMethods.CREDIT)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (paymentMethod == PaymentMethods.CREDIT) {
                                            OutlinedTextField(
                                                value = initialPaidText,
                                                onValueChange = onInitialPaidChange,
                                                label = { Text("مدفوع مقدماً (ج.س)") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(18.dp),
                                                colors = softFieldColors,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("sale_initial_paid_input")
                                            )
                                        }
                                        OutlinedTextField(
                                            value = bankakRefText,
                                            onValueChange = onBankakRefChange,
                                            label = { Text("رقم عملية بنكك (اختياري)") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = softFieldColors,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("sale_bankak_ref_input")
                                        )
                                    }
                                    if (paymentMethod == PaymentMethods.CREDIT) {
                                        val paidSdgVal = initialPaidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                        val remSdgVal = (netTotalSdg - paidSdgVal).coerceAtLeast(0.0)
                                        val remBaseVal = if (activeBaseRate > 0.0) remSdgVal / activeBaseRate else 0.0
                                        Text(
                                            text = if (cart.isNotEmpty()) {
                                                "المتبقي دين آجل: ${fmtCurrency(remBaseVal, normBase)} (≈ ${fmtNum(remSdgVal)} ج.س بسعر اليوم)"
                                            } else {
                                                "تُحفظ الفواتير الآجلة بـ ${CurrencyCodes.labelAr(normBase)} وتُسوّى بسعر الصرف يوم السداد."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = a2.lowStockFg,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Pill Search & In-Stock Filter Row (scrolls cleanly with list)
                    item(key = "header_search_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            LiveIconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                            }
                                        }
                                    },
                                    placeholder = { Text("ابحث بالاسم أو الكود...") },
                                    singleLine = true,
                                    shape = CircleShape,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedContainerColor = expressiveCardColor(),
                                        focusedContainerColor = expressiveCardColor(),
                                        unfocusedBorderColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sale_search_input")
                                )
                                LiveFilterChip(
                                    selected = onlyInStock,
                                    onClick = { onlyInStock = !onlyInStock },
                                    label = { Text("المتوفر") },
                                    modifier = Modifier.testTag("sale_only_instock_chip")
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الأصناف (${filteredProducts.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "اضغط على الرقم لكتابة الكمية مباشرة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // 4. Expressive Product Picker Cards
                    items(filteredProducts, key = { it.code }) { prod ->
                        val inCartQty = cart.find { it.product.code == prod.code }?.qty ?: 0
                        val remaining = prod.currentQty - inCartQty
                        val blockAdd = !isProforma && prod.currentQty == 0
                        val blockIncrement = !isProforma && remaining <= 0
                        val qtyPulse = rememberBounceScale(inCartQty)

                        // Keep card height 100% stable before & after adding items (zero layout jump / popup shift)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = when {
                                inCartQty > 0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (a2.isDark) 0.36f else 0.28f)
                                else -> expressiveCardColor()
                            },
                            tonalElevation = if (inCartQty > 0) 2.dp else 1.dp,
                            border = if (inCartQty > 0) {
                                BorderStroke(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                expressiveCardBorder()
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer
                                        ) {
                                            Text(
                                                text = prod.code,
                                                fontFamily = JakartaFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = prod.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${fmtCurrency(prod.effectiveSellUsd(safeRate), CurrencyCodes.USD)} • ${fmtNum(prod.effectiveSellSdg(safeRate))} ج.س",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "• المتوفر: ${prod.currentQty}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = if (prod.currentQty > 0) a2.inStockFg else a2.outOfStockFg
                                        )
                                    }
                                }

                                // Fixed 48.dp action row: swaps "+ إضافة" in-place with "[- qty +]" without shifting cards
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (inCartQty > 0) {
                                            "الإجمالي: ${fmtNum(prod.effectiveSellSdg(safeRate) * inCartQty)} ج.س"
                                        } else {
                                            prod.category
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (inCartQty > 0) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (inCartQty > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    )

                                    if (inCartQty == 0) {
                                        val addInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            enabled = !blockAdd,
                                            onClick = { onIncrementItem(prod) },
                                            interactionSource = addInteraction,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .livePressScale(addInteraction, 0.94f)
                                                .testTag("add_product_${prod.code}")
                                        ) {
                                            Text(
                                                text = if (blockAdd) "منتهي" else "+ إضافة",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            )
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                LiveIconButton(
                                                    onClick = { onDecrementItem(prod.code) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Remove,
                                                        contentDescription = "تقليل ${prod.name}",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                DirectQuantityInput(
                                                    quantity = inCartQty,
                                                    isProforma = false,
                                                    pulseScale = qtyPulse,
                                                    onCommitQuantity = { newQty ->
                                                        onSetItemQuantity(prod, newQty)
                                                    },
                                                    modifier = Modifier.testTag("qty_input_${prod.code}")
                                                )
                                                LiveIconButton(
                                                    enabled = !blockIncrement,
                                                    onClick = { onIncrementItem(prod) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Add,
                                                        contentDescription = "إضافة ${prod.name}",
                                                        tint = if (blockIncrement) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                        } else {
                                                            MaterialTheme.colorScheme.primary
                                                        },
                                                        modifier = Modifier.size(18.dp)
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

            // 5. Permanently Docked Compact Checkout Bar (never pops up over items while adding)
            val isProfit = netProfitUsd >= -0.005
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                color = expressiveCardColor(),
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = if (cart.isNotEmpty()) 0.35f else 0.14f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Expanded cart details — shown ONLY when the user explicitly taps the summary row or chevron
                    AnimatedVisibility(visible = cartExpanded && cart.isNotEmpty()) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = maxCartHeight)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الأصناف المضافة ($totalPieces قطعة)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = {
                                    cartExpanded = false
                                    onClearCart()
                                }) {
                                    Text("تفريغ السلة", color = a2.outOfStockFg, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            LazyColumn(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(cart, key = { it.product.code }) { item ->
                                    val itemPulse = rememberBounceScale(item.qty)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.product.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.qty} × ${fmtNum(item.product.effectiveSellSdg(safeRate))} = ${fmtNum(item.product.effectiveSellSdg(safeRate) * item.qty)} ج.س",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        DirectQuantityInput(
                                            quantity = item.qty,
                                            isProforma = false,
                                            pulseScale = itemPulse,
                                            onCommitQuantity = { newQty ->
                                                onSetItemQuantity(item.product, newQty)
                                            },
                                            modifier = Modifier.testTag("cart_qty_input_${item.product.code}")
                                        )
                                        LiveIconButton(onClick = { onRemoveItem(item.product.code) }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "حذف ${item.product.name}",
                                                tint = a2.outOfStockFg
                                            )
                                        }
                                    }
                                }
                            }
                            // Internal-only USD profit/loss strip inside expanded cart (never on customer invoice)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isProfit) a2.inStockBg else a2.outOfStockBg,
                                border = BorderStroke(
                                    1.dp,
                                    (if (isProfit) a2.inStockFg else a2.outOfStockFg).copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "داخلي فقط: تكلفة ${fmtCurrency(totalCostBase, normBase)} • بيع ${fmtCurrency(netTotalBase, normBase)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isProfit) {
                                            "ربح +${fmtCurrency(kotlin.math.abs(netProfitBase), normBase)}"
                                        } else {
                                            "خسارة -${fmtCurrency(kotlin.math.abs(netProfitBase), normBase)}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isProfit) a2.inStockFg else a2.outOfStockFg
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    // Single compact docked row (always visible — fixed height so LazyColumn never jumps)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val cartRowInteraction = remember { MutableInteractionSource() }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .livePressScale(cartRowInteraction, 0.97f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(
                                    enabled = cart.isNotEmpty(),
                                    interactionSource = cartRowInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = { cartExpanded = !cartExpanded }
                                )
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer {
                                        scaleX = cartBounce
                                        scaleY = cartBounce
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        if (cart.isNotEmpty()) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = "السلة",
                                    tint = if (cart.isNotEmpty()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (cart.isNotEmpty()) "${fmtNum(netTotalSdg)} ج.س" else "السلة فارغة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (cart.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (cart.isNotEmpty()) {
                                        val pLabel = if (isProfit) {
                                            "ربح +${fmtCurrency(kotlin.math.abs(netProfitBase), normBase)}"
                                        } else {
                                            "خسارة -${fmtCurrency(kotlin.math.abs(netProfitBase), normBase)}"
                                        }
                                        "$totalPieces قطعة • $pLabel"
                                    } else {
                                        "اضغط + إضافة لاختيار الأصناف"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cart.isNotEmpty()) {
                                        if (isProfit) a2.inStockFg else a2.outOfStockFg
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (cart.isNotEmpty()) {
                            LiveIconButton(onClick = { cartExpanded = !cartExpanded }) {
                                Icon(
                                    imageVector = Icons.Default.ExpandLess,
                                    contentDescription = if (cartExpanded) "طي السلة" else "عرض السلة",
                                    modifier = Modifier.rotate(chevronRotation)
                                )
                            }
                        }

                        val saveInteraction = remember { MutableInteractionSource() }
                        Button(
                            enabled = cart.isNotEmpty(),
                            onClick = onSaveInvoice,
                            interactionSource = saveInteraction,
                            modifier = Modifier
                                .height(48.dp)
                                .livePressScale(saveInteraction, 0.96f)
                                .testTag("save_invoice_button"),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (isProforma) Icons.Default.Description else Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isProforma) "حفظ مبدئية" else "حفظ",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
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
}

@Composable
private fun DirectQuantityInput(
    quantity: Int,
    isProforma: Boolean,
    pulseScale: Float,
    onCommitQuantity: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val a2 = LocalA2Colors.current
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    var textValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = quantity.toString(),
                selection = TextRange(quantity.toString().length)
            )
        )
    }

    // Select all once when entering focus so typing replaces the old number cleanly (e.g. 52)
    LaunchedEffect(isFocused) {
        if (isFocused) {
            val len = textValue.text.length
            if (len > 0) {
                textValue = textValue.copy(selection = TextRange(0, len))
            }
        }
    }

    // Keep text synchronized when + / - buttons or external stock clamping change quantity while unfocused
    LaunchedEffect(quantity) {
        if (!isFocused) {
            val s = quantity.toString()
            if (textValue.text != s) {
                textValue = TextFieldValue(text = s, selection = TextRange(s.length))
            }
        }
    }

    val accent = if (isProforma) a2.proformaAccent else MaterialTheme.colorScheme.primary
    val borderColor = if (isFocused) accent else MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 68.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = textValue,
            onValueChange = { incoming ->
                val digitsOnly = incoming.text.filter { it.isDigit() }.take(5)
                textValue = incoming.copy(text = digitsOnly)
                val parsed = digitsOnly.toIntOrNull()
                if (parsed != null && parsed > 0) {
                    onCommitQuantity(parsed)
                }
            },
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = JakartaFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(accent),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    val parsed = textValue.text.toIntOrNull()
                    if (parsed == null || parsed <= 0) {
                        onCommitQuantity(0)
                    } else {
                        onCommitQuantity(parsed)
                    }
                    focusManager.clearFocus()
                }
            ),
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .width(70.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(
                    width = if (isFocused) 1.8.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(14.dp)
                )
                .onFocusChanged { focusState ->
                    val lostFocus = !focusState.isFocused && isFocused
                    isFocused = focusState.isFocused
                    if (lostFocus) {
                        val parsed = textValue.text.toIntOrNull()
                        if (parsed == null) {
                            val s = quantity.toString()
                            textValue = TextFieldValue(s, TextRange(s.length))
                        } else if (parsed != quantity) {
                            onCommitQuantity(parsed)
                        }
                    }
                },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (textValue.text.isEmpty()) {
                        Text(
                            text = "0",
                            fontFamily = JakartaFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
private fun InvoiceModeSegment(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    activeBg: Color,
    activeFg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "mode_segment_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "mode_segment_bg"
    )
    val iconBounce = rememberBounceScale(selected)

    Surface(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = CircleShape,
        color = bgColor,
        shadowElevation = if (selected) 3.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = if (selected) iconBounce else 1f
                        scaleY = if (selected) iconBounce else 1f
                    }
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (selected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
