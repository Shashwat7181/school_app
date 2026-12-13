package com.example.ui.features

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// 11. 75% Attendance Recovery Calculator
@Composable
fun AttendanceRecoveryPanel() {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var attended by remember { mutableIntStateOf(62) }
    var total by remember { mutableIntStateOf(90) }
    var targetPct by remember { mutableDoubleStateOf(75.0) }
    val res = remember(attended, total, targetPct) {
        CampusPowerToolsEngine.computeAttendanceRecovery(attended, total, targetPct)
    }

    GlassmorphicCard(accentColor = if (res.isEligibleNow) ext.emerald else ext.saffron, enableShimmer = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("75% Board Attendance Recovery", "Calculate consecutive days needed or safe absence buffer")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(75.0, 80.0, 85.0).forEach { pct ->
                    FilterChip(selected = targetPct == pct, onClick = { targetPct = pct }, label = { Text("Target ${pct.toInt()}%") })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StepperBox("Attended", attended, onDec = { if (attended > 0) attended-- }, onInc = { if (attended < total) attended++ }, Modifier.weight(1f))
                StepperBox("Total Days", total, onDec = { if (total > 1) { total--; if (attended > total) attended = total } }, onInc = { total++ }, Modifier.weight(1f))
            }
            Surface(shape = RoundedCornerShape(14.dp), color = if (res.isEligibleNow) ext.emeraldContainer else cs.errorContainer.copy(alpha = 0.45f)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Current: ${res.currentPct}%", style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle), fontWeight = FontWeight.ExtraBold)
                        StatusBadge(
                            if (res.isEligibleNow) "Safe (${res.maxMissableFutureDays} buffer)" else "+${res.consecutiveDaysNeeded} days needed",
                            if (res.isEligibleNow) BadgeTone.EMERALD else BadgeTone.ROSE,
                        )
                    }
                    Text(res.guidanceText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun StepperBox(label: String, value: Int, onDec: () -> Unit, onInc: () -> Unit, modifier: Modifier = Modifier) {
    val ext = LocalSaraswatiColors.current
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onDec, modifier = Modifier.size(36.dp)) { Icon(Icons.Default.Remove, "Decrease") }
                Text("$value", style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle), fontWeight = FontWeight.Bold)
                IconButton(onClick = onInc, modifier = Modifier.size(36.dp)) { Icon(Icons.Default.Add, "Increase") }
            }
        }
    }
}

// 12. NEP 2020 360 Holistic Progress Index
@Composable
fun NepHolisticIndexPanel(students: List<StudentRecord>, marksRows: List<MarksEntryRow>) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    var selected by remember(students) { mutableStateOf(students.firstOrNull()) }
    var coScore by remember { mutableFloatStateOf(86f) }

    GlassmorphicCard(accentColor = cs.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("NEP 2020 360° Holistic Card", "Blended Academic (60%) + Attendance (25%) + Sanskar & Labs (15%)")
            if (students.isEmpty()) {
                Text("Add students to generate 360° NEP Holistic Reports.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.take(10).forEach { s ->
                        FilterChip(selected = selected?.id == s.id, onClick = { selected = s }, label = { Text("${s.name} (${s.className})") })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Co-Scholastic, Yoga & Sanskar", style = MaterialTheme.typography.labelMedium)
                    Text("${coScore.roundToInt()}%", style = MaterialTheme.typography.labelLarge.merge(MonoDataStyle), color = cs.primary)
                }
                Slider(value = coScore, onValueChange = { coScore = it }, valueRange = 50f..100f)
                selected?.let { stu ->
                    val rpt = remember(stu, marksRows, coScore) {
                        CampusPowerToolsEngine.computeNepHolisticIndex(stu, marksRows, coScore.roundToInt())
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = cs.primaryContainer.copy(alpha = 0.45f), border = BorderStroke(1.dp, cs.primary)) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(rpt.stageName, style = MaterialTheme.typography.labelMedium, color = cs.primary)
                                StatusBadge("${rpt.compositeScore}%", BadgeTone.INDIGO)
                            }
                            Text(rpt.hpcGrade, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Acad: ${rpt.academicScore}% · Attend: ${rpt.attendanceScore}% · Sanskar: ${rpt.coScholasticScore}%", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                    Button(onClick = { sharePlainText(context, "NEP 360 HPC - ${rpt.studentName}", rpt.shareSummary) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share 360° Holistic Report")
                    }
                }
            }
        }
    }
}

