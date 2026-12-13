package com.example.ui.features

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.CampusPowerToolsEngine
import com.example.utils.SmartCampusToolsEngine

// 26. NCERT Formula & Sanskrit Shloka Vault
@Composable
fun FormulaShlokaVaultPanel(onNotify: (String, String) -> Unit) {
    val ext = LocalSaraswatiColors.current
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) CampusPowerToolsEngine.FORMULA_SHLOKA_VAULT
        else CampusPowerToolsEngine.FORMULA_SHLOKA_VAULT.filter {
            it.category.lowercase().contains(q) || it.title.lowercase().contains(q) || it.expression.lowercase().contains(q)
        }
    }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("NCERT Formula & Shloka Vault", "Instant board exam equations & daily Sanskrit mantras")
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search formula or shloka...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            filtered.forEach { entry ->
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            StatusBadge(entry.category, BadgeTone.INDIGO)
                            Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(entry.expression, style = MaterialTheme.typography.bodyMedium.merge(MonoDataStyle))
                            Text(entry.note, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString("${entry.title}: ${entry.expression}"))
                            onNotify("Copied", "${entry.title} copied to clipboard.")
                        }) {
                            Icon(Icons.Default.ContentCopy, "Copy formula")
                        }
                    }
                }
            }
        }
    }
}

// 27. Bilingual Hindi-English Circular Builder
@Composable
fun DualNoticeBuilderPanel(onNotify: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var type by remember { mutableStateOf("Summer/Winter Timing") }
    var dateStr by remember { mutableStateOf("Monday, 10 AM") }
    var custom by remember { mutableStateOf("") }
    val (en, hi) = remember(type, dateStr, custom) {
        CampusPowerToolsEngine.buildDualNoticeTemplate(type, dateStr, custom)
    }

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Dual Hindi-English Circulars", "1-tap bilingual notices ready for WhatsApp & Notice Board")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Summer/Winter Timing", "Exam Date Sheet", "PTM Invitation", "Holiday Notice").forEach { t ->
                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                }
            }
            OutlinedTextField(value = dateStr, onValueChange = { dateStr = it }, label = { Text("Effective Date / Window") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = custom, onValueChange = { custom = it }, label = { Text("Extra Remark (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(en, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(color = ext.cardBorder)
                    Text(hi, style = MaterialTheme.typography.bodySmall, color = cs.primary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString("$en\n\n$hi"))
                        onNotify("Circular Copied", "Bilingual text copied.")
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Copy Both") }
                Button(
                    onClick = { sharePlainText(context, type, "$en\n\n$hi") },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Share Circular") }
            }
        }
    }
}

// 28. Live House Points Championship Board
@Composable
fun HouseChampionshipPanel() {
    val ext = LocalSaraswatiColors.current
    var scores by remember { mutableStateOf(CampusPowerToolsEngine.DEFAULT_HOUSE_POINTS.toMap()) }
    val sorted = remember(scores) { scores.entries.sortedByDescending { it.value } }

    GlassmorphicCard(accentColor = ext.saffron, enableShimmer = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("House Points Championship", "Live Nalanda · Takshashila · Vikramshila · Ujjaini stand")
                TextButton(onClick = { scores = CampusPowerToolsEngine.DEFAULT_HOUSE_POINTS }) { Text("Reset") }
            }
            sorted.forEachIndexed { idx, (house, pts) ->
                Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, if (idx == 0) ext.saffron else ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("#${idx + 1} $house House", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$pts Points", style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle), color = ext.saffron)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { scores = scores + (house to (pts - 5).coerceAtLeast(0)) }, modifier = Modifier.height(36.dp)) { Text("-5") }
                            FilledTonalButton(onClick = { scores = scores + (house to (pts + 10)) }, modifier = Modifier.height(36.dp)) { Text("+10") }
                        }
                    }
                }
            }
        }
    }
}

// 29. Birthday & Star Achievement Greeting Maker
@Composable
fun GreetingCardMakerPanel(students: List<StudentRecord>) {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    var selected by remember(students) { mutableStateOf(students.firstOrNull()) }
    var occasion by remember { mutableStateOf("Birthday Blessing") }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Student Blessing & Award Cards", "1-tap personalized Hindi + English celebration wishes")
            if (students.isEmpty()) {
                Text("Add students to generate celebration greeting cards.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.take(10).forEach { s ->
                        FilterChip(selected = selected?.id == s.id, onClick = { selected = s }, label = { Text(s.name) })
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Birthday Blessing", "Star of the Week", "Exam Best Wishes").forEach { occ ->
                        FilterChip(selected = occasion == occ, onClick = { occasion = occ }, label = { Text(occ) })
                    }
                }
                selected?.let { stu ->
                    val cardText = remember(stu, occasion) { CampusPowerToolsEngine.buildGreetingCardText(stu, occasion) }
                    Surface(shape = RoundedCornerShape(14.dp), color = ext.saffronContainer, border = BorderStroke(1.dp, ext.saffron)) {
                        Text(cardText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(14.dp))
                    }
                    Button(onClick = { sharePlainText(context, "$occasion — ${stu.name}", cardText) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Icon(Icons.Default.Celebration, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Celebration Card")
                    }
                }
            }
        }
    }
}

