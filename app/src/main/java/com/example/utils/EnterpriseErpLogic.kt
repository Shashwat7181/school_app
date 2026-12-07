package com.example.utils

import com.example.model.*
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object EnterpriseErpLogic {

    private val GSTIN_REGEX =
        Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$")

    fun round2(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return (value * 100.0).roundToLong() / 100.0
    }

    fun validateGstin(raw: String): Boolean {
        val cleaned = raw.trim().uppercase(Locale.US)
        if (cleaned.isBlank()) return false
        return GSTIN_REGEX.matches(cleaned)
    }

    fun computeGstBreakdown(
        taxableAmount: Double,
        gstRate: Int,
        supplyType: String,
    ): GstBreakdown {
        val cleanTaxable = max(0.0, round2(taxableAmount))
        if (gstRate == 0 || cleanTaxable == 0.0) {
            return GstBreakdown(
                taxableAmount = cleanTaxable,
                cgstAmount = 0.0,
                sgstAmount = 0.0,
                igstAmount = 0.0,
                totalTax = 0.0,
                totalAmount = cleanTaxable,
            )
        }
        val totalTax = round2((cleanTaxable * gstRate) / 100.0)
        return if (supplyType == "Inter-State") {
            GstBreakdown(
                taxableAmount = cleanTaxable,
                cgstAmount = 0.0,
                sgstAmount = 0.0,
                igstAmount = totalTax,
                totalTax = totalTax,
                totalAmount = round2(cleanTaxable + totalTax),
            )
        } else {
            val cgst = round2(totalTax / 2.0)
            val sgst = round2(totalTax - cgst)
            GstBreakdown(
                taxableAmount = cleanTaxable,
                cgstAmount = cgst,
                sgstAmount = sgst,
                igstAmount = 0.0,
                totalTax = totalTax,
                totalAmount = round2(cleanTaxable + cgst + sgst),
            )
        }
    }

    fun calculatePayrollLine(
        profile: StaffSalaryProfile,
        monthKey: String,
        workingDays: Int = 26,
        lwpDays: Int = 0,
    ): PayrollLineItem {
        val safeWorkingDays = workingDays.coerceIn(1, 31)
        val safeLwpDays = lwpDays.coerceIn(0, safeWorkingDays)
        val basicPay = max(0.0, round2(profile.basicPay))
        val daAmount = round2((basicPay * max(0.0, profile.daPct)) / 100.0)
        val hraAmount = round2((basicPay * max(0.0, profile.hraPct)) / 100.0)
        val specialAllowance = max(0.0, round2(profile.specialAllowance))
        val grossEarnings = round2(basicPay + daAmount + hraAmount + specialAllowance)

        val epfBase = min(basicPay + daAmount, 15000.0)
        val pfEmployee = if (profile.pfEnabled) round2(epfBase * 0.12) else 0.0
        val pfEmployer = if (profile.pfEnabled) round2(epfBase * 0.12) else 0.0
        val esiEmployee = if (profile.esiEnabled && grossEarnings <= 21000.0) {
            round2(grossEarnings * 0.0075)
        } else 0.0
        val professionalTax = max(0.0, round2(profile.professionalTax))
        val tds = max(0.0, round2(profile.tdsMonthly))
        val lwpDeduction = if (safeLwpDays > 0) round2((grossEarnings / safeWorkingDays) * safeLwpDays) else 0.0
        val totalDeductions = round2(pfEmployee + esiEmployee + professionalTax + tds + lwpDeduction)
        val netPay = max(0.0, round2(grossEarnings - totalDeductions))

        return PayrollLineItem(
            id = "pay-$monthKey-${profile.staffId}",
            monthKey = monthKey,
            branchId = profile.branchId,
            staffId = profile.staffId,
            staffEmail = profile.staffEmail,
            staffName = profile.staffName,
            designation = profile.designation,
            workingDays = safeWorkingDays,
            lwpDays = safeLwpDays,
            basicPay = basicPay,
            daAmount = daAmount,
            hraAmount = hraAmount,
            specialAllowance = specialAllowance,
            grossEarnings = grossEarnings,
            pfEmployee = pfEmployee,
            pfEmployer = pfEmployer,
            esiEmployee = esiEmployee,
            professionalTax = professionalTax,
            tds = tds,
            lwpDeduction = lwpDeduction,
            totalDeductions = totalDeductions,
            netPay = netPay,
            status = "Draft",
        )
    }

    fun computeGstReturnSummary(vouchers: List<AccountingVoucher>): GstReturnSummary {
        var totalReceipts = 0.0
        var totalPayments = 0.0
        var outputCgst = 0.0
        var outputSgst = 0.0
        var outputIgst = 0.0
        var inputCgst = 0.0
        var inputSgst = 0.0
        var inputIgst = 0.0
        var exemptIncome = 0.0

        for (v in vouchers) {
            if (v.voucherType == "Receipt") {
                totalReceipts += v.totalAmount
                outputCgst += v.cgstAmount
                outputSgst += v.sgstAmount
                outputIgst += v.igstAmount
                if (v.gstRate == 0) exemptIncome += v.taxableAmount
            } else if (v.voucherType == "Payment") {
                totalPayments += v.totalAmount
                inputCgst += v.cgstAmount
                inputSgst += v.sgstAmount
                inputIgst += v.igstAmount
            }
        }
        val totalOutput = outputCgst + outputSgst + outputIgst
        val totalInput = inputCgst + inputSgst + inputIgst
        return GstReturnSummary(
            totalReceipts = round2(totalReceipts),
            totalPayments = round2(totalPayments),
            netOperatingSurplus = round2(totalReceipts - totalPayments),
            outputTaxCgst = round2(outputCgst),
            outputTaxSgst = round2(outputSgst),
            outputTaxIgst = round2(outputIgst),
            inputTaxCreditCgst = round2(inputCgst),
            inputTaxCreditSgst = round2(inputSgst),
            inputTaxCreditIgst = round2(inputIgst),
            netGstPayable = round2(max(0.0, totalOutput - totalInput)),
            exemptIncome = round2(exemptIncome),
        )
    }

    fun buildUpiPaymentUri(
        vpa: String,
        payeeName: String,
        amount: Double,
        transactionRef: String,
        note: String,
    ): String? {
        val cleanVpa = vpa.trim()
        if (!cleanVpa.contains("@")) return null
        val cleanAmount = round2(amount)
        if (!cleanAmount.isFinite() || cleanAmount <= 0.0) return null
        fun enc(v: String) = URLEncoder.encode(v, "UTF-8").replace("+", "%20")
        val pn = payeeName.trim().ifBlank { SchoolConstants.SCHOOL_NAME }
        val amtStr = String.format(Locale.US, "%.2f", cleanAmount)
        return "upi://pay?pa=${enc(cleanVpa)}&pn=${enc(pn)}&am=$amtStr&cu=INR&tr=${enc(transactionRef.trim())}&tn=${enc(note.trim().take(80))}"
    }

    fun determinePunchAttendanceStatus(isoTimestamp: String, lateCutoffHhMm: String = "08:30"): String {
        val timePart = isoTimestamp.substringAfter('T', "").take(5)
        val hhMm = if (timePart.contains(':')) timePart else isoTimestamp.trim().take(5)
        val parts = hhMm.split(':')
        if (parts.size < 2) return "Present"
        val hour = parts[0].toIntOrNull() ?: return "Present"
        val minute = parts[1].toIntOrNull() ?: return "Present"
        val cutoffParts = lateCutoffHhMm.split(':')
        val cutH = cutoffParts.getOrNull(0)?.toIntOrNull() ?: 8
        val cutM = cutoffParts.getOrNull(1)?.toIntOrNull() ?: 30
        return if (hour * 60 + minute > cutH * 60 + cutM) "Late" else "Present"
    }

    fun parseBiometricDeviceLog(rawText: String): List<ParsedBiometricRawPunch> {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val parsed = mutableListOf<ParsedBiometricRawPunch>()
        rawText.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { line ->
            val cols = line.split(Regex("[,\\t;]")).map { it.trim() }
            if (cols.size < 2) return@forEach
            val firstLower = cols[0].lowercase(Locale.US)
            if (firstLower in setOf("uid", "user_id", "rfid", "enroll_id")) return@forEach
            val uid = cols[0]
            val tsRaw = cols[1].let { if ('T' in it) it else it.replace(' ', 'T') }
            val punchedAt = if (tsRaw.length >= 10) tsRaw else nowIso
            val rawDir = cols.getOrNull(2)?.uppercase(Locale.US) ?: "IN"
            val direction = if (rawDir == "OUT" || rawDir == "1") "OUT" else "IN"
            val deviceCode = cols.getOrNull(3)?.ifBlank { null } ?: "ESSL-GATE-01"
            if (uid.isNotBlank()) {
                parsed.add(
                    ParsedBiometricRawPunch(
                        credentialOrUid = uid,
                        punchedAt = punchedAt,
                        direction = direction,
                        deviceCode = deviceCode,
                    )
                )
            }
        }
        return parsed
    }

    fun computeDeterministicHash(input: String): String {
        var h1: Int = 0x811c9dc5.toInt()
        var h2: Int = 0x9e3779b9.toInt()
        for (i in input.indices) {
            val c = input[i].code
            h1 = h1 xor c
            h1 *= 0x01000193
            h2 = h2 xor ((c + i) and 0xff)
            h2 *= 0x85ebca6b.toInt()
        }
        val part1 = (h1.toLong() and 0xffffffffL).toString(16).padStart(8, '0')
        val part2 = (h2.toLong() and 0xffffffffL).toString(16).padStart(8, '0')
        return (part1 + part2).uppercase(Locale.US)
    }

    fun createChainedAuditEntry(
        timestamp: String,
        branchId: String,
        module: String,
        severity: String,
        actorName: String,
        actorRole: String,
        action: String,
        targetResource: String,
        summary: String,
        metadataJson: String,
        userAgentShort: String,
        previousHeadHash: String,
    ): SecurityAuditEntry {
        val id = "AUD-${System.currentTimeMillis().toString(36).uppercase(Locale.US)}-${(1000..9999).random()}"
        val prevHash = previousHeadHash.ifBlank { "GENESIS_00000000" }
        val payload = listOf(
            prevHash,
            timestamp,
            branchId,
            module,
            severity,
            actorName,
            actorRole,
            action,
            targetResource,
            summary,
            metadataJson,
        ).joinToString("|")
        val entryHash = computeDeterministicHash(payload)
        return SecurityAuditEntry(
            id = id,
            timestamp = timestamp,
            branchId = branchId,
            module = module,
            severity = severity,
            actorName = actorName,
            actorRole = actorRole,
            action = action,
            targetResource = targetResource,
            summary = summary,
            metadataJson = metadataJson,
            userAgentShort = userAgentShort,
            prevHash = prevHash,
            entryHash = entryHash,
        )
    }

    fun verifyAuditLogChain(entriesNewestFirst: List<SecurityAuditEntry>): AuditChainVerificationResult {
        if (entriesNewestFirst.isEmpty()) return AuditChainVerificationResult(valid = true, checkedCount = 0)
        val chrono = entriesNewestFirst.reversed()
        for (i in chrono.indices) {
            val item = chrono[i]
            val expectedPrev = if (i == 0) item.prevHash else chrono[i - 1].entryHash
            if (item.prevHash != expectedPrev) {
                return AuditChainVerificationResult(valid = false, checkedCount = i + 1, brokenEntryId = item.id)
            }
            val recomputed = computeDeterministicHash(
                listOf(
                    item.prevHash,
                    item.timestamp,
                    item.branchId,
                    item.module,
                    item.severity,
                    item.actorName,
                    item.actorRole,
                    item.action,
                    item.targetResource,
                    item.summary,
                    item.metadataJson,
                ).joinToString("|")
            )
            if (recomputed != item.entryHash) {
                return AuditChainVerificationResult(valid = false, checkedCount = i + 1, brokenEntryId = item.id)
            }
        }
        return AuditChainVerificationResult(valid = true, checkedCount = chrono.size)
    }

    fun buildPayrollRegisterCsv(lines: List<PayrollLineItem>): String {
        val header = listOf(
            "Month", "Staff Name", "Designation", "Working Days", "LWP",
            "Basic", "DA", "HRA", "Special Allowance", "Gross",
            "EPF Employee", "ESI", "PT", "TDS", "LWP Ded", "Net Pay", "Status", "UTR"
        )
        val rows = listOf(header) + lines.map { l ->
            listOf(
                l.monthKey, l.staffName, l.designation, l.workingDays.toString(), l.lwpDays.toString(),
                l.basicPay.toString(), l.daAmount.toString(), l.hraAmount.toString(), l.specialAllowance.toString(),
                l.grossEarnings.toString(), l.pfEmployee.toString(), l.esiEmployee.toString(),
                l.professionalTax.toString(), l.tds.toString(), l.lwpDeduction.toString(),
                l.netPay.toString(), l.status, l.utrNumber.orEmpty(),
            )
        }
        return toCsv(rows)
    }

    fun buildAccountingVouchersCsv(vouchers: List<AccountingVoucher>): String {
        val header = listOf(
            "Voucher No", "Date", "Type", "Ledger Head", "Party Name", "GSTIN",
            "HSN/SAC", "Taxable", "GST%", "Supply Type", "CGST", "SGST", "IGST", "Total", "Mode", "Ref", "Source"
        )
        val rows = listOf(header) + vouchers.map { v ->
            listOf(
                v.voucherNo, v.voucherDate, v.voucherType, v.ledgerHead, v.partyName,
                v.partyGstin.orEmpty(), v.hsnSacCode, v.taxableAmount.toString(),
                v.gstRate.toString(), v.supplyType, v.cgstAmount.toString(),
                v.sgstAmount.toString(), v.igstAmount.toString(), v.totalAmount.toString(),
                v.paymentMode, v.referenceNo, v.sourceSystem,
            )
        }
        return toCsv(rows)
    }

    private fun toCsv(rows: List<List<String>>): String =
        rows.joinToString("\r\n") { row ->
            row.joinToString(",") { cell ->
                if (cell.contains(',') || cell.contains('"') || cell.contains('\n')) {
                    "\"${cell.replace("\"", "\"\"")}\""
                } else cell
            }
        }

    fun defaultSalaryProfile(profile: UserProfileRecord, branchId: String = "branch-hq"): StaffSalaryProfile {
        val isPrincipal = profile.role == UserRole.PRINCIPAL
        return StaffSalaryProfile(
            staffId = profile.id,
            staffEmail = profile.email,
            staffName = profile.fullName,
            designation = profile.designation ?: if (isPrincipal) "Principal" else "Assistant Acharya",
            department = profile.departmentOrClass.ifBlank { "Academic Faculty" },
            branchId = branchId,
            bankAccountMasked = "XXXX0000",
            ifscCode = "SBIN0000001",
            panNo = "",
            uanNo = "",
            basicPay = if (isPrincipal) 45000.0 else 18500.0,
            daPct = 18.0,
            hraPct = 15.0,
            specialAllowance = if (isPrincipal) 5000.0 else 1500.0,
            pfEnabled = true,
            esiEnabled = !isPrincipal,
            professionalTax = 200.0,
            tdsMonthly = if (isPrincipal) 2500.0 else 0.0,
        )
    }
}
