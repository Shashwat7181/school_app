package com.example.model

enum class ExamHierarchyTier {
    PRINCIPAL,
    CLASS_TEACHER,
    SUBJECT_TEACHER,
    STUDENT,
}

data class SchoolBranch(
    val id: String,
    val code: String,
    val name: String,
    val city: String,
    val state: String,
    val udiseCode: String,
    val affiliationNo: String,
    val gstin: String,
    val principalName: String,
    val phone: String,
    val studentCapacity: Int,
    val enrolledStudents: Int = 0,
    val staffCount: Int = 0,
    val isHeadquarters: Boolean = false,
    val status: String = "Active", // Active, Setup, Archived
)

data class StaffSalaryProfile(
    val staffId: String,
    val staffEmail: String,
    val staffName: String,
    val designation: String,
    val department: String,
    val branchId: String,
    val bankAccountMasked: String = "XXXX0000",
    val ifscCode: String = "SBIN0000001",
    val panNo: String = "",
    val uanNo: String = "",
    val basicPay: Double,
    val daPct: Double = 18.0,
    val hraPct: Double = 15.0,
    val specialAllowance: Double = 1500.0,
    val pfEnabled: Boolean = true,
    val esiEnabled: Boolean = true,
    val professionalTax: Double = 200.0,
    val tdsMonthly: Double = 0.0,
)

data class PayrollLineItem(
    val id: String,
    val monthKey: String,
    val branchId: String,
    val staffId: String,
    val staffEmail: String,
    val staffName: String,
    val designation: String,
    val workingDays: Int,
    val lwpDays: Int,
    val basicPay: Double,
    val daAmount: Double,
    val hraAmount: Double,
    val specialAllowance: Double,
    val grossEarnings: Double,
    val pfEmployee: Double,
    val pfEmployer: Double,
    val esiEmployee: Double,
    val professionalTax: Double,
    val tds: Double,
    val lwpDeduction: Double,
    val totalDeductions: Double,
    val netPay: Double,
    val status: String = "Draft", // Draft, Approved, Disbursed
    val utrNumber: String? = null,
    val paidAt: String? = null,
)

data class AccountingVoucher(
    val id: String,
    val voucherNo: String,
    val voucherDate: String,
    val branchId: String,
    val voucherType: String, // Receipt, Payment, Journal, Contra
    val ledgerHead: String,
    val partyName: String,
    val partyGstin: String? = null,
    val hsnSacCode: String = "9992",
    val taxableAmount: Double,
    val gstRate: Int = 0, // 0, 5, 12, 18, 28
    val supplyType: String = "Intra-State", // Intra-State, Inter-State
    val cgstAmount: Double = 0.0,
    val sgstAmount: Double = 0.0,
    val igstAmount: Double = 0.0,
    val totalAmount: Double,
    val paymentMode: String = "Cash",
    val referenceNo: String = "",
    val narration: String = "",
    val sourceSystem: String = "Manual", // Manual, Fee Ledger, Payroll, Payment Gateway
    val createdBy: String = "",
    val createdAt: String = "",
)

data class GstBreakdown(
    val taxableAmount: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalTax: Double,
    val totalAmount: Double,
)

data class GstReturnSummary(
    val totalReceipts: Double,
    val totalPayments: Double,
    val netOperatingSurplus: Double,
    val outputTaxCgst: Double,
    val outputTaxSgst: Double,
    val outputTaxIgst: Double,
    val inputTaxCreditCgst: Double,
    val inputTaxCreditSgst: Double,
    val inputTaxCreditIgst: Double,
    val netGstPayable: Double,
    val exemptIncome: Double,
)

data class PaymentGatewayConfig(
    val provider: String = "Razorpay", // Razorpay, Cashfree, PayU, Direct UPI
    val mode: String = "Test", // Test, Live
    val merchantDisplayName: String = SchoolConstants.SCHOOL_NAME,
    val merchantKeyId: String = "",
    val upiVpa: String = "ssvm.fees@sbi",
    val webhookEndpoint: String = "/api/payments/webhook",
    val autoReconcile: Boolean = true,
    val convenienceFeePct: Double = 0.0,
    val updatedAt: String = "",
)

data class GatewayOrderRecord(
    val id: String,
    val orderId: String,
    val branchId: String,
    val studentId: String,
    val studentName: String,
    val rollNo: String,
    val className: String,
    val feeMonths: String,
    val baseAmount: Double,
    val convenienceFee: Double,
    val totalPayable: Double,
    val rail: String = "UPI Intent", // UPI QR, UPI Intent, Card, NetBanking
    val provider: String = "Razorpay",
    val gatewayTxnId: String = "",
    val utrNo: String = "",
    val status: String = "Initiated", // Initiated, Captured, Reconciled, Failed
    val receiptNo: String? = null,
    val createdAt: String = "",
    val settledAt: String? = null,
)

