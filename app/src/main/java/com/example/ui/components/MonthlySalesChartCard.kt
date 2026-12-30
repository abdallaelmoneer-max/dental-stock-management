package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyCodes
import com.example.data.Invoice
import com.example.data.fmtCurrency
import com.example.data.fmtNum
import com.example.ui.theme.LocalA2Colors
import java.util.Calendar
import java.util.Locale

private data class MonthlyBucket(
    val key: String,
    val label: String,
    val salesSdg: Double,
    val profitSdg: Double,
    val salesBase: Double,
    val profitBase: Double,
    val count: Int
)

private val AR_MONTHS = arrayOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

private fun parseMonthKey(dateStr: String): String? {
    val cleaned = dateStr.trim()
    val match = Regex("^(\\d{4})[-/](\\d{1,2})").find(cleaned) ?: return null
    val y = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    if (m !in 1..12) return null
    return String.format(Locale.US, "%04d-%02d", y, m)
}

@Composable
fun MonthlySalesChartCard(
    invoices: List<Invoice>,
    usdRate: Double,
    egpRate: Double,
    baseCurrency: String,
    modifier: Modifier = Modifier
) {
    val a2 = LocalA2Colors.current
    val normBase = CurrencyCodes.normalizeForeign(baseCurrency)
    val safeUsdRate = if (usdRate > 0.0) usdRate else 1.0
    val activeBaseRate = CurrencyCodes.rateFor(normBase, safeUsdRate, egpRate).coerceAtLeast(1.0)
    var displayCurrency by remember(normBase) { mutableStateOf(CurrencyCodes.SDG) }
    val showBase = displayCurrency != CurrencyCodes.SDG

    val buckets = remember(invoices, safeUsdRate, activeBaseRate) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val keys = mutableListOf<Pair<String, String>>()
        for (i in 5 downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.MONTH, -i)
            val y = c.get(Calendar.YEAR)
            val m = c.get(Calendar.MONTH)
            val key = String.format(Locale.US, "%04d-%02d", y, m + 1)
            keys += key to AR_MONTHS[m]
        }

        val salesMap = mutableMapOf<String, Double>()
        val profitMap = mutableMapOf<String, Double>()
        val countMap = mutableMapOf<String, Int>()
        invoices.filter { it.isFinal && !it.isDeleted }.forEach { inv ->
            val key = parseMonthKey(inv.date) ?: return@forEach
            val sSdg = inv.liveTotalSdg(safeUsdRate, egpRate)
            val pSdg = inv.netProfitUsd * (if (inv.exchangeRateSnapshot > 0.0) inv.exchangeRateSnapshot else safeUsdRate)
            salesMap[key] = (salesMap[key] ?: 0.0) + sSdg
            profitMap[key] = (profitMap[key] ?: 0.0) + pSdg
            countMap[key] = (countMap[key] ?: 0) + 1
        }

        keys.map { (key, label) ->
            val sSdg = salesMap[key] ?: 0.0
            val pSdg = profitMap[key] ?: 0.0
            MonthlyBucket(
                key = key,
                label = label,
                salesSdg = sSdg,
                profitSdg = pSdg,
                salesBase = sSdg / activeBaseRate,
                profitBase = pSdg / activeBaseRate,
                count = countMap[key] ?: 0
            )
        }
    }

    val hasAnySales = buckets.any { it.salesSdg > 0.0 || it.count > 0 }
    var selectedIdx by remember(buckets.size) { mutableIntStateOf(buckets.lastIndex.coerceAtLeast(0)) }
    val selected = buckets.getOrNull(selectedIdx)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_monthly_chart_card"),
        shape = RoundedCornerShape(24.dp),
        color = expressiveCardColor(),
        tonalElevation = 0.dp,
        shadowElevation = if (a2.isDark) 0.dp else 1.dp,
        border = expressiveCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "حركة المبيعات والأرباح الشهرية",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = "المبيعات والأرباح الشهرية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "آخر 6 أشهر (الفواتير النهائية)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiveFilterChip(
                        selected = !showBase,
                        onClick = { displayCurrency = CurrencyCodes.SDG },
                        label = { Text("ج.س", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("chart_currency_SDG")
                    )
                    LiveFilterChip(
                        selected = showBase,
                        onClick = { displayCurrency = normBase },
                        label = { Text(CurrencyCodes.symbol(normBase), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("chart_currency_$normBase")
                    )
                }
            }

            if (!hasAnySales) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(vertical = 26.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد فواتير مبيعات نهائية خلال آخر 6 أشهر بعد. بمجرد إصدار أول فاتورة سيظهر الرسم البياني هنا تلقائياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val maxVal = buckets.maxOfOrNull {
                    maxOf(
                        if (showBase) it.salesBase else it.salesSdg,
                        if (showBase) it.profitBase.coerceAtLeast(0.0) else it.profitSdg.coerceAtLeast(0.0)
                    )
                }?.takeIf { it > 0.0 } ?: 1.0

                val salesColor = MaterialTheme.colorScheme.primary
                val profitColor = a2.inStockFg
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)

                if (selected != null) {
                    val sText = if (showBase) fmtCurrency(selected.salesBase, normBase) else "${fmtNum(selected.salesSdg)} ج.س"
                    val pVal = if (showBase) selected.profitBase else selected.profitSdg
                    val pText = if (showBase) fmtCurrency(pVal, normBase) else "${fmtNum(pVal)} ج.س"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selected.label} (${selected.count})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "مبيعات: $sText",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = salesColor
                                )
                                Text(
                                    text = "ربح: $pText",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (pVal >= 0) profitColor else a2.outOfStockFg
                                )
                            }
                        }
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val bottomPad = 6.dp.toPx()
                    val topPad = 8.dp.toPx()
                    val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)
                    val groupW = w / buckets.size.toFloat()

                    // Horizontal baseline grid lines
                    for (g in 0..3) {
                        val gy = topPad + plotH * (g / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, gy),
                            end = Offset(w, gy),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    buckets.forEachIndexed { idx, bucket ->
                        val gx = idx * groupW
                        if (idx == selectedIdx) {
                            drawRoundRect(
                                color = highlightBg,
                                topLeft = Offset(gx + 3.dp.toPx(), 0f),
                                size = Size(groupW - 6.dp.toPx(), h),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                        val sVal = if (showBase) bucket.salesBase else bucket.salesSdg
                        val pVal = (if (showBase) bucket.profitBase else bucket.profitSdg).coerceAtLeast(0.0)
                        val barW = (groupW * 0.28f).coerceIn(8.dp.toPx(), 20.dp.toPx())
                        val gap = 4.dp.toPx()
                        val totalPairW = barW * 2 + gap
                        val startX = gx + (groupW - totalPairW) / 2f

                        val sH = ((sVal / maxVal) * plotH).toFloat().coerceAtLeast(if (sVal > 0.0) 4.dp.toPx() else 0f)
                        val pH = ((pVal / maxVal) * plotH).toFloat().coerceAtLeast(if (pVal > 0.0) 4.dp.toPx() else 0f)

                        if (sH > 0f) {
                            drawRoundRect(
                                color = salesColor,
                                topLeft = Offset(startX, topPad + plotH - sH),
                                size = Size(barW, sH),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        }
                        if (pH > 0f) {
                            drawRoundRect(
                                color = profitColor,
                                topLeft = Offset(startX + barW + gap, topPad + plotH - pH),
                                size = Size(barW, pH),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        }
                    }
                }

                // Tappable month labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    buckets.forEachIndexed { idx, bucket ->
                        val isSel = idx == selectedIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIdx = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSel) salesColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(salesColor)
                    )
                    Text(
                        text = " المبيعات   ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(profitColor)
                    )
                    Text(
                        text = " صافي الربح",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
