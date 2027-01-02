package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.CurrencyCodes
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.DEFAULT_USD_RATE
import com.example.data.Product
import com.example.data.fmtCurrency
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors

enum class ShippingAllocationMode(val labelAr: String) {
    BY_VALUE("نسبي حسب القيمة"),
    EQUAL_PER_UNIT("بالتساوي لكل قطعة")
}

data class ShippingCostUpdate(
    val code: String,
    val name: String,
    val costUsd: Double,
    val costCurrency: String,
    val costAmount: Double
)

data class ShippingPreviewRow(
    val product: Product,
    val qty: Int,
    val oldCostAmount: Double,
    val extraPerUnitInCostCurrency: Double,
    val newCostAmount: Double,
    val newCostUsd: Double,
    val shareInShippingCurrency: Double
)

fun computeShippingAllocations(
    selectedItems: List<Pair<Product, Int>>,
    totalShippingAmount: Double,
    shippingCurrency: String,
    mode: ShippingAllocationMode,
    usdRate: Double,
    egpRate: Double
): Pair<List<ShippingPreviewRow>, Boolean> {
    val safeUsd = if (usdRate > 0.0) usdRate else DEFAULT_USD_RATE
    val safeEgp = if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
    val normShipCurr = CurrencyCodes.normalizeForeign(shippingCurrency)
    val shipRate = CurrencyCodes.rateFor(normShipCurr, safeUsd, safeEgp)
    val safeShipping = totalShippingAmount.coerceAtLeast(0.0)
    val totalShippingSdg = safeShipping * shipRate

    val valid = selectedItems.filter { it.second > 0 }
    if (valid.isEmpty() || safeShipping <= 0.0) return emptyList<ShippingPreviewRow>() to false

    val totalPieces = valid.sumOf { it.second }
    val totalValueSdg = valid.sumOf { (prod, qty) -> prod.costInSdg(safeUsd, safeEgp) * qty }
    val usedFallbackEqual = mode == ShippingAllocationMode.BY_VALUE && totalValueSdg <= 0.0

    val rows = valid.map { (prod, qty) ->
        val prodCostCurr = prod.effectiveCostCurrency
        val prodCostRate = CurrencyCodes.rateFor(prodCostCurr, safeUsd, safeEgp)
        val unitCostSdg = prod.costInSdg(safeUsd, safeEgp)
        val lineValueSdg = unitCostSdg * qty

        val shareSdg = if (mode == ShippingAllocationMode.BY_VALUE && !usedFallbackEqual) {
            totalShippingSdg * (lineValueSdg / totalValueSdg)
        } else {
            totalShippingSdg * (qty.toDouble() / totalPieces.toDouble())
        }

        val extraUnitSdg = shareSdg / qty.toDouble()
        val extraUnitInProdCurr = if (prodCostRate > 0.0) extraUnitSdg / prodCostRate else 0.0
        val oldCostAmount = prod.effectiveCostAmount
        val newCostAmount = oldCostAmount + extraUnitInProdCurr
        val newCostUsd = if (safeUsd > 0.0) (unitCostSdg + extraUnitSdg) / safeUsd else 0.0
        val shareInShipCurr = if (shipRate > 0.0) shareSdg / shipRate else 0.0

        ShippingPreviewRow(
            product = prod,
            qty = qty,
            oldCostAmount = oldCostAmount,
            extraPerUnitInCostCurrency = extraUnitInProdCurr,
            newCostAmount = newCostAmount,
            newCostUsd = newCostUsd,
            shareInShippingCurrency = shareInShipCurr
        )
    }
    return rows to usedFallbackEqual
}

