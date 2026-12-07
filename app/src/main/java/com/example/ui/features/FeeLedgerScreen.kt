package com.example.ui.features

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.utils.ExportManager

@Composable
fun FeeLedgerScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val students by viewModel.students.collectAsStateWithLifecycle()
    val feeRecords by viewModel.feeRecords.collectAsStateWithLifecycle()
    val feeAccounts by viewModel.feeAccounts.collectAsStateWithLifecycle()
    val feeStructures by viewModel.feeStructures.collectAsStateWithLifecycle()
    val feeTransactions by viewModel.feeTransactions.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var collectTarget by remember { mutableStateOf<StudentRecord?>(null) }
    var receiptTx by remember { mutableStateOf<FeeTransaction?>(null) }
    var showClassFeeDialog by remember { mutableStateOf(false) }

    val saveReceiptPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val tx = receiptTx
        if (uri != null && tx != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ExportManager.writeFeeReceiptPdf(out, tx)
                }
            }.onSuccess {
                viewModel.notifyUser("Receipt PDF Saved", tx.receiptNo)
            }.onFailure {
                viewModel.notifyUser("PDF Save Failed", it.message ?: "", isError = true)
            }
        }
    }

    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }
    val canCollect = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER

    val visibleStudents = remember(students, profile.role, linked) {
        if (profile.role == UserRole.STUDENT && linked != null) listOf(linked) else students
    }
    val visibleTransactions = remember(feeTransactions, profile.role, linked) {
        if (profile.role == UserRole.STUDENT && linked != null) {
            feeTransactions.filter { it.studentId == linked.id || it.rollNo == linked.rollNo }
        } else feeTransactions
    }

    val totalCollected = remember(visibleTransactions) { visibleTransactions.sumOf { it.amountPaid } }
    val totalPending = remember(visibleStudents, feeRecords, feeAccounts, feeStructures) {
        visibleStudents.sumOf {
            AcademicLogic.computeDynamicStudentFeeStatus(it, feeRecords, feeAccounts, feeStructures).second
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard(
                    title = "Total Collected",
                    value = AcademicLogic.formatInr(totalCollected),
                    subtitle = "${visibleTransactions.size} receipts",
                    icon = Icons.Default.Payments,
                    accentColor = ext.emerald,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "Pending Balance",
                    value = AcademicLogic.formatInr(totalPending),
                    subtitle = "${visibleStudents.size} account(s)",
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = ext.saffron,
                    modifier = Modifier.weight(1f),
                )
            }
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Student Dues") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Receipts (${visibleTransactions.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Class Fees") })
            }
        }

        when (selectedTab) {
            0 -> {
                if (visibleStudents.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(Icons.Default.AccountBalanceWallet, "No Fee Accounts", "Sync student records from Supabase to compute fee dues.")
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(visibleStudents, key = { it.id }) { stu ->
                            val statusPair = AcademicLogic.computeDynamicStudentFeeStatus(stu, feeRecords, feeAccounts, feeStructures)
                            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${stu.rollNo}. ${stu.name}", style = MaterialTheme.typography.titleSmall)
                                        Text("${stu.className}-${stu.section} · Due: ${AcademicLogic.formatInr(statusPair.second)}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusBadge(
                                            statusPair.first,
                                            when (statusPair.first) {
                                                "Paid" -> BadgeTone.EMERALD
                                                "Partial" -> BadgeTone.SAFFRON
                                                else -> BadgeTone.ROSE
                                            },
                                        )
                                        if (canCollect) {
                                            Button(
                                                onClick = { collectTarget = stu },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("collect_fee_${stu.rollNo}"),
                                            ) {
                                                Text("Collect")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (visibleTransactions.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(Icons.Default.ReceiptLong, "No Fee Receipts Yet", "Collected payments appear here with instant PDF download.")
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(visibleTransactions, key = { it.id }) { tx ->
                            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tx.receiptNo} · ${tx.studentName}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${tx.className} · ${tx.feeMonths} · ${tx.paymentMode} · ${tx.paymentDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(AcademicLogic.formatInr(tx.amountPaid), style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle), color = ext.emerald)
                                        TextButton(onClick = { receiptTx = tx }) { Text("Receipt PDF") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canCollect) {
                        item {
                            Button(
                                onClick = { showClassFeeDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fee_add_structure_button"),
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Set / Update Class Fee Structure")
                            }
                        }
                    }
                    if (feeStructures.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Default.TableChart, "No Fee Structures Defined", "Configure `class_fee_structures` in Supabase for this academic session.")
                        }
                    } else {
                        items(feeStructures, key = { it.id ?: it.className }) { st ->
                            val annual = st.monthlyTuition * 12 + st.examFee + st.annualCharges
                            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(st.className, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Tuition: ${AcademicLogic.formatInr(st.monthlyTuition)}/mo · Exam: ${AcademicLogic.formatInr(st.examFee)} · Annual: ${AcademicLogic.formatInr(st.annualCharges)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.mutedText,
                                        )
                                    }
                                    StatusBadge("${AcademicLogic.formatInr(annual)}/yr", BadgeTone.INDIGO)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClassFeeDialog) {
        var cls by remember { mutableStateOf("Class 10") }
        var tuition by remember { mutableStateOf("1200") }
        var exam by remember { mutableStateOf("600") }
        var annual by remember { mutableStateOf("1500") }
        AlertDialog(
            onDismissRequest = { showClassFeeDialog = false },
            title = { Text("Set Class Fee Structure") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SchoolConstants.CLASSES_LIST.forEach { c ->
                            FilterChip(selected = cls == c, onClick = { cls = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(value = tuition, onValueChange = { tuition = it }, label = { Text("Monthly Tuition (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = exam, onValueChange = { exam = it }, label = { Text("Exam Fee (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = annual, onValueChange = { annual = it }, label = { Text("Annual Charges (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveClassFeeStructure(cls, tuition.toIntOrNull() ?: 0, exam.toIntOrNull() ?: 0, annual.toIntOrNull() ?: 0)
                    showClassFeeDialog = false
                }) { Text("Save Fee Plan") }
            },
            dismissButton = { TextButton(onClick = { showClassFeeDialog = false }) { Text("Cancel") } },
        )
    }

    collectTarget?.let { stu ->
        CollectFeeDialog(
            student = stu,
            onDismiss = { collectTarget = null },
            onCollect = { months, amount, mode, remarks ->
                viewModel.collectFee(stu, months, amount, mode, remarks) { tx ->
                    collectTarget = null
                    receiptTx = tx
                }
            },
        )
    }

    receiptTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { receiptTx = null },
            title = { Text("Official Fee Receipt · ${tx.receiptNo}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Student: ${tx.studentName} (${tx.className} · Roll ${tx.rollNo})")
                    Text("Months / Particulars: ${tx.feeMonths}")
                    Text("Amount Paid: ${AcademicLogic.formatInr(tx.amountPaid)} (${tx.paymentMode})")
                    Text("Date: ${tx.paymentDate}")
                }
            },
            confirmButton = {
                Button(onClick = {
                    saveReceiptPdfLauncher.launch("${tx.receiptNo}.pdf")
                }) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save PDF")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        ExportManager.shareFile(context, "${tx.receiptNo}.pdf", "application/pdf") {
                            ExportManager.writeFeeReceiptPdf(it, tx)
                        }
                    }) { Text("Share") }
                    TextButton(onClick = { receiptTx = null }) { Text("Close") }
                }
            },
        )
    }
}

@Composable
private fun CollectFeeDialog(
    student: StudentRecord,
    onDismiss: () -> Unit,
    onCollect: (String, Int, String, String) -> Unit,
) {
    var months by remember { mutableStateOf("April - June") }
    var amountStr by remember { mutableStateOf(student.feePendingAmount.takeIf { it > 0 }?.toString() ?: "1500") }
    var mode by remember { mutableStateOf("UPI") }
    var remarks by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Collect Fee · ${student.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = months, onValueChange = { months = it }, label = { Text("Fee Months / Head") }, singleLine = true)
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount (INR) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Cash", "UPI", "Bank Transfer", "Cheque").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountStr.toIntOrNull() ?: 0
                    if (amt > 0) onCollect(months, amt, mode, remarks)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
            ) { Text("Record & Generate Receipt") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
