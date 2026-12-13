/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.features

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.enterprise.*
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.DocumentFileHelper
import kotlin.math.roundToInt

@Composable
fun QrMatrixCanvas(code: String, modifier: Modifier = Modifier, sizeDp: Int = 120) {
    val matrix = remember(code) { DocumentIntegrityEngine.generateQrMatrix(code) }
    val cs = MaterialTheme.colorScheme
    val fgColor = Color(0xFF0F172A)
    val bgColor = Color.White

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / matrix.size
            val cellH = size.height / matrix.size
            for (r in matrix.indices) {
                for (col in matrix[r].indices) {
                    if (matrix[r][col]) {
                        drawRect(
                            color = fgColor,
                            topLeft = Offset(col * cellW, r * cellH),
                            size = androidx.compose.ui.geometry.Size(cellW + 0.5f, cellH + 0.5f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PublicDocumentIntegrityVerifyCard(
    viewModel: MainViewModel?,
    pendingCodeFromLink: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var inputCode by remember { mutableStateOf(pendingCodeFromLink ?: "") }
    val busy = viewModel?.docVerifyBusy?.collectAsStateWithLifecycle()?.value ?: false
    val outcome = viewModel?.docVerifyOutcome?.collectAsStateWithLifecycle()?.value

    LaunchedEffect(pendingCodeFromLink) {
        if (!pendingCodeFromLink.isNullOrBlank()) {
            inputCode = pendingCodeFromLink
            viewModel?.verifyPublicDocumentCode(pendingCodeFromLink)
            viewModel?.consumePendingVerifyCode()
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.deepIndigo.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = ext.deepIndigo, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tamper-Proof Document Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Verify SHA-256 seal for Report Cards, TCs, Fee Receipts & Certificates", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = inputCode,
                    onValueChange = { inputCode = it },
                    placeholder = { Text("Enter code (e.g., SAR-RC-...) or URL") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("public_verify_input"),
                )
                Button(
                    onClick = { viewModel?.verifyPublicDocumentCode(inputCode) },
                    enabled = !busy && inputCode.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                    modifier = Modifier.height(52.dp).testTag("public_verify_button"),
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("Verify Seal", fontWeight = FontWeight.Bold)
                    }
                }
            }

            outcome?.let { out ->
                val isAuthentic = out.verdict == IntegrityVerdict.VERIFIED_AUTHENTIC
                val toneColor = if (isAuthentic) ext.emerald else cs.error
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isAuthentic) ext.emeraldContainer else cs.errorContainer,
                    border = BorderStroke(1.dp, toneColor),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isAuthentic && out.record != null) {
                            QrMatrixCanvas(code = out.record.verificationCode, sizeDp = 76)
                        } else {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = toneColor, modifier = Modifier.size(36.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isAuthentic) "VERIFIED AUTHENTIC" else "TAMPERED / MISMATCH",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = toneColor,
                            )
                            if (out.record != null) {
                                Text("${out.record.docType} · ${out.record.studentName} (${out.record.className})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("Code: ${out.record.verificationCode} · Issued ${out.record.issuedAtIso.take(10)}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                            }
                            Text(out.detailMessage, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineQueueAndConflictSheet(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val queued by viewModel.queuedOperations.collectAsStateWithLifecycle()
    val conflicts by viewModel.syncConflicts.collectAsStateWithLifecycle()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.background,
        modifier = Modifier.fillMaxHeight(0.9f).testTag("offline_queue_sheet"),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Offline Sync Queue & Conflicts", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("${queued.size} pending write(s) · ${conflicts.size} conflict(s) requiring review", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    Button(
                        onClick = { viewModel.autoReplayOfflineQueue(showNotification = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                        modifier = Modifier.testTag("replay_queue_button"),
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Replay Now")
                    }
                }
            }

            if (conflicts.isNotEmpty()) {
                item {
                    Text("SYNC CONFLICTS (REMOTE ROW UPDATED)", style = MaterialTheme.typography.labelMedium, color = cs.error, fontWeight = FontWeight.Bold)
                }
                items(conflicts, key = { it.operationId }) { conf ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.error),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(conf.summaryLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Table: ${conf.tableName} · Client Time: ${conf.clientUpdatedAtIso} vs Remote: ${conf.remoteUpdatedAtIso}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)

                            if (conf.diffRows.isNotEmpty()) {
                                Surface(shape = RoundedCornerShape(10.dp), color = cs.errorContainer.copy(alpha = 0.4f)) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        conf.diffRows.forEach { d ->
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(d.field, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                Text("Local: ${d.localValue} | Remote: ${d.remoteValue}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle))
                                            }
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.resolveSyncConflict(conf, ConflictResolutionChoice.KEEP_LOCAL) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ext.emerald),
                                    modifier = Modifier.weight(1f).testTag("conflict_keep_local_${conf.operationId}"),
                                ) {
                                    Text("Keep Local Override", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resolveSyncConflict(conf, ConflictResolutionChoice.KEEP_REMOTE) },
                                    modifier = Modifier.weight(1f).testTag("conflict_keep_remote_${conf.operationId}"),
                                ) {
                                    Text("Use Remote Version")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("QUEUED MUTATIONS (${queued.size})", style = MaterialTheme.typography.labelMedium, color = ext.mutedText, fontWeight = FontWeight.Bold)
            }

            if (queued.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.CloudDone,
                        title = "Offline Queue Is Empty",
                        subtitle = "All attendance, exam ledger, and fee updates are fully synced to Supabase.",
                    )
                }
            } else {
                items(queued, key = { it.operationId }) { q ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.summaryLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${q.tableName} · ${q.method} · ${q.clientUpdatedAtIso}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(q.status.name, BadgeTone.SAFFRON)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimeTravelSnapshotsScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val snapshots by viewModel.stateSnapshots.collectAsStateWithLifecycle()
    var expandedSnapshotId by remember { mutableStateOf<String?>(null) }

    val canAccess = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER

    if (!canAccess) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Default.Lock,
                title = "Restricted to Principal",
                subtitle = "Time-Travel State Snapshots & 1-Click Rollback require Principal credentials.",
            )
        }
        return
    }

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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ENTERPRISE ERP AUDIT", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold, fontWeight = FontWeight.Bold)
                    Text("Time-Travel Snapshots & 1-Click Rollback", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text("Review before/after JSON states of bulk operations and restore with 1 click.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        item {
            SectionHeader("State Snapshots (${snapshots.size})", "Captures prior to bulk marks, ledger sync, fee collection & promotions")
        }

        if (snapshots.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = "No Snapshots Recorded Yet",
                    subtitle = "Performing bulk marks saves, fee collections, or class promotions will capture roll-back snapshots automatically.",
                )
            }
        } else {
            items(snapshots, key = { it.snapshotId }) { snap ->
                val isExpanded = expandedSnapshotId == snap.snapshotId
                val isRestored = !snap.restoredAtIso.isNullOrBlank()
                val diffs = remember(snap.snapshotId, snap.beforeStateJson, snap.afterStateJson) {
                    SnapshotRollbackEngine.computeDiffPreview(snap.beforeStateJson, snap.afterStateJson)
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, if (isRestored) ext.saffron else ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("snapshot_card_${snap.snapshotId}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snap.summaryLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${snap.operationType} · ${snap.actorName} (${snap.actorRole}) · ${snap.createdAtIso}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(if (isRestored) "Restored" else "${snap.affectedCount} rows", if (isRestored) BadgeTone.SAFFRON else BadgeTone.INDIGO)
                        }

                        if (isExpanded) {
                            HorizontalDivider(color = ext.cardBorder)
                            Text("DIFF PREVIEW (${diffs.size} changes):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Surface(shape = RoundedCornerShape(10.dp), color = ext.subtleSurface) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    diffs.take(12).forEach { df ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${df.recordLabel} · ${df.field}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                            Text("${df.beforeValue} → ${df.afterValue}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle))
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { expandedSnapshotId = if (isExpanded) null else snap.snapshotId },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (isExpanded) "Hide Diff" else "Preview Diff (${diffs.size})")
                            }
                            Button(
                                onClick = { viewModel.restoreStateSnapshot(snap.snapshotId) },
                                colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                                modifier = Modifier.weight(1f).testTag("restore_snapshot_${snap.snapshotId}"),
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore State")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OmrScannerGraderScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val students by viewModel.students.collectAsStateWithLifecycle()
    val candidateStudents = remember(students) { students.ifEmpty { com.example.utils.AppReviewAuth.sampleStudents() } }

    var selectedStudent by remember { mutableStateOf(candidateStudents.firstOrNull()) }
    var questionCount by remember { mutableIntStateOf(20) }
    var subject by remember { mutableStateOf("Mathematics") }
    var examTerm by remember { mutableStateOf("Term 1") }
    var answerKey by remember { mutableStateOf(OmrScannerEngine.defaultAnswerKey(20)) }
    var scanResult by remember {
        mutableStateOf(
            OmrScannerEngine.evaluateBubbleDensities(
                densitiesPerQuestion = OmrScannerEngine.buildSyntheticDensities(20, answerKey),
                answerKey = answerKey,
                corners = OmrCornerSet(OmrPoint(48f, 56f), OmrPoint(752f, 56f), OmrPoint(48f, 1064f), OmrPoint(752f, 1064f)),
            )
        )
    }
    var sampleBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                val stream = context.contentResolver.openInputStream(uri)
                val bmp = android.graphics.BitmapFactory.decodeStream(stream)
                stream?.close()
                if (bmp != null) {
                    val res = OmrBitmapProcessor.gradeBitmap(bmp, questionCount, answerKey)
                    sampleBitmap = bmp
                    scanResult = res
                    viewModel.notifyUser("OMR Scanned & Graded", "${res.correctCount}/${res.questionCount} correct (${res.percentage}%)")
                }
            }.onFailure {
                viewModel.notifyUser("Scan Error", it.message ?: "Unable to grade OMR sheet photo.", isError = true)
            }
        }
    }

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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("AI-FREE OMR ENGINE", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold, fontWeight = FontWeight.Bold)
                    Text("Canvas Perspective OMR Sheet Grader", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text("Scan fiducial corner markers, warp perspective grid, and grade bubble fills instantly.", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Configure Scan Target", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(20, 30, 50).forEach { qc ->
                            FilterChip(
                                selected = questionCount == qc,
                                onClick = {
                                    questionCount = qc
                                    val newKey = OmrScannerEngine.defaultAnswerKey(qc)
                                    answerKey = newKey
                                    scanResult = OmrScannerEngine.evaluateBubbleDensities(
                                        OmrScannerEngine.buildSyntheticDensities(qc, newKey),
                                        newKey,
                                        scanResult.corners,
                                    )
                                },
                                label = { Text("$qc Questions") },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = examTerm,
                            onValueChange = { examTerm = it },
                            label = { Text("Exam Term") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text("Target Student:", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        candidateStudents.take(10).forEach { s ->
                            FilterChip(
                                selected = selectedStudent?.id == s.id,
                                onClick = { selectedStudent = s },
                                label = { Text("${s.name} (${s.className})") },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                            modifier = Modifier.weight(1f).testTag("omr_pick_photo_button"),
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick OMR Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                val bmp = OmrBitmapProcessor.generateSampleOmrBitmap(questionCount, answerKey)
                                val res = OmrBitmapProcessor.gradeBitmap(bmp, questionCount, answerKey)
                                sampleBitmap = bmp
                                scanResult = res
                                viewModel.notifyUser("Sample Sheet Generated", "${res.correctCount}/${res.questionCount} graded.")
                            },
                            modifier = Modifier.weight(1f).testTag("omr_sample_sheet_button"),
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate Sample Sheet")
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Grading Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Score: ${scanResult.correctCount}/${scanResult.questionCount} · ${scanResult.percentage}% · Uncertain: ${scanResult.uncertainCount}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        Button(
                            onClick = {
                                selectedStudent?.let { stu ->
                                    viewModel.exportOmrScoreToMarksGrid(stu, subject, examTerm, scanResult.totalScore, scanResult.maxScore.toInt())
                                }
                            },
                            enabled = selectedStudent != null,
                            colors = ButtonDefaults.buttonColors(containerColor = ext.emerald),
                            modifier = Modifier.testTag("omr_export_button"),
                        ) {
                            Text("Export to Marks Grid")
                        }
                    }

                    if (scanResult.uncertainCount > 0) {
                        Surface(shape = RoundedCornerShape(10.dp), color = cs.errorContainer.copy(alpha = 0.5f)) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = cs.error)
                                Text("${scanResult.uncertainCount} question(s) flagged for uncertain fill. Tap option chips below to manually review.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        scanResult.evaluations.forEach { ev ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (ev.isCorrect) ext.emeraldContainer.copy(alpha = 0.4f) else if (ev.isUncertain) ext.saffronContainer.copy(alpha = 0.4f) else cs.surfaceVariant.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, if (ev.isCorrect) ext.emerald else if (ev.isUncertain) ext.saffron else ext.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Q${ev.questionNumber} · Correct: ${OmrScannerEngine.OPTION_LABELS[ev.correctOption]}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (ev.isUncertain) {
                                            Text(ev.uncertainReason, style = MaterialTheme.typography.labelSmall, color = cs.error)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OmrScannerEngine.OPTION_LABELS.forEachIndexed { optIdx, lbl ->
                                            val isSelected = ev.selectedOption == optIdx
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    scanResult = OmrScannerEngine.overrideQuestionSelection(scanResult, ev.questionNumber, if (isSelected) null else optIdx)
                                                },
                                                label = { Text(lbl) },
                                            )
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
