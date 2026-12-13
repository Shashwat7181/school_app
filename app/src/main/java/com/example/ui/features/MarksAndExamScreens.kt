package com.example.ui.features

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.utils.ExportManager

@Composable
fun MarksAndReportCardScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val marksRows by viewModel.marksRows.collectAsStateWithLifecycle()
    val selectedTerm by viewModel.selectedMarksTerm.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()

    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }
    var reportCardStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val stu = reportCardStudent ?: linked
        if (uri != null && stu != null) {
            val stuMarks = marksRows.filter { it.studentId == stu.id }
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ExportManager.writeReportCardPdf(out, stu, stuMarks, selectedTerm, activeSession)
                }
            }.onSuccess {
                viewModel.notifyUser("Report Card PDF Saved", "${stu.name} ($selectedTerm)")
            }.onFailure {
                viewModel.notifyUser("PDF Export Failed", it.message ?: "", isError = true)
            }
        }
    }

    if (profile.role == UserRole.STUDENT) {
        val stuMarks = remember(marksRows, linked) {
            if (linked == null) emptyList() else marksRows.filter { it.studentId == linked.id }
        }
        val ranks = remember(marksRows) { AcademicLogic.computeStudentRanks(marksRows) }
        val myRank = linked?.let { ranks[it.id] }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchoolConstants.EXAM_TERMS.forEach { term ->
                        FilterChip(
                            selected = selectedTerm == term,
                            onClick = { viewModel.selectMarksTerm(term) },
                            label = { Text(term) },
                        )
                    }
                }
            }
            if (linked != null && myRank != null) {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = cs.primaryContainer) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFFDF9))
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SaraswatiCrestImage(
                                        contentDescription = SchoolConstants.SCHOOL_NAME,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Column {
                                    Text("Aggregate (${selectedTerm})", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${myRank.totalMarks.toInt()} / ${myRank.maxMarks.toInt()} · ${myRank.percentage}% · Grade ${myRank.grade}",
                                        style = MaterialTheme.typography.bodyMedium.merge(MonoDataStyle),
                                    )
                                }
                            }
                            Button(onClick = {
                                reportCardStudent = linked
                                savePdfLauncher.launch("${linked.name.replace(' ', '_')}_Report_Card.pdf")
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF")
                            }
                        }
                    }
                }
            }
            if (stuMarks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.WorkspacePremium,
                        title = "No Marks Recorded for $selectedTerm",
                        subtitle = "Marks uploaded by teachers will appear here automatically.",
                    )
                }
            } else {
                items(stuMarks, key = { "${it.studentId}_${it.subject}" }) { row ->
                    val sum = AcademicLogic.calculateMarksSummary(row.theoryMarks, row.practicalMarks, row.maxTheory, row.maxPractical)
                    Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.subject, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Theory ${row.theoryMarks}/${row.maxTheory} · Practical ${row.practicalMarks}/${row.maxPractical}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                            }
                            StatusBadge("${sum.total}/${sum.maxTotal.toInt()} · ${sum.grade}", BadgeTone.EMERALD)
                        }
                    }
                }
            }
        }
        return
    }

    var selectedClass by remember { mutableStateOf(profile.assignedClass ?: "Class 10") }
    var selectedSection by remember { mutableStateOf("A") }
    var selectedSubject by remember { mutableStateOf("Mathematics") }

    val classStudents = remember(students, selectedClass, selectedSection) {
        students.filter { it.className == selectedClass && it.section == selectedSection }
    }
    val ranks = remember(marksRows) { AcademicLogic.computeStudentRanks(marksRows) }

    val theoryEdits = remember { mutableStateMapOf<String, String>() }
    val practicalEdits = remember { mutableStateMapOf<String, String>() }

    LaunchedEffect(classStudents, selectedSubject, selectedTerm, marksRows) {
        theoryEdits.clear()
        practicalEdits.clear()
        classStudents.forEach { stu ->
            val existing = marksRows.firstOrNull {
                it.studentId == stu.id && it.subject.equals(selectedSubject, true) && it.examTerm == selectedTerm
            }
            theoryEdits[stu.id] = existing?.theoryMarks?.toString() ?: ""
            practicalEdits[stu.id] = existing?.practicalMarks?.toString() ?: ""
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = cs.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchoolConstants.EXAM_TERMS.forEach { term ->
                        FilterChip(selected = selectedTerm == term, onClick = { viewModel.selectMarksTerm(term) }, label = { Text(term) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchoolConstants.CLASSES_LIST.forEach { cls ->
                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicLogic.getSubjectsForClass(selectedClass).forEach { sub ->
                        FilterChip(selected = selectedSubject == sub, onClick = { selectedSubject = sub }, label = { Text(sub) })
                    }
                }
                Button(
                    onClick = {
                        val batch = classStudents.map { stu ->
                            MarksEntryRow(
                                studentId = stu.id,
                                rollNo = stu.rollNo,
                                studentName = stu.name,
                                className = stu.className,
                                section = stu.section,
                                subject = selectedSubject,
                                examTerm = selectedTerm,
                                theoryMarks = theoryEdits[stu.id]?.toDoubleOrNull() ?: 0.0,
                                practicalMarks = practicalEdits[stu.id]?.toDoubleOrNull() ?: 0.0,
                            )
                        }
                        if (batch.isNotEmpty()) viewModel.saveMarksBatch(batch, selectedSubject, selectedTerm)
                    },
                    enabled = classStudents.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("marks_save_button"),
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save $selectedSubject Marks ($selectedTerm)")
                }
            }
        }

        if (classStudents.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.WorkspacePremium,
                    title = "No Students in $selectedClass-$selectedSection",
                    subtitle = "Switch class or add students first.",
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(classStudents, key = { it.id }) { stu ->
                    val th = theoryEdits[stu.id]?.toDoubleOrNull() ?: 0.0
                    val pr = practicalEdits[stu.id]?.toDoubleOrNull() ?: 0.0
                    val summary = AcademicLogic.calculateMarksSummary(th, pr)
                    val rank = ranks[stu.id]

                    Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${stu.rollNo}. ${stu.name}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        rank?.let { "Overall: ${it.percentage}% · Rank #${it.rank}" } ?: "Subject Grade: ${summary.grade}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText,
                                    )
                                }
                                TextButton(onClick = {
                                    reportCardStudent = stu
                                    savePdfLauncher.launch("${stu.name.replace(' ', '_')}_Report_Card.pdf")
                                }) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("PDF")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = theoryEdits[stu.id].orEmpty(),
                                    onValueChange = { theoryEdits[stu.id] = it },
                                    label = { Text("Theory /80") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = practicalEdits[stu.id].orEmpty(),
                                    onValueChange = { practicalEdits[stu.id] = it },
                                    label = { Text("Practical /20") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusBadge(summary.grade, BadgeTone.INDIGO, modifier = Modifier.align(Alignment.CenterVertically))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExamEngineScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    ExamEngineStudioScreen(viewModel = viewModel, profile = profile)
}