// 13. Class 10 -> 11 Stream & Career Matcher
@Composable
fun StreamMatcherPanel() {
    val ext = LocalSaraswatiColors.current
    var math by remember { mutableFloatStateOf(82f) }
    var sci by remember { mutableFloatStateOf(78f) }
    var soc by remember { mutableFloatStateOf(74f) }
    var lang by remember { mutableFloatStateOf(80f) }
    val options = remember(math, sci, soc, lang) {
        CampusPowerToolsEngine.recommendClass11Streams(math.toDouble(), sci.toDouble(), soc.toDouble(), lang.toDouble())
    }

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Class 10 -> 11 Stream Matcher", "Recommend CBSE Senior Secondary stream from aptitude %")
            ScoreMiniSlider("Mathematics", math) { math = it }
            ScoreMiniSlider("Science", sci) { sci = it }
            ScoreMiniSlider("Social Studies", soc) { soc = it }
            ScoreMiniSlider("Hindi / English", lang) { lang = it }
            options.forEachIndexed { idx, opt ->
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, if (idx == 0) ext.emerald else ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(opt.streamName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(opt.subjectsCombo, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            Text("Careers: ${opt.careerHint}", style = MaterialTheme.typography.labelSmall, color = ext.emerald)
                        }
                        StatusBadge("${opt.matchPct}% Fit", if (idx == 0) BadgeTone.EMERALD else BadgeTone.INDIGO)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreMiniSlider(label: String, value: Float, onValue: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("${value.roundToInt()}%", style = MaterialTheme.typography.labelMedium.merge(MonoDataStyle))
        }
        Slider(value = value, onValueChange = onValue, valueRange = 30f..100f)
    }
}

// 14. CBSE 80+20 Practical & Internal Tracker
@Composable
fun Cbse80Plus20Panel() {
    val ext = LocalSaraswatiColors.current
    var subject by remember { mutableStateOf("Mathematics") }
    var theory by remember { mutableFloatStateOf(58f) }
    var internal by remember { mutableFloatStateOf(18f) }
    val status = remember(subject, theory, internal) {
        CampusPowerToolsEngine.evaluateCbse80Plus20(subject, theory.toDouble(), internal.toDouble())
    }

    GlassmorphicCard(accentColor = ext.saffron) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("CBSE 80 + 20 Exam Evaluator", "Verify 33% theory & internal pass rule instantly")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Mathematics", "Science", "Social Science", "English", "Hindi").forEach { sub ->
                    FilterChip(selected = subject == sub, onClick = { subject = sub }, label = { Text(sub) })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Theory (Out of 80)", style = MaterialTheme.typography.labelMedium)
                Text("${theory.roundToInt()} / 80", style = MaterialTheme.typography.labelLarge.merge(MonoDataStyle))
            }
            Slider(value = theory, onValueChange = { theory = it }, valueRange = 0f..80f)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Internal / Practical (Out of 20)", style = MaterialTheme.typography.labelMedium)
                Text("${internal.roundToInt()} / 20", style = MaterialTheme.typography.labelLarge.merge(MonoDataStyle))
            }
            Slider(value = internal, onValueChange = { internal = it }, valueRange = 0f..20f)
            Surface(shape = RoundedCornerShape(12.dp), color = if (status.isPassing) ext.emeraldContainer else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${status.subject}: ${status.total} / 100", style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle), fontWeight = FontWeight.Bold)
                        StatusBadge("Grade ${status.grade}", if (status.isPassing) BadgeTone.EMERALD else BadgeTone.ROSE)
                    }
                    Text(status.note, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// 15. Smart Fee Installment & EMI Split Planner
@Composable
fun FeeInstallmentPlannerPanel() {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    var annualFeeText by remember { mutableStateOf("18000") }
    var busFeeText by remember { mutableStateOf("800") }
    var planType by remember { mutableStateOf("Quarterly") }
    val rows = remember(annualFeeText, busFeeText, planType) {
        CampusPowerToolsEngine.buildFeeInstallmentPlan(annualFeeText.toIntOrNull() ?: 18000, busFeeText.toIntOrNull() ?: 0, planType)
    }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Fee Installment & EMI Planner", "Split annual tuition + transport into Quarterly, Half-Yearly, or Monthly slips")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = annualFeeText, onValueChange = { annualFeeText = it.filter(Char::isDigit) }, label = { Text("Annual Tuition ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = busFeeText, onValueChange = { busFeeText = it.filter(Char::isDigit) }, label = { Text("Bus / Month ₹") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Quarterly", "Half-Yearly", "Monthly").forEach { p ->
                    FilterChip(selected = planType == p, onClick = { planType = p }, label = { Text(p) })
                }
            }
            rows.take(6).forEach { r ->
                Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(r.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(r.dueWindow, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        Text("₹${r.amountInr}", style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle), fontWeight = FontWeight.Bold)
                    }
                }
            }
            Button(
                onClick = {
                    val txt = rows.joinToString("\n") { "${it.label} (${it.dueWindow}): ₹${it.amountInr}" }
                    sharePlainText(context, "$planType Fee Plan", txt)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share $planType Fee Plan")
            }
        }
    }
}

