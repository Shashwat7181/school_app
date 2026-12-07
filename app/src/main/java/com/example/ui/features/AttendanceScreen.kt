package com.example.ui.features

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.utils.AcademicLogic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AttendanceScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()

    if (profile.role == UserRole.STUDENT) {
        val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }
        val myRows = remember(attendance, linked) {
            if (linked == null) emptyList() else attendance.filter { it.studentId == linked.id }
        }
        val presentDays = myRows.count { it.status == "Present" || it.status == "Late" }
        val pct = if (myRows.isNotEmpty()) (presentDays * 100) / myRows.size else (linked?.attendancePct?.toInt() ?: 0)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AnimatedProgressRing(pct / 100f, "$pct%", ext.emerald)
                        Column {
                            Text(linked?.name ?: profile.userName, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${presentDays} present out of ${myRows.size} recorded days",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                    }
                }
            }
            if (myRows.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.FactCheck,
                        title = "No Daily Attendance Logged",
                        subtitle = "Attendance entries saved by your Class Teacher will appear here.",
                    )
                }
            } else {
                items(myRows, key = { it.id }) { r ->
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
                            Text(r.attendanceDate, style = MaterialTheme.typography.titleSmall)
                            StatusBadge(
                                r.status,
                                when (r.status) {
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
        return
    }

    var selectedClass by remember { mutableStateOf(profile.assignedClass ?: "Class 10") }
    var selectedSection by remember { mutableStateOf("A") }
    var selectedDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }

    val classStudents = remember(students, selectedClass, selectedSection) {
        students.filter { it.className == selectedClass && it.section == selectedSection }
    }

    val statusMap = remember { mutableStateMapOf<String, String>() }
    var showQuickScan by remember { mutableStateOf(false) }

    LaunchedEffect(selectedClass, selectedSection, selectedDate, classStudents, attendance) {
        statusMap.clear()
        classStudents.forEach { stu ->
            val existing = attendance.firstOrNull {
                it.studentId == stu.id && it.attendanceDate == selectedDate
            }
            statusMap[stu.id] = existing?.status ?: "Present"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = cs.surface, tonalElevation = 1.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SchoolConstants.CLASSES_LIST.forEach { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = cls },
                            label = { Text(cls) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SchoolConstants.SECTIONS_LIST.forEach { sec ->
                        FilterChip(
                            selected = selectedSection == sec,
                            onClick = { selectedSection = sec },
                            label = { Text("Sec $sec") },
                        )
                    }
                    OutlinedTextField(
                        value = selectedDate,
                        onValueChange = { selectedDate = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { classStudents.forEach { statusMap[it.id] = "Present" } },
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("All Present")
                    }
                    OutlinedButton(
                        onClick = { showQuickScan = true },
                        modifier = Modifier.height(48.dp).testTag("attendance_quick_checkin_button"),
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("QR Check-In")
                    }
                    Button(
                        onClick = {
                            val batch = classStudents.map { stu ->
                                AttendanceRecord(
                                    id = "${stu.id}_$selectedDate",
                                    studentId = stu.id,
                                    attendanceDate = selectedDate,
                                    className = selectedClass,
                                    section = selectedSection,
                                    status = statusMap[stu.id] ?: "Present",
                                )
                            }
                            if (batch.isNotEmpty()) {
                                viewModel.saveAttendance(batch, selectedDate, selectedClass, selectedSection)
                            }
                        },
                        enabled = classStudents.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("attendance_save_button"),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Batch")
                    }
                }
            }
        }

        if (classStudents.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.FactCheck,
                    title = "No Students in $selectedClass-$selectedSection",
                    subtitle = "Select another class/section or enroll students in Student Directory.",
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(classStudents, key = { it.id }) { stu ->
                    val currentStatus = statusMap[stu.id] ?: "Present"
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${stu.rollNo}. ${stu.name}", style = MaterialTheme.typography.titleSmall)
                                Text("Adm: ${stu.admissionNo}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("Present" to "P", "Absent" to "A", "Late" to "L").forEach { (st, code) ->
                                    val active = currentStatus == st
                                    FilledTonalIconToggleButton(
                                        checked = active,
                                        onCheckedChange = { statusMap[stu.id] = st },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Text(code)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickScan) {
        var qrInput by remember { mutableStateOf("") }
        var markLate by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showQuickScan = false },
            title = { Text("Quick QR / Roll Check-In") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter QR payload (VID:/ROLL:/ADM:) or student Admission / Roll No:")
                    OutlinedTextField(
                        value = qrInput,
                        onValueChange = { qrInput = it },
                        label = { Text("e.g. ROLL:10 or SSVM-2026-001") },
                        singleLine = true,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = markLate, onCheckedChange = { markLate = it })
                        Text("Mark as Late arrival (instead of Present)")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = qrInput.isNotBlank(),
                    onClick = {
                        val token = qrInput.trim()
                            .removePrefix("VID:")
                            .removePrefix("ROLL:")
                            .removePrefix("ADM:")
                            .trim()
                        val matched = students.firstOrNull {
                            it.admissionNo.equals(token, true) ||
                                (it.className == selectedClass && it.rollNo.equals(token, true)) ||
                                it.id.equals(token, true)
                        }
                        if (matched != null) {
                            val st = if (markLate) "Late" else "Present"
                            statusMap[matched.id] = st
                            viewModel.saveAttendance(
                                listOf(
                                    AttendanceRecord(
                                        id = "${matched.id}_$selectedDate",
                                        studentId = matched.id,
                                        attendanceDate = selectedDate,
                                        className = matched.className,
                                        section = matched.section,
                                        status = st,
                                    )
                                ),
                                selectedDate,
                                matched.className,
                                matched.section,
                            )
                            qrInput = ""
                        } else {
                            viewModel.notifyUser("Student Not Found", "No student matched \"$token\".", isError = true)
                        }
                    },
                ) { Text("Mark & Sync") }
            },
            dismissButton = { TextButton(onClick = { showQuickScan = false }) { Text("Close") } },
        )
    }
}
