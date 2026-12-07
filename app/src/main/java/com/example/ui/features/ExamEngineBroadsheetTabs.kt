package com.example.ui.features

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.utils.AcademicLogic
import com.example.utils.ExamEngineLogic
import com.example.utils.ExportManager

@Composable
fun DhadhaBroadsheetTab(
    viewModel: MainViewModel,
    tier: ExamHierarchyTier,
    sessionYear: String,
    selectedClass: String,
    selectedTerm: String,
    classStudents: List<StudentRecord>,
    schemes: List<ClassExamSchemeRecord>,
    ledger: List<TermLedgerEntryRecord>,
    publishSetting: ExamPublishSettingRecord,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var cumulativeMode by remember { mutableStateOf(false) }
    var showObjectionDialog by remember { mutableStateOf(false) }

    val broadsheet = remember(classStudents, ledger, schemes, sessionYear, selectedClass, selectedTerm, cumulativeMode) {
        ExamEngineLogic.computeDhadhaBroadsheet(
            students = classStudents,
            ledgerRows = ledger,
            schemes = schemes,
            sessionYear = sessionYear,
            className = selectedClass,
            term = if (cumulativeMode) "Cumulative" else selectedTerm,
        )
    }

    val graceSuggestions = remember(broadsheet, cumulativeMode) {
        if (cumulativeMode) emptyList() else ExamEngineLogic.computeGraceSuggestions(broadsheet.rows, broadsheet.columns)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Dhadha Broadsheet (${if (cumulativeMode) "Cumulative All Terms" else selectedTerm})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${broadsheet.rows.size} students · ${broadsheet.columns.size} subjects", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        FilterChip(selected = cumulativeMode, onClick = { cumulativeMode = !cumulativeMode }, label = { Text("Cumulative") })
                    }

                    if (!publishSetting.principalObjectionNote.isNullOrBlank()) {
                        StatusBadge("Principal Objection: ${publishSetting.principalObjectionNote}", BadgeTone.ROSE)
                    }

                    if (graceSuggestions.isNotEmpty() && tier != ExamHierarchyTier.STUDENT) {
                        Button(
                            onClick = {
                                viewModel.applyGraceSuggestions(sessionYear, selectedClass, selectedTerm, graceSuggestions, ledger)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Apply 1-Click Grace (${graceSuggestions.size} borderline)")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tier == ExamHierarchyTier.CLASS_TEACHER || tier == ExamHierarchyTier.PRINCIPAL) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateExamWorkflow(
                                        sessionYear, selectedClass, selectedTerm,
                                        "3_DHADHA_AT_PRINCIPAL", "At Principal Review", true, null, publishSetting.publishAt,
                                    )
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                            ) { Text("Forward Dhadha") }
                        }
                        if (tier == ExamHierarchyTier.PRINCIPAL) {
                            Button(
                                onClick = {
                                    viewModel.updateExamWorkflow(
                                        sessionYear, selectedClass, selectedTerm,
                                        "5_DHADHA_APPROVED_FOR_RESULT", "Approved", false, "", publishSetting.publishAt,
                                    )
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                            ) { Text("Approve") }
                            OutlinedButton(
                                onClick = { showObjectionDialog = true },
                                modifier = Modifier.height(44.dp),
                            ) { Text("Objection") }
                        }
                    }
                }
            }
        }

        items(broadsheet.rows, key = { it.rollNo }) { row ->
            val tone = when (row.status) {
                "Pass" -> BadgeTone.EMERALD
                "Grace" -> BadgeTone.SAFFRON
                else -> BadgeTone.ROSE
            }
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${row.rollNo}. ${row.studentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusBadge("${row.percentage}% · ${row.division} · Rank ${row.rankLabel}", tone)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        broadsheet.columns.forEach { col ->
                            val cell = row.cells[col.subjectName]
                            val label = if (cell?.isAbsent == true) "${col.englishLabel}: AB" else "${col.englishLabel}: ${cell?.total?.toInt() ?: 0}"
                            StatusBadge(label, if (cell?.hasEntry == true) BadgeTone.INDIGO else BadgeTone.SLATE)
                        }
                    }
                    Text("Total: ${row.grandTotal.toInt()} / ${row.grandMax.toInt()} · Status: ${row.status}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = ext.mutedText)
                }
            }
        }
    }

    if (showObjectionDialog) {
        var note by remember { mutableStateOf("") }
        var targetSub by remember { mutableStateOf("All Subjects") }
        AlertDialog(
            onDismissRequest = { showObjectionDialog = false },
            title = { Text("Return Principal Objection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (listOf("All Subjects") + broadsheet.columns.map { it.subjectName }).forEach { s ->
                            FilterChip(selected = targetSub == s, onClick = { targetSub = s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Correction Note") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    enabled = note.isNotBlank(),
                    onClick = {
                        val finalNote = if (targetSub == "All Subjects") note.trim() else "[SUBJECT: $targetSub] ${note.trim()}"
                        viewModel.updateExamWorkflow(
                            sessionYear, selectedClass, selectedTerm,
                            "4_OBJECTION_RETURNED", "Returned with Objection", false, finalNote, publishSetting.publishAt,
                        )
                        showObjectionDialog = false
                    },
                ) { Text("Return Objection") }
            },
            dismissButton = { TextButton(onClick = { showObjectionDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun EvaluationMetaTab(
    viewModel: MainViewModel,
    tier: ExamHierarchyTier,
    sessionYear: String,
    selectedClass: String,
    classStudents: List<StudentRecord>,
    evalMeta: List<StudentEvaluationMetaRecord>,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val metaMap = remember { mutableStateMapOf<String, StudentEvaluationMetaRecord>() }

    LaunchedEffect(classStudents, evalMeta, selectedClass) {
        metaMap.clear()
        classStudents.forEach { stu ->
            val norm = ExamEngineLogic.normalizeRoll(stu.rollNo)
            metaMap[stu.id] = evalMeta.firstOrNull {
                it.sessionYear == sessionYear && it.className == selectedClass && ExamEngineLogic.normalizeRoll(it.studentRollNo) == norm
            } ?: StudentEvaluationMetaRecord(sessionYear = sessionYear, className = selectedClass, studentRollNo = stu.rollNo)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Button(
                enabled = classStudents.isNotEmpty(),
                onClick = {
                    viewModel.saveStudentEvalMetaBatch(metaMap.values.toList(), selectedClass)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Co-Scholastic & Attendance Meta ($selectedClass)")
            }
        }

        items(classStudents, key = { it.id }) { stu ->
            val m = metaMap[stu.id] ?: StudentEvaluationMetaRecord(sessionYear = sessionYear, className = selectedClass, studentRollNo = stu.rollNo)
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${stu.rollNo}. ${stu.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = m.hyNeatHome.toString(),
                            onValueChange = { v -> metaMap[stu.id] = m.copy(hyNeatHome = v.toIntOrNull()?.coerceIn(0, 10) ?: 0) },
                            label = { Text("HY Neat/10") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = m.hySelfStudy.toString(),
                            onValueChange = { v -> metaMap[stu.id] = m.copy(hySelfStudy = v.toIntOrNull()?.coerceIn(0, 10) ?: 0) },
                            label = { Text("HY Study/10") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = m.hyCoAction.toString(),
                            onValueChange = { v -> metaMap[stu.id] = m.copy(hyCoAction = v.toIntOrNull()?.coerceIn(0, 10) ?: 0) },
                            label = { Text("HY CoAct/10") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = m.attendanceSummary,
                            onValueChange = { v -> metaMap[stu.id] = m.copy(attendanceSummary = v) },
                            label = { Text("Attendance (e.g. 210/220)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = m.levelRemark,
                            onValueChange = { v -> metaMap[stu.id] = m.copy(levelRemark = v) },
                            label = { Text("Promoted / Remark") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CumulativePragatiPatraTab(
    viewModel: MainViewModel,
    tier: ExamHierarchyTier,
    profile: RoleProfile,
    sessionYear: String,
    selectedClass: String,
    classStudents: List<StudentRecord>,
    allStudents: List<StudentRecord>,
    schemes: List<ClassExamSchemeRecord>,
    ledger: List<TermLedgerEntryRecord>,
    evalMeta: List<StudentEvaluationMetaRecord>,
    publishSetting: ExamPublishSettingRecord,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val linked = remember(allStudents, profile) { AcademicLogic.findLinkedStudent(allStudents, profile) }
    var chosenStudent by remember(classStudents, linked, tier) {
        mutableStateOf(if (tier == ExamHierarchyTier.STUDENT) linked else classStudents.firstOrNull())
    }
    if (tier != ExamHierarchyTier.STUDENT && (chosenStudent == null || chosenStudent?.className != selectedClass) && classStudents.isNotEmpty()) {
        chosenStudent = classStudents.first()
    }

    val isLiveForStudent = tier != ExamHierarchyTier.STUDENT || ExamEngineLogic.isPublishSettingLive(publishSetting)
    val cardData = remember(chosenStudent, ledger, schemes, classStudents, evalMeta, sessionYear) {
        chosenStudent?.let { stu ->
            val norm = ExamEngineLogic.normalizeRoll(stu.rollNo)
            val myMeta = evalMeta.firstOrNull {
                it.sessionYear == sessionYear && it.className == stu.className && ExamEngineLogic.normalizeRoll(it.studentRollNo) == norm
            }
            ExamEngineLogic.computeCumulativeReportCard(
                student = stu,
                allClassLedgerRows = ledger,
                allClassSchemes = schemes,
                allClassStudents = allStudents.filter { it.className == stu.className },
                evalMeta = myMeta,
                sessionYear = sessionYear,
            )
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val card = cardData
        if (uri != null && card != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ExportManager.writeCumulativeReportCardPdf(out, card)
                }
            }.onSuccess {
                viewModel.notifyUser("Pragati Patra PDF Saved", card.student.name)
            }.onFailure {
                viewModel.notifyUser("PDF Save Failed", it.message ?: "", isError = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (tier != ExamHierarchyTier.STUDENT && classStudents.isNotEmpty()) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    classStudents.forEach { stu ->
                        FilterChip(
                            selected = chosenStudent?.id == stu.id,
                            onClick = { chosenStudent = stu },
                            label = { Text("${stu.rollNo}. ${stu.name}") },
                        )
                    }
                }
            }
        }

        if (!isLiveForStudent) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.HourglassBottom,
                    title = "Result Not Published Live Yet",
                    subtitle = "Your Class Teacher & Principal will unlock your Pragati Patra soon.",
                )
            }
        } else if (cardData == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.WorkspacePremium,
                    title = "Select a Student",
                    subtitle = "No student record available in $selectedClass.",
                )
            }
        } else {
            item {
                Surface(shape = MaterialTheme.shapes.large, color = cs.primaryContainer.copy(alpha = 0.35f), border = BorderStroke(1.dp, cs.primary)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("प्रगति पत्र · ${cardData.student.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                Text("${cardData.student.className}-${cardData.student.section} · Roll ${cardData.student.rollNo} · Rank ${cardData.rankLabel}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            Button(onClick = { pdfLauncher.launch("${cardData.student.name.replace(' ', '_')}_Pragati_Patra.pdf") }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                        }
                        Text(
                            "Aggregate: ${cardData.wholeExamObtained.toInt()} / ${cardData.wholeExamMax.toInt()} (${cardData.percentage}%) · ${cardData.division} Division · ${cardData.result}",
                            style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle),
                        )
                    }
                }
            }

            items(cardData.subjectLines, key = { it.subjectName }) { line ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${line.serialNo}. ${line.englishLabel} (${line.hindiLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusBadge("${line.wholeExamObtained.toInt()}/${line.wholeExamMax.toInt()} · ${line.level}", BadgeTone.INDIGO)
                        }
                        Text(
                            "M1:${line.firstMonthly.toInt()} · M2:${line.secondMonthly.toInt()} · M3:${line.thirdMonthly.toInt()} · HY:${line.hyTotal.toInt()}/${line.hyMax.toInt()} · YR:${line.yrTotal.toInt()}/${line.yrMax.toInt()}",
                            style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle),
                            color = ext.mutedText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ThreeTierControlTab(
    viewModel: MainViewModel,
    tier: ExamHierarchyTier,
    sessionYear: String,
    selectedClass: String,
    selectedTerm: String,
    selectedSubject: String,
    termSchemes: List<ClassExamSchemeRecord>,
    publishSetting: ExamPublishSettingRecord,
    assignments: List<TeacherSubjectAssignmentRecord>,
    profiles: List<UserProfileRecord>,
    auditLogs: List<ExamAuditLogRecord>,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var pinInput by remember { mutableStateOf("") }
    var teacherDropdown by remember { mutableStateOf(false) }
    val teachers = remember(profiles) { profiles.filter { it.role == UserRole.TEACHER || it.role == UserRole.PRINCIPAL } }
    var chosenTeacher by remember(teachers) { mutableStateOf(teachers.firstOrNull()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tier == ExamHierarchyTier.PRINCIPAL || tier == ExamHierarchyTier.CLASS_TEACHER) {
            item {
                Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Publish & Lock Control ($selectedClass · $selectedTerm)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.updateExamWorkflow(sessionYear, selectedClass, selectedTerm, "8_PUBLISHED", "Live", true, "", publishSetting.publishAt)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("exam_publish_live_button"),
                            ) { Text("Publish Live") }
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateExamWorkflow(
                                        sessionYear, selectedClass, selectedTerm,
                                        publishSetting.workflowStage, publishSetting.resultStatus, !publishSetting.isLocked, publishSetting.principalObjectionNote, publishSetting.publishAt,
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) { Text(if (publishSetting.isLocked) "Unlock Entries" else "Lock Entries") }
                        }
                    }
                }
            }

            item {
                Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Subject PIN & Teacher Assignment ($selectedSubject)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { if (it.length <= 4) pinInput = it },
                                label = { Text("4-Digit PIN") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                enabled = pinInput.length == 4,
                                onClick = { viewModel.resetSubjectPin(sessionYear, selectedClass, selectedSubject, pinInput); pinInput = "" },
                                modifier = Modifier.height(48.dp),
                            ) { Text("Set PIN") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(onClick = { teacherDropdown = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                    Text(chosenTeacher?.fullName ?: "Select Teacher")
                                }
                                DropdownMenu(expanded = teacherDropdown, onDismissRequest = { teacherDropdown = false }) {
                                    teachers.forEach { t ->
                                        DropdownMenuItem(text = { Text("${t.fullName} (${t.email})") }, onClick = { chosenTeacher = t; teacherDropdown = false })
                                    }
                                }
                            }
                            Button(
                                enabled = chosenTeacher != null,
                                onClick = {
                                    val t = chosenTeacher ?: return@Button
                                    viewModel.assignSubjectTeacher(t.email, t.fullName, selectedClass, selectedSubject)
                                },
                                modifier = Modifier.height(48.dp),
                            ) { Text("Assign") }
                        }
                    }
                }
            }
        }

        item { SectionHeader("Assigned Subject Teachers ($selectedClass)", "${assignments.count { it.className == selectedClass }} mapped") }
        items(assignments.filter { it.className == selectedClass }, key = { "${it.teacherEmail}_${it.subjectName}" }) { a ->
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${a.subjectName} -> ${a.teacherName}", style = MaterialTheme.typography.titleSmall)
                        Text(a.teacherEmail, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    StatusBadge(if (a.isSubmitted) "Submitted" else "Open", if (a.isSubmitted) BadgeTone.EMERALD else BadgeTone.SAFFRON)
                }
            }
        }

        item { SectionHeader("Recent Exam Engine Audit Trail", "${auditLogs.size} events") }
        items(auditLogs.take(25), key = { it.id }) { log ->
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${log.actorName} (${log.actorRole}) · ${log.className}", style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
                    Text(log.actionSummary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
