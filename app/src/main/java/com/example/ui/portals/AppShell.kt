package com.example.ui.portals

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
    var showAiSheet by remember { mutableStateOf(false) }
    var showSessionMenu by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }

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
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val activeFestival by viewModel.activeFestival.collectAsStateWithLifecycle()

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
                NavView.DASHBOARD, NavView.HOMEWORK, NavView.ATTENDANCE, NavView.MARKS, NavView.EVENTS, NavView.PAPER_STUDIO
            )
            UserRole.TEACHER -> listOf(
                NavView.DASHBOARD, NavView.HOMEWORK, NavView.ATTENDANCE, NavView.MARKS, NavView.PAPER_STUDIO
            )
            UserRole.STUDENT -> listOf(
                NavView.DASHBOARD, NavView.HOMEWORK, NavView.MARKS, NavView.FEES, NavView.EVENTS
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
                                        Badge(containerColor = SaffronBright, contentColor = IndigoMidnight) {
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
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = cs.surface,
                                titleContentColor = cs.onSurface,
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("portal_menu_button"),
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                                }
                            },
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SaraswatiCrestImage(
                                        contentDescription = SchoolConstants.SCHOOL_NAME,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(CrestBackdrop),
                                    )
                                    Column {
                                        Text(
                                            text = activeView.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clickable { showSessionMenu = true }
                                                .padding(vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = "$activeSession ▾",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.primary,
                                            )
                                            DropdownMenu(
                                                expanded = showSessionMenu,
                                                onDismissRequest = { showSessionMenu = false },
                                            ) {
                                                sessionChoices.forEach { sess ->
                                                    DropdownMenuItem(
                                                        text = { Text(sess) },
                                                        onClick = {
                                                            showSessionMenu = false
                                                            viewModel.changeAcademicSession(sess)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = if (isOffline) "· Offline" else if (pendingCount > 0) "· $pendingCount queued" else "· $lastSyncLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOffline) ext.saffron else ext.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showCommandPalette = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("portal_command_palette_button"),
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = "Quick Search Command Palette")
                                }
                                IconButton(
                                    onClick = { viewModel.syncPortalData(quiet = false) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("portal_sync_button"),
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = if (isOffline) Icons.Default.CloudOff else Icons.Default.Sync,
                                            contentDescription = "Sync with Supabase",
                                            tint = if (isOffline) ext.saffron else cs.primary,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showNotificationsSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("portal_notifications_button"),
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge { Text(unreadCount.coerceAtMost(99).toString()) }
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.toggleDarkMode() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("portal_theme_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                                    )
                                }
                            },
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
                        if (activeView != NavView.AI_SAHAYAK) {
                            SmallFloatingActionButton(
                                onClick = { showAiSheet = true },
                                containerColor = IndigoDeep,
                                contentColor = SaffronGold,
                                modifier = Modifier.testTag("portal_ai_fab"),
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Open AI Sahayak")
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.horizontalGradient(listOf(Color(af.festival.accentStartHex), Color(af.festival.accentEndHex))))
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    "${af.festival.badgeEmoji} ${af.festival.hindiTitle} — ${af.festival.greeting}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            AnimatedContent(
                                targetState = activeView,
                                transitionSpec = {
                                    (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 })
                                        .togetherWith(fadeOut(tween(150)))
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
                                    NavView.DOCS -> SystemDocsScreen(viewModel, profile)
                                    NavView.INQUIRIES -> AdmissionInquiriesScreen(viewModel, profile)
                                    NavView.USERS -> UserManagementScreen(viewModel, profile)
                                    NavView.AI_SAHAYAK -> AiSahayakScreen(viewModel, profile)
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

    if (showAiSheet) {
        AiSahayakSheet(
            messages = aiMessages,
            role = profile.role,
            onSend = viewModel::sendAiMessage,
            onDismiss = { showAiSheet = false },
        )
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, ext.cardBorder),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { nav ->
                    val selected = activeView == nav
                    Surface(
                        onClick = { onSelect(nav) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) IndigoDeep else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("bottom_nav_${nav.key}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                iconForNavView(nav),
                                contentDescription = nav.shortTitle,
                                tint = if (selected) Color.White else ext.mutedText,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                nav.shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) SaffronGold else ext.mutedText,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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

@Composable
private fun DrawerHeaderCard(profile: RoleProfile) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(IndigoMidnight, IndigoDeep)))
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RotatingCrestRing(size = 46.dp, ringColor = SaffronBright)
                Column {
                    Text(SchoolConstants.PORTAL_NAME, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text(SchoolConstants.PORTAL_TAGLINE, style = MaterialTheme.typography.labelSmall, color = SaffronGold)
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SaffronBright),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(profile.initials, color = IndigoMidnight, fontWeight = FontWeight.ExtraBold)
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
    val infinite = rememberInfiniteTransition(label = "sunSpin")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "sunRot",
    )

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
                Icon(
                    Icons.Default.WbSunny,
                    contentDescription = "Campus weather",
                    tint = SaffronBright,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = spin },
                )
                Text("23°C", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun groupedViewsForRole(role: UserRole): List<NavSectionGroup> = when (role) {
    UserRole.PRINCIPAL, UserRole.DESIGNER -> listOf(
        NavSectionGroup("Workspace", listOf(NavView.DASHBOARD, NavView.SYLLABUS, NavView.TIMETABLE, NavView.EVENTS, NavView.FEES, NavView.LEAVE, NavView.TRANSPORT, NavView.GALLERY, NavView.PAPER_STUDIO, NavView.HOMEWORK)),
        NavSectionGroup("Records & Evaluation", listOf(NavView.STUDENTS, NavView.ATTENDANCE, NavView.MARKS, NavView.EXAM_ENGINE, NavView.ID_CARDS, NavView.SEATING)),
        NavSectionGroup("Enterprise ERP & CMS", listOf(NavView.BRANCHES, NavView.PAYROLL, NavView.ACCOUNTING, NavView.GATEWAY, NavView.BIOMETRIC, NavView.AUDIT_LOGS, NavView.CMS_STUDIO)),
        NavSectionGroup("Administration & Tools", listOf(NavView.INQUIRIES, NavView.USERS, NavView.AI_SAHAYAK, NavView.DOCS, NavView.EXPORT)),
    )
    UserRole.TEACHER -> listOf(
        NavSectionGroup("Workspace", listOf(NavView.DASHBOARD, NavView.HOMEWORK, NavView.SYLLABUS, NavView.TIMETABLE, NavView.EVENTS, NavView.LEAVE, NavView.TRANSPORT, NavView.GALLERY, NavView.PAPER_STUDIO)),
        NavSectionGroup("Records & Evaluation", listOf(NavView.STUDENTS, NavView.ATTENDANCE, NavView.MARKS, NavView.EXAM_ENGINE, NavView.ID_CARDS, NavView.SEATING)),
        NavSectionGroup("Faculty & Tools", listOf(NavView.PAYROLL, NavView.BIOMETRIC, NavView.AI_SAHAYAK, NavView.DOCS, NavView.EXPORT)),
    )
    UserRole.STUDENT -> listOf(
        NavSectionGroup("My Workspace", listOf(NavView.DASHBOARD, NavView.HOMEWORK, NavView.SYLLABUS, NavView.TIMETABLE, NavView.EVENTS, NavView.FEES, NavView.GATEWAY, NavView.LEAVE, NavView.TRANSPORT, NavView.GALLERY)),
        NavSectionGroup("Progress & Cards", listOf(NavView.ATTENDANCE, NavView.MARKS, NavView.EXAM_ENGINE, NavView.ID_CARDS)),
        NavSectionGroup("Tools & Export", listOf(NavView.AI_SAHAYAK, NavView.DOCS, NavView.EXPORT)),
    )
}

private fun allowedViewsForRole(role: UserRole): List<NavView> =
    groupedViewsForRole(role).flatMap { it.views }

private fun iconForNavView(nav: NavView): ImageVector = when (nav) {
    NavView.DASHBOARD -> Icons.Default.Dashboard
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
    NavView.DOCS -> Icons.Default.HelpOutline
    NavView.INQUIRIES -> Icons.Default.ContactPhone
    NavView.USERS -> Icons.Default.ManageAccounts
    NavView.AI_SAHAYAK -> Icons.Default.AutoAwesome
    NavView.EXPORT -> Icons.Default.CloudDownload
}
