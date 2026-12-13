package com.example.ui.features

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.AcademicLogic
import com.example.utils.ExecutiveAnalyticsLogic
import com.example.utils.ExportManager
import com.example.utils.StudentRiskLevel
import com.example.utils.StudentRiskProfile
import java.net.URLEncoder

@Composable
fun ExecutiveAnalyticsScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current
    val context = LocalContext.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val marksRows by viewModel.marksRows.collectAsStateWithLifecycle()
    val feeRecords by viewModel.feeRecords.collectAsStateWithLifecycle()
    val feeAccounts by viewModel.feeAccounts.collectAsStateWithLifecycle()
    val feeStructures by viewModel.feeStructures.collectAsStateWithLifecycle()
    val feeTransactions by viewModel.feeTransactions.collectAsStateWithLifecycle()
    val syllabusTopics by viewModel.syllabusTopics.collectAsStateWithLifecycle()
    val inquiries by viewModel.inquiries.collectAsStateWithLifecycle()
    val biometricPunches by viewModel.biometricPunches.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()

    val scopedStudents = remember(students, profile) {
        if (profile.role == UserRole.TEACHER && !profile.assignedClass.isNullOrBlank()) {
            students.filter { it.className == profile.assignedClass }
        } else students
    }

    val summary = remember(
        scopedStudents,
        attendance,
        marksRows,
        feeRecords,
        feeAccounts,
        feeStructures,
        feeTransactions,
        syllabusTopics,
        inquiries,
    ) {
        ExecutiveAnalyticsLogic.buildInstitutionalSummary(
            students = scopedStudents,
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

    var activeSection by remember { mutableIntStateOf(0) }
    val sections = listOf("Overview", "Risk Radar", "Class Matrix", "NEP & Houses")
    var riskFilter by remember { mutableStateOf("Flagged") }
    var inspectingStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val donutColors = listOf(cs.primary, ext.saffron, ext.emerald, CyanAccent, RoseError)
    val donutSlices = remember(summary.paymentMix, cs.primary, ext.saffron, ext.emerald) {
        summary.paymentMix.mapIndexed { idx, slice ->
            DonutSliceUi(
                label = slice.label,
                valueText = "${slice.sharePct}% (${AcademicLogic.formatInr(slice.amount)})",
                fraction = (slice.sharePct / 100.0).toFloat(),
                color = donutColors[idx % donutColors.size],
            )
        }
    }

    val filteredRisks = remember(summary.riskProfiles, riskFilter) {
        when (riskFilter) {
            "Critical" -> summary.riskProfiles.filter { it.level == StudentRiskLevel.CRITICAL }
            "Watch" -> summary.riskProfiles.filter { it.level == StudentRiskLevel.WATCH }
            "Healthy" -> summary.riskProfiles.filter { it.level == StudentRiskLevel.HEALTHY }
            else -> summary.riskProfiles.filter { it.level != StudentRiskLevel.HEALTHY }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("executive_analytics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Hero Health Gauge Card + 1-Tap Boardroom PDF Share
        item {
            BouncyEntrance {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd)))
                        .shimmerSheen(maxAlpha = 0.1f, durationMillis = 4000),
                ) {
                    FestivalAmbientCanvas(festivalResult = activeFest, modifier = Modifier.matchParentSize())
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            AnimatedProgressRing(
                                progress = summary.compositeScore / 100f,
                                label = "${summary.compositeScore}",
                                color = ext.saffronGold,
                                modifier = Modifier.size(76.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusBadge("Executive Institutional BI", BadgeTone.SAFFRON)
                                Text(
                                    if (profile.role == UserRole.TEACHER && !profile.assignedClass.isNullOrBlank()) {
                                        "${profile.assignedClass} Command Score"
                                    } else {
                                        "Campus Health Score"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    "Live telemetry · Att ${summary.attendanceScorePct}% · Pass ${summary.examPassRatePct}% · Fee ${summary.feeCollectionPct}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    runCatching {
                                        ExportManager.shareFile(
                                            context = context,
                                            fileName = "saraswati_executive_brief.pdf",
                                            mimeType = "application/pdf",
                                        ) { out ->
                                            ExportManager.writeExecutiveBriefPdf(
                                                output = out,
                                                summary = summary,
                                                session = activeSession,
                                            )
                                        }
                                    }.onFailure {
                                        viewModel.notifyUser("PDF Export Failed", it.message ?: "", isError = true)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("exec_export_brief_pdf"),
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Boardroom Brief PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 2. Section Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sections.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeSection == idx,
                        onClick = { activeSection = idx },
                        label = {
                            if (idx == 1 && (summary.criticalRiskCount + summary.watchRiskCount) > 0) {
                                Text("$label (${summary.criticalRiskCount + summary.watchRiskCount})")
                            } else {
                                Text(label)
                            }
                        },
                        modifier = Modifier.testTag("exec_tab_${label.lowercase().replace(" ", "_")}"),
                    )
                }
            }
        }

        when (activeSection) {
            0 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard(
                                title = "Fees Collected",
                                value = AcademicLogic.formatInr(summary.totalCollectedFee),
                                subtitle = "${summary.feeCollectionPct}% collection rate",
                                icon = Icons.Default.Payments,
                                accentColor = ext.emerald,
                                modifier = Modifier.weight(1f),
                            )
                            KpiCard(
                                title = "Pending Dues",
                                value = AcademicLogic.formatInr(summary.totalPendingDue),
                                subtitle = "Receivable balance",
                                icon = Icons.Default.AccountBalanceWallet,
                                accentColor = ext.saffron,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiCard(
                                title = "Risk Alerts",
                                value = "${summary.criticalRiskCount + summary.watchRiskCount}",
                                subtitle = "${summary.criticalRiskCount} critical · ${summary.watchRiskCount} watch",
                                icon = Icons.Default.WarningAmber,
                                accentColor = if (summary.criticalRiskCount > 0) RoseError else ext.emerald,
                                modifier = Modifier.weight(1f),
                                onClick = { activeSection = 1 },
                            )
                            KpiCard(
                                title = "NEP-2020 Ready",
                                value = "${summary.nepReadiness.readinessPct}%",
                                subtitle = "${summary.nepReadiness.apaarReadyCount}/${summary.nepReadiness.totalStudents} APAAR",
                                icon = Icons.Default.VerifiedUser,
                                accentColor = cs.primary,
                                modifier = Modifier.weight(1f),
                                onClick = { activeSection = 3 },
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader("Collection Payment Mix", "Cash vs UPI / Gateway channel split")
                            AnimatedDonutChart(
                                centerTitle = "Total",
                                centerValue = AcademicLogic.formatInr(summary.paymentMix.sumOf { it.amount }),
                                slices = donutSlices,
                            )
                        }
                    }
                }

                item {
                    AdmissionsFunnelCard(funnel = summary.admissionsFunnel)
                }
            }

            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("Flagged", "Critical", "Watch", "Healthy").forEach { f ->
                            FilterChip(
                                selected = riskFilter == f,
                                onClick = { riskFilter = f },
                                label = { Text(f) },
                            )
                        }
                    }
                }

                if (filteredRisks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.CheckCircle,
                            title = if (riskFilter == "Healthy") "No Healthy Students Found" else "Zero $riskFilter Alerts",
                            subtitle = "All scoped students are currently meeting attendance, exam, and fee thresholds.",
                        )
                    }
                } else {
                    items(filteredRisks, key = { it.student.id }) { rp ->
                        StudentRiskRadarCard(
                            profile = rp,
                            onInspect = { inspectingStudent = rp.student },
                            onCall = {
                                if (rp.student.mobile.isNotBlank()) {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${rp.student.mobile}")))
                                }
                            },
                            onWhatsApp = {
                                val digits = rp.student.mobile.filter { it.isDigit() }
                                if (digits.length >= 10) {
                                    val waNum = if (digits.length == 10) "91$digits" else digits
                                    val msg = "Namaste ${rp.student.guardianName}, priority academic/attendance check-in from ${SchoolConstants.SCHOOL_NAME} for ${rp.student.name} (${rp.student.className}-${rp.student.section}): ${rp.reasons.joinToString("; ")}. Please connect with the class teacher."
                                    val encoded = URLEncoder.encode(msg, "UTF-8")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNum?text=$encoded")))
                                }
                            },
                        )
                    }
                }
            }

            2 -> {
                if (summary.classMetrics.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.BarChart,
                            title = "No Class Data Yet",
                            subtitle = "Enroll students in classes to view live class-wise attendance, exam, and fee comparison.",
                        )
                    }
                } else {
                    items(summary.classMetrics, key = { it.className }) { m ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = cs.surface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${m.className} (${m.studentCount} students)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusBadge(
                                        label = m.avgExamPct?.let { "Exam $it%" } ?: "No Marks",
                                        tone = BadgeTone.INDIGO,
                                    )
                                }
                                MetricProgressBar("Attendance", m.avgAttendancePct.toFloat(), ext.emerald)
                                MetricProgressBar("Fee Collection (${AcademicLogic.formatInr(m.totalPaidFee)})", m.collectionRatePct.toFloat(), ext.saffron)
                                MetricProgressBar("Syllabus Completed", m.syllabusCompletionPct.toFloat(), cs.primary)
                            }
                        }
                    }
                }
            }

            3 -> {
                item {
                    NepReadinessCard(nep = summary.nepReadiness)
                }
                item {
                    HouseStandingPodiumCard(standings = summary.houseStandings)
                }
            }
        }
    }

    inspectingStudent?.let { stu ->
        Student360BottomSheet(
            student = stu,
            attendance = attendance,
            marksRows = marksRows,
            feeRecords = feeRecords,
            feeAccounts = feeAccounts,
            feeStructures = feeStructures,
            feeTransactions = feeTransactions,
            biometricPunches = biometricPunches,
            activeSession = activeSession,
            onDismiss = { inspectingStudent = null },
            onExportFeedback = { title, err -> viewModel.notifyUser(title, isError = err) },
        )
    }
}

