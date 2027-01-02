package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyCodes
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.Product
import com.example.data.fmtCurrency
import com.example.data.fmtNum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.LiveIconButton
import com.example.ui.components.ShippingCostUpdate
import com.example.ui.components.ShippingDistributionDialog
import com.example.ui.components.StockStatusPill
import com.example.ui.components.expressiveCardBorder
import com.example.ui.components.expressiveCardColor
import com.example.ui.components.livePressScale
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors
import java.util.Locale

@Composable
fun InventoryScreen(
    products: List<Product>,
    exchangeRate: Double,
    egpExchangeRate: Double = DEFAULT_EGP_RATE,
    baseCurrency: String = CurrencyCodes.USD,
    expiryAlertDays: Int = com.example.data.DEFAULT_EXPIRY_ALERT_DAYS,
    statusFilter: String,
    isCeo: Boolean = true,
    onStatusFilterChange: (String) -> Unit,
    onSaveProduct: (
        code: String,
        name: String,
        category: String,
        manualQty: Int,
        reorderLevel: Int,
        costUsd: Double,
        sellUsd: Double,
        costCurrency: String,
        costAmount: Double,
        sellSdgOverride: Double?,
        expiryDate: String
    ) -> Unit,
    onQuickRestock: (Product, Int) -> Unit,
    onDeleteProduct: (Product) -> Unit = {},
    onApplyShippingCosts: (List<ShippingCostUpdate>) -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var addingNew by remember { mutableStateOf(false) }
    var showShippingDialog by remember { mutableStateOf(false) }

    val categories = remember(products) {
        listOf("الكل") + products.map { it.category }.distinct().sorted()
    }

    val statusCounts = remember(products, expiryAlertDays) {
        mapOf(
            Product.STATUS_ALL to products.size,
            Product.STATUS_IN to products.count { it.stockStatus == Product.STATUS_IN },
            Product.STATUS_LOW to products.count { it.stockStatus == Product.STATUS_LOW },
            Product.STATUS_OUT to products.count { it.stockStatus == Product.STATUS_OUT },
            Product.STATUS_EXPIRING_SOON to products.count { it.expiryStatus(expiryAlertDays) == com.example.data.ExpiryStatus.EXPIRING_SOON },
            Product.STATUS_EXPIRED to products.count { it.expiryStatus(expiryAlertDays) == com.example.data.ExpiryStatus.EXPIRED }
        )
    }

    val filtered = remember(products, search, statusFilter, selectedCategory, expiryAlertDays) {
        products.filter { p ->
            val matchesSearch = search.isBlank() ||
                p.name.contains(search, ignoreCase = true) ||
                p.code.contains(search, ignoreCase = true) ||
                p.category.contains(search, ignoreCase = true)
            val matchesStatus = when (statusFilter) {
                Product.STATUS_ALL -> true
                Product.STATUS_EXPIRING_SOON -> p.expiryStatus(expiryAlertDays) == com.example.data.ExpiryStatus.EXPIRING_SOON
                Product.STATUS_EXPIRED -> p.expiryStatus(expiryAlertDays) == com.example.data.ExpiryStatus.EXPIRED
                else -> p.stockStatus == statusFilter
            }
            val matchesCategory = selectedCategory == "الكل" || p.category == selectedCategory
            matchesSearch && matchesStatus && matchesCategory
        }
    }

    val listState = rememberLazyListState()
    val fabInteraction = remember { MutableInteractionSource() }
    val fabPressed by fabInteraction.collectIsPressedAsState()
    val fabIconRotation by animateFloatAsState(
        targetValue = if (fabPressed) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fab_icon_rotation"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(11.dp),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            item(key = "inv_search") {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث") },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            LiveIconButton(onClick = { search = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    placeholder = { Text("بحث في المخزون بالاسم، الكود، أو الفئة...") },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = expressiveCardColor(),
                        focusedContainerColor = expressiveCardColor(),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inventory_search_input")
                )
            }

            if (isCeo && products.isNotEmpty()) {
                item(key = "inv_shipping_action") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        FilledTonalButton(
                            onClick = { showShippingDialog = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("inventory_shipping_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalShipping,
                                contentDescription = "توزيع تكلفة الشحن",
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(
                                text = "توزيع الشحن على الأصناف",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            item(key = "inv_status_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statuses = listOf(
                        Product.STATUS_ALL,
                        Product.STATUS_IN,
                        Product.STATUS_LOW,
                        Product.STATUS_OUT,
                        Product.STATUS_EXPIRING_SOON,
                        Product.STATUS_EXPIRED
                    )
                    items(statuses, key = { it }) { st ->
                        val count = statusCounts[st] ?: 0
                        LiveFilterChip(
                            selected = statusFilter == st,
                            onClick = { onStatusFilterChange(st) },
                            label = { Text("$st ($count)", fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("inventory_status_chip_$st")
                        )
                    }
                }
            }

            item(key = "inv_category_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it }) { cat ->
                        LiveFilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = cat,
                                    fontFamily = if (cat == "الكل") MaterialTheme.typography.labelMedium.fontFamily else JakartaFontFamily,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "inv_empty") {
                    EmptyStateCard(
                        icon = Icons.Default.Inventory2,
                        title = "لا توجد أصناف مطابقة",
                        description = "جرّب تعديل كلمة البحث أو إعادة ضبط الفلاتر لعرض جميع الأصناف.",
                        actionLabel = "إعادة ضبط الفلاتر",
                        onAction = {
                            search = ""
                            onStatusFilterChange(Product.STATUS_ALL)
                            selectedCategory = "الكل"
                        },
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            } else {
                items(filtered, key = { it.code }) { prod ->
                    InventoryProductCard(
                        product = prod,
                        exchangeRate = exchangeRate,
                        egpExchangeRate = egpExchangeRate,
                        baseCurrency = baseCurrency,
                        expiryAlertDays = expiryAlertDays,
                        isCeo = isCeo,
                        onClick = { if (isCeo) editingProduct = prod }
                    )
                }
            }
        }

        if (isCeo) {
            ExtendedFloatingActionButton(
                onClick = { addingNew = true },
                interactionSource = fabInteraction,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "إضافة صنف جديد",
                        modifier = Modifier.graphicsLayer { rotationZ = fabIconRotation }
                    )
                },
                text = { Text("صنف جديد", fontWeight = FontWeight.Bold) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .livePressScale(fabInteraction, 0.92f)
                    .testTag("inventory_add_product_fab")
            )
        }
    }

    if (isCeo && (editingProduct != null || addingNew)) {
        val nextCode = remember(products.size) {
            val maxNum = products.mapNotNull {
                it.code.removePrefix("A2-").toIntOrNull()
            }.maxOrNull() ?: products.size
            String.format(Locale.US, "A2-%03d", maxNum + 1)
        }
        ProductEditDialog(
            product = editingProduct,
            suggestedCode = nextCode,
            exchangeRate = exchangeRate,
            egpExchangeRate = egpExchangeRate,
            baseCurrency = baseCurrency,
            existingCategories = categories.filter { it != "الكل" },
            onDismiss = {
                editingProduct = null
                addingNew = false
            },
            onQuickRestock = { units ->
                editingProduct?.let { onQuickRestock(it, units) }
                editingProduct = null
            },
            onSave = { code, name, cat, qty, reorder, costUsd, sellUsd, costCurr, costAmt, sellSdgOvr, expiry ->
                onSaveProduct(code, name, cat, qty, reorder, costUsd, sellUsd, costCurr, costAmt, sellSdgOvr, expiry)
                editingProduct = null
                addingNew = false
            },
            onDelete = { prod ->
                onDeleteProduct(prod)
                editingProduct = null
            }
        )
    }

    if (isCeo && showShippingDialog) {
        ShippingDistributionDialog(
            products = products,
            exchangeRate = exchangeRate,
            egpExchangeRate = egpExchangeRate,
            baseCurrency = baseCurrency,
            onDismiss = { showShippingDialog = false },
            onApply = { updates ->
                onApplyShippingCosts(updates)
                showShippingDialog = false
            }
        )
    }
}

@Composable
private fun InventoryProductCard(
    product: Product,
    exchangeRate: Double,
    egpExchangeRate: Double,
    baseCurrency: String,
    expiryAlertDays: Int,
    isCeo: Boolean,
    onClick: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val normBase = CurrencyCodes.normalizeForeign(baseCurrency)
    val costCurrency = CurrencyCodes.normalizeForeign(product.costCurrency)
    val costAmt = product.costAmount
    val costSdg = product.costInSdg(exchangeRate, egpExchangeRate)
    val sellSdg = product.sellInSdg(exchangeRate)
    val sellInBase = if (normBase == CurrencyCodes.EGP && egpExchangeRate > 0.0) {
        sellSdg / egpExchangeRate
    } else {
        product.effectiveSellUsd(exchangeRate)
    }
    val unitProfitSdg = product.unitProfitInSdg(exchangeRate, egpExchangeRate)
    val baseRate = CurrencyCodes.rateFor(normBase, exchangeRate, egpExchangeRate)
    val unitProfitBase = if (baseRate > 0.0) unitProfitSdg / baseRate else 0.0
    val cardShape = RoundedCornerShape(26.dp)

    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCeo) {
                    Modifier
                        .livePressScale(cardInteraction, 0.97f)
                        .clip(cardShape)
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                } else Modifier
            )
            .testTag("inventory_card_${product.code}"),
        shape = cardShape,
        color = expressiveCardColor(),
        tonalElevation = if (a2.isDark) 2.dp else 1.dp,
        shadowElevation = if (a2.isDark) 0.dp else 1.dp,
        border = expressiveCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = product.code,
                            fontFamily = JakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = product.category,
                            fontFamily = JakartaFontFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StockStatusPill(status = product.stockStatus)
            }

            val expiryStatus = product.expiryStatus(expiryAlertDays)
            val daysLeft = product.daysUntilExpiry()
            if (expiryStatus != com.example.data.ExpiryStatus.NONE && daysLeft != null) {
                val (expBg, expFg, expLabel) = when (expiryStatus) {
                    com.example.data.ExpiryStatus.EXPIRED -> Triple(
                        a2.outOfStockBg,
                        a2.outOfStockFg,
                        "منتهي الصلاحية منذ ${kotlin.math.abs(daysLeft)} يوم (${product.normalizedExpiryDate})"
                    )
                    com.example.data.ExpiryStatus.EXPIRING_SOON -> Triple(
                        a2.lowStockBg,
                        a2.lowStockFg,
                        if (daysLeft == 0) "ينتهي اليوم (${product.normalizedExpiryDate})"
                        else "ينتهي خلال $daysLeft يوم (${product.normalizedExpiryDate})"
                    )
                    else -> Triple(
                        a2.inStockBg,
                        a2.inStockFg,
                        "صالح حتى ${product.normalizedExpiryDate}"
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = expBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Event,
                            contentDescription = "تاريخ الصلاحية",
                            tint = expFg,
                            modifier = Modifier.height(14.dp)
                        )
                        Text(
                            text = expLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = expFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "الحالي: ${product.currentQty}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "مدخل: ${product.manualQty}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "مباع: ${product.soldQty}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "البيع: ${fmtNum(sellSdg)} ج.س",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isCeo) {
                        Text(
                            text = "التكلفة: ${fmtNum(costSdg)} ج.س",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "داخلي: بيع ${fmtCurrency(sellInBase, normBase)} • تكلفة ${fmtCurrency(costAmt, costCurrency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    }
                }
                if (isCeo) {
                    val isProfit = unitProfitSdg >= 0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isProfit) a2.inStockBg else a2.outOfStockBg
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = if (isProfit) "ربح القطعة (داخلي)" else "خسارة القطعة (داخلي)",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (isProfit) a2.inStockFg else a2.outOfStockFg).copy(alpha = 0.85f)
                            )
                            Text(
                                text = fmtCurrency(unitProfitBase, normBase),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isProfit) a2.inStockFg else a2.outOfStockFg
                            )
                            Text(
                                text = "${fmtNum(unitProfitSdg)} ج.س",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (isProfit) a2.inStockFg else a2.outOfStockFg).copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private val DENTAL_CATEGORIES = listOf(
    "Restorative",
    "Prosthodontics",
    "Periodontics",
    "Endodontics",
    "Surgery",
    "Orthodontics",
    "Preventive",
    "Pedodontics",
    "Sterilization",
    "General"
)

