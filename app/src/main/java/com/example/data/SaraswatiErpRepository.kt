package com.example.data

import com.example.model.*
import com.example.utils.EnterpriseErpLogic
import com.example.utils.ExamEngineLogic
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SaraswatiErpRepository(
    private val api: SupabaseApi,
    private val cacheDao: CacheDao,
    private val baseRepo: SaraswatiRepository,
) {
    private val cmsMutex = Mutex()
    @Volatile
    private var memoryCmsOverrides: Map<String, String>? = null
    @Volatile
    private var memoryCmsFetchedAtMs: Long = 0L
    companion object {
        const val KEY_BRANCHES = "erp_branches_v1"
        const val KEY_SALARY_PROFILES = "erp_salary_profiles_v1"
        const val KEY_PAYROLL_LINES = "erp_payroll_lines_v1"
        const val KEY_VOUCHERS = "erp_accounting_vouchers_v1"
        const val KEY_GATEWAY_CONFIG = "erp_gateway_config_v1"
        const val KEY_GATEWAY_ORDERS = "erp_gateway_orders_v1"
        const val KEY_BIOMETRIC_DEVICES = "erp_biometric_devices_v1"
        const val KEY_IDENTITY_BINDINGS = "erp_identity_bindings_v1"
        const val KEY_BIOMETRIC_PUNCHES = "erp_biometric_punches_v1"
        const val KEY_AUDIT_LOGS = "erp_security_audit_logs_v1"
        const val KEY_CUSTOM_PAGES_FALLBACK = "site_custom_pages_v1"

        val DEFAULT_BRANCHES = listOf(
            SchoolBranch(
                id = "branch-hq",
                code = "SSVM-HQ-01",
                name = "${SchoolConstants.SCHOOL_NAME} (Main Campus)",
                city = "Musafirkhana",
                state = "Uttar Pradesh",
                udiseCode = "09180200104",
                affiliationNo = SchoolConstants.AFFILIATION,
                gstin = "09AABCS1429B1Z5",
                principalName = "Principal Office",
                phone = SchoolConstants.PHONE,
                studentCapacity = 1800,
                isHeadquarters = true,
                status = "Active",
            )
        )

        val DEFAULT_DEVICES = listOf(
            BiometricDevice(
                id = "dev-main-gate",
                deviceCode = "ESSL-MAIN-01",
                name = "Main Gate Dual RFID + Fingerprint",
                vendor = "eSSL / eTimeTrack",
                branchId = "branch-hq",
                locationGate = "Main Gate Entry",
                ipAddress = "192.168.1.201",
                port = 4370,
                mode = "Biometric + RFID",
                status = "Online",
            ),
            BiometricDevice(
                id = "dev-staff-room",
                deviceCode = "ZK-FACULTY-02",
                name = "Acharya Kaksh Biometric Terminal",
                vendor = "ZKTeco",
                branchId = "branch-hq",
                locationGate = "Faculty Lounge",
                ipAddress = "192.168.1.202",
                port = 4370,
                mode = "Face + Palm",
                status = "Online",
            ),
        )
    }

    private fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // =========================================================================
    // CMS OVERRIDES + FESTIVAL THEME (site_cms_overrides)
    // =========================================================================
    suspend fun readCachedCmsOverrides(): Map<String, String> {
        memoryCmsOverrides?.let { return it }
        val cached = cacheDao.getTable("site_cms_overrides_all") ?: return emptyMap()
        val arr = runCatching { JSONArray(cached.payloadJson) }.getOrNull() ?: return emptyMap()
        return parseOverridesArray(arr).also {
            if (it.isNotEmpty()) {
                memoryCmsOverrides = it
                memoryCmsFetchedAtMs = cached.updatedAtMs
            }
        }
    }

    private fun parseOverridesArray(arr: JSONArray): Map<String, String> {
        val map = linkedMapOf<String, String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val k = o.optString("override_key")
            if (k.isNotBlank()) map[k] = o.optString("override_value")
        }
        return map
    }

    suspend fun fetchAllCmsOverrides(forceRefresh: Boolean = false): Map<String, String> {
        val now = System.currentTimeMillis()
        val mem = memoryCmsOverrides
        if (!forceRefresh && mem != null && (now - memoryCmsFetchedAtMs) < 3_000L) {
            return mem
        }
        return cmsMutex.withLock {
            val againNow = System.currentTimeMillis()
            val againMem = memoryCmsOverrides
            if (!forceRefresh && againMem != null && (againNow - memoryCmsFetchedAtMs) < 3_000L) {
                return@withLock againMem
            }
            val arr = try {
                val res = api.selectArray("site_cms_overrides", "select=override_key,override_value", useAnonOnly = false)
                cacheDao.putTable(CachedTableEntity("site_cms_overrides_all", res.toString(), System.currentTimeMillis()))
                res
            } catch (_: Exception) {
                runCatching {
                    val res = api.selectArray("site_cms_overrides", "select=override_key,override_value", useAnonOnly = true)
                    cacheDao.putTable(CachedTableEntity("site_cms_overrides_all", res.toString(), System.currentTimeMillis()))
                    res
                }.getOrElse {
                    val cached = cacheDao.getTable("site_cms_overrides_all")
                    if (cached != null) JSONArray(cached.payloadJson) else JSONArray()
                }
            }
            val parsed = parseOverridesArray(arr)
            memoryCmsOverrides = parsed
            memoryCmsFetchedAtMs = System.currentTimeMillis()
            parsed
        }
    }

    suspend fun upsertCmsOverride(key: String, value: String, type: String = "text", updatedBy: String = "designer") {
        val row = JSONObject().apply {
            put("override_key", key)
            put("override_value", value)
            put("override_type", type)
            put("updated_by", updatedBy)
            put("updated_at", nowIso())
        }
        api.upsertRow("site_cms_overrides", row, "override_key")
        val updatedMap = (memoryCmsOverrides ?: emptyMap()) + (key to value)
        memoryCmsOverrides = updatedMap
        memoryCmsFetchedAtMs = System.currentTimeMillis()
    }

    suspend fun deleteCmsOverride(key: String) {
        api.deleteRows("site_cms_overrides", "override_key=eq.${SupabaseApi.encodeParam(key)}")
        memoryCmsOverrides = memoryCmsOverrides?.minus(key)
        memoryCmsFetchedAtMs = System.currentTimeMillis()
    }

    suspend fun uploadCmsCrestLogo(fileName: String, bytes: ByteArray, mimeType: String, updatedBy: String): String {
        val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val path = "cms/${System.currentTimeMillis()}_$safe"
        api.uploadStorageBytes(path, bytes, mimeType)
        val publicUrl = "${SupabaseConfig.url}/storage/v1/object/public/${SupabaseConfig.bucket}/$path"
        upsertCmsOverride("site.crest_logo", publicUrl, "image", updatedBy)
        return publicUrl
    }

    private suspend fun readErpJsonString(key: String): String? {
        val overrides = fetchAllCmsOverrides()
        return overrides[key]?.takeIf { it.isNotBlank() }
    }

    private suspend fun writeErpJsonString(key: String, json: String, actorName: String) {
        upsertCmsOverride(key, json, "meta", actorName)
    }

    // =========================================================================
    // ENTERPRISE ERP: BRANCHES, PAYROLL, ACCOUNTING, GATEWAY, BIOMETRIC, AUDIT
    // =========================================================================
    suspend fun loadBranches(): List<SchoolBranch> {
        val raw = readErpJsonString(KEY_BRANCHES) ?: return DEFAULT_BRANCHES
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return DEFAULT_BRANCHES
        if (arr.length() == 0) return DEFAULT_BRANCHES
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            SchoolBranch(
                id = o.optString("id"),
                code = o.optString("code"),
                name = o.optString("name"),
                city = o.optString("city"),
                state = o.optString("state"),
                udiseCode = o.optString("udiseCode"),
                affiliationNo = o.optString("affiliationNo"),
                gstin = o.optString("gstin"),
                principalName = o.optString("principalName"),
                phone = o.optString("phone"),
                studentCapacity = o.optInt("studentCapacity", 1200),
                enrolledStudents = o.optInt("enrolledStudents", 0),
                staffCount = o.optInt("staffCount", 0),
                isHeadquarters = o.optBoolean("isHeadquarters", false),
                status = o.optString("status", "Active"),
            )
        }
    }

    suspend fun saveBranch(branch: SchoolBranch, actor: RoleProfile): List<SchoolBranch> {
        val existing = loadBranches()
        val updated = existing.any { it.id == branch.id }
        val next = if (updated) existing.map { if (it.id == branch.id) branch else it } else existing + branch
        val arr = JSONArray()
        next.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id); put("code", b.code); put("name", b.name)
                put("city", b.city); put("state", b.state); put("udiseCode", b.udiseCode)
                put("affiliationNo", b.affiliationNo); put("gstin", b.gstin)
                put("principalName", b.principalName); put("phone", b.phone)
                put("studentCapacity", b.studentCapacity); put("enrolledStudents", b.enrolledStudents)
                put("staffCount", b.staffCount); put("isHeadquarters", b.isHeadquarters); put("status", b.status)
            })
        }
        writeErpJsonString(KEY_BRANCHES, arr.toString(), actor.userName)
        appendSecurityAuditEvent(
            branchId = branch.id,
            module = "Multi-Branch",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = if (updated) "BRANCH_UPDATED" else "BRANCH_CREATED",
            targetResource = "${branch.code} (${branch.name})",
            summary = "Saved campus branch configuration for ${branch.name} (${branch.city}, ${branch.state})",
        )
        return next
    }

    suspend fun deleteBranch(branchId: String, actor: RoleProfile): List<SchoolBranch> {
        require(branchId != "branch-hq") { "Primary headquarters branch cannot be deleted." }
        val existing = loadBranches()
        val target = existing.firstOrNull { it.id == branchId }
        val next = existing.filterNot { it.id == branchId }
        val arr = JSONArray()
        next.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id); put("code", b.code); put("name", b.name)
                put("city", b.city); put("state", b.state); put("udiseCode", b.udiseCode)
                put("affiliationNo", b.affiliationNo); put("gstin", b.gstin)
                put("principalName", b.principalName); put("phone", b.phone)
                put("studentCapacity", b.studentCapacity); put("isHeadquarters", b.isHeadquarters); put("status", b.status)
            })
        }
        writeErpJsonString(KEY_BRANCHES, arr.toString(), actor.userName)
        appendSecurityAuditEvent(
            branchId = "branch-hq",
            module = "Multi-Branch",
            severity = "WARN",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "BRANCH_REMOVED",
            targetResource = target?.name ?: branchId,
            summary = "Removed branch campus ${target?.name ?: branchId} from active registry",
        )
        return next
    }

    suspend fun loadSalaryProfiles(): List<StaffSalaryProfile> {
        val raw = readErpJsonString(KEY_SALARY_PROFILES) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            StaffSalaryProfile(
                staffId = o.optString("staffId"),
                staffEmail = o.optString("staffEmail"),
                staffName = o.optString("staffName"),
                designation = o.optString("designation"),
                department = o.optString("department"),
                branchId = o.optString("branchId", "branch-hq"),
                bankAccountMasked = o.optString("bankAccountMasked", "XXXX0000"),
                ifscCode = o.optString("ifscCode", "SBIN0000001"),
                panNo = o.optString("panNo"),
                uanNo = o.optString("uanNo"),
                basicPay = o.optDouble("basicPay", 18500.0),
                daPct = o.optDouble("daPct", 18.0),
                hraPct = o.optDouble("hraPct", 15.0),
                specialAllowance = o.optDouble("specialAllowance", 1500.0),
                pfEnabled = o.optBoolean("pfEnabled", true),
                esiEnabled = o.optBoolean("esiEnabled", true),
                professionalTax = o.optDouble("professionalTax", 200.0),
                tdsMonthly = o.optDouble("tdsMonthly", 0.0),
            )
        }
    }

    suspend fun saveSalaryProfile(profile: StaffSalaryProfile, actor: RoleProfile): List<StaffSalaryProfile> {
        val existing = loadSalaryProfiles()
        val next = if (existing.any { it.staffId == profile.staffId }) {
            existing.map { if (it.staffId == profile.staffId) profile else it }
        } else existing + profile
        val arr = JSONArray()
        next.forEach { s ->
            arr.put(JSONObject().apply {
                put("staffId", s.staffId); put("staffEmail", s.staffEmail); put("staffName", s.staffName)
                put("designation", s.designation); put("department", s.department); put("branchId", s.branchId)
                put("bankAccountMasked", s.bankAccountMasked); put("ifscCode", s.ifscCode)
                put("panNo", s.panNo); put("uanNo", s.uanNo)
                put("basicPay", s.basicPay); put("daPct", s.daPct); put("hraPct", s.hraPct)
                put("specialAllowance", s.specialAllowance); put("pfEnabled", s.pfEnabled)
                put("esiEnabled", s.esiEnabled); put("professionalTax", s.professionalTax); put("tdsMonthly", s.tdsMonthly)
            })
        }
        writeErpJsonString(KEY_SALARY_PROFILES, arr.toString(), actor.userName)
        appendSecurityAuditEvent(
            branchId = profile.branchId,
            module = "Payroll & HR",
            severity = "WARN",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "SALARY_SLAB_UPDATED",
            targetResource = "${profile.staffName} (${profile.staffEmail})",
            summary = "Updated salary profile: Basic ₹${profile.basicPay.toInt()}, DA ${profile.daPct}%, HRA ${profile.hraPct}%",
        )
        return next
    }

    suspend fun loadPayrollLines(): List<PayrollLineItem> {
        val raw = readErpJsonString(KEY_PAYROLL_LINES) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            PayrollLineItem(
                id = o.optString("id"),
                monthKey = o.optString("monthKey"),
                branchId = o.optString("branchId", "branch-hq"),
                staffId = o.optString("staffId"),
                staffEmail = o.optString("staffEmail"),
                staffName = o.optString("staffName"),
                designation = o.optString("designation"),
                workingDays = o.optInt("workingDays", 26),
                lwpDays = o.optInt("lwpDays", 0),
                basicPay = o.optDouble("basicPay", 0.0),
                daAmount = o.optDouble("daAmount", 0.0),
                hraAmount = o.optDouble("hraAmount", 0.0),
                specialAllowance = o.optDouble("specialAllowance", 0.0),
                grossEarnings = o.optDouble("grossEarnings", 0.0),
                pfEmployee = o.optDouble("pfEmployee", 0.0),
                pfEmployer = o.optDouble("pfEmployer", 0.0),
                esiEmployee = o.optDouble("esiEmployee", 0.0),
                professionalTax = o.optDouble("professionalTax", 0.0),
                tds = o.optDouble("tds", 0.0),
                lwpDeduction = o.optDouble("lwpDeduction", 0.0),
                totalDeductions = o.optDouble("totalDeductions", 0.0),
                netPay = o.optDouble("netPay", 0.0),
                status = o.optString("status", "Draft"),
                utrNumber = o.optString("utrNumber").takeIf { it.isNotBlank() && it != "null" },
                paidAt = o.optString("paidAt").takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }

    private fun serializePayrollLines(lines: List<PayrollLineItem>): String {
        val arr = JSONArray()
        lines.forEach { l ->
            arr.put(JSONObject().apply {
                put("id", l.id); put("monthKey", l.monthKey); put("branchId", l.branchId)
                put("staffId", l.staffId); put("staffEmail", l.staffEmail); put("staffName", l.staffName)
                put("designation", l.designation); put("workingDays", l.workingDays); put("lwpDays", l.lwpDays)
                put("basicPay", l.basicPay); put("daAmount", l.daAmount); put("hraAmount", l.hraAmount)
                put("specialAllowance", l.specialAllowance); put("grossEarnings", l.grossEarnings)
                put("pfEmployee", l.pfEmployee); put("pfEmployer", l.pfEmployer); put("esiEmployee", l.esiEmployee)
                put("professionalTax", l.professionalTax); put("tds", l.tds); put("lwpDeduction", l.lwpDeduction)
                put("totalDeductions", l.totalDeductions); put("netPay", l.netPay); put("status", l.status)
                if (!l.utrNumber.isNullOrBlank()) put("utrNumber", l.utrNumber)
                if (!l.paidAt.isNullOrBlank()) put("paidAt", l.paidAt)
            })
        }
        return arr.toString()
    }

    suspend fun savePayrollRunLines(newLines: List<PayrollLineItem>, monthKey: String, branchId: String, actor: RoleProfile): List<PayrollLineItem> {
        val existing = loadPayrollLines()
        val kept = existing.filterNot { it.monthKey == monthKey && it.branchId == branchId }
        val next = newLines + kept
        writeErpJsonString(KEY_PAYROLL_LINES, serializePayrollLines(next), actor.userName)
        val totalNet = newLines.sumOf { it.netPay }.toInt()
        appendSecurityAuditEvent(
            branchId = branchId,
            module = "Payroll & HR",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "PAYROLL_RUN_GENERATED",
            targetResource = "$monthKey ($branchId)",
            summary = "Processed $monthKey payroll batch for ${newLines.size} staff · Net Pay ₹$totalNet",
        )
        return next
    }

    suspend fun updatePayrollLineStatus(lineId: String, status: String, actor: RoleProfile, utrNumber: String? = null): List<PayrollLineItem> {
        val existing = loadPayrollLines()
        val target = existing.firstOrNull { it.id == lineId }
        val resolvedUtr = if (status == "Disbursed") {
            utrNumber?.takeIf { it.isNotBlank() } ?: target?.utrNumber ?: "UTR${System.currentTimeMillis().toString().takeLast(8)}"
        } else target?.utrNumber
        val next = existing.map { l ->
            if (l.id == lineId) l.copy(
                status = status,
                utrNumber = resolvedUtr,
                paidAt = if (status == "Disbursed") nowIso() else l.paidAt,
            ) else l
        }
        writeErpJsonString(KEY_PAYROLL_LINES, serializePayrollLines(next), actor.userName)
        if (target != null) {
            if (status == "Disbursed") {
                val voucherNo = "SAL-${target.monthKey}-${target.staffName.take(3).uppercase(Locale.US)}-${System.currentTimeMillis().toString().takeLast(4)}"
                postAccountingVoucher(
                    voucherNo = voucherNo,
                    voucherDate = todayIso(),
                    branchId = target.branchId,
                    voucherType = "Payment",
                    ledgerHead = "Staff Salaries & EPF",
                    partyName = target.staffName,
                    partyGstin = null,
                    hsnSacCode = "9992",
                    taxableAmount = target.netPay,
                    gstRate = 0,
                    supplyType = "Intra-State",
                    paymentMode = "Bank Transfer (NEFT)",
                    referenceNo = resolvedUtr ?: "UTR-${target.monthKey}",
                    narration = "Salary disbursement for ${target.monthKey} (${target.designation})",
                    sourceSystem = "Payroll",
                    actor = actor,
                )
            }
            appendSecurityAuditEvent(
                branchId = target.branchId,
                module = "Payroll & HR",
                severity = if (status == "Disbursed") "CRITICAL" else "WARN",
                actorName = actor.userName,
                actorRole = actor.role.wireValue,
                action = if (status == "Disbursed") "SALARY_DISBURSED" else "SALARY_APPROVED",
                targetResource = "${target.staffName} · ${target.monthKey}",
                summary = "$status net pay ₹${target.netPay.toInt()} for ${target.staffName}",
            )
        }
        return next
    }

    // =========================================================================
    // ACCOUNTING & GST VOUCHERS
    // =========================================================================
    suspend fun loadManualVouchers(): List<AccountingVoucher> {
        val raw = readErpJsonString(KEY_VOUCHERS) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            AccountingVoucher(
                id = o.optString("id"),
                voucherNo = o.optString("voucherNo"),
                voucherDate = o.optString("voucherDate"),
                branchId = o.optString("branchId", "branch-hq"),
                voucherType = o.optString("voucherType", "Receipt"),
                ledgerHead = o.optString("ledgerHead"),
                partyName = o.optString("partyName"),
                partyGstin = o.optString("partyGstin").takeIf { it.isNotBlank() && it != "null" },
                hsnSacCode = o.optString("hsnSacCode", "9992"),
                taxableAmount = o.optDouble("taxableAmount", 0.0),
                gstRate = o.optInt("gstRate", 0),
                supplyType = o.optString("supplyType", "Intra-State"),
                cgstAmount = o.optDouble("cgstAmount", 0.0),
                sgstAmount = o.optDouble("sgstAmount", 0.0),
                igstAmount = o.optDouble("igstAmount", 0.0),
                totalAmount = o.optDouble("totalAmount", 0.0),
                paymentMode = o.optString("paymentMode", "Cash"),
                referenceNo = o.optString("referenceNo"),
                narration = o.optString("narration"),
                sourceSystem = o.optString("sourceSystem", "Manual"),
                createdBy = o.optString("createdBy"),
                createdAt = o.optString("createdAt"),
            )
        }
    }

    suspend fun loadConsolidatedVouchers(branchId: String, feeRecords: List<FeeRecord>): List<AccountingVoucher> {
        val manual = loadManualVouchers()
        val manualRefs = manual.map { it.referenceNo }.toSet()
        val autoFees = feeRecords.filter { it.paidAmount > 0 && it.receiptNo !in manualRefs }.map { f ->
            AccountingVoucher(
                id = "fee-rec-${f.id}",
                voucherNo = f.receiptNo,
                voucherDate = f.paymentDate.ifBlank { f.createdAt.take(10) },
                branchId = "branch-hq",
                voucherType = "Receipt",
                ledgerHead = "Tuition & Academic Fees (Exempt)",
                partyName = "${f.studentName} (${f.className})",
                hsnSacCode = "999293",
                taxableAmount = f.paidAmount.toDouble(),
                gstRate = 0,
                supplyType = "Intra-State",
                totalAmount = f.paidAmount.toDouble(),
                paymentMode = f.paymentMode,
                referenceNo = f.receiptNo,
                narration = "Fee collection for ${f.feeMonth} · Roll ${f.studentRollNo}",
                sourceSystem = "Fee Ledger",
                createdBy = "Treasury Sync",
                createdAt = f.createdAt,
            )
        }
        return (manual + autoFees)
            .filter { branchId == "all" || it.branchId == branchId || it.branchId == "branch-hq" }
            .sortedByDescending { it.voucherDate }
    }

    private fun serializeVouchers(vouchers: List<AccountingVoucher>): String {
        val arr = JSONArray()
        vouchers.forEach { v ->
            arr.put(JSONObject().apply {
                put("id", v.id); put("voucherNo", v.voucherNo); put("voucherDate", v.voucherDate)
                put("branchId", v.branchId); put("voucherType", v.voucherType); put("ledgerHead", v.ledgerHead)
                put("partyName", v.partyName); if (!v.partyGstin.isNullOrBlank()) put("partyGstin", v.partyGstin)
                put("hsnSacCode", v.hsnSacCode); put("taxableAmount", v.taxableAmount); put("gstRate", v.gstRate)
                put("supplyType", v.supplyType); put("cgstAmount", v.cgstAmount); put("sgstAmount", v.sgstAmount)
                put("igstAmount", v.igstAmount); put("totalAmount", v.totalAmount); put("paymentMode", v.paymentMode)
                put("referenceNo", v.referenceNo); put("narration", v.narration); put("sourceSystem", v.sourceSystem)
                put("createdBy", v.createdBy); put("createdAt", v.createdAt)
            })
        }
        return arr.toString()
    }

    suspend fun postAccountingVoucher(
        voucherNo: String,
        voucherDate: String,
        branchId: String,
        voucherType: String,
        ledgerHead: String,
        partyName: String,
        partyGstin: String?,
        hsnSacCode: String,
        taxableAmount: Double,
        gstRate: Int,
        supplyType: String,
        paymentMode: String,
        referenceNo: String,
        narration: String,
        sourceSystem: String = "Manual",
        actor: RoleProfile,
    ): List<AccountingVoucher> {
        val gst = EnterpriseErpLogic.computeGstBreakdown(taxableAmount, gstRate, supplyType)
        val voucher = AccountingVoucher(
            id = "vch-${System.currentTimeMillis()}-${(1000..9999).random()}",
            voucherNo = voucherNo.trim(),
            voucherDate = voucherDate,
            branchId = branchId,
            voucherType = voucherType,
            ledgerHead = ledgerHead,
            partyName = partyName.trim(),
            partyGstin = partyGstin?.trim()?.uppercase(Locale.US)?.takeIf { it.isNotBlank() },
            hsnSacCode = hsnSacCode.trim().ifBlank { "9992" },
            taxableAmount = gst.taxableAmount,
            gstRate = gstRate,
            supplyType = supplyType,
            cgstAmount = gst.cgstAmount,
            sgstAmount = gst.sgstAmount,
            igstAmount = gst.igstAmount,
            totalAmount = gst.totalAmount,
            paymentMode = paymentMode,
            referenceNo = referenceNo.trim(),
            narration = narration.trim(),
            sourceSystem = sourceSystem,
            createdBy = actor.userName,
            createdAt = nowIso(),
        )
        val next = listOf(voucher) + loadManualVouchers()
        writeErpJsonString(KEY_VOUCHERS, serializeVouchers(next), actor.userName)
        appendSecurityAuditEvent(
            branchId = voucher.branchId,
            module = "Accounting & GST",
            severity = if (voucher.totalAmount >= 50000.0) "WARN" else "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "VOUCHER_POSTED",
            targetResource = "${voucher.voucherNo} (${voucher.ledgerHead})",
            summary = "${voucher.voucherType} voucher ₹${voucher.totalAmount.toInt()} (GST ${voucher.gstRate}%) posted for ${voucher.partyName}",
        )
        return next
    }

    suspend fun deleteAccountingVoucher(voucherId: String, actor: RoleProfile): List<AccountingVoucher> {
        val existing = loadManualVouchers()
        val target = existing.firstOrNull { it.id == voucherId }
        val next = existing.filterNot { it.id == voucherId }
        writeErpJsonString(KEY_VOUCHERS, serializeVouchers(next), actor.userName)
        if (target != null) {
            appendSecurityAuditEvent(
                branchId = target.branchId,
                module = "Accounting & GST",
                severity = "CRITICAL",
                actorName = actor.userName,
                actorRole = actor.role.wireValue,
                action = "VOUCHER_DELETED",
                targetResource = target.voucherNo,
                summary = "Deleted manual ${target.voucherType} voucher ${target.voucherNo} (₹${target.totalAmount.toInt()})",
            )
        }
        return next
    }

    // =========================================================================
    // PAYMENT GATEWAY CONFIG & ORDERS
    // =========================================================================
    suspend fun loadGatewayConfig(): PaymentGatewayConfig {
        val raw = readErpJsonString(KEY_GATEWAY_CONFIG) ?: return PaymentGatewayConfig()
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return PaymentGatewayConfig()
        return PaymentGatewayConfig(
            provider = o.optString("provider", "Razorpay"),
            mode = o.optString("mode", "Test"),
            merchantDisplayName = o.optString("merchantDisplayName", SchoolConstants.SCHOOL_NAME),
            merchantKeyId = o.optString("merchantKeyId"),
            upiVpa = o.optString("upiVpa", "ssvm.fees@sbi"),
            webhookEndpoint = o.optString("webhookEndpoint", "/api/payments/webhook"),
            autoReconcile = o.optBoolean("autoReconcile", true),
            convenienceFeePct = o.optDouble("convenienceFeePct", 0.0),
            updatedAt = o.optString("updatedAt"),
        )
    }

    suspend fun saveGatewayConfig(config: PaymentGatewayConfig, actor: RoleProfile): PaymentGatewayConfig {
        val clean = config.copy(
            merchantDisplayName = config.merchantDisplayName.trim().ifBlank { SchoolConstants.SCHOOL_NAME },
            merchantKeyId = config.merchantKeyId.trim(),
            upiVpa = config.upiVpa.trim(),
            webhookEndpoint = config.webhookEndpoint.trim().ifBlank { "/api/payments/webhook" },
            updatedAt = nowIso(),
        )
        val json = JSONObject().apply {
            put("provider", clean.provider); put("mode", clean.mode)
            put("merchantDisplayName", clean.merchantDisplayName); put("merchantKeyId", clean.merchantKeyId)
            put("upiVpa", clean.upiVpa); put("webhookEndpoint", clean.webhookEndpoint)
            put("autoReconcile", clean.autoReconcile); put("convenienceFeePct", clean.convenienceFeePct)
            put("updatedAt", clean.updatedAt)
        }.toString()
        writeErpJsonString(KEY_GATEWAY_CONFIG, json, actor.userName)
        appendSecurityAuditEvent(
            branchId = "branch-hq",
            module = "Payment Gateway",
            severity = "CRITICAL",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "GATEWAY_CONFIG_CHANGED",
            targetResource = "${clean.provider} (${clean.mode})",
            summary = "Updated payment gateway: ${clean.provider} · UPI ${clean.upiVpa} · Mode ${clean.mode}",
        )
        return clean
    }

    suspend fun loadGatewayOrders(): List<GatewayOrderRecord> {
        val raw = readErpJsonString(KEY_GATEWAY_ORDERS) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            GatewayOrderRecord(
                id = o.optString("id"),
                orderId = o.optString("orderId"),
                branchId = o.optString("branchId", "branch-hq"),
                studentId = o.optString("studentId"),
                studentName = o.optString("studentName"),
                rollNo = o.optString("rollNo"),
                className = o.optString("className"),
                feeMonths = o.optString("feeMonths"),
                baseAmount = o.optDouble("baseAmount", 0.0),
                convenienceFee = o.optDouble("convenienceFee", 0.0),
                totalPayable = o.optDouble("totalPayable", 0.0),
                rail = o.optString("rail", "UPI Intent"),
                provider = o.optString("provider", "Razorpay"),
                gatewayTxnId = o.optString("gatewayTxnId"),
                utrNo = o.optString("utrNo"),
                status = o.optString("status", "Initiated"),
                receiptNo = o.optString("receiptNo").takeIf { it.isNotBlank() && it != "null" },
                createdAt = o.optString("createdAt"),
                settledAt = o.optString("settledAt").takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }

    private fun serializeGatewayOrders(orders: List<GatewayOrderRecord>): String {
        val arr = JSONArray()
        orders.forEach { o ->
            arr.put(JSONObject().apply {
                put("id", o.id); put("orderId", o.orderId); put("branchId", o.branchId)
                put("studentId", o.studentId); put("studentName", o.studentName); put("rollNo", o.rollNo)
                put("className", o.className); put("feeMonths", o.feeMonths)
                put("baseAmount", o.baseAmount); put("convenienceFee", o.convenienceFee); put("totalPayable", o.totalPayable)
                put("rail", o.rail); put("provider", o.provider); put("gatewayTxnId", o.gatewayTxnId)
                put("utrNo", o.utrNo); put("status", o.status)
                if (!o.receiptNo.isNullOrBlank()) put("receiptNo", o.receiptNo)
                put("createdAt", o.createdAt)
                if (!o.settledAt.isNullOrBlank()) put("settledAt", o.settledAt)
            })
        }
        return arr.toString()
    }

    suspend fun createGatewayOrder(order: GatewayOrderRecord, actor: RoleProfile): List<GatewayOrderRecord> {
        val next = listOf(order) + loadGatewayOrders()
        writeErpJsonString(KEY_GATEWAY_ORDERS, serializeGatewayOrders(next), actor.userName)
        appendSecurityAuditEvent(
            branchId = order.branchId,
            module = "Payment Gateway",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "PAYMENT_ORDER_INITIATED",
            targetResource = order.orderId,
            summary = "Initiated ${order.rail} fee order ₹${order.totalPayable.toInt()} for ${order.studentName} (${order.className})",
        )
        return next
    }

    suspend fun reconcileGatewayOrder(
        order: GatewayOrderRecord,
        utrNo: String,
        student: StudentRecord?,
        sessionYear: String,
        actor: RoleProfile,
    ): Pair<List<GatewayOrderRecord>, String> {
        val cleanUtr = utrNo.trim()
        require(cleanUtr.length >= 4) { "Enter a valid UTR / Transaction Reference (4+ chars)." }
        val receiptNo = if (student != null) {
            baseRepo.collectFeePayment(
                student = student,
                sessionYear = sessionYear,
                feeMonths = order.feeMonths,
                amountPaid = order.baseAmount.toInt().coerceAtLeast(1),
                paymentMode = "UPI / Online",
                remarks = "${order.provider} ${order.rail} · Order ${order.orderId} · UTR $cleanUtr",
                collectedBy = actor.userName,
            ).receiptNo
        } else {
            "SSVM-PG-${System.currentTimeMillis().toString().takeLast(6)}"
        }
        val next = loadGatewayOrders().map { o ->
            if (o.id == order.id) o.copy(utrNo = cleanUtr, status = "Reconciled", receiptNo = receiptNo, settledAt = nowIso()) else o
        }
        writeErpJsonString(KEY_GATEWAY_ORDERS, serializeGatewayOrders(next), actor.userName)
        postAccountingVoucher(
            voucherNo = receiptNo,
            voucherDate = todayIso(),
            branchId = order.branchId,
            voucherType = "Receipt",
            ledgerHead = "Online Fee Gateway Settlement",
            partyName = "${order.studentName} (${order.className})",
            partyGstin = null,
            hsnSacCode = "999293",
            taxableAmount = order.baseAmount,
            gstRate = 0,
            supplyType = "Intra-State",
            paymentMode = "${order.provider} · ${order.rail}",
            referenceNo = receiptNo,
            narration = "Gateway Order ${order.orderId} reconciled with UTR $cleanUtr",
            sourceSystem = "Payment Gateway",
            actor = actor,
        )
        appendSecurityAuditEvent(
            branchId = order.branchId,
            module = "Payment Gateway",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "PAYMENT_RECONCILED",
            targetResource = "${order.orderId} -> $receiptNo",
            summary = "Reconciled gateway payment ₹${order.baseAmount.toInt()} (UTR $cleanUtr) -> Receipt $receiptNo",
        )
        return next to receiptNo
    }

    // =========================================================================
    // BIOMETRIC & RFID HARDWARE INTEGRATION
    // =========================================================================
    suspend fun loadBiometricDevices(): List<BiometricDevice> {
        val raw = readErpJsonString(KEY_BIOMETRIC_DEVICES) ?: return DEFAULT_DEVICES
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return DEFAULT_DEVICES
        if (arr.length() == 0) return DEFAULT_DEVICES
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            BiometricDevice(
                id = o.optString("id"),
                deviceCode = o.optString("deviceCode"),
                name = o.optString("name"),
                vendor = o.optString("vendor"),
                branchId = o.optString("branchId", "branch-hq"),
                locationGate = o.optString("locationGate"),
                ipAddress = o.optString("ipAddress"),
                port = o.optInt("port", 4370),
                mode = o.optString("mode", "Biometric + RFID"),
                status = o.optString("status", "Online"),
                lastSyncAt = o.optString("lastSyncAt"),
            )
        }
    }

    suspend fun saveBiometricDevice(device: BiometricDevice, actor: RoleProfile): List<BiometricDevice> {
        val existing = loadBiometricDevices()
        val next = if (existing.any { it.id == device.id }) existing.map { if (it.id == device.id) device else it }
        else listOf(device) + existing
        val arr = JSONArray()
        next.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id); put("deviceCode", d.deviceCode); put("name", d.name)
                put("vendor", d.vendor); put("branchId", d.branchId); put("locationGate", d.locationGate)
                put("ipAddress", d.ipAddress); put("port", d.port); put("mode", d.mode)
                put("status", d.status); put("lastSyncAt", d.lastSyncAt)
            })
        }
        writeErpJsonString(KEY_BIOMETRIC_DEVICES, arr.toString(), actor.userName)
        appendSecurityAuditEvent(
            branchId = device.branchId,
            module = "Biometric & RFID",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "DEVICE_REGISTERED",
            targetResource = "${device.deviceCode} (${device.ipAddress}:${device.port})",
            summary = "Configured ${device.vendor} terminal ${device.name} at ${device.locationGate}",
        )
        return next
    }

    suspend fun loadIdentityBindings(): List<IdentityTokenBinding> {
        val raw = readErpJsonString(KEY_IDENTITY_BINDINGS) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            IdentityTokenBinding(
                id = o.optString("id"),
                holderType = o.optString("holderType", "Student"),
                holderId = o.optString("holderId"),
                holderName = o.optString("holderName"),
                identifierLabel = o.optString("identifierLabel"),
                classOrDept = o.optString("classOrDept"),
                rfidUid = o.optString("rfidUid"),
                biometricUserId = o.optString("biometricUserId"),
                branchId = o.optString("branchId", "branch-hq"),
                active = o.optBoolean("active", true),
            )
        }
    }

    suspend fun saveIdentityBinding(binding: IdentityTokenBinding, actor: RoleProfile): List<IdentityTokenBinding> {
        val existing = loadIdentityBindings()
        val next = if (existing.any { it.holderId == binding.holderId }) existing.map { if (it.holderId == binding.holderId) binding else it }
        else listOf(binding) + existing
        val arr = JSONArray()
        next.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id); put("holderType", b.holderType); put("holderId", b.holderId)
                put("holderName", b.holderName); put("identifierLabel", b.identifierLabel)
                put("classOrDept", b.classOrDept); put("rfidUid", b.rfidUid)
                put("biometricUserId", b.biometricUserId); put("branchId", b.branchId); put("active", b.active)
            })
        }
        writeErpJsonString(KEY_IDENTITY_BINDINGS, arr.toString(), actor.userName)
        appendSecurityAuditEvent(
            branchId = binding.branchId,
            module = "Biometric & RFID",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "CREDENTIAL_BOUND",
            targetResource = "${binding.holderName} (${binding.rfidUid.ifBlank { binding.biometricUserId }})",
            summary = "Bound RFID ${binding.rfidUid.ifBlank { "—" }} / Biometric ID ${binding.biometricUserId.ifBlank { "—" }} to ${binding.holderName}",
        )
        return next
    }

    suspend fun loadBiometricPunches(): List<BiometricPunchEvent> {
        val raw = readErpJsonString(KEY_BIOMETRIC_PUNCHES) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            BiometricPunchEvent(
                id = o.optString("id"),
                deviceCode = o.optString("deviceCode"),
                branchId = o.optString("branchId", "branch-hq"),
                holderType = o.optString("holderType", "Student"),
                holderId = o.optString("holderId"),
                holderName = o.optString("holderName"),
                classOrDept = o.optString("classOrDept"),
                credentialUsed = o.optString("credentialUsed"),
                direction = o.optString("direction", "IN"),
                punchedAt = o.optString("punchedAt"),
                attendanceStatus = o.optString("attendanceStatus", "Present"),
                syncedToSupabase = o.optBoolean("syncedToSupabase", false),
            )
        }
    }

    suspend fun syncBiometricPunchesToAttendance(
        rawPunches: List<ParsedBiometricRawPunch>,
        bindings: List<IdentityTokenBinding>,
        students: List<StudentRecord>,
        branchId: String,
        actor: RoleProfile,
    ): Pair<List<BiometricPunchEvent>, Int> {
        val studentById = students.associateBy { it.id }
        val events = mutableListOf<BiometricPunchEvent>()
        val attendanceBatch = mutableListOf<AttendanceRecord>()
        for (raw in rawPunches) {
            val tokenLower = raw.credentialOrUid.trim().lowercase(Locale.US)
            val binding = bindings.firstOrNull {
                it.active && (it.rfidUid.trim().lowercase(Locale.US) == tokenLower ||
                    it.biometricUserId.trim().lowercase(Locale.US) == tokenLower)
            }
            val directStudent = if (binding == null) {
                students.firstOrNull {
                    it.admissionNo.trim().lowercase(Locale.US) == tokenLower ||
                        it.rollNo.trim().lowercase(Locale.US) == tokenLower
                }
            } else null
            val matchedStudent = if (binding?.holderType == "Student") studentById[binding.holderId] else directStudent
            val status = EnterpriseErpLogic.determinePunchAttendanceStatus(raw.punchedAt, "08:30")
            val holderType = binding?.holderType ?: if (matchedStudent != null) "Student" else "Staff"
            val holderId = binding?.holderId ?: matchedStudent?.id ?: raw.credentialOrUid
            val holderName = binding?.holderName ?: matchedStudent?.name ?: "Unmapped Card (${raw.credentialOrUid})"
            val classOrDept = binding?.classOrDept ?: matchedStudent?.let { "${it.className}-${it.section}" } ?: "Unassigned"
            var synced = false
            if (matchedStudent != null && raw.direction == "IN") {
                val dateKey = raw.punchedAt.take(10)
                attendanceBatch.add(
                    AttendanceRecord(
                        id = "${matchedStudent.id}_$dateKey",
                        studentId = matchedStudent.id,
                        attendanceDate = dateKey,
                        className = matchedStudent.className,
                        section = matchedStudent.section,
                        status = status,
                    )
                )
                synced = true
            }
            events.add(
                BiometricPunchEvent(
                    id = "pch-${System.currentTimeMillis()}-${(1000..9999).random()}",
                    deviceCode = raw.deviceCode,
                    branchId = branchId,
                    holderType = holderType,
                    holderId = holderId,
                    holderName = holderName,
                    classOrDept = classOrDept,
                    credentialUsed = raw.credentialOrUid,
                    direction = raw.direction,
                    punchedAt = raw.punchedAt,
                    attendanceStatus = status,
                    syncedToSupabase = synced,
                )
            )
        }
        var syncedCount = 0
        if (attendanceBatch.isNotEmpty()) {
            val grouped = attendanceBatch.groupBy { Triple(it.attendanceDate, it.className, it.section) }
            grouped.forEach { (key, list) ->
                baseRepo.saveAttendanceBatch(list, key.first, key.second, key.third)
            }
            syncedCount = attendanceBatch.size
        }
        val next = (events + loadBiometricPunches()).take(250)
        val arr = JSONArray()
        next.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id); put("deviceCode", p.deviceCode); put("branchId", p.branchId)
                put("holderType", p.holderType); put("holderId", p.holderId); put("holderName", p.holderName)
                put("classOrDept", p.classOrDept); put("credentialUsed", p.credentialUsed)
                put("direction", p.direction); put("punchedAt", p.punchedAt)
                put("attendanceStatus", p.attendanceStatus); put("syncedToSupabase", p.syncedToSupabase)
            })
        }
        writeErpJsonString(KEY_BIOMETRIC_PUNCHES, arr.toString(), actor.userName)
        appendSecurityAuditEvent(
            branchId = branchId,
            module = "Biometric & RFID",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "BIOMETRIC_SYNC_BATCH",
            targetResource = "${events.size} punches",
            summary = "Processed ${events.size} RFID/Biometric punch event(s); synced $syncedCount student attendance record(s) to Supabase",
        )
        return next to syncedCount
    }

    // =========================================================================
    // SECURITY AUDIT LOGS (HASH-CHAINED + EXAM AUDIT MERGE)
    // =========================================================================
    suspend fun loadEnterpriseAuditLogs(): List<SecurityAuditEntry> {
        val raw = readErpJsonString(KEY_AUDIT_LOGS) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            SecurityAuditEntry(
                id = o.optString("id"),
                timestamp = o.optString("timestamp"),
                branchId = o.optString("branchId", "branch-hq"),
                module = o.optString("module"),
                severity = o.optString("severity", "INFO"),
                actorName = o.optString("actorName"),
                actorRole = o.optString("actorRole"),
                action = o.optString("action"),
                targetResource = o.optString("targetResource"),
                summary = o.optString("summary"),
                metadataJson = o.optString("metadataJson", "{}"),
                userAgentShort = o.optString("userAgentShort", "Android App"),
                prevHash = o.optString("prevHash"),
                entryHash = o.optString("entryHash"),
            )
        }
    }

    suspend fun appendSecurityAuditEvent(
        branchId: String,
        module: String,
        severity: String,
        actorName: String,
        actorRole: String,
        action: String,
        targetResource: String,
        summary: String,
        metadataJson: String = "{}",
    ): SecurityAuditEntry {
        val existing = loadEnterpriseAuditLogs()
        val headHash = existing.firstOrNull()?.entryHash ?: "GENESIS_00000000"
        val entry = EnterpriseErpLogic.createChainedAuditEntry(
            timestamp = nowIso(),
            branchId = branchId.ifBlank { "branch-hq" },
            module = module,
            severity = severity,
            actorName = actorName,
            actorRole = actorRole,
            action = action,
            targetResource = targetResource,
            summary = summary,
            metadataJson = metadataJson,
            userAgentShort = "SARASWATI Android",
            previousHeadHash = headHash,
        )
        val next = (listOf(entry) + existing).take(400)
        val arr = JSONArray()
        next.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id); put("timestamp", e.timestamp); put("branchId", e.branchId)
                put("module", e.module); put("severity", e.severity); put("actorName", e.actorName)
                put("actorRole", e.actorRole); put("action", e.action); put("targetResource", e.targetResource)
                put("summary", e.summary); put("metadataJson", e.metadataJson); put("userAgentShort", e.userAgentShort)
                put("prevHash", e.prevHash); put("entryHash", e.entryHash)
            })
        }
        runCatching { writeErpJsonString(KEY_AUDIT_LOGS, arr.toString(), actorName) }
        return entry
    }

    // =========================================================================
    // SECTION 17 EXAM ENGINE FULL SUPABASE CRUD
    // =========================================================================
    suspend fun fetchClassExamSchemes(sessionYear: String): List<ClassExamSchemeRecord> {
        val arr = api.selectArray(
            "class_exam_schemes",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&order=display_order.asc",
        )
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            ClassExamSchemeRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year", sessionYear),
                className = o.optString("class_name"),
                examTerm = o.optString("exam_term"),
                subjectName = o.optString("subject_name"),
                maxWritten = o.optDouble("max_written", 70.0),
                maxOral = o.optDouble("max_oral", 0.0),
                maxPractical = o.optDouble("max_practical", 30.0),
                includeInTotal = o.optBoolean("include_in_total", true),
                displayOrder = o.optInt("display_order", 1),
                teacherPin = o.optString("teacher_pin").takeIf { it.isNotBlank() && it != "null" },
                createdBy = o.optString("created_by").takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }

    suspend fun upsertClassExamScheme(scheme: ClassExamSchemeRecord) {
        val payload = JSONObject().apply {
            put("session_year", scheme.sessionYear)
            put("class_name", scheme.className)
            put("exam_term", scheme.examTerm)
            put("subject_name", scheme.subjectName.trim())
            put("max_written", scheme.maxWritten.coerceAtLeast(0.0))
            put("max_oral", scheme.maxOral.coerceAtLeast(0.0))
            put("max_practical", scheme.maxPractical.coerceAtLeast(0.0))
            put("include_in_total", scheme.includeInTotal)
            put("display_order", scheme.displayOrder.coerceAtLeast(1))
            put("teacher_pin", scheme.teacherPin?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            if (!scheme.createdBy.isNullOrBlank()) put("created_by", scheme.createdBy)
        }
        api.upsertRow("class_exam_schemes", payload, "session_year,class_name,exam_term,subject_name")
    }

    suspend fun resetSubjectPinForClass(sessionYear: String, className: String, subjectName: String, pin: String) {
        require(Regex("^\\d{4}$").matches(pin)) { "Subject PIN must be exactly 4 digits." }
        api.patchRows(
            "class_exam_schemes",
            "session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&class_name=eq.${SupabaseApi.encodeParam(className)}&subject_name=eq.${SupabaseApi.encodeParam(subjectName.trim())}",
            JSONObject().put("teacher_pin", pin),
        )
    }

    suspend fun upsertTermLedgerRows(rows: List<TermLedgerEntryRecord>, updatedBy: String): Boolean {
        if (rows.isEmpty()) return true
        val now = nowIso()
        val arr = JSONArray()
        val dedup = rows.associateBy {
            "${it.sessionYear}::${it.examTerm}::${it.className}::${it.studentRollNo.trim()}::${it.subjectName.trim()}"
        }
        dedup.values.forEach { r ->
            val w = if (r.isAbsent) 0.0 else r.writtenMarks.coerceAtLeast(0.0)
            val o = if (r.isAbsent) 0.0 else r.oralMarks.coerceAtLeast(0.0)
            val p = if (r.isAbsent) 0.0 else r.practicalMarks.coerceAtLeast(0.0)
            val g = if (r.isAbsent) 0.0 else r.graceMarks.coerceAtLeast(0.0)
            val tot = kotlin.math.round((w + o + p + g) * 10.0) / 10.0
            arr.put(JSONObject().apply {
                put("session_year", r.sessionYear)
                put("class_name", r.className)
                put("section", r.section.ifBlank { "A" })
                put("exam_term", r.examTerm)
                put("student_roll_no", r.studentRollNo.trim())
                put("student_name", r.studentName.trim())
                put("subject_name", r.subjectName.trim())
                put("written_marks", w)
                put("oral_marks", o)
                put("practical_marks", p)
                put("grace_marks", g)
                put("is_supplementary", r.isSupplementary)
                put("total_marks", tot)
                put("is_absent", r.isAbsent)
                put("updated_by", updatedBy)
                put("updated_at", now)
            })
        }
        val first = rows.first()
        return baseRepo.executeWithOfflineQueue(
            tableName = "student_exam_ledger",
            method = "UPSERT",
            bodyJson = arr.toString(),
            filterQuery = "session_year=eq.${SupabaseApi.encodeParam(first.sessionYear)}&exam_term=eq.${SupabaseApi.encodeParam(first.examTerm)}&class_name=eq.${SupabaseApi.encodeParam(first.className)}&subject_name=eq.${SupabaseApi.encodeParam(first.subjectName)}",
            onConflict = "session_year,exam_term,class_name,student_roll_no,subject_name",
            recordKey = "${first.className} · ${first.subjectName} (${first.examTerm})",
            summaryLabel = "Exam Ledger ${first.className} · ${first.subjectName} (${rows.size} students)",
            baseRemoteUpdatedAtIso = first.updatedAt,
        ) {
            api.upsertRows("student_exam_ledger", arr, "session_year,exam_term,class_name,student_roll_no,subject_name")
        }
    }

    suspend fun upsertExamPublishSetting(
        sessionYear: String,
        className: String,
        examTerm: String,
        workflowStage: String? = null,
        resultStatus: String? = null,
        publishAt: String? = null,
        isLocked: Boolean? = null,
        principalObjectionNote: String? = null,
        publishedByCt: String? = null,
        principalSigUrl: String? = null,
        classTeacherSigUrl: String? = null,
    ) {
        val payload = JSONObject().apply {
            put("session_year", sessionYear)
            put("class_name", className)
            put("exam_term", examTerm)
            if (workflowStage != null) put("workflow_stage", workflowStage)
            if (resultStatus != null) put("result_status", resultStatus)
            if (publishAt != null) put("publish_at", publishAt.ifBlank { JSONObject.NULL })
            if (isLocked != null) put("is_locked", isLocked)
            if (principalObjectionNote != null) put("principal_objection_note", principalObjectionNote.ifBlank { JSONObject.NULL })
            if (publishedByCt != null) put("published_by_ct", publishedByCt)
            if (principalSigUrl != null) put("principal_sig_url", principalSigUrl)
            if (classTeacherSigUrl != null) put("class_teacher_sig_url", classTeacherSigUrl)
        }
        api.upsertRow("exam_publish_settings", payload, "session_year,class_name,exam_term")
    }

    suspend fun fetchStudentEvaluationMeta(sessionYear: String): List<StudentEvaluationMetaRecord> {
        val arr = api.selectArray(
            "student_evaluation_meta",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&order=student_roll_no.asc",
        )
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            StudentEvaluationMetaRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year", sessionYear),
                className = o.optString("class_name"),
                studentRollNo = o.optString("student_roll_no"),
                hyNeatHome = o.optInt("hy_neat_home", 8),
                yrNeatHome = o.optInt("yr_neat_home", 8),
                hySelfStudy = o.optInt("hy_self_study", 8),
                yrSelfStudy = o.optInt("yr_self_study", 8),
                hyCoAction = o.optInt("hy_co_action", 8),
                yrCoAction = o.optInt("yr_co_action", 8),
                attendanceSummary = o.optString("attendance_summary"),
                levelRemark = o.optString("level_remark"),
                updatedAt = o.optString("updated_at"),
            )
        }
    }

    suspend fun upsertStudentEvaluationMeta(rows: List<StudentEvaluationMetaRecord>) {
        if (rows.isEmpty()) return
        val now = nowIso()
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("session_year", r.sessionYear)
                put("class_name", r.className)
                put("student_roll_no", r.studentRollNo)
                put("hy_neat_home", r.hyNeatHome.coerceIn(0, 10))
                put("yr_neat_home", r.yrNeatHome.coerceIn(0, 10))
                put("hy_self_study", r.hySelfStudy.coerceIn(0, 10))
                put("yr_self_study", r.yrSelfStudy.coerceIn(0, 10))
                put("hy_co_action", r.hyCoAction.coerceIn(0, 10))
                put("yr_co_action", r.yrCoAction.coerceIn(0, 10))
                put("attendance_summary", r.attendanceSummary)
                put("level_remark", r.levelRemark)
                put("updated_at", now)
            })
        }
        api.upsertRows("student_evaluation_meta", arr, "session_year,class_name,student_roll_no")
    }

    suspend fun fetchTeacherSubjectAssignments(): List<TeacherSubjectAssignmentRecord> {
        val arr = api.selectArray("teacher_subject_assignments", "select=*&order=class_name.asc,subject_name.asc")
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            TeacherSubjectAssignmentRecord(
                id = o.optString("id"),
                teacherEmail = o.optString("teacher_email"),
                teacherName = o.optString("teacher_name"),
                className = o.optString("class_name"),
                subjectName = o.optString("subject_name"),
                isSubmitted = o.optBoolean("is_submitted", false),
                submittedAt = o.optString("submitted_at").takeIf { it.isNotBlank() && it != "null" },
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun upsertTeacherSubjectAssignment(
        teacherEmail: String,
        teacherName: String,
        className: String,
        subjectName: String,
        isSubmitted: Boolean = false,
    ) {
        val row = JSONObject().apply {
            put("teacher_email", teacherEmail.trim().lowercase(Locale.US))
            put("teacher_name", teacherName.trim())
            put("class_name", className)
            put("subject_name", subjectName.trim())
            put("is_submitted", isSubmitted)
            put("submitted_at", if (isSubmitted) nowIso() else JSONObject.NULL)
        }
        api.upsertRow("teacher_subject_assignments", row, "teacher_email,class_name,subject_name")
    }

    suspend fun deleteTeacherSubjectAssignment(id: String) {
        api.deleteRows("teacher_subject_assignments", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    suspend fun fetchExamAuditLogs(limit: Int = 60): List<ExamAuditLogRecord> {
        val arr = api.selectArray("exam_audit_logs", "select=*&order=created_at.desc&limit=$limit")
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            ExamAuditLogRecord(
                id = o.optString("id"),
                actorName = o.optString("actor_name"),
                actorRole = o.optString("actor_role"),
                actionSummary = o.optString("action_summary"),
                className = o.optString("class_name"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun appendExamAuditLog(actorName: String, actorRole: String, actionSummary: String, className: String) {
        runCatching {
            api.insertRow(
                "exam_audit_logs",
                JSONObject().apply {
                    put("actor_name", actorName)
                    put("actor_role", actorRole)
                    put("action_summary", actionSummary)
                    put("class_name", className)
                },
            )
        }
    }

    suspend fun fetchPublicReportCardVerification(
        sessionYear: String,
        className: String,
        rollNo: String,
    ): PublicReportCardVerificationResult {
        if (!SupabaseConfig.isConfigured) {
            return verifyReportCardFromLocalCache(sessionYear, className, rollNo)
        }
        val pubArr = runCatching {
            api.selectArray(
                "exam_publish_settings",
                "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&class_name=eq.${SupabaseApi.encodeParam(className)}",
                useAnonOnly = true,
            )
        }.getOrElse { err ->
            if (SupabaseConfig.isBackendKeyIssue(err)) {
                return verifyReportCardFromLocalCache(sessionYear, className, rollNo)
            }
            return PublicReportCardVerificationResult(
                verified = false,
                reason = "Live verification offline right now. Please retry when internet is available.",
            )
        }
        val settings = (0 until pubArr.length()).mapNotNull { i ->
            val o = pubArr.optJSONObject(i) ?: return@mapNotNull null
            ExamPublishSettingRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                className = o.optString("class_name"),
                examTerm = o.optString("exam_term"),
                workflowStage = o.optString("workflow_stage", "1_SUBJECT_ENTRY"),
                resultStatus = o.optString("result_status", "Draft"),
                publishAt = o.optString("publish_at").takeIf { v -> v.isNotBlank() && v != "null" },
                isLocked = o.optBoolean("is_locked", false),
                publishedByCt = o.optString("published_by_ct").takeIf { v -> v.isNotBlank() && v != "null" },
            )
        }
        val liveSetting = settings.firstOrNull { ExamEngineLogic.isPublishSettingLive(it) }
            ?: settings.firstOrNull { it.examTerm == "Yearly" }
            ?: settings.firstOrNull()
        if (!ExamEngineLogic.isPublishSettingLive(liveSetting)) {
            return PublicReportCardVerificationResult(
                verified = false,
                reason = "This class result has not been published live by the Principal & Class Teacher yet.",
            )
        }

        val stuArr = api.selectArray(
            "students",
            "select=*&class_name=eq.${SupabaseApi.encodeParam(className)}&deleted_at=is.null",
            useAnonOnly = true,
        )
        val classStudents = (0 until stuArr.length()).mapNotNull { i ->
            val o = stuArr.optJSONObject(i) ?: return@mapNotNull null
            StudentRecord(
                id = o.optString("id"),
                admissionNo = o.optString("admission_no"),
                rollNo = o.optString("roll_no"),
                name = o.optString("name"),
                className = o.optString("class_name"),
                section = o.optString("section", "A"),
                guardianName = o.optString("guardian_name"),
                mobile = o.optString("mobile"),
                attendancePct = o.optDouble("attendance_pct", 90.0),
                feeStatus = o.optString("fee_status", "Pending"),
                feePendingAmount = o.optInt("fee_pending_amount", 0),
                house = o.optString("house", "Nalanda"),
                bloodGroup = o.optString("blood_group", "O+"),
                address = o.optString("address"),
                lastExamPct = o.optDouble("last_exam_pct", 0.0),
            )
        }
        val normRoll = ExamEngineLogic.normalizeRoll(rollNo)
        val target = classStudents.firstOrNull { ExamEngineLogic.normalizeRoll(it.rollNo) == normRoll }
            ?: return PublicReportCardVerificationResult(
                verified = false,
                reason = "No verified student found for $className Roll No. $rollNo.",
            )

        val schemeArr = api.selectArray(
            "class_exam_schemes",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&class_name=eq.${SupabaseApi.encodeParam(className)}",
            useAnonOnly = true,
        )
        val schemes = (0 until schemeArr.length()).mapNotNull { i ->
            val o = schemeArr.optJSONObject(i) ?: return@mapNotNull null
            ClassExamSchemeRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                className = o.optString("class_name"),
                examTerm = o.optString("exam_term"),
                subjectName = o.optString("subject_name"),
                maxWritten = o.optDouble("max_written", 70.0),
                maxOral = o.optDouble("max_oral", 0.0),
                maxPractical = o.optDouble("max_practical", 30.0),
                includeInTotal = o.optBoolean("include_in_total", true),
                displayOrder = o.optInt("display_order", 1),
            )
        }

        val ledgerArr = api.selectArray(
            "student_exam_ledger",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&class_name=eq.${SupabaseApi.encodeParam(className)}",
            useAnonOnly = true,
        )
        val ledger = (0 until ledgerArr.length()).mapNotNull { i ->
            val o = ledgerArr.optJSONObject(i) ?: return@mapNotNull null
            TermLedgerEntryRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                className = o.optString("class_name"),
                section = o.optString("section", "A"),
                examTerm = o.optString("exam_term"),
                studentRollNo = o.optString("student_roll_no"),
                studentName = o.optString("student_name"),
                subjectName = o.optString("subject_name"),
                writtenMarks = o.optDouble("written_marks", 0.0),
                oralMarks = o.optDouble("oral_marks", 0.0),
                practicalMarks = o.optDouble("practical_marks", 0.0),
                graceMarks = o.optDouble("grace_marks", 0.0),
                isSupplementary = o.optBoolean("is_supplementary", false),
                totalMarks = o.optDouble("total_marks", 0.0),
                isAbsent = o.optBoolean("is_absent", false),
            )
        }

        val metaArr = api.selectArray(
            "student_evaluation_meta",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&class_name=eq.${SupabaseApi.encodeParam(className)}",
            useAnonOnly = true,
        )
        val myMeta = (0 until metaArr.length()).mapNotNull { i ->
            val o = metaArr.optJSONObject(i) ?: return@mapNotNull null
            StudentEvaluationMetaRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                className = o.optString("class_name"),
                studentRollNo = o.optString("student_roll_no"),
                hyNeatHome = o.optInt("hy_neat_home", 8),
                yrNeatHome = o.optInt("yr_neat_home", 8),
                hySelfStudy = o.optInt("hy_self_study", 8),
                yrSelfStudy = o.optInt("yr_self_study", 8),
                hyCoAction = o.optInt("hy_co_action", 8),
                yrCoAction = o.optInt("yr_co_action", 8),
                attendanceSummary = o.optString("attendance_summary"),
                levelRemark = o.optString("level_remark"),
            )
        }.firstOrNull { ExamEngineLogic.normalizeRoll(it.studentRollNo) == normRoll }

        val card = ExamEngineLogic.computeCumulativeReportCard(
            student = target,
            allClassLedgerRows = ledger,
            allClassSchemes = schemes,
            allClassStudents = classStudents,
            evalMeta = myMeta,
            sessionYear = sessionYear,
        )
        return PublicReportCardVerificationResult(verified = true, reportCard = card, publishSetting = liveSetting)
    }

    private suspend fun verifyReportCardFromLocalCache(
        sessionYear: String,
        className: String,
        rollNo: String,
    ): PublicReportCardVerificationResult {
        val normRoll = ExamEngineLogic.normalizeRoll(rollNo)
        val cachedStudents = baseRepo.readCachedStudents()
        val allStudents = if (cachedStudents.isNotEmpty()) cachedStudents else com.example.utils.AppReviewAuth.sampleStudents()
        val classStudents = allStudents.filter { it.className == className && it.deletedAt.isNullOrBlank() }
        val target = classStudents.firstOrNull { ExamEngineLogic.normalizeRoll(it.rollNo) == normRoll }
            ?: return PublicReportCardVerificationResult(
                verified = false,
                reason = "No student record found in local cache for $className Roll No. $rollNo (Demo example: Class 10, Roll 1 or 2). Add SUPABASE_ANON_KEY in Cloud Sync Secrets for live database lookup.",
            )

        val ledger = baseRepo.fetchTermLedger(sessionYear, className).ifEmpty {
            com.example.utils.AppReviewAuth.sampleMarks()
                .filter { it.className == className }
                .mapIndexed { idx, m ->
                    TermLedgerEntryRecord(
                        id = "demo-led-$idx",
                        sessionYear = sessionYear,
                        className = m.className,
                        section = m.section,
                        examTerm = m.examTerm,
                        studentRollNo = m.rollNo,
                        studentName = m.studentName,
                        subjectName = m.subject,
                        writtenMarks = m.theoryMarks,
                        oralMarks = 0.0,
                        practicalMarks = m.practicalMarks,
                        totalMarks = m.theoryMarks + m.practicalMarks,
                    )
                }
        }
        val schemes = runCatching { fetchClassExamSchemes(sessionYear) }.getOrDefault(emptyList())
        val cachedSettings = runCatching { baseRepo.fetchExamPublishSettings(sessionYear) }.getOrDefault(emptyList())
        val liveSetting = cachedSettings.firstOrNull { it.className == className && ExamEngineLogic.isPublishSettingLive(it) }
            ?: ExamPublishSettingRecord(
                id = "offline-pub-$className",
                sessionYear = sessionYear,
                className = className,
                examTerm = "Yearly",
                workflowStage = "8_PUBLISHED",
                resultStatus = "Published",
                isLocked = true,
                publishedByCt = "Offline / Demo Verification",
            )

        val card = ExamEngineLogic.computeCumulativeReportCard(
            student = target,
            allClassLedgerRows = ledger,
            allClassSchemes = schemes,
            allClassStudents = classStudents,
            evalMeta = null,
            sessionYear = sessionYear,
        )
        return PublicReportCardVerificationResult(
            verified = true,
            reportCard = card,
            publishSetting = liveSetting,
        )
    }

    // =========================================================================
    // ADDITIONAL PARITY MUTATIONS: FEES STRUCTURE, ARCHIVE RESTORE, SEATING PLAN
    // =========================================================================
    suspend fun upsertClassFeeStructure(
        sessionYear: String,
        className: String,
        monthlyTuition: Int,
        examFee: Int,
        annualCharges: Int,
    ) {
        val row = JSONObject().apply {
            put("session_year", sessionYear)
            put("class_name", className)
            put("monthly_tuition", monthlyTuition.coerceAtLeast(0))
            put("exam_fee", examFee.coerceAtLeast(0))
            put("annual_charges", annualCharges.coerceAtLeast(0))
        }
        api.upsertRow("class_fee_structures", row, "session_year,class_name")
    }

    suspend fun fetchArchivedStudents(): List<StudentRecord> {
        val arr = api.selectArray("students", "select=*&deleted_at=not.is.null&order=deleted_at.desc")
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            StudentRecord(
                id = o.optString("id"),
                admissionNo = o.optString("admission_no"),
                rollNo = o.optString("roll_no"),
                name = o.optString("name"),
                className = o.optString("class_name"),
                section = o.optString("section", "A"),
                guardianName = o.optString("guardian_name"),
                mobile = o.optString("mobile"),
                status = o.optString("status", "TC_Issued"),
                tcIssuedAt = o.optString("tc_issued_at").takeIf { it.isNotBlank() && it != "null" },
                deletedAt = o.optString("deleted_at").takeIf { it.isNotBlank() && it != "null" },
                email = o.optString("email"),
                generatedPassword = o.optString("generated_password"),
            )
        }
    }

    suspend fun restoreStudent(id: String) {
        api.patchRows(
            "students",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().apply {
                put("deleted_at", JSONObject.NULL)
                put("status", "Active")
                put("tc_issued_at", JSONObject.NULL)
            },
        )
    }

    suspend fun createZigzagSeatingPlan(
        examName: String,
        examDate: String,
        roomNumber: String,
        classA: String,
        classB: String,
        studentsA: List<StudentRecord>,
        studentsB: List<StudentRecord>,
    ) {
        val maxBenches = kotlin.math.max(studentsA.size, studentsB.size)
        val matrix = JSONArray()
        for (i in 0 until maxBenches) {
            val l = studentsA.getOrNull(i)
            val r = studentsB.getOrNull(i)
            matrix.put(JSONObject().apply {
                put("benchNo", i + 1)
                put("leftStudent", JSONObject().apply {
                    put("name", l?.name ?: "— Empty —")
                    put("rollNo", l?.rollNo ?: "-")
                    put("className", l?.className ?: classA)
                })
                put("rightStudent", JSONObject().apply {
                    put("name", r?.name ?: "— Empty —")
                    put("rollNo", r?.rollNo ?: "-")
                    put("className", r?.className ?: classB)
                })
            })
        }
        api.insertRow(
            "exam_seating_plans",
            JSONObject().apply {
                put("exam_name", examName.trim())
                put("exam_date", examDate.trim())
                put("room_number", roomNumber.trim())
                put("class_a", classA)
                put("class_b", classB)
                put("seating_matrix", matrix)
            },
        )
    }

    suspend fun deleteSeatingPlan(id: String) {
        api.deleteRows("exam_seating_plans", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    // =========================================================================
    // NO-CODE DYNAMIC CUSTOM PAGES (public.custom_pages + CMS fallback)
    // =========================================================================
    suspend fun readCachedCustomPages(): List<CustomPageRecord> {
        val cached = cacheDao.getTable("custom_pages_all") ?: return emptyList()
        val arr = runCatching { JSONArray(cached.payloadJson) }.getOrNull() ?: return emptyList()
        return parseCustomPagesArray(arr)
    }

    suspend fun fetchCustomPages(): List<CustomPageRecord> {
        val arr = try {
            val res = api.selectArray("custom_pages", "select=*&order=updated_at.desc", useAnonOnly = true)
            cacheDao.putTable(CachedTableEntity("custom_pages_all", res.toString(), System.currentTimeMillis()))
            res
        } catch (_: Exception) {
            try {
                val res = api.selectArray("custom_pages", "select=*&order=updated_at.desc", useAnonOnly = false)
                cacheDao.putTable(CachedTableEntity("custom_pages_all", res.toString(), System.currentTimeMillis()))
                res
            } catch (_: Exception) {
                val fallbackRaw = readErpJsonString(KEY_CUSTOM_PAGES_FALLBACK)
                if (!fallbackRaw.isNullOrBlank()) {
                    runCatching { JSONArray(fallbackRaw) }.getOrElse { JSONArray() }
                } else {
                    val cached = cacheDao.getTable("custom_pages_all")
                    if (cached != null) runCatching { JSONArray(cached.payloadJson) }.getOrElse { JSONArray() } else JSONArray()
                }
            }
        }
        return parseCustomPagesArray(arr)
    }

    suspend fun upsertCustomPage(page: CustomPageRecord, actor: RoleProfile): List<CustomPageRecord> {
        val cleanSlug = com.example.utils.CustomPagesLogic.sanitizeSlug(page.slug.ifBlank { page.title })
        val cleanId = page.id.ifBlank { "page-${System.currentTimeMillis()}-${(100..999).random()}" }
        val now = nowIso()
        val normalized = page.copy(
            id = cleanId,
            title = page.title.trim(),
            slug = cleanSlug,
            subtitle = page.subtitle.trim(),
            bannerImageUrl = page.bannerImageUrl?.trim()?.takeIf { it.isNotBlank() },
            redirectUrl = page.redirectUrl?.trim()?.takeIf { it.isNotBlank() },
            updatedBy = actor.userName,
            updatedAt = now,
        )
        val row = JSONObject().apply {
            put("id", normalized.id)
            put("title", normalized.title)
            put("slug", normalized.slug)
            put("subtitle", normalized.subtitle)
            put("content", normalized.content)
            if (normalized.bannerImageUrl != null) put("banner_image_url", normalized.bannerImageUrl) else put("banner_image_url", JSONObject.NULL)
            put("accent_color", normalized.accentColorHex)
            put("show_in_navbar", normalized.showInNavbar)
            put("is_published", normalized.isPublished)
            if (normalized.redirectUrl != null) put("redirect_url", normalized.redirectUrl) else put("redirect_url", JSONObject.NULL)
            put("updated_by", normalized.updatedBy)
            put("updated_at", normalized.updatedAt)
        }
        val existing = fetchCustomPages()
        val next = listOf(normalized) + existing.filterNot { it.id == normalized.id || it.slug == normalized.slug }

        val tableSucceeded = runCatching {
            api.upsertRow("custom_pages", row, "slug")
        }.isSuccess

        if (!tableSucceeded) {
            writeErpJsonString(KEY_CUSTOM_PAGES_FALLBACK, serializeCustomPages(next), actor.userName)
        }
        cacheDao.putTable(CachedTableEntity("custom_pages_all", serializeCustomPages(next), System.currentTimeMillis()))

        appendSecurityAuditEvent(
            branchId = "branch-hq",
            module = "CMS Pages",
            severity = "INFO",
            actorName = actor.userName,
            actorRole = actor.role.wireValue,
            action = "CUSTOM_PAGE_SAVED",
            targetResource = "#page/${normalized.slug}",
            summary = "Saved custom page '${normalized.title}' (navbar=${normalized.showInNavbar}, published=${normalized.isPublished})",
        )
        return next
    }

    suspend fun deleteCustomPage(pageId: String, actor: RoleProfile): List<CustomPageRecord> {
        val existing = fetchCustomPages()
        val target = existing.firstOrNull { it.id == pageId }
        val next = existing.filterNot { it.id == pageId }

        val tableDeleted = runCatching {
            api.deleteRows("custom_pages", "id=eq.${SupabaseApi.encodeParam(pageId)}")
        }.isSuccess

        if (!tableDeleted || !readErpJsonString(KEY_CUSTOM_PAGES_FALLBACK).isNullOrBlank()) {
            writeErpJsonString(KEY_CUSTOM_PAGES_FALLBACK, serializeCustomPages(next), actor.userName)
        }
        cacheDao.putTable(CachedTableEntity("custom_pages_all", serializeCustomPages(next), System.currentTimeMillis()))

        if (target != null) {
            appendSecurityAuditEvent(
                branchId = "branch-hq",
                module = "CMS Pages",
                severity = "WARN",
                actorName = actor.userName,
                actorRole = actor.role.wireValue,
                action = "CUSTOM_PAGE_DELETED",
                targetResource = "#page/${target.slug}",
                summary = "Deleted custom page '${target.title}'",
            )
        }
        return next
    }

    suspend fun uploadCustomPageMedia(fileName: String, bytes: ByteArray, mimeType: String): String {
        val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val path = "cms/pages/${System.currentTimeMillis()}_$safe"
        api.uploadStorageBytes(path, bytes, mimeType)
        return "${SupabaseConfig.url}/storage/v1/object/public/${SupabaseConfig.bucket}/$path"
    }

    private fun parseCustomPagesArray(arr: JSONArray): List<CustomPageRecord> {
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = o.optString("title")
            val slug = o.optString("slug")
            if (title.isBlank() && slug.isBlank()) return@mapNotNull null
            CustomPageRecord(
                id = o.optString("id").ifBlank { "page-$slug" },
                title = title,
                slug = slug.ifBlank { com.example.utils.CustomPagesLogic.sanitizeSlug(title) },
                subtitle = o.optString("subtitle"),
                content = o.optString("content"),
                bannerImageUrl = o.optString("banner_image_url").ifBlank { o.optString("bannerImageUrl") }
                    .takeIf { it.isNotBlank() && it != "null" },
                accentColorHex = o.optString("accent_color").ifBlank { o.optString("accentColorHex", "#3730A3") },
                showInNavbar = if (o.has("show_in_navbar")) o.optBoolean("show_in_navbar", true) else o.optBoolean("showInNavbar", true),
                isPublished = if (o.has("is_published")) o.optBoolean("is_published", true) else o.optBoolean("isPublished", true),
                redirectUrl = o.optString("redirect_url").ifBlank { o.optString("redirectUrl") }
                    .takeIf { it.isNotBlank() && it != "null" },
                updatedBy = o.optString("updated_by").ifBlank { o.optString("updatedBy") },
                updatedAt = o.optString("updated_at").ifBlank { o.optString("updatedAt") },
            )
        }
    }

    private fun serializeCustomPages(pages: List<CustomPageRecord>): String {
        val arr = JSONArray()
        pages.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("title", p.title)
                put("slug", p.slug)
                put("subtitle", p.subtitle)
                put("content", p.content)
                if (!p.bannerImageUrl.isNullOrBlank()) put("banner_image_url", p.bannerImageUrl)
                put("accent_color", p.accentColorHex)
                put("show_in_navbar", p.showInNavbar)
                put("is_published", p.isPublished)
                if (!p.redirectUrl.isNullOrBlank()) put("redirect_url", p.redirectUrl)
                put("updated_by", p.updatedBy)
                put("updated_at", p.updatedAt)
            })
        }
        return arr.toString()
    }
}