@Composable
private fun StudentRiskRadarCard(
    profile: StudentRiskProfile,
    onInspect: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberSpringPressScale(interactionSource, pressedScale = 0.97f)
    val badgeTone = when (profile.level) {
        StudentRiskLevel.CRITICAL -> BadgeTone.ROSE
        StudentRiskLevel.WATCH -> BadgeTone.SAFFRON
        StudentRiskLevel.HEALTHY -> BadgeTone.EMERALD
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MaterialTheme.shapes.large)
            .clickable(interactionSource = interactionSource, indication = LocalIndication.current, onClick = onInspect),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${profile.student.name} · ${profile.student.className}-${profile.student.section}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Guardian: ${profile.student.guardianName} · Tap card for Student 360°", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                StatusBadge("${profile.level.label} (${profile.riskScore})", badgeTone)
            }
            if (profile.reasons.isNotEmpty()) {
                Text(
                    profile.reasons.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (profile.level == StudentRiskLevel.CRITICAL) cs.error else ext.saffron,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCall, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Call")
                }
                OutlinedButton(onClick = onWhatsApp, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp Alert")
                }
                FilledTonalButton(onClick = onInspect, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text("360° View")
                }
            }
        }
    }
}

@Composable
private fun AdmissionsFunnelCard(funnel: com.example.utils.AdmissionsFunnelMetrics) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val total = funnel.totalInquiries.coerceAtLeast(1)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Admissions Conversion Funnel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${funnel.totalInquiries} inquiries · ${funnel.conversionRatePct}% converted", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                StatusBadge("${funnel.enrolledCount} Enrolled", BadgeTone.EMERALD)
            }
            MetricProgressBar("New Inquiries (${funnel.newCount})", (funnel.newCount * 100f) / total, cs.primary)
            MetricProgressBar("Contacted (${funnel.contactedCount})", (funnel.contactedCount * 100f) / total, CyanAccent)
            MetricProgressBar("Campus Visited (${funnel.visitedCount})", (funnel.visitedCount * 100f) / total, ext.saffron)
            MetricProgressBar("Enrolled / Admitted (${funnel.enrolledCount})", (funnel.enrolledCount * 100f) / total, ext.emerald)
        }
    }
}