data class BiometricDevice(
    val id: String,
    val deviceCode: String,
    val name: String,
    val vendor: String, // eSSL / eTimeTrack, ZKTeco, Mantra, UHF RFID Gate
    val branchId: String,
    val locationGate: String,
    val ipAddress: String,
    val port: Int = 4370,
    val mode: String = "Biometric + RFID",
    val status: String = "Online", // Online, Offline, Maintenance
    val lastSyncAt: String = "",
)

data class IdentityTokenBinding(
    val id: String,
    val holderType: String, // Student, Staff
    val holderId: String,
    val holderName: String,
    val identifierLabel: String,
    val classOrDept: String,
    val rfidUid: String,
    val biometricUserId: String,
    val branchId: String,
    val active: Boolean = true,
)

data class ParsedBiometricRawPunch(
    val credentialOrUid: String,
    val punchedAt: String,
    val direction: String,
    val deviceCode: String,
)

data class BiometricPunchEvent(
    val id: String,
    val deviceCode: String,
    val branchId: String,
    val holderType: String,
    val holderId: String,
    val holderName: String,
    val classOrDept: String,
    val credentialUsed: String,
    val direction: String, // IN, OUT
    val punchedAt: String,
    val attendanceStatus: String, // Present, Late
    val syncedToSupabase: Boolean = false,
)

data class SecurityAuditEntry(
    val id: String,
    val timestamp: String,
    val branchId: String,
    val module: String,
    val severity: String, // INFO, WARN, CRITICAL
    val actorName: String,
    val actorRole: String,
    val action: String,
    val targetResource: String,
    val summary: String,
    val metadataJson: String = "{}",
    val userAgentShort: String = "Android App",
    val prevHash: String,
    val entryHash: String,
)

data class AuditChainVerificationResult(
    val valid: Boolean,
    val checkedCount: Int,
    val brokenEntryId: String? = null,
)

// Exam Engine Section 17 Detailed Models
data class StudentEvaluationMetaRecord(
    val id: String? = null,
    val sessionYear: String,
    val className: String,
    val studentRollNo: String,
    val hyNeatHome: Int = 8,
    val yrNeatHome: Int = 8,
    val hySelfStudy: Int = 8,
    val yrSelfStudy: Int = 8,
    val hyCoAction: Int = 8,
    val yrCoAction: Int = 8,
    val attendanceSummary: String = "",
    val levelRemark: String = "",
    val updatedAt: String? = null,
)

data class TeacherSubjectAssignmentRecord(
    val id: String? = null,
    val teacherEmail: String,
    val teacherName: String,
    val className: String,
    val subjectName: String,
    val isSubmitted: Boolean = false,
    val submittedAt: String? = null,
    val createdAt: String? = null,
)

data class ExamAuditLogRecord(
    val id: String,
    val actorName: String,
    val actorRole: String,
    val actionSummary: String,
    val className: String,
    val createdAt: String,
)

data class DhadhaSubjectColumn(
    val subjectName: String,
    val shortHindi: String,
    val englishLabel: String,
    val maxWritten: Double,
    val maxOral: Double,
    val maxPractical: Double,
    val maxTotal: Double,
    val includeInTotal: Boolean,
)

data class DhadhaSubjectCell(
    val subjectName: String,
    val written: Double,
    val oral: Double,
    val practical: Double,
    val oralPlusPractical: Double,
    val graceMarks: Double,
    val isSupplementary: Boolean,
    val total: Double,
    val isAbsent: Boolean,
    val hasEntry: Boolean,
)

data class DhadhaStudentRow(
    val serialNo: Int,
    val rollNo: String,
    val studentName: String,
    val className: String,
    val section: String,
    val guardianName: String,
    val admissionNo: String,
    val cells: Map<String, DhadhaSubjectCell>,
    val writtenTotal: Double,
    val practicalOralTotal: Double,
    val grandTotal: Double,
    val grandMax: Double,
    val percentage: Double,
    val division: String,
    val status: String, // Pass, Grace, Fail
    val rank: Int,
    val rankLabel: String,
)

data class DhadhaBroadsheetResult(
    val columns: List<DhadhaSubjectColumn>,
    val rows: List<DhadhaStudentRow>,
)