// 16. Sibling & Staff Concession Calculator
@Composable
fun SiblingConcessionPanel() {
    val ext = LocalSaraswatiColors.current
    var baseFee by remember { mutableStateOf("18000") }
    var children by remember { mutableIntStateOf(2) }
    var staffWard by remember { mutableStateOf(false) }
    val summary = remember(baseFee, children, staffWard) {
        CampusPowerToolsEngine.calculateSiblingConcession(baseFee.toIntOrNull() ?: 18000, children, staffWard)
    }

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Sibling & Staff Fee Concession", "Compute family & Acharya ward annual fee relief")
            OutlinedTextField(value = baseFee, onValueChange = { baseFee = it.filter(Char::isDigit) }, label = { Text("Per-Student Annual Fee (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..4).forEach { cnt ->
                    FilterChip(selected = children == cnt, onClick = { children = cnt }, label = { Text("$cnt Child${if (cnt > 1) "ren" else ""}") })
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Acharya / Staff Ward (50% Relief)", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = staffWard, onCheckedChange = { staffWard = it })
            }
            Surface(shape = RoundedCornerShape(14.dp), color = ext.emeraldContainer, border = BorderStroke(1.dp, ext.emerald)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(summary.ruleApplied, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Payable: ₹${summary.netAnnualPayable}", style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle), fontWeight = FontWeight.ExtraBold)
                        StatusBadge("Save ₹${summary.savingsInr} (${summary.discountPct}%)", BadgeTone.EMERALD)
                    }
                }
            }
        }
    }
}

// 17. Fee Defaulter Escalation Ladder
@Composable
fun DefaulterLadderPanel(students: List<StudentRecord>) {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val buckets = remember(students) { CampusPowerToolsEngine.segmentFeeDefaulters(students) }

    GlassmorphicCard(accentColor = RoseError) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Fee Defaulter Escalation Ladder", "Auto-grouped 3-tier follow-up tiers with ready templates")
            buckets.forEach { b ->
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.tierTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusBadge("${b.count} · ₹${b.totalDueInr}", if (b.count > 0) BadgeTone.SAFFRON else BadgeTone.SLATE)
                        }
                        if (b.sampleNames.isNotEmpty()) {
                            Text(b.sampleNames.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        FilledTonalButton(onClick = { sharePlainText(context, b.tierTitle, b.reminderTemplate) }, modifier = Modifier.height(40.dp)) {
                            Icon(Icons.Default.Send, null, Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Reminder")
                        }
                    }
                }
            }
        }
    }
}

