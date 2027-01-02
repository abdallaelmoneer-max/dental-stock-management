package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.RestoreFromTrash
import com.example.data.CompanyMember
import com.example.data.CurrencyCodes
import com.example.data.DEFAULT_EGP_RATE
import com.example.data.Invoice
import com.example.data.InvoiceFilters
import com.example.data.PaymentMethods
import com.example.data.fmtCurrency
import com.example.data.fmtNum
import com.example.ui.components.CompanyLogoBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InvoicePrintHelper
import com.example.ui.components.InvoiceTypePill
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.expressiveCardBorder
import com.example.ui.components.expressiveCardColor
import com.example.ui.components.livePressScale
import com.example.ui.theme.BrandDefaults
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicesScreen(
    invoices: List<Invoice>,
    activeInvoiceNo: String?,
    invoiceFilter: String,
    companyName: String = "",
    logoDataUrl: String = "",
    primaryColorHex: String = BrandDefaults.PRIMARY_HEX,
    accentColorHex: String = BrandDefaults.ACCENT_HEX,
    bankakAccountNumber: String = "",
    bankakAccountName: String = "",
    liveRate: Double = 2600.0,
    egpRate: Double = DEFAULT_EGP_RATE,
    baseCurrency: String = CurrencyCodes.USD,
    customerPhoneLookup: (String) -> String = { "" },
    isCeo: Boolean = true,
    archivedInvoices: List<Invoice> = emptyList(),
    members: List<CompanyMember> = emptyList(),
    salesmanFilterUid: String? = null,
    onSalesmanFilterChange: (String?) -> Unit = {},
    onFilterChange: (String) -> Unit,
    onSelectInvoice: (String) -> Unit,
    onUpdatePaymentStatus: (String, String) -> Unit,
    onUpdateInvoiceCurrency: (String, String) -> Unit = { _, _ -> },
    onConvertProformaToFinal: (String, String, String) -> Unit,
    onEditProformaInCart: (Invoice) -> Unit,
    onDeleteProforma: (String) -> Unit,
    onSoftDeleteInvoice: (Invoice) -> Unit = { onDeleteProforma(it.invoiceNo) },
    onDeleteInvoicePermanently: (Invoice) -> Unit = {},
    onRestoreInvoice: (Invoice) -> Unit = {},
    onOpenDebtsLedger: () -> Unit = {},
    onStartNewSale: () -> Unit,
    onStartProforma: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var expanded by remember { mutableStateOf(false) }
    var convertDialogInvoice by remember { mutableStateOf<Invoice?>(null) }
    var deleteDialogInvoice by remember { mutableStateOf<Invoice?>(null) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    val availableFilters = if (isCeo) InvoiceFilters.ceoAll else InvoiceFilters.all
    val counts = remember(invoices, archivedInvoices) {
        mapOf(
            InvoiceFilters.ALL to invoices.size,
            InvoiceFilters.FINAL to invoices.count { it.isFinal },
            InvoiceFilters.PROFORMA to invoices.count { it.isProforma },
            InvoiceFilters.ARCHIVE to archivedInvoices.size
        )
    }

    val filteredInvoices = remember(invoices, archivedInvoices, invoiceFilter, salesmanFilterUid, isCeo) {
        val base = when (invoiceFilter) {
            InvoiceFilters.ARCHIVE -> if (isCeo) archivedInvoices else emptyList()
            InvoiceFilters.FINAL -> invoices.filter { it.isFinal }
            InvoiceFilters.PROFORMA -> invoices.filter { it.isProforma }
            else -> invoices
        }
        if (isCeo && salesmanFilterUid != null) {
            base.filter { it.createdByUid == salesmanFilterUid }
        } else base
    }

    val selectedInvoice = filteredInvoices.find { it.invoiceNo == activeInvoiceNo }
        ?: filteredInvoices.firstOrNull()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Segmented Pill Filter Row (All / Final / Proforma / CEO Archive)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableFilters, key = { it }) { filter ->
                        val count = counts[filter] ?: 0
                        LiveFilterChip(
                            selected = invoiceFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = {
                                Text(
                                    text = "$filter ($count)",
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (filter == InvoiceFilters.ARCHIVE && count > 0 && invoiceFilter != filter) {
                                        a2.outOfStockFg
                                    } else Color.Unspecified
                                )
                            },
                            modifier = Modifier.testTag("invoices_filter_chip_$filter")
                        )
                    }
                }

                // CEO Salesman Filter Chips (when team has multiple members)
                if (isCeo && members.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "all_members") {
                            LiveFilterChip(
                                selected = salesmanFilterUid == null,
                                onClick = { onSalesmanFilterChange(null) },
                                label = { Text("كل الإدارة", fontSize = 12.sp) }
                            )
                        }
                        items(members, key = { it.uid }) { member ->
                            LiveFilterChip(
                                selected = salesmanFilterUid == member.uid,
                                onClick = { onSalesmanFilterChange(member.uid) },
                                label = { Text(member.displayName, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                if (filteredInvoices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Default.ReceiptLong,
                            title = when (invoiceFilter) {
                                InvoiceFilters.ARCHIVE -> "أرشيف المحذوفات فارغ"
                                InvoiceFilters.PROFORMA -> "لا توجد فواتير مبدئية بعد"
                                InvoiceFilters.FINAL -> "لا توجد فواتير مبيعات نهائية"
                                else -> "لا توجد فواتير محفوظة بعد"
                            },
                            description = when (invoiceFilter) {
                                InvoiceFilters.ARCHIVE -> "أي فاتورة يقوم أحد الأدمنز بحذفها ستظهر هنا محفوظة ويمكن استعادتها."
                                InvoiceFilters.PROFORMA -> "أنشئ فاتورة مبدئية (عرض سعر) لإرسالها للعميل بدون خصم الكميات من المخزون."
                                else -> "ابدأ بإنشاء أول عملية بيع من الصفحة الرئيسية لإصدار فاتورة وخصم المخزون تلقائياً."
                            },
                            actionLabel = if (invoiceFilter == InvoiceFilters.PROFORMA) {
                                "إنشاء فاتورة مبدئية"
                            } else {
                                "إنشاء فاتورة جديدة"
                            },
                            onAction = {
                                if (invoiceFilter == InvoiceFilters.PROFORMA) onStartProforma() else onStartNewSale()
                            }
                        )
                    }
                    return@Column
                }

                // Invoice Picker Dropdown
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedInvoice?.let { "${it.invoiceNo} — ${it.customerName}" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = expressiveCardColor(),
                            focusedContainerColor = expressiveCardColor(),
                            unfocusedBorderColor = Color.Transparent
                        ),
                        label = { Text("اختر فاتورة للعرض (${filteredInvoices.size})") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("invoices_selector_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        filteredInvoices.forEach { inv ->
                            val invCurr = inv.effectiveInvoiceCurrency
                            val effUsd = if (liveRate > 0.0) liveRate else inv.exchangeRateSnapshot
                            val effEgp = if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
                            val invTotalLabel = if (invCurr != CurrencyCodes.SDG) {
                                fmtCurrency(inv.effectiveNetTotalForeign(effUsd, effEgp), invCurr)
                            } else {
                                "${fmtNum(inv.liveTotalSdg(effUsd, effEgp))} ج.س"
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${inv.invoiceNo} • ${if (inv.isProforma) "مبدئية" else "نهائية"} — ${inv.customerName} ($invTotalLabel)"
                                    )
                                },
                                onClick = {
                                    onSelectInvoice(inv.invoiceNo)
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                // Recent Invoices Quick Strip
                if (filteredInvoices.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredInvoices.take(8), key = { it.invoiceNo }) { inv ->
                            LiveFilterChip(
                                selected = inv.invoiceNo == selectedInvoice?.invoiceNo,
                                onClick = { onSelectInvoice(inv.invoiceNo) },
                                label = {
                                    Text(
                                        text = inv.invoiceNo,
                                        fontFamily = JakartaFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                        }
                    }
                }

                selectedInvoice?.let { inv ->
                    val isProforma = inv.isProforma
                    val isCredit = inv.paymentStatus == PaymentMethods.CREDIT
                    val invCurr = inv.effectiveInvoiceCurrency
                    val isForeign = invCurr != CurrencyCodes.SDG
                    val effUsdRate = if (liveRate > 0.0) liveRate else inv.exchangeRateSnapshot
                    val effEgpRate = if (egpRate > 0.0) egpRate else DEFAULT_EGP_RATE
                    val normBase = CurrencyCodes.normalizeForeign(baseCurrency)
                    val currLabel = CurrencyCodes.symbol(invCurr)
                    val proformaForeignOption = CurrencyCodes.USD

                    // Expressive Branded Receipt Card (Unified brand color; foreign currency strictly on Credit or chosen Proforma)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = expressiveCardColor(),
                        tonalElevation = if (a2.isDark) 2.dp else 1.dp,
                        shadowElevation = if (a2.isDark) 0.dp else 3.dp,
                        border = expressiveCardBorder()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Branded Header
                            val resolvedCompanyName = companyName.trim().ifBlank { "شركة مستلزمات الأسنان" }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CompanyLogoBadge(
                                    logoDataUrl = logoDataUrl,
                                    companyName = resolvedCompanyName,
                                    width = 82.dp,
                                    height = 52.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = resolvedCompanyName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isProforma) "فاتورة مبدئية / عرض سعر" else "فاتورة مبيعات",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    InvoiceTypePill(invoiceType = inv.invoiceType)
                                }
                            }

                            if (inv.isDeleted) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = a2.outOfStockBg,
                                    border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.42f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "فاتورة مؤرشفة",
                                            tint = a2.outOfStockFg,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "فاتورة محذوفة (محفوظة في أرشيف المحذوفات)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = a2.outOfStockFg,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (inv.deletedByName.isNotBlank() || inv.deletedAtLabel.isNotBlank()) {
                                                Text(
                                                    text = listOfNotNull(
                                                        inv.deletedByName.takeIf { it.isNotBlank() }?.let { "بواسطة: $it" },
                                                        inv.deletedAtLabel.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = a2.outOfStockFg.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (isProforma) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (isForeign) {
                                                "فاتورة مبدئية (عرض سعر) مُسعّرة بـ ${CurrencyCodes.labelAr(invCurr)} — لا تخصم من المخزون، وتُسوّى بسعر الصرف يوم السداد."
                                            } else {
                                                "فاتورة مبدئية (عرض سعر) — لا تخصم من المخزون، ويرجى التحويل لتأكيد الطلب وإصدار الفاتورة النهائية."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            // Soft Tonal Metadata Box
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "رقم الفاتورة: ${inv.invoiceNo}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = inv.date,
                                            fontFamily = JakartaFontFamily,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "العميل: ${inv.customerName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!isProforma && inv.bankakRef.isNotBlank()) {
                                        Text(
                                            text = "رقم عملية بنكك: ${inv.bankakRef}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (inv.createdByName.isNotBlank()) {
                                        Text(
                                            text = "بواسطة: ${inv.createdByName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isProforma) {
                                            Text(
                                                text = "عملة العرض:",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LiveFilterChip(
                                                selected = invCurr == CurrencyCodes.SDG,
                                                onClick = {
                                                    if (invCurr != CurrencyCodes.SDG) {
                                                        onUpdateInvoiceCurrency(inv.invoiceNo, CurrencyCodes.SDG)
                                                    }
                                                },
                                                label = { Text("ج.س", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                                modifier = Modifier.testTag("invoice_proforma_currency_SDG")
                                            )
                                            LiveFilterChip(
                                                selected = invCurr == proformaForeignOption,
                                                onClick = {
                                                    if (invCurr != proformaForeignOption) {
                                                        onUpdateInvoiceCurrency(inv.invoiceNo, proformaForeignOption)
                                                    }
                                                },
                                                label = { Text(CurrencyCodes.shortLabelAr(proformaForeignOption), fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                                modifier = Modifier.testTag("invoice_proforma_currency_$proformaForeignOption")
                                            )
                                        } else {
                                            Text(
                                                text = "حالة الدفع:",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            PaymentMethods.all.forEach { method ->
                                                LiveFilterChip(
                                                    selected = inv.paymentStatus == method,
                                                    onClick = {
                                                        if (inv.paymentStatus != method) {
                                                            onUpdatePaymentStatus(inv.invoiceNo, method)
                                                        }
                                                    },
                                                    label = {
                                                        Text(
                                                            text = method,
                                                            fontSize = 11.sp,
                                                            color = if (inv.paymentStatus == method && method == PaymentMethods.CREDIT) {
                                                                a2.lowStockFg
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Line Items Table
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الصنف والكمية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "الإجمالي ($currLabel)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                inv.lines.forEachIndexed { idx, line ->
                                    val unitAmt = inv.lineUnitDisplayAmount(line, effUsdRate, effEgpRate)
                                    val lineTotAmt = inv.lineDisplayAmount(line, effUsdRate, effEgpRate)
                                    val unitLabel = fmtCurrency(unitAmt, invCurr)
                                    val lineTotLabel = fmtCurrency(lineTotAmt, invCurr)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 5.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${idx + 1}. ${line.name}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${line.code} • ${line.qty} × $unitLabel",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = lineTotLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            val subText = if (isForeign) fmtCurrency(inv.effectiveSubtotalForeign(effUsdRate, effEgpRate), invCurr) else "${fmtNum(inv.effectiveSubtotalUsd * effUsdRate)} ج.س"
                            val discText = if (isForeign) fmtCurrency(inv.effectiveDiscountForeign(effUsdRate, effEgpRate), invCurr) else "${fmtNum(inv.effectiveDiscountUsd * effUsdRate)} ج.س"
                            val netText = if (isForeign) fmtCurrency(inv.effectiveNetTotalForeign(effUsdRate, effEgpRate), invCurr) else "${fmtNum(inv.liveTotalSdg(effUsdRate, effEgpRate))} ج.س"
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                InvoiceTotalRow(label = "الإجمالي قبل الخصم", value = subText)
                                InvoiceTotalRow(label = "الخصم", value = discText)
                                val netCardBg = MaterialTheme.colorScheme.primaryContainer
                                val netCardFg = MaterialTheme.colorScheme.onPrimaryContainer
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = netCardBg
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isProforma) "الإجمالي التقديري الصافي" else "الصافي النهائي",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = netCardFg
                                            )
                                            Text(
                                                text = netText,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = netCardFg
                                            )
                                        }
                                        if (isProforma && isForeign) {
                                            Text(
                                                text = "المعادل للتحويل الفوري اليوم ببنكك: ${fmtNum(inv.liveTotalSdg(effUsdRate, effEgpRate))} ج.س",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = netCardFg.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                                if (isCredit && inv.isFinal) {
                                    val remForeign = inv.effectiveRemainingForeign(effUsdRate, effEgpRate)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = a2.lowStockBg
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "المتبقي دين آجل: ${fmtCurrency(remForeign, invCurr)}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = a2.lowStockFg
                                                )
                                                Text(
                                                    text = "المعادل اليوم: ${fmtNum(inv.liveRemainingSdg(effUsdRate, effEgpRate))} ج.س",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = a2.lowStockFg.copy(alpha = 0.85f)
                                                )
                                            }
                                            TextButton(onClick = onOpenDebtsLedger) {
                                                Text("دفتر الديون", fontWeight = FontWeight.Bold, color = a2.lowStockFg)
                                            }
                                        }
                                    }
                                }
                                if (isCeo && inv.showFinancials) {
                                    val isProfit = inv.netProfitUsd >= 0.0
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isProfit) a2.inStockBg else a2.outOfStockBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "حساب داخلي للشركة فقط (لا يظهر في الفاتورة)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = (if (isProfit) a2.inStockFg else a2.outOfStockFg).copy(alpha = 0.85f)
                                            )
                                            Text(
                                                text = "الإجمالي: ${fmtCurrency(inv.effectiveNetTotalForeign(effUsdRate, effEgpRate), normBase)} • سعر الصرف: ${fmtNum(inv.displayRate(effUsdRate, effEgpRate))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isProfit) a2.inStockFg else a2.outOfStockFg
                                            )
                                            Text(
                                                text = if (!isProforma) {
                                                    "${if (isProfit) "ربح الفاتورة" else "خسارة الفاتورة"}: ${com.example.data.fmtUsd(inv.netProfitUsd)}"
                                                } else {
                                                    "${if (isProfit) "ربح متوقع" else "خسارة متوقعة"} عند التأكيد: ${com.example.data.fmtUsd(inv.netProfitUsd)}"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isProfit) a2.inStockFg else a2.outOfStockFg
                                            )
                                        }
                                    }
                                }
                            }

                            // Archive Restore + Permanent Delete (CEO) OR Active Invoice Management Actions
                            if (inv.isDeleted && isCeo) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onRestoreInvoice(inv) },
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(50.dp)
                                            .testTag("restore_invoice_button"),
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RestoreFromTrash,
                                            contentDescription = "استعادة الفاتورة",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("استعادة", fontWeight = FontWeight.ExtraBold)
                                    }
                                    OutlinedButton(
                                        onClick = { deleteDialogInvoice = inv },
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .height(50.dp)
                                            .testTag("permanent_delete_archived_invoice_button"),
                                        shape = CircleShape,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = a2.outOfStockFg
                                        ),
                                        border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.5f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "حذف نهائي وإرجاع المخزون",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (inv.isFinal) "حذف وإرجاع" else "حذف نهائي",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else if (isProforma) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                val convertInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { convertDialogInvoice = inv },
                                    interactionSource = convertInteraction,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .livePressScale(convertInteraction, 0.96f)
                                        .testTag("convert_proforma_button"),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("تحويل إلى فاتورة مبيعات نهائية", fontWeight = FontWeight.ExtraBold)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val editInteraction = remember { MutableInteractionSource() }
                                    val deleteInteraction = remember { MutableInteractionSource() }
                                    OutlinedButton(
                                        onClick = { onEditProformaInCart(inv) },
                                        interactionSource = editInteraction,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .livePressScale(editInteraction, 0.94f),
                                        shape = CircleShape
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("نسخ للسلة")
                                    }
                                    OutlinedButton(
                                        onClick = { deleteDialogInvoice = inv },
                                        interactionSource = deleteInteraction,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .livePressScale(deleteInteraction, 0.94f)
                                            .testTag("delete_proforma_invoice_button"),
                                        shape = CircleShape,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = a2.outOfStockFg
                                        ),
                                        border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.48f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "حذف الفاتورة",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("حذف الفاتورة")
                                    }
                                }
                            } else {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                OutlinedButton(
                                    onClick = { deleteDialogInvoice = inv },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("delete_final_invoice_button"),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = a2.outOfStockFg
                                    ),
                                    border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "حذف الفاتورة وإرجاع المخزون",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("حذف الفاتورة وإرجاع الكميات للمخزون", fontWeight = FontWeight.Bold)
                                }
                            }

                            // Show company Bankak payment details strictly on Proforma invoices preview using brand primary color
                            if (inv.isProforma && (bankakAccountNumber.isNotBlank() || bankakAccountName.isNotBlank())) {
                                val bRate = if (liveRate > 0.0) liveRate else inv.exchangeRateSnapshot
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("proforma_bankak_account_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountBalance,
                                                contentDescription = "بيانات السداد عبر بنكك",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "بيانات السداد عبر بنكك (تظهر في المبدئية فقط)",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (bankakAccountNumber.isNotBlank()) {
                                                IconButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(bankakAccountNumber.trim()))
                                                        Toast.makeText(context, "تم نسخ رقم حساب بنكك", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ContentCopy,
                                                        contentDescription = "نسخ رقم الحساب",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (bankakAccountNumber.isNotBlank()) {
                                            Text(
                                                text = bankakAccountNumber,
                                                fontFamily = JakartaFontFamily,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (bankakAccountName.isNotBlank()) {
                                            Text(
                                                text = "باسم: $bankakAccountName",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isForeign) {
                                            Text(
                                                text = "المبلغ المعادل للتحويل اليوم: ${fmtNum(inv.liveTotalSdg(effUsdRate, effEgpRate))} ج.س",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = "يرجى إرسال إشعار التحويل لتأكيد الطلب وإصدار الفاتورة النهائية.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            val footerName = companyName.trim().ifBlank { "شركة مستلزمات الأسنان" }
                            Text(
                                text = "شكراً لتعاملكم معنا — $footerName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            // Detached Expressive Pill Action Dock: Print PDF + Share Text
            selectedInvoice?.let { inv ->
                Surface(
                    color = expressiveCardColor(),
                    shape = RoundedCornerShape(28.dp),
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    border = expressiveCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val printInteraction = remember { MutableInteractionSource() }
                        val shareInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                if (isGeneratingPdf) return@Button
                                isGeneratingPdf = true
                                val phone = inv.customerPhone.ifBlank { customerPhoneLookup(inv.customerName) }
                                InvoicePrintHelper.shareInvoicePdfToWhatsApp(
                                    context = context,
                                    inv = inv,
                                    companyName = companyName,
                                    logoDataUrl = logoDataUrl,
                                    primaryColorHex = primaryColorHex,
                                    accentColorHex = accentColorHex,
                                    liveRate = liveRate,
                                    bankakAccountNumber = bankakAccountNumber,
                                    bankakAccountName = bankakAccountName,
                                    customerPhone = phone,
                                    egpRate = egpRate,
                                    onComplete = { isGeneratingPdf = false },
                                    onError = { msg ->
                                        isGeneratingPdf = false
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    }
                                )
                            },
                            enabled = !isGeneratingPdf,
                            interactionSource = shareInteraction,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(50.dp)
                                .livePressScale(shareInteraction, 0.95f)
                                .testTag("share_invoice_whatsapp_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1B8A5A),
                                contentColor = Color.White
                            )
                        ) {
                            if (isGeneratingPdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("جاري التجهيز...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "إرسال PDF عبر واتساب",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("واتساب PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                InvoicePrintHelper.printInvoicePdf(
                                    context = context,
                                    inv = inv,
                                    companyName = companyName,
                                    logoDataUrl = logoDataUrl,
                                    primaryColorHex = primaryColorHex,
                                    accentColorHex = accentColorHex,
                                    liveRate = liveRate,
                                    bankakAccountNumber = bankakAccountNumber,
                                    bankakAccountName = bankakAccountName,
                                    egpRate = egpRate
                                )
                            },
                            interactionSource = printInteraction,
                            modifier = Modifier
                                .weight(1.05f)
                                .height(50.dp)
                                .livePressScale(printInteraction, 0.95f)
                                .testTag("print_invoice_pdf_button"),
                            shape = CircleShape
                        ) {
                            Icon(
                                imageVector = Icons.Default.Print,
                                contentDescription = "طباعة أو حفظ PDF",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("PDF", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Confirm Convert Proforma -> Final Dialog (hides Bankak account box on final print/PDF)
    convertDialogInvoice?.let { inv ->
        var chosenPayment by remember(inv.invoiceNo) { mutableStateOf(PaymentMethods.BANKAK) }
        var receiptRef by remember(inv.invoiceNo) { mutableStateOf(inv.bankakRef) }
        AlertDialog(
            onDismissRequest = { convertDialogInvoice = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("تحويل إلى فاتورة مبيعات نهائية", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "سيتم اعتماد الفاتورة المبدئية ${inv.invoiceNo} وخصم الكميات تلقائياً من المخزون، وستُطبع الفاتورة النهائية نظيفة بدون رقم حساب بنكك.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "اختر طريقة الدفع النهائية:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethods.all.forEach { method ->
                            LiveFilterChip(
                                selected = chosenPayment == method,
                                onClick = { chosenPayment = method },
                                label = { Text(method) }
                            )
                        }
                    }
                    if (chosenPayment == PaymentMethods.BANKAK) {
                        OutlinedTextField(
                            value = receiptRef,
                            onValueChange = { receiptRef = it.take(80) },
                            label = { Text("رقم إشعار بنكك (اختياري)") },
                            placeholder = { Text("مثال: BNK-948271") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("convert_proforma_bankak_ref")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConvertProformaToFinal(inv.invoiceNo, chosenPayment, receiptRef.trim())
                        convertDialogInvoice = null
                    },
                    shape = CircleShape
                ) { Text("تأكيد التحويل", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { convertDialogInvoice = null }) { Text("إلغاء") }
            }
        )
    }

    // Confirm Delete Invoice Dialog (Permanent + Stock Restoration, or Archive option)
    deleteDialogInvoice?.let { inv ->
        val totalUnits = remember(inv) { inv.lines.sumOf { it.qty } }
        AlertDialog(
            onDismissRequest = { deleteDialogInvoice = null },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = if (inv.isFinal) "حذف الفاتورة وإرجاع المخزون" else "حذف الفاتورة نهائياً",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (inv.isFinal) {
                            "سيتم حذف الفاتورة ${inv.invoiceNo} نهائياً وإعادة $totalUnits قطعة إلى المخزون تلقائياً وكأنها لم تُسجَّل من قبل."
                        } else {
                            "هل تريد حذف الفاتورة المبدئية ${inv.invoiceNo} نهائياً من النظام؟"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!inv.isDeleted) {
                        Text(
                            text = "يمكنك أيضاً نقلها إلى الأرشيف فقط للاحتفاظ بسجلها بدون إرجاع المخزون.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            onDeleteInvoicePermanently(inv)
                            deleteDialogInvoice = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = a2.outOfStockFg,
                            contentColor = Color.White
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("confirm_permanent_delete_invoice_button")
                    ) {
                        Text(
                            text = if (inv.isFinal) "حذف نهائي وإرجاع المخزون" else "حذف نهائي",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (!inv.isDeleted) {
                            TextButton(
                                onClick = {
                                    onSoftDeleteInvoice(inv)
                                    deleteDialogInvoice = null
                                },
                                modifier = Modifier.testTag("confirm_archive_invoice_button")
                            ) {
                                Text("نقل للأرشيف فقط")
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(onClick = { deleteDialogInvoice = null }) {
                            Text("إلغاء")
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun InvoiceTotalRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}
