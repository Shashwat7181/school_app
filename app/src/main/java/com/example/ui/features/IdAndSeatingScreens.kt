package com.example.ui.features

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.AcademicLogic

@Composable
fun IdAndAdmitCardsScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val students by viewModel.students.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }

    var selectedClass by remember { mutableStateOf("All") }
    var cardMode by remember { mutableIntStateOf(0) }

    val list = remember(students, profile.role, linked, selectedClass) {
        if (profile.role == UserRole.STUDENT && linked != null) listOf(linked)
        else if (selectedClass == "All") students
        else students.filter { it.className == selectedClass }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TabRow(selectedTabIndex = cardMode) {
                Tab(selected = cardMode == 0, onClick = { cardMode = 0 }, text = { Text("Digital ID Cards") })
                Tab(selected = cardMode == 1, onClick = { cardMode = 1 }, text = { Text("Exam Admit Cards") })
            }
            if (profile.role != UserRole.STUDENT) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedClass == "All", onClick = { selectedClass = "All" }, label = { Text("All") })
                    SchoolConstants.CLASSES_LIST.forEach { cls ->
                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                    }
                }
            }
        }

        if (list.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(Icons.Default.Badge, "No Student Cards", "Sync student records from Supabase to view ID & Admit Cards.")
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(list, key = { it.id }) { s ->
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = cs.surface,
                        border = BorderStroke(1.2.dp, ext.cardBorder),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.horizontalGradient(listOf(IndigoMidnight, IndigoDeep)))
                                    .padding(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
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
                                            Text(SchoolConstants.SCHOOL_NAME, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text(
                                                if (cardMode == 0) "STUDENT IDENTITY CARD · $activeSession" else "EXAMINATION ADMIT CARD · $activeSession",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SaffronGold,
                                            )
                                        }
                                    }
                                    StatusBadge(s.house, BadgeTone.SAFFRON)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(cs.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(s.rollNo, style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle), color = cs.primary)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(s.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${s.className}-${s.section} · Adm: ${s.admissionNo}", style = MaterialTheme.typography.bodySmall)
                                    Text("Guardian: ${s.guardianName} · ${s.mobile}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    if (cardMode == 1) {
                                        Text("Eligibility: Verified · Center: SSVM Musafirkhana", style = MaterialTheme.typography.labelSmall, color = ext.emerald)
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

@Composable
fun ExamSeatingScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val plans by viewModel.seatingPlans.collectAsStateWithLifecycle()
    val canManage = profile.role != UserRole.STUDENT
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionHeader("Exam Seating Planner", "${plans.size} room plan(s) synced from Supabase")
                }
                if (canManage) {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Generate Plan")
                    }
                }
            }
        }
        if (plans.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.EventSeat,
                    title = "No Seating Plans Synced",
                    subtitle = "Room bench matrices created in `exam_seating_plans` will appear here.",
                )
            }
        } else {
            items(plans, key = { it.id }) { plan ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${plan.examName} · Room ${plan.roomNumber}", style = MaterialTheme.typography.titleMedium)
                                Text("${plan.examDate} · ${plan.classA} + ${plan.classB}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge("${plan.seatingMatrix.size} Benches", BadgeTone.INDIGO)
                                if (canManage) {
                                    IconButton(onClick = { viewModel.deleteSeatingPlan(plan.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Plan", tint = cs.error)
                                    }
                                }
                            }
                        }
                        plan.seatingMatrix.take(8).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("B${pair.benchNo} L: ${pair.leftRoll} ${pair.leftName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Text("R: ${pair.rightRoll} ${pair.rightName}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var examName by remember { mutableStateOf("Half Yearly Exam 2026") }
        var examDate by remember { mutableStateOf("2026-10-12") }
        var roomNo by remember { mutableStateOf("Room 101") }
        var classA by remember { mutableStateOf("Class 10") }
        var classB by remember { mutableStateOf("Class 9") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Generate Zigzag Seating Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Exam Title") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = roomNo, onValueChange = { roomNo = it }, label = { Text("Room No") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = classA, onValueChange = { classA = it }, label = { Text("Left Seat Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = classB, onValueChange = { classB = it }, label = { Text("Right Seat Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = examName.isNotBlank() && roomNo.isNotBlank(),
                    onClick = {
                        viewModel.createZigzagSeatingPlan(examName, examDate, roomNo, classA, classB)
                        showCreateDialog = false
                    },
                ) { Text("Generate Matrix") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } },
        )
    }
}
