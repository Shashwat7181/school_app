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
import androidx.compose.material.icons.automirrored.filled.Assignment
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
    val activeFest = LocalActiveFestival.current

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
                                    if (profile.assignedClass != null) "Classroom · ${profile.assignedClass}" else "Acharya Workspace",
                                    BadgeTone.SAFFRON,
                                )
                                RotatingCrestRing(size = 42.dp, ringColor = ext.saffron)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Namaste, ${profile.userName}", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                Text(profile.departmentOrClass, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HeroGlassPill(
                                    label = "Take Attendance",
                                    icon = Icons.Default.FactCheck,
                                    isPrimary = true,
                                    onClick = { onNavigate(NavView.ATTENDANCE) },
                                )
                                HeroGlassPill(
                                    label = "10x Tools",
                                    icon = Icons.Default.Bolt,
                                    onClick = { onNavigate(NavView.SMART_HUB) },
                                )
                                HeroGlassPill(
                                    label = "Marks Register",
                                    icon = Icons.Default.WorkspacePremium,
                                    onClick = { onNavigate(NavView.MARKS) },
                                )
                                HeroGlassPill(
                                    label = "Class BI",
                                    icon = Icons.Default.Insights,
                                    onClick = { onNavigate(NavView.ANALYTICS) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1-Tap Class Actions Hub for Acharya / Teachers
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("1-Tap Class Actions", "Quick tools for daily teaching")
                val rows = listOf(
                    listOf(
                        Triple("Attendance", Icons.Default.FactCheck) { onNavigate(NavView.ATTENDANCE) },
                        Triple("Homework", Icons.AutoMirrored.Filled.Assignment) { onNavigate(NavView.HOMEWORK) },
                        Triple("Enter Marks", Icons.Default.WorkspacePremium) { onNavigate(NavView.MARKS) },
                    ),
                    listOf(
                        Triple("Paper Studio", Icons.Default.Description) { onNavigate(NavView.PAPER_STUDIO) },
                        Triple("Syllabus", Icons.Default.MenuBook) { onNavigate(NavView.SYLLABUS) },
                        Triple("Timetable", Icons.Default.Schedule) { onNavigate(NavView.TIMETABLE) },
                    ),
                    listOf(
                        Triple("PTM Slots", Icons.Default.EventAvailable) { onNavigate(NavView.PTM_BOOKING) },
                        Triple("Library", Icons.Default.LocalLibrary) { onNavigate(NavView.LIBRARY) },
                        Triple("Certificates", Icons.Default.Verified) { onNavigate(NavView.CERTIFICATES) },
                    ),
                )
                rows.forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { (label, icon, onClickAction) ->
                            GlassmorphicCard(
                                accentColor = cs.primary,
                                cornerRadius = 16.dp,
                                onClick = onClickAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("teacher_quick_${label.lowercase().replace(" ", "_")}"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 11.dp, horizontal = 6.dp),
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
                                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Morning Assembly Spotlight Banner
        item {
            MorningAssemblyBannerCard()
        }

        // SARASWATI Question Paper Studio Spotlight
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Color.Transparent,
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(activeFest?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.Description, contentDescription = null, tint = ext.saffron)
                            Text("SARASWATI QUESTION PAPER STUDIO", style = MaterialTheme.typography.labelMedium, color = ext.saffron, fontWeight = FontWeight.Bold)
                        }
                        Text("Create CBSE Bilingual Question Papers & Homework Sheets in Seconds", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNavigate(NavView.PAPER_STUDIO) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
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