@Composable
fun ShippingDistributionDialog(
    products: List<Product>,
    exchangeRate: Double,
    egpExchangeRate: Double,
    baseCurrency: String,
    onDismiss: () -> Unit,
    onApply: (List<ShippingCostUpdate>) -> Unit
) {
    val a2 = LocalA2Colors.current
    val safeUsd = if (exchangeRate > 0.0) exchangeRate else DEFAULT_USD_RATE
    val safeEgp = if (egpExchangeRate > 0.0) egpExchangeRate else DEFAULT_EGP_RATE

    var shippingText by remember { mutableStateOf("") }
    var shippingCurrency by remember { mutableStateOf(CurrencyCodes.normalizeForeign(baseCurrency)) }
    var mode by remember { mutableStateOf(ShippingAllocationMode.BY_VALUE) }
    var search by remember { mutableStateOf("") }
    val selectedQtyMap = remember { mutableStateMapOf<String, String>() }

    val totalShipping = shippingText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val filtered = remember(products, search) {
        if (search.isBlank()) products
        else products.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.code.contains(search, ignoreCase = true) ||
                it.category.contains(search, ignoreCase = true)
        }
    }

    val selectedPairs = products.mapNotNull { prod ->
        val rawQty = selectedQtyMap[prod.code] ?: return@mapNotNull null
        val qty = rawQty.toIntOrNull()?.coerceAtLeast(0) ?: 0
        prod to qty
    }

    val (previewRows, usedFallbackEqual) = remember(selectedPairs, totalShipping, shippingCurrency, mode, safeUsd, safeEgp) {
        computeShippingAllocations(
            selectedItems = selectedPairs,
            totalShippingAmount = totalShipping,
            shippingCurrency = shippingCurrency,
            mode = mode,
            usdRate = safeUsd,
            egpRate = safeEgp
        )
    }
    val previewByCode = remember(previewRows) { previewRows.associateBy { it.product.code } }
    val totalSelectedUnits = selectedPairs.sumOf { it.second }
    val canApply = previewRows.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .testTag("shipping_distribution_dialog"),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalShipping,
                            contentDescription = "توزيع الشحن",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "توزيع تكلفة الشحن",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "يُضاف نصيب كل قطعة تلقائياً لتكلفتها",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Shipping amount & currency
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = shippingText,
                        onValueChange = { shippingText = it },
                        label = { Text("إجمالي الشحن (${CurrencyCodes.symbol(shippingCurrency)})") },
                        prefix = { Text(CurrencyCodes.symbol(shippingCurrency)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shipping_total_input")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CurrencyCodes.foreignChoices.forEach { curr ->
                            LiveFilterChip(
                                selected = shippingCurrency == curr,
                                onClick = { shippingCurrency = curr },
                                label = {
                                    Text(
                                        text = CurrencyCodes.shortLabelAr(curr),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.testTag("shipping_currency_$curr")
                            )
                        }
                    }
                }

                // Allocation mode chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShippingAllocationMode.entries.forEach { option ->
                        LiveFilterChip(
                            selected = mode == option,
                            onClick = { mode = option },
                            label = {
                                Text(
                                    text = option.labelAr,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shipping_mode_${option.name}")
                        )
                    }
                }

                if (usedFallbackEqual) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = a2.lowStockBg
                    ) {
                        Text(
                            text = "الأصناف المحددة بلا تكلفة حالية، تم التوزيع مؤقتاً بالتساوي لكل قطعة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = a2.lowStockFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Search + Select all / Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("بحث في الأصناف...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "بحث", modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                LiveIconButton(onClick = { search = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "مسح", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val allFilteredSelected = filtered.isNotEmpty() && filtered.all { selectedQtyMap.containsKey(it.code) }
                            if (allFilteredSelected) {
                                filtered.forEach { selectedQtyMap.remove(it.code) }
                            } else {
                                filtered.forEach { prod ->
                                    if (!selectedQtyMap.containsKey(prod.code)) {
                                        selectedQtyMap[prod.code] = prod.currentQty.coerceAtLeast(1).toString()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("shipping_select_all_button")
                    ) {
                        val allSelected = filtered.isNotEmpty() && filtered.all { selectedQtyMap.containsKey(it.code) }
                        Text(
                            text = if (allSelected) "مسح" else "الكل",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Product list
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    if (filtered.isEmpty()) {
                        Text(
                            text = "لا توجد أصناف مطابقة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(filtered, key = { it.code }) { prod ->
                                val isChecked = selectedQtyMap.containsKey(prod.code)
                                val qtyText = selectedQtyMap[prod.code].orEmpty()
                                val preview = previewByCode[prod.code]
                                val costCurr = prod.effectiveCostCurrency

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isChecked) {
                                                selectedQtyMap.remove(prod.code)
                                            } else {
                                                selectedQtyMap[prod.code] = prod.currentQty.coerceAtLeast(1).toString()
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    selectedQtyMap[prod.code] = prod.currentQty.coerceAtLeast(1).toString()
                                                } else {
                                                    selectedQtyMap.remove(prod.code)
                                                }
                                            },
                                            modifier = Modifier.testTag("shipping_check_${prod.code}")
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = prod.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${prod.code} • الحالي: ${fmtCurrency(prod.effectiveCostAmount, costCurr)}",
                                                fontFamily = JakartaFontFamily,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isChecked) {
                                            Spacer(Modifier.width(6.dp))
                                            OutlinedTextField(
                                                value = qtyText,
                                                onValueChange = { v ->
                                                    selectedQtyMap[prod.code] = v.filter { it.isDigit() }.take(5)
                                                },
                                                label = { Text("الكمية", fontSize = 9.sp) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .width(74.dp)
                                                    .testTag("shipping_qty_${prod.code}")
                                            )
                                        }
                                    }
                                    if (preview != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = a2.inStockBg,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 40.dp, end = 4.dp, top = 4.dp)
                                        ) {
                                            Text(
                                                text = "+${fmtCurrency(preview.extraPerUnitInCostCurrency, costCurr)} / قطعة  ←  الجديدة: ${fmtCurrency(preview.newCostAmount, costCurr)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = a2.inStockFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }

                // Summary bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المحدد: ${previewRows.size} صنف ($totalSelectedUnits قطعة)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = fmtCurrency(totalShipping, shippingCurrency),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canApply,
                onClick = {
                    val updates = previewRows.map { row ->
                        ShippingCostUpdate(
                            code = row.product.code,
                            name = row.product.name,
                            costUsd = row.newCostUsd,
                            costCurrency = row.product.effectiveCostCurrency,
                            costAmount = row.newCostAmount
                        )
                    }
                    onApply(updates)
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.testTag("shipping_apply_button")
            ) {
                Text("اعتماد وإضافة للتكلفة", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
