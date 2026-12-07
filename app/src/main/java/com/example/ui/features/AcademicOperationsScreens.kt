package com.example.ui.features

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors

@Composable
fun SyllabusTrackerScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val topics by viewModel.syllabusTopics.collectAsStateWithLifecycle()

    var selectedClass by remember { mutableStateOf(profile.assignedClass ?: "Class 10") }
    var showAdd by remember { mutableStateOf(false) }
    val canEdit = profile.role != UserRole.STUDENT

    val filtered = remember(topics, selectedClass) { topics.filter { it.className == selectedClass } }
    val doneCount = filtered.count { it.status == "Completed" }
    val pct = if (filtered.isNotEmpty()) (doneCount * 100) / filtered.size else 0

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = cs.surface, tonalElevation = 1.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AnimatedProgressRing(pct / 100f, "$pct%", ext.emerald)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Syllabus Coverage · $selectedClass", style = MaterialTheme.typography.titleMedium)
                        Text("$doneCount of ${filtered.size} chapters completed", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    if (canEdit) {
                        Button(onClick = { showAdd = true }, colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep)) {
                            Text("+ Topic")
                        }
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SchoolConstants.CLASSES_LIST.forEach { cls ->
                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(Icons.Default.MenuBook, "No Syllabus Chapters", "Add chapters for $selectedClass to track NCERT completion.")
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { t ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.then(if (canEdit) Modifier.clickable { viewModel.cycleSyllabusStatus(t) } else Modifier),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ch. ${t.chapterNo}: ${t.chapterTitle}", style = MaterialTheme.typography.titleSmall)
                                Text("${t.subject} · Target: ${t.targetDate}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(
                                t.status,
                                when (t.status) {
                                    "Completed" -> BadgeTone.EMERALD
                                    "In Progress" -> BadgeTone.SAFFRON
                                    else -> BadgeTone.SLATE
                                },
                            )
                            if (canEdit) {
                                IconButton(onClick = { viewModel.deleteSyllabusTopic(t.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete topic", tint = cs.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var subject by remember { mutableStateOf("Mathematics") }
        var chNo by remember { mutableStateOf("1") }
        var chTitle by remember { mutableStateOf("") }
        var targetDate by remember { mutableStateOf("2026-08-30") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Syllabus Topic ($selectedClass)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(
                        value = chNo,
                        onValueChange = { chNo = it },
                        label = { Text("Chapter No") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(value = chTitle, onValueChange = { chTitle = it }, label = { Text("Chapter Title *") }, singleLine = true)
                    OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Target Date") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (chTitle.isNotBlank()) {
                        viewModel.addSyllabusTopic(selectedClass, subject, chNo.toIntOrNull() ?: 1, chTitle, targetDate)
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun TimetableProxyScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val slots by viewModel.timetables.collectAsStateWithLifecycle()
    val proxies by viewModel.proxies.collectAsStateWithLifecycle()

    var selectedDay by remember { mutableStateOf("Monday") }
    var selectedClass by remember { mutableStateOf(profile.assignedClass ?: "Class 10") }
    var showAddSlot by remember { mutableStateOf(false) }
    var showAssignProxy by remember { mutableStateOf(false) }

    val canManage = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER
    val filteredSlots = remember(slots, selectedDay, selectedClass) {
        slots.filter { it.dayOfWeek.equals(selectedDay, true) && it.className == selectedClass }
            .sortedBy { it.periodNumber }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Class Timetable & Proxy",
                subtitle = "$selectedClass · $selectedDay",
                actionLabel = if (canManage) "+ Slot" else null,
                onAction = if (canManage) ({ showAddSlot = true }) else null,
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SchoolConstants.DAYS_OF_WEEK.forEach { d ->
                    FilterChip(selected = selectedDay == d, onClick = { selectedDay = d }, label = { Text(d.take(3)) })
                }
            }
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SchoolConstants.CLASSES_LIST.forEach { c ->
                    FilterChip(selected = selectedClass == c, onClick = { selectedClass = c }, label = { Text(c) })
                }
            }
        }
        if (filteredSlots.isEmpty()) {
            item {
                EmptyStateCard(Icons.Default.Schedule, "No Periods on $selectedDay", "Slots added for $selectedClass on $selectedDay appear here.")
            }
        } else {
            items(filteredSlots, key = { it.id }) { s ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Period ${s.periodNumber} · ${s.subject}", style = MaterialTheme.typography.titleSmall)
                            Text("${s.startTime} - ${s.endTime} · ${s.teacherName}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge("P${s.periodNumber}", BadgeTone.INDIGO)
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Substitute / Proxy Arrangements",
                subtitle = "${proxies.size} logged",
                actionLabel = if (canManage) "+ Assign Proxy" else null,
                onAction = if (canManage) ({ showAssignProxy = true }) else null,
            )
        }
        items(proxies, key = { it.id }) { px ->
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${px.className} · Period ${px.periodNumber} (${px.subject})", style = MaterialTheme.typography.titleSmall)
                        Text("${px.proxyDate} · Absent: ${px.absentTeacherName} → ${px.substituteTeacherName}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    if (px.status != "Acknowledged" && profile.role != UserRole.STUDENT) {
                        TextButton(onClick = { viewModel.acknowledgeProxy(px.id) }) { Text("Acknowledge") }
                    } else {
                        StatusBadge(px.status, if (px.status == "Acknowledged") BadgeTone.EMERALD else BadgeTone.SAFFRON)
                    }
                }
            }
        }
    }

    if (showAddSlot) {
        var period by remember { mutableStateOf("1") }
        var start by remember { mutableStateOf("08:00") }
        var end by remember { mutableStateOf("08:40") }
        var subject by remember { mutableStateOf("Mathematics") }
        var teacher by remember { mutableStateOf(profile.userName) }
        AlertDialog(
            onDismissRequest = { showAddSlot = false },
            title = { Text("Add Timetable Slot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Period #") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher Name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addTimetableSlot(selectedClass, selectedDay, period.toIntOrNull() ?: 1, start, end, subject, teacher)
                    showAddSlot = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddSlot = false }) { Text("Cancel") } },
        )
    }

    if (showAssignProxy) {
        var date by remember { mutableStateOf("2026-04-20") }
        var period by remember { mutableStateOf("2") }
        var subject by remember { mutableStateOf("Science") }
        var absent by remember { mutableStateOf("") }
        var sub by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAssignProxy = false },
            title = { Text("Assign Proxy Teacher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true)
                    OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text("Period #") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = absent, onValueChange = { absent = it }, label = { Text("Absent Teacher *") }, singleLine = true)
                    OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("Substitute Teacher *") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (absent.isNotBlank() && sub.isNotBlank()) {
                        viewModel.assignProxy(date, selectedClass, period.toIntOrNull() ?: 1, subject, absent, sub)
                        showAssignProxy = false
                    }
                }) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showAssignProxy = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun LeaveApplicationScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val leaves by viewModel.leaves.collectAsStateWithLifecycle()

    var showApply by remember { mutableStateOf(false) }
    val canReview = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER || profile.role == UserRole.TEACHER

    val visibleLeaves = remember(leaves, profile) {
        when (profile.role) {
            UserRole.PRINCIPAL, UserRole.DESIGNER -> leaves
            UserRole.TEACHER -> leaves.filter {
                it.applicantEmail.equals(profile.email, true) ||
                    (it.applicantRole == "student" && (profile.assignedClass == null || it.className == profile.assignedClass))
            }
            UserRole.STUDENT -> leaves.filter { it.applicantEmail.equals(profile.email, true) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SectionHeader(
                title = "Leave Applications",
                subtitle = "${visibleLeaves.size} request(s)",
                actionLabel = "+ Apply Leave",
                onAction = { showApply = true },
            )
        }
        if (visibleLeaves.isEmpty()) {
            item {
                EmptyStateCard(Icons.Default.EventBusy, "No Leave Requests", "Submit a leave application with dates and reason.")
            }
        } else {
            items(visibleLeaves, key = { it.id }) { lv ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${lv.applicantName} (${lv.className})", style = MaterialTheme.typography.titleSmall)
                            StatusBadge(
                                lv.status,
                                when (lv.status) {
                                    "Approved" -> BadgeTone.EMERALD
                                    "Rejected" -> BadgeTone.ROSE
                                    else -> BadgeTone.SAFFRON
                                },
                            )
                        }
                        Text("${lv.fromDate} → ${lv.toDate}", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                        Text(lv.reason, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        if (canReview && lv.status == "Pending" && !lv.applicantEmail.equals(profile.email, true)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { viewModel.reviewLeave(lv.id, "Approved") }) { Text("Approve") }
                                OutlinedButton(onClick = { viewModel.reviewLeave(lv.id, "Rejected") }) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showApply) {
        var fromDate by remember { mutableStateOf("2026-04-22") }
        var toDate by remember { mutableStateOf("2026-04-23") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showApply = false },
            title = { Text("Apply for Leave") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fromDate, onValueChange = { fromDate = it }, label = { Text("From Date") }, singleLine = true)
                    OutlinedTextField(value = toDate, onValueChange = { toDate = it }, label = { Text("To Date") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason *") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (reason.isNotBlank()) {
                        viewModel.submitLeave(fromDate, toDate, reason)
                        showApply = false
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showApply = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun EventsCalendarScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val events by viewModel.events.collectAsStateWithLifecycle()
    val canManage = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SectionHeader(
                title = "School Calendar & Events",
                subtitle = "${events.size} upcoming & scheduled",
                actionLabel = if (canManage) "+ Add Event" else null,
                onAction = if (canManage) ({ showAdd = true }) else null,
            )
        }
        if (events.isEmpty()) {
            item { EmptyStateCard(Icons.Default.Event, "No Scheduled Events", "School holidays, PTMs, and annual functions appear here.") }
        } else {
            items(events, key = { it.id }) { ev ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                            Text("${ev.date} · ${ev.category}", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            if (ev.description.isNotBlank()) Text(ev.description, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        if (canManage) {
                            IconButton(onClick = { viewModel.deleteEvent(ev.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete event", tint = cs.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("2026-05-15") }
        var cat by remember { mutableStateOf("Academic") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Schedule Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title *") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Details") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addEvent(title, date, cat, desc)
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun TransportScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val routes by viewModel.transportRoutes.collectAsStateWithLifecycle()
    val canManage = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SectionHeader(
                title = "School Bus Routes & Stops",
                subtitle = "${routes.size} route(s)",
                actionLabel = if (canManage) "+ Add Route" else null,
                onAction = if (canManage) ({ showAdd = true }) else null,
            )
        }
        if (routes.isEmpty()) {
            item { EmptyStateCard(Icons.Default.DirectionsBus, "No Transport Routes", "Bus routes, drivers, and stop timings appear here.") }
        } else {
            items(routes, key = { it.id }) { rt ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${rt.routeName} (${rt.vehicleNumber})", style = MaterialTheme.typography.titleMedium)
                            StatusBadge(rt.status, if (rt.status == "Active") BadgeTone.EMERALD else BadgeTone.SAFFRON)
                        }
                        Text("Driver: ${rt.driverName} · Morning: ${rt.morningTime} | Drop: ${rt.afternoonTime}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        if (rt.pickupStops.isNotEmpty()) {
                            Text("Stops: ${rt.pickupStops.joinToString(" → ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                if (rt.driverPhone.isNotBlank()) {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${rt.driverPhone}")))
                                }
                            }) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Call Driver")
                            }
                            if (canManage) {
                                TextButton(onClick = {
                                    val next = if (rt.status == "Active") "Maintenance" else "Active"
                                    viewModel.updateTransportStatus(rt.id, next)
                                }) { Text("Toggle Status") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var vehicle by remember { mutableStateOf("") }
        var driver by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var stops by remember { mutableStateOf("") }
        var morning by remember { mutableStateOf("07:00 AM") }
        var afternoon by remember { mutableStateOf("02:15 PM") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Transport Route") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Route Name *") }, singleLine = true)
                    OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("Bus Number *") }, singleLine = true)
                    OutlinedTextField(value = driver, onValueChange = { driver = it }, label = { Text("Driver Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Driver Phone") }, singleLine = true)
                    OutlinedTextField(value = stops, onValueChange = { stops = it }, label = { Text("Pickup Stops (comma separated)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = morning, onValueChange = { morning = it }, label = { Text("Morning") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = afternoon, onValueChange = { afternoon = it }, label = { Text("Drop") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && vehicle.isNotBlank()) {
                        viewModel.addTransportRoute(name, vehicle, driver, phone, stops, morning, afternoon)
                        showAdd = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}