// 30. Swachh Vidyalaya Green Audit
@Composable
fun SwachhVidyalayaAuditPanel(onNotify: (String, String) -> Unit) {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    var items by remember { mutableStateOf(CampusPowerToolsEngine.DEFAULT_SWACHH_CHECKS) }
    val score = remember(items) { SmartCampusToolsEngine.computeSafetyComplianceScore(items) }
    val animFrac by animateFloatAsState(score / 100f, animationSpec = spring(0.8f, 360f), label = "swachhBar")

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Swachh Vidyalaya Green Audit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Daily classroom hygiene, solar save & plastic-free check", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                AnimatedProgressRing(progress = animFrac, label = "$score%", color = ext.emerald, modifier = Modifier.size(54.dp))
            }
            items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, if (item.checked) ext.emerald else ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                        items = items.map { if (it.id == item.id) it.copy(checked = !it.checked) else it }
                    },
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(checked = item.checked, onCheckedChange = { c -> items = items.map { if (it.id == item.id) it.copy(checked = c) else it } })
                        Column {
                            Text(item.area, style = MaterialTheme.typography.titleSmall)
                            Text(item.requirement, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val txt = "Swachh Vidyalaya Score: $score%\n" + items.joinToString("\n") { "[${if (it.checked) "OK" else "TODO"}] ${it.area}" }
                    onNotify("Green Audit Logged", "Score: $score%")
                    sharePlainText(context, "Swachh Audit ($score%)", txt)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ext.emerald),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Export Swachh Audit Report") }
        }
    }
}

// 31. Emergency SOS & Medical Quick Card
@Composable
fun EmergencySosCardPanel(students: List<StudentRecord>) {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    var selected by remember(students) { mutableStateOf(students.firstOrNull()) }

    GlassmorphicCard(accentColor = RoseError) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Emergency SOS & Medical Card", "Instant national helplines + student blood group card")
            CampusPowerToolsEngine.EMERGENCY_SOS_CONTACTS.forEach { (title, num) ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.38f)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        StatusBadge(num, BadgeTone.ROSE)
                    }
                }
            }
            if (students.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.take(8).forEach { s ->
                        FilterChip(selected = selected?.id == s.id, onClick = { selected = s }, label = { Text(s.name) })
                    }
                }
                selected?.let { stu ->
                    val card = remember(stu) { CampusPowerToolsEngine.buildStudentMedicalSosCard(stu) }
                    Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Text(card, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(12.dp))
                    }
                    Button(
                        onClick = { sharePlainText(context, "Emergency Medical Card - ${stu.name}", card) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) { Text("Share Student Medical Card") }
                }
            }
        }
    }
}

// 32. Class Result Division Breakdown
@Composable
fun ClassDivisionBreakdownPanel(students: List<StudentRecord>) {
    val ext = LocalSaraswatiColors.current
    val classes = remember(students) { listOf("All") + students.map { it.className }.distinct().sorted() }
    var filter by remember { mutableStateOf("All") }
    val div = remember(students, filter) { CampusPowerToolsEngine.analyzeClassDivisions(students, filter) }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Class Result Division Analyzer", "Distinction (75%+), 1st Div (60%+), 2nd Div & Focus tiers")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                classes.forEach { cls -> FilterChip(selected = filter == cls, onClick = { filter = cls }, label = { Text(cls) }) }
            }
            DivisionRow("Distinction (75%+)", div.distinctionCount, div.total, BadgeTone.EMERALD)
            DivisionRow("First Division (60–74%)", div.firstDivCount, div.total, BadgeTone.INDIGO)
            DivisionRow("Second Division (45–59%)", div.secondDivCount, div.total, BadgeTone.SAFFRON)
            DivisionRow("Guided Support (<45%)", div.supportCount, div.total, BadgeTone.ROSE)
        }
    }
}