private fun autoClassifyDentalCategory(name: String): String? {
    val n = name.trim().lowercase()
    if (n.length < 3) return null
    return when {
        listOf("endo", "k-file", "h-file", "rotary", "gutta", "paper point", "sealer", "mta", "dycal", "edta", "eugenol", "apex", "gates", "spreader", "pulp", "canal", "fiber post", "metal post", "farmacrosol", "calcium hydroxide", "zoe").any { it in n } -> "Endodontics"
        listOf("surg", "forcep", "elevator", "scalpel", "blade", "suture", "needle", "syringe", "anesthes", "lidoc", "mepivac", "articain", "hemosta", "bone", "implant", "extraction", "chisel").any { it in n } -> "Surgery"
        listOf("prostho", "crown", "bridge", "impression", "alginate", "silicone", "putty", "denture", "acrylic", "bite", "wax", "tray", "cement", "temporary", "temp ").any { it in n } -> "Prosthodontics"
        listOf("perio", "scaler", "curette", "probe", "gingiv", "chlorhex", "retraction", "flap", "ultrasonic").any { it in n } -> "Periodontics"
        listOf("ortho", "bracket", "archwire", "wire", "ligature", "elastic", "molar band", "retainer").any { it in n } -> "Orthodontics"
        listOf("composite", "flowable", "bond", "etch", "gic", "glass ionomer", "matrix", "wedge", "polish", "strip", "disc", "core", "rubber dam", "amalgam", "varnish").any { it in n } -> "Restorative"
        listOf("steril", "autoclave", "pouch", "glove", "mask", "bib", "suction", "disinfect", "gauze", "cotton", "saliva ejector").any { it in n } -> "Sterilization"
        listOf("fluoride", "sealant", "prophy", "brushing", "prevent").any { it in n } -> "Preventive"
        listOf("pedo", "ssc", "stainless steel crown", "pulpotomy").any { it in n } -> "Pedodontics"
        else -> null
    }
}

