package com.example.ui.features

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.utils.EnterpriseErpLogic

@Composable
fun BiometricRfidScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val devices by viewModel.biometricDevices.collectAsStateWithLifecycle()
    val bindings by viewModel.identityBindings.collectAsStateWithLifecycle()
    val punches by viewModel.biometricPunches.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val activeBranchId by viewModel.activeBranchId.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var punchCsv by remember { mutableStateOf("") }
    var showAddDevice by remember { mutableStateOf(false) }
    var showBindDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                "Biometric & RFID Gate Sync",
                "eSSL / ZKTeco punch ingestion (08:30 AM cutoff -> Present / Late in Supabase attendance)",
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedTab == 0, onClick = { selectedTab = 0 }, label = { Text("Sync Punches (${punches.size})") })
                FilterChip(selected = selectedTab == 1, onClick = { selectedTab = 1 }, label = { Text("Terminals (${devices.size})") })
                FilterChip(selected = selectedTab == 2, onClick = { selectedTab = 2 }, label = { Text("RFID Bindings (${bindings.size})") })
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Import Hardware Punch Log (CSV / TXT)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Columns: UID/Roll/AdmNo, YYYY-MM-DD HH:MM, IN|OUT, DEVICE_CODE", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            OutlinedTextField(
                                value = punchCsv,
                                onValueChange = { punchCsv = it },
                                label = { Text("e.g. 101, 2026-04-12 08:15, IN, ESSL-MAIN-01") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                enabled = punchCsv.isNotBlank(),
                                onClick = {
                                    viewModel.syncBiometricPunches(punchCsv)
                                    punchCsv = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("biometric_sync_button"),
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Parse & Sync to Attendance Table")
                            }
                        }
                    }
                }
                items(punches.take(50), key = { it.id }) { p ->
                    Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${p.holderName} (${p.classOrDept})", style = MaterialTheme.typography.titleSmall)
                                Text("${p.punchedAt} · ${p.direction} · ${p.deviceCode} (${p.credentialUsed})", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(
                                if (p.syncedToSupabase) "${p.attendanceStatus} · Synced" else p.attendanceStatus,
                                if (p.syncedToSupabase) BadgeTone.EMERALD else BadgeTone.SAFFRON,
                            )
                        }
                    }
                }
            }
            1 -> {
                item {
                    Button(
                        onClick = { showAddDevice = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Default.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Register Biometric / RFID Terminal")
                    }
                }
                items(devices, key = { it.id }) { d ->
                    Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${d.deviceCode} · ${d.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${d.vendor} · ${d.locationGate} · ${d.ipAddress}:${d.port}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(d.status, if (d.status == "Online") BadgeTone.EMERALD else BadgeTone.ROSE)
                        }
                    }
                }
            }
            else -> {
                item {
                    Button(
                        onClick = { showBindDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Default.Nfc, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bind Student RFID / Biometric ID")
                    }
                }
                items(bindings, key = { it.id }) { b ->
                    Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${b.holderName} (${b.classOrDept})", style = MaterialTheme.typography.titleSmall)
                                Text("RFID: ${b.rfidUid.ifBlank { "—" }} · Bio ID: ${b.biometricUserId.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle), color = ext.mutedText)
                            }
                            StatusBadge(b.holderType, BadgeTone.INDIGO)
                        }
                    }
                }
            }
        }
    }

    if (showAddDevice) {
        var code by remember { mutableStateOf("ESSL-NEW-03") }
        var name by remember { mutableStateOf("") }
        var gate by remember { mutableStateOf("East Wing Gate") }
        var ip by remember { mutableStateOf("192.168.1.205") }
        AlertDialog(
            onDismissRequest = { showAddDevice = false },
            title = { Text("Add Biometric Terminal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Device Code") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Terminal Name") }, singleLine = true)
                    OutlinedTextField(value = gate, onValueChange = { gate = it }, label = { Text("Location Gate") }, singleLine = true)
                    OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("LAN IP Address") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.saveBiometricDevice(
                            BiometricDevice(
                                id = "dev-${System.currentTimeMillis()}",
                                deviceCode = code.trim(),
                                name = name.trim(),
                                vendor = "eSSL / ZKTeco",
                                branchId = activeBranchId,
                                locationGate = gate.trim(),
                                ipAddress = ip.trim(),
                            )
                        )
                        showAddDevice = false
                    },
                ) { Text("Register") }
            },
            dismissButton = { TextButton(onClick = { showAddDevice = false }) { Text("Cancel") } },
        )
    }

    if (showBindDialog) {
        var selectedStu by remember { mutableStateOf(students.firstOrNull()) }
        var expanded by remember { mutableStateOf(false) }
        var rfid by remember { mutableStateOf("") }
        var bioId by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBindDialog = false },
            title = { Text("Bind RFID / Bio Credential") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedStu?.let { "${it.name} (${it.className}-${it.section})" } ?: "Select Student")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            students.take(35).forEach { s ->
                                DropdownMenuItem(text = { Text("${s.name} · Roll ${s.rollNo}") }, onClick = { selectedStu = s; expanded = false })
                            }
                        }
                    }
                    OutlinedTextField(value = rfid, onValueChange = { rfid = it }, label = { Text("RFID Card UID") }, singleLine = true)
                    OutlinedTextField(value = bioId, onValueChange = { bioId = it }, label = { Text("Biometric Enroll ID") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedStu != null && (rfid.isNotBlank() || bioId.isNotBlank()),
                    onClick = {
                        val s = selectedStu ?: return@Button
                        viewModel.saveIdentityBinding(
                            IdentityTokenBinding(
                                id = "bind-${s.id}",
                                holderType = "Student",
                                holderId = s.id,
                                holderName = s.name,
                                identifierLabel = s.admissionNo,
                                classOrDept = "${s.className}-${s.section}",
                                rfidUid = rfid.trim(),
                                biometricUserId = bioId.trim(),
                                branchId = activeBranchId,
                            )
                        )
                        showBindDialog = false
                    },
                ) { Text("Save Binding") }
            },
            dismissButton = { TextButton(onClick = { showBindDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun SecurityAuditScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val erpLogs by viewModel.securityAuditLogs.collectAsStateWithLifecycle()
    val examLogs by viewModel.examAuditLogs.collectAsStateWithLifecycle()

    val chainStatus = remember(erpLogs) { EnterpriseErpLogic.verifyAuditLogChain(erpLogs) }
    var moduleFilter by remember { mutableStateOf("All") }
    val modules = remember(erpLogs) { listOf("All") + erpLogs.map { it.module }.distinct() + listOf("Exam Engine") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SectionHeader("Security Audit & Tamper Ledger", "FNV-1a cryptographic hash chain across ERP & Exam events")
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (chainStatus.valid) cs.primaryContainer.copy(alpha = 0.28f) else cs.errorContainer,
                border = BorderStroke(1.dp, if (chainStatus.valid) ext.emerald else cs.error),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (chainStatus.valid) Icons.Default.VerifiedUser else Icons.Default.GppBad,
                        contentDescription = null,
                        tint = if (chainStatus.valid) ext.emerald else cs.error,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (chainStatus.valid) "Hash Chain Verified (${chainStatus.checkedCount} entries)" else "Chain Mismatch at ${chainStatus.brokenEntryId}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text("Every payroll, GST voucher, gateway settlement & branch mutation is linked.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                modules.distinct().forEach { mod ->
                    FilterChip(selected = moduleFilter == mod, onClick = { moduleFilter = mod }, label = { Text(mod) })
                }
            }
        }

        if (moduleFilter == "All" || moduleFilter == "Exam Engine") {
            items(examLogs.take(20), key = { "ex_${it.id}" }) { e ->
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${e.actorName} (${e.actorRole})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusBadge("Exam Engine · ${e.className}", BadgeTone.INDIGO)
                        }
                        Text(e.actionSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (moduleFilter != "Exam Engine") {
            val filteredErp = if (moduleFilter == "All") erpLogs else erpLogs.filter { it.module == moduleFilter }
            items(filteredErp.take(60), key = { it.id }) { a ->
                val tone = when (a.severity) {
                    "CRITICAL" -> BadgeTone.ROSE
                    "WARN" -> BadgeTone.SAFFRON
                    else -> BadgeTone.EMERALD
                }
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${a.action} · ${a.module}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusBadge(a.severity, tone)
                        }
                        Text(a.summary, style = MaterialTheme.typography.bodySmall)
                        Text("${a.actorName} (${a.actorRole}) · Hash ${a.entryHash.take(8)}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = ext.mutedText)
                    }
                }
            }
        }
    }
}

