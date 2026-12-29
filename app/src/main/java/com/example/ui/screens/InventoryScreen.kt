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
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.Product
import com.example.data.fmtNum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.LiveIconButton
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
    statusFilter: String,
    isCeo: Boolean = true,
    onStatusFilterChange: (String) -> Unit,
    onSaveProduct: (String, String, String, Int, Int, Double, Double) -> Unit,
    onQuickRestock: (Product, Int) -> Unit,
    onDeleteProduct: (Product) -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var addingNew by remember { mutableStateOf(false) }

    val categories = remember(products) {
        listOf("الكل") + products.map { it.category }.distinct().sorted()
    }

    val statusCounts = remember(products) {
        mapOf(
            Product.STATUS_ALL to products.size,
            Product.STATUS_IN to products.count { it.stockStatus == Product.STATUS_IN },
            Product.STATUS_LOW to products.count { it.stockStatus == Product.STATUS_LOW },
            Product.STATUS_OUT to products.count { it.stockStatus == Product.STATUS_OUT }
        )
    }

    val filtered = remember(products, search, statusFilter, selectedCategory) {
        products.filter { p ->
            val matchesSearch = search.isBlank() ||
                p.name.contains(search, ignoreCase = true) ||
                p.code.contains(search, ignoreCase = true) ||
                p.category.contains(search, ignoreCase = true)
            val matchesStatus = statusFilter == Product.STATUS_ALL || p.stockStatus == statusFilter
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

            item(key = "inv_status_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statuses = listOf(
                        Product.STATUS_ALL,
                        Product.STATUS_IN,
                        Product.STATUS_LOW,
                        Product.STATUS_OUT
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
            onDismiss = {
                editingProduct = null
                addingNew = false
            },
            onQuickRestock = { units ->
                editingProduct?.let { onQuickRestock(it, units) }
                editingProduct = null
            },
            onSave = { code, name, cat, qty, reorder, egp, sdg ->
                onSaveProduct(code, name, cat, qty, reorder, egp, sdg)
                editingProduct = null
                addingNew = false
            },
            onDelete = { prod ->
                onDeleteProduct(prod)
                editingProduct = null
            }
        )
    }
}

@Composable
private fun InventoryProductCard(
    product: Product,
    exchangeRate: Double,
    isCeo: Boolean,
    onClick: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val costUsd = product.effectiveCostUsd
    val sellUsd = product.effectiveSellUsd(exchangeRate)
    val sellSdg = product.effectiveSellSdg(exchangeRate)
    val unitProfitUsd = product.unitProfitUsd(exchangeRate)
    val unitProfitSdg = product.unitProfitSdg(exchangeRate)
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
                    Text(
                        text = "حد الطلب: ${product.reorderLevel}",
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
                            text = "التكلفة: ${fmtNum(costUsd * exchangeRate)} ج.س",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "داخلي: بيع ${com.example.data.fmtUsd(sellUsd)} • تكلفة ${com.example.data.fmtUsd(costUsd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        )
                    }
                }
                if (isCeo) {
                    val isProfit = unitProfitUsd >= 0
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
                                text = com.example.data.fmtUsd(unitProfitUsd),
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

@Composable
private fun ProductEditDialog(
    product: Product?,
    suggestedCode: String,
    exchangeRate: Double,
    onDismiss: () -> Unit,
    onQuickRestock: (Int) -> Unit,
    onSave: (String, String, String, Int, Int, Double, Double) -> Unit,
    onDelete: (Product) -> Unit
) {
    val a2 = LocalA2Colors.current
    var code by remember { mutableStateOf(product?.code ?: suggestedCode) }
    var name by remember { mutableStateOf(product?.name ?: "") }
    var cat by remember { mutableStateOf(product?.category ?: "Restorative") }
    var qty by remember { mutableStateOf((product?.manualQty ?: 0).toString()) }
    var reorder by remember { mutableStateOf((product?.reorderLevel ?: 2).toString()) }
    val safeRate = if (exchangeRate > 0.0) exchangeRate else 1.0
    var costSdgText by remember {
        val initSdg = (product?.effectiveCostUsd ?: 0.0) * safeRate
        mutableStateOf(if (initSdg == 0.0) "" else fmtNum(initSdg).replace(",", ""))
    }
    var sellSdgText by remember {
        val initSdg = (product?.effectiveSellUsd(safeRate) ?: 0.0) * safeRate
        mutableStateOf(if (initSdg == 0.0) "" else fmtNum(initSdg).replace(",", ""))
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val previewCostSdg = costSdgText.replace(",", "").toDoubleOrNull() ?: 0.0
    val previewSellSdg = sellSdgText.replace(",", "").toDoubleOrNull() ?: 0.0
    val previewCostUsd = previewCostSdg / safeRate
    val previewSellUsd = previewSellSdg / safeRate
    val previewProfitUsd = previewSellUsd - previewCostUsd
    val previewProfitSdg = previewSellSdg - previewCostSdg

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
                    onValueChange = { name = it },
                    label = { Text("اسم الصنف") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cat,
                    onValueChange = { cat = it },
                    label = { Text("الفئة") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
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
                OutlinedTextField(
                    value = reorder,
                    onValueChange = { reorder = it },
                    label = { Text("حد إعادة الطلب") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costSdgText,
                    onValueChange = { costSdgText = it },
                    label = { Text("سعر التكلفة (ج.س)") },
                    suffix = { Text("ج.س") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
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
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
                val isProfit = previewProfitUsd >= 0.0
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
                            text = "حساب داخلي بالدولار (بسعر صرف ${fmtNum(safeRate)} ج.س) — لا يظهر للعميل",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "التكلفة: ${com.example.data.fmtUsd(previewCostUsd)} • البيع: ${com.example.data.fmtUsd(previewSellUsd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusFg
                        )
                        Text(
                            text = "${if (isProfit) "ربح القطعة" else "خسارة القطعة"}: ${com.example.data.fmtUsd(previewProfitUsd)} (${fmtNum(previewProfitSdg)} ج.س)",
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
                            reorder.toIntOrNull() ?: 2,
                            previewCostUsd,
                            previewSellUsd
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
