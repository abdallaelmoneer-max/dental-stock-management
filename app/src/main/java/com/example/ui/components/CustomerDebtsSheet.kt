package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomerDebtSummary
import com.example.data.CustomerPayment
import com.example.data.PaymentMethods
import com.example.data.fmtNum
import com.example.data.fmtUsd
import com.example.ui.theme.LocalA2Colors
import com.example.ui.util.WhatsAppHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDebtsSheet(
    companyName: String,
    debts: List<CustomerDebtSummary>,
    liveRate: Double,
    onAddPayment: (
        customerName: String,
        amountInput: Double,
        currency: String,
        exchangeRateUsed: Double,
        method: String,
        bankakRef: String,
        note: String,
        onComplete: (Boolean) -> Unit
    ) -> Unit,
    onDeletePayment: (CustomerPayment) -> Unit,
    onUpdatePhone: (customerName: String, phone: String) -> Unit,
    onDismiss: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var filter by remember { mutableStateOf("DEBTORS") } // ALL, DEBTORS, SETTLED
    var search by remember { mutableStateOf("") }
    var paymentTarget by remember { mutableStateOf<CustomerDebtSummary?>(null) }
    var phoneTarget by remember { mutableStateOf<CustomerDebtSummary?>(null) }
    var expandedCustomer by remember { mutableStateOf<String?>(null) }

    val totalDebtUsd = remember(debts) { debts.sumOf { it.remainingUsd } }
    val filtered = remember(debts, filter, search) {
        debts.filter { d ->
            val matchFilter = when (filter) {
                "DEBTORS" -> d.hasDebt
                "SETTLED" -> !d.hasDebt && d.totalCreditUsd > 0.0
                else -> true
            }
            val matchSearch = search.isBlank() ||
                d.customerName.contains(search, ignoreCase = true) ||
                d.phone.contains(search, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "دفتر الذمم والآجل",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "المستحق: ${fmtNum(totalDebtUsd * liveRate)} ج.س • داخلياً: ${fmtUsd(totalDebtUsd)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LiveIconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث باسم العيادة أو رقم الهاتف...") },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("debts_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    LiveFilterChip(
                        selected = filter == "DEBTORS",
                        onClick = { filter = "DEBTORS" },
                        label = { Text("عليهم ذمة (${debts.count { it.hasDebt }})") }
                    )
                }
                item {
                    LiveFilterChip(
                        selected = filter == "SETTLED",
                        onClick = { filter = "SETTLED" },
                        label = { Text("مسددون (${debts.count { !it.hasDebt && it.totalCreditUsd > 0.0 }})") }
                    )
                }
                item {
                    LiveFilterChip(
                        selected = filter == "ALL",
                        onClick = { filter = "ALL" },
                        label = { Text("الكل (${debts.size})") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = "لا توجد حسابات في هذا التصنيف",
                    description = "كل الفواتير الآجلة والدفعات المسجلة بالدولار أو بنكك ستظهر هنا تلقائياً."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    modifier = Modifier.height(420.dp)
                ) {
                    items(filtered, key = { it.customerName }) { summary ->
                        val isExpanded = expandedCustomer == summary.customerName
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = expressiveCardColor(),
                            border = BorderStroke(
                                1.dp,
                                if (summary.hasDebt) a2.lowStockFg.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = summary.customerName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (summary.phone.isNotBlank()) "واتساب: ${summary.phone}" else "بدون رقم واتساب",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (summary.hasDebt) a2.lowStockBg else a2.inStockBg
                                    ) {
                                        Text(
                                            text = if (summary.hasDebt) "${fmtNum(summary.remainingSdg(liveRate))} ج.س" else "خالص ✓",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (summary.hasDebt) a2.lowStockFg else a2.inStockFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (summary.hasDebt) {
                                    Text(
                                        text = "المسدد: ${fmtNum(summary.totalPaidUsd * liveRate)} من ${fmtNum(summary.totalCreditUsd * liveRate)} ج.س • داخلياً: ${fmtUsd(summary.remainingUsd)} (بسعر ${fmtNum(liveRate)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (summary.totalCreditUsd > 0.0) {
                                    Text(
                                        text = "إجمالي الآجل المسدد: ${fmtNum(summary.totalCreditUsd * liveRate)} ج.س • داخلياً: ${fmtUsd(summary.totalCreditUsd)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = a2.inStockFg
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { paymentTarget = summary },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(48.dp)
                                            .testTag("record_payment_${summary.customerName}"),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("تسجيل دفعة", fontWeight = FontWeight.Bold)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            val msg = WhatsAppHelper.buildDebtReminderMessage(summary, companyName, liveRate)
                                            WhatsAppHelper.openWhatsApp(context, summary.phone, msg)
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color(0xFFE3F5EC),
                                            contentColor = Color(0xFF136A43)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("remind_whatsapp_${summary.customerName}"),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تذكير", fontWeight = FontWeight.Bold)
                                    }
                                    LiveIconButton(onClick = { phoneTarget = summary }) {
                                        Icon(Icons.Default.Edit, contentDescription = "تعديل رقم واتساب")
                                    }
                                }

                                if (summary.payments.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            expandedCustomer = if (isExpanded) null else summary.customerName
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(
                                            if (isExpanded) "إخفاء سجل الدفعات (${summary.payments.size})"
                                            else "عرض سجل الدفعات (${summary.payments.size})"
                                        )
                                    }
                                    if (isExpanded) {
                                        HorizontalDivider()
                                        summary.payments.forEach { pay ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${fmtUsd(pay.amountUsd)} (${fmtNum(pay.amountSdg)} ج.س) • ${pay.method}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    val meta = buildList {
                                                        add(pay.date)
                                                        add("سعر: ${fmtNum(pay.exchangeRateUsed)}")
                                                        if (pay.bankakRef.isNotBlank()) add("بنكك: ${pay.bankakRef}")
                                                        if (pay.note.isNotBlank()) add(pay.note)
                                                    }.joinToString(" • ")
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                LiveIconButton(onClick = { onDeletePayment(pay) }) {
                                                    Icon(
                                                        Icons.Default.DeleteOutline,
                                                        contentDescription = "حذف الدفعة",
                                                        tint = a2.outOfStockFg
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
    }

    paymentTarget?.let { target ->
        RecordPaymentDialog(
            customer = target,
            liveRate = liveRate,
            onDismiss = { paymentTarget = null },
            onSave = { amount, currency, rateUsed, method, ref, note ->
                onAddPayment(target.customerName, amount, currency, rateUsed, method, ref, note) { ok ->
                    if (ok) paymentTarget = null
                }
            }
        )
    }

    phoneTarget?.let { target ->
        var phoneText by remember(target.customerName) { mutableStateOf(target.phone) }
        AlertDialog(
            onDismissRequest = { phoneTarget = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("رقم واتساب — ${target.customerName}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = phoneText,
                    onValueChange = { phoneText = it },
                    label = { Text("رقم الهاتف (مثال: 0912345678)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePhone(target.customerName, phoneText.trim())
                        phoneTarget = null
                    },
                    shape = CircleShape
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { phoneTarget = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun RecordPaymentDialog(
    customer: CustomerDebtSummary,
    liveRate: Double,
    onDismiss: () -> Unit,
    onSave: (Double, String, Double, String, String, String) -> Unit
) {
    var currency by remember { mutableStateOf("SDG") } // SDG or USD
    var amountText by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf(fmtNum(liveRate).replace(",", "")) }
    var bankakRef by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val amountVal = amountText.toDoubleOrNull() ?: 0.0
    val rateVal = rateText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: liveRate
    val equivalentUsd = if (currency == "USD") amountVal else amountVal / rateVal
    val equivalentSdg = if (currency == "SDG") amountVal else amountVal * rateVal

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("تسجيل دفعة سداد", fontWeight = FontWeight.Bold)
                Text(
                    "${customer.customerName} • المتبقي: ${fmtNum(customer.remainingSdg(liveRate))} ج.س (داخلياً: ${fmtUsd(customer.remainingUsd)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveFilterChip(
                        selected = currency == "SDG",
                        onClick = { currency = "SDG" },
                        label = { Text("بنكك (ج.س)") }
                    )
                    LiveFilterChip(
                        selected = currency == "USD",
                        onClick = { currency = "USD" },
                        label = { Text("نقداً (دولار $)") }
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(if (currency == "USD") "المبلغ بالدولار ($)" else "المبلغ بالجنيه السوداني (ج.س)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("سعر الصرف المستخدم (ج.س / 1$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (currency == "SDG") {
                    OutlinedTextField(
                        value = bankakRef,
                        onValueChange = { bankakRef = it },
                        label = { Text("رقم إشعار / عملية بنكك (اختياري)") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (amountVal > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "سيُخصم من الذمة: ${fmtUsd(equivalentUsd)} (يعادل ${fmtNum(equivalentSdg)} ج.س)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = amountVal > 0.0 && rateVal > 0.0,
                onClick = {
                    val method = if (currency == "USD") PaymentMethods.CASH else PaymentMethods.BANKAK
                    onSave(amountVal, currency, rateVal, method, bankakRef, note)
                },
                shape = CircleShape
            ) { Text("اعتماد الدفعة", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = CircleShape) { Text("إلغاء") }
        }
    )
}
