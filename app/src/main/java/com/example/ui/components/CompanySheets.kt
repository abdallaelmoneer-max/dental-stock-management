package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompanyMember
import com.example.data.CompanyRole
import com.example.data.Invoice
import com.example.data.UserCompanyMembership
import com.example.data.fmtNum
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.LocalA2Colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySwitcherSheet(
    companies: List<UserCompanyMembership>,
    activeCompanyId: String?,
    userEmail: String,
    canCreateNewCompany: Boolean = true,
    onSelectCompany: (String) -> Unit,
    onAddOrJoinCompany: () -> Unit,
    onEditBranding: () -> Unit = {},
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val a2 = LocalA2Colors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "الشركات والفروع",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    modifier = Modifier.testTag("switcher_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "تسجيل الخروج",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("خروج")
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(companies, key = { it.companyId }) { cmp ->
                    val isSelected = cmp.companyId == activeCompanyId
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            expressiveCardColor()
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else expressiveCardBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = cmp.isActive) {
                                onSelectCompany(cmp.companyId)
                                onDismiss()
                            }
                            .testTag("switch_company_${cmp.companyId}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (cmp.isCeo) a2.proformaBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Business,
                                        contentDescription = cmp.companyName,
                                        tint = if (cmp.isCeo) a2.proformaFg else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cmp.companyName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (!cmp.isActive) "حساب موقوف" else CompanyRole.labelAr(cmp.role),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!cmp.isActive) a2.outOfStockFg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "الشركة النشطة",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onEditBranding()
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("switcher_edit_branding_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = "تعديل شعار وألوان الشركة",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("تعديل شعار واسم وألوان الشركة", fontWeight = FontWeight.Bold)
            }
            if (!canCreateNewCompany) {
                Text(
                    text = "يُسمح بإنشاء شركة واحدة فقط لكل بريد إلكتروني خلال الفترة التجريبية. يُفتح خيار إضافة فروع أو شركات جديدة بعد تفعيل الاشتراك المدفوع.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    onDismiss()
                    onAddOrJoinCompany()
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("add_or_join_company_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AddBusiness,
                    contentDescription = "إضافة أو انضمام",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (canCreateNewCompany) {
                        "إنشاء شركة جديدة أو الانضمام بكود"
                    } else {
                        "انضمام بكود أو ترقية لإضافة فرع"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CeoTeamSheet(
    companyName: String,
    inviteCode: String,
    isInviteCodeActive: Boolean,
    members: List<CompanyMember>,
    activeInvoices: List<Invoice>,
    founderUid: String = "",
    isFounder: Boolean = true,
    showBackButton: Boolean = false,
    onToggleInviteActive: (Boolean) -> Unit,
    onToggleMemberActive: (CompanyMember, Boolean) -> Unit,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val a2 = LocalA2Colors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBackButton) {
                    LiveIconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("team_back_to_settings_button")
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع للإعدادات"
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = a2.proformaBg,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "إدارة الأدمنز",
                            tint = a2.proformaFg,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "إدارة الأدمنز وكود الدعوة",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = companyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Invite Code Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = a2.proformaBg,
                border = BorderStroke(1.dp, a2.proformaAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "كود انضمام أدمن جديد (صلاحية كاملة)",
                                style = MaterialTheme.typography.labelMedium,
                                color = a2.proformaFg,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = inviteCode,
                                fontFamily = JakartaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 28.sp,
                                letterSpacing = 4.sp,
                                color = a2.proformaFg
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Switch(
                                checked = isInviteCodeActive,
                                onCheckedChange = onToggleInviteActive,
                                modifier = Modifier.testTag("invite_code_active_switch")
                            )
                            Text(
                                text = if (isInviteCodeActive) "مفعّل" else "موقوف",
                                style = MaterialTheme.typography.labelSmall,
                                color = a2.proformaFg
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("A2 Invite Code", inviteCode))
                                onMessage("تم نسخ كود الدعوة: $inviteCode")
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_invite_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "نسخ الكود",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("نسخ")
                        }
                        Button(
                            onClick = {
                                val shareText = "كود الانضمام إلى شركة $companyName على منصة DMS لمستلزمات الأسنان:\n$inviteCode"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة كود الدعوة"))
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_invite_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "مشاركة الكود",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة")
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "حسابات الإدارة (${members.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(members, key = { it.uid }) { member ->
                    val isMemberFounder = founderUid.isNotBlank() && member.uid == founderUid
                    val memberFinalInvoices = activeInvoices.filter {
                        it.createdByUid == member.uid && it.isFinal
                    }
                    val memberSalesSdg = memberFinalInvoices.sumOf { it.netTotalSdg }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = expressiveCardColor(),
                        border = expressiveCardBorder(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isMemberFounder) a2.proformaBg else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = member.displayName,
                                        tint = if (isMemberFounder) a2.proformaFg else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (isMemberFounder) "المؤسس" else "أدمن"} • ${memberFinalInvoices.size} فاتورة • ${fmtNum(memberSalesSdg)} ج.س",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isFounder && !isMemberFounder) {
                                Switch(
                                    checked = member.isActive,
                                    onCheckedChange = { onToggleMemberActive(member, it) },
                                    modifier = Modifier.testTag("member_active_switch_${member.uid}")
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isMemberFounder) a2.proformaBg else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = if (isMemberFounder) "المؤسس" else "أدمن",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isMemberFounder) a2.proformaFg else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
