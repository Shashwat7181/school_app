package com.example.ui.features

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.RoleProfile
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.utils.BiometricHelper
import com.example.utils.ExportManager

@Composable
fun ExportScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
    onSignedOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingMutationCount.collectAsStateWithLifecycle()
    val lastSyncLabel by viewModel.lastSyncLabel.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()

    val students by viewModel.students.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val marksRows by viewModel.marksRows.collectAsStateWithLifecycle()
    val feeTransactions by viewModel.feeTransactions.collectAsStateWithLifecycle()
    val feeRecords by viewModel.feeRecords.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val homework by viewModel.homework.collectAsStateWithLifecycle()

    var pendingCsvPayload by remember { mutableStateOf<String?>(null) }

    val saveCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val payload = pendingCsvPayload
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
            }.onSuccess {
                viewModel.notifyUser("CSV Exported", "Saved successfully.")
            }.onFailure {
                viewModel.notifyUser("CSV Export Failed", it.message ?: "", isError = true)
            }
        }
    }

    val saveSummaryPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ExportManager.writeSchoolSummaryPdf(out, students, notices, homework, activeSession)
                }
            }.onSuccess {
                viewModel.notifyUser("PDF Executive Summary Saved", activeSession)
            }.onFailure {
                viewModel.notifyUser("PDF Failed", it.message ?: "", isError = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader("Export PDF / CSV & Device Security", "Manage offline cache, biometrics, theme, and reports")
        }

        // Cloud Sync & Offline Queue
        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Supabase Cloud Sync", style = MaterialTheme.typography.titleMedium)
                            Text("Status: $lastSyncLabel · Pending offline queue: $pendingCount", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(if (pendingCount == 0) "In Sync" else "$pendingCount Queued", if (pendingCount == 0) BadgeTone.EMERALD else BadgeTone.SAFFRON)
                    }
                    Button(
                        onClick = { viewModel.syncPortalData(quiet = false) },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.fillMaxWidth().testTag("export_sync_now_button"),
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sync Now with Supabase")
                    }
                }
            }
        }

        // Security & Preferences
        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("App Security & Preferences", style = MaterialTheme.typography.titleMedium)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dark Mode (Night Study)", style = MaterialTheme.typography.titleSmall)
                            Text("Reduce eye strain across public site & ERP", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        Switch(checked = isDarkMode, onCheckedChange = { viewModel.toggleDarkMode() }, modifier = Modifier.testTag("settings_dark_switch"))
                    }

                    HorizontalDivider(color = ext.cardBorder)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric App Lock", style = MaterialTheme.typography.titleSmall)
                            Text("Require fingerprint / device PIN on launch", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { wantEnable ->
                                val activity = context as? FragmentActivity
                                if (wantEnable && activity != null && BiometricHelper.canAuthenticate(activity)) {
                                    BiometricHelper.authenticate(
                                        activity = activity,
                                        title = "Confirm Biometric Lock",
                                        subtitle = "Verify fingerprint or screen lock to enable",
                                        onSuccess = { viewModel.setBiometricEnabled(true) },
                                        onError = { msg -> viewModel.notifyUser("Biometric Cancelled", msg, isError = true) },
                                    )
                                } else {
                                    viewModel.setBiometricEnabled(wantEnable)
                                }
                            },
                            modifier = Modifier.testTag("settings_biometric_switch"),
                        )
                    }

                    HorizontalDivider(color = ext.cardBorder)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Push Alert Notifications", style = MaterialTheme.typography.titleSmall)
                            Text("Show device notifications for unread school alerts", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                            modifier = Modifier.testTag("settings_notifications_switch"),
                        )
                    }
                }
            }
        }

        // PDF & CSV Exports
        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Export School Data (PDF / CSV)", style = MaterialTheme.typography.titleMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { saveSummaryPdfLauncher.launch("saraswati_executive_summary.pdf") },
                            modifier = Modifier.weight(1f).testTag("export_pdf_summary_button"),
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF Summary")
                        }
                        OutlinedButton(
                            onClick = {
                                ExportManager.shareFile(context, "saraswati_executive_summary.pdf", "application/pdf") { out ->
                                    ExportManager.writeSchoolSummaryPdf(out, students, notices, homework, activeSession)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                    }

                    listOf(
                        Triple("Students Directory CSV", "saraswati_students.csv", ExportManager.buildStudentsCsv(students)),
                        Triple("Attendance Register CSV", "saraswati_attendance.csv", ExportManager.buildAttendanceCsv(attendance, students)),
                        Triple("Marks Register CSV", "saraswati_marks.csv", ExportManager.buildMarksCsv(marksRows)),
                        Triple("Fee Transactions CSV", "saraswati_fees.csv", ExportManager.buildFeesCsv(feeTransactions, feeRecords)),
                    ).forEach { (title, fileName, csv) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = {
                                    pendingCsvPayload = csv
                                    saveCsvLauncher.launch(fileName)
                                }) { Text("Save") }
                                TextButton(onClick = {
                                    ExportManager.shareFile(context, fileName, "text/csv") { it.write(csv.toByteArray()) }
                                }) { Text("Share") }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = { viewModel.openOnboardingTour() },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_quick_tour_button"),
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Replay App Quick Tour")
                }

                OutlinedButton(
                    onClick = { viewModel.signOut(onSignedOut) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out (${profile.userName})")
                }
            }
        }
    }
}
