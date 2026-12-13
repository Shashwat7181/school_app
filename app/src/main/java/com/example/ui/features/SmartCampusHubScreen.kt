package com.example.ui.features

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.RoleProfile
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.SmartCampusToolsEngine
import kotlinx.coroutines.delay
import java.util.Calendar

private enum class ToolCategory(val label: String) {
    ALL("All (40)"),
    ACADEMICS("Academics"),
    EXAMS("Exams"),
    ADMIN("Admin & Fee"),
    SAFETY("Safety & Lab"),
    PARENTS("Parents"),
}

private enum class SmartToolTab(
    val id: String,
    val label: String,
    val category: ToolCategory,
    val icon: ImageVector,
) {
    // Original 9 panels (+ Hero Live Bell = 10)
    BELL_AND_PTM("bell_ptm", "PTM Scheduler", ToolCategory.PARENTS, Icons.Default.NotificationsActive),
    WHATSAPP("whatsapp", "WhatsApp Broadcast", ToolCategory.PARENTS, Icons.Default.Send),
    WHAT_IF("what_if", "Marks What-If", ToolCategory.EXAMS, Icons.Default.Tune),
    SCHOLARSHIP("scholarship", "Scholarships", ToolCategory.ADMIN, Icons.Default.CardGiftcard),
    TOPPERS("toppers", "Toppers Merit", ToolCategory.EXAMS, Icons.Default.EmojiEvents),
    QUIZ("quiz", "Sanskar Quiz", ToolCategory.ACADEMICS, Icons.Default.Psychology),
    REMEDIAL("remedial", "Study Plan", ToolCategory.ACADEMICS, Icons.Default.MenuBook),
    GATE_PASS("gate_pass", "Student Gate Pass", ToolCategory.SAFETY, Icons.Default.QrCode2),
    SAFETY("safety", "Safety Audit", ToolCategory.SAFETY, Icons.Default.VerifiedUser),

    // 30 New Smart Campus Tools (#11 - #40)
    ATTENDANCE_RECOVERY("att_recovery", "75% Attendance Plan", ToolCategory.ACADEMICS, Icons.Default.EventAvailable),
    NEP_HPC("nep_hpc", "NEP 360° HPC", ToolCategory.ACADEMICS, Icons.Default.AutoAwesome),
    STREAM_MATCHER("stream_match", "10->11 Stream Match", ToolCategory.ACADEMICS, Icons.Default.AltRoute),
    CBSE_80_20("cbse_80_20", "CBSE 80+20 Check", ToolCategory.EXAMS, Icons.Default.FactCheck),
    FEE_EMI("fee_emi", "Fee EMI Planner", ToolCategory.ADMIN, Icons.Default.Calculate),
    SIBLING_CONCESSION("sibling_disc", "Sibling Concession", ToolCategory.ADMIN, Icons.Default.FamilyRestroom),
    DEFAULTER_LADDER("defaulter_ladder", "Fee Escalation", ToolCategory.ADMIN, Icons.Default.ReceiptLong),
    LIBRARY_FINES("library_fines", "Library & ₹2 Fine", ToolCategory.ACADEMICS, Icons.Default.LocalLibrary),
    LOST_FOUND("lost_found", "Lost & Found Desk", ToolCategory.SAFETY, Icons.Default.Inventory2),
    VISITOR_TOKEN("visitor_token", "Visitor Gate Token", ToolCategory.SAFETY, Icons.Default.Badge),
    ASSEMBLY_ROSTER("assembly_roster", "Assembly Roster", ToolCategory.ACADEMICS, Icons.Default.Campaign),
    LAB_STOCK("lab_stock", "Lab Stock Monitor", ToolCategory.SAFETY, Icons.Default.Science),
    BUS_ETA("bus_eta", "Bus Stop ETA", ToolCategory.PARENTS, Icons.Default.DirectionsBus),
    PROXY_FINDER("proxy_finder", "Free Proxy Finder", ToolCategory.ADMIN, Icons.Default.PersonSearch),
    POMODORO("pomodoro", "Focus Pomodoro", ToolCategory.ACADEMICS, Icons.Default.Timer),
    FORMULA_VAULT("formula_vault", "Formula & Shlokas", ToolCategory.ACADEMICS, Icons.Default.Functions),
    DUAL_CIRCULAR("dual_circular", "Dual Notice Maker", ToolCategory.PARENTS, Icons.Default.Translate),
    HOUSE_BOARD("house_board", "House Championship", ToolCategory.ACADEMICS, Icons.Default.MilitaryTech),
    GREETING_CARD("greeting_card", "Greeting Cards", ToolCategory.PARENTS, Icons.Default.Celebration),
    SWACHH_AUDIT("swachh_audit", "Swachh Green Audit", ToolCategory.SAFETY, Icons.Default.Eco),
    SOS_CARD("sos_card", "Emergency SOS Card", ToolCategory.SAFETY, Icons.Default.HealthAndSafety),
    DIVISIONS("divisions", "Division Analyzer", ToolCategory.EXAMS, Icons.Default.PieChart),
    SEAT_VACANCY("seat_vacancy", "Seat Vacancy Matrix", ToolCategory.ADMIN, Icons.Default.EventSeat),
    STAFF_CL("staff_cl", "Staff Leave Quota", ToolCategory.ADMIN, Icons.Default.WorkHistory),
    EXAM_MILESTONES("exam_milestones", "Milestone Radar", ToolCategory.EXAMS, Icons.Default.CalendarMonth),
    HOMEWORK_LOAD("hw_load", "Homework Balance", ToolCategory.ACADEMICS, Icons.Default.AssignmentTurnedIn),
    VERIFY_HASH("verify_hash", "Verification Seal", ToolCategory.EXAMS, Icons.Default.Verified),
    CERT_DRAFTER("cert_drafter", "Certificate Drafter", ToolCategory.ADMIN, Icons.Default.Description),
    PARENT_REACH("parent_reach", "Parent Connect Pulse", ToolCategory.PARENTS, Icons.Default.ConnectWithoutContact),
    MORNING_BRIEF("morning_brief", "60s Morning Brief", ToolCategory.ADMIN, Icons.Default.WbSunny),
}

