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
import com.example.data.InvoiceTypes
import com.example.data.PaymentMethods
import com.example.data.Product
import com.example.data.fmtNum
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
    invoiceType: String,
    selectedCustomer: String,
    paymentMethod: String,
    discountText: String,
    initialPaidText: String = "",
    bankakRefText: String = "",
    cart: List<CartItem>,
    onInvoiceTypeChange: (String) -> Unit,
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
    val subtotalUsd = cart.sumOf { it.product.effectiveSellUsd(safeRate) * it.qty }
    val subtotalSdg = subtotalUsd * safeRate
    val discountSdg = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discountUsd = discountSdg / safeRate
    val netTotalSdg = (subtotalSdg - discountSdg).coerceAtLeast(0.0)
    val netTotalUsd = (subtotalUsd - discountUsd).coerceAtLeast(0.0)
    val totalCostUsd = cart.sumOf { it.product.effectiveCostUsd * it.qty }
    val netProfitUsd = netTotalUsd - totalCostUsd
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
                                    PaymentMethods.all.forEach { method ->
                                        LiveFilterChip(
                                            selected = paymentMethod == method,
                                            onClick = { onSelectPaymentMethod(method) },
                                            label = { Text(method, fontWeight = FontWeight.Medium) },
                                            modifier = Modifier.testTag("payment_chip_$method")
                                        )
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

                                if (paymentMethod == PaymentMethods.BANKAK || paymentMethod == PaymentMethods.CREDIT) {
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
                                        Text(
                                            text = if (cart.isNotEmpty()) {
                                                "المتبقي على العميل: ${fmtNum(remSdgVal)} ج.س (داخلياً: ${com.example.data.fmtUsd(remSdgVal / safeRate)})"
                                            } else {
                                                "يُعرض الرصيد للعميل بالجنيه السوداني، ويُحفظ المعادل داخلياً لحساب الشركة."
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

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = when {
                                inCartQty > 0 && isProforma -> a2.proformaBg.copy(alpha = if (a2.isDark) 0.55f else 0.42f)
                                inCartQty > 0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (a2.isDark) 0.36f else 0.34f)
                                else -> expressiveCardColor()
                            },
                            tonalElevation = if (inCartQty > 0) 3.dp else 1.dp,
                            border = if (inCartQty > 0) {
                                BorderStroke(
                                    width = 1.5.dp,
                                    color = if (isProforma) a2.proformaAccent else MaterialTheme.colorScheme.primary
                                )
                            } else {
                                expressiveCardBorder()
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${fmtNum(prod.effectiveSellSdg(safeRate))} ج.س",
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

                                    Spacer(Modifier.width(8.dp))

                                    if (inCartQty == 0) {
                                        val addInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            enabled = !blockAdd,
                                            onClick = { onIncrementItem(prod) },
                                            interactionSource = addInteraction,
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isProforma) a2.proformaAccent else MaterialTheme.colorScheme.primary,
                                                contentColor = if (isProforma) a2.onBrandAccentContainer else MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .livePressScale(addInteraction, 0.92f)
                                                .testTag("add_product_${prod.code}")
                                        ) {
                                            Text(
                                                text = if (blockAdd) "منتهي" else "+ إضافة",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Direct keyboard numeric quantity row (shown when item is in cart)
                                AnimatedVisibility(
                                    visible = inCartQty > 0,
                                    enter = expandVertically(),
                                    exit = shrinkVertically()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "الإجمالي: ${fmtNum(prod.effectiveSellSdg(safeRate) * inCartQty)} ج.س",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isProforma) a2.proformaAccent else MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            LiveFilledTonalIconButton(
                                                onClick = { onDecrementItem(prod.code) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Remove,
                                                    contentDescription = "تقليل ${prod.name}",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            DirectQuantityInput(
                                                quantity = inCartQty,
                                                isProforma = isProforma,
                                                pulseScale = qtyPulse,
                                                onCommitQuantity = { newQty ->
                                                    onSetItemQuantity(prod, newQty)
                                                },
                                                modifier = Modifier.testTag("qty_input_${prod.code}")
                                            )
                                            LiveFilledIconButton(
                                                enabled = !blockIncrement,
                                                onClick = { onIncrementItem(prod) },
                                                colors = IconButtonDefaults.filledIconButtonColors(
                                                    containerColor = if (isProforma) a2.proformaAccent else MaterialTheme.colorScheme.primary,
                                                    contentColor = if (isProforma) a2.onBrandAccentContainer else MaterialTheme.colorScheme.onPrimary
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = "إضافة ${prod.name}",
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

            // 5. Expressive Detached Bottom Checkout Dock (SDG primary for customers + internal USD profit/loss)
            AnimatedVisibility(
                visible = cart.isNotEmpty(),
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = expressiveCardColor(),
                    tonalElevation = 4.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(
                        1.dp,
                        if (isProforma) a2.proformaAccent.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.primary.copy(alpha = if (a2.isDark) 0.28f else 0.16f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                        interactionSource = cartRowInteraction,
                                        indication = androidx.compose.material3.ripple(),
                                        onClick = { cartExpanded = !cartExpanded }
                                    )
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .graphicsLayer {
                                            scaleX = cartBounce
                                            scaleY = cartBounce
                                        }
                                        .clip(CircleShape)
                                        .background(
                                            if (isProforma) a2.proformaBg else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ShoppingCart,
                                        contentDescription = "السلة",
                                        tint = if (isProforma) a2.proformaAccent else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${fmtNum(netTotalSdg)} ج.س",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (discountSdg > 0.0) {
                                            "$totalPieces قطعة • خصم ${fmtNum(discountSdg)} ج.س"
                                        } else {
                                            "$totalPieces قطعة • تسعيرة العميل بالجنيه السوداني"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(onClick = onClearCart) {
                                Text("تفريغ", color = a2.outOfStockFg, fontWeight = FontWeight.SemiBold)
                            }
                            LiveIconButton(onClick = { cartExpanded = !cartExpanded }) {
                                Icon(
                                    imageVector = Icons.Default.ExpandLess,
                                    contentDescription = if (cartExpanded) "طي السلة" else "عرض السلة",
                                    modifier = Modifier.rotate(chevronRotation)
                                )
                            }
                        }

                        AnimatedVisibility(visible = cartExpanded) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.heightIn(max = maxCartHeight)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                                isProforma = isProforma,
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
                            }
                        }

                        // Internal-only USD profit/loss strip (never shown on customer invoice/PDF/WhatsApp)
                        val isProfit = netProfitUsd >= -0.005
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isProfit) a2.inStockBg else a2.outOfStockBg,
                            border = BorderStroke(
                                1.dp,
                                (if (isProfit) a2.inStockFg else a2.outOfStockFg).copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "حساب داخلي للشركة فقط (لا يظهر في الفاتورة)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isProfit) a2.inStockFg else a2.outOfStockFg
                                    )
                                    Text(
                                        text = "بسعر ${fmtNum(safeRate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "التكلفة: ${com.example.data.fmtUsd(totalCostUsd)} • البيع: ${com.example.data.fmtUsd(netTotalUsd)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JakartaFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isProfit) {
                                            "ربح: +${com.example.data.fmtUsd(kotlin.math.abs(netProfitUsd))}"
                                        } else {
                                            "خسارة: -${com.example.data.fmtUsd(kotlin.math.abs(netProfitUsd))}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JakartaFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isProfit) a2.inStockFg else a2.outOfStockFg
                                    )
                                }
                            }
                        }

                        val saveInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onSaveInvoice,
                            interactionSource = saveInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .livePressScale(saveInteraction, 0.96f)
                                .testTag("save_invoice_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isProforma) a2.brandAccentBright else MaterialTheme.colorScheme.primary,
                                contentColor = if (isProforma) a2.onBrandAccentContainer else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (isProforma) Icons.Default.Description else Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isProforma) {
                                    "حفظ مبدئية (${fmtNum(netTotalSdg)} ج.س)"
                                } else {
                                    "حفظ الفاتورة (${fmtNum(netTotalSdg)} ج.س)"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        val dlgFocus = LocalFocusManager.current
        val dlgKeyboard = LocalSoftwareKeyboardController.current
        fun submitDlg() {
            if (name.isNotBlank()) {
                onAddCustomer(name.trim(), phone.trim())
                dlgFocus.clearFocus()
                dlgKeyboard?.hide()
                showAddCustomerDialog = false
            }
        }
        AlertDialog(
            onDismissRequest = {
                dlgFocus.clearFocus()
                dlgKeyboard?.hide()
                showAddCustomerDialog = false
            },
            modifier = Modifier.imePadding(),
            shape = RoundedCornerShape(28.dp),
            title = { Text("إضافة عميل جديد", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم الطبيب أو المركز") },
                        singleLine = true,
                        shape = CircleShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = softFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("رقم واتساب (اختياري • 09...)") },
                        singleLine = true,
                        shape = CircleShape,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitDlg() }),
                        colors = softFieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    onClick = { submitDlg() }
                ) { Text("حفظ", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dlgFocus.clearFocus()
                        dlgKeyboard?.hide()
                        showAddCustomerDialog = false
                    }
                ) { Text("إلغاء") }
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