// 18. Library Book Issue & ₹2/day Late Fine Tracker
@Composable
fun LibraryFineTrackerPanel() {
    val ext = LocalSaraswatiColors.current
    var issues by remember { mutableStateOf(CampusPowerToolsEngine.DEFAULT_LIBRARY_ISSUES) }
    var newBook by remember { mutableStateOf("") }
    var newStudent by remember { mutableStateOf("") }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Library Issue & ₹2/Day Fine Desk", "Track books, overdue days & 1-tap return clearance")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = newBook, onValueChange = { newBook = it }, label = { Text("Book Title") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = newStudent, onValueChange = { newStudent = it }, label = { Text("Student") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            FilledTonalButton(
                onClick = {
                    if (newBook.isNotBlank() && newStudent.isNotBlank()) {
                        issues = listOf(LibraryIssueItem("lib-${issues.size + 1}", newBook.trim(), newStudent.trim(), "Class 9-A", 0, false)) + issues
                        newBook = ""
                        newStudent = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
                Icon(Icons.Default.LibraryAdd, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Issue Library Book")
            }
            issues.forEach { item ->
                val fine = if (item.returned) 0 else CampusPowerToolsEngine.computeLibraryFine(item.daysOverdue)
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.bookTitle, style = MaterialTheme.typography.titleSmall)
                            Text("${item.studentName} (${item.classSection}) · Overdue ${item.daysOverdue}d", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        TextButton(onClick = { issues = issues.map { if (it.id == item.id) it.copy(returned = !it.returned) else it } }) {
                            Text(if (item.returned) "Returned ✓" else if (fine > 0) "Fine ₹$fine · Return" else "Mark Return")
                        }
                    }
                }
            }
        }
    }
}

// 19. Lost & Found Campus Register
@Composable
fun LostFoundDeskPanel() {
    val ext = LocalSaraswatiColors.current
    var entries by remember { mutableStateOf(CampusPowerToolsEngine.DEFAULT_LOST_FOUND) }
    var itemInput by remember { mutableStateOf("") }
    var locInput by remember { mutableStateOf("") }

    GlassmorphicCard(accentColor = ext.saffron) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Lost & Found Campus Register", "Log found items & toggle handed-over status")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = itemInput, onValueChange = { itemInput = it }, label = { Text("Item Found") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = locInput, onValueChange = { locInput = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            FilledTonalButton(
                onClick = {
                    if (itemInput.isNotBlank()) {
                        entries = listOf(LostFoundEntry("lf-${entries.size + 1}", itemInput.trim(), locInput.ifBlank { "Main Courtyard" }, "Found", "Staff Desk")) + entries
                        itemInput = ""
                        locInput = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
                Text("Log Found Item")
            }
            entries.forEach { e ->
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.itemName, style = MaterialTheme.typography.titleSmall)
                            Text("${e.location} · By ${e.reportedBy}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        FilterChip(
                            selected = e.status == "Claimed",
                            onClick = {
                                entries = entries.map { if (it.id == e.id) it.copy(status = if (it.status == "Found") "Claimed" else "Found") else it }
                            },
                            label = { Text(e.status) },
                        )
                    }
                }
            }
        }
    }
}

