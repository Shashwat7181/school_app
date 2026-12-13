package com.example.ui.portals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.NavView
import com.example.model.RoleProfile
import com.example.model.SchoolConstants
import com.example.model.UserRole
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.AcademicLogic
import com.example.utils.ExecutiveAnalyticsLogic

@Composable
fun PrincipalDashboardScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
    onNavigate: (NavView) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val inquiries by viewModel.inquiries.collectAsStateWithLifecycle()
    val leaves by viewModel.leaves.collectAsStateWithLifecycle()
    val feeTransactions by viewModel.feeTransactions.collectAsStateWithLifecycle()
    val feeRecords by viewModel.feeRecords.collectAsStateWithLifecycle()
    val feeAccounts by viewModel.feeAccounts.collectAsStateWithLifecycle()
    val feeStructures by viewModel.feeStructures.collectAsStateWithLifecycle()
    val marksRows by viewModel.marksRows.collectAsStateWithLifecycle()
    val syllabusTopics by viewModel.syllabusTopics.collectAsStateWithLifecycle()
    val cmsOverrides by viewModel.cmsOverrides.collectAsStateWithLifecycle()

    val metrics = remember(students, profiles, attendance, homework) {
        AcademicLogic.computeDashboardMetrics(students, profiles, attendance, homework)
    }
    val execSummary = remember(students, attendance, marksRows, feeRecords, feeAccounts, feeStructures, feeTransactions, syllabusTopics, inquiries) {
        ExecutiveAnalyticsLogic.buildInstitutionalSummary(
            students = students,
            attendance = attendance,
            marksRows = marksRows,
            feeRecords = feeRecords,
            feeAccounts = feeAccounts,
            feeStructures = feeStructures,
            feeTransactions = feeTransactions,
            syllabusTopics = syllabusTopics,
            inquiries = inquiries,
        )
    }
    val newInquiries = remember(inquiries) { inquiries.count { it.status == "New" } }
    val pendingLeaves = remember(leaves) { leaves.count { it.status == "Pending" } }
    val totalCollected = remember(feeTransactions) { feeTransactions.sumOf { it.amountPaid } }
    val facultyMembers = remember(profiles) {
        profiles.filter { it.role == UserRole.TEACHER || it.role == UserRole.PRINCIPAL }
    }

    var noticeFilter by remember { mutableStateOf("All") }
    val filteredNotices = remember(notices, noticeFilter) {
        if (noticeFilter == "All") notices
        else notices.filter { it.priority.equals(noticeFilter, true) }
    }

    var showNoticeDialog by remember { mutableStateOf(false) }
    var showFestivalDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Institutional Command Header matching PrincipalDashboard.tsx
        item {
            BouncyEntrance {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), ext.saffron.copy(alpha = 0.55f)))),
                    shadowElevation = 6.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd)))
                            .shimmerSheen(maxAlpha = 0.09f, durationMillis = 4200),
                    ) {
                        FestivalAmbientCanvas(festivalResult = activeFest, modifier = Modifier.matchParentSize())
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusBadge(
                                    activeFest?.let { "${it.festival.badgeEmoji} ${it.festival.hindiTitle}" } ?: "Institutional Command",
                                    BadgeTone.SAFFRON,
                                )
                                RotatingCrestRing(size = 42.dp, ringColor = ext.saffron)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "Pranam, ${profile.userName}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    "${SchoolConstants.SCHOOL_NAME} · ${SchoolConstants.AFFILIATION}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HeroGlassPill(
                                    label = "Post Notice",
                                    icon = Icons.Default.Add,
                                    isPrimary = true,
                                    onClick = { showNoticeDialog = true },
                                )
                                HeroGlassPill(
                                    label = "10x Tools",
                                    icon = Icons.Default.Bolt,
                                    onClick = { onNavigate(NavView.SMART_HUB) },
                                )
                                HeroGlassPill(
                                    label = "Executive BI",
                                    icon = Icons.Default.Insights,
                                    onClick = { onNavigate(NavView.ANALYTICS) },
                                )
                                HeroGlassPill(
                                    label = "$newInquiries Inquiries",
                                    icon = Icons.Default.ContactPhone,
                                    onClick = { onNavigate(NavView.INQUIRIES) },
                                )
                                HeroGlassPill(
                                    label = "$pendingLeaves Leaves",
                                    icon = Icons.Default.EventBusy,
                                    onClick = { onNavigate(NavView.LEAVE) },
                                )
                                HeroGlassPill(
                                    label = activeFest?.festival?.badgeEmoji ?: "Theme",
                                    icon = Icons.Default.Celebration,
                                    onClick = { showFestivalDialog = true },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1-Tap Admin Quick Actions Hub for effortless daily operations
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("1-Tap Admin Actions", "Fast access to everyday campus tasks")
                val row1 = listOf(
                    Triple("Attendance", Icons.Default.FactCheck) { onNavigate(NavView.ATTENDANCE) },
                    Triple("Collect Fees", Icons.Default.AccountBalanceWallet) { onNavigate(NavView.FEES) },
                    Triple("Students", Icons.Default.Groups) { onNavigate(NavView.STUDENTS) },
                    Triple("Post Notice", Icons.Default.Campaign) { showNoticeDialog = true },
                )
                val row2 = listOf(
                    Triple("Exam Dhadha", Icons.Default.Grading) { onNavigate(NavView.EXAM_ENGINE) },
                    Triple("Certificates", Icons.Default.Verified) { onNavigate(NavView.CERTIFICATES) },
                    Triple("PTM Slots", Icons.Default.EventAvailable) { onNavigate(NavView.PTM_BOOKING) },
                    Triple("Library", Icons.Default.LocalLibrary) { onNavigate(NavView.LIBRARY) },
                )
                val row3 = listOf(
                    Triple("Toppers", Icons.Default.EmojiEvents) { onNavigate(NavView.TOPPER_ALUMNI) },
                    Triple("Festival", activeFest?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.Celebration) { showFestivalDialog = true },
                    Triple("Pages CMS", Icons.Default.Web) { onNavigate(NavView.PAGES_MANAGER) },
                    Triple("Export PDF", Icons.Default.CloudDownload) { onNavigate(NavView.EXPORT) },
                )
                listOf(row1, row2, row3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { (label, icon, onClickAction) ->
                            GlassmorphicCard(
                                accentColor = cs.primary,
                                cornerRadius = 16.dp,
                                onClick = onClickAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_quick_${label.lowercase().replace(" ", "_")}"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 11.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(cs.primary.copy(alpha = 0.22f), ext.saffron.copy(alpha = 0.16f)),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(icon, contentDescription = label, tint = cs.primary, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Morning Assembly Spotlight Banner
        item {
            MorningAssemblyBannerCard()
        }

        // SARASWATI Question Paper Studio Spotlight Banner
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color.Transparent,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
                modifier = Modifier.clickable { onNavigate(NavView.PAPER_STUDIO) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd, cs.primary)))
                        .shimmerSheen(maxAlpha = 0.11f, durationMillis = 3600),
                ) {
                    FestivalAmbientCanvas(festivalResult = activeFest, modifier = Modifier.matchParentSize())
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(activeFest?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.Description, contentDescription = null, tint = ext.saffron)
                            Text("SARASWATI QUESTION PAPER STUDIO", style = MaterialTheme.typography.labelMedium, color = ext.saffron, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Generate Bilingual CBSE Question Papers & Exam Dhadha Workflows",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNavigate(NavView.PAPER_STUDIO) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
                            ) {
                                Text("Launch Paper Studio", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(NavView.EXAM_ENGINE) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            ) {
                                Text("Exam Dhadha")
                            }
                        }
                    }
                }
            }
        }

        // 4 KPI Grid
        item {
            BouncyEntrance(delayMillis = 80) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = "Total Students",
                            value = metrics.totalStudents.toString(),
                            subtitle = "Active enrollment",
                            icon = Icons.Default.Groups,
                            accentColor = cs.primary,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(NavView.STUDENTS) },
                        )
                        KpiCard(
                            title = "Today Attendance",
                            value = metrics.todayAttendancePct?.let { "$it%" } ?: "—",
                            subtitle = "${metrics.todayPresentCount}/${metrics.todayMarkedCount} marked",
                            icon = Icons.Default.FactCheck,
                            accentColor = ext.emerald,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(NavView.ATTENDANCE) },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = "Active Faculty",
                            value = metrics.activeTeachers.toString(),
                            subtitle = "Acharya accounts",
                            icon = Icons.Default.School,
                            accentColor = ext.saffron,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(NavView.USERS) },
                        )
                        KpiCard(
                            title = "Session Fees",
                            value = AcademicLogic.formatInr(totalCollected),
                            subtitle = "${feeTransactions.size} receipts",
                            icon = Icons.Default.AccountBalanceWallet,
                            accentColor = CyanAccent,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(NavView.FEES) },
                        )
                    }
                }
            }
        }

        // Attendance Bar Chart & 365-Day / Academic Matrix Heatmap
        item {
            BouncyEntrance(delayMillis = 120) {
                GlassmorphicCard(accentColor = cs.primary) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "5-Day Attendance Pulse",
                            subtitle = "Computed live from Supabase attendance registers",
                            actionLabel = "Mark Today",
                            onAction = { onNavigate(NavView.ATTENDANCE) },
                        )
                        AttendanceBarChart(points = metrics.attendanceTrend)
                    }
                }
            }
        }

        item {
            AttendanceHeatmapCard(
                records = attendance,
                title = "School Attendance Heatmap",
            )
        }

        // Executive BI & Predictive Risk Radar Spotlight
        item {
            GlassmorphicCard(
                accentColor = ext.saffron,
                enableShimmer = true,
                onClick = { onNavigate(NavView.ANALYTICS) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AnimatedProgressRing(
                        progress = execSummary.compositeScore / 100f,
                        label = "${execSummary.compositeScore}",
                        color = ext.saffron,
                        modifier = Modifier.size(64.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusBadge("Executive BI & Risk Radar", BadgeTone.INDIGO)
                        Text("Institutional Health Score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${execSummary.criticalRiskCount + execSummary.watchRiskCount} student alerts · Fee ${execSummary.feeCollectionPct}% · NEP ${execSummary.nepReadiness.readinessPct}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onNavigate(NavView.ANALYTICS) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("principal_open_exec_bi"),
                    ) {
                        Icon(Icons.Default.Insights, contentDescription = "Open Executive BI Hub")
                    }
                }
            }
        }

        if (execSummary.houseStandings.isNotEmpty()) {
            item {
                HouseStandingPodiumCard(standings = execSummary.houseStandings)
            }
        }

        // Quick ERP Modules
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Quick School Modules")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val quickList = listOf(
                        Triple(NavView.IMPORTANT_DOWNLOADS, "Important Downloads", Icons.Default.DownloadForOffline),
                        Triple(NavView.MARKS, "Marks Entry", Icons.Default.WorkspacePremium),
                        Triple(NavView.EXAM_ENGINE, "Exam Dhadha", Icons.Default.Grading),
                        Triple(NavView.ID_CARDS, "ID & Admit Cards", Icons.Default.Badge),
                        Triple(NavView.SEATING, "Seating Plan", Icons.Default.EventSeat),
                        Triple(NavView.GALLERY, "Photo Gallery", Icons.Default.PhotoLibrary),
                        Triple(NavView.EXPORT, "Export PDF / CSV", Icons.Default.CloudDownload),
                    )
                    quickList.forEach { (nav, label, icon) ->
                        ElevatedButton(
                            onClick = { onNavigate(nav) },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label)
                        }
                    }
                }
            }
        }

        // Teaching Faculty Directory preview matching PrincipalDashboard.tsx
        if (facultyMembers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Teaching Faculty Directory",
                    subtitle = "${facultyMembers.size} staff accounts",
                    actionLabel = "Manage",
                    onAction = { onNavigate(NavView.USERS) },
                )
            }
            items(facultyMembers.take(4), key = { it.id }) { fac ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(fac.avatarInitials, fontWeight = FontWeight.Bold, color = cs.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fac.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${fac.designation ?: fac.role.shortLabel} · ${fac.assignedClass ?: fac.departmentOrClass}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                        StatusBadge(fac.role.shortLabel, BadgeTone.INDIGO)
                    }
                }
            }
        }

        // Live Notice Board with Filter Tabs matching PrincipalDashboard.tsx
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "School Notices & Circulars",
                    subtitle = "${notices.size} active",
                    actionLabel = "+ Post Notice",
                    onAction = { showNoticeDialog = true },
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("All", "Urgent", "Important", "General").forEach { tab ->
                        FilterChip(
                            selected = noticeFilter == tab,
                            onClick = { noticeFilter = tab },
                            label = { Text(tab) },
                        )
                    }
                }
            }
        }

        if (filteredNotices.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Campaign,
                    title = "No Notices Found",
                    subtitle = "Tap '+ Post Notice' to broadcast an announcement to teachers, students, and the public website.",
                    actionLabel = "Post First Notice",
                    onAction = { showNoticeDialog = true },
                )
            }
        } else {
            items(filteredNotices.take(8), key = { it.id }) { n ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text("${n.audience} · ${n.date} · By ${n.issuedBy}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(n.priority, if (n.priority == "Urgent") BadgeTone.ROSE else BadgeTone.INDIGO)
                        IconButton(
                            onClick = { viewModel.deleteNotice(n.id) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete notice", tint = cs.error)
                        }
                    }
                }
            }
        }
    }

    if (showNoticeDialog) {
        PostNoticeDialog(
            onDismiss = { showNoticeDialog = false },
            onSubmit = { title, audience, priority ->
                viewModel.addNotice(title, audience, priority)
                showNoticeDialog = false
            },
        )
    }

    if (showFestivalDialog) {
        QuickFestivalSwitcherDialog(
            currentMode = cmsOverrides["site.festival_theme"] ?: "auto",
            activeFestival = activeFest,
            canEdit = true,
            onSelectFestivalMode = { mode -> viewModel.setFestivalThemeMode(mode) },
            onDismiss = { showFestivalDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostNoticeDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("All School") }
    var priority by remember { mutableStateOf("General") }
    val audiences = listOf("All School", "Teachers & Staff", "Students & Parents", "Class 10 & 12")
    val priorities = listOf("General", "Important", "Urgent")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish School Notice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Announcement Title / Message") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("notice_title_input"),
                )
                Text("Audience", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    audiences.forEach { a ->
                        FilterChip(selected = audience == a, onClick = { audience = a }, label = { Text(a) })
                    }
                }
                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    priorities.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onSubmit(title, audience, priority) },
                modifier = Modifier.testTag("notice_submit_button"),
            ) {
                Text("Broadcast")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
