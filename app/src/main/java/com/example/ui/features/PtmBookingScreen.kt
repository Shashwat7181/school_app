/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.features

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.PtmSlotRecord
import com.example.model.RoleProfile
import com.example.model.SchoolConstants
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSaraswatiColors
import com.example.utils.AcademicLogic

@Composable
fun PtmBookingScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val slots by viewModel.ptmSlots.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()

    val isStaff = profile.role != UserRole.STUDENT
    val linkedStudent = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }

    var statusFilter by remember { mutableStateOf("All") }
    var showCreateSlotDialog by remember { mutableStateOf(false) }
    var bookingTarget by remember { mutableStateOf<PtmSlotRecord?>(null) }
    var completeTarget by remember { mutableStateOf<PtmSlotRecord?>(null) }

    val visibleSlots = remember(slots, statusFilter) {
        if (statusFilter == "All") slots else slots.filter { it.status.equals(statusFilter, ignoreCase = true) }
    }

    val availableCount = remember(slots) { slots.count { it.status == "Available" } }
    val bookedCount = remember(slots) { slots.count { it.status == "Booked" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd)))
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("PARENT–TEACHER MEET", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold, fontWeight = FontWeight.Bold)
                        Text("PTM Slot Booking & Notes", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "$availableCount open slots · $bookedCount scheduled meetings",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    if (isStaff) {
                        Button(
                            onClick = { showCreateSlotDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("ptm_add_slot_button"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Slot", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All", "Available", "Booked", "Completed").forEach { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = status },
                        label = { Text(status) },
                        modifier = Modifier.testTag("ptm_filter_${status.lowercase()}"),
                    )
                }
            }
        }

        if (visibleSlots.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.EventAvailable,
                    title = "No PTM Slots in Filter",
                    subtitle = "Switch filters or ask class teacher to publish new PTM time windows.",
                )
            }
        } else {
            items(visibleSlots, key = { it.id }) { slot ->
                val tone = when (slot.status) {
                    "Available" -> BadgeTone.EMERALD
                    "Booked" -> BadgeTone.SAFFRON
                    "Completed" -> BadgeTone.INDIGO
                    else -> BadgeTone.SLATE
                }
                val isMyBooking = slot.studentEmail.equals(profile.email, ignoreCase = true) ||
                    (linkedStudent != null && slot.studentName.equals(linkedStudent.name, ignoreCase = true))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("ptm_card_${slot.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot.timeSlot, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${slot.ptmDate} · ${slot.className} · ${slot.teacherName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.mutedText,
                                )
                            }
                            StatusBadge(slot.status, tone)
                        }

                        if (!slot.tokenCode.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatusBadge("Token: ${slot.tokenCode}", BadgeTone.INDIGO)
                                Text(
                                    "Student: ${slot.studentName ?: ""} (Parent: ${slot.parentName ?: ""})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (slot.parentTopic.isNotBlank()) {
                            Text("Topic: ${slot.parentTopic}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        if (slot.teacherNotes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ext.subtleSurface,
                                border = BorderStroke(1.dp, ext.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Default.Notes, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                                    Text(
                                        "Teacher Remarks: ${slot.teacherNotes}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (slot.status == "Available" && !isStaff) {
                                Button(
                                    onClick = { bookingTarget = slot },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("ptm_book_${slot.id}"),
                                ) {
                                    Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Book Slot")
                                }
                            }
                            if (slot.status == "Booked" && isStaff) {
                                Button(
                                    onClick = { completeTarget = slot },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("ptm_complete_${slot.id}"),
                                ) {
                                    Icon(Icons.Default.TaskAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Notes & Complete")
                                }
                            }
                            if (slot.status == "Booked" && (isStaff || isMyBooking)) {
                                OutlinedButton(
                                    onClick = { viewModel.cancelPtmSlot(slot.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("ptm_cancel_${slot.id}"),
                                ) {
                                    Text("Cancel")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSlotDialog) {
        var ptmDate by remember { mutableStateOf("2026-12-20") }
        var timeSlot by remember { mutableStateOf("11:00 AM – 11:20 AM") }
        var className by remember { mutableStateOf(profile.assignedClass ?: "Class 10") }
        var teacherName by remember { mutableStateOf(profile.userName) }

        AlertDialog(
            onDismissRequest = { showCreateSlotDialog = false },
            title = { Text("Publish PTM Time Slot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ptmDate, onValueChange = { ptmDate = it }, label = { Text("PTM Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = timeSlot, onValueChange = { timeSlot = it }, label = { Text("Time Window") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SchoolConstants.CLASSES_LIST.takeLast(8).forEach { cls ->
                            FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                        }
                    }
                    OutlinedTextField(value = teacherName, onValueChange = { teacherName = it }, label = { Text("Teacher Name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createPtmSlot(ptmDate, timeSlot, className, teacherName)
                    showCreateSlotDialog = false
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreateSlotDialog = false }) { Text("Cancel") } },
        )
    }

    bookingTarget?.let { target ->
        var studentName by remember(target.id) { mutableStateOf(linkedStudent?.name ?: profile.userName) }
        var parentName by remember(target.id) { mutableStateOf(linkedStudent?.guardianName ?: "") }
        var topic by remember(target.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { bookingTarget = null },
            title = { Text("Book PTM Slot · ${target.tokenCode ?: target.timeSlot}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.ptmDate} · ${target.timeSlot} (${target.teacherName})", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Name") }, singleLine = true)
                    OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent / Guardian Name") }, singleLine = true)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Discussion Topic") }, placeholder = { Text("e.g. Exam progress & attendance") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.bookPtmSlot(target.id, studentName, parentName, topic)
                    bookingTarget = null
                }) { Text("Confirm Booking") }
            },
            dismissButton = { TextButton(onClick = { bookingTarget = null }) { Text("Cancel") } },
        )
    }

    completeTarget?.let { target ->
        var notes by remember(target.id) { mutableStateOf(target.teacherNotes) }
        AlertDialog(
            onDismissRequest = { completeTarget = null },
            title = { Text("PTM Meeting Remarks") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${target.studentName ?: ""} · Token ${target.tokenCode ?: ""}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Discussion Summary & Action Plan") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.completePtmSlot(target.id, notes)
                    completeTarget = null
                }) { Text("Save & Complete") }
            },
            dismissButton = { TextButton(onClick = { completeTarget = null }) { Text("Cancel") } },
        )
    }
}
