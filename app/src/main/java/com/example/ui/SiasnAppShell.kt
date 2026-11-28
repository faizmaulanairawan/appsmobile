package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.BiometricAvailability
import com.example.data.PortalRole
import com.example.notifications.RadarReminderManager
import com.example.ui.components.AnimatedEntrance
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.ModernUtilityTile
import com.example.ui.components.SiasnAmbientBackground
import com.example.ui.components.SiasnBrandCrest
import com.example.ui.components.SiasnButtonShape
import com.example.ui.components.SiasnConfettiOverlay
import com.example.ui.components.SiasnConnectivityBanner
import com.example.ui.components.SiasnFloatingBottomBar
import com.example.ui.components.SiasnFloatingNavRail
import com.example.ui.components.SiasnFloatingSnackbarHost
import com.example.ui.components.SiasnFormSheet
import com.example.ui.components.SiasnLoadingSkeletonScreen
import com.example.ui.components.SiasnNavDestination
import com.example.ui.components.SiasnSilkEasing
import com.example.ui.components.SiasnThemeModeSelector
import com.example.ui.components.ThemeModeAnimatedIcon
import com.example.ui.components.VerifySkQrDialog
import com.example.ui.components.rememberIsNetworkOnline
import com.example.ui.components.shouldCelebrateToast
import com.example.ui.components.springClickable
import com.example.ui.screens.BackupRestoreDialog
import com.example.ui.screens.BellAlertsDialog
import com.example.ui.screens.BezetingScreen
import com.example.ui.screens.BiometricSecurityDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExecutiveReportDialog
import com.example.ui.screens.GasApiDialog
import com.example.ui.screens.HolidaysManagerDialog
import com.example.ui.screens.LayananScreen
import com.example.ui.screens.MasterStrukturDialog
import com.example.ui.screens.NotifConfigDialog
import com.example.ui.screens.PegawaiScreen
import com.example.ui.screens.PresensiTppDialog
import com.example.ui.screens.QuickSearchDialog
import com.example.ui.screens.RiwayatScreen
import com.example.ui.screens.RoleSwitcherDialog
import com.example.ui.screens.TeamRbacDialog
import com.example.ui.screens.TemplateConfigDialog
import com.example.ui.theme.SiasnTheme
import com.example.ui.theme.SiasnThemeMode

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_PEGAWAI = "pegawai"
const val ROUTE_BEZETING = "bezeting"
const val ROUTE_LAYANAN = "layanan"
const val ROUTE_RIWAYAT = "riwayat"

