package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LicensePlans
import com.example.data.LicenseRecord
import com.example.data.PlatformSalesConfig
import com.example.ui.components.CompanyLogoBadge
import com.example.ui.components.ExpressiveAuroraBackground
import com.example.ui.theme.LocalA2Colors
import com.example.ui.util.WhatsAppHelper

private data class TrialPackageOption(
    val id: String,
    val title: String,
    val audience: String,
    val features: List<String>,
    val isPopular: Boolean = false
)

private val PostTrialPackages = listOf(
    TrialPackageOption(
        id = LicensePlans.STANDARD_LIFETIME,
        title = "باقة البداية",
        audience = "للموردين الأفراد والمخزن الواحد",
        features = listOf(
            "إدارة المخزون والتسعيرة والآجل بالدولار ($)",
            "فواتير PDF بشعارك ومشاركتها عبر واتساب",
            "عمل كامل دون إنترنت ومزامنة تلقائية"
        )
    ),
    TrialPackageOption(
        id = LicensePlans.PRO_LIFETIME,
        title = "باقة الأعمال",
        audience = "للشركات والفرق متعددة الأدمنز",
        features = listOf(
            "كل مزايا باقة البداية + عدد غير محدود من الأدمنز",
            "مزامنة فورية بين الأندرويد والويب",
            "دفتر ذمم وبنكك متقدم وأرشيف الفواتير"
        ),
        isPopular = true
    ),
    TrialPackageOption(
        id = LicensePlans.CUSTOM_APP,
        title = "الباقة الخاصة بشركتك",
        audience = "للشركات الكبرى والعلامات المستقلة",
        features = listOf(
            "هوية وتطبيق خاص باسم وشعار شركتك",
            "إعداد وتدريب مخصص للفريق",
            "أولوية في الدعم والتحديثات"
        )
    )
)

@Composable
fun TrialLockScreen(
    companyId: String,
    companyName: String,
    logoDataUrl: String,
    ownerEmail: String,
    ownerName: String,
    licenseRecord: LicenseRecord?,
    salesConfig: PlatformSalesConfig,
    onRefreshCheck: () -> Unit,
    onSwitchCompany: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val a2 = LocalA2Colors.current
    val isLockedByAdmin = licenseRecord?.isLockedByAdmin == true
    var selectedPlanId by remember { mutableStateOf(LicensePlans.PRO_LIFETIME) }
    val selectedPackage = remember(selectedPlanId) {
        PostTrialPackages.firstOrNull { it.id == selectedPlanId } ?: PostTrialPackages[1]
    }

    ExpressiveAuroraBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompanyLogoBadge(
                        logoDataUrl = logoDataUrl,
                        companyName = companyName,
                        width = 82.dp,
                        height = 56.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = a2.outOfStockBg
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "يلزم التفعيل",
                            tint = a2.outOfStockFg,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Text(
                        text = if (isLockedByAdmin) "تم إيقاف الترخيص مؤقتاً" else "انتهت الفترة التجريبية (14 يوم)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "جميع بيانات شركتك (المخزون، الفواتير، والذمم بالدولار) محفوظة بأمان بالكامل. اختر الباقة المناسبة وتواصل معنا عبر واتساب للتفاصيل والتفعيل الفوري.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    // Post-trial Packages Banner (Strictly NO prices — contact WhatsApp for details)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trial_packages_banner"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "باقات التفعيل بعد التجربة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        PostTrialPackages.forEach { pkg ->
                            val isSelected = pkg.id == selectedPlanId
                            val borderColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                pkg.isPopular -> Color(0xFF00A9CE).copy(alpha = 0.65f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { selectedPlanId = pkg.id }
                                    .testTag("trial_package_card_${pkg.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = pkg.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (pkg.isPopular) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color(0xFF008B74)
                                                ) {
                                                    Text(
                                                        text = "الأكثر طلباً",
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "الباقة المختارة",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = pkg.audience,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    pkg.features.forEach { feat ->
                                        Text(
                                            text = "• $feat",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                        )
                                    }
                                    Text(
                                        text = "تواصل واتساب للتفاصيل والأسعار",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF1B8A5A),
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "الشركة: ${companyName.ifBlank { "DentStock" }}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "معرّف التفعيل: $companyId",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (salesConfig.bankakAccountInfo.isNotBlank()) {
                                Text(
                                    text = salesConfig.bankakAccountInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val msg = WhatsAppHelper.buildActivationRequestMessage(
                                companyName = companyName,
                                companyId = companyId,
                                ownerEmail = ownerEmail,
                                ownerName = ownerName,
                                selectedPlanLabel = selectedPackage.title
                            )
                            WhatsAppHelper.openWhatsApp(context, salesConfig.founderWhatsapp, msg)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B8A5A),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("trial_lock_whatsapp_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تواصل واتساب لـ ${selectedPackage.title}",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    FilledTonalButton(
                        onClick = onRefreshCheck,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("trial_lock_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تحديث حالة التفعيل", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSwitchCompany,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تبديل الشركة")
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تسجيل الخروج")
                        }
                    }
                }
            }
        }
    }
}