private fun formatEditableDecimal(value: Double): String {
    if (value == 0.0) return ""
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditDialog(
    product: Product?,
    suggestedCode: String,
    exchangeRate: Double,
    egpExchangeRate: Double,
    baseCurrency: String,
    existingCategories: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onQuickRestock: (Int) -> Unit,
    onSave: (
        code: String,
        name: String,
        category: String,
        manualQty: Int,
        reorderLevel: Int,
        costUsd: Double,
        sellUsd: Double,
        costCurrency: String,
        costAmount: Double,
        sellSdgOverride: Double?,
        expiryDate: String
    ) -> Unit,
    onDelete: (Product) -> Unit
) {
    val a2 = LocalA2Colors.current
    var code by remember { mutableStateOf(product?.code ?: suggestedCode) }
    var name by remember { mutableStateOf(product?.name ?: "") }
    var cat by remember { mutableStateOf(product?.category?.ifBlank { "Restorative" } ?: "Restorative") }
    var catManuallySelected by remember { mutableStateOf(product != null) }
    var catDropdownExpanded by remember { mutableStateOf(false) }
    val categoryOptions = remember(existingCategories, cat) {
        (DENTAL_CATEGORIES + existingCategories + listOf(cat))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    var qty by remember { mutableStateOf((product?.manualQty ?: 0).toString()) }
    val preservedReorder = product?.reorderLevel ?: 2
    val safeUsdRate = if (exchangeRate > 0.0) exchangeRate else 1.0
    val safeEgpRate = if (egpExchangeRate > 0.0) egpExchangeRate else DEFAULT_EGP_RATE
    var costCurrency by remember(product?.code, baseCurrency) {
        mutableStateOf(
            if (product != null) CurrencyCodes.normalizeForeign(product.costCurrency)
            else CurrencyCodes.normalizeForeign(baseCurrency)
        )
    }
    var costAmtText by remember(product?.code) {
        val initAmt = product?.costAmount ?: 0.0
        mutableStateOf(formatEditableDecimal(initAmt))
    }
    var sellSdgText by remember(product?.code) {
        val initSdg = (product?.sellInSdg(safeUsdRate) ?: 0.0)
        mutableStateOf(if (initSdg == 0.0) "" else fmtNum(initSdg).replace(",", ""))
    }
    var expiryDate by remember(product?.code) { mutableStateOf(product?.normalizedExpiryDate.orEmpty()) }
    var showExpiryPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val activeCostRate = CurrencyCodes.rateFor(costCurrency, safeUsdRate, safeEgpRate)
    val previewCostAmt = costAmtText.replace(",", "").toDoubleOrNull() ?: 0.0
    val previewCostSdg = previewCostAmt * activeCostRate
    val previewCostUsd = if (safeUsdRate > 0.0) previewCostSdg / safeUsdRate else 0.0
    val previewSellSdg = sellSdgText.replace(",", "").toDoubleOrNull() ?: 0.0
    val previewSellUsd = if (safeUsdRate > 0.0) previewSellSdg / safeUsdRate else 0.0
    val previewSellInCostCurr = if (activeCostRate > 0.0) previewSellSdg / activeCostRate else 0.0
    val previewProfitSdg = previewSellSdg - previewCostSdg
    val previewProfitInCostCurr = previewSellInCostCurr - previewCostAmt

    val fieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        unfocusedBorderColor = Color.Transparent
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = if (product == null) "إضافة صنف جديد" else "تعديل ${product.name}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (product != null) {
                    Text(
                        text = "توريد سريع للمخزون (الحالي: ${product.currentQty}):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 5, 10).forEach { delta ->
                            FilledTonalButton(
                                onClick = { onQuickRestock(delta) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text("+$delta", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }

                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    enabled = product == null,
                    label = { Text("كود الصنف") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { newName ->
                        name = newName
                        if (!catManuallySelected) {
                            autoClassifyDentalCategory(newName)?.let { cat = it }
                        }
                    },
                    label = { Text("اسم الصنف") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = catDropdownExpanded,
                    onExpandedChange = { catDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = cat,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("نوع / تصنيف المادة") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = catDropdownExpanded)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("product_category_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = catDropdownExpanded,
                        onDismissRequest = { catDropdownExpanded = false }
                    ) {
                        categoryOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option,
                                        fontWeight = if (option == cat) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    cat = option
                                    catManuallySelected = true
                                    catDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it },
                    label = { Text("إجمالي الكمية المدخلة (يُخصم منها المباع)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "عملة التكلفة:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CurrencyCodes.foreignChoices.forEach { codeChoice ->
                        LiveFilterChip(
                            selected = costCurrency == codeChoice,
                            onClick = { costCurrency = codeChoice },
                            label = {
                                Text(
                                    text = CurrencyCodes.shortLabelAr(codeChoice),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.testTag("product_cost_currency_$codeChoice")
                        )
                    }
                }
                OutlinedTextField(
                    value = costAmtText,
                    onValueChange = { costAmtText = it },
                    label = { Text("سعر التكلفة (${CurrencyCodes.symbol(costCurrency)})") },
                    prefix = { Text(CurrencyCodes.symbol(costCurrency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_cost_usd_input")
                )
                OutlinedTextField(
                    value = sellSdgText,
                    onValueChange = { sellSdgText = it },
                    label = { Text("سعر البيع للعميل (ج.س)") },
                    suffix = { Text("ج.س") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_sell_sdg_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("تاريخ انتهاء الصلاحية (اختياري)") },
                        placeholder = { Text("YYYY-MM-DD") },
                        leadingIcon = {
                            Icon(Icons.Default.Event, contentDescription = "تاريخ الصلاحية")
                        },
                        trailingIcon = {
                            if (expiryDate.isNotBlank()) {
                                LiveIconButton(
                                    onClick = { expiryDate = "" },
                                    modifier = Modifier.testTag("product_expiry_clear_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "مسح التاريخ")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showExpiryPicker = true }
                            .testTag("product_expiry_input")
                    )
                    FilledTonalButton(
                        onClick = { showExpiryPicker = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("product_expiry_pick_button")
                    ) {
                        Text(if (expiryDate.isBlank()) "اختيار" else "تغيير", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(2.dp))
                val isProfit = previewProfitSdg >= 0.0
                val statusFg = if (isProfit) a2.inStockFg else a2.outOfStockFg
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isProfit) a2.inStockBg else a2.outOfStockBg
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "حساب داخلي (1 ${CurrencyCodes.symbol(costCurrency)} = ${fmtNum(activeCostRate)} ج.س) — لا يظهر للعميل",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "التكلفة: ${fmtCurrency(previewCostAmt, costCurrency)} (${fmtNum(previewCostSdg)} ج.س) • البيع: ${fmtCurrency(previewSellInCostCurr, costCurrency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusFg
                        )
                        Text(
                            text = "${if (isProfit) "ربح القطعة" else "خسارة القطعة"}: ${fmtCurrency(previewProfitInCostCurr, costCurrency)} (${fmtNum(previewProfitSdg)} ج.س)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusFg
                        )
                    }
                }
                if (product != null) {
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = a2.outOfStockFg
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            a2.outOfStockFg.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_product_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف الصنف",
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text("حذف الصنف", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isNotBlank() && name.isNotBlank()) {
                        onSave(
                            code.trim(),
                            name.trim(),
                            cat.trim().ifEmpty { "General" },
                            qty.toIntOrNull() ?: 0,
                            preservedReorder,
                            previewCostUsd,
                            previewSellUsd,
                            costCurrency,
                            previewCostAmt,
                            if (previewSellSdg > 0.0) previewSellSdg else null,
                            expiryDate
                        )
                    }
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp)
            ) { Text("حفظ", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

    if (showExpiryPicker) {
        val initialMillis = remember(expiryDate) {
            com.example.data.ExpiryDateUtils.parseToUtcMillis(expiryDate)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showExpiryPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            expiryDate = com.example.data.ExpiryDateUtils.formatMillis(millis)
                        }
                        showExpiryPicker = false
                    }
                ) { Text("تأكيد", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryPicker = false }) { Text("إلغاء") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && product != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("تأكيد حذف الصنف", fontWeight = FontWeight.Bold) },
            text = {
                Text("هل أنت متأكد من حذف الصنف ${product.name} نهائياً؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(product)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = a2.outOfStockFg,
                        contentColor = Color.White
                    ),
                    shape = CircleShape,
                    modifier = Modifier.testTag("confirm_delete_product_button")
                ) { Text("حذف نهائي", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }
}
