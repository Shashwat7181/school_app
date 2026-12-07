package com.example.ui.portals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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

@Composable
fun PrincipalDashboardScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
    onNavigate: (NavView) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val inquiries by viewModel.inquiries.collectAsStateWithLifecycle()
    val leaves by viewModel.leaves.collectAsStateWithLifecycle()
    val feeTransactions by viewModel.feeTransactions.collectAsStateWithLifecycle()

    val metrics = remember(students, profiles, attendance, homework) {
        AcademicLogic.computeDashboardMetrics(students, profiles, attendance, homework)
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Institutional Command Header matching PrincipalDashboard.tsx
        item {
            BouncyEntrance {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(IndigoMidnight, IndigoDeep))),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatusBadge("Institutional Command Dashboard", BadgeTone.SAFFRON)
                        Text(
                            "Pranam, ${profile.userName}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${SchoolConstants.SCHOOL_NAME} · ${SchoolConstants.AFFILIATION}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AssistChip(
                                onClick = { showNoticeDialog = true },
                                label = { Text("+ Post Notice") },
                                colors = AssistChipDefaults.assistChipColors(containerColor = SaffronBright, labelColor = IndigoMidnight),
                            )
                            AssistChip(
                                onClick = { onNavigate(NavView.INQUIRIES) },
                                label = { Text("$newInquiries New Inquiries") },
                                colors = AssistChipDefaults.assistChipColors(containerColor = Color.White.copy(alpha = 0.14f), labelColor = Color.White),
                            )
                            AssistChip(
                                onClick = { onNavigate(NavView.LEAVE) },
                                label = { Text("$pendingLeaves Pending Leaves") },
                                colors = AssistChipDefaults.assistChipColors(containerColor = Color.White.copy(alpha = 0.14f), labelColor = SaffronGold),
                            )
                        }
                    }
                }
            }
        }

        // Morning Assembly Spotlight Banner
        item {
            BouncyEntrance(delayMillis = 40) {
                MorningAssemblyBannerCard()
            }
        }

        // SARASWATI AI Paper Studio Spotlight Banner matching PrincipalDashboard.tsx
        item {
            BouncyEntrance(delayMillis = 60) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable { onNavigate(NavView.PAPER_STUDIO) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(Brush.horizontalGradient(listOf(Color(0xFF1E1B4B), IndigoDeep, Color(0xFF312E81))))
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SaffronBright)
                                Text("SARASWATI AI QUESTION PAPER STUDIO", style = MaterialTheme.typography.labelMedium, color = SaffronBright, fontWeight = FontWeight.Bold)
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
                                    colors = ButtonDefaults.buttonColors(containerColor = SaffronBright, contentColor = IndigoMidnight),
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
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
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

        item {
            AttendanceHeatmapCard(
                records = attendance,
                title = "School Attendance Heatmap",
            )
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