data class GraceSuggestion(
    val studentRollNo: String,
    val studentName: String,
    val subjectName: String,
    val currentTotal: Double,
    val passMarks: Double,
    val graceNeeded: Double,
)

data class ReportCardSubjectLine(
    val serialNo: Int,
    val subjectName: String,
    val englishLabel: String,
    val hindiLabel: String,
    val includeInTotal: Boolean,
    val firstMonthly: Double,
    val firstMonthlyMax: Double,
    val secondMonthly: Double,
    val secondMonthlyMax: Double,
    val thirdMonthly: Double,
    val thirdMonthlyMax: Double,
    val hyMax: Double,
    val hyWritten: Double,
    val hyParticulars: Double,
    val hyTotal: Double,
    val yrMax: Double,
    val yrWritten: Double,
    val yrParticulars: Double,
    val yrTotal: Double,
    val wholeExamMax: Double,
    val wholeExamObtained: Double,
    val graceTotal: Double,
    val hasSupplementary: Boolean,
    val level: String,
    val isAbsent: Boolean,
)

data class ReportCardTermSummary(
    val term: String,
    val shortLabel: String,
    val obtained: Double,
    val max: Double,
    val percentage: Double,
    val division: String,
    val rankLabel: String,
    val result: String,
)

data class CumulativeReportCardData(
    val student: StudentRecord,
    val sessionYear: String,
    val subjectLines: List<ReportCardSubjectLine>,
    val wholeExamObtained: Double,
    val wholeExamMax: Double,
    val percentage: Double,
    val division: String,
    val rank: Int,
    val rankLabel: String,
    val result: String,
    val level: String,
    val remarkText: String,
    val evaluationMeta: StudentEvaluationMetaRecord,
    val termSummaries: List<ReportCardTermSummary>,
)

data class PublicReportCardVerificationResult(
    val verified: Boolean,
    val reason: String? = null,
    val reportCard: CumulativeReportCardData? = null,
    val publishSetting: ExamPublishSettingRecord? = null,
)

// Festival & CMS Models
enum class FestivalMotif {
    STANDARD,
    DIYA_LIGHTS,
    SARASWATI_LOTUS,
    HOLI_GULAL,
    TRICOLOR_PRIDE,
    REPUBLIC_ASHOKA,
    SANKRANTI_KITES,
    GURU_VANDANA,
    NAVRATRI_GARLAND,
}

data class FestivalThemeConfig(
    val id: String,
    val label: String,
    val hindiTitle: String,
    val greeting: String,
    val subtext: String,
    val badgeEmoji: String,
    val accentStartHex: Long,
    val accentEndHex: Long,
    val motif: FestivalMotif = FestivalMotif.STANDARD,
    // Full-App Light & Dark Palette Transformation
    val lightPrimaryHex: Long = 0xFF4F46E5,
    val lightDeepHex: Long = 0xFF3730A3,
    val lightMidnightHex: Long = 0xFF1E1B4B,
    val lightSecondaryHex: Long = 0xFFD97706,
    val lightSecondaryBrightHex: Long = 0xFFF59E0B,
    val lightSecondaryGoldHex: Long = 0xFFFBBF24,
    val lightTertiaryHex: Long = 0xFF10B981,
    val lightBgHex: Long = 0xFFF8FAFC,
    val lightSurfaceHex: Long = 0xFFFFFFFF,
    val lightSurfaceVariantHex: Long = 0xFFF1F5F9,
    val lightBorderHex: Long = 0xFFE2E8F0,
    val darkPrimaryHex: Long = 0xFF818CF8,
    val darkDeepHex: Long = 0xFF3730A3,
    val darkSecondaryHex: Long = 0xFFFBBF24,
    val darkBgHex: Long = 0xFF090D16,
    val darkSurfaceHex: Long = 0xFF111827,
    val darkSurfaceVariantHex: Long = 0xFF1E293B,
    val darkBorderHex: Long = 0xFF1F2937,
)

data class FestivalDetectionResult(
    val festival: FestivalThemeConfig,
    val matchedDate: String,
    val source: String, // "auto-calendar" or "designer-override"
)

data class CustomPageRecord(
    val id: String,
    val title: String,
    val slug: String,
    val subtitle: String = "",
    val content: String = "",
    val bannerImageUrl: String? = null,
    val accentColorHex: String = "#3730A3",
    val showInNavbar: Boolean = true,
    val isPublished: Boolean = true,
    val redirectUrl: String? = null,
    val updatedBy: String = "",
    val updatedAt: String = "",
)

