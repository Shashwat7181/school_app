package com.example.ui.features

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.utils.AcademicLogic
import com.example.utils.ExamEngineLogic

@Composable
fun ExamEngineStudioScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val sessionYear = remember(activeSession) { activeSession.removePrefix("Session ").trim().ifBlank { "2026-27" } }
    val students by viewModel.students.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val schemes by viewModel.classExamSchemes.collectAsStateWithLifecycle()
    val ledger by viewModel.termLedger.collectAsStateWithLifecycle()
    val publishSettings by viewModel.publishSettings.collectAsStateWithLifecycle()
    val evalMeta by viewModel.studentEvalMeta.collectAsStateWithLifecycle()
    val assignments by viewModel.teacherAssignments.collectAsStateWithLifecycle()
    val auditLogs by viewModel.examAuditLogs.collectAsStateWithLifecycle()

    var selectedClass by remember { mutableStateOf(profile.assignedClass ?: "Class 10") }
    var selectedTerm by remember { mutableStateOf("Half Yearly") }
    var selectedTab by remember { mutableIntStateOf(if (profile.role == UserRole.STUDENT) 3 else 0) }
    var enteredPin by remember { mutableStateOf("") }

    val tier = remember(profile.role, profile.assignedClass, selectedClass) {
        ExamEngineLogic.resolveExamHierarchyTier(profile.role, profile.assignedClass, selectedClass)
    }

    val termSchemes = remember(schemes, sessionYear, selectedClass, selectedTerm) {
        ExamEngineLogic.resolveTermSchemes(schemes, sessionYear, selectedClass, selectedTerm)
    }
    var selectedSubject by remember(termSchemes) { mutableStateOf(termSchemes.firstOrNull()?.subjectName ?: "Hindi") }
    if (termSchemes.none { it.subjectName == selectedSubject } && termSchemes.isNotEmpty()) {
        selectedSubject = termSchemes.first().subjectName
    }

    val publishSetting = remember(publishSettings, sessionYear, selectedClass, selectedTerm) {
        publishSettings.firstOrNull {
            it.sessionYear == sessionYear && it.className == selectedClass && it.examTerm == selectedTerm
        } ?: ExamPublishSettingRecord(sessionYear = sessionYear, className = selectedClass, examTerm = selectedTerm)
    }

    val classStudents = remember(students, selectedClass) {
        AcademicLogic.sortStudentsNumerically(students.filter { it.className == selectedClass })
    }

    val tabs = remember(tier) {
        if (tier == ExamHierarchyTier.STUDENT) {
            listOf(3 to "Pragati Patra")
        } else {
            listOf(
                0 to "Ank Vivaran Patra",
                1 to "Dhadha Broadsheet",
                2 to "Evaluation Meta",
                3 to "Pragati Patra",
                4 to "3-Tier Control",
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = cs.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SARASWATI Exam Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Role: ${tier.name.replace('_', ' ')} · Stage: ${publishSetting.workflowStage} (${publishSetting.resultStatus})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                        )
                    }
                    StatusBadge(
                        if (publishSetting.isLocked) "Locked" else publishSetting.resultStatus,
                        if (publishSetting.isLocked) BadgeTone.ROSE else if (publishSetting.workflowStage == "8_PUBLISHED") BadgeTone.EMERALD else BadgeTone.INDIGO,
                    )
                }

                if (tier != ExamHierarchyTier.STUDENT) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SchoolConstants.CLASSES_LIST.forEach { cls ->
                            FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SchoolConstants.EXAM_TERMS.forEach { term ->
                            FilterChip(selected = selectedTerm == term, onClick = { selectedTerm = term }, label = { Text(term) })
                        }
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tabs.forEach { (idx, label) ->
                        FilterChip(selected = selectedTab == idx, onClick = { selectedTab = idx }, label = { Text(label) })
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> AnkVivaranPatraTab(
                viewModel = viewModel,
                tier = tier,
                sessionYear = sessionYear,
                selectedClass = selectedClass,
                selectedTerm = selectedTerm,
                termSchemes = termSchemes,
                selectedSubject = selectedSubject,
                onSelectSubject = { selectedSubject = it },
                classStudents = classStudents,
                ledger = ledger,
                publishSetting = publishSetting,
                assignments = assignments,
                profile = profile,
                enteredPin = enteredPin,
                onPinChange = { enteredPin = it },
            )
            1 -> DhadhaBroadsheetTab(
                viewModel = viewModel,
                tier = tier,
                sessionYear = sessionYear,
                selectedClass = selectedClass,
                selectedTerm = selectedTerm,
                classStudents = classStudents,
                schemes = schemes,
                ledger = ledger,
                publishSetting = publishSetting,
            )
            2 -> EvaluationMetaTab(
                viewModel = viewModel,
                tier = tier,
                sessionYear = sessionYear,
                selectedClass = selectedClass,
                classStudents = classStudents,
                evalMeta = evalMeta,
            )
            3 -> CumulativePragatiPatraTab(
                viewModel = viewModel,
                tier = tier,
                profile = profile,
                sessionYear = sessionYear,
                selectedClass = selectedClass,
                classStudents = classStudents,
                allStudents = students,
                schemes = schemes,
                ledger = ledger,
                evalMeta = evalMeta,
                publishSetting = publishSetting,
            )
            4 -> ThreeTierControlTab(
                viewModel = viewModel,
                tier = tier,
                sessionYear = sessionYear,
                selectedClass = selectedClass,
                selectedTerm = selectedTerm,
                selectedSubject = selectedSubject,
                termSchemes = termSchemes,
                publishSetting = publishSetting,
                assignments = assignments,
                profiles = profiles,
                auditLogs = auditLogs,
            )
        }
    }
}