// 20. Visitor Gate Token Pass Generator
@Composable
fun VisitorGateTokenPanel(onNotify: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var visitor by remember { mutableStateOf("Ramesh Tiwari") }
    var purpose by remember { mutableStateOf("Admission Inquiry") }
    var host by remember { mutableStateOf("Principal Office") }
    val pass = remember(visitor, purpose, host) {
        CampusPowerToolsEngine.generateVisitorToken(visitor, purpose, host, "Today · 60 mins")
    }

    GlassmorphicCard(accentColor = CyanAccent) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Visitor Gate Token Pass", "Issue instant verified campus visitor entry token")
            OutlinedTextField(value = visitor, onValueChange = { visitor = it }, label = { Text("Visitor Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Admission Inquiry", "Fee Deposit", "PTM / Meet Teacher", "Vendor Supply").forEach { p ->
                    FilterChip(selected = purpose == p, onClick = { purpose = p }, label = { Text(p) })
                }
            }
            OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Person / Office to Meet") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Surface(shape = RoundedCornerShape(12.dp), color = cs.primaryContainer.copy(alpha = 0.45f), border = BorderStroke(1.dp, cs.primary)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(pass.tokenCode, style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle), color = cs.primary)
                    Text("${pass.visitorName} -> ${pass.hostPerson} (${pass.purpose})", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(
                onClick = {
                    onNotify("Visitor Pass Ready", pass.tokenCode)
                    sharePlainText(context, "Visitor Gate Pass ${pass.tokenCode}", pass.slipText)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Default.Badge, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Issue & Share Visitor Token")
            }
        }
    }
}

// 21. Morning Assembly & House Duty Roster
@Composable
fun AssemblyDutyRosterPanel() {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val roster = remember { CampusPowerToolsEngine.buildWeeklyAssemblyRoster() }

    GlassmorphicCard(accentColor = ext.saffron) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Morning Assembly House Roster", "Monday–Saturday Vandana, Yoga & Suvichar schedule")
            roster.forEach { slot ->
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(slot.day, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusBadge(slot.house, BadgeTone.SAFFRON)
                        }
                        Text(slot.duties, style = MaterialTheme.typography.bodySmall)
                        Text("Suvichar: ${slot.suvicharHint}", style = MaterialTheme.typography.labelSmall, color = ext.saffron)
                    }
                }
            }
            Button(
                onClick = {
                    val txt = roster.joinToString("\n") { "${it.day}: ${it.house} — ${it.duties} (${it.suvicharHint})" }
                    sharePlainText(context, "Morning Assembly Duty Roster", txt)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Share Weekly Assembly Roster") }
        }
    }
}

// 22. Science & Computer Lab Stock Monitor
@Composable
fun LabStockMonitorPanel() {
    val ext = LocalSaraswatiColors.current
    var items by remember { mutableStateOf(CampusPowerToolsEngine.DEFAULT_LAB_STOCK) }

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Science & Computer Lab Inventory", "Live practical apparatus counter with low-stock alerts")
            items.forEach { item ->
                val low = item.qty < item.minRequired
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, if (low) RoseError else ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${item.labName} · ${item.itemName}", style = MaterialTheme.typography.titleSmall)
                            Text("Min Req: ${item.minRequired}" + if (low) " · REORDER NEEDED" else " · Healthy", style = MaterialTheme.typography.labelSmall, color = if (low) RoseError else ext.emerald)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { items = items.map { if (it.id == item.id && it.qty > 0) it.copy(qty = it.qty - 1) else it } }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Remove, "Dec")
                            }
                            Text("${item.qty}", style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle), fontWeight = FontWeight.Bold)
                            IconButton(onClick = { items = items.map { if (it.id == item.id) it.copy(qty = it.qty + 1) else it } }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Default.Add, "Inc")
                            }
                        }
                    }
                }
            }
        }
    }
}