@Composable
fun SystemDocsScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val sections = listOf(
        "1. 3-Tier Exam Workflow & Dhadha Broadsheet" to "Subject Teachers enter marks inside Ank Vivaran Patra (optional 4-digit PIN gate) -> Submit Subject -> Class Teacher consolidates Dhadha Broadsheet, applies 1-click Grace suggestions, fills Attendance & Co-scholastic Evaluation, forwards to Principal -> Principal approves or returns targeted Subject Objections -> Class Teacher schedules or publishes Pragati Patra Live.",
        "2. Enterprise ERP & Supabase Sync" to "All core data (students, attendance, homework, fees, exam ledgers, publish settings, schemes, CMS overrides) reads and writes directly to Supabase tables mirrored offline in local Room SQLite with automatic offline mutation queueing.",
        "3. Accounting, Payroll & Gateway Settlement" to "Salary disbursements automatically post Payment vouchers; Online Gateway UTR reconciliation issues official Fee Ledger receipts and Receipt vouchers, linked by tamper-evident FNV hash chains.",
        "4. Biometric Gate Integration & Quick QR" to "Daily eSSL/ZKTeco punch CSV logs map RFID UIDs or Roll/Admission numbers with an 08:30 AM Present/Late cutoff directly into Supabase attendance.",
        "5. Visual Designer CMS & Lunar Festival Engine" to "School headlines, Sanskrit motto, official crest logo, and automatic lunar Panchang / National Indian festival themes sync across both web and mobile via site_cms_overrides.",
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionHeader("SARASWATI System Documentation", "Architecture, RBAC workflows & developer reference · ${profile.designation}") }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = cs.primaryContainer.copy(alpha = 0.32f),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = cs.primary, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            com.example.model.SchoolConstants.DEVELOPER_CREDIT,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = cs.onSurface,
                        )
                        Text(
                            "${com.example.model.SchoolConstants.DEVELOPER_ROLE} · ${com.example.model.SchoolConstants.APP_VERSION_LABEL}",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Engineered natively in Kotlin & Jetpack Compose with offline-first Room SQLite persistence, FNV-1a audit ledger, Material 3 adaptive architecture, and CBSE exam broadsheet automation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                        )
                    }
                }
            }
        }
        items(sections) { (title, body) ->
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(body, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
            }
        }
    }
}
