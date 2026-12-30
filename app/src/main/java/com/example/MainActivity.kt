package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.A2DatabaseHelper
import com.example.data.A2Repository
import com.example.data.AppTab
import com.example.data.CloudA2Repository
import com.example.data.InvoiceFilters
import com.example.data.InvoiceTypes
import com.example.data.Product
import com.example.data.UserCompanyMembership
import com.example.ui.CloudSessionViewModel
import com.example.ui.CloudWorkspaceViewModel
import com.example.ui.components.CeoTeamSheet
import com.example.ui.components.CompanyBrandingSheet
import com.example.ui.components.CompanyLogoBadge
import com.example.ui.components.CompanySwitcherSheet
import com.example.ui.components.CustomerDebtsSheet
import com.example.ui.components.ExpressiveAuroraBackground
import com.example.ui.components.LiveIconButton
import com.example.ui.components.livePressScale
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompanyOnboardingScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FounderConsoleSheet
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.InvoicesScreen
import com.example.ui.screens.NewSaleScreen
import com.example.ui.screens.TrialLockScreen
import com.example.ui.theme.A2DentalTheme
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.LocalA2Colors
import com.example.ui.theme.findHostActivity
import com.example.ui.util.ConnectivityObserver
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.ui.screens.AppThemeMode
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.SettingsSheet
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val localRepository = A2Repository(A2DatabaseHelper(applicationContext))
        val cloudRepository = CloudA2Repository(applicationContext)
        val connectivityObserver = ConnectivityObserver(applicationContext)

        val themePrefs = applicationContext.getSharedPreferences("dentstock_ui_prefs", Context.MODE_PRIVATE)

        setContent {
            var themeMode by remember {
                mutableStateOf(AppThemeMode.fromPref(themePrefs.getString("theme_mode", AppThemeMode.SYSTEM.prefValue)))
            }
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val onThemeModeChange: (AppThemeMode) -> Unit = { nextMode ->
                themeMode = nextMode
                themePrefs.edit().putString("theme_mode", nextMode.prefValue).apply()
            }

            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                A2DentalTheme(darkTheme = isDarkTheme) {
                    val activityContext = LocalContext.current
                    val sessionVm: CloudSessionViewModel = viewModel(
                        factory = CloudSessionViewModel.provideFactory(
                            context = applicationContext,
                            cloudRepo = cloudRepository,
                            localRepo = localRepository
                        )
                    )
                    val session by sessionVm.state.collectAsStateWithLifecycle()

                    LaunchedEffect(Unit) {
                        sessionVm.tryAutoSignIn(activityContext)
                    }

                    when {
                        session.isCheckingAuth -> {
                            ExpressiveAuroraBackground {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }

                        session.currentUser == null -> {
                            AuthScreen(
                                isSigningIn = session.isSigningIn,
                                errorMessage = session.errorMessage,
                                onGoogleSignIn = { sessionVm.signInWithGoogle(activityContext) }
                            )
                        }

                        !session.hasLoadedCompaniesOnce || (session.isLoadingCompanies && session.companies.isEmpty()) -> {
                            ExpressiveAuroraBackground {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator()
                                        Text(
                                            text = "جاري التحقق من شركتك...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        session.showOnboarding || session.activeCompany == null -> {
                            val user = session.currentUser!!
                            CompanyOnboardingScreen(
                                userEmail = user.email.orEmpty(),
                                userDisplayName = user.displayName.orEmpty(),
                                hasLocalDataToMigrate = session.hasLocalDataToMigrate,
                                localProductCount = session.localSnapshot?.products?.size ?: 0,
                                localInvoiceCount = session.localSnapshot?.invoices?.size ?: 0,
                                canGoBack = session.companies.any { it.isActive },
                                isSubmitting = session.isSubmittingCompany,
                                progressMessage = session.progressMessage,
                                errorMessage = session.errorMessage,
                                existingCompanyName = session.activeCompany?.companyName.orEmpty(),
                                canCreateNewCompany = session.canCreateNewCompany,
                                onContactUpgradeWhatsApp = {
                                    val msg = com.example.ui.util.WhatsAppHelper.buildActivationRequestMessage(
                                        companyName = session.activeCompany?.companyName.orEmpty().ifBlank { "شركتي" },
                                        companyId = session.activeCompany?.companyId.orEmpty(),
                                        ownerEmail = user.email.orEmpty(),
                                        ownerName = user.displayName.orEmpty(),
                                        selectedPlanLabel = "فتح إضافة أكثر من فرع أو شركة"
                                    )
                                    com.example.ui.util.WhatsAppHelper.openWhatsApp(
                                        activityContext,
                                        session.platformSalesConfig.founderWhatsapp,
                                        msg
                                    )
                                },
                                onCreateCompany = sessionVm::createCompany,
                                onJoinCompany = sessionVm::joinCompany,
                                onBack = sessionVm::closeOnboardingIfPossible,
                                onSignOut = { sessionVm.signOut(activityContext) }
                            )
                        }

                        else -> {
                            val user = session.currentUser!!
                            val activeCompany = session.activeCompany!!
                            key(user.uid, activeCompany.companyId) {
                                val workspaceVm: CloudWorkspaceViewModel = viewModel(
                                    key = "ws_${user.uid}_${activeCompany.companyId}",
                                    factory = CloudWorkspaceViewModel.provideFactory(
                                        cloudRepo = cloudRepository,
                                        connectivityObserver = connectivityObserver,
                                        membership = activeCompany,
                                        userUid = user.uid,
                                        userEmail = user.email.orEmpty(),
                                        userEmailVerified = user.isEmailVerified,
                                        userDisplayName = user.displayName ?: user.email.orEmpty().substringBefore('@')
                                    )
                                )
                                val wsState by workspaceVm.uiState.collectAsStateWithLifecycle()
                                A2DentalTheme(
                                    darkTheme = isDarkTheme,
                                    primaryColorHex = wsState.primaryColorHex,
                                    accentColorHex = wsState.accentColorHex
                                ) {
                                    A2DentalCloudRootApp(
                                        viewModel = workspaceVm,
                                        companies = session.companies,
                                        activeCompany = activeCompany,
                                        userEmail = user.email.orEmpty(),
                                        canCreateNewCompany = session.canCreateNewCompany,
                                        themeMode = themeMode,
                                        onThemeModeChange = onThemeModeChange,
                                        onSelectCompany = sessionVm::selectCompany,
                                        onAddOrJoinCompany = sessionVm::openAddCompanyOnboarding,
                                        onSignOut = { sessionVm.signOut(activityContext) }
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

private data class NavDestination(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

// Clean 3-tab primary navigation bar (New Sale / Proforma is launched directly from the Dashboard buttons)
private val navDestinations = listOf(
    NavDestination(AppTab.DASHBOARD, Icons.Filled.Home, Icons.Outlined.Home, "nav_dashboard"),
    NavDestination(AppTab.INVENTORY, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_inventory"),
    NavDestination(AppTab.INVOICES, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_invoices")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun A2DentalCloudRootApp(
    viewModel: CloudWorkspaceViewModel,
    companies: List<UserCompanyMembership>,
    activeCompany: UserCompanyMembership,
    userEmail: String,
    canCreateNewCompany: Boolean = true,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onSelectCompany: (String) -> Unit,
    onAddOrJoinCompany: () -> Unit,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isNewSaleScreen = state.selectedTab == AppTab.NEW_SALE
    val proformaCount = remember(state.invoices) { state.invoices.count { it.isProforma } }
    var showCompanySwitcher by remember { mutableStateOf(false) }
    var showTeamSheet by remember { mutableStateOf(false) }
    var showBrandingSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var returnToSettings by remember { mutableStateOf(false) }
    var lastSettingsSection by remember { mutableStateOf(SettingsSection.NONE) }
    var showDebtsSheet by remember { mutableStateOf(false) }
    var showFounderConsole by remember { mutableStateOf(false) }
    val a2 = LocalA2Colors.current
    val hostContext = LocalContext.current

    LaunchedEffect(state.companyName, state.logoDataUrl, a2.brandPrimaryHex, a2.brandAccentHex) {
        val activity = hostContext.findHostActivity() ?: return@LaunchedEffect
        if (state.companyName.isNotBlank()) {
            AppIconManager.applyTaskSwitcherBranding(
                activity = activity,
                companyName = state.companyName,
                logoDataUrl = state.logoDataUrl,
                primaryHex = a2.brandPrimaryHex,
                accentHex = a2.brandAccentHex
            )
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back handling: NEW_SALE returns to its caller tab, secondary tabs return to Dashboard
    BackHandler(enabled = state.selectedTab != AppTab.DASHBOARD) {
        if (isNewSaleScreen) {
            viewModel.navigateBackFromNewSale()
        } else {
            viewModel.selectTab(AppTab.DASHBOARD)
        }
    }

    if (state.isTrialExpiredOrLocked) {
        TrialLockScreen(
            companyId = state.companyId,
            companyName = state.companyName,
            logoDataUrl = state.logoDataUrl,
            ownerEmail = userEmail,
            ownerName = state.currentUserName,
            licenseRecord = state.licenseRecord,
            salesConfig = state.platformSalesConfig,
            onRefreshCheck = { /* real-time snapshot listener updates automatically */ },
            onSwitchCompany = onAddOrJoinCompany,
            onSignOut = onSignOut
        )
        return
    }

    ExpressiveAuroraBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(a2.brandDeep, a2.brandDark, a2.brandPrimary, a2.brandBright)
                                )
                            )
                    ) {
                        // Subtle atmospheric accent & light blooms inside the header
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                color = a2.brandAccentBright.copy(alpha = 0.16f),
                                radius = size.maxDimension * 0.36f,
                                center = Offset(size.width * 0.08f, size.height * 0.25f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.07f),
                                radius = size.maxDimension * 0.28f,
                                center = Offset(size.width * 0.88f, size.height * 0.85f)
                            )
                        }
                        Column {
                            TopAppBar(
                                navigationIcon = {
                                    if (isNewSaleScreen) {
                                        LiveIconButton(
                                            onClick = { viewModel.navigateBackFromNewSale() },
                                            modifier = Modifier.testTag("top_bar_back_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "رجوع",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                },
                                title = {
                                    if (isNewSaleScreen) {
                                        Column {
                                            Text(
                                                text = if (state.isProformaDraft) {
                                                    "فاتورة مبدئية (عرض سعر)"
                                                } else {
                                                    "فاتورة مبيعات جديدة"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (state.isProformaDraft) {
                                                    "لا يتم خصم المخزون"
                                                } else {
                                                    "يُخصم تلقائياً من المخزون عند الحفظ"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = a2.brandAccentBright,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { showCompanySwitcher = true }
                                                .padding(vertical = 2.dp, horizontal = 2.dp)
                                                .testTag("top_bar_company_switcher")
                                        ) {
                                            CompanyLogoBadge(
                                                logoDataUrl = state.logoDataUrl,
                                                companyName = state.companyName,
                                                width = 56.dp,
                                                height = 36.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = state.companyName.ifBlank { "شركة مستلزمات الأسنان" },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowDropDown,
                                                        contentDescription = "تبديل الشركة",
                                                        tint = a2.brandAccentBright,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = a2.brandAccentBright
                                                ) {
                                                    Text(
                                                        text = "إدارة • Admin",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 10.sp,
                                                        color = a2.onBrandAccentContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                actions = {
                                    if (!isNewSaleScreen && state.isPlatformFounder) {
                                        LiveIconButton(
                                            onClick = { showFounderConsole = true },
                                            modifier = Modifier.testTag("top_bar_founder_console_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AdminPanelSettings,
                                                contentDescription = "لوحة المبيعات والتفعيل للمؤسس",
                                                tint = Color(0xFFFFD54F)
                                            )
                                        }
                                    }
                                    if (!isNewSaleScreen) {
                                        LiveIconButton(
                                            onClick = { showSettingsSheet = true },
                                            modifier = Modifier.testTag("top_bar_settings_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = "الإعدادات",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent,
                                    titleContentColor = Color.White
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                a2.brandAccentBright.copy(alpha = 0.12f),
                                                a2.brandAccentBright.copy(alpha = 0.92f),
                                                a2.brandAccentBright.copy(alpha = 0.12f)
                                            )
                                        )
                                    )
                            )
                            if (!state.isOnline || state.hasPendingWrites) {
                                Surface(
                                    color = if (!state.isOnline) Color(0xFF7A3E00) else Color(0xFF005A52),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (!state.isOnline) Icons.Default.CloudOff else Icons.Default.Sync,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (!state.isOnline) {
                                                "دون إنترنت — محفوظ محلياً وسيتزامن تلقائياً"
                                            } else {
                                                "جاري مزامنة التغييرات مع الخادم..."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useNavRail && !isNewSaleScreen) {
                        ExpressiveFloatingNavBar(
                            destinations = navDestinations,
                            selectedTab = state.selectedTab,
                            proformaCount = proformaCount,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                ) {
                    if (useNavRail && !isNewSaleScreen) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = if (a2.isDark) 0.dp else 2.dp,
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            NavigationRail(
                                containerColor = Color.Transparent,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(12.dp))
                                navDestinations.forEach { dest ->
                                    val selected = state.selectedTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            NavTabIcon(
                                                dest = dest,
                                                selected = selected,
                                                badgeCount = if (dest.tab == AppTab.INVOICES) proformaCount else 0
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.tab.labelAr,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedTextColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        } else {
                            AnimatedContent(
                                targetState = state.selectedTab,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(240)) + scaleIn(
                                        initialScale = 0.965f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )) togetherWith (fadeOut(animationSpec = tween(160)) + scaleOut(
                                        targetScale = 0.985f,
                                        animationSpec = tween(160)
                                    ))
                                },
                                label = "tab_transition"
                            ) { targetTab ->
                                when (targetTab) {
                                    AppTab.DASHBOARD -> DashboardScreen(
                                        exchangeRate = state.exchangeRate,
                                        egpExchangeRate = state.egpExchangeRate,
                                        baseCurrency = state.baseCurrency,
                                        expiryAlertDays = state.expiryAlertDays,
                                        products = state.products,
                                        invoices = state.invoices,
                                        customers = state.customers,
                                        customerRecords = state.customerRecords,
                                        cartItemCount = state.cartItemCount,
                                        cartIsProforma = state.isProformaDraft,
                                        isCeo = state.isCeo,
                                        archivedCount = state.archivedInvoices.size,
                                        teamCount = state.members.size,
                                        inviteCode = state.inviteCode,
                                        totalReceivablesUsd = state.totalReceivablesUsd,
                                        debtorsCount = state.debtorsCount,
                                        trialDaysLeft = state.licenseRecord?.takeIf { !it.isActiveLifetime }?.remainingDays(),
                                        isLifetimeActive = state.licenseRecord?.isActiveLifetime == true,
                                        onOpenDebtsLedger = { showDebtsSheet = true },
                                        onOpenTeam = { showTeamSheet = true },
                                        onOpenBranding = { showBrandingSheet = true },
                                        onViewArchivedInvoices = { viewModel.openInvoicesWithFilter(InvoiceFilters.ARCHIVE) },
                                        onViewExpiringProducts = { viewModel.openInventoryWithFilter(Product.STATUS_EXPIRING_SOON) },
                                        onViewExpiredProducts = { viewModel.openInventoryWithFilter(Product.STATUS_EXPIRED) },
                                        onAddCustomer = { name, phone -> viewModel.addCustomer(name, phone, selectAfterAdd = false) },
                                        onUpdateCustomerPhone = { name, phone -> viewModel.updateCustomerPhone(name, phone) },
                                        onStartNewSale = { viewModel.openNewSale(InvoiceTypes.FINAL) },
                                        onStartProformaInvoice = { viewModel.openNewSale(InvoiceTypes.PROFORMA) },
                                        onResumeCart = { viewModel.openNewSale(state.selectedInvoiceType) },
                                        onViewProformaInvoices = { viewModel.openInvoicesWithFilter(InvoiceFilters.PROFORMA) },
                                        onViewLowStock = { viewModel.openInventoryWithFilter(Product.STATUS_LOW) },
                                        onViewOutStock = { viewModel.openInventoryWithFilter(Product.STATUS_OUT) },
                                        onViewAllInventory = { viewModel.openInventoryWithFilter(Product.STATUS_ALL) }
                                    )

                                    AppTab.NEW_SALE -> NewSaleScreen(
                                        products = state.products,
                                        customers = state.customers,
                                        exchangeRate = state.exchangeRate,
                                        egpExchangeRate = state.egpExchangeRate,
                                        baseCurrency = state.baseCurrency,
                                        proformaCurrency = state.effectiveProformaCurrency,
                                        invoiceType = state.selectedInvoiceType,
                                        selectedCustomer = state.selectedCustomer,
                                        paymentMethod = state.paymentMethod,
                                        discountText = state.discountText,
                                        initialPaidText = state.initialPaidText,
                                        bankakRefText = state.bankakRefText,
                                        cart = state.cart,
                                        onInvoiceTypeChange = viewModel::setInvoiceType,
                                        onProformaCurrencyChange = viewModel::setProformaCurrency,
                                        onSelectCustomer = viewModel::setSelectedCustomer,
                                        onAddCustomer = { name, phone -> viewModel.addCustomer(name, phone, selectAfterAdd = true) },
                                        onSelectPaymentMethod = viewModel::setPaymentMethod,
                                        onDiscountChange = viewModel::setDiscountText,
                                        onInitialPaidChange = viewModel::setInitialPaidText,
                                        onBankakRefChange = viewModel::setBankakRefText,
                                        onIncrementItem = viewModel::incrementCartItem,
                                        onDecrementItem = viewModel::decrementCartItem,
                                        onSetItemQuantity = viewModel::setCartItemQuantity,
                                        onRemoveItem = viewModel::removeFromCart,
                                        onClearCart = viewModel::clearCart,
                                        onSaveInvoice = viewModel::saveCurrentInvoice
                                    )

                                    AppTab.INVENTORY -> InventoryScreen(
                                        products = state.products,
                                        exchangeRate = state.exchangeRate,
                                        egpExchangeRate = state.egpExchangeRate,
                                        baseCurrency = state.baseCurrency,
                                        expiryAlertDays = state.expiryAlertDays,
                                        statusFilter = state.inventoryStatusFilter,
                                        isCeo = state.isCeo,
                                        onStatusFilterChange = viewModel::setInventoryStatusFilter,
                                        onSaveProduct = { code, name, cat, qty, reorder, costUsd, sellUsd, costCurr, costAmt, sellSdgOvr, expiry ->
                                            viewModel.saveProduct(code, name, cat, qty, reorder, costUsd, sellUsd, costCurr, costAmt, sellSdgOvr, expiry)
                                        },
                                        onQuickRestock = viewModel::quickRestock,
                                        onDeleteProduct = viewModel::deleteProduct
                                    )

                                    AppTab.INVOICES -> InvoicesScreen(
                                        invoices = state.invoices,
                                        activeInvoiceNo = state.activeInvoiceNo,
                                        invoiceFilter = state.invoiceListFilter,
                                        companyName = state.companyName,
                                        logoDataUrl = state.logoDataUrl,
                                        primaryColorHex = state.primaryColorHex,
                                        accentColorHex = state.accentColorHex,
                                        bankakAccountNumber = state.bankakAccountNumber,
                                        bankakAccountName = state.bankakAccountName,
                                        liveRate = state.exchangeRate,
                                        egpRate = state.egpExchangeRate,
                                        baseCurrency = state.baseCurrency,
                                        customerPhoneLookup = state::customerPhoneFor,
                                        isCeo = state.isCeo,
                                        archivedInvoices = state.archivedInvoices,
                                        members = state.members,
                                        salesmanFilterUid = state.invoiceSalesmanFilterUid,
                                        onSalesmanFilterChange = viewModel::setInvoiceSalesmanFilter,
                                        onFilterChange = viewModel::setInvoiceListFilter,
                                        onSelectInvoice = viewModel::selectInvoice,
                                        onUpdatePaymentStatus = viewModel::updateInvoicePaymentStatus,
                                        onUpdateInvoiceCurrency = viewModel::updateInvoiceCurrency,
                                        onConvertProformaToFinal = viewModel::convertProformaToFinal,
                                        onEditProformaInCart = { inv -> viewModel.loadInvoiceIntoCart(inv, InvoiceTypes.PROFORMA) },
                                        onDeleteProforma = { invNo ->
                                            state.invoices.firstOrNull { it.invoiceNo == invNo }?.let(viewModel::softDeleteInvoice)
                                        },
                                        onSoftDeleteInvoice = viewModel::softDeleteInvoice,
                                        onDeleteInvoicePermanently = viewModel::deleteInvoicePermanently,
                                        onRestoreInvoice = viewModel::restoreArchivedInvoice,
                                        onOpenDebtsLedger = { showDebtsSheet = true },
                                        onStartNewSale = { viewModel.openNewSale(InvoiceTypes.FINAL) },
                                        onStartProforma = { viewModel.openNewSale(InvoiceTypes.PROFORMA) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showCompanySwitcher) {
                CompanySwitcherSheet(
                    companies = companies,
                    activeCompanyId = activeCompany.companyId,
                    userEmail = userEmail,
                    canCreateNewCompany = canCreateNewCompany,
                    onSelectCompany = onSelectCompany,
                    onAddOrJoinCompany = onAddOrJoinCompany,
                    onEditBranding = { showBrandingSheet = true },
                    onSignOut = onSignOut,
                    onDismiss = { showCompanySwitcher = false }
                )
            }

            if (showBrandingSheet && state.isCeo) {
                CompanyBrandingSheet(
                    currentName = state.companyName,
                    currentLogoDataUrl = state.logoDataUrl,
                    currentPrimaryHex = state.primaryColorHex,
                    currentAccentHex = state.accentColorHex,
                    currentBankakAccountNumber = state.bankakAccountNumber,
                    currentBankakAccountName = state.bankakAccountName,
                    showBackButton = returnToSettings,
                    onSave = viewModel::updateCompanyBranding,
                    onDismiss = {
                        showBrandingSheet = false
                        if (returnToSettings) {
                            returnToSettings = false
                            showSettingsSheet = true
                        }
                    }
                )
            }

            if (showSettingsSheet) {
                SettingsSheet(
                    companyName = state.companyName,
                    userEmail = userEmail,
                    userDisplayName = state.currentUserName,
                    isOwner = state.isCurrentUserOwner,
                    companies = companies,
                    activeCompanyId = activeCompany.companyId,
                    canCreateNewCompany = canCreateNewCompany,
                    exchangeRate = state.exchangeRate,
                    egpExchangeRate = state.egpExchangeRate,
                    baseCurrency = state.baseCurrency,
                    expiryAlertDays = state.expiryAlertDays,
                    themeMode = themeMode,
                    inviteCode = state.inviteCode,
                    isCeo = state.isCeo,
                    initialExpandedSection = lastSettingsSection,
                    onExpandedSectionChange = { lastSettingsSection = it },
                    onThemeModeChange = onThemeModeChange,
                    onUpdateBaseCurrency = viewModel::updateBaseCurrency,
                    onUpdateUsdRate = viewModel::updateExchangeRate,
                    onUpdateEgpRate = viewModel::updateEgpExchangeRate,
                    onUpdateExpiryAlertDays = viewModel::updateExpiryAlertDays,
                    onOpenBranding = {
                        returnToSettings = true
                        showSettingsSheet = false
                        showBrandingSheet = true
                    },
                    onOpenTeam = {
                        returnToSettings = true
                        showSettingsSheet = false
                        showTeamSheet = true
                    },
                    onSelectCompany = onSelectCompany,
                    onAddOrJoinCompany = onAddOrJoinCompany,
                    onSignOut = onSignOut,
                    onDismiss = {
                        showSettingsSheet = false
                        if (!returnToSettings) {
                            lastSettingsSection = SettingsSection.NONE
                        }
                    }
                )
            }

            if (showTeamSheet && state.isCeo) {
                val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
                CeoTeamSheet(
                    companyName = state.companyName,
                    inviteCode = state.inviteCode,
                    isInviteCodeActive = state.isInviteCodeActive,
                    members = state.members,
                    activeInvoices = state.invoices,
                    founderUid = state.founderUid,
                    isFounder = state.isFounder,
                    showBackButton = returnToSettings,
                    onToggleInviteActive = viewModel::toggleInviteCodeActive,
                    onToggleMemberActive = viewModel::setMemberActive,
                    onMessage = { msg ->
                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onDismiss = {
                        showTeamSheet = false
                        if (returnToSettings) {
                            returnToSettings = false
                            showSettingsSheet = true
                        }
                    }
                )
            }

            if (showDebtsSheet) {
                CustomerDebtsSheet(
                    companyName = state.companyName,
                    debts = state.customerDebts,
                    liveRate = state.exchangeRate,
                    onAddPayment = viewModel::addCustomerPayment,
                    onDeletePayment = viewModel::deleteCustomerPayment,
                    onUpdatePhone = { name, phone -> viewModel.updateCustomerPhone(name, phone) },
                    onDismiss = { showDebtsSheet = false }
                )
            }

            if (showFounderConsole && state.isPlatformFounder) {
                FounderConsoleSheet(
                    licenses = state.allLicenses,
                    salesConfig = state.platformSalesConfig,
                    isLoading = state.isLoadingAllLicenses,
                    errorMessage = state.allLicensesError,
                    onRefresh = viewModel::refreshAllLicenses,
                    onActivateLifetime = viewModel::founderActivateLifetime,
                    onExtendTrial = viewModel::founderExtendTrial,
                    onSetLocked = viewModel::founderSetLocked,
                    onSaveSalesConfig = viewModel::founderSaveSalesConfig,
                    onDismiss = { showFounderConsole = false }
                )
            }
        }
    }
}

/**
 * Floating pill navigation bar inspired by Material 3 Expressive:
 * detached luminous capsule with morphing active pill indicator and springy icon physics.
 */
@Composable
private fun ExpressiveFloatingNavBar(
    destinations: List<NavDestination>,
    selectedTab: AppTab,
    proformaCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    val a2 = LocalA2Colors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = if (a2.isDark) 4.dp else 8.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (a2.isDark) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val selected = selectedTab == dest.tab
                    val interaction = remember { MutableInteractionSource() }
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pill_color"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "nav_content_color"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .livePressScale(interaction, 0.92f)
                            .clip(CircleShape)
                            .background(pillColor)
                            .clickable(
                                interactionSource = interaction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = { onSelectTab(dest.tab) }
                            )
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            NavTabIcon(
                                dest = dest,
                                selected = selected,
                                badgeCount = if (dest.tab == AppTab.INVOICES) proformaCount else 0,
                                tint = contentColor
                            )
                            Text(
                                text = dest.tab.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    dest: NavDestination,
    selected: Boolean,
    badgeCount: Int,
    tint: Color = Color.Unspecified
) {
    val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.18f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_icon_scale"
    )
    val liftY by animateFloatAsState(
        targetValue = if (selected) -1.5f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_icon_lift"
    )
    val wiggle = remember { Animatable(0f) }
    val firstRun = remember { booleanArrayOf(true) }
    LaunchedEffect(selected) {
        if (firstRun[0]) {
            firstRun[0] = false
            return@LaunchedEffect
        }
        if (selected) {
            wiggle.snapTo(-10f)
            wiggle.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else {
            wiggle.snapTo(0f)
        }
    }
    val iconModifier = Modifier
        .size(22.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = liftY
            rotationZ = wiggle.value
        }
    val resolvedTint = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = LocalA2Colors.current.brandAccentBright,
                    contentColor = LocalA2Colors.current.onBrandAccentContainer
                ) {
                    Text(text = badgeCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = dest.tab.labelAr,
                tint = resolvedTint,
                modifier = iconModifier
            )
        }
    } else {
        Icon(
            imageVector = iconVector,
            contentDescription = dest.tab.labelAr,
            tint = resolvedTint,
            modifier = iconModifier
        )
    }
}