@Composable
private fun AnkVivaranPatraTab(
    viewModel: MainViewModel,
    tier: ExamHierarchyTier,
    sessionYear: String,
    selectedClass: String,
    selectedTerm: String,
    termSchemes: List<ClassExamSchemeRecord>,
    selectedSubject: String,
    onSelectSubject: (String) -> Unit,
    classStudents: List<StudentRecord>,
    ledger: List<TermLedgerEntryRecord>,
    publishSetting: ExamPublishSettingRecord,
    assignments: List<TeacherSubjectAssignmentRecord>,
    profile: RoleProfile,
    enteredPin: String,
    onPinChange: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val activeScheme = termSchemes.firstOrNull { it.subjectName == selectedSubject }
        ?: ClassExamSchemeRecord(sessionYear = sessionYear, className = selectedClass, examTerm = selectedTerm, subjectName = selectedSubject, maxWritten = 70.0, maxOral = 0.0, maxPractical = 30.0, includeInTotal = true, displayOrder = 1)

    val (assignedToTeacher, assignedOtherName, subjectSubmitted) = remember(tier, profile.email, selectedClass, selectedSubject, assignments) {
        ExamEngineLogic.checkSubjectTeacherAssignment(tier, profile.email, selectedClass, selectedSubject, assignments)
    }

    val (canEdit, lockReason) = ExamEngineLogic.canEditExamData(
        tier = tier,
        isLocked = publishSetting.isLocked,
        schemePin = activeScheme.teacherPin,
        enteredPin = enteredPin,
        workflowStage = publishSetting.workflowStage,
        principalObjectionNote = publishSetting.principalObjectionNote,
        subjectName = selectedSubject,
        availableSubjects = termSchemes.map { it.subjectName },
        subjectSubmitted = subjectSubmitted,
        assignedToTeacher = assignedToTeacher,
        assignedToOtherName = assignedOtherName,
    )

    val writtenEdits = remember { mutableStateMapOf<String, String>() }
    val oralEdits = remember { mutableStateMapOf<String, String>() }
    val practicalEdits = remember { mutableStateMapOf<String, String>() }
    val graceEdits = remember { mutableStateMapOf<String, String>() }
    val absentEdits = remember { mutableStateMapOf<String, Boolean>() }
    val suppEdits = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(classStudents, selectedClass, selectedTerm, selectedSubject, ledger) {
        writtenEdits.clear(); oralEdits.clear(); practicalEdits.clear(); graceEdits.clear(); absentEdits.clear(); suppEdits.clear()
        classStudents.forEach { stu ->
            val norm = ExamEngineLogic.normalizeRoll(stu.rollNo)
            val row = ledger.firstOrNull {
                it.sessionYear == sessionYear && it.className == selectedClass && it.examTerm == selectedTerm &&
                    it.subjectName.equals(selectedSubject, true) && ExamEngineLogic.normalizeRoll(it.studentRollNo) == norm
            }
            writtenEdits[stu.id] = row?.writtenMarks?.takeIf { it > 0 }?.toString() ?: ""
            oralEdits[stu.id] = row?.oralMarks?.takeIf { it > 0 }?.toString() ?: ""
            practicalEdits[stu.id] = row?.practicalMarks?.takeIf { it > 0 }?.toString() ?: ""
            graceEdits[stu.id] = row?.graceMarks?.takeIf { it > 0 }?.toString() ?: ""
            absentEdits[stu.id] = row?.isAbsent ?: false
            suppEdits[stu.id] = row?.isSupplementary ?: false
        }
    }

    var showSchemeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                termSchemes.forEach { sc ->
                    FilterChip(
                        selected = sc.subjectName == selectedSubject,
                        onClick = { onSelectSubject(sc.subjectName) },
                        label = { Text(sc.subjectName) },
                    )
                }
            }
        }

        item {
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Max: W ${activeScheme.maxWritten.toInt()} · O ${activeScheme.maxOral.toInt()} · P ${activeScheme.maxPractical.toInt()}",
                            style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle),
                        )
                        if (tier == ExamHierarchyTier.PRINCIPAL || tier == ExamHierarchyTier.CLASS_TEACHER) {
                            OutlinedButton(onClick = { showSchemeDialog = true }, modifier = Modifier.height(40.dp)) {
                                Text("Edit Max")
                            }
                        }
                    }
                    if (!activeScheme.teacherPin.isNullOrBlank() && tier == ExamHierarchyTier.SUBJECT_TEACHER) {
                        OutlinedTextField(
                            value = enteredPin,
                            onValueChange = onPinChange,
                            label = { Text("Enter 4-Digit Subject PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (!lockReason.isNullOrBlank()) {
                        StatusBadge(lockReason, BadgeTone.ROSE)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = canEdit && classStudents.isNotEmpty(),
                            onClick = {
                                val rows = classStudents.map { stu ->
                                    val ab = absentEdits[stu.id] == true
                                    val w = if (ab) 0.0 else writtenEdits[stu.id]?.toDoubleOrNull() ?: 0.0
                                    val o = if (ab) 0.0 else oralEdits[stu.id]?.toDoubleOrNull() ?: 0.0
                                    val p = if (ab) 0.0 else practicalEdits[stu.id]?.toDoubleOrNull() ?: 0.0
                                    val g = if (ab) 0.0 else graceEdits[stu.id]?.toDoubleOrNull() ?: 0.0
                                    TermLedgerEntryRecord(
                                        sessionYear = sessionYear,
                                        className = selectedClass,
                                        section = stu.section,
                                        examTerm = selectedTerm,
                                        studentRollNo = stu.rollNo,
                                        studentName = stu.name,
                                        subjectName = selectedSubject,
                                        writtenMarks = w.coerceIn(0.0, activeScheme.maxWritten),
                                        oralMarks = o.coerceIn(0.0, activeScheme.maxOral),
                                        practicalMarks = p.coerceIn(0.0, activeScheme.maxPractical),
                                        graceMarks = g.coerceAtLeast(0.0),
                                        isSupplementary = suppEdits[stu.id] == true,
                                        totalMarks = w + o + p + g,
                                        isAbsent = ab,
                                    )
                                }
                                viewModel.saveTermLedgerBatch(rows, selectedClass, selectedTerm, selectedSubject)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("exam_save_ledger_button"),
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Marks")
                        }
                        if (tier == ExamHierarchyTier.SUBJECT_TEACHER && assignedToTeacher && !subjectSubmitted) {
                            FilledTonalButton(
                                onClick = { viewModel.submitTeacherSubject(selectedClass, selectedSubject, true) },
                                modifier = Modifier.height(48.dp),
                            ) { Text("Lock & Submit") }
                        }
                    }
                }
            }
        }

        items(classStudents, key = { it.id }) { stu ->
            val ab = absentEdits[stu.id] == true
            val supp = suppEdits[stu.id] == true
            val total = if (ab) 0.0 else (writtenEdits[stu.id]?.toDoubleOrNull() ?: 0.0) +
                (oralEdits[stu.id]?.toDoubleOrNull() ?: 0.0) +
                (practicalEdits[stu.id]?.toDoubleOrNull() ?: 0.0) +
                (graceEdits[stu.id]?.toDoubleOrNull() ?: 0.0)

            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${stu.rollNo}. ${stu.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(selected = ab, enabled = canEdit, onClick = { absentEdits[stu.id] = !ab }, label = { Text("AB") })
                            FilterChip(selected = supp, enabled = canEdit, onClick = { suppEdits[stu.id] = !supp }, label = { Text("Supp") })
                            StatusBadge(if (ab) "AB" else "$total", if (ab) BadgeTone.ROSE else BadgeTone.INDIGO)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = writtenEdits[stu.id].orEmpty(),
                            onValueChange = { writtenEdits[stu.id] = it },
                            enabled = canEdit && !ab,
                            label = { Text("W/${activeScheme.maxWritten.toInt()}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (activeScheme.maxOral > 0.0) {
                            OutlinedTextField(
                                value = oralEdits[stu.id].orEmpty(),
                                onValueChange = { oralEdits[stu.id] = it },
                                enabled = canEdit && !ab,
                                label = { Text("O/${activeScheme.maxOral.toInt()}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (activeScheme.maxPractical > 0.0) {
                            OutlinedTextField(
                                value = practicalEdits[stu.id].orEmpty(),
                                onValueChange = { practicalEdits[stu.id] = it },
                                enabled = canEdit && !ab,
                                label = { Text("P/${activeScheme.maxPractical.toInt()}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = graceEdits[stu.id].orEmpty(),
                            onValueChange = { graceEdits[stu.id] = it },
                            enabled = canEdit && !ab,
                            label = { Text("Grace") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                }
            }
        }
    }

    if (showSchemeDialog) {
        var mw by remember { mutableStateOf(activeScheme.maxWritten.toInt().toString()) }
        var mo by remember { mutableStateOf(activeScheme.maxOral.toInt().toString()) }
        var mp by remember { mutableStateOf(activeScheme.maxPractical.toInt().toString()) }
        var inc by remember { mutableStateOf(activeScheme.includeInTotal) }
        AlertDialog(
            onDismissRequest = { showSchemeDialog = false },
            title = { Text("Scheme: $selectedSubject ($selectedTerm)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = mw, onValueChange = { mw = it }, label = { Text("Max W") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mo, onValueChange = { mo = it }, label = { Text("Max O") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mp, onValueChange = { mp = it }, label = { Text("Max P") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = inc, onCheckedChange = { inc = it })
                        Text("Include in Aggregate / Division")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveExamScheme(
                        activeScheme.copy(
                            maxWritten = mw.toDoubleOrNull() ?: activeScheme.maxWritten,
                            maxOral = mo.toDoubleOrNull() ?: activeScheme.maxOral,
                            maxPractical = mp.toDoubleOrNull() ?: activeScheme.maxPractical,
                            includeInTotal = inc,
                        )
                    )
                    showSchemeDialog = false
                }) { Text("Save Scheme") }
            },
            dismissButton = { TextButton(onClick = { showSchemeDialog = false }) { Text("Cancel") } },
        )
    }
}
