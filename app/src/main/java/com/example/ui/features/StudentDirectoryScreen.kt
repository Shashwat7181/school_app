package com.example.ui.features

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.LocalSaraswatiColors
import com.example.utils.AcademicLogic
import com.example.utils.ExportManager

@Composable
fun StudentDirectoryScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val archivedStudents by viewModel.archivedStudents.collectAsStateWithLifecycle()
    val feeRecords by viewModel.feeRecords.collectAsStateWithLifecycle()
    val feeAccounts by viewModel.feeAccounts.collectAsStateWithLifecycle()
    val feeStructures by viewModel.feeStructures.collectAsStateWithLifecycle()
    val feeTransactions by viewModel.feeTransactions.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val marksRows by viewModel.marksRows.collectAsStateWithLifecycle()
    val biometricPunches by viewModel.biometricPunches.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()

    var search by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf(profile.assignedClass ?: "All") }
    var showArchive by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var tcConfirmStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var inspectingStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val canEdit = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER || profile.role == UserRole.TEACHER

    val importCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                if (text.isNotBlank()) viewModel.importStudentsFromCsv(text)
            }.onFailure {
                viewModel.notifyUser("Import Failed", it.message ?: "Unable to read CSV", isError = true)
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(ExportManager.buildStudentsCsv(students).toByteArray())
                }
            }.onSuccess {
                viewModel.notifyUser("Students CSV Exported", "Saved to selected folder.")
            }.onFailure {
                viewModel.notifyUser("Export Error", it.message ?: "", isError = true)
            }
        }
    }

    val sourceList = if (showArchive) archivedStudents else students
    val filtered = remember(sourceList, search, selectedClass) {
        sourceList.filter { s ->
            val clsOk = selectedClass == "All" || s.className == selectedClass
            val q = search.trim()
            val qOk = q.isBlank() || s.name.contains(q, true) || s.rollNo.contains(q, true) ||
                s.admissionNo.contains(q, true) || s.guardianName.contains(q, true)
            clsOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search name, roll, adm no, parent...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("students_search_input"),
                )
                if (canEdit) {
                    FilledTonalIconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.size(48.dp).testTag("students_add_button"),
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "Enroll student")
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedClass == "All",
                    onClick = { selectedClass = "All" },
                    label = { Text("All (${students.size})") },
                )
                SchoolConstants.CLASSES_LIST.forEach { cls ->
                    FilterChip(
                        selected = selectedClass == cls,
                        onClick = { selectedClass = cls },
                        label = { Text(cls) },
                    )
                }
            }

            if (canEdit) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER) {
                        FilterChip(selected = !showArchive, onClick = { showArchive = false }, label = { Text("Active (${students.size})") })
                        FilterChip(selected = showArchive, onClick = { showArchive = true }, label = { Text("TC Archive (${archivedStudents.size})") })
                    }
                    OutlinedButton(
                        onClick = { importCsvLauncher.launch(arrayOf("text/*", "text/csv")) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import CSV")
                    }
                    OutlinedButton(
                        onClick = { exportCsvLauncher.launch("saraswati_students.csv") },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = "No Students Match Filter",
                    subtitle = "Sync with Supabase or enroll a new student into this class.",
                    actionLabel = if (canEdit) "Enroll Student" else null,
                    onAction = if (canEdit) ({ showAddDialog = true }) else null,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { s ->
                    val feeInfo = remember(s, feeRecords, feeAccounts, feeStructures) {
                        AcademicLogic.computeDynamicStudentFeeStatus(s, feeRecords, feeAccounts, feeStructures)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.clickable(enabled = !showArchive) { inspectingStudent = s },
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${s.rollNo}. ${s.name}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${s.className}-${s.section} · Adm: ${s.admissionNo} · House: ${s.house}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText,
                                    )
                                }
                                StatusBadge(
                                    label = if (feeInfo.second > 0) "${feeInfo.first} (${AcademicLogic.formatInr(feeInfo.second)})" else feeInfo.first,
                                    tone = when (feeInfo.first) {
                                        "Paid" -> BadgeTone.EMERALD
                                        "Partial" -> BadgeTone.SAFFRON
                                        else -> BadgeTone.ROSE
                                    },
                                )
                            }
                            Text("Guardian: ${s.guardianName} · ${s.mobile}", style = MaterialTheme.typography.bodySmall)
                            if (s.email.isNotBlank() && s.generatedPassword.isNotBlank()) {
                                Text(
                                    "Portal Login: ${s.email} · Pass: ${s.generatedPassword}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.primary,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (showArchive) {
                                    Button(
                                        onClick = { viewModel.restoreArchivedStudent(s.id, s.name) },
                                        modifier = Modifier.height(44.dp),
                                    ) {
                                        Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Restore to Active")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            if (s.mobile.isNotBlank()) {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${s.mobile}")))
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val digits = s.mobile.filter { it.isDigit() }
                                            if (digits.length >= 10) {
                                                val waNum = if (digits.length == 10) "91$digits" else digits
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNum"))
                                                )
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("WhatsApp")
                                    }
                                    FilledTonalButton(
                                        onClick = { inspectingStudent = s },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text("360°")
                                    }
                                    if (canEdit) {
                                        TextButton(onClick = { editingStudent = s }) { Text("Edit") }
                                        if (profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER) {
                                            TextButton(
                                                onClick = { tcConfirmStudent = s },
                                                colors = ButtonDefaults.textButtonColors(contentColor = cs.error),
                                            ) {
                                                Text("Issue TC")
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

    if (showAddDialog) {
        EnrollStudentDialog(
            defaultClass = if (selectedClass != "All") selectedClass else "Class 10",
            onDismiss = { showAddDialog = false },
            onSave = { adm, roll, name, cls, sec, guard, mob, house, addr ->
                viewModel.addStudent(adm, roll, name, cls, sec, guard, mob, house, addr)
                showAddDialog = false
            },
        )
    }

    editingStudent?.let { stu ->
        EditStudentDialog(
            student = stu,
            onDismiss = { editingStudent = null },
            onSave = { name, roll, cls, sec, guard, mob, feeStatus, house ->
                viewModel.updateStudent(stu.id, name, roll, cls, sec, guard, mob, feeStatus, house)
                editingStudent = null
            },
        )
    }

    tcConfirmStudent?.let { stu ->
        AlertDialog(
            onDismissRequest = { tcConfirmStudent = null },
            title = { Text("Issue Transfer Certificate?") },
            text = { Text("Mark ${stu.name} (${stu.admissionNo}) as TC Issued and move from active class roster?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.issueStudentTc(stu.id, stu.name)
                        tcConfirmStudent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                ) { Text("Confirm Issue TC") }
            },
            dismissButton = { TextButton(onClick = { tcConfirmStudent = null }) { Text("Cancel") } },
        )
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
private fun EnrollStudentDialog(
    defaultClass: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String) -> Unit,
) {
    var adm by remember { mutableStateOf("") }
    var roll by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var cls by remember { mutableStateOf(defaultClass) }
    var sec by remember { mutableStateOf("A") }
    var guardian by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var house by remember { mutableStateOf("Nalanda") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enroll New Student") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll No *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = adm, onValueChange = { adm = it }, label = { Text("Adm No") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sec, onValueChange = { sec = it }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Guardian / Father *") }, singleLine = true)
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile *") }, singleLine = true)
                OutlinedTextField(value = house, onValueChange = { house = it }, label = { Text("House") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank() && roll.isNotBlank()) {
                    onSave(adm, roll, name, cls, sec, guardian, mobile, house, address)
                }
            }) { Text("Save to Supabase") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun EditStudentDialog(
    student: StudentRecord,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf(student.name) }
    var roll by remember { mutableStateOf(student.rollNo) }
    var cls by remember { mutableStateOf(student.className) }
    var sec by remember { mutableStateOf(student.section) }
    var guardian by remember { mutableStateOf(student.guardianName) }
    var mobile by remember { mutableStateOf(student.mobile) }
    var feeStatus by remember { mutableStateOf(student.feeStatus) }
    var house by remember { mutableStateOf(student.house) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = roll, onValueChange = { roll = it }, label = { Text("Roll No") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sec, onValueChange = { sec = it }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Guardian") }, singleLine = true)
                OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile") }, singleLine = true)
                OutlinedTextField(value = house, onValueChange = { house = it }, label = { Text("House") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Paid", "Partial", "Pending").forEach { st ->
                        FilterChip(selected = feeStatus == st, onClick = { feeStatus = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, roll, cls, sec, guardian, mobile, feeStatus, house) }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