// 23. Bus Route Stop-wise ETA Estimator
@Composable
fun BusRouteEtaPanel(routes: List<TransportRouteRecord>) {
    val ext = LocalSaraswatiColors.current
    val fallback = remember {
        listOf(
            TransportRouteRecord("r1", "Route 1 · Musafirkhana Bazaar", "UP-36-T-2104", "Mahendra Yadav", "9839001122", listOf("Bus Stand", "Hanuman Mandir", "Tehsil Gate", "SSVM Campus"), "07:10 AM", "02:10 PM", "Active"),
        )
    }
    val list = routes.ifEmpty { fallback }
    var selected by remember(list) { mutableStateOf(list.first()) }
    val etas = remember(selected) { CampusPowerToolsEngine.estimateRouteStopsEta(selected) }

    GlassmorphicCard(accentColor = CyanAccent) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Bus Route Stop-Wise ETA", "Morning pickup & afternoon drop stop timings")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                list.forEach { r ->
                    FilterChip(selected = selected.id == r.id, onClick = { selected = r }, label = { Text(r.routeName) })
                }
            }
            Text("${selected.vehicleNumber} · Driver: ${selected.driverName} (${selected.driverPhone})", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            etas.forEach { e ->
                Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(e.stopName, style = MaterialTheme.typography.titleSmall)
                        Text("${e.pickupTime} / ${e.dropTime}", style = MaterialTheme.typography.labelMedium.merge(MonoDataStyle), color = ext.emerald)
                    }
                }
            }
        }
    }
}

// 24. Free-Period Proxy Teacher Finder
@Composable
fun ProxyTeacherFinderPanel(timetables: List<TimetableSlotRecord>, profiles: List<UserProfileRecord>) {
    val ext = LocalSaraswatiColors.current
    var day by remember { mutableStateOf("Monday") }
    var period by remember { mutableIntStateOf(2) }
    val match = remember(timetables, profiles, day, period) {
        CampusPowerToolsEngine.findFreeTeachers(timetables, profiles, day, period)
    }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Free-Period Proxy Teacher Finder", "Zero-clash substitute assignment from timetable & staff")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday").forEach { d ->
                    FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d.take(3)) })
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { p ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text("P$p") })
                }
            }
            Text("Busy in $day P$period: ${match.busyCount} · Available Free Faculty: ${match.freeTeachers.size}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            if (match.freeTeachers.isEmpty()) {
                Text("Add teachers in Users or Timetable slots to compute free proxy faculty.", style = MaterialTheme.typography.bodySmall)
            } else {
                match.freeTeachers.take(8).forEach { t ->
                    Surface(shape = RoundedCornerShape(10.dp), color = ext.emeraldContainer) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t, style = MaterialTheme.typography.titleSmall)
                            StatusBadge("Free P$period", BadgeTone.EMERALD)
                        }
                    }
                }
            }
        }
    }
}

// 25. Live Student Pomodoro Study Timer
@Composable
fun PomodoroStudyTimerPanel(onNotify: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val presets = CampusPowerToolsEngine.POMODORO_PRESETS
    var presetSec by remember { mutableIntStateOf(presets.first().second) }
    var remainingSec by remember { mutableIntStateOf(presets.first().second) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingSec > 0) {
            delay(1000)
            remainingSec--
            if (remainingSec == 0) {
                running = false
                onNotify("Focus Sprint Complete!", "Great discipline! Take a mindful breath or hydrate.")
            }
        }
    }

    val mm = remainingSec / 60
    val ss = remainingSec % 60
    val progress = if (presetSec > 0) (presetSec - remainingSec).toFloat() / presetSec else 0f

    GlassmorphicCard(accentColor = ext.saffron, enableShimmer = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SectionHeader("Student Deep-Focus Pomodoro", "Board exam revision timer with instant presets")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                presets.forEach { (label, secs) ->
                    FilterChip(
                        selected = presetSec == secs,
                        onClick = {
                            running = false
                            presetSec = secs
                            remainingSec = secs
                        },
                        label = { Text(label) },
                    )
                }
            }
            Text(String.format("%02d:%02d", mm, ss), style = MaterialTheme.typography.displayMedium.merge(MonoDataStyle), fontWeight = FontWeight.ExtraBold, color = cs.primary)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { running = !running }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (running) "Pause" else "Start Focus")
                }
                OutlinedButton(
                    onClick = { running = false; remainingSec = presetSec },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }
            }
        }
    }
}
