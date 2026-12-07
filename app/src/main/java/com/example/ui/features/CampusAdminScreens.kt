package com.example.ui.features

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoMidnight
import com.example.ui.theme.LocalSaraswatiColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EventGalleryScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val gallery by viewModel.publicGallery.collectAsStateWithLifecycle()

    val canManage = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER
    var lightboxItem by remember { mutableStateOf<EventGalleryRecord?>(null) }
    var showUploadDialog by remember { mutableStateOf(false) }

    val itemsToShow = remember(gallery) { gallery.ifEmpty { SchoolConstants.GALLERY_MOMENTS_FALLBACK } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Campus Moments Gallery",
                subtitle = "${gallery.size} live Supabase photos (+ showcase fallback)",
                actionLabel = if (canManage) "+ Upload Photo" else null,
                onAction = if (canManage) ({ showUploadDialog = true }) else null,
            )
        }
        items(itemsToShow, key = { it.id }) { item ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.clickable { lightboxItem = item },
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(170.dp).background(IndigoMidnight)) {
                        if (item.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = item.imageUrl,
                                contentDescription = item.eventTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else if (item.localDrawableRes != null) {
                            Image(
                                painter = painterResource(item.localDrawableRes),
                                contentDescription = item.eventTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusBadge(item.category, BadgeTone.SAFFRON)
                            Spacer(Modifier.height(4.dp))
                            Text(item.eventTitle, style = MaterialTheme.typography.titleMedium)
                            Text("${item.eventDate} · ${item.description}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        if (canManage && item.localDrawableRes == null) {
                            IconButton(onClick = { viewModel.deleteGalleryPhoto(item.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete photo", tint = cs.error)
                            }
                        }
                    }
                }
            }
        }
    }

    lightboxItem?.let { GalleryLightboxDialog(item = it, onDismiss = { lightboxItem = null }) }

    if (showUploadDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Annual Function") }
        var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
        var desc by remember { mutableStateOf("") }
        var pickedBytes by remember { mutableStateOf<ByteArray?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                pickedBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }

        AlertDialog(
            onDismissRequest = { showUploadDialog = false },
            title = { Text("Upload Gallery Photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title *") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2)
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(if (pickedBytes == null) "Select Photo from Device" else "Photo Ready (${pickedBytes!!.size / 1024} KB)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val bytes = pickedBytes
                    if (title.isNotBlank() && bytes != null) {
                        viewModel.uploadGalleryImage(title, category, date, desc, bytes, "gallery.jpg", "image/jpeg")
                        showUploadDialog = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showUploadDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AdmissionInquiriesScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val inquiries by viewModel.inquiries.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SectionHeader("Admission Inquiries CRM", "${inquiries.size} submitted online via public website")
        }
        if (inquiries.isEmpty()) {
            item {
                EmptyStateCard(Icons.Default.ContactPhone, "No Admission Inquiries Yet", "Public admission inquiries submitted by parents sync here.")
            }
        } else {
            items(inquiries, key = { it.id }) { inq ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inq.studentName, style = MaterialTheme.typography.titleMedium)
                                Text("Class: ${inq.applyingClass} · Parent: ${inq.parentName}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(
                                inq.status,
                                when (inq.status) {
                                    "Admitted" -> BadgeTone.EMERALD
                                    "Visited" -> BadgeTone.INDIGO
                                    "Contacted" -> BadgeTone.SAFFRON
                                    else -> BadgeTone.ROSE
                                },
                            )
                        }
                        if (inq.previousSchool.isNotBlank()) {
                            Text("Prev School: ${inq.previousSchool}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${inq.phone}")))
                            }) { Text("Call ${inq.phone}") }
                            OutlinedButton(onClick = {
                                val d = inq.phone.filter { it.isDigit() }
                                val wa = if (d.length == 10) "91$d" else d
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa")))
                            }) { Text("WhatsApp") }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("New", "Contacted", "Visited", "Admitted").forEach { st ->
                                FilterChip(
                                    selected = inq.status == st,
                                    onClick = { viewModel.updateInquiryStatus(inq.id, st) },
                                    label = { Text(st) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuestionPaperStudioScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val savedPapers by viewModel.savedPapers.collectAsStateWithLifecycle()

    var examTitle by remember { mutableStateOf("Half Yearly Assessment") }
    var cls by remember { mutableStateOf(profile.assignedClass ?: "Class 10") }
    var subject by remember { mutableStateOf("Science") }
    var totalMarks by remember { mutableStateOf("40") }
    var duration by remember { mutableStateOf("90") }
    var difficulty by remember { mutableStateOf("Balanced CBSE") }
    var bilingual by remember { mutableStateOf(true) }
    var prompt by remember { mutableStateOf("Light Reflection, Chemical Equations & Life Processes") }
    var previewPaper by remember { mutableStateOf<GeneratedQuestionPaper?>(null) }
    var showAnswerKey by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader("Bilingual CBSE Question Paper Studio", "Generate, preview Answer Key & save to Supabase")
        }
        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examTitle, onValueChange = { examTitle = it }, label = { Text("Exam Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = totalMarks,
                            onValueChange = { totalMarks = it },
                            label = { Text("Marks") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = duration,
                            onValueChange = { duration = it },
                            label = { Text("Minutes") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Chapters / Blueprint Prompt") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = bilingual, onCheckedChange = { bilingual = it })
                            Spacer(Modifier.width(8.dp))
                            Text("Bilingual (English + हिंदी)")
                        }
                        Button(
                            onClick = {
                                viewModel.generateAndPreviewPaper(
                                    examTitle = examTitle,
                                    className = cls,
                                    subject = subject,
                                    totalMarks = totalMarks.toIntOrNull() ?: 40,
                                    durationMins = duration.toIntOrNull() ?: 90,
                                    difficulty = difficulty,
                                    bilingual = bilingual,
                                    prompt = prompt,
                                    onGenerated = { previewPaper = it },
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        ) { Text("Build Paper") }
                    }
                }
            }
        }

        previewPaper?.let { p ->
            item {
                Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.2.dp, cs.primary)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.examTitle} · ${p.className} (${p.subject})", style = MaterialTheme.typography.titleMedium)
                                Text("Max Marks: ${p.totalMarks} · ${p.durationLabel} · ${p.medium}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            TextButton(onClick = { showAnswerKey = !showAnswerKey }) {
                                Text(if (showAnswerKey) "Hide Key" else "Answer Key")
                            }
                        }
                        p.sections.forEach { sec ->
                            Text(sec.title, style = MaterialTheme.typography.titleSmall, color = cs.primary)
                            sec.questions.forEach { q ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Q${q.number}. ${q.textEn} [${q.marks}M]", style = MaterialTheme.typography.bodyMedium)
                                    if (!q.textHi.isNullOrBlank()) {
                                        Text(q.textHi, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    }
                                    if (showAnswerKey && !q.answerKey.isNullOrBlank()) {
                                        Text("Ans: ${q.answerKey}", style = MaterialTheme.typography.bodySmall, color = ext.emerald)
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { viewModel.savePaperToCloud(p, prompt) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Save to Supabase Paper Library") }
                    }
                }
            }
        }

        item { SectionHeader("Saved Paper Library", "${savedPapers.size} in Supabase") }
        items(savedPapers, key = { it.id }) { sp ->
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sp.paperCode} · ${sp.subject} (${sp.className})", style = MaterialTheme.typography.titleSmall)
                        Text("${sp.examTitle} · ${sp.totalMarks} Marks", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    TextButton(onClick = { previewPaper = sp.paper }) { Text("Open") }
                    IconButton(onClick = { viewModel.deleteSavedPaper(sp.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete paper", tint = cs.error)
                    }
                }
            }
        }
    }
}

@Composable
fun UserManagementScreen(viewModel: MainViewModel, profile: RoleProfile) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SectionHeader(
                title = "User Accounts & Faculty",
                subtitle = "${profiles.size} synced Supabase profiles",
                actionLabel = "+ Create Account",
                onAction = { showCreate = true },
            )
        }
        items(profiles, key = { it.id }) { u ->
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                            Text("${u.email} · ${u.departmentOrClass}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(u.role.shortLabel, BadgeTone.INDIGO)
                    }
                    if (u.role == UserRole.TEACHER) {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(onClick = { expanded = true }) {
                                Text("Class Teacher: ${u.assignedClass ?: "None"} ▾")
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                DropdownMenuItem(
                                    text = { Text("Unassigned") },
                                    onClick = { expanded = false; viewModel.assignClassTeacher(u.id, null) },
                                )
                                SchoolConstants.CLASSES_LIST.forEach { cls ->
                                    DropdownMenuItem(
                                        text = { Text(cls) },
                                        onClick = { expanded = false; viewModel.assignClassTeacher(u.id, cls) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        var dept by remember { mutableStateOf("Academic Faculty") }
        var role by remember { mutableStateOf(UserRole.TEACHER) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create School Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email *") }, singleLine = true)
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("Password (6+ chars) *") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department / Class") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(UserRole.TEACHER, UserRole.STUDENT, UserRole.DESIGNER).forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.shortLabel) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && email.isNotBlank() && pass.length >= 6) {
                        viewModel.createUserAccount(name, email, pass, role, dept)
                        showCreate = false
                    }
                }) { Text("Create in Supabase") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}