@Composable
private fun DivisionRow(title: String, count: Int, total: Int, tone: BadgeTone) {
    val ext = LocalSaraswatiColors.current
    val pct = if (total > 0) (count * 100) / total else 0
    Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            StatusBadge("$count ($pct%)", tone)
        }
    }
}

// 33. Admission Seat Vacancy Matrix
@Composable
fun SeatVacancyMatrixPanel(students: List<StudentRecord>) {
    val ext = LocalSaraswatiColors.current
    var capacity by remember { mutableIntStateOf(40) }
    val rows = remember(students, capacity) { CampusPowerToolsEngine.computeSeatVacancies(students, capacity) }

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Admission Seat Vacancy Matrix", "Live open seats per class vs section intake capacity")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(35, 40, 45, 50).forEach { cap ->
                    FilterChip(selected = capacity == cap, onClick = { capacity = cap }, label = { Text("Cap $cap") })
                }
            }
            rows.forEach { r ->
                Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${r.className} (${r.enrolled}/${r.capacity})", style = MaterialTheme.typography.titleSmall)
                        StatusBadge("${r.vacant} Open", if (r.vacant > 5) BadgeTone.EMERALD else BadgeTone.SAFFRON)
                    }
                }
            }
        }
    }
}

// 34. Staff Leave Quota & Balance Tracker
@Composable
fun StaffLeaveBalancePanel(profiles: List<UserProfileRecord>, leaves: List<LeaveApplicationRecord>) {
    val ext = LocalSaraswatiColors.current
    var quota by remember { mutableIntStateOf(12) }
    val rows = remember(profiles, leaves, quota) { CampusPowerToolsEngine.computeStaffLeaveBalances(profiles, leaves, quota) }

    GlassmorphicCard(accentColor = ext.saffron) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Staff Casual Leave Balance", "Track annual CL usage & remaining entitlement")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10, 12, 15).forEach { q -> FilterChip(selected = quota == q, onClick = { quota = q }, label = { Text("$q CL/Yr") }) }
            }
            if (rows.isEmpty()) {
                Text("No faculty profiles loaded yet.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                rows.take(8).forEach { r ->
                    Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(r.staffName, style = MaterialTheme.typography.titleSmall)
                                Text("${r.role} · Used: ${r.usedDays}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge("${r.remainingCl} CL Left", if (r.remainingCl > 3) BadgeTone.EMERALD else BadgeTone.ROSE)
                        }
                    }
                }
            }
        }
    }
}

// 35. Exam Milestones Countdown Timeline
@Composable
fun ExamMilestonesCountdownPanel(events: List<SchoolEventRecord>) {
    val ext = LocalSaraswatiColors.current
    val sorted = remember(events) { events.sortedBy { it.date } }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Exam & Campus Milestone Radar", "Chronological timeline from live school calendar events")
            if (sorted.isEmpty()) {
                Text("No scheduled calendar events found. Add events in School Calendar to track milestones.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                sorted.take(8).forEach { ev ->
                    Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusBadge(ev.date, BadgeTone.INDIGO)
                            }
                            Text("${ev.category} · ${ev.description}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                }
            }
        }
    }
}

// 36. Homework Load Balance Detector
@Composable
fun HomeworkLoadDetectorPanel(homework: List<HomeworkItem>) {
    val ext = LocalSaraswatiColors.current
    val map = remember(homework) { CampusPowerToolsEngine.analyzeHomeworkLoad(homework) }

    GlassmorphicCard(accentColor = ext.saffron) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Homework Load Balance Detector", "Avoid student overload by spotting heavy assignment days per class")
            if (map.isEmpty()) {
                Text("No homework tasks recorded yet.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                map.entries.sortedByDescending { it.value }.forEach { (cls, count) ->
                    val heavy = count >= 4
                    Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(cls, style = MaterialTheme.typography.titleSmall)
                            StatusBadge("$count Active · ${if (heavy) "Heavy" else "Balanced"}", if (heavy) BadgeTone.ROSE else BadgeTone.EMERALD)
                        }
                    }
                }
            }
        }
    }
}

