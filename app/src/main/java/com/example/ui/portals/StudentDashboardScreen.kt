package com.example.ui.portals

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import com.example.ui.features.Student360BottomSheet
import com.example.ui.theme.*
import com.example.utils.AcademicLogic
import com.example.utils.ExecutiveAnalyticsLogic
import com.example.utils.RevisionFlashcardsData

@Composable
fun StudentDashboardScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
    onNavigate: (NavView) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()
    val marksRows by viewModel.marksRows.collectAsStateWithLifecycle()
    val feeRecords by viewModel.feeRecords.collectAsStateWithLifecycle()
    val feeAccounts by viewModel.feeAccounts.collectAsStateWithLifecycle()
    val feeStructures by viewModel.feeStructures.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val feeTransactions by viewModel.feeTransactions.collectAsStateWithLifecycle()
    val biometricPunches by viewModel.biometricPunches.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()

    var showMy360Sheet by remember { mutableStateOf(false) }

    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }
    val myAttendanceRows = remember(attendance, linked) {
        if (linked == null) emptyList() else attendance.filter { it.studentId == linked.id }
    }
    val myAttendancePct = remember(myAttendanceRows, linked) {
        if (linked == null) null
        else if (myAttendanceRows.isEmpty()) linked.attendancePct
        else (myAttendanceRows.count { it.status == "Present" || it.status == "Late" } * 100.0) / myAttendanceRows.size
    }
    val feeSummary = remember(linked, feeRecords, feeAccounts, feeStructures) {
        if (linked == null) "Check Ledger" to 0
        else AcademicLogic.computeDynamicStudentFeeStatus(linked, feeRecords, feeAccounts, feeStructures)
    }
    val myHomework = remember(homework, linked) {
        if (linked == null) homework else homework.filter { it.className == linked.className }
    }
    val myMarks = remember(marksRows, linked) {
        if (linked == null) emptyList() else marksRows.filter { it.studentId == linked.id }
    }
    val radarPairs = remember(myMarks) {
        myMarks.take(6).map { row ->
            val max = (row.maxTheory + row.maxPractical).coerceAtLeast(1).toFloat()
            val pct = (((row.theoryMarks + row.practicalMarks).toFloat() / max) * 100f).coerceIn(0f, 100f)
            row.subject to pct
        }
    }

    val (tierLabel, dailyCards) = remember(linked?.className) {
        RevisionFlashcardsData.getDailyCardsForClass(linked?.className)
    }
    var cardIndex by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val flipRotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "flashcardFlip",
    )
    val houseStandings = remember(students, attendance, marksRows) {
        ExecutiveAnalyticsLogic.computeHouseStandings(students, attendance, marksRows)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Student Hero Banner matching StudentDashboard.tsx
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
                                    if (linked != null) "${linked.className}-${linked.section} · Roll ${linked.rollNo}" else "Student / Parent",
                                    BadgeTone.SAFFRON,
                                )
                                RotatingCrestRing(size = 42.dp, ringColor = ext.saffron)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(linked?.name ?: profile.userName, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    if (linked != null) "Adm No: ${linked.admissionNo} · House: ${linked.house}" else profile.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.82f),
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HeroGlassPill(
                                    label = "360° Portfolio",
                                    icon = Icons.Default.AccountCircle,
                                    isPrimary = true,
                                    onClick = { if (linked != null) showMy360Sheet = true else onNavigate(NavView.MARKS) },
                                )
                                HeroGlassPill(
                                    label = "10x Tools",
                                    icon = Icons.Default.Bolt,
                                    onClick = { onNavigate(NavView.SMART_HUB) },
                                )
                                HeroGlassPill(
                                    label = "Report Card",
                                    icon = Icons.Default.WorkspacePremium,
                                    onClick = { onNavigate(NavView.MARKS) },
                                )
                                HeroGlassPill(
                                    label = "ID Card",
                                    icon = Icons.Default.Badge,
                                    onClick = { onNavigate(NavView.ID_CARDS) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1-Tap Student & Parent Hub
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("1-Tap Student Hub", "Instant access to classes, fees & cards")
                val rows = listOf(
                    listOf(
                        Triple("Homework", Icons.AutoMirrored.Filled.Assignment) { onNavigate(NavView.HOMEWORK) },
                        Triple("Report Card", Icons.Default.WorkspacePremium) { onNavigate(NavView.MARKS) },
                        Triple("Fees & Pay", Icons.Default.AccountBalanceWallet) { onNavigate(NavView.FEES) },
                    ),
                    listOf(
                        Triple("Attendance", Icons.Default.FactCheck) { onNavigate(NavView.ATTENDANCE) },
                        Triple("Timetable", Icons.Default.Schedule) { onNavigate(NavView.TIMETABLE) },
                        Triple("ID Card", Icons.Default.Badge) { onNavigate(NavView.ID_CARDS) },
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
                                    .testTag("student_quick_${label.lowercase().replace(" ", "_").replace("&", "")}"),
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

        // Orbital Attendance Progress Card + Fee KPI matching StudentDashboard.tsx
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassmorphicCard(
                    accentColor = ext.emerald,
                    cornerRadius = 16.dp,
                    onClick = { onNavigate(NavView.ATTENDANCE) },
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val pct = myAttendancePct?.toFloat() ?: 0f
                        AnimatedProgressRing(
                            progress = pct / 100f,
                            label = myAttendancePct?.let { "${it.toInt()}%" } ?: "—",
                            color = ext.emerald,
                            modifier = Modifier.size(60.dp),
                        )
                        Column {
                            Text("Attendance", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                            Text(if (myAttendancePct != null) "Tap register" else "No entries yet", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                KpiCard(
                    title = "Fee Balance",
                    value = AcademicLogic.formatInr(feeSummary.second),
                    subtitle = feeSummary.first,
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = ext.saffron,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(NavView.FEES) },
                )
            }
        }

        // Subject Performance Radar Chart (from StudentDashboard.tsx)
        if (radarPairs.size >= 3) {
            item {
                RadarChartCard(
                    title = "Subject Standing Radar",
                    labels = radarPairs.map { it.first },
                    values = radarPairs.map { it.second },
                )
            }
        }

        // Attendance Matrix Heatmap
        if (myAttendanceRows.isNotEmpty()) {
            item {
                AttendanceHeatmapCard(
                    records = myAttendanceRows,
                    title = "My Attendance Matrix",
                )
            }
        }

        // Live House Championship Standing
        if (houseStandings.isNotEmpty()) {
            item {
                HouseStandingPodiumCard(
                    standings = houseStandings,
                    highlightedHouse = linked?.house,
                )
            }
        }

        // Daily Concept Revision Flashcard (with 3D flip animation)
        item {
            val activeCard = dailyCards[cardIndex % dailyCards.size]
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Daily Revision Flashcards", "Tier: $tierLabel · Tap card to flip")
                val flashInteraction = remember { MutableInteractionSource() }
                val flashScale by rememberSpringPressScale(flashInteraction, pressedScale = 0.97f)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = flashScale
                            scaleY = flashScale
                            rotationY = flipRotation
                            cameraDistance = 12f * density
                        }
                        .clip(MaterialTheme.shapes.large)
                        .clickable(
                            interactionSource = flashInteraction,
                            indication = LocalIndication.current,
                            onClick = { flipped = !flipped },
                        )
                        .testTag("student_revision_flashcard"),
                    shape = MaterialTheme.shapes.large,
                    color = if (flipRotation <= 90f) cs.surface else cs.primaryContainer,
                    border = BorderStroke(1.2.dp, cs.primary.copy(alpha = 0.5f)),
                    tonalElevation = 2.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .padding(18.dp)
                            .graphicsLayer {
                                if (flipRotation > 90f) rotationY = 180f
                            },
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusBadge(activeCard.subject, BadgeTone.INDIGO)
                            Text(
                                "${(cardIndex % dailyCards.size) + 1} / ${dailyCards.size}",
                                style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                                color = ext.mutedText,
                            )
                        }
                        if (flipRotation <= 90f) {
                            Text("QUESTION", style = MaterialTheme.typography.labelSmall, color = ext.saffron)
                            Text(activeCard.question, style = MaterialTheme.typography.titleMedium)
                            Text("Tap card to reveal answer", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        } else {
                            Text("ANSWER", style = MaterialTheme.typography.labelSmall, color = ext.emerald)
                            Text(activeCard.answer, style = MaterialTheme.typography.titleMedium, color = cs.onPrimaryContainer)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = {
                                    flipped = false
                                    cardIndex = (cardIndex + 1) % dailyCards.size
                                },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Next Card →")
                            }
                        }
                    }
                }
            }
        }

        // Class Homework Preview
        item {
            SectionHeader(
                title = "Assigned Homework & Files",
                subtitle = "${myHomework.size} assignment(s)",
                actionLabel = "View All",
                onAction = { onNavigate(NavView.HOMEWORK) },
            )
        }
        if (myHomework.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = "No Homework Found",
                    subtitle = "New assignments posted by teachers will appear here.",
                )
            }
        } else {
            items(myHomework.take(4), key = { it.id }) { hw ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.clickable { onNavigate(NavView.HOMEWORK) },
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(hw.title, style = MaterialTheme.typography.titleSmall)
                            Text("${hw.subject} · Due ${hw.dueDate}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(hw.status, BadgeTone.SAFFRON)
                    }
                }
            }
        }

        // Upcoming Events
        if (events.isNotEmpty()) {
            item { SectionHeader("Upcoming Holidays & Exams", "${events.size} scheduled", "Calendar") { onNavigate(NavView.EVENTS) } }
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

        // Notices
        item { SectionHeader("School Circulars", "${notices.size} active") }
        items(notices.take(4), key = { it.id }) { n ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text("${n.date} · ${n.issuedBy}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    StatusBadge(n.priority, BadgeTone.INDIGO)
                }
            }
        }
    }

    val linkedStudent = linked
    if (showMy360Sheet && linkedStudent != null) {
        Student360BottomSheet(
            student = linkedStudent,
            attendance = attendance,
            marksRows = marksRows,
            feeRecords = feeRecords,
            feeAccounts = feeAccounts,
            feeStructures = feeStructures,
            feeTransactions = feeTransactions,
            biometricPunches = biometricPunches,
            activeSession = activeSession,
            onDismiss = { showMy360Sheet = false },
            onExportFeedback = { title, err -> viewModel.notifyUser(title, isError = err) },
        )
    }
}
