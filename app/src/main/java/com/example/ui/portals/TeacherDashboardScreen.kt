package com.example.ui.portals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.NavView
import com.example.model.RoleProfile
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun TeacherDashboardScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
    onNavigate: (NavView) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()
    val proxies by viewModel.proxies.collectAsStateWithLifecycle()
    val syllabus by viewModel.syllabusTopics.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()

    val myStudents = remember(students, profile) {
        if (!profile.assignedClass.isNullOrBlank()) {
            students.filter { it.className == profile.assignedClass }
        } else students
    }
    val completedTopics = remember(syllabus) { syllabus.count { it.status == "Completed" } }
    val syllabusPct = if (syllabus.isNotEmpty()) (completedTopics * 100) / syllabus.size else 0
    val pendingProxies = remember(proxies) { proxies.filter { it.status != "Acknowledged" } }

    var showNoticeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header Banner matching TeacherDashboard.tsx
        item {
            BouncyEntrance {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(IndigoMidnight, IndigoDeep))),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatusBadge(
                            if (profile.assignedClass != null) "Academic & Classroom Overview · ${profile.assignedClass}" else "Faculty / Acharya Workspace",
                            BadgeTone.SAFFRON,
                        )
                        Text("Namaste, ${profile.userName}", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(profile.departmentOrClass, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AssistChip(
                                onClick = { onNavigate(NavView.ATTENDANCE) },
                                label = { Text("Take Attendance") },
                                colors = AssistChipDefaults.assistChipColors(containerColor = SaffronBright, labelColor = IndigoMidnight),
                            )
                            AssistChip(
                                onClick = { onNavigate(NavView.MARKS) },
                                label = { Text("Marks Register") },
                                colors = AssistChipDefaults.assistChipColors(containerColor = Color.White.copy(alpha = 0.14f), labelColor = Color.White),
                            )
                        }
                    }
                }
            }
        }

        // Daily Morning Assembly Spotlight Banner
        item {
            BouncyEntrance(delayMillis = 40) {
                MorningAssemblyBannerCard()
            }
        }

        // SARASWATI AI Paper Studio Spotlight matching TeacherDashboard.tsx
        item {
            BouncyEntrance(delayMillis = 60) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    modifier = Modifier.clickable { onNavigate(NavView.PAPER_STUDIO) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(Brush.horizontalGradient(listOf(Color(0xFF1E1B4B), IndigoDeep, IndigoPrimary)))
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SaffronBright)
                                Text("SARASWATI AI QUESTION PAPER STUDIO", style = MaterialTheme.typography.labelMedium, color = SaffronBright, fontWeight = FontWeight.Bold)
                            }
                            Text("Create CBSE Bilingual Question Papers & Homework Sheets in Seconds", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onNavigate(NavView.PAPER_STUDIO) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SaffronBright, contentColor = IndigoMidnight),
                                ) {
                                    Text("Launch Paper Studio", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onNavigate(NavView.HOMEWORK) },
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                ) {
                                    Text("Post Homework")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = "Class Roster",
                    value = myStudents.size.toString(),
                    subtitle = profile.assignedClass ?: "All classes",
                    icon = Icons.Default.Groups,
                    accentColor = cs.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(NavView.STUDENTS) },
                )
                KpiCard(
                    title = "Homework Posted",
                    value = homework.size.toString(),
                    subtitle = "${homework.count { it.status == "Active" }} active",
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    accentColor = ext.saffron,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(NavView.HOMEWORK) },
                )
            }
        }

        // Syllabus Tracker
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AnimatedProgressRing(
                        progress = syllabusPct / 100f,
                        label = "$syllabusPct%",
                        color = ext.emerald,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Syllabus Tracker", style = MaterialTheme.typography.titleMedium)
                        Text("$completedTopics of ${syllabus.size} chapters completed", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { onNavigate(NavView.SYLLABUS) }) {
                                Text("Update Chapters")
                            }
                            OutlinedButton(onClick = { onNavigate(NavView.TIMETABLE) }) {
                                Text("Timetable")
                            }
                        }
                    }
                }
            }
        }

        if (pendingProxies.isNotEmpty()) {
            item {
                SectionHeader("Pending Substitute / Proxy Duty", "Tap Acknowledge after viewing period slot")
            }
            items(pendingProxies.take(4), key = { it.id }) { px ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ext.saffronContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ext.saffron),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${px.className} · Period ${px.periodNumber} (${px.subject})", style = MaterialTheme.typography.titleSmall)
                            Text("${px.proxyDate} · Substitute: ${px.substituteTeacherName}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        Button(onClick = { viewModel.acknowledgeProxy(px.id) }) {
                            Text("Acknowledge")
                        }
                    }
                }
            }
        }

        if (events.isNotEmpty()) {
            item { SectionHeader("Upcoming Holidays & Events", "${events.size} scheduled", "Calendar") { onNavigate(NavView.EVENTS) } }
            items(events.take(3), key = { it.id }) { ev ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                            Text(ev.date, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(ev.category, BadgeTone.SAFFRON)
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "School Notices",
                actionLabel = "+ Notice",
                onAction = { showNoticeDialog = true },
            )
        }

        items(notices.take(5), key = { it.id }) { n ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text("${n.audience} · ${n.date}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    StatusBadge(n.priority, BadgeTone.INDIGO)
                }
            }
        }
    }

    if (showNoticeDialog) {
        PostNoticeDialog(
            onDismiss = { showNoticeDialog = false },
            onSubmit = { t, a, p ->
                viewModel.addNotice(t, a, p)
                showNoticeDialog = false
            },
        )
    }
}
