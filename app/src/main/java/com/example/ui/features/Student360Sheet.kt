package com.example.ui.features

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalActiveFestival
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.utils.AcademicLogic
import com.example.utils.ExecutiveAnalyticsLogic
import com.example.utils.ExportManager
import com.example.utils.StudentRiskLevel
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * Acquisition-grade unified Student 360° Portfolio Modal Sheet.
 * Aggregates live attendance, exam marks, fee transactions, biometric gate punches,
 * NEP-2020 compliance IDs, and 1-tap guardian communication & PDF report sharing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Student360BottomSheet(
    student: StudentRecord,
    attendance: List<AttendanceRecord>,
    marksRows: List<MarksEntryRow>,
    feeRecords: List<FeeRecord>,
    feeAccounts: List<StudentFeeAccount>,
    feeStructures: List<ClassFeeStructure>,
    feeTransactions: List<FeeTransaction>,
    biometricPunches: List<BiometricPunchEvent>,
    activeSession: String,
    onDismiss: () -> Unit,
    onExportFeedback: (String, Boolean) -> Unit = { _, _ -> },
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current
    val context = LocalContext.current

    val riskProfile = remember(student, attendance, marksRows, feeRecords, feeAccounts, feeStructures, feeTransactions) {
        ExecutiveAnalyticsLogic.evaluateStudentRisk(
            student = student,
            attendance = attendance,
            marksRows = marksRows,
            feeRecords = feeRecords,
            feeAccounts = feeAccounts,
            feeStructures = feeStructures,
            feeTransactions = feeTransactions,
        )
    }
    val myAttendance = remember(student, attendance) {
        attendance.filter { it.studentId == student.id }.take(15)
    }
    val myMarks = remember(student, marksRows) {
        marksRows.filter { it.studentId == student.id }
    }
    val myTransactions = remember(student, feeTransactions) {
        feeTransactions.filter { it.studentId == student.id }
    }
    val myPunches = remember(student, biometricPunches) {
        biometricPunches.filter { it.holderId == student.id || it.holderName.equals(student.name, ignoreCase = true) }.take(8)
    }

    val feePaidAmount = remember(student, feeAccounts, myTransactions, feeRecords) {
        val acc = feeAccounts.firstOrNull { it.studentId == student.id }
        val txSum = myTransactions.sumOf { it.amountPaid }
        val recSum = feeRecords.filter {
            it.studentRollNo.equals(student.rollNo, ignoreCase = true) &&
                it.className.equals(student.className, ignoreCase = true)
        }.sumOf { it.paidAmount }
        maxOf(acc?.totalPaid ?: 0, txSum, recSum)
    }
    val feeTotalTarget = (feePaidAmount + riskProfile.feeDueAmount).coerceAtLeast(1)
    val feeClearedFraction = if (riskProfile.feeDueAmount <= 0) 1f else (feePaidAmount.toFloat() / feeTotalTarget.toFloat()).coerceIn(0f, 1f)

    // Dynamic Merit Badges computed strictly from live student metrics
    val meritBadges = remember(riskProfile, student) {
        buildList {
            if (riskProfile.attendancePct >= 92.0) add("92%+ Regularity" to BadgeTone.EMERALD)
            if ((riskProfile.examAvgPct ?: 0.0) >= 85.0) add("Academic Scholar" to BadgeTone.INDIGO)
            if (riskProfile.feeDueAmount == 0) add("Fee Cleared" to BadgeTone.EMERALD)
            if (student.penId.isNotBlank() && student.apaarId.isNotBlank()) add("NEP-2020 Ready" to BadgeTone.SAFFRON)
        }
    }

    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Academics", "Fees & Receipts", "Gate & Attend.", "NEP & Access")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.background,
        modifier = Modifier.fillMaxHeight(0.92f).testTag("student_360_sheet"),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Shimmering 360° Identity Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd)))
                        .shimmerSheen(maxAlpha = 0.09f, durationMillis = 3800),
                ) {
                    FestivalAmbientCanvas(festivalResult = activeFest, modifier = Modifier.matchParentSize())
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(ext.saffron),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!student.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = student.photoUrl,
                                        contentDescription = student.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    )
                                } else {
                                    val initials = student.name.split(" ").filter { it.isNotBlank() }.take(2)
                                        .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "S" }
                                    Text(initials, style = MaterialTheme.typography.titleLarge, color = ext.heroStart, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(student.name, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${student.className}-${student.section} · Roll ${student.rollNo} · Adm ${student.admissionNo}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                Text("House: ${student.house} · Blood: ${student.bloodGroup}", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold)
                            }
                            StatusBadge(
                                label = riskProfile.level.label,
                                tone = when (riskProfile.level) {
                                    StudentRiskLevel.CRITICAL -> BadgeTone.ROSE
                                    StudentRiskLevel.WATCH -> BadgeTone.SAFFRON
                                    StudentRiskLevel.HEALTHY -> BadgeTone.EMERALD
                                },
                            )
                        }

                        if (meritBadges.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                meritBadges.forEach { (badgeLabel, tone) ->
                                    StatusBadge(badgeLabel, tone)
                                }
                            }
                        }

                        if (riskProfile.reasons.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            ) {
                                Text(
                                    "Attention Flags: ${riskProfile.reasons.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.saffronGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3-Orbital Animated Telemetry Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AnimatedProgressRing(
                                progress = (riskProfile.attendancePct / 100.0).toFloat(),
                                label = "${riskProfile.attendancePct.roundToInt()}%",
                                color = if (riskProfile.attendancePct >= 75.0) ext.emerald else cs.error,
                                modifier = Modifier.size(62.dp),
                            )
                            Text("Attendance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AnimatedProgressRing(
                                progress = ((riskProfile.examAvgPct ?: 0.0) / 100.0).toFloat(),
                                label = riskProfile.examAvgPct?.let { "${it.roundToInt()}%" } ?: "—",
                                color = cs.primary,
                                modifier = Modifier.size(62.dp),
                            )
                            Text("Exam Avg", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AnimatedProgressRing(
                                progress = feeClearedFraction,
                                label = "${(feeClearedFraction * 100).roundToInt()}%",
                                color = ext.saffron,
                                modifier = Modifier.size(62.dp),
                            )
                            Text("Fee Cleared", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 1-Tap Guardian Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (student.mobile.isNotBlank()) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${student.mobile}")))
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Call Parent")
                    }
                    FilledTonalButton(
                        onClick = {
                            val digits = student.mobile.filter { it.isDigit() }
                            if (digits.length >= 10) {
                                val waNum = if (digits.length == 10) "91$digits" else digits
                                val msg = "Namaste ${student.guardianName}, update from ${SchoolConstants.SCHOOL_NAME} for ${student.name} (${student.className}-${student.section}): Attendance ${riskProfile.attendancePct}%, Fee status: ${riskProfile.feeStatus}" +
                                    if (riskProfile.feeDueAmount > 0) " (Due ${AcademicLogic.formatInr(riskProfile.feeDueAmount)})." else "."
                                val encoded = URLEncoder.encode(msg, "UTF-8")
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNum?text=$encoded")))
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp Update")
                    }
                    Button(
                        onClick = {
                            runCatching {
                                ExportManager.shareFile(
                                    context = context,
                                    fileName = "${student.name.replace(" ", "_")}_report_card.pdf",
                                    mimeType = "application/pdf",
                                ) { out ->
                                    ExportManager.writeReportCardPdf(
                                        output = out,
                                        student = student,
                                        marks = myMarks,
                                        examTerm = myMarks.firstOrNull()?.examTerm ?: "Session Summary",
                                        session = activeSession,
                                    )
                                }
                            }.onFailure {
                                onExportFeedback("PDF Share Failed", true)
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Report PDF")
                    }
                }
            }

            // Tab Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // Tab Detail Body
            item {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                    label = "student360TabContent",
                ) { tab ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (tab) {
                            0 -> {
                                if (myMarks.isEmpty()) {
                                    EmptyStateCard(
                                        icon = Icons.Default.WorkspacePremium,
                                        title = "No Marks Recorded Yet",
                                        subtitle = "Exam entries recorded for ${student.name} in Marks or Exam Engine appear here automatically.",
                                    )
                                } else {
                                    myMarks.forEach { m ->
                                        val sum = AcademicLogic.calculateMarksSummary(m.theoryMarks, m.practicalMarks, m.maxTheory, m.maxPractical)
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = cs.surface,
                                            border = BorderStroke(1.dp, ext.cardBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(m.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text("${m.examTerm} · Theory ${m.theoryMarks.toInt()} + Prac ${m.practicalMarks.toInt()}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                                }
                                                StatusBadge("${sum.percentage}% (${sum.grade})", if (sum.percentage >= 50) BadgeTone.EMERALD else BadgeTone.SAFFRON)
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text("Paid Total: ${AcademicLogic.formatInr(feePaidAmount)}", style = MaterialTheme.typography.titleSmall, color = ext.emerald, fontWeight = FontWeight.Bold)
                                            Text("Pending Balance: ${AcademicLogic.formatInr(riskProfile.feeDueAmount)}", style = MaterialTheme.typography.bodySmall, color = if (riskProfile.feeDueAmount > 0) cs.error else ext.mutedText)
                                        }
                                        StatusBadge(riskProfile.feeStatus, if (riskProfile.feeDueAmount == 0) BadgeTone.EMERALD else BadgeTone.SAFFRON)
                                    }
                                }
                                if (myTransactions.isEmpty()) {
                                    EmptyStateCard(
                                        icon = Icons.Default.ReceiptLong,
                                        title = "No Digital Receipts Yet",
                                        subtitle = "Receipts generated from Fee Ledger or Payment Gateway appear here.",
                                    )
                                } else {
                                    myTransactions.take(10).forEach { tx ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = cs.surface,
                                            border = BorderStroke(1.dp, ext.cardBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("#${tx.receiptNo} · ${tx.feeMonths}", style = MaterialTheme.typography.titleSmall)
                                                    Text("${tx.paymentDate} · ${tx.paymentMode}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                                }
                                                Text(AcademicLogic.formatInr(tx.amountPaid), style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle), color = ext.emerald)
                                            }
                                        }
                                    }
                                }
                            }
                            2 -> {
                                if (myPunches.isNotEmpty()) {
                                    Text("RECENT BIOMETRIC GATE PUNCHES", style = MaterialTheme.typography.labelSmall, color = ext.mutedText, fontWeight = FontWeight.Bold)
                                    myPunches.forEach { p ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = cs.surface,
                                            border = BorderStroke(1.dp, ext.cardBorder),
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Column {
                                                    Text("${p.direction} · ${p.deviceCode}", style = MaterialTheme.typography.titleSmall)
                                                    Text("${p.punchedAt} · ${p.credentialUsed}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                                }
                                                StatusBadge(p.attendanceStatus, BadgeTone.INDIGO)
                                            }
                                        }
                                    }
                                }
                                Text("RECENT ATTENDANCE LOGS", style = MaterialTheme.typography.labelSmall, color = ext.mutedText, fontWeight = FontWeight.Bold)
                                if (myAttendance.isEmpty()) {
                                    EmptyStateCard(
                                        icon = Icons.Default.FactCheck,
                                        title = "No Daily Attendance Entries",
                                        subtitle = "Daily register entries for ${student.name} will populate here.",
                                    )
                                } else {
                                    myAttendance.forEach { a ->
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = cs.surface,
                                            border = BorderStroke(1.dp, ext.cardBorder),
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(a.attendanceDate, style = MaterialTheme.typography.bodyMedium.merge(MonoDataStyle))
                                                StatusBadge(
                                                    a.status,
                                                    when (a.status) {
                                                        "Present" -> BadgeTone.EMERALD
                                                        "Late" -> BadgeTone.SAFFRON
                                                        else -> BadgeTone.ROSE
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            3 -> {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("NEP-2020 Statutory & Guardian Identity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Father / Mother: ${student.fatherName.ifBlank { student.guardianName }}", style = MaterialTheme.typography.bodySmall)
                                        Text("PEN ID (UDISE+): ${student.penId.ifBlank { "Pending Assignment" }}", style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle))
                                        Text("APAAR ID (One Nation One ID): ${student.apaarId.ifBlank { "Pending Assignment" }}", style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle))
                                        Text("Address: ${student.address.ifBlank { "Not specified" }}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                        if (student.email.isNotBlank()) {
                                            HorizontalDivider(color = ext.cardBorder)
                                            Text("Parent Portal Login: ${student.email}", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                                            if (student.generatedPassword.isNotBlank()) {
                                                Text("Initial Password: ${student.generatedPassword}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
