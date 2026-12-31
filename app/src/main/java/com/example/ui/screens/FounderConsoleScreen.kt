package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.foundation.clickable
import com.example.data.CompanyMember
import com.example.data.LicensePlans
import com.example.data.LicenseRecord
import com.example.data.LicenseStatus
import com.example.data.PlatformSalesConfig
import com.example.data.fmtNum
import com.example.data.fmtUsd
import com.example.ui.components.LiveFilterChip
import com.example.ui.components.LiveIconButton
import com.example.ui.components.expressiveCardColor
import com.example.ui.theme.LocalA2Colors
import com.example.ui.util.WhatsAppHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FounderConsoleSheet(
    licenses: List<LicenseRecord>,
    companyTeams: Map<String, List<CompanyMember>> = emptyMap(),
    isLoadingTeams: Boolean = false,
    deletingCompanyId: String? = null,
    salesConfig: PlatformSalesConfig,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRefresh: () -> Unit = {},
    onActivateLifetime: (
        companyId: String,
        planType: String,
        bankakRef: String,
        amountPaidSdg: Double,
        amountPaidUsd: Double,
        notes: String,
        onComplete: (Boolean) -> Unit
    ) -> Unit,
    onExtendTrial: (LicenseRecord, Long) -> Unit,
    onSetLocked: (LicenseRecord, Boolean) -> Unit,
    onDeleteCompany: (LicenseRecord, (Boolean) -> Unit) -> Unit = { _, cb -> cb(false) },
    onSaveSalesConfig: (PlatformSalesConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val a2 = LocalA2Colors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var section by remember { mutableStateOf("COMPANIES") } // COMPANIES, SCRIPTS, SETTINGS
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, TRIAL, EXPIRED, ACTIVE
    var search by remember { mutableStateOf("") }
    var activateTarget by remember { mutableStateOf<LicenseRecord?>(null) }
    var deleteTarget by remember { mutableStateOf<LicenseRecord?>(null) }
    var expandedTeamCompanyId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (licenses.isEmpty() || errorMessage != null) {
            onRefresh()
        }
    }

    val activeCount = remember(licenses) { licenses.count { it.isActiveLifetime } }
    val trialCount = remember(licenses) { licenses.count { !it.isActiveLifetime && !it.isExpiredOrLocked() } }
    val expiredCount = remember(licenses) { licenses.count { it.isExpiredOrLocked() } }
    val totalTeamMembers = remember(licenses, companyTeams) {
        licenses.sumOf { companyTeams[it.companyId]?.size ?: 0 }
    }
    val totalRevenueUsd = remember(licenses) { licenses.filter { it.isActiveLifetime }.sumOf { it.amountPaidUsd } }

    val filtered = remember(licenses, statusFilter, search) {
        licenses.filter { rec ->
            val matchFilter = when (statusFilter) {
                "ACTIVE" -> rec.isActiveLifetime
                "TRIAL" -> !rec.isActiveLifetime && !rec.isExpiredOrLocked()
                "EXPIRED" -> rec.isExpiredOrLocked()
                else -> true
            }
            val matchSearch = search.isBlank() ||
                rec.companyName.contains(search, ignoreCase = true) ||
                rec.ownerEmail.contains(search, ignoreCase = true) ||
                rec.ownerName.contains(search, ignoreCase = true) ||
                rec.companyId.contains(search, ignoreCase = true)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "لوحة المبيعات والتفعيل (المؤسس)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "معزولة تماماً عن البيانات الخاصة للشركات",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveIconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("founder_refresh_licenses")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "تحديث قائمة الشركات")
                        }
                    }
                    LiveIconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    LiveFilterChip(
                        selected = section == "COMPANIES",
                        onClick = { section = "COMPANIES" },
                        label = { Text("الشركات (${licenses.size})") }
                    )
                }
                item {
                    LiveFilterChip(
                        selected = section == "SCRIPTS",
                        onClick = { section = "SCRIPTS" },
                        label = { Text("قوالب المبيعات") }
                    )
                }
                item {
                    LiveFilterChip(
                        selected = section == "SETTINGS",
                        onClick = { section = "SETTINGS" },
                        label = { Text("إعدادات واتساب وبنكك") }
                    )
                }
            }

            when (section) {
                "COMPANIES" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniKpi("مفعّل", "$activeCount", a2.inStockBg, a2.inStockFg, Modifier.weight(1f))
                        MiniKpi("تجربة", "$trialCount", a2.proformaBg, a2.proformaFg, Modifier.weight(1f))
                        MiniKpi("مغلق", "$expiredCount", a2.outOfStockBg, a2.outOfStockFg, Modifier.weight(1f))
                        MiniKpi(
                            "أعضاء الفرق",
                            if (isLoadingTeams && totalTeamMembers == 0) "..." else "$totalTeamMembers",
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.onSecondaryContainer,
                            Modifier.weight(1f)
                        )
                        MiniKpi("إيراد $", fmtUsd(totalRevenueUsd), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1.2f))
                    }

                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("بحث باسم الشركة أو الإيميل...") },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { LiveFilterChip(statusFilter == "ALL", { statusFilter = "ALL" }, { Text("الكل") }) }
                        item { LiveFilterChip(statusFilter == "TRIAL", { statusFilter = "TRIAL" }, { Text("تجربة") }) }
                        item { LiveFilterChip(statusFilter == "EXPIRED", { statusFilter = "EXPIRED" }, { Text("منتهي/مغلق") }) }
                        item { LiveFilterChip(statusFilter == "ACTIVE", { statusFilter = "ACTIVE" }, { Text("مفعّل دائم") }) }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = a2.outOfStockBg,
                            border = BorderStroke(1.dp, a2.outOfStockFg.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تعذر تحميل الشركات: $errorMessage",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = a2.outOfStockFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onRefresh) {
                                    Text("إعادة المحاولة", color = a2.outOfStockFg, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    if (isLoading && licenses.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "جاري جلب الشركات المسجلة من السحابة...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = expressiveCardColor(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (licenses.isEmpty()) {
                                        "لا توجد شركات ظاهرة حالياً"
                                    } else {
                                        "لا توجد شركات مطابقة للبحث أو التصنيف"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "اضغط تحديث للتحقق من أحدث البيانات على الخادم.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onRefresh,
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("تحديث الآن", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                    LazyColumn(
                        modifier = Modifier.height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        items(filtered, key = { it.companyId }) { rec ->
                            val statusBg = when {
                                rec.isActiveLifetime -> a2.inStockBg
                                rec.isExpiredOrLocked() -> a2.outOfStockBg
                                else -> a2.proformaBg
                            }
                            val statusFg = when {
                                rec.isActiveLifetime -> a2.inStockFg
                                rec.isExpiredOrLocked() -> a2.outOfStockFg
                                else -> a2.proformaFg
                            }
                            val badgeText = when {
                                rec.isActiveLifetime -> "مفعّل مدى الحياة"
                                rec.isLockedByAdmin -> "مغلق إدارياً"
                                rec.isExpiredOrLocked() -> "انتهت التجربة"
                                else -> "تجربة (${rec.remainingDays()} يوم)"
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = expressiveCardColor(),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rec.companyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${rec.ownerName} • ${rec.ownerEmail}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (rec.bankakRef.isNotBlank() || rec.amountPaidUsd > 0.0 || rec.amountPaidSdg > 0.0) {
                                                Text(
                                                    "بنكك: ${rec.bankakRef.ifBlank { "-" }} • ${fmtUsd(rec.amountPaidUsd)} (${fmtNum(rec.amountPaidSdg)} ج.س)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Surface(shape = CircleShape, color = statusBg) {
                                            Text(
                                                text = badgeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = statusFg,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    // Team count chip (founder-only visibility) — tap to expand roster
                                    val members = companyTeams[rec.companyId]
                                    val activeMembersCount = members?.count { it.isActive } ?: 0
                                    val isTeamExpanded = expandedTeamCompanyId == rec.companyId
                                    val teamChipLabel = when {
                                        members == null && isLoadingTeams -> "جاري تحميل عدد الفريق..."
                                        members == null -> "الفريق: غير متاح"
                                        members.isEmpty() -> "الفريق: 0 عضو"
                                        members.size == 1 -> "الفريق: عضو واحد ($activeMembersCount نشط)"
                                        members.size == 2 -> "الفريق: عضوان ($activeMembersCount نشط)"
                                        else -> "الفريق: ${members.size} أعضاء ($activeMembersCount نشط)"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !members.isNullOrEmpty()) {
                                                expandedTeamCompanyId = if (isTeamExpanded) null else rec.companyId
                                            }
                                            .testTag("founder_team_chip_${rec.companyId}")
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Groups,
                                                        contentDescription = "عدد أعضاء الفريق",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = teamChipLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                if (!members.isNullOrEmpty()) {
                                                    Icon(
                                                        imageVector = if (isTeamExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = if (isTeamExpanded) "إخفاء الفريق" else "عرض الفريق",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            if (isTeamExpanded && !members.isNullOrEmpty()) {
                                                Spacer(Modifier.height(6.dp))
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    members.forEach { m ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = m.displayName.ifBlank { m.email.ifBlank { "عضو" } },
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                                if (m.email.isNotBlank()) {
                                                                    Text(
                                                                        text = m.email,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    )
                                                                }
                                                            }
                                                            Surface(
                                                                shape = CircleShape,
                                                                color = if (m.isActive) a2.inStockBg else a2.outOfStockBg
                                                            ) {
                                                                Text(
                                                                    text = when {
                                                                        !m.isActive -> "موقوف"
                                                                        m.uid == rec.ownerUid || m.isCeo -> "مالك"
                                                                        else -> "أدمن"
                                                                    },
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (m.isActive) a2.inStockFg else a2.outOfStockFg,
                                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { activateTarget = rec },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF1B8A5A),
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .height(48.dp)
                                                .testTag("founder_activate_${rec.companyId}"),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("تفعيل دائم", fontWeight = FontWeight.Bold)
                                        }
                                        FilledTonalButton(
                                            onClick = { onExtendTrial(rec, 7L) },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(0.8f)
                                                .height(48.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp)
                                        ) {
                                            Text("+7 يوم", fontWeight = FontWeight.Bold)
                                        }
                                        LiveIconButton(
                                            onClick = { onSetLocked(rec, !rec.isLockedByAdmin) }
                                        ) {
                                            Icon(
                                                imageVector = if (rec.isLockedByAdmin) Icons.Default.LockOpen else Icons.Default.Lock,
                                                contentDescription = if (rec.isLockedByAdmin) "فتح" else "قفل",
                                                tint = if (rec.isLockedByAdmin) a2.inStockFg else a2.outOfStockFg
                                            )
                                        }
                                        LiveIconButton(
                                            enabled = deletingCompanyId == null,
                                            onClick = { deleteTarget = rec },
                                            modifier = Modifier.testTag("founder_delete_${rec.companyId}")
                                        ) {
                                            if (deletingCompanyId == rec.companyId) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = a2.outOfStockFg
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "حذف الشركة",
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

                "SCRIPTS" -> {
                    LazyColumn(
                        modifier = Modifier.height(420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        items(WhatsAppHelper.salesTemplates, key = { it.id }) { tpl ->
                            val preview = tpl.body("شركة النيل للأسنان", "د. أحمد", 2)
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = expressiveCardColor(),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        Text(tpl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                            Text(
                                                tpl.stage,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        preview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { WhatsAppHelper.copyToClipboard(context, tpl.title, preview) },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("نسخ")
                                        }
                                        Button(
                                            onClick = { WhatsAppHelper.openWhatsApp(context, "", preview) },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF1B8A5A),
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("واتساب")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "SETTINGS" -> {
                    var whatsapp by remember(salesConfig.founderWhatsapp) { mutableStateOf(salesConfig.founderWhatsapp) }
                    var bankakInfo by remember(salesConfig.bankakAccountInfo) { mutableStateOf(salesConfig.bankakAccountInfo) }
                    var pricingNote by remember(salesConfig.pricingNote) { mutableStateOf(salesConfig.pricingNote) }
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = whatsapp,
                            onValueChange = { whatsapp = it },
                            label = { Text("رقم واتساب التفعيل الخاص بك (مثال: 249912345678)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bankakInfo,
                            onValueChange = { bankakInfo = it },
                            label = { Text("بيانات حساب بنكك للتحويل (تظهر عند انتهاء التجربة)") },
                            minLines = 2,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = pricingNote,
                            onValueChange = { pricingNote = it },
                            label = { Text("وصف الباقة / العرض") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveSalesConfig(
                                    PlatformSalesConfig(
                                        founderWhatsapp = whatsapp.trim(),
                                        bankakAccountInfo = bankakInfo.trim(),
                                        pricingNote = pricingNote.trim()
                                    )
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("حفظ إعدادات المبيعات", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    activateTarget?.let { rec ->
        var plan by remember(rec.companyId) { mutableStateOf(LicensePlans.STANDARD_LIFETIME) }
        var bankakRef by remember(rec.companyId) { mutableStateOf(rec.bankakRef) }
        var paidSdg by remember(rec.companyId) { mutableStateOf(if (rec.amountPaidSdg > 0) rec.amountPaidSdg.toString() else "") }
        var paidUsd by remember(rec.companyId) { mutableStateOf(if (rec.amountPaidUsd > 0) rec.amountPaidUsd.toString() else "") }
        var notes by remember(rec.companyId) { mutableStateOf(rec.notes) }

        AlertDialog(
            onDismissRequest = { activateTarget = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("تفعيل دائم — ${rec.companyName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("اختر الباقة:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(LicensePlans.paidPlans) { p ->
                            LiveFilterChip(
                                selected = plan == p,
                                onClick = { plan = p },
                                label = { Text(LicensePlans.labelAr(p)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = bankakRef,
                        onValueChange = { bankakRef = it },
                        label = { Text("رقم عملية بنكك") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paidUsd,
                        onValueChange = { paidUsd = it },
                        label = { Text("المبلغ المدفوع بالدولار ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paidSdg,
                        onValueChange = { paidSdg = it },
                        label = { Text("المبلغ المدفوع ببنكك (ج.س)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات التفعيل") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onActivateLifetime(
                            rec.companyId,
                            plan,
                            bankakRef,
                            paidSdg.toDoubleOrNull() ?: 0.0,
                            paidUsd.toDoubleOrNull() ?: 0.0,
                            notes
                        ) { ok -> if (ok) activateTarget = null }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B8A5A), contentColor = Color.White)
                ) { Text("تأكيد التفعيل الدائم", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { activateTarget = null }) { Text("إلغاء") }
            }
        )
    }

    deleteTarget?.let { rec ->
        val teamCount = companyTeams[rec.companyId]?.size ?: 0
        val isDeletingThis = deletingCompanyId == rec.companyId
        AlertDialog(
            onDismissRequest = { if (!isDeletingThis) deleteTarget = null },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "حذف الشركة نهائياً؟",
                    fontWeight = FontWeight.ExtraBold,
                    color = a2.outOfStockFg
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "هل أنت متأكد من حذف «${rec.companyName}» (${rec.ownerEmail})؟",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "سيتم حذف الشركة وسجل الترخيص وكود الدعوة وفك ارتباط $teamCount عضو بها فوراً. هذا الإجراء متاح فقط لحساب الأدمن الرئيسي ولا يمكن التراجع عنه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDeletingThis,
                    onClick = {
                        onDeleteCompany(rec) { ok ->
                            if (ok) deleteTarget = null
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = a2.outOfStockFg,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("founder_confirm_delete_button")
                ) {
                    if (isDeletingThis) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("حذف نهائي", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingThis,
                    onClick = { deleteTarget = null }
                ) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun MiniKpi(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = fg)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
        }
    }
}
