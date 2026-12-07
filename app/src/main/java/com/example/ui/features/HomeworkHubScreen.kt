package com.example.ui.features

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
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
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.utils.AcademicLogic
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeworkHubScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val students by viewModel.students.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()
    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }

    var search by remember { mutableStateOf("") }
    var subjectFilter by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val canManage = profile.role != UserRole.STUDENT

    val filtered = remember(homework, search, subjectFilter, linked, profile.role) {
        homework.filter { hw ->
            val roleOk = if (profile.role == UserRole.STUDENT && linked != null) hw.className == linked.className else true
            val subOk = subjectFilter == "All" || hw.subject.equals(subjectFilter, true)
            val qOk = search.isBlank() || hw.title.contains(search, true) || hw.description.contains(search, true)
            roleOk && subOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search homework or chapter...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                if (canManage) {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.height(52.dp).testTag("homework_add_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Assign")
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(selected = subjectFilter == "All", onClick = { subjectFilter = "All" }, label = { Text("All") })
                SchoolConstants.SUBJECTS_LIST.forEach { s ->
                    FilterChip(selected = subjectFilter == s, onClick = { subjectFilter = s }, label = { Text(s) })
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = "No Homework Found",
                    subtitle = if (canManage) "Assign homework with optional photo or PDF worksheet." else "No homework posted for your class yet.",
                    actionLabel = if (canManage) "Assign Homework" else null,
                    onAction = if (canManage) ({ showCreateDialog = true }) else null,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { hw ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(hw.subject, BadgeTone.INDIGO)
                                    StatusBadge("${hw.className}-${hw.section}", BadgeTone.SAFFRON)
                                }
                                Text("Due ${hw.dueDate}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                            Text(hw.title, style = MaterialTheme.typography.titleMedium)
                            if (hw.description.isNotBlank()) {
                                Text(hw.description, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            if (hw.attachments.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    hw.attachments.forEach { att ->
                                        AssistChip(
                                            onClick = {
                                                val path = att.storagePath
                                                if (!path.isNullOrBlank()) {
                                                    scope.launch {
                                                        runCatching { viewModel.repo.getSignedAttachmentUrl(path) }
                                                            .onSuccess { url ->
                                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                            }
                                                            .onFailure {
                                                                viewModel.notifyUser("Attachment Error", it.message ?: "", isError = true)
                                                            }
                                                    }
                                                }
                                            },
                                            leadingIcon = { Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text("${att.name} (${att.size})") },
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("By ${hw.teacherName} · ${hw.assignedDate}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                if (canManage) {
                                    IconButton(
                                        onClick = { viewModel.deleteHomework(hw.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete homework", tint = cs.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateHomeworkDialog(
            defaultClass = profile.assignedClass ?: "Class 10",
            onDismiss = { showCreateDialog = false },
            onSubmit = { title, desc, cls, sec, sub, due, attachment ->
                viewModel.addHomework(title, desc, cls, sec, sub, due, attachment)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun CreateHomeworkDialog(
    defaultClass: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, Triple<String, ByteArray, String>?) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var cls by remember { mutableStateOf(defaultClass) }
    var sec by remember { mutableStateOf("A") }
    var subject by remember { mutableStateOf("Mathematics") }
    var dueDate by remember {
        mutableStateOf(SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(System.currentTimeMillis() + 86400000L * 2)))
    }
    var attachment by remember { mutableStateOf<Triple<String, ByteArray, String>?>(null) }

    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                attachment = Triple("worksheet_${System.currentTimeMillis()}.jpg", bytes, "image/jpeg")
            }
        }
    }

    val pickDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
            } ?: "worksheet.pdf"
            val mime = context.contentResolver.getType(uri) ?: "application/pdf"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                attachment = Triple(name, bytes, mime)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Class Homework") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Homework Title *") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Instructions / Questions") }, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sec, onValueChange = { sec = it }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        pickImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text("Attach Photo")
                    }
                    OutlinedButton(onClick = {
                        pickDocLauncher.launch(arrayOf("application/pdf", "image/*"))
                    }) {
                        Text("Attach PDF")
                    }
                }
                attachment?.let {
                    StatusBadge("Attached: ${it.first}", BadgeTone.EMERALD)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSubmit(title, desc, cls, sec, subject, dueDate, attachment)
                }
            }) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
