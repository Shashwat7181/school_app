package com.example.ui.features

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.BroadcastCategory
import com.example.utils.CampusSafetyCheckItem
import com.example.utils.SmartCampusToolsEngine
import kotlin.math.roundToInt

internal fun sharePlainText(context: Context, subject: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}

@Composable
fun BilingualBroadcastToolPanel(
    students: List<StudentRecord>,
    onNotify: (String, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedCat by remember { mutableStateOf(BroadcastCategory.FEE_REMINDER) }
    var customHeadline by remember { mutableStateOf("") }
    val draft = remember(selectedCat, students, customHeadline) {
        SmartCampusToolsEngine.buildBilingualBroadcast(selectedCat, students, customHeadline)
    }

    GlassmorphicCard(accentColor = ext.emerald, enableShimmer = true) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("WhatsApp / SMS Parent Broadcast", "Instant bilingual Hindi + English outreach")
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BroadcastCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(cat.label) },
                    )
                }
            }
            if (selectedCat == BroadcastCategory.GENERAL_CIRCULAR) {
                OutlinedTextField(
                    value = customHeadline,
                    onValueChange = { customHeadline = it },
                    label = { Text("Custom Notice Headline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(draft.title, BadgeTone.EMERALD)
                    Text(draft.englishText, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(color = ext.cardBorder)
                    Text(draft.hindiText, style = MaterialTheme.typography.bodySmall, color = cs.primary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(draft.combinedShareText))
                        onNotify("Copied", "Bilingual broadcast copied to clipboard.")
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                Button(
                    onClick = { sharePlainText(context, draft.title, draft.combinedShareText) },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share / WhatsApp")
                }
            }
        }
    }
}

@Composable
fun PtmSlotSchedulerToolPanel(students: List<StudentRecord>) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val classes = remember(students) { listOf("All") + students.map { it.className }.distinct().sorted() }
    var selectedClass by remember { mutableStateOf("All") }
    var slotDuration by remember { mutableIntStateOf(10) }

    val targetStudents = remember(students, selectedClass) {
        if (selectedClass == "All") students.take(15) else students.filter { it.className == selectedClass }
    }
    val slots = remember(targetStudents, slotDuration) {
        SmartCampusToolsEngine.generatePtmSchedule(targetStudents, startHour = 9, startMinute = 0, slotDurationMin = slotDuration)
    }

    GlassmorphicCard(accentColor = cs.primary) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Smart PTM Slot Scheduler", "Zero-overlap parent meeting roster with tea breaks")
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                classes.forEach { cls ->
                    FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Slot Length:", style = MaterialTheme.typography.labelMedium, color = ext.mutedText)
                listOf(8, 10, 15).forEach { mins ->
                    FilterChip(selected = slotDuration == mins, onClick = { slotDuration = mins }, label = { Text("${mins}m") })
                }
                Spacer(Modifier.weight(1f))
                if (slots.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            val txt = slots.joinToString("\n") {
                                "${it.timeWindow} | Roll ${it.rollNo} ${it.studentName} (${it.parentName}) — ${it.focusTopic}"
                            }
                            sharePlainText(context, "PTM Schedule ($selectedClass)", txt)
                        },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }
            if (slots.isEmpty()) {
                Text("Enroll students to generate conflict-free PTM slots.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.take(8).forEach { slot ->
                        Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = cs.primaryContainer) {
                                    Text(
                                        slot.timeWindow,
                                        style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                                        color = cs.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${slot.studentName} (Roll ${slot.rollNo})", style = MaterialTheme.typography.titleSmall)
                                    Text("${slot.parentName} · ${slot.focusTopic}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WhatIfMarksSimulatorPanel(marksRows: List<MarksEntryRow>) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var bonusMarks by remember { mutableFloatStateOf(8f) }
    val sim = remember(marksRows, bonusMarks) {
        SmartCampusToolsEngine.simulateWhatIfMarks(marksRows, bonusMarks.toDouble())
    }

    GlassmorphicCard(accentColor = ext.saffron, enableShimmer = true) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Board Exam 'What-If' Simulator", "Slide target bonus marks per subject to project CGPA & Grade")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("CURRENT", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        Text("${sim.baselinePct}%", style = MaterialTheme.typography.headlineSmall.merge(MonoDataStyle))
                        Text("Grade ${sim.baselineGrade} · CGPA ${sim.baselineCgpa}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp), color = cs.primaryContainer.copy(alpha = 0.55f), border = BorderStroke(1.dp, cs.primary)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("PROJECTED (+${sim.deltaPct}%)", style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
                        Text("${sim.simulatedPct}%", style = MaterialTheme.typography.headlineSmall.merge(MonoDataStyle), color = cs.primary)
                        Text("Grade ${sim.simulatedGrade} · CGPA ${sim.simulatedCgpa}", style = MaterialTheme.typography.bodySmall, color = cs.onPrimaryContainer)
                    }
                }
            }
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Improvement Target per Subject", style = MaterialTheme.typography.labelMedium)
                    Text("+${bonusMarks.roundToInt()} Marks", style = MaterialTheme.typography.labelLarge.merge(MonoDataStyle), color = ext.saffron)
                }
                Slider(
                    value = bonusMarks,
                    onValueChange = { bonusMarks = it },
                    valueRange = -10f..25f,
                    steps = 34,
                )
            }
        }
    }
}