@Composable
private fun NepReadinessCard(nep: com.example.utils.NepReadinessMetrics) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val total = nep.totalStudents.coerceAtLeast(1)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("NEP-2020 & UDISE+ Compliance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Statutory student identity coverage", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                StatusBadge("${nep.readinessPct}%", BadgeTone.INDIGO)
            }
            MetricProgressBar("UDISE+ PEN Assigned (${nep.penReadyCount}/${nep.totalStudents})", (nep.penReadyCount * 100f) / total, cs.primary)
            MetricProgressBar("APAAR ID Linked (${nep.apaarReadyCount}/${nep.totalStudents})", (nep.apaarReadyCount * 100f) / total, ext.emerald)
            MetricProgressBar("Parent Portal Active (${nep.portalReadyCount}/${nep.totalStudents})", (nep.portalReadyCount * 100f) / total, ext.saffron)
        }
    }
}

@Composable
private fun MetricProgressBar(
    label: String,
    pct: Float,
    color: Color,
) {
    val cs = MaterialTheme.colorScheme
    val clamped = pct.coerceIn(0f, 100f)
    val animated by animateFloatAsState(
        targetValue = (clamped / 100f).coerceIn(0.02f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "metricBar_$label",
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${clamped.toInt()}%", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = color, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(cs.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (clamped == 0f) 0f else animated)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.72f)))),
            )
        }
    }
}