@Composable
fun SmartCampusHubScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val ext = LocalSaraswatiColors.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val marksRows by viewModel.marksRows.collectAsStateWithLifecycle()
    val feeAccounts by viewModel.feeAccounts.collectAsStateWithLifecycle()
    val feeRecords by viewModel.feeRecords.collectAsStateWithLifecycle()
    val syllabusTopics by viewModel.syllabusTopics.collectAsStateWithLifecycle()
    val timetableSlots by viewModel.timetables.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val transportRoutes by viewModel.transportRoutes.collectAsStateWithLifecycle()
    val leaves by viewModel.leaves.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(ToolCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(SmartToolTab.MORNING_BRIEF) }

    val visibleTabs by remember {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            SmartToolTab.entries.filter { tab ->
                val catMatch = selectedCategory == ToolCategory.ALL || tab.category == selectedCategory
                val queryMatch = q.isBlank() || tab.label.lowercase().contains(q) || tab.category.label.lowercase().contains(q)
                catMatch && queryMatch
            }
        }
    }

    // Live device clock tick every 15s for real-time period bell countdown (#1 of 40)
    var clockTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15000)
            clockTick++
        }
    }
    val bellState = remember(clockTick, timetableSlots) {
        val cal = Calendar.getInstance()
        SmartCampusToolsEngine.computeLiveCampusBell(
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            minuteOfHour = cal.get(Calendar.MINUTE),
            timetableHints = timetableSlots,
        )
    }
    val bellProgress by animateFloatAsState(
        targetValue = bellState.progressFraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 780f),
        label = "bellGauge",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("smart_campus_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // #1 of 40: Live Campus Bell & Period Countdown Hero Card
        item {
            BouncyEntrance {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), ext.saffron.copy(alpha = 0.6f)))),
                    shadowElevation = 6.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd)))
                            .shimmerSheen(maxAlpha = 0.08f, durationMillis = 2800)
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PulseRadarDot(color = if (bellState.inSession) ext.emerald else ext.saffronGold, size = 8.dp)
                                    Text(
                                        text = if (bellState.inSession) "LIVE BELL · IN SESSION" else "LIVE CAMPUS BELL",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.saffronGold,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                StatusBadge(bellState.timeRange, BadgeTone.SAFFRON)
                            }
                            Text(bellState.periodTitle, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                            Text(bellState.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.18f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(bellProgress)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Brush.horizontalGradient(listOf(ext.saffron, ext.saffronGold, Color.White))),
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(bellState.nextUpLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                if (bellState.minutesLeft > 0) {
                                    Text("${bellState.minutesLeft} min left", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = ext.saffronGold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fast Search + Category Filter + Tool Chips (All 40 Features 1-tap away)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("40x Smart Campus Power Suite", "${visibleTabs.size} tools matching filter")
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search any of 40 tools (e.g. Fee, NEP, Bus, Lab, Pomodoro)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("smart_hub_search_input"),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ToolCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    visibleTabs.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            leadingIcon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("smart_tool_tab_${tab.id}"),
                        )
                    }
                }
            }
        }

        // Ultra-snappy Animated Active Tool Workspace
        item {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    (fadeIn(tween(50)) + scaleIn(initialScale = 0.985f, animationSpec = spring(dampingRatio = 0.88f, stiffness = 1350f)))
                        .togetherWith(fadeOut(tween(40)))
                },
                label = "smartToolSwitch",
            ) { tab ->
                when (tab) {
                    SmartToolTab.BELL_AND_PTM -> PtmSlotSchedulerToolPanel(students)
                    SmartToolTab.WHATSAPP -> BilingualBroadcastToolPanel(students) { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.WHAT_IF -> WhatIfMarksSimulatorPanel(marksRows)
                    SmartToolTab.SCHOLARSHIP -> ScholarshipScannerPanel(students, marksRows, feeAccounts)
                    SmartToolTab.TOPPERS -> ToppersAndMeritPanel(students, marksRows)
                    SmartToolTab.QUIZ -> SanskarQuizPanel()
                    SmartToolTab.REMEDIAL -> RemedialBoosterPanel(syllabusTopics, marksRows)
                    SmartToolTab.GATE_PASS -> DigitalGatePassPanel(students, profile.userName) { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.SAFETY -> CampusSafetyChecklistPanel { t, m -> viewModel.notifyUser(t, m) }

                    SmartToolTab.ATTENDANCE_RECOVERY -> AttendanceRecoveryPanel()
                    SmartToolTab.NEP_HPC -> NepHolisticIndexPanel(students, marksRows)
                    SmartToolTab.STREAM_MATCHER -> StreamMatcherPanel()
                    SmartToolTab.CBSE_80_20 -> Cbse80Plus20Panel()
                    SmartToolTab.FEE_EMI -> FeeInstallmentPlannerPanel()
                    SmartToolTab.SIBLING_CONCESSION -> SiblingConcessionPanel()
                    SmartToolTab.DEFAULTER_LADDER -> DefaulterLadderPanel(students)
                    SmartToolTab.LIBRARY_FINES -> LibraryFineTrackerPanel()
                    SmartToolTab.LOST_FOUND -> LostFoundDeskPanel()
                    SmartToolTab.VISITOR_TOKEN -> VisitorGateTokenPanel { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.ASSEMBLY_ROSTER -> AssemblyDutyRosterPanel()
                    SmartToolTab.LAB_STOCK -> LabStockMonitorPanel()
                    SmartToolTab.BUS_ETA -> BusRouteEtaPanel(transportRoutes)
                    SmartToolTab.PROXY_FINDER -> ProxyTeacherFinderPanel(timetableSlots, profiles)
                    SmartToolTab.POMODORO -> PomodoroStudyTimerPanel { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.FORMULA_VAULT -> FormulaShlokaVaultPanel { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.DUAL_CIRCULAR -> DualNoticeBuilderPanel { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.HOUSE_BOARD -> HouseChampionshipPanel()
                    SmartToolTab.GREETING_CARD -> GreetingCardMakerPanel(students)
                    SmartToolTab.SWACHH_AUDIT -> SwachhVidyalayaAuditPanel { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.SOS_CARD -> EmergencySosCardPanel(students)
                    SmartToolTab.DIVISIONS -> ClassDivisionBreakdownPanel(students)
                    SmartToolTab.SEAT_VACANCY -> SeatVacancyMatrixPanel(students)
                    SmartToolTab.STAFF_CL -> StaffLeaveBalancePanel(profiles, leaves)
                    SmartToolTab.EXAM_MILESTONES -> ExamMilestonesCountdownPanel(events)
                    SmartToolTab.HOMEWORK_LOAD -> HomeworkLoadDetectorPanel(homework)
                    SmartToolTab.VERIFY_HASH -> VerificationHashGeneratorPanel { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.CERT_DRAFTER -> OfficialCertificateDrafterPanel(students, feeRecords) { t, m -> viewModel.notifyUser(t, m) }
                    SmartToolTab.PARENT_REACH -> ParentReachPulsePanel(students)
                    SmartToolTab.MORNING_BRIEF -> MorningExecutiveBriefPanel(students, profiles, attendance, leaves, notices) { t, m -> viewModel.notifyUser(t, m) }
                }
            }
        }
    }
}