@Composable
fun ScholarshipScannerPanel(
    students: List<StudentRecord>,
    marksRows: List<MarksEntryRow>,
    feeAccounts: List<StudentFeeAccount>,
) {
    val ext = LocalSaraswatiColors.current
    var cutoff by remember { mutableFloatStateOf(85f) }
    val candidates = remember(students, marksRows, feeAccounts, cutoff) {
        SmartCampusToolsEngine.scanScholarshipEligibility(students, marksRows, feeAccounts, cutoff.toDouble())
    }

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Scholarship & Fee Waiver Scanner", "${candidates.size} eligible students detected live")
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Merit Cutoff Threshold", style = MaterialTheme.typography.labelMedium)
                    Text("${cutoff.roundToInt()}%", style = MaterialTheme.typography.labelLarge.merge(MonoDataStyle), color = ext.emerald)
                }
                Slider(value = cutoff, onValueChange = { cutoff = it }, valueRange = 75f..95f, steps = 19)
            }
            if (candidates.isEmpty()) {
                Text("No students currently meet the ${cutoff.roundToInt()}% merit/need criteria.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.take(8).forEach { c ->
                        Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${c.student.name} (${c.student.className}-${c.student.section})", style = MaterialTheme.typography.titleSmall)
                                    Text(c.tierTitle, style = MaterialTheme.typography.labelMedium, color = ext.emerald, fontWeight = FontWeight.Bold)
                                    Text(c.reason, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    StatusBadge("${c.waiverPct}% Waiver", BadgeTone.EMERALD)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Save ₹${c.estimatedAnnualReliefInr}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = ext.mutedText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToppersAndMeritPanel(
    students: List<StudentRecord>,
    marksRows: List<MarksEntryRow>,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val toppers = remember(students, marksRows) {
        SmartCampusToolsEngine.computeClassToppers(students, marksRows)
    }

    GlassmorphicCard(accentColor = ext.saffron, enableShimmer = true) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("School Toppers & Merit Certificates", "Auto-ranked with 1-tap award slip sharing")
            if (toppers.isEmpty()) {
                Text("Record exam marks or student percentages to populate the live Toppers Podium.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    toppers.forEach { t ->
                        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(if (t.rank == 1) ext.saffron else cs.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("#${t.rank}", fontWeight = FontWeight.ExtraBold, color = if (t.rank == 1) ext.heroStart else cs.primary)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${t.studentName} · ${t.className}", style = MaterialTheme.typography.titleSmall)
                                    Text("${t.medalLabel} · ${t.percentage}% (Grade ${t.grade})", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                }
                                FilledTonalIconButton(
                                    onClick = { sharePlainText(context, "Merit Certificate — ${t.studentName}", t.certificateShareText) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Default.WorkspacePremium, contentDescription = "Share certificate", tint = ext.saffron)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SanskarQuizPanel() {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val bank = SmartCampusToolsEngine.DAILY_QUIZ_BANK
    var qIndex by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    val q = bank[qIndex % bank.size]

    GlassmorphicCard(accentColor = cs.primary) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Daily Sanskar & STEM Quiz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${q.category} · Q${(qIndex % bank.size) + 1}/${bank.size}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                StatusBadge("Score $score · Streak ${streak}x", BadgeTone.SAFFRON)
            }
            Text(q.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            q.options.forEachIndexed { idx, opt ->
                val chosen = selectedOpt == idx
                val isCorrect = idx == q.correctIndex
                val bg by animateColorAsState(
                    targetValue = when {
                        selectedOpt == null -> ext.subtleSurface
                        isCorrect -> ext.emeraldContainer
                        chosen && !isCorrect -> cs.errorContainer
                        else -> ext.subtleSurface
                    },
                    label = "quizOptBg",
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(1.dp, if (selectedOpt != null && isCorrect) ext.emerald else ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = selectedOpt == null) {
                        selectedOpt = idx
                        if (idx == q.correctIndex) {
                            streak += 1
                            score += 10 * streak
                        } else {
                            streak = 0
                        }
                    },
                ) {
                    Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }
            if (selectedOpt != null) {
                Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = cs.primary)
                Button(
                    onClick = {
                        selectedOpt = null
                        qIndex += 1
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Next Question")
                }
            }
        }
    }
}

@Composable
fun RemedialBoosterPanel(
    syllabusTopics: List<SyllabusTopicRecord>,
    marksRows: List<MarksEntryRow>,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val tasks = remember(syllabusTopics, marksRows) {
        SmartCampusToolsEngine.buildRemedialStudyPlan(syllabusTopics, marksRows)
    }

    GlassmorphicCard(accentColor = RoseError) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Exam Remedial & Revision Planner", "Prioritized sprint plan from pending syllabus & weakest marks")
            if (tasks.isEmpty()) {
                Text("All syllabus chapters are completed! Keep practicing daily revision flashcards.", style = MaterialTheme.typography.bodySmall, color = ext.emerald)
            } else {
                tasks.take(6).forEach { task ->
                    Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(
                                        task.priority,
                                        if (task.priority == "High Priority") BadgeTone.ROSE else if (task.priority == "Medium") BadgeTone.SAFFRON else BadgeTone.EMERALD,
                                    )
                                    Text(task.subject, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                                Text(task.chapterTitle, style = MaterialTheme.typography.titleSmall)
                                Text(task.actionNote, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            Text("${task.recommendedMinutes}m", style = MaterialTheme.typography.labelLarge.merge(MonoDataStyle), color = cs.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DigitalGatePassPanel(
    students: List<StudentRecord>,
    issuerName: String,
    onNotify: (String, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    var selectedStudent by remember(students) { mutableStateOf(students.firstOrNull()) }
    var reasonType by remember { mutableStateOf("Early Parent Pickup") }
    var guardianPickup by remember { mutableStateOf("") }
    var validUntil by remember { mutableStateOf("Today 01:30 PM") }

    GlassmorphicCard(accentColor = CyanAccent) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("Digital Hall & Gate Pass Slip", "Issue instant verified exit or sick-bay pass")
            if (students.isEmpty()) {
                Text("No students loaded yet.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.take(10).forEach { s ->
                        FilterChip(
                            selected = selectedStudent?.id == s.id,
                            onClick = { selectedStudent = s },
                            label = { Text("${s.name} (${s.className})") },
                        )
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Early Parent Pickup", "Medical / Sick Bay", "Sports / Olympiad Duty").forEach { r ->
                        FilterChip(selected = reasonType == r, onClick = { reasonType = r }, label = { Text(r) })
                    }
                }
                OutlinedTextField(
                    value = guardianPickup,
                    onValueChange = { guardianPickup = it },
                    label = { Text("Guardian / Escort Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                selectedStudent?.let { stu ->
                    val pass = remember(stu, reasonType, guardianPickup, validUntil, issuerName) {
                        SmartCampusToolsEngine.generateGatePass(stu, reasonType, guardianPickup, validUntil, issuerName)
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = cs.primaryContainer.copy(alpha = 0.45f), border = BorderStroke(1.dp, cs.primary)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(pass.passCode, style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle), color = cs.primary)
                                StatusBadge(pass.classSection, BadgeTone.INDIGO)
                            }
                            Text("${pass.studentName} · ${pass.reasonType}", style = MaterialTheme.typography.titleSmall)
                            Text("Pickup: ${pass.guardianPickup} · Until ${pass.validUntil}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                    Button(
                        onClick = {
                            onNotify("Gate Pass Issued", "${pass.passCode} ready for ${pass.studentName}")
                            sharePlainText(context, "Gate Pass ${pass.passCode}", pass.shareSlipText)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Issue & Share Gate Pass")
                    }
                }
            }
        }
    }
}

@Composable
fun CampusSafetyChecklistPanel(onNotify: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    var items by remember { mutableStateOf(SmartCampusToolsEngine.DEFAULT_SAFETY_CHECKS) }
    val score = remember(items) { SmartCampusToolsEngine.computeSafetyComplianceScore(items) }
    val animFrac by animateFloatAsState(
        targetValue = score / 100f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "safetyScoreBar",
    )

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CBSE Campus Safety Compliance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Daily Transport, RO Water, CCTV & Fire Safety Checklist", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                AnimatedProgressRing(progress = animFrac, label = "$score%", color = ext.emerald, modifier = Modifier.size(56.dp))
            }
            items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, if (item.checked) ext.emerald.copy(alpha = 0.45f) else ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                        items = items.map { if (it.id == item.id) it.copy(checked = !it.checked) else it }
                    },
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Checkbox(
                            checked = item.checked,
                            onCheckedChange = { checked ->
                                items = items.map { if (it.id == item.id) it.copy(checked = checked) else it }
                            },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.area, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(item.requirement, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val summary = "CBSE SAFE CAMPUS COMPLIANCE: $score%\n" + items.joinToString("\n") {
                        "[${if (it.checked) "PASS" else "PENDING"}] ${it.area}: ${it.requirement}"
                    }
                    onNotify("Safety Log Ready", "Readiness Score: $score%")
                    sharePlainText(context, "Campus Safety Audit ($score%)", summary)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Export Safety Compliance Report")
            }
        }
    }
}