// 37. Tamper-Proof Verification Code Generator
@Composable
fun VerificationHashGeneratorPanel(onNotify: (String, String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    var docType by remember { mutableStateOf("Report Card") }
    var rollNo by remember { mutableStateOf("1001") }
    var session by remember { mutableStateOf("2026-27") }
    val hash = remember(docType, rollNo, session) {
        CampusPowerToolsEngine.generateVerificationHash(docType, rollNo, session)
    }

    GlassmorphicCard(accentColor = CyanAccent) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Document Verification Seal Code", "Generate deterministic SSVM verification seal for slips & TCs")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Report Card", "TC", "Bonafide").forEach { t -> FilterChip(selected = docType == t, onClick = { docType = t }, label = { Text(t) }) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll / TC No") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = session, onValueChange = { session = it }, label = { Text("Session") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Surface(shape = RoundedCornerShape(12.dp), color = cs.primaryContainer.copy(alpha = 0.45f), border = BorderStroke(1.dp, cs.primary)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(hash, style = MaterialTheme.typography.titleLarge.merge(MonoDataStyle), fontWeight = FontWeight.ExtraBold, color = cs.primary)
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(hash))
                        onNotify("Verification Seal Copied", hash)
                    }) { Icon(Icons.Default.ContentCopy, "Copy code") }
                }
            }
        }
    }
}

// 38. Official Bonafide / Character / Fee Certificate Drafter
@Composable
fun OfficialCertificateDrafterPanel(students: List<StudentRecord>, feeRecords: List<FeeRecord>, onNotify: (String, String) -> Unit) {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selected by remember(students) { mutableStateOf(students.firstOrNull()) }
    var certType by remember { mutableStateOf("Bonafide Certificate") }

    GlassmorphicCard(accentColor = ext.emerald) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Instant Official Certificate Drafter", "Ready-to-issue Bonafide, Character & Fee Statement letters")
            if (students.isEmpty()) {
                Text("Enroll students first to draft instant official certificates.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    students.take(10).forEach { s -> FilterChip(selected = selected?.id == s.id, onClick = { selected = s }, label = { Text(s.name) }) }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Bonafide Certificate", "Character Certificate", "Tuition Fee Statement").forEach { c ->
                        FilterChip(selected = certType == c, onClick = { certType = c }, label = { Text(c) })
                    }
                }
                selected?.let { stu ->
                    val paid = remember(feeRecords, stu) { feeRecords.filter { it.studentRollNo == stu.rollNo }.sumOf { it.paidAmount } }
                    val draft = remember(certType, stu, paid) { CampusPowerToolsEngine.draftOfficialCertificate(certType, stu, paid) }
                    Surface(shape = RoundedCornerShape(12.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Text(draft, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(draft)); onNotify("Draft Copied", certType) },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Copy") }
                        Button(onClick = { sharePlainText(context, "$certType - ${stu.name}", draft) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Share Letter")
                        }
                    }
                }
            }
        }
    }
}

// 39. Parent Connect Digital Reach Pulse
@Composable
fun ParentReachPulsePanel(students: List<StudentRecord>) {
    val ext = LocalSaraswatiColors.current
    val pulse = remember(students) { CampusPowerToolsEngine.computeParentReachPulse(students) }

    GlassmorphicCard(accentColor = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Parent Digital Connect Pulse", "Verified WhatsApp/SMS guardian contact coverage & zero-due families")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${pulse.reachPct}% Guardian Reach", style = MaterialTheme.typography.headlineSmall.merge(MonoDataStyle), fontWeight = FontWeight.ExtraBold)
                StatusBadge("${pulse.validMobileCount}/${pulse.totalStudents} Verified", BadgeTone.EMERALD)
            }
            LinearProgressIndicator(progress = { pulse.reachPct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)))
            Text("Fee Cleared Families: ${pulse.feeClearedCount} / ${pulse.totalStudents}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
        }
    }
}

// 40. Principal 60-Second Executive Morning Brief
@Composable
fun MorningExecutiveBriefPanel(
    students: List<StudentRecord>,
    profiles: List<UserProfileRecord>,
    attendance: List<AttendanceRecord>,
    leaves: List<LeaveApplicationRecord>,
    notices: List<NoticeItem>,
    onNotify: (String, String) -> Unit,
) {
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val brief = remember(students, profiles, attendance, leaves, notices) {
        CampusPowerToolsEngine.buildMorningExecutiveBrief(students, profiles, attendance, leaves, notices)
    }

    GlassmorphicCard(accentColor = ext.saffron, enableShimmer = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Principal 60s Morning Brief", "Live daily school pulse summary ready for management group")
            Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface, border = BorderStroke(1.dp, ext.saffron.copy(alpha = 0.45f))) {
                Text(brief, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(14.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { clipboard.setText(AnnotatedString(brief)); onNotify("Copied", "Morning executive brief copied.") },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Copy Brief") }
                Button(
                    onClick = { sharePlainText(context, "SSVM Morning Executive Brief", brief) },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.saffron),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text("Share on WhatsApp") }
            }
        }
    }
}
