package com.example.ui.features

import android.content.Intent
import android.net.Uri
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
fun AccountingGstScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val vouchers by viewModel.accountingVouchers.collectAsStateWithLifecycle()
    val gstSummary = remember(vouchers) { EnterpriseErpLogic.computeGstReturnSummary(vouchers) }
    var filterType by remember { mutableStateOf("All") }
    var showNewVoucher by remember { mutableStateOf(false) }

    val filtered = remember(vouchers, filterType) {
        if (filterType == "All") vouchers else vouchers.filter { it.voucherType == filterType }
    }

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
                    SectionHeader("Accounting & GST Daybook", "Double-entry vouchers + live Fee Ledger sync")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            ExportManager.shareFile(context, "SSVM_GST_Vouchers.csv", "text/csv") { out ->
                                out.write(EnterpriseErpLogic.buildAccountingVouchersCsv(filtered).toByteArray())
                            }
                        },
                        enabled = filtered.isNotEmpty(),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Export CSV", modifier = Modifier.size(18.dp))
                    }
                    Button(
                        onClick = { showNewVoucher = true },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.height(48.dp).testTag("accounting_new_voucher_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Post")
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Receipts", AcademicLogic.formatInr(gstSummary.totalReceipts.toInt()), "Exempt ₹${gstSummary.exemptIncome.toInt()}", Icons.Default.ArrowDownward, BadgeTone.EMERALD, Modifier.weight(1f))
                StatCard("Payments", AcademicLogic.formatInr(gstSummary.totalPayments.toInt()), "Surplus ₹${gstSummary.netOperatingSurplus.toInt()}", Icons.Default.ArrowUpward, BadgeTone.SAFFRON, Modifier.weight(1f))
            }
        }

        item {
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("GSTR-1 / 3B Tax Summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Output Tax: CGST ₹${gstSummary.outputTaxCgst} + SGST ₹${gstSummary.outputTaxSgst} + IGST ₹${gstSummary.outputTaxIgst}",
                        style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle),
                    )
                    Text(
                        "Input Credit: CGST ₹${gstSummary.inputTaxCreditCgst} + SGST ₹${gstSummary.inputTaxCreditSgst} + IGST ₹${gstSummary.inputTaxCreditIgst}  |  Net GST Payable: ₹${gstSummary.netGstPayable}",
                        style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle),
                        color = cs.primary,
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Receipt", "Payment", "Journal", "Contra").forEach { type ->
                    FilterChip(selected = filterType == type, onClick = { filterType = type }, label = { Text(type) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.ReceiptLong,
                    title = "No Vouchers Found",
                    subtitle = "Fee receipts and manual Expense/Journal vouchers appear here.",
                )
            }
        } else {
            items(filtered.take(80), key = { it.id }) { v ->
                val tone = when (v.voucherType) {
                    "Receipt" -> BadgeTone.EMERALD
                    "Payment" -> BadgeTone.ROSE
                    else -> BadgeTone.INDIGO
                }
                Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${v.voucherNo} · ${v.partyName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${v.voucherDate} · ${v.ledgerHead} (${v.sourceSystem})", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            StatusBadge(v.voucherType, tone)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "₹${v.totalAmount} (Taxable ₹${v.taxableAmount} · GST ${v.gstRate}%)",
                                style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle),
                            )
                            if (v.sourceSystem == "Manual") {
                                IconButton(
                                    onClick = { viewModel.deleteAccountingVoucher(v.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete voucher", tint = cs.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewVoucher) {
        PostVoucherDialog(
            onDismiss = { showNewVoucher = false },
            onPost = { no, date, type, head, party, gstin, hsn, amt, rate, supType, mode, ref, narr ->
                viewModel.postAccountingVoucher(no, date, type, head, party, gstin, hsn, amt, rate, supType, mode, ref, narr)
                showNewVoucher = false
            },
        )
    }
}

@Composable
private fun PostVoucherDialog(
    onDismiss: () -> Unit,
    onPost: (String, String, String, String, String, String?, String, Double, Int, String, String, String, String) -> Unit,
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var voucherNo by remember { mutableStateOf("VCH-${System.currentTimeMillis().toString().takeLast(5)}") }
    var voucherDate by remember { mutableStateOf(today) }
    var voucherType by remember { mutableStateOf("Payment") }
    var ledgerHead by remember { mutableStateOf("Stationery & Lab Supplies") }
    var partyName by remember { mutableStateOf("") }
    var gstin by remember { mutableStateOf("") }
    var hsn by remember { mutableStateOf("9992") }
    var taxable by remember { mutableStateOf("") }
    var gstRate by remember { mutableIntStateOf(18) }
    var supplyType by remember { mutableStateOf("Intra-State") }
    var paymentMode by remember { mutableStateOf("Bank Transfer") }
    var refNo by remember { mutableStateOf("") }
    var narration by remember { mutableStateOf("") }

    val preview = EnterpriseErpLogic.computeGstBreakdown(taxable.toDoubleOrNull() ?: 0.0, gstRate, supplyType)
    val gstValid = gstin.isBlank() || EnterpriseErpLogic.validateGstin(gstin)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post Accounting Voucher") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Payment", "Receipt", "Journal", "Contra").forEach { t ->
                        FilterChip(selected = voucherType == t, onClick = { voucherType = t }, label = { Text(t) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = voucherNo, onValueChange = { voucherNo = it }, label = { Text("Voucher No") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = voucherDate, onValueChange = { voucherDate = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = ledgerHead, onValueChange = { ledgerHead = it }, label = { Text("Ledger Head") }, singleLine = true)
                OutlinedTextField(value = partyName, onValueChange = { partyName = it }, label = { Text("Party / Vendor / Student") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it },
                        label = { Text("Party GSTIN") },
                        isError = !gstValid,
                        singleLine = true,
                        modifier = Modifier.weight(1.3f),
                    )
                    OutlinedTextField(value = hsn, onValueChange = { hsn = it }, label = { Text("HSN/SAC") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(
                    value = taxable,
                    onValueChange = { taxable = it },
                    label = { Text("Taxable Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 12, 18, 28).forEach { r ->
                        FilterChip(selected = gstRate == r, onClick = { gstRate = r }, label = { Text("$r%") })
                    }
                    FilterChip(
                        selected = supplyType == "Inter-State",
                        onClick = { supplyType = if (supplyType == "Intra-State") "Inter-State" else "Intra-State" },
                        label = { Text(supplyType) },
                    )
                }
                Text(
                    "Total: ₹${preview.totalAmount} (CGST ₹${preview.cgstAmount} + SGST ₹${preview.sgstAmount} + IGST ₹${preview.igstAmount})",
                    style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = paymentMode, onValueChange = { paymentMode = it }, label = { Text("Mode") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("Ref / UTR") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = narration, onValueChange = { narration = it }, label = { Text("Narration") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = partyName.isNotBlank() && (taxable.toDoubleOrNull() ?: 0.0) > 0.0 && gstValid,
                onClick = {
                    onPost(
                        voucherNo, voucherDate, voucherType, ledgerHead, partyName,
                        gstin.takeIf { it.isNotBlank() }, hsn, taxable.toDoubleOrNull() ?: 0.0,
                        gstRate, supplyType, paymentMode, refNo.ifBlank { voucherNo }, narration,
                    )
                },
            ) { Text("Post Voucher") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun PaymentGatewayScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val config by viewModel.gatewayConfig.collectAsStateWithLifecycle()
    val orders by viewModel.gatewayOrders.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()

    val isAdmin = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER
    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }

    var showConfigDialog by remember { mutableStateOf(false) }
    var selectedStudent by remember(students, linked) { mutableStateOf(linked ?: students.firstOrNull()) }
    var studentMenuExpanded by remember { mutableStateOf(false) }
    var feeMonths by remember { mutableStateOf("April - June") }
    var amountText by remember { mutableStateOf("1800") }
    var rail by remember { mutableStateOf("UPI Intent") }
    var reconcileTarget by remember { mutableStateOf<GatewayOrderRecord?>(null) }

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
                    SectionHeader("Online Payment Gateway & UPI", "${config.provider} (${config.mode}) · VPA: ${config.upiVpa}")
                }
                if (isAdmin) {
                    OutlinedButton(onClick = { showConfigDialog = true }, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Config")
                    }
                }
            }
        }

        item {
            Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Create Fee Checkout Order", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (profile.role != UserRole.STUDENT) {
                        Box {
                            OutlinedButton(
                                onClick = { studentMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text(selectedStudent?.let { "${it.name} (${it.className} · Roll ${it.rollNo})" } ?: "Select Student")
                            }
                            DropdownMenu(expanded = studentMenuExpanded, onDismissRequest = { studentMenuExpanded = false }) {
                                students.take(35).forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text("${s.name} (${s.className}-${s.section} · Roll ${s.rollNo})") },
                                        onClick = {
                                            selectedStudent = s
                                            if (s.feePendingAmount > 0) amountText = s.feePendingAmount.toString()
                                            studentMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    } else if (linked != null) {
                        Text("${linked.name} · ${linked.className}-${linked.section} · Due ₹${linked.feePendingAmount}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = feeMonths, onValueChange = { feeMonths = it }, label = { Text("Fee Months") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("UPI Intent", "Razorpay Checkout", "Card / NetBanking", "UPI QR").forEach { r ->
                            FilterChip(selected = rail == r, onClick = { rail = r }, label = { Text(r) })
                        }
                    }
                    Button(
                        enabled = selectedStudent != null && (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                        onClick = {
                            val stu = selectedStudent ?: return@Button
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            viewModel.createGatewayOrder(stu, feeMonths, amt, rail) { order ->
                                if (rail == "UPI Intent") {
                                    EnterpriseErpLogic.buildUpiPaymentUri(
                                        vpa = config.upiVpa,
                                        payeeName = config.merchantDisplayName,
                                        amount = order.totalPayable,
                                        transactionRef = order.orderId,
                                        note = "${order.studentName} ${order.feeMonths}",
                                    )?.let { uri ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                                        }
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gateway_create_order_button"),
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pay / Generate Order")
                    }
                }
            }
        }

        item { SectionHeader("Gateway Orders & Settlement", "${orders.size} order(s) tracked") }

        val visibleOrders = if (isAdmin) orders else orders.filter { it.studentId == linked?.id }
        items(visibleOrders, key = { it.id }) { ord ->
            val tone = when (ord.status) {
                "Reconciled" -> BadgeTone.EMERALD
                "Failed" -> BadgeTone.ROSE
                else -> BadgeTone.SAFFRON
            }
            Surface(shape = MaterialTheme.shapes.medium, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ord.orderId} · ${ord.studentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${ord.className} · ${ord.feeMonths} · ${ord.rail}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        StatusBadge(ord.status, tone)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "₹${ord.totalPayable} ${if (ord.utrNo.isNotBlank()) "· UTR ${ord.utrNo}" else ""}",
                            style = MaterialTheme.typography.titleSmall.merge(MonoDataStyle),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (ord.status != "Reconciled") {
                                OutlinedButton(
                                    onClick = {
                                        EnterpriseErpLogic.buildUpiPaymentUri(
                                            vpa = config.upiVpa,
                                            payeeName = config.merchantDisplayName,
                                            amount = ord.totalPayable,
                                            transactionRef = ord.orderId,
                                            note = "${ord.studentName} Fee",
                                        )?.let { uri ->
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }
                                                .onFailure { viewModel.notifyUser("No UPI App Found", "Use Reconcile UTR once paid via BHIM/GPay.", isError = true) }
                                        }
                                    },
                                    modifier = Modifier.height(40.dp),
                                ) { Text("Open UPI") }
                                if (isAdmin) {
                                    Button(onClick = { reconcileTarget = ord }, modifier = Modifier.height(40.dp)) {
                                        Text("Reconcile UTR")
                                    }
                                }
                            } else if (!ord.receiptNo.isNullOrBlank()) {
                                StatusBadge("Receipt ${ord.receiptNo}", BadgeTone.INDIGO)
                            }
                        }
                    }
                }
            }
        }
    }

    reconcileTarget?.let { ord ->
        var utr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reconcileTarget = null },
            title = { Text("Reconcile ${ord.orderId}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Settles ₹${ord.baseAmount.toInt()} directly into Fee Transactions + Accounting Receipt.")
                    OutlinedTextField(value = utr, onValueChange = { utr = it }, label = { Text("Bank UTR / Razorpay Payment ID") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = utr.trim().length >= 4,
                    onClick = {
                        viewModel.reconcileGatewayOrder(ord, utr)
                        reconcileTarget = null
                    },
                ) { Text("Settle & Issue Receipt") }
            },
            dismissButton = { TextButton(onClick = { reconcileTarget = null }) { Text("Cancel") } },
        )
    }

    if (showConfigDialog) {
        var provider by remember { mutableStateOf(config.provider) }
        var mode by remember { mutableStateOf(config.mode) }
        var vpa by remember { mutableStateOf(config.upiVpa) }
        var keyId by remember { mutableStateOf(config.merchantKeyId) }
        var feePct by remember { mutableStateOf(config.convenienceFeePct.toString()) }

        AlertDialog(
            onDismissRequest = { showConfigDialog = false },
            title = { Text("Payment Gateway Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Razorpay", "Cashfree", "PayU", "Direct UPI").forEach { p ->
                            FilterChip(selected = provider == p, onClick = { provider = p }, label = { Text(p) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Test", "Live").forEach { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(value = vpa, onValueChange = { vpa = it }, label = { Text("School UPI VPA (e.g. ssvm@sbi)") }, singleLine = true)
                    OutlinedTextField(value = keyId, onValueChange = { keyId = it }, label = { Text("Merchant Key ID (Public)") }, singleLine = true)
                    OutlinedTextField(value = feePct, onValueChange = { feePct = it }, label = { Text("Convenience Fee %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveGatewayConfig(
                        config.copy(
                            provider = provider,
                            mode = mode,
                            upiVpa = vpa,
                            merchantKeyId = keyId,
                            convenienceFeePct = feePct.toDoubleOrNull() ?: 0.0,
                        )
                    )
                    showConfigDialog = false
                }) { Text("Save Config") }
            },
            dismissButton = { TextButton(onClick = { showConfigDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = cs.primary)
            }
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("stat_card_val"))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.secondary)
        }
    }
}


