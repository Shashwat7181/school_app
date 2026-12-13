/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.portals

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.features.*
import com.example.ui.theme.*
import com.example.utils.NotificationHelper
import kotlinx.coroutines.launch

private data class NavSectionGroup(
    val title: String,
    val views: List<NavView>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    viewModel: MainViewModel,
    profile: RoleProfile,
    onSignedOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var activeView by remember { mutableStateOf(NavView.DASHBOARD) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showHelpDeskSheet by remember { mutableStateOf(false) }
    var showSessionMenu by remember { mutableStateOf(false) }
    var showAvatarMenu by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showFestivalSwitcher by remember { mutableStateOf(false) }
    var showAboutDeveloper by remember { mutableStateOf(false) }

    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingMutationCount.collectAsStateWithLifecycle()
    val lastSyncLabel by viewModel.lastSyncLabel.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val academicSessions by viewModel.academicSessions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val inquiries by viewModel.inquiries.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val helpDeskMessages by viewModel.helpDeskMessages.collectAsStateWithLifecycle()
    val activeFestival by viewModel.activeFestival.collectAsStateWithLifecycle()
    val cmsOverrides by viewModel.cmsOverrides.collectAsStateWithLifecycle()
    val requestedPortalView by viewModel.requestedPortalView.collectAsStateWithLifecycle()
    val canSwitchFestival = profile.role == UserRole.DESIGNER || profile.role == UserRole.PRINCIPAL

    LaunchedEffect(requestedPortalView) {
        requestedPortalView?.let { target ->
            activeView = target
            viewModel.consumeRequestedPortalView()
        }
    }

    val newInquiryCount = remember(inquiries) { inquiries.count { it.status == "New" } }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.notifyUser("Push Alerts Enabled", "New school notices will alert automatically.")
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = activeView != NavView.DASHBOARD) {
        activeView = NavView.DASHBOARD
    }

    val navItems = remember(profile.role) { allowedViewsForRole(profile.role) }
    val navGroups = remember(profile.role) { groupedViewsForRole(profile.role) }
    val unreadCount = remember(notifications) { notifications.count { it.unread } }
    val sessionChoices = remember(academicSessions) {
        academicSessions.map { it.label }.ifEmpty { SchoolConstants.ACADEMIC_SESSIONS }
    }

    val quickDockItems = remember(profile.role) {
        when (profile.role) {
            UserRole.PRINCIPAL, UserRole.DESIGNER -> listOf(
                NavView.DASHBOARD, NavView.SMART_HUB, NavView.ATTENDANCE, NavView.MARKS, NavView.FEES
            )
            UserRole.TEACHER -> listOf(
                NavView.DASHBOARD, NavView.SMART_HUB, NavView.HOMEWORK, NavView.ATTENDANCE, NavView.MARKS
            )
            UserRole.STUDENT -> listOf(
                NavView.DASHBOARD, NavView.SMART_HUB, NavView.HOMEWORK, NavView.MARKS, NavView.FEES
            )
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = cs.surface,
                modifier = Modifier.width(308.dp),
            ) {
                DrawerHeaderCard(profile = profile)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    navGroups.forEach { group ->
                        Text(
                            text = group.title.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        group.views.forEach { nav ->
                            val selected = activeView == nav
                            NavigationDrawerItem(
                                icon = { Icon(iconForNavView(nav), contentDescription = null) },
                                label = { Text(nav.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                badge = {
                                    if (nav == NavView.INQUIRIES && newInquiryCount > 0) {
                                        Badge(containerColor = ext.saffron, contentColor = ext.heroStart) {
                                            Text(newInquiryCount.toString())
                                        }
                                    }
                                },
                                selected = selected,
                                onClick = {
                                    activeView = nav
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.testTag("drawer_nav_${nav.key}"),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
                HorizontalDivider(color = ext.cardBorder)
                SidebarTelemetryFooterCard()
                NavigationDrawerItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = cs.error) },
                    label = { Text("Sign Out (${profile.shortLabel})", color = cs.error) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.signOut(onSignedOut)
                    },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("drawer_sign_out_button"),
                )
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTablet = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isTablet) {
                    NavigationRail(
                        containerColor = cs.surface,
                        header = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "All Modules")
                            }
                        },
                    ) {
                        quickDockItems.take(5).forEach { nav ->
                            NavigationRailItem(
                                selected = activeView == nav,
                                onClick = { activeView = nav },
                                icon = { Icon(iconForNavView(nav), contentDescription = nav.shortTitle) },
                                label = { Text(nav.shortTitle) },
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = cs.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        ModernPortalHeader(
                            activeView = activeView,
                            profile = profile,
                            activeSession = activeSession,
                            sessionChoices = sessionChoices,
                            showSessionMenu = showSessionMenu,
                            onShowSessionMenu = { showSessionMenu = it },
                            onSelectSession = { viewModel.changeAcademicSession(it) },
                            isSyncing = isSyncing,
                            isOffline = isOffline,
                            pendingCount = pendingCount,
                            lastSyncLabel = lastSyncLabel,
                            unreadCount = unreadCount,
                            isDarkMode = isDarkMode,
                            activeFestival = activeFestival,
                            showAvatarMenu = showAvatarMenu,
                            onShowAvatarMenu = { showAvatarMenu = it },
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenCommandPalette = { showCommandPalette = true },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onSyncNow = { viewModel.syncPortalData(quiet = false) },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            onOpenFestivalSwitcher = { showFestivalSwitcher = true },
                            onOpenDesignerStudio = { viewModel.enterDesignerPublicStudio(openToolbar = true) },
                            onOpenAboutDeveloper = { showAboutDeveloper = true },
                            onSignOut = { viewModel.signOut(onSignedOut) },
                        )
                    },
                    bottomBar = {
                        if (!isTablet) {
                            FloatingDockBar(
                                items = quickDockItems.take(5),
                                activeView = activeView,
                                onSelect = { activeView = it },
                            )
                        }
                    },
                    floatingActionButton = {
                        if (activeView != NavView.HELP_DESK) {
                            SmallFloatingActionButton(
                                onClick = { showHelpDeskSheet = true },
                                containerColor = ext.deepIndigo,
                                contentColor = ext.saffronGold,
                                modifier = Modifier.testTag("portal_help_desk_fab"),
                            ) {
                                Icon(
                                    activeFestival?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.SupportAgent,
                                    contentDescription = "Open Smart Help Desk",
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        activeFestival?.let { af ->
                            CompactFestivalPillBar(
                                festivalResult = af,
                                onClick = { showFestivalSwitcher = true },
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AnimatedContent(
                                targetState = activeView,
                                transitionSpec = {
                                    (fadeIn(tween(55)) + scaleIn(initialScale = 0.985f, animationSpec = spring(dampingRatio = 0.88f, stiffness = 1380f)) + slideInHorizontally(tween(60)) { it / 36 })
                                        .togetherWith(fadeOut(tween(40)))
                                },
                                label = "portalViewTransition",
                            ) { screen ->
                                when (screen) {
                                    NavView.DASHBOARD -> {
                                        when (profile.role) {
                                            UserRole.PRINCIPAL, UserRole.DESIGNER -> PrincipalDashboardScreen(
                                                viewModel = viewModel,
                                                profile = profile,
                                                onNavigate = { activeView = it },
                                            )
                                            UserRole.TEACHER -> TeacherDashboardScreen(
                                                viewModel = viewModel,
                                                profile = profile,
                                                onNavigate = { activeView = it },
                                            )
                                            UserRole.STUDENT -> StudentDashboardScreen(
                                                viewModel = viewModel,
                                                profile = profile,
                                                onNavigate = { activeView = it },
                                            )
                                        }
                                    }
                                    NavView.SMART_HUB -> SmartCampusHubScreen(viewModel, profile)
                                    NavView.ANALYTICS -> ExecutiveAnalyticsScreen(viewModel, profile)
                                    NavView.STUDENTS -> StudentDirectoryScreen(viewModel, profile)
                                    NavView.ATTENDANCE -> AttendanceScreen(viewModel, profile)
                                    NavView.HOMEWORK -> HomeworkHubScreen(viewModel, profile)
                                    NavView.MARKS -> MarksAndReportCardScreen(viewModel, profile)
                                    NavView.EXAM_ENGINE -> ExamEngineScreen(viewModel, profile)
                                    NavView.SYLLABUS -> SyllabusTrackerScreen(viewModel, profile)
                                    NavView.TIMETABLE -> TimetableProxyScreen(viewModel, profile)
                                    NavView.PAPER_STUDIO -> QuestionPaperStudioScreen(viewModel, profile)
                                    NavView.FEES -> FeeLedgerScreen(viewModel, profile)
                                    NavView.LEAVE -> LeaveApplicationScreen(viewModel, profile)
                                    NavView.TRANSPORT -> TransportScreen(viewModel, profile)
                                    NavView.EVENTS -> EventsCalendarScreen(viewModel, profile)
                                    NavView.GALLERY -> EventGalleryScreen(viewModel, profile)
                                    NavView.ID_CARDS -> IdAndAdmitCardsScreen(viewModel, profile)
                                    NavView.SEATING -> ExamSeatingScreen(viewModel, profile)
                                    NavView.BRANCHES -> MultiBranchScreen(viewModel, profile)
                                    NavView.PAYROLL -> StaffPayrollScreen(viewModel, profile)
                                    NavView.ACCOUNTING -> AccountingGstScreen(viewModel, profile)
                                    NavView.GATEWAY -> PaymentGatewayScreen(viewModel, profile)
                                    NavView.BIOMETRIC -> BiometricRfidScreen(viewModel, profile)
                                    NavView.AUDIT_LOGS -> SecurityAuditScreen(viewModel, profile)
                                    NavView.CMS_STUDIO -> DesignerCmsStudioScreen(viewModel, profile)
                                    NavView.PAGES_MANAGER -> CustomPagesManagerScreen(viewModel, profile)
                                    NavView.IMPORTANT_DOWNLOADS -> ImportantDownloadsPortalScreen(viewModel, profile)
                                    NavView.TOPPER_ALUMNI -> TopperAlumniPortalScreen(viewModel, profile)
                                    NavView.PTM_BOOKING -> PtmBookingScreen(viewModel, profile)
                                    NavView.LIBRARY -> LibraryTrackerScreen(viewModel, profile)
                                                                         NavView.CERTIFICATES -> CertificatesHubScreen(viewModel, profile)
                                     NavView.OMR_GRADER -> OmrScannerGraderScreen(viewModel, profile)
                                     NavView.TIME_TRAVEL -> TimeTravelSnapshotsScreen(viewModel, profile)
                                    NavView.DOCS -> SystemDocsScreen(viewModel, profile)
                                    NavView.INQUIRIES -> AdmissionInquiriesScreen(viewModel, profile)
                                    NavView.USERS -> UserManagementScreen(viewModel, profile)
                                    NavView.HELP_DESK -> SmartHelpDeskScreen(viewModel, profile)
                                    NavView.EXPORT -> ExportScreen(viewModel, profile, onSignedOut)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCommandPalette) {
        CommandPaletteDialog(
            navItems = navItems,
            students = if (profile.role == UserRole.STUDENT) emptyList() else students,
            onSelectNav = { activeView = it },
            onDismiss = { showCommandPalette = false },
        )
    }

    if (showFestivalSwitcher) {
        QuickFestivalSwitcherDialog(
            currentMode = cmsOverrides["site.festival_theme"] ?: "auto",
            activeFestival = activeFestival,
            canEdit = canSwitchFestival,
            onSelectFestivalMode = { mode -> viewModel.setFestivalThemeMode(mode) },
            onDismiss = { showFestivalSwitcher = false },
        )
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = cs.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 520.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader("Notifications Center", "$unreadCount unread alerts from Supabase")
                if (notifications.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.NotificationsNone,
                        title = "All Caught Up",
                        subtitle = "No notifications targeted to ${profile.shortLabel} right now.",
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifications, key = { it.id }) { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.markNotificationRead(item.id)
                                        NavView.entries.firstOrNull { it.key == item.targetView }?.let {
                                            activeView = it
                                        }
                                        showNotificationsSheet = false
                                    },
                                shape = MaterialTheme.shapes.medium,
                                color = if (item.unread) cs.primaryContainer.copy(alpha = 0.35f) else cs.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, ext.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = if (item.unread) Icons.Default.MarkEmailUnread else Icons.Default.DoneAll,
                                        contentDescription = null,
                                        tint = if (item.unread) cs.primary else ext.mutedText,
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    }
                                    StatusBadge(item.category, BadgeTone.SAFFRON)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showHelpDeskSheet) {
        SmartHelpDeskSheet(
            messages = helpDeskMessages,
            role = profile.role,
            onSend = viewModel::sendHelpDeskMessage,
            onDismiss = { showHelpDeskSheet = false },
        )
    }

    if (showAboutDeveloper) {
        AboutDeveloperDialog(onDismiss = { showAboutDeveloper = false })
    }
}

@Composable
private fun FloatingDockBar(
    items: List<NavView>,
    activeView: NavView,
    onSelect: (NavView) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val selectedIdx = items.indexOf(activeView).coerceAtLeast(0)
    val itemCount = items.size.coerceAtLeast(1)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface.copy(alpha = 0.94f),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (ext.isDark) 0.24f else 0.92f),
                        cs.primary.copy(alpha = 0.28f),
                        ext.cardBorder,
                    ),
                ),
            ),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                val slotWidth = maxWidth / itemCount
                val indicatorOffset by animateDpAsState(
                    targetValue = slotWidth * selectedIdx,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = 1100f,
                    ),
                    label = "dockSlideOffset",
                )

                // Gliding spring-animated capsule backdrop behind active tab
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .height(48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.deepIndigo)))
                        .shimmerSheen(maxAlpha = 0.14f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEach { nav ->
                        val selected = activeView == nav
                        val interactionSource = remember(nav) { MutableInteractionSource() }
                        val pressScale by rememberSpringPressScale(interactionSource, pressedScale = 0.92f)
                        val iconPop by animateFloatAsState(
                            targetValue = if (selected) 1.14f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "dockIconPop_${nav.key}",
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = LocalIndication.current,
                                    onClick = { onSelect(nav) },
                                )
                                .testTag("bottom_nav_${nav.key}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    iconForNavView(nav),
                                    contentDescription = nav.shortTitle,
                                    tint = if (selected) Color.White else ext.mutedText,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconPop
                                            scaleY = iconPop
                                        },
                                )
                                Text(
                                    nav.shortTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (selected) ext.saffronGold else ext.mutedText,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernPortalHeader(
    activeView: NavView,
    profile: RoleProfile,
    activeSession: String,
    sessionChoices: List<String>,
    showSessionMenu: Boolean,
    onShowSessionMenu: (Boolean) -> Unit,
    onSelectSession: (String) -> Unit,
    isSyncing: Boolean,
    isOffline: Boolean,
    pendingCount: Int,
    lastSyncLabel: String,
    unreadCount: Int,
    isDarkMode: Boolean,
    activeFestival: FestivalDetectionResult?,
    showAvatarMenu: Boolean,
    onShowAvatarMenu: (Boolean) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenFestivalSwitcher: () -> Unit,
    onOpenDesignerStudio: () -> Unit,
    onOpenAboutDeveloper: () -> Unit,
    onSignOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val statusDotColor = when {
        isOffline -> ext.saffron
        isSyncing -> cs.primary
        pendingCount > 0 -> ext.saffron
        else -> ext.emerald
    }
    val statusText = when {
        isSyncing -> "Syncing…"
        isOffline -> "Offline"
        pendingCount > 0 -> "$pendingCount queued"
        else -> "Live"
    }

    Surface(
        color = cs.surface,
        tonalElevation = 2.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Clean squircle drawer button
                Surface(
                    onClick = onOpenDrawer,
                    shape = RoundedCornerShape(14.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("portal_menu_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Open navigation menu",
                            tint = cs.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Spacious Brand / Screen Identity Block
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RotatingCrestRing(size = 38.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = activeView.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box {
                                Surface(
                                    onClick = { onShowSessionMenu(true) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.primaryContainer.copy(alpha = 0.55f),
                                ) {
                                    Text(
                                        text = "${activeSession.removePrefix("Session ").trim()} ▾",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = cs.primary,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = showSessionMenu,
                                    onDismissRequest = { onShowSessionMenu(false) },
                                ) {
                                    sessionChoices.forEach { sess ->
                                        DropdownMenuItem(
                                            text = { Text(sess) },
                                            onClick = {
                                                onShowSessionMenu(false)
                                                onSelectSession(sess)
                                            },
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = onSyncNow,
                                shape = RoundedCornerShape(999.dp),
                                color = ext.subtleSurface,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(8.dp), strokeWidth = 1.5.dp, color = cs.primary)
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(statusDotColor),
                                        )
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = ext.mutedText,
                                        softWrap = false,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Only 3 clean squircle controls on right: Search, Notifications, Role Avatar Quick Menu
                Surface(
                    onClick = onOpenCommandPalette,
                    shape = RoundedCornerShape(14.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .size(42.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("portal_command_palette_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Quick Search Command Palette",
                            tint = cs.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(containerColor = ext.saffron, contentColor = ext.heroStart) {
                                Text(unreadCount.coerceAtMost(99).toString())
                            }
                        }
                    },
                ) {
                    Surface(
                        onClick = onOpenNotifications,
                        shape = RoundedCornerShape(14.dp),
                        color = ext.subtleSurface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("portal_notifications_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.NotificationsNone,
                                contentDescription = "Notifications",
                                tint = cs.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                Box {
                    Surface(
                        onClick = { onShowAvatarMenu(true) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, ext.saffron.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd)))
                            .minimumInteractiveComponentSize()
                            .testTag("portal_quick_controls_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = profile.initials,
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.saffronGold,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showAvatarMenu,
                        onDismissRequest = { onShowAvatarMenu(false) },
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(profile.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${profile.shortLabel} · $lastSyncLabel", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                        HorizontalDivider(color = ext.cardBorder)
                        if (profile.role == UserRole.DESIGNER) {
                            DropdownMenuItem(
                                text = { Text("Visual Designer Studio") },
                                leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null, tint = ext.saffron) },
                                onClick = {
                                    onShowAvatarMenu(false)
                                    onOpenDesignerStudio()
                                },
                                modifier = Modifier.testTag("portal_back_to_designer_studio"),
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Sync with Cloud") },
                            leadingIcon = { Icon(if (isOffline) Icons.Default.CloudOff else Icons.Default.Sync, contentDescription = null, tint = cs.primary) },
                            onClick = {
                                onShowAvatarMenu(false)
                                onSyncNow()
                            },
                            modifier = Modifier.testTag("portal_sync_button"),
                        )
                        DropdownMenuItem(
                            text = { Text(activeFestival?.let { "Festival: ${it.festival.badgeEmoji} ${it.festival.label}" } ?: "Festival Theme") },
                            leadingIcon = { Icon(activeFestival?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.Celebration, contentDescription = null, tint = ext.saffron) },
                            onClick = {
                                onShowAvatarMenu(false)
                                onOpenFestivalSwitcher()
                            },
                            modifier = Modifier.testTag("portal_festival_switcher_button"),
                        )
                        DropdownMenuItem(
                            text = { Text(if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode") },
                            leadingIcon = { Icon(if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = null) },
                            onClick = {
                                onShowAvatarMenu(false)
                                onToggleDarkMode()
                            },
                            modifier = Modifier.testTag("portal_theme_toggle"),
                        )
                        DropdownMenuItem(
                            text = { Text("About Developer (${SchoolConstants.DEVELOPER_NAME})") },
                            leadingIcon = { Icon(Icons.Default.Code, contentDescription = null, tint = ext.saffron) },
                            onClick = {
                                onShowAvatarMenu(false)
                                onOpenAboutDeveloper()
                            },
                            modifier = Modifier.testTag("portal_about_developer_button"),
                        )
                        HorizontalDivider(color = ext.cardBorder)
                        DropdownMenuItem(
                            text = { Text("Sign Out", color = cs.error) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = cs.error) },
                            onClick = {
                                onShowAvatarMenu(false)
                                onSignOut()
                            },
                        )
                    }
                }
            }
            HorizontalDivider(color = ext.cardBorder, thickness = 1.dp)
        }
    }
}

@Composable
private fun CompactFestivalPillBar(
    festivalResult: FestivalDetectionResult,
    onClick: () -> Unit,
) {
    val f = festivalResult.festival
    val startCol = Color(f.accentStartHex)
    val endCol = Color(f.accentEndHex)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(Brush.horizontalGradient(listOf(startCol, endCol)))
                .shimmerSheen(maxAlpha = 0.14f, durationMillis = 3600),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(f.badgeEmoji, fontSize = 14.sp)
                Text(
                    text = "${f.hindiTitle} · ${f.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.22f),
                ) {
                    Text(
                        "Switch",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerHeaderCard(profile: RoleProfile) {
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd))),
    ) {
        FestivalAmbientCanvas(
            festivalResult = activeFest,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RotatingCrestRing(size = 46.dp, ringColor = ext.saffron)
                Column {
                    Text(SchoolConstants.PORTAL_NAME, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text(
                        activeFest?.let { "${it.festival.badgeEmoji} ${it.festival.hindiTitle}" } ?: SchoolConstants.PORTAL_TAGLINE,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.saffronGold,
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ext.saffron),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(profile.initials, color = ext.heroStart, fontWeight = FontWeight.ExtraBold)
                }
                Column {
                    Text(profile.userName, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(profile.designation, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SidebarTelemetryFooterCard() {
    val ext = LocalSaraswatiColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = ext.subtleSurface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(SchoolConstants.AFFILIATION, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                Text("School Code · ${SchoolConstants.SCHOOL_CODE}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val activeFest = LocalActiveFestival.current
                Icon(
                    activeFest?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.WbSunny,
                    contentDescription = "Campus weather",
                    tint = ext.saffron,
                    modifier = Modifier.size(16.dp),
                )
                Text("23°C", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun groupedViewsForRole(role: UserRole): List<NavSectionGroup> = when (role) {
    UserRole.PRINCIPAL, UserRole.DESIGNER -> listOf(
        NavSectionGroup("Workspace", listOf(NavView.DASHBOARD, NavView.SMART_HUB, NavView.ANALYTICS, NavView.IMPORTANT_DOWNLOADS, NavView.TOPPER_ALUMNI, NavView.PTM_BOOKING, NavView.LIBRARY, NavView.CERTIFICATES, NavView.OMR_GRADER, NavView.SYLLABUS, NavView.TIMETABLE, NavView.EVENTS, NavView.FEES, NavView.LEAVE, NavView.TRANSPORT, NavView.GALLERY, NavView.PAPER_STUDIO, NavView.HOMEWORK)),
        NavSectionGroup("Records & Evaluation", listOf(NavView.STUDENTS, NavView.ATTENDANCE, NavView.MARKS, NavView.EXAM_ENGINE, NavView.ID_CARDS, NavView.SEATING)),
        NavSectionGroup("Enterprise ERP & CMS", listOf(NavView.BRANCHES, NavView.PAYROLL, NavView.ACCOUNTING, NavView.GATEWAY, NavView.BIOMETRIC, NavView.AUDIT_LOGS, NavView.TIME_TRAVEL, NavView.CMS_STUDIO, NavView.PAGES_MANAGER)),
        NavSectionGroup("Administration & Tools", listOf(NavView.INQUIRIES, NavView.USERS, NavView.HELP_DESK, NavView.DOCS, NavView.EXPORT)),
    )
    UserRole.TEACHER -> listOf(
        NavSectionGroup("Workspace", listOf(NavView.DASHBOARD, NavView.SMART_HUB, NavView.ANALYTICS, NavView.IMPORTANT_DOWNLOADS, NavView.TOPPER_ALUMNI, NavView.PTM_BOOKING, NavView.LIBRARY, NavView.CERTIFICATES, NavView.OMR_GRADER, NavView.HOMEWORK, NavView.SYLLABUS, NavView.TIMETABLE, NavView.EVENTS, NavView.LEAVE, NavView.TRANSPORT, NavView.GALLERY, NavView.PAPER_STUDIO)),
        NavSectionGroup("Records & Evaluation", listOf(NavView.STUDENTS, NavView.ATTENDANCE, NavView.MARKS, NavView.EXAM_ENGINE, NavView.ID_CARDS, NavView.SEATING)),
        NavSectionGroup("Faculty & Tools", listOf(NavView.PAYROLL, NavView.BIOMETRIC, NavView.HELP_DESK, NavView.DOCS, NavView.EXPORT)),
    )
    UserRole.STUDENT -> listOf(
        NavSectionGroup("My Workspace", listOf(NavView.DASHBOARD, NavView.SMART_HUB, NavView.IMPORTANT_DOWNLOADS, NavView.TOPPER_ALUMNI, NavView.PTM_BOOKING, NavView.LIBRARY, NavView.CERTIFICATES, NavView.HOMEWORK, NavView.SYLLABUS, NavView.TIMETABLE, NavView.EVENTS, NavView.FEES, NavView.GATEWAY, NavView.LEAVE, NavView.TRANSPORT, NavView.GALLERY)),
        NavSectionGroup("Progress & Cards", listOf(NavView.ATTENDANCE, NavView.MARKS, NavView.EXAM_ENGINE, NavView.ID_CARDS)),
        NavSectionGroup("Tools & Export", listOf(NavView.HELP_DESK, NavView.DOCS, NavView.EXPORT)),
    )
}

private fun allowedViewsForRole(role: UserRole): List<NavView> =
    groupedViewsForRole(role).flatMap { it.views }

private fun iconForNavView(nav: NavView): ImageVector = when (nav) {
    NavView.DASHBOARD -> Icons.Default.Dashboard
    NavView.SMART_HUB -> Icons.Default.Bolt
    NavView.ANALYTICS -> Icons.Default.Insights
    NavView.STUDENTS -> Icons.Default.Groups
    NavView.ATTENDANCE -> Icons.Default.FactCheck
    NavView.HOMEWORK -> Icons.AutoMirrored.Filled.Assignment
    NavView.MARKS -> Icons.Default.WorkspacePremium
    NavView.EXAM_ENGINE -> Icons.Default.Grading
    NavView.SYLLABUS -> Icons.Default.MenuBook
    NavView.TIMETABLE -> Icons.Default.Schedule
    NavView.PAPER_STUDIO -> Icons.Default.Description
    NavView.FEES -> Icons.Default.AccountBalanceWallet
    NavView.LEAVE -> Icons.Default.EventBusy
    NavView.TRANSPORT -> Icons.Default.DirectionsBus
    NavView.EVENTS -> Icons.Default.Event
    NavView.GALLERY -> Icons.Default.PhotoLibrary
    NavView.ID_CARDS -> Icons.Default.Badge
    NavView.SEATING -> Icons.Default.EventSeat
    NavView.BRANCHES -> Icons.Default.Domain
    NavView.PAYROLL -> Icons.Default.Payments
    NavView.ACCOUNTING -> Icons.Default.ReceiptLong
    NavView.GATEWAY -> Icons.Default.QrCode2
    NavView.BIOMETRIC -> Icons.Default.Fingerprint
    NavView.AUDIT_LOGS -> Icons.Default.VerifiedUser
    NavView.CMS_STUDIO -> Icons.Default.Palette
    NavView.PAGES_MANAGER -> Icons.Default.Web
    NavView.IMPORTANT_DOWNLOADS -> Icons.Default.DownloadForOffline
    NavView.TOPPER_ALUMNI -> Icons.Default.EmojiEvents
    NavView.PTM_BOOKING -> Icons.Default.EventAvailable
    NavView.LIBRARY -> Icons.Default.LocalLibrary
    NavView.CERTIFICATES -> Icons.Default.Verified
    NavView.OMR_GRADER -> Icons.Default.FactCheck
    NavView.TIME_TRAVEL -> Icons.Default.History
    NavView.DOCS -> Icons.Default.HelpOutline
    NavView.INQUIRIES -> Icons.Default.ContactPhone
    NavView.USERS -> Icons.Default.ManageAccounts
    NavView.HELP_DESK -> Icons.Default.SupportAgent
    NavView.EXPORT -> Icons.Default.CloudDownload
}
