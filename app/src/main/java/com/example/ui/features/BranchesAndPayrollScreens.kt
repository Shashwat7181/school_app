package com.example.ui.features

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.utils.AcademicLogic
import com.example.utils.EnterpriseErpLogic
import com.example.utils.ExportManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MultiBranchScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val branches by viewModel.branches.collectAsStateWithLifecycle()
    val activeBranchId by viewModel.activeBranchId.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    val canManage = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionHeader("Multi-Branch & Campus Control", "${branches.size} campuses synced in live ERP")
                }
                if (canManage) {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.height(48.dp).testTag("branch_add_button"),
                    ) {
                        Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Campus")
                    }
                }
            }
        }

        items(branches, key = { it.id }) { branch ->
            val isActive = branch.id == activeBranchId
            val gstValid = branch.gstin.isBlank() || EnterpriseErpLogic.validateGstin(branch.gstin)
            val enrolledCount = if (branch.isHeadquarters) students.size else branch.enrolledStudents
            val staffCount = if (branch.isHeadquarters) profiles.count { it.role != UserRole.STUDENT } else branch.staffCount

            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (isActive) cs.primaryContainer.copy(alpha = 0.25f) else cs.surface,
                border = BorderStroke(1.5.dp, if (isActive) cs.primary else ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(branch.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${branch.code} · ${branch.city}, ${branch.state}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(
                            if (isActive) "Active Context" else branch.status,
                            if (isActive) BadgeTone.EMERALD else BadgeTone.SLATE,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusBadge("UDISE ${branch.udiseCode}", BadgeTone.INDIGO)
                        if (branch.gstin.isNotBlank()) {
                            StatusBadge(
                                if (gstValid) "GSTIN ${branch.gstin}" else "GSTIN Check Needed",
                                if (gstValid) BadgeTone.SAFFRON else BadgeTone.ROSE,
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricMiniPill("Enrolled", "$enrolledCount / ${branch.studentCapacity}", Modifier.weight(1f))
                        MetricMiniPill("Faculty", "$staffCount Staff", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isActive) {
                            FilledTonalButton(
                                onClick = { viewModel.setActiveBranch(branch.id) },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("Switch Active Context")
                            }
                        }
                        if (canManage && !branch.isHeadquarters) {
                            OutlinedButton(
                                onClick = { viewModel.deleteBranch(branch.id) },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Branch")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AddBranchDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { branch ->
                viewModel.saveBranch(branch)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun MetricMiniPill(label: String, value: String, modifier: Modifier = Modifier) {
    val ext = LocalSaraswatiColors.current
    Surface(modifier = modifier, shape = MaterialTheme.shapes.small, color = ext.subtleSurface) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
            Text(value, style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AddBranchDialog(
    onDismiss: () -> Unit,
    onSave: (SchoolBranch) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("SSVM-BR-02") }
    var city by remember { mutableStateOf("Amethi") }
    var state by remember { mutableStateOf("Uttar Pradesh") }
    var udise by remember { mutableStateOf("09180200105") }
    var gstin by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("800") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Campus Branch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Campus Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Branch Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacity") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = udise, onValueChange = { udise = it }, label = { Text("UDISE+ Code") }, singleLine = true)
                OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text("GSTIN (Optional)") }, singleLine = true)
                OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Campus Head / Principal") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && code.isNotBlank(),
                onClick = {
                    onSave(
                        SchoolBranch(
                            id = "branch-${System.currentTimeMillis()}",
                            code = code.trim().uppercase(Locale.US),
                            name = name.trim(),
                            city = city.trim(),
                            state = state.trim(),
                            udiseCode = udise.trim(),
                            affiliationNo = SchoolConstants.AFFILIATION,
                            gstin = gstin.trim().uppercase(Locale.US),
                            principalName = principal.trim().ifBlank { "Campus Coordinator" },
                            phone = SchoolConstants.PHONE,
                            studentCapacity = capacity.toIntOrNull() ?: 800,
                        )
                    )
                },
            ) { Text("Save Campus") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun StaffPayrollScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val salaryProfiles by viewModel.salaryProfiles.collectAsStateWithLifecycle()
    val payrollLines by viewModel.payrollLines.collectAsStateWithLifecycle()
    val activeBranchId by viewModel.activeBranchId.collectAsStateWithLifecycle()

    val isAdmin = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER
    val defaultMonth = remember { SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) }
    var monthKey by remember { mutableStateOf(defaultMonth) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingSalaryFor by remember { mutableStateOf<StaffSalaryProfile?>(null) }
    val lwpInputs = remember { mutableStateMapOf<String, String>() }

    val staffList = remember(profiles) {
        val allStaff = profiles.filter { it.role != UserRole.STUDENT }
        if (isAdmin) allStaff else allStaff.filter { it.email.equals(profile.email, true) }
    }
    val monthLines = remember(payrollLines, monthKey, isAdmin, profile.email) {
        payrollLines.filter {
            it.monthKey == monthKey && (isAdmin || it.staffEmail.equals(profile.email, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                "Staff Payroll & Statutory Compliance",
                "EPF 12% (cap ₹15,000), ESI 0.75% (<= ₹21,000), PT, TDS & Auto-Voucher",
            )
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedTab == 0, onClick = { selectedTab = 0 }, label = { Text("Monthly Payroll Register") })
                if (isAdmin) {
                    FilterChip(selected = selectedTab == 1, onClick = { selectedTab = 1 }, label = { Text("Salary Slabs (${staffList.size})") })
                }
            }
        }

        if (selectedTab == 0) {
            item {
                Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = monthKey,
                                onValueChange = { monthKey = it },
                                label = { Text("Payroll Month (YYYY-MM)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    ExportManager.shareFile(
                                        context = context,
                                        fileName = "SSVM_Payroll_$monthKey.csv",
                                        mimeType = "text/csv",
                                    ) { out ->
                                        out.write(EnterpriseErpLogic.buildPayrollRegisterCsv(monthLines).toByteArray())
                                    }
                                },
                                enabled = monthLines.isNotEmpty(),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("CSV")
                            }
                        }
                        if (isAdmin) {
                            Button(
                                onClick = {
                                    val lwpMap = staffList.associate { s -> s.id to (lwpInputs[s.id]?.toIntOrNull() ?: 0) }
                                    viewModel.generatePayrollRun(monthKey, activeBranchId, lwpMap)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("payroll_generate_button"),
                            ) {
                                Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Run Payroll Batch ($monthKey)")
                            }
                        }
                        if (monthLines.isNotEmpty()) {
                            val totalNet = monthLines.sumOf { it.netPay }
                            val totalEpf = monthLines.sumOf { it.pfEmployee + it.pfEmployer }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricMiniPill("Total Net Pay", AcademicLogic.formatInr(totalNet.toInt()), Modifier.weight(1f))
                                MetricMiniPill("EPF Pool (EE+ER)", AcademicLogic.formatInr(totalEpf.toInt()), Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (monthLines.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Payments,
                        title = "No Payroll Batch for $monthKey",
                        subtitle = if (isAdmin) "Tap Run Payroll Batch above to compute EPF, ESI, PT, and Net Pay." else "Your salary slip will appear once office processes $monthKey.",
                    )
                }
            } else {
                items(monthLines, key = { it.id }) { line ->
                    Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.staffName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${line.designation} · LWP ${line.lwpDays}d", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                }
                                StatusBadge(
                                    line.status,
                                    when (line.status) {
                                        "Disbursed" -> BadgeTone.EMERALD
                                        "Approved" -> BadgeTone.INDIGO
                                        else -> BadgeTone.SAFFRON
                                    },
                                )
                            }
                            Text(
                                "Gross ₹${line.grossEarnings.toInt()} · EPF -₹${line.pfEmployee.toInt()} · ESI -₹${line.esiEmployee.toInt()} · PT -₹${line.professionalTax.toInt()} · TDS -₹${line.tds.toInt()}",
                                style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                                color = ext.mutedText,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "Net: ${AcademicLogic.formatInr(line.netPay.toInt())}${if (!line.utrNumber.isNullOrBlank()) " · ${line.utrNumber}" else ""}",
                                    style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle),
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                if (isAdmin && line.status != "Disbursed") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (line.status == "Draft") {
                                            OutlinedButton(
                                                onClick = { viewModel.updatePayrollStatus(line.id, "Approved") },
                                                modifier = Modifier.height(40.dp),
                                            ) { Text("Approve") }
                                        }
                                        Button(
                                            onClick = { viewModel.updatePayrollStatus(line.id, "Disbursed") },
                                            modifier = Modifier.height(40.dp),
                                        ) { Text("Disburse") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(staffList, key = { it.id }) { staff ->
                val sp = salaryProfiles.firstOrNull { it.staffId == staff.id }
                    ?: EnterpriseErpLogic.defaultSalaryProfile(staff, activeBranchId)
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(sp.staffName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Basic ₹${sp.basicPay.toInt()} + DA ${sp.daPct}% + HRA ${sp.hraPct}%", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = lwpInputs[staff.id] ?: "0",
                                    onValueChange = { lwpInputs[staff.id] = it },
                                    label = { Text("LWP Days") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(100.dp),
                                )
                                Button(
                                    onClick = { editingSalaryFor = sp },
                                    modifier = Modifier.height(48.dp),
                                ) { Text("Edit Slab") }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSalaryFor?.let { sp ->
        EditSalarySlabDialog(
            initial = sp,
            onDismiss = { editingSalaryFor = null },
            onSave = { updated ->
                viewModel.saveSalaryProfile(updated)
                editingSalaryFor = null
            },
        )
    }
}

@Composable
private fun EditSalarySlabDialog(
    initial: StaffSalaryProfile,
    onDismiss: () -> Unit,
    onSave: (StaffSalaryProfile) -> Unit,
) {
    var basic by remember { mutableStateOf(initial.basicPay.toInt().toString()) }
    var da by remember { mutableStateOf(initial.daPct.toString()) }
    var hra by remember { mutableStateOf(initial.hraPct.toString()) }
    var special by remember { mutableStateOf(initial.specialAllowance.toInt().toString()) }
    var pt by remember { mutableStateOf(initial.professionalTax.toInt().toString()) }
    var tds by remember { mutableStateOf(initial.tdsMonthly.toInt().toString()) }
    var pfEnabled by remember { mutableStateOf(initial.pfEnabled) }
    var esiEnabled by remember { mutableStateOf(initial.esiEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Salary Slab · ${initial.staffName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = basic, onValueChange = { basic = it }, label = { Text("Basic Pay (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = special, onValueChange = { special = it }, label = { Text("Special Allow") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = da, onValueChange = { da = it }, label = { Text("DA %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hra, onValueChange = { hra = it }, label = { Text("HRA %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pt, onValueChange = { pt = it }, label = { Text("PT (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = tds, onValueChange = { tds = it }, label = { Text("TDS (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pfEnabled, onCheckedChange = { pfEnabled = it })
                    Text("EPF (12%)", modifier = Modifier.weight(1f))
                    Checkbox(checked = esiEnabled, onCheckedChange = { esiEnabled = it })
                    Text("ESI (0.75%)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            basicPay = basic.toDoubleOrNull() ?: initial.basicPay,
                            daPct = da.toDoubleOrNull() ?: initial.daPct,
                            hraPct = hra.toDoubleOrNull() ?: initial.hraPct,
                            specialAllowance = special.toDoubleOrNull() ?: initial.specialAllowance,
                            professionalTax = pt.toDoubleOrNull() ?: initial.professionalTax,
                            tdsMonthly = tds.toDoubleOrNull() ?: initial.tdsMonthly,
                            pfEnabled = pfEnabled,
                            esiEnabled = esiEnabled,
                        )
                    )
                },
            ) { Text("Save Slab") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