private val SIASN_DESTINATIONS = listOf(
    SiasnNavDestination(ROUTE_DASHBOARD, "Beranda", Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_dashboard"),
    SiasnNavDestination(ROUTE_PEGAWAI, "ASN", Icons.Rounded.Badge, Icons.Outlined.Badge, "nav_pegawai"),
    SiasnNavDestination(ROUTE_BEZETING, "Bezeting", Icons.Rounded.AccountTree, Icons.Outlined.AccountTree, "nav_bezeting"),
    SiasnNavDestination(ROUTE_LAYANAN, "Layanan", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, "nav_layanan"),
    SiasnNavDestination(ROUTE_RIWAYAT, "Riwayat", Icons.Rounded.HistoryEdu, Icons.Outlined.HistoryEdu, "nav_riwayat")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiasnAppShell(
    viewModel: SiasnViewModel,
    userDisplayName: String,
    userEmail: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    themeMode: SiasnThemeMode = if (isDarkTheme) SiasnThemeMode.DARK else SiasnThemeMode.LIGHT,
    onSelectThemeMode: (SiasnThemeMode) -> Unit = { onToggleTheme() },
    biometricEnabled: Boolean = false,
    autoLockOnBackground: Boolean = true,
    biometricAvailability: BiometricAvailability = BiometricAvailability.NO_HARDWARE,
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleAutoLock: (Boolean) -> Unit = {},
    onLockNow: () -> Unit = {},
    onOpenBiometricEnroll: () -> Unit = {}
) {
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val selectedBatchIds by viewModel.selectedBatchIds.collectAsStateWithLifecycle()
    val gasServerLogs by viewModel.gasServerLogs.collectAsStateWithLifecycle()
    val isGasSyncing by viewModel.isGasSyncing.collectAsStateWithLifecycle()
    val isUploadingArsip by viewModel.isUploadingArsip.collectAsStateWithLifecycle()
    val arsipDriveFeedback by viewModel.arsipDriveFeedback.collectAsStateWithLifecycle()
    val notifTestFeedback by viewModel.notifTestFeedback.collectAsStateWithLifecycle()
    val lastGasSyncInfo by viewModel.lastGasSyncInfo.collectAsStateWithLifecycle()
    val selectedProfileNip by viewModel.selectedProfileNip.collectAsStateWithLifecycle()
    val appContext = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val isOnline by rememberIsNetworkOnline()
    var confettiTriggerCount by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            if (shouldCelebrateToast(msg)) {
                confettiTriggerCount += 1
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    when (val state = dataState) {
        is SiasnDataState.Loading -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SiasnFloatingSnackbarHost(snackbarHostState) }
            ) { padding ->
                SiasnLoadingSkeletonScreen(
                    userSubtitle = userEmail.ifBlank { userDisplayName },
                    modifier = Modifier.padding(padding)
                )
            }
        }

        is SiasnDataState.Error -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SiasnFloatingSnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 460.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = SiasnTheme.colors.danger,
                                modifier = Modifier.size(40.dp)
                            )
                            Text("Gagal Memuat Workspace", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onSignOut, shape = SiasnButtonShape) {
                                    Text("Keluar Akun")
                                }
                                Button(onClick = { viewModel.resetDemoData() }, shape = SiasnButtonShape) {
                                    Text("Pulihkan Data")
                                }
                            }
                        }
                    }
                }
            }
        }

        is SiasnDataState.Ready -> {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

            fun navigateTo(route: String) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            var showBellDialog by remember { mutableStateOf(false) }
            var showSearchDialog by remember { mutableStateOf(false) }
            var showRoleDialog by remember { mutableStateOf(false) }
            var showTemplateDialog by remember { mutableStateOf(false) }
            var showHolidaysDialog by remember { mutableStateOf(false) }
            var showNotifDialog by remember { mutableStateOf(false) }
            var showGasDialog by remember { mutableStateOf(false) }
            var showBackupDialog by remember { mutableStateOf(false) }
            var showVerifyQrDialog by remember { mutableStateOf(false) }
            var showBiometricDialog by remember { mutableStateOf(false) }
            var showSignOutConfirm by remember { mutableStateOf(false) }
            var showToolsSheet by remember { mutableStateOf(false) }
            var showAjukanExternal by remember { mutableStateOf(false) }
            var showAddPegawaiExternal by remember { mutableStateOf(false) }
            var showMasterStrukturDialog by remember { mutableStateOf(false) }
            var showExecutiveReportDialog by remember { mutableStateOf(false) }
            var showPresensiTppDialog by remember { mutableStateOf(false) }
            var showTeamRbacDialog by remember { mutableStateOf(false) }

            val activeRole = state.effectiveRole
            val canEditAsn = activeRole == PortalRole.Admin
            val gasAutoSyncReady = state.config.gasEnabled && state.config.gasWebAppUrl.isNotBlank()
            val pendingLayananCount = remember(state.layanan) {
                state.layanan.count { it.status == "Menunggu Verifikasi" || it.status == "BTL (Berkas Tidak Lengkap)" }
            }
            val navBadgeCounts = remember(pendingLayananCount) {
                if (pendingLayananCount > 0) mapOf(ROUTE_LAYANAN to pendingLayananCount) else emptyMap()
            }
            val alertCount = remember(pendingLayananCount, state.radarEvents) {
                pendingLayananCount +
                    state.radarEvents.count { !it.alreadyQueued && !it.blockedByGuardrail }
            }
            LaunchedEffect(state.radarEvents, state.layanan) {
                val menunggu = state.layanan.count { it.status == "Menunggu Verifikasi" }
                val btl = state.layanan.count { it.status == "BTL (Berkas Tidak Lengkap)" }
                RadarReminderManager.cacheRadarSnapshot(appContext, state.radarEvents, menunggu, btl)
            }

            var isPegawaiScrolled by remember { mutableStateOf(false) }
            var isLayananScrolled by remember { mutableStateOf(false) }
            val showFab = (currentRoute == ROUTE_PEGAWAI && canEditAsn) || currentRoute == ROUTE_LAYANAN
            val fabExpanded = when (currentRoute) {
                ROUTE_PEGAWAI -> !isPegawaiScrolled
                ROUTE_LAYANAN -> !isLayananScrolled
                else -> true
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SiasnFloatingSnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        AnimatedVisibility(
                            visible = showFab,
                            enter = slideInVertically(
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f)
                            ) { it / 2 } + scaleIn(
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 340f),
                                initialScale = 0.78f
                            ) + fadeIn(tween(240, easing = SiasnSilkEasing)),
                            exit = slideOutVertically(tween(200, easing = SiasnSilkEasing)) { it / 2 } +
                                scaleOut(tween(180), targetScale = 0.8f) + fadeOut(tween(180))
                        ) {
                            when (currentRoute) {
                                ROUTE_PEGAWAI -> {
                                    ExtendedFloatingActionButton(
                                        expanded = fabExpanded,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showAddPegawaiExternal = true
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 1.dp),
                                        icon = { Icon(Icons.Rounded.PersonAddAlt1, contentDescription = "Tambah ASN") },
                                        text = { Text("Tambah ASN", fontWeight = FontWeight.Bold) },
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.testTag("fab_add_pegawai")
                                    )
                                }
                                ROUTE_LAYANAN -> {
                                    ExtendedFloatingActionButton(
                                        expanded = fabExpanded,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showAjukanExternal = true
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 1.dp),
                                        icon = { Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = "Ajukan Usulan") },
                                        text = { Text("Ajukan Usulan", fontWeight = FontWeight.Bold) },
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.testTag("fab_ajukan_layanan")
                                    )
                                }
                            }
                        }
                    },
                    topBar = {
                        val ext = SiasnTheme.colors
                        val headerTitleColor = MaterialTheme.colorScheme.onBackground
                        val headerSubColor = MaterialTheme.colorScheme.onSurfaceVariant
                        val headerBtnBg = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.42f else 0.50f)
                        val headerBtnTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
                        val toolsBtnBg = MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.16f else 0.10f)
                        val toolsBtnTint = MaterialTheme.colorScheme.primary

                        Column(modifier = Modifier.background(Color.Transparent)) {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent,
                                    scrolledContainerColor = Color.Transparent,
                                    titleContentColor = headerTitleColor,
                                    actionIconContentColor = headerBtnTint
                                ),
                                navigationIcon = {
                                    SiasnBrandCrest(
                                        size = 38.dp,
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                                    )
                                },
                                title = {
                                    Column(modifier = Modifier.padding(end = 6.dp)) {
                                        Text(
                                            text = "SNIPERS",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = headerTitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "System Information Personel • ${state.config.namaInstansi}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = headerSubColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                actions = {
                                    val badgePulseState = if (alertCount > 0) {
                                        val inf = rememberInfiniteTransition(label = "bell_badge_pulse")
                                        inf.animateFloat(
                                            initialValue = 1f,
                                            targetValue = 1.14f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(950, easing = SiasnSilkEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "bell_pulse_scale"
                                        )
                                    } else {
                                        null
                                    }
                                    IconButton(
                                        onClick = { showBellDialog = true },
                                        modifier = Modifier.testTag("top_bell_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(headerBtnBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (alertCount > 0) {
                                                        Badge(
                                                            modifier = Modifier.graphicsLayer {
                                                                val s = badgePulseState?.value ?: 1f
                                                                scaleX = s
                                                                scaleY = s
                                                            }
                                                        ) { Text(if (alertCount > 99) "99+" else alertCount.toString()) }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.NotificationsActive,
                                                    contentDescription = "Peringatan Sistem",
                                                    tint = headerBtnTint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { showToolsSheet = true },
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .testTag("top_tools_menu_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(toolsBtnBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Widgets,
                                                contentDescription = "Pusat Utilitas & Pengaturan",
                                                tint = toolsBtnTint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            )

                            // Seamless floating status pills: Role & Spreadsheet Auto-Sync indicator
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.42f else 0.50f),
                                    border = BorderStroke(0.7.dp, ext.cardBorder.copy(alpha = 0.38f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .springClickable(pressedScale = 0.95f) {
                                            if (state.isSharedWorkspace) showTeamRbacDialog = true else showRoleDialog = true
                                        }
                                        .testTag("top_role_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.isSharedWorkspace) Icons.Rounded.Groups else Icons.Rounded.SwapHoriz,
                                            contentDescription = "Ganti Peran",
                                            tint = ext.accentPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (state.isSharedWorkspace) {
                                                "Tim: ${activeRole.badge}"
                                            } else {
                                                "Peran: ${activeRole.badge}"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                val (targetSyncBg, targetSyncFg, syncIcon, syncLabel) = when {
                                    isGasSyncing -> QuadSync(
                                        ext.info.copy(alpha = if (ext.isDark) 0.16f else 0.10f),
                                        ext.info,
                                        Icons.Rounded.CloudSync,
                                        "Menyinkronkan..."
                                    )
                                    gasAutoSyncReady -> QuadSync(
                                        ext.success.copy(alpha = if (ext.isDark) 0.16f else 0.10f),
                                        ext.success,
                                        Icons.Rounded.CloudDone,
                                        "Auto-Sync Aktif"
                                    )
                                    else -> QuadSync(
                                        MaterialTheme.colorScheme.surface.copy(alpha = if (ext.isDark) 0.42f else 0.50f),
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                        Icons.Rounded.CloudOff,
                                        "Spreadsheet Nonaktif"
                                    )
                                }
                                val syncBg by animateColorAsState(targetValue = targetSyncBg, animationSpec = tween(250), label = "sync_bg")
                                val syncFg by animateColorAsState(targetValue = targetSyncFg, animationSpec = tween(250), label = "sync_fg")
                                val syncRotationState = if (isGasSyncing) {
                                    val inf = rememberInfiniteTransition(label = "sync_spin")
                                    inf.animateFloat(
                                        initialValue = 0f,
                                        targetValue = 360f,
                                        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                                        label = "sync_angle"
                                    )
                                } else {
                                    null
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = syncBg,
                                    border = BorderStroke(0.7.dp, ext.cardBorder.copy(alpha = 0.36f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .springClickable(pressedScale = 0.95f) { showGasDialog = true }
                                        .testTag("top_sync_status_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = syncIcon,
                                            contentDescription = "Status Sinkronisasi Spreadsheet",
                                            tint = syncFg,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .graphicsLayer { rotationZ = syncRotationState?.value ?: 0f }
                                        )
                                        AnimatedContent(
                                            targetState = syncLabel,
                                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                                            label = "sync_label"
                                        ) { lbl ->
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = syncFg,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            SiasnConnectivityBanner(isOnline = isOnline)

                            if (isBusy || isGasSyncing) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                                    trackColor = Color.Transparent
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            SiasnFloatingBottomBar(
                                destinations = SIASN_DESTINATIONS,
                                currentRoute = currentRoute,
                                badgeCounts = navBadgeCounts,
                                onNavigate = { navigateTo(it) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            SiasnFloatingNavRail(
                                destinations = SIASN_DESTINATIONS,
                                currentRoute = currentRoute,
                                badgeCounts = navBadgeCounts,
                                onNavigate = { navigateTo(it) }
                            )
                        }

                        PullToRefreshBox(
                            isRefreshing = isBusy || isGasSyncing,
                            onRefresh = {
                                if (gasAutoSyncReady) {
                                    viewModel.pullFromGas(state.config.gasWebAppUrl, state.config.gasSecretKey)
                                } else {
                                    viewModel.showToast("Data Firestore sudah mutakhir secara real-time.")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val routeOrder = remember {
                                    SIASN_DESTINATIONS.mapIndexed { idx, d -> d.route to idx }.toMap()
                                }
                                NavHost(
                                    navController = navController,
                                    startDestination = ROUTE_DASHBOARD,
                                    enterTransition = {
                                        val fromIdx = routeOrder[initialState.destination.route] ?: 0
                                        val toIdx = routeOrder[targetState.destination.route] ?: 0
                                        val dir = if (toIdx >= fromIdx) 1 else -1
                                        slideInHorizontally(
                                            animationSpec = tween(340, easing = SiasnSilkEasing)
                                        ) { (it * 0.24f * dir).toInt() } +
                                            scaleIn(
                                                animationSpec = tween(340, easing = SiasnSilkEasing),
                                                initialScale = 0.96f
                                            ) +
                                            fadeIn(tween(300, easing = SiasnSilkEasing))
                                    },
                                    exitTransition = {
                                        val fromIdx = routeOrder[initialState.destination.route] ?: 0
                                        val toIdx = routeOrder[targetState.destination.route] ?: 0
                                        val dir = if (toIdx >= fromIdx) 1 else -1
                                        slideOutHorizontally(
                                            animationSpec = tween(260, easing = SiasnSilkEasing)
                                        ) { -(it * 0.14f * dir).toInt() } +
                                            scaleOut(
                                                animationSpec = tween(260, easing = SiasnSilkEasing),
                                                targetScale = 0.97f
                                            ) +
                                            fadeOut(tween(200))
                                    },
                                    popEnterTransition = {
                                        val fromIdx = routeOrder[initialState.destination.route] ?: 0
                                        val toIdx = routeOrder[targetState.destination.route] ?: 0
                                        val dir = if (toIdx >= fromIdx) 1 else -1
                                        slideInHorizontally(
                                            animationSpec = tween(340, easing = SiasnSilkEasing)
                                        ) { (it * 0.24f * dir).toInt() } +
                                            scaleIn(
                                                animationSpec = tween(340, easing = SiasnSilkEasing),
                                                initialScale = 0.96f
                                            ) +
                                            fadeIn(tween(300, easing = SiasnSilkEasing))
                                    },
                                    popExitTransition = {
                                        val fromIdx = routeOrder[initialState.destination.route] ?: 0
                                        val toIdx = routeOrder[targetState.destination.route] ?: 0
                                        val dir = if (toIdx >= fromIdx) 1 else -1
                                        slideOutHorizontally(
                                            animationSpec = tween(260, easing = SiasnSilkEasing)
                                        ) { -(it * 0.14f * dir).toInt() } +
                                            scaleOut(
                                                animationSpec = tween(260, easing = SiasnSilkEasing),
                                                targetScale = 0.97f
                                            ) +
                                            fadeOut(tween(200))
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 1120.dp)
                                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
                                ) {
                                    composable(ROUTE_DASHBOARD) {
                                        DashboardScreen(
                                            data = state,
                                            userDisplayName = userDisplayName,
                                            onSinkronOtomatis = { viewModel.jalankanSinkronOtomatis() },
                                            onOpenAjukanManual = {
                                                showAjukanExternal = true
                                                navigateTo(ROUTE_LAYANAN)
                                            },
                                            onNavigateToLayanan = { navigateTo(ROUTE_LAYANAN) },
                                            onNavigateToPegawai = { navigateTo(ROUTE_PEGAWAI) },
                                            onSelectPegawai = { nip ->
                                                viewModel.openProfileSheet(nip)
                                                navigateTo(ROUTE_PEGAWAI)
                                            },
                                            themeMode = themeMode,
                                            onOpenVerifyQr = { showVerifyQrDialog = true },
                                            onOpenQuickSearch = { showSearchDialog = true },
                                            onOpenGasSync = { showGasDialog = true },
                                            onToggleTheme = onToggleTheme,
                                            onOpenExecutiveReport = { showExecutiveReportDialog = true },
                                            onOpenPresensiTpp = { showPresensiTppDialog = true },
                                            onOpenTeamRbac = { showTeamRbacDialog = true }
                                        )
                                    }

                                    composable(ROUTE_PEGAWAI) {
                                        PegawaiScreen(
                                            data = state,
                                            selectedProfileNip = selectedProfileNip,
                                            showAddExternal = showAddPegawaiExternal,
                                            onDismissAddExternal = { showAddPegawaiExternal = false },
                                            onSelectProfile = { viewModel.openProfileSheet(it) },
                                            onSavePegawai = { peg, isNew -> viewModel.savePegawai(peg, isNew) },
                                            onDeletePegawai = { viewModel.deletePegawai(it) },
                                            onImportCsv = { csv -> viewModel.importPegawaiCsv(csv) },
                                            onAddPendidikan = { peg, jenjang, prodi, tahun ->
                                                viewModel.addPendidikanToPegawai(peg, jenjang, prodi, tahun)
                                            },
                                            onAddArsip = { peg, jenis, fileName, size, mime, uri ->
                                                viewModel.addArsipToPegawai(peg, jenis, fileName, size, mime, uri)
                                            },
                                            isUploadingArsip = isUploadingArsip,
                                            arsipDriveFeedback = arsipDriveFeedback,
                                            onDismissArsipFeedback = { viewModel.clearArsipDriveFeedback() },
                                            onUploadArsipWithBytes = { peg, jenis, fileName, size, mime, uri, bytes ->
                                                viewModel.addArsipToPegawai(peg, jenis, fileName, size, mime, uri, bytes)
                                            },
                                            onRetryUploadArsip = { peg, arsip, bytes ->
                                                viewModel.retryUploadArsipToDrive(peg, arsip, bytes)
                                            },
                                            onDeleteArsip = { peg, arsip ->
                                                viewModel.deleteArsipFromPegawai(peg, arsip)
                                            },
                                            onForceDeleteArsipLocal = { peg, arsip ->
                                                viewModel.deleteArsipFromPegawai(peg, arsip, forceLocalOnly = true)
                                            },
                                            onSubmitPdm = { peg, cat, dNama, dJp, dThn, kHub, kNama, kTgl ->
                                                viewModel.submitPdm(peg, cat, dNama, dJp, dThn, kHub, kNama, kTgl)
                                            },
                                            onAddSkp = { peg, skp ->
                                                viewModel.addSkpRecord(peg, skp)
                                            },
                                            onUpdatePhoto = { peg, b64 ->
                                                viewModel.updatePegawaiPhoto(peg, b64)
                                            },
                                            onScrolledDownChanged = { isPegawaiScrolled = it },
                                            onShowMessage = { viewModel.showToast(it) }
                                        )
                                    }

                                    composable(ROUTE_BEZETING) {
                                        BezetingScreen(
                                            data = state,
                                            onAddFormasi = { unit, jab, kls, abk ->
                                                viewModel.addFormasiBezeting(unit, jab, kls, abk)
                                            },
                                            onDeleteFormasi = { viewModel.deleteBezeting(it) },
                                            onAddPlt = { jenisTugas, peg, formasi, mulai, selesai ->
                                                viewModel.addPenugasanPlt(jenisTugas, peg, formasi, mulai, selesai)
                                            },
                                            onDeletePlt = { viewModel.deletePlt(it) },
                                            onShowMessage = { viewModel.showToast(it) }
                                        )
                                    }

                                    composable(ROUTE_LAYANAN) {
                                        LayananScreen(
                                            data = state,
                                            selectedBatchIds = selectedBatchIds,
                                            showAjukanExternal = showAjukanExternal,
                                            onDismissAjukanExternal = { showAjukanExternal = false },
                                            onOpenAjukan = { showAjukanExternal = true },
                                            onToggleBatch = { viewModel.toggleBatchSelection(it) },
                                            onClearBatch = { viewModel.clearBatchSelection() },
                                            onBatchProsesBkn = { viewModel.batchVerifikasiProsesBkn() },
                                            onBatchSkKgb = { pass -> viewModel.batchTerbitkanSkKgb(pass) },
                                            onSinkronOtomatis = { viewModel.jalankanSinkronOtomatis() },
                                            onScrolledDownChanged = { isLayananScrolled = it },
                                            onSubmitUsulan = { peg, jenis, cat, slots, cMulai, cSelesai, cHari, mUnit, mJab ->
                                                viewModel.submitUsulanBaru(
                                                    pegawai = peg,
                                                    jenis = jenis,
                                                    catatan = cat,
                                                    slots = slots,
                                                    cutiMulai = cMulai,
                                                    cutiSelesai = cSelesai,
                                                    cutiHariKerja = cHari,
                                                    mutasiUnitTujuan = mUnit,
                                                    mutasiJabatanTujuan = mJab
                                                )
                                            },
                                            onSubmitRevisiBtl = { usl, slots, cat ->
                                                viewModel.submitRevisiBtl(usl, slots, cat)
                                            },
                                            onVerifikasi = { usl, status, cat, durasi ->
                                                viewModel.verifikasiUsulan(usl, status, cat, durasi)
                                            },
                                            onTerbitkanSk = { usl, noSk, tmt, catSk, pass ->
                                                viewModel.terbitkanSkPdf(usl, noSk, tmt, catSk, pass)
                                            },
                                            onDeleteUsulan = { viewModel.deleteUsulan(it) },
                                            onBatchDeleteUsulan = { viewModel.batchDeleteUsulan() },
                                            onUploadSlotToDrive = { nip, nama, jenis, label, fn, mime, bytes ->
                                                viewModel.uploadUsulanSlotToDrive(nip, nama, jenis, label, fn, mime, bytes)
                                            },
                                            onShowMessage = { viewModel.showToast(it) }
                                        )
                                    }

                                    composable(ROUTE_RIWAYAT) {
                                        RiwayatScreen(
                                            data = state,
                                            onDeleteLog = { viewModel.deleteLog(it) },
                                            onClearTabLogs = { logs, label -> viewModel.deleteLogsBatch(logs, label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                SiasnConfettiOverlay(triggerCount = confettiTriggerCount)
            }

            if (showToolsSheet) {
                ModernUtilityMenuSheet(
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    activeRole = activeRole,
                    themeMode = themeMode,
                    gasAutoSyncReady = gasAutoSyncReady,
                    isGasSyncing = isGasSyncing,
                    biometricEnabled = biometricEnabled,
                    biometricAvailability = biometricAvailability,
                    isSharedWorkspace = state.isSharedWorkspace,
                    inviteCount = state.myInvites.size,
                    memberCount = state.config.members.size,
                    presensiCount = state.presensi.size,
                    onDismiss = { showToolsSheet = false },
                    onSinkronRadar = {
                        showToolsSheet = false
                        viewModel.jalankanSinkronOtomatis()
                    },
                    onToggleTheme = {
                        onToggleTheme()
                    },
                    onSelectThemeMode = { mode ->
                        onSelectThemeMode(mode)
                    },
                    onOpenQuickSearch = {
                        showToolsSheet = false
                        showSearchDialog = true
                    },
                    onLockNow = {
                        showToolsSheet = false
                        onLockNow()
                    },
                    onOpenRole = {
                        showToolsSheet = false
                        showRoleDialog = true
                    },
                    onOpenVerifyQr = {
                        showToolsSheet = false
                        showVerifyQrDialog = true
                    },
                    onOpenBiometric = {
                        showToolsSheet = false
                        showBiometricDialog = true
                    },
                    onOpenExecutiveReport = {
                        showToolsSheet = false
                        showExecutiveReportDialog = true
                    },
                    onOpenPresensiTpp = {
                        showToolsSheet = false
                        showPresensiTppDialog = true
                    },
                    onOpenMasterStruktur = {
                        showToolsSheet = false
                        showMasterStrukturDialog = true
                    },
                    onOpenTeamRbac = {
                        showToolsSheet = false
                        showTeamRbacDialog = true
                    },
                    onOpenTemplate = {
                        showToolsSheet = false
                        showTemplateDialog = true
                    },
                    onOpenHolidays = {
                        showToolsSheet = false
                        showHolidaysDialog = true
                    },
                    onOpenNotif = {
                        showToolsSheet = false
                        showNotifDialog = true
                    },
                    onOpenGas = {
                        showToolsSheet = false
                        showGasDialog = true
                    },
                    onOpenBackup = {
                        showToolsSheet = false
                        showBackupDialog = true
                    },
                    onRequestSignOut = {
                        showToolsSheet = false
                        showSignOutConfirm = true
                    }
                )
            }

            if (showBellDialog) {
                BellAlertsDialog(
                    data = state,
                    onDismiss = { showBellDialog = false },
                    onGoLayanan = { navigateTo(ROUTE_LAYANAN) },
                    onGoDashboard = { navigateTo(ROUTE_DASHBOARD) }
                )
            }

            if (showSearchDialog) {
                QuickSearchDialog(
                    data = state,
                    onDismiss = { showSearchDialog = false },
                    onSelectPegawai = { nip ->
                        viewModel.openProfileSheet(nip)
                        navigateTo(ROUTE_PEGAWAI)
                    },
                    onSelectLayanan = { navigateTo(ROUTE_LAYANAN) }
                )
            }

            if (showRoleDialog) {
                RoleSwitcherDialog(
                    currentRole = activeRole,
                    currentNip = state.effectivePortalNip,
                    pegawaiList = state.pegawai,
                    onDismiss = { showRoleDialog = false },
                    onSwitch = { role, nip -> viewModel.switchPortalRole(role, nip) }
                )
            }

            if (showTemplateDialog) {
                TemplateConfigDialog(
                    config = state.config,
                    onDismiss = { showTemplateDialog = false },
                    onSave = { instansi, alamat, pejabat, jabatan, nipPej, kota, pass, pembuka, penutup ->
                        viewModel.saveTemplateConfig(instansi, alamat, pejabat, jabatan, nipPej, kota, pass, pembuka, penutup)
                    }
                )
            }

            if (showHolidaysDialog) {
                HolidaysManagerDialog(
                    holidays = state.holidays,
                    onDismiss = { showHolidaysDialog = false },
                    onAdd = { tgl, nama -> viewModel.addHoliday(tgl, nama) },
                    onDelete = { viewModel.deleteHoliday(it) }
                )
            }

            if (showNotifDialog) {
                NotifConfigDialog(
                    config = state.config,
                    isBusy = isBusy,
                    testFeedback = notifTestFeedback,
                    defaultTestEmail = userEmail,
                    onShowMessage = { msg -> viewModel.showToast(msg) },
                    onDismiss = {
                        viewModel.clearNotifTestFeedback()
                        showNotifDialog = false
                    },
                    onSave = { email, tele, token, chatId, portalUrl, sendRealTest, testEmail ->
                        viewModel.saveNotifConfig(email, tele, token, chatId, portalUrl, sendRealTest, testEmail)
                    }
                )
            }

            if (showGasDialog) {
                GasApiDialog(
                    config = state.config,
                    serverLogs = gasServerLogs,
                    isSyncing = isGasSyncing,
                    lastSyncInfo = lastGasSyncInfo,
                    onDismiss = { showGasDialog = false },
                    onSave = { enabled, url, secret -> viewModel.saveGasConfig(enabled, url, secret) },
                    onPing = { url, secret -> viewModel.pingGas(url, secret) },
                    onPush = { url, secret -> viewModel.pushToGas(url, secret) },
                    onPull = { url, secret -> viewModel.pullFromGas(url, secret) },
                    onCron = { url, secret -> viewModel.triggerGasCron(url, secret) },
                    onShowMessage = { msg -> viewModel.showToast(msg) }
                )
            }

            if (showBackupDialog) {
                BackupRestoreDialog(
                    data = state,
                    onDismiss = { showBackupDialog = false },
                    onRestoreJson = { raw -> viewModel.restoreFromJson(raw) },
                    onResetDemo = { viewModel.resetDemoData() },
                    onShowMessage = { msg -> viewModel.showToast(msg) }
                )
            }

            if (showVerifyQrDialog) {
                VerifySkQrDialog(
                    layananList = state.layanan,
                    onDismiss = { showVerifyQrDialog = false }
                )
            }

            if (showBiometricDialog) {
                BiometricSecurityDialog(
                    biometricEnabled = biometricEnabled,
                    autoLockOnBackground = autoLockOnBackground,
                    availability = biometricAvailability,
                    onDismiss = { showBiometricDialog = false },
                    onToggleBiometric = onToggleBiometric,
                    onToggleAutoLock = onToggleAutoLock,
                    onLockNow = onLockNow,
                    onOpenBiometricEnroll = onOpenBiometricEnroll
                )
            }

            if (showMasterStrukturDialog) {
                MasterStrukturDialog(
                    data = state,
                    onDismiss = { showMasterStrukturDialog = false },
                    onSave = { units, jabs -> viewModel.saveMasterLists(units, jabs) }
                )
            }

            if (showExecutiveReportDialog) {
                ExecutiveReportDialog(
                    data = state,
                    onDismiss = { showExecutiveReportDialog = false },
                    onShowMessage = { msg -> viewModel.showToast(msg) }
                )
            }

            if (showPresensiTppDialog) {
                PresensiTppDialog(
                    data = state,
                    onDismiss = { showPresensiTppDialog = false },
                    onSavePresensi = { rec -> viewModel.savePresensi(rec) },
                    onDeletePresensi = { rec -> viewModel.deletePresensi(rec) },
                    onShowMessage = { msg -> viewModel.showToast(msg) }
                )
            }

            if (showTeamRbacDialog) {
                TeamRbacDialog(
                    data = state,
                    currentUserEmail = viewModel.currentUserEmail.ifBlank { userEmail },
                    onDismiss = { showTeamRbacDialog = false },
                    onInviteMember = { email, name, role, nip ->
                        viewModel.inviteTeamMember(email, name, role, nip)
                    },
                    onRemoveMember = { email -> viewModel.removeTeamMember(email) },
                    onSwitchWorkspace = { ownerUid -> viewModel.switchActiveWorkspace(ownerUid) }
                )
            }

            if (showSignOutConfirm) {
                AlertDialog(
                    onDismissRequest = { showSignOutConfirm = false },
                    icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = SiasnTheme.colors.danger) },
                    title = { Text("Keluar dari Portal SNIPERS") },
                    text = { Text("Anda akan keluar dari sesi akun Google (${userEmail.ifBlank { userDisplayName }}). Data Anda tetap tersimpan aman di Firestore.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                showSignOutConfirm = false
                                onSignOut()
                            },
                            shape = SiasnButtonShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier.testTag("confirm_sign_out_button")
                        ) {
                            Text("Keluar")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSignOutConfirm = false }) { Text("Batal") }
                    }
                )
            }
        }
    }
}

@Composable
private fun ModernUtilityMenuSheet(
    userDisplayName: String,
    userEmail: String,
    activeRole: PortalRole,
    themeMode: SiasnThemeMode,
    gasAutoSyncReady: Boolean,
    isGasSyncing: Boolean,
    biometricEnabled: Boolean,
    biometricAvailability: BiometricAvailability,
    isSharedWorkspace: Boolean,
    inviteCount: Int,
    memberCount: Int,
    presensiCount: Int,
    onDismiss: () -> Unit,
    onSinkronRadar: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectThemeMode: (SiasnThemeMode) -> Unit,
    onOpenQuickSearch: () -> Unit,
    onLockNow: () -> Unit,
    onOpenRole: () -> Unit,
    onOpenVerifyQr: () -> Unit,
    onOpenBiometric: () -> Unit,
    onOpenExecutiveReport: () -> Unit,
    onOpenPresensiTpp: () -> Unit,
    onOpenMasterStruktur: () -> Unit,
    onOpenTeamRbac: () -> Unit,
    onOpenTemplate: () -> Unit,
    onOpenHolidays: () -> Unit,
    onOpenNotif: () -> Unit,
    onOpenGas: () -> Unit,
    onOpenBackup: () -> Unit,
    onRequestSignOut: () -> Unit
) {
    val ext = SiasnTheme.colors
    val isStaff = activeRole in listOf(PortalRole.Admin, PortalRole.Verifikator)

    SiasnFormSheet(
        title = "Pusat Utilitas & Pengaturan",
        subtitle = "Kelola sistem, integrasi & preferensi portal",
        icon = Icons.Rounded.Tune,
        iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
        onDismiss = onDismiss
    ) {
        // 1. User Account & Theme Switch Card
        AnimatedEntrance(index = 0) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.45f else 0.40f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InitialsAvatar(name = userDisplayName.ifBlank { "ASN" }, size = 46.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName.ifBlank { "Pengguna SNIPERS" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = userEmail.ifBlank { "Akun Google Terverifikasi" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = activeRole.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .springClickable(pressedScale = 0.92f, onClick = onToggleTheme)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            ThemeModeAnimatedIcon(
                                themeMode = themeMode,
                                tint = when (themeMode) {
                                    SiasnThemeMode.LIGHT -> MaterialTheme.colorScheme.primary
                                    SiasnThemeMode.DARK -> ext.warning
                                    SiasnThemeMode.AURORA -> ext.accentPrimary
                                },
                                size = 20.dp
                            )
                            Text(
                                text = themeMode.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 1b. Visual 3-Mode Theme Picker (Putih, Gelap, Aurora Zamrud)
        AnimatedEntrance(index = 1) {
            SiasnThemeModeSelector(
                selectedMode = themeMode,
                onSelectMode = onSelectThemeMode
            )
        }

        // 2. Quick Actions 2x2 Grid
        AnimatedEntrance(index = 2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UtilityQuickActionCard(
                        icon = Icons.Rounded.Search,
                        iconBg = ext.infoContainer,
                        iconTint = ext.onInfoContainer,
                        title = "Cari Cepat",
                        subtitle = "ASN & Usulan",
                        onClick = onOpenQuickSearch,
                        modifier = Modifier.weight(1f)
                    )
                    if (biometricEnabled) {
                        UtilityQuickActionCard(
                            icon = Icons.Rounded.Lock,
                            iconBg = ext.warningContainer,
                            iconTint = ext.onWarningContainer,
                            title = "Kunci Portal",
                            subtitle = "Kunci biometrik",
                            onClick = onLockNow,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (isStaff) {
                        UtilityQuickActionCard(
                            icon = Icons.Rounded.AutoAwesome,
                            iconBg = ext.successContainer,
                            iconTint = ext.onSuccessContainer,
                            title = "Sinkron Radar",
                            subtitle = "Pindai jatuh tempo",
                            onClick = onSinkronRadar,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        UtilityQuickActionCard(
                            icon = Icons.Rounded.QrCode2,
                            iconBg = ext.successContainer,
                            iconTint = ext.onSuccessContainer,
                            title = "Cek SK (QR)",
                            subtitle = "Validasi TTE",
                            onClick = onOpenVerifyQr,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (biometricEnabled || isStaff) {
                        UtilityQuickActionCard(
                            icon = Icons.Rounded.QrCode2,
                            iconBg = ext.purpleContainer,
                            iconTint = ext.onPurpleContainer,
                            title = "Cek SK (QR)",
                            subtitle = "Validasi TTE",
                            onClick = onOpenVerifyQr,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        UtilityQuickActionCard(
                            icon = Icons.Rounded.SwapHoriz,
                            iconBg = ext.purpleContainer,
                            iconTint = ext.onPurpleContainer,
                            title = "Ganti Peran",
                            subtitle = "RBAC: ${activeRole.badge}",
                            onClick = onOpenRole,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    UtilityQuickActionCard(
                        icon = if (gasAutoSyncReady) Icons.Rounded.CloudDone else Icons.Rounded.WifiTethering,
                        iconBg = if (gasAutoSyncReady) ext.successContainer else ext.navyBadgeBg,
                        iconTint = if (gasAutoSyncReady) ext.onSuccessContainer else ext.navyBadgeFg,
                        title = "Google Sheets",
                        subtitle = when {
                            isGasSyncing -> "Menyinkronkan..."
                            gasAutoSyncReady -> "Auto-Sync Aktif"
                            else -> "Atur Konektor"
                        },
                        onClick = onOpenGas,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2b. Enterprise Modules & Executive Reporting Card
        AnimatedEntrance(index = 2) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Modul Enterprise & Laporan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.36f else 0.30f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ModernUtilityTile(
                            icon = Icons.Rounded.Assessment,
                            iconBg = ext.infoContainer,
                            iconTint = ext.onInfoContainer,
                            title = "Laporan Statistik Eksekutif",
                            subtitle = "Cetak PDF A4 & Ekspor Excel (CSV) siap rapat",
                            onClick = onOpenExecutiveReport,
                            modifier = Modifier.testTag("utility_executive_report_tile")
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.Payments,
                            iconBg = ext.successContainer,
                            iconTint = ext.onSuccessContainer,
                            title = "Rekap Presensi & Kalkulator TPP",
                            subtitle = if (presensiCount > 0) "$presensiCount rekap bulanan • Potongan Alpa, Telat & Hukdis" else "Hitung TPP otomatis + cetak PDF bulanan",
                            onClick = onOpenPresensiTpp,
                            modifier = Modifier.testTag("utility_presensi_tpp_tile")
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.AccountTree,
                            iconBg = ext.purpleContainer,
                            iconTint = ext.onPurpleContainer,
                            title = "Master Unit Kerja & Jabatan",
                            subtitle = "Standar dropdown form ASN, Bezeting & Mutasi",
                            onClick = onOpenMasterStruktur,
                            modifier = Modifier.testTag("utility_master_struktur_tile")
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.Groups,
                            iconBg = ext.warningContainer,
                            iconTint = ext.onWarningContainer,
                            title = "Tim Multi-Akun Instansi (RBAC)",
                            subtitle = when {
                                isSharedWorkspace -> "Sedang membuka workspace bersama"
                                inviteCount > 0 -> "$inviteCount undangan workspace masuk • $memberCount anggota"
                                else -> "$memberCount anggota tim • Undang akun Google"
                            },
                            trailing = if (inviteCount > 0 || isSharedWorkspace) {
                                {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isSharedWorkspace) ext.infoContainer else ext.warningContainer
                                    ) {
                                        Text(
                                            text = if (isSharedWorkspace) "Tim" else "$inviteCount Baru",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSharedWorkspace) ext.onInfoContainer else ext.onWarningContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            } else null,
                            onClick = onOpenTeamRbac,
                            modifier = Modifier.testTag("utility_team_rbac_tile")
                        )
                    }
                }
            }
        }

        // 3. Grouped Configuration & Administration Card
        AnimatedEntrance(index = 3) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Konfigurasi & Administrasi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.36f else 0.30f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ModernUtilityTile(
                            icon = Icons.Rounded.Fingerprint,
                            iconBg = if (biometricEnabled) ext.successContainer else ext.infoContainer,
                            iconTint = if (biometricEnabled) ext.onSuccessContainer else ext.onInfoContainer,
                            title = "Keamanan Biometrik",
                            subtitle = when {
                                biometricEnabled -> "Sidik jari / wajah aktif melindungi data ASN"
                                biometricAvailability == BiometricAvailability.AVAILABLE -> "Lindungi data ASN dengan sidik jari / wajah"
                                biometricAvailability == BiometricAvailability.NONE_ENROLLED -> "Belum ada biometrik terdaftar di perangkat"
                                else -> "Sensor biometrik tidak tersedia"
                            },
                            trailing = {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (biometricEnabled) ext.successContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (biometricEnabled) "Aktif" else "Off",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (biometricEnabled) ext.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            },
                            onClick = onOpenBiometric,
                            modifier = Modifier.testTag("utility_biometric_tile")
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.Description,
                            iconBg = ext.navyBadgeBg,
                            iconTint = ext.navyBadgeFg,
                            title = "Template & Pejabat SK",
                            subtitle = "Kop instansi, pejabat & passphrase TTE",
                            onClick = onOpenTemplate
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.CalendarMonth,
                            iconBg = ext.warningContainer,
                            iconTint = ext.onWarningContainer,
                            title = "Kalender Libur Nasional",
                            subtitle = "Acuan kalkulator hari kerja e-Cuti",
                            onClick = onOpenHolidays
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.MarkEmailRead,
                            iconBg = ext.infoContainer,
                            iconTint = ext.onInfoContainer,
                            title = "Notifikasi HP, Email & Telegram",
                            subtitle = "Pengingat jatuh tempo Android & kirim nyata",
                            onClick = onOpenNotif
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.WifiTethering,
                            iconBg = if (gasAutoSyncReady) ext.successContainer else ext.purpleContainer,
                            iconTint = if (gasAutoSyncReady) ext.onSuccessContainer else ext.onPurpleContainer,
                            title = "Konektor API Apps Script",
                            subtitle = if (gasAutoSyncReady) "Auto-Sync aktif ke Spreadsheet" else "Hubungkan ke database Google Sheets",
                            trailing = {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (gasAutoSyncReady) ext.successContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (gasAutoSyncReady) "Aktif" else "Off",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (gasAutoSyncReady) ext.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            },
                            onClick = onOpenGas
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        ModernUtilityTile(
                            icon = Icons.Rounded.Backup,
                            iconBg = ext.orangeContainer,
                            iconTint = ext.onOrangeContainer,
                            title = "Backup, Restore & Reset",
                            subtitle = "Ekspor/impor JSON & pulihkan demo",
                            onClick = onOpenBackup
                        )
                    }
                }
            }
        }

        // 4. Full-width Tonal Danger Sign Out Button
        AnimatedEntrance(index = 3) {
            Column {
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onRequestSignOut,
                    shape = SiasnButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.dangerContainer,
                        contentColor = ext.onDangerContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Keluar Akun Google", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun UtilityQuickActionCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SiasnTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (ext.isDark) 0.38f else 0.34f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .springClickable(pressedScale = 0.96f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class QuadSync(
    val bg: Color,
    val fg: Color,
    val icon: ImageVector,
    val label: String
)
