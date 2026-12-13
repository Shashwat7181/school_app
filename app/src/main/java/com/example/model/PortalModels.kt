/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.model

enum class UserRole(val wireValue: String, val label: String, val shortLabel: String) {
    PRINCIPAL("principal", "Principal (प्रधानाचार्य)", "Principal"),
    TEACHER("teacher", "Teacher (आचार्य)", "Teacher"),
    STUDENT("student", "Student / Parent", "Student"),
    DESIGNER("Designer", "Designer / Web Master", "Designer");

    companion object {
        fun fromRaw(raw: String?, dept: String? = null, metaRole: String? = null): UserRole {
            val combined = listOfNotNull(raw, metaRole, dept).joinToString(" ").lowercase()
            return when {
                combined.contains("designer") || combined.contains("web master") -> DESIGNER
                raw.equals("principal", ignoreCase = true) || raw.equals("admin", ignoreCase = true) -> PRINCIPAL
                raw.equals("teacher", ignoreCase = true) -> TEACHER
                else -> STUDENT
            }
        }
    }
}

enum class NavView(val key: String, val title: String, val shortTitle: String) {
    DASHBOARD("dashboard", "Dashboard", "Home"),
    SMART_HUB("smart-hub", "40x Smart Campus Suite", "40x Tools"),
    ANALYTICS("analytics", "Executive BI & Risk Radar", "BI Hub"),
    STUDENTS("students", "Student Directory", "Students"),
    ATTENDANCE("attendance", "Attendance Register", "Attend."),
    HOMEWORK("homework", "Homework Hub", "Homework"),
    MARKS("marks", "Marks & Report Cards", "Marks"),
    EXAM_ENGINE("exam-engine", "Exam Engine & Dhadha", "Exams"),
    SYLLABUS("syllabus", "Smart Syllabus Tracker", "Syllabus"),
    TIMETABLE("timetable", "Timetable & Proxy", "Timetable"),
    PAPER_STUDIO("paper-studio", "Question Paper Studio", "Papers"),
    FEES("fees", "Fee Management & Receipts", "Fees"),
    LEAVE("leave", "Leave Applications", "Leave"),
    TRANSPORT("transport", "Transport & Routes", "Bus"),
    EVENTS("events", "School Calendar & Events", "Events"),
    GALLERY("gallery", "Campus Moments Gallery", "Gallery"),
    ID_CARDS("id-cards", "ID & Admit Cards", "ID Cards"),
    SEATING("seating", "Exam Seating Planner", "Seating"),
    BRANCHES("branches", "Multi-Branch Campus", "Branches"),
    PAYROLL("payroll", "Staff Payroll & EPF", "Payroll"),
    ACCOUNTING("accounting", "Accounting & GST", "Accounts"),
    GATEWAY("gateway", "Payment Gateway", "Gateway"),
    BIOMETRIC("biometric", "Biometric & RFID Sync", "Biometric"),
    AUDIT_LOGS("audit-logs", "Security & Audit Logs", "Audit"),
    CMS_STUDIO("cms-studio", "Designer CMS Studio", "CMS"),
    PAGES_MANAGER("pages-manager", "Pages & Redirects", "Pages"),
    IMPORTANT_DOWNLOADS("important-downloads", "Important Downloads", "Downloads"),
    TOPPER_ALUMNI("topper-alumni", "Topper Wall & Alumni", "Toppers"),
    PTM_BOOKING("ptm-booking", "PTM Slots & Notes", "PTM"),
    LIBRARY("library", "Smart Library Tracker", "Library"),
    CERTIFICATES("certificates", "Certificates & Bonafide", "Certs"),
    OMR_GRADER("omr-grader", "OMR Sheet Grader", "OMR"),
    TIME_TRAVEL("time-travel", "Time-Travel Snapshots", "Rollback"),
    INQUIRIES("inquiries", "Admission Inquiries", "Admissions"),
    USERS("users", "User Accounts & Faculty", "Users"),
    HELP_DESK("smart-help-desk", "Smart Help Desk", "Help Desk"),
    EXPORT("export", "Export PDF / CSV & Sync", "Export"),
    DOCS("docs", "System Docs & Playbook", "Docs"),
}

data class RoleProfile(
    val id: String,
    val role: UserRole,
    val label: String,
    val shortLabel: String,
    val userName: String,
    val designation: String,
    val email: String,
    val departmentOrClass: String,
    val assignedClass: String? = null,
    val initials: String,
)

data class UserProfileRecord(
    val id: String,
    val fullName: String,
    val email: String,
    val role: UserRole,
    val departmentOrClass: String,
    val assignedClass: String? = null,
    val phone: String? = null,
    val designation: String? = null,
    val qualification: String? = null,
    val subjectSpecialty: String? = null,
    val avatarInitials: String,
    val createdAt: String = "",
)

data class StudentRecord(
    val id: String,
    val admissionNo: String,
    val rollNo: String,
    val name: String,
    val className: String,
    val section: String,
    val guardianName: String,
    val mobile: String,
    val attendancePct: Double = 100.0,
    val feeStatus: String = "Pending",
    val feePendingAmount: Int = 0,
    val house: String = "Nalanda",
    val bloodGroup: String = "O+",
    val address: String = "",
    val lastExamPct: Double = 0.0,
    val userId: String? = null,
    val deletedAt: String? = null,
    val photoUrl: String? = null,
    val fatherName: String = "",
    val penId: String = "",
    val apaarId: String = "",
    val academicSession: String = "Session 2026-27",
    val status: String = "Active",
    val tcIssuedAt: String? = null,
    val email: String = "",
    val generatedPassword: String = "",
    val authProvisionStatus: String = "Ready",
)

data class HomeworkAttachment(
    val name: String,
    val type: String = "PDF",
    val size: String = "",
    val storagePath: String? = null,
)

data class HomeworkItem(
    val id: String,
    val title: String,
    val description: String,
    val className: String,
    val section: String,
    val subject: String,
    val teacherName: String,
    val assignedDate: String,
    val dueDate: String,
    val status: String = "Active",
    val submittedCount: Int = 0,
    val totalStudents: Int = 40,
    val attachments: List<HomeworkAttachment> = emptyList(),
)

data class MarksEntryRow(
    val studentId: String,
    val rollNo: String,
    val studentName: String,
    val className: String,
    val section: String,
    val subject: String,
    val examTerm: String,
    val theoryMarks: Double,
    val practicalMarks: Double,
    val maxTheory: Int = 80,
    val maxPractical: Int = 20,
    val remarks: String = "",
)

data class MarksSummary(
    val total: Double,
    val maxTotal: Double,
    val percentage: Double,
    val grade: String,
    val status: String,
)

data class StudentRankSummary(
    val studentId: String,
    val totalMarks: Double,
    val maxMarks: Double,
    val percentage: Double,
    val grade: String,
    val rank: Int,
)

data class AttendanceRecord(
    val id: String,
    val studentId: String,
    val attendanceDate: String,
    val className: String,
    val section: String,
    val status: String, // Present, Absent, Late
)

data class NoticeItem(
    val id: String,
    val title: String,
    val audience: String,
    val date: String,
    val priority: String = "General",
    val issuedBy: String,
)

data class NotificationItem(
    val id: String,
    val targetRole: String,
    val targetUserEmail: String? = null,
    val targetClass: String? = null,
    val title: String,
    val detail: String,
    val category: String,
    val unread: Boolean,
    val targetView: String,
    val time: String,
)

data class AdmissionInquiryRecord(
    val id: String,
    val studentName: String,
    val parentName: String,
    val phone: String,
    val applyingClass: String,
    val previousSchool: String,
    val status: String,
    val createdAt: String,
    val updatedAt: String,
)

data class PublicTcVerificationResult(
    val found: Boolean,
    val lookupNumber: String,
    val studentName: String? = null,
    val className: String? = null,
    val admissionNo: String? = null,
    val rollNo: String? = null,
    val sessionLabel: String? = null,
    val tcStatus: String? = null,
    val note: String? = null,
)

data class SyllabusTopicRecord(
    val id: String,
    val className: String,
    val subject: String,
    val chapterNo: Int,
    val chapterTitle: String,
    val targetDate: String,
    val status: String,
    val createdAt: String = "",
    val updatedAt: String = "",
)

data class TimetableSlotRecord(
    val id: String,
    val className: String,
    val dayOfWeek: String,
    val periodNumber: Int,
    val startTime: String,
    val endTime: String,
    val subject: String,
    val teacherName: String,
    val teacherEmail: String = "",
    val createdAt: String = "",
)

data class ProxyAssignmentRecord(
    val id: String,
    val proxyDate: String,
    val className: String,
    val periodNumber: Int,
    val subject: String,
    val absentTeacherName: String,
    val substituteTeacherName: String,
    val status: String = "Assigned",
    val createdAt: String = "",
)

data class SchoolEventRecord(
    val id: String,
    val title: String,
    val date: String,
    val category: String,
    val description: String,
    val createdAt: String = "",
)

data class FeeRecord(
    val id: String,
    val studentRollNo: String,
    val studentName: String,
    val className: String,
    val feeMonth: String,
    val totalAmount: Int,
    val paidAmount: Int,
    val dueAmount: Int,
    val paymentMode: String,
    val receiptNo: String,
    val status: String,
    val paymentDate: String,
    val createdAt: String = "",
)

data class ClassFeeStructure(
    val id: String? = null,
    val sessionYear: String,
    val className: String,
    val monthlyTuition: Int,
    val examFee: Int,
    val annualCharges: Int,
)

data class StudentFeeAccount(
    val id: String? = null,
    val sessionYear: String,
    val studentId: String,
    val studentName: String,
    val rollNo: String,
    val className: String,
    val totalAnnualFee: Int,
    val discountAmount: Int,
    val totalPaid: Int,
    val pendingDue: Int,
    val transportOpted: Boolean = false,
    val transportMonthlyFee: Int = 0,
)

data class FeeTransaction(
    val id: String,
    val receiptNo: String,
    val sessionYear: String,
    val studentId: String,
    val studentName: String,
    val rollNo: String,
    val className: String,
    val feeMonths: String,
    val amountPaid: Int,
    val paymentMode: String,
    val paymentDate: String,
    val remarks: String = "",
    val collectedBy: String = "",
    val createdAt: String = "",
)

data class LeaveApplicationRecord(
    val id: String,
    val applicantName: String,
    val applicantEmail: String,
    val applicantRole: String,
    val className: String,
    val fromDate: String,
    val toDate: String,
    val reason: String,
    val status: String,
    val reviewedBy: String? = null,
    val createdAt: String = "",
)

data class TransportRouteRecord(
    val id: String,
    val routeName: String,
    val vehicleNumber: String,
    val driverName: String,
    val driverPhone: String,
    val pickupStops: List<String>,
    val morningTime: String,
    val afternoonTime: String,
    val status: String,
    val createdAt: String = "",
)

data class EventGalleryRecord(
    val id: String,
    val eventTitle: String,
    val functionName: String = "",
    val eventDate: String,
    val category: String,
    val imageUrl: String,
    val description: String,
    val createdAt: String = "",
    val localDrawableRes: Int? = null,
)

data class PaperQuestion(
    val number: Int,
    val questionType: String = "Short Answer",
    val textEn: String,
    val textHi: String? = null,
    val optionsEn: List<String> = emptyList(),
    val optionsHi: List<String> = emptyList(),
    val answerKey: String? = null,
    val marks: Int,
    val bloomTag: String = "Understanding",
)

data class PaperSection(
    val title: String,
    val instructionEn: String,
    val instructionHi: String? = null,
    val questions: List<PaperQuestion>,
)

data class GeneratedQuestionPaper(
    val id: String,
    val schoolName: String,
    val affiliationNo: String,
    val session: String,
    val examTitle: String,
    val className: String,
    val subject: String,
    val totalMarks: Int,
    val durationLabel: String,
    val difficulty: String,
    val bilingual: Boolean,
    val medium: String = "Bilingual",
    val generatedByEngine: String = "SARASWATI Paper Engine",
    val generalInstructionsEn: List<String>,
    val generalInstructionsHi: List<String> = emptyList(),
    val sections: List<PaperSection>,
    val generatedAt: String,
)

data class SavedPaperRecord(
    val id: String,
    val paperCode: String,
    val className: String,
    val subject: String,
    val totalMarks: Int,
    val examTitle: String,
    val difficulty: String,
    val bilingual: Boolean,
    val prompt: String,
    val createdAt: String,
    val paper: GeneratedQuestionPaper,
)

data class AcademicSessionRecord(
    val id: String,
    val label: String,
    val shortLabel: String,
    val isCurrent: Boolean,
    val isArchived: Boolean,
)

data class ClassExamSchemeRecord(
    val id: String? = null,
    val sessionYear: String,
    val className: String,
    val examTerm: String,
    val subjectName: String,
    val maxWritten: Double,
    val maxOral: Double,
    val maxPractical: Double,
    val includeInTotal: Boolean,
    val displayOrder: Int,
    val teacherPin: String? = null,
    val createdBy: String? = null,
)

data class ExamPublishSettingRecord(
    val id: String? = null,
    val sessionYear: String,
    val className: String,
    val examTerm: String,
    val workflowStage: String = "1_SUBJECT_ENTRY",
    val resultStatus: String = "Draft",
    val publishAt: String? = null,
    val isLocked: Boolean = false,
    val principalObjectionNote: String? = null,
    val principalSigUrl: String? = null,
    val controllerSigUrl: String? = null,
    val invigilatorSigUrl: String? = null,
    val classTeacherSigUrl: String? = null,
    val publishedByCt: String? = null,
)

data class TermLedgerEntryRecord(
    val id: String? = null,
    val sessionYear: String,
    val className: String,
    val section: String = "A",
    val examTerm: String,
    val studentRollNo: String,
    val studentName: String,
    val subjectName: String,
    val writtenMarks: Double,
    val oralMarks: Double,
    val practicalMarks: Double,
    val graceMarks: Double = 0.0,
    val isSupplementary: Boolean = false,
    val totalMarks: Double,
    val isAbsent: Boolean = false,
    val updatedBy: String? = null,
    val updatedAt: String? = null,
)

data class AttendanceTrendPoint(
    val date: String,
    val label: String,
    val presentPct: Double,
    val presentCount: Int,
    val totalCount: Int,
)

data class DashboardMetrics(
    val totalStudents: Int,
    val activeTeachers: Int,
    val todayAttendancePct: Double?,
    val todayPresentCount: Int,
    val todayMarkedCount: Int,
    val pendingHomeworkCount: Int,
    val attendanceTrend: List<AttendanceTrendPoint>,
)

data class SeatingPair(
    val benchNo: Int,
    val leftName: String,
    val leftRoll: String,
    val leftClass: String,
    val rightName: String,
    val rightRoll: String,
    val rightClass: String,
)

data class ExamSeatingPlanRecord(
    val id: String,
    val examName: String,
    val examDate: String,
    val roomNumber: String,
    val classA: String,
    val classB: String,
    val seatingMatrix: List<SeatingPair>,
    val createdAt: String = "",
)

data class PublicBulletinItem(
    val id: String,
    val title: String,
    val date: String,
    val tag: String,
    val category: String = "Campus",
    val summary: String = "",
    val audience: String = "Parents & Students",
    val issuedBy: String = "Principal Office · Musafirkhana",
)

data class AcademicWingInfo(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val highlights: List<String>,
    val focusTitle: String = subtitle,
    val summary: String = "",
    val subjects: List<String> = emptyList(),
    val pillars: List<Pair<String, String>> = emptyList(),
)

data class SchoolFacilityInfo(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
)

data class ChatMessage(
    val id: String,
    val sender: String, // "user" or "assistant"
    val text: String,
    val timestamp: String,
    val isSuggestion: Boolean = false,
)

data class ImportantDownloadRecord(
    val id: String,
    val title: String,
    val category: String,
    val description: String = "",
    val fileName: String,
    val mimeType: String,
    val fileExtLabel: String,
    val fileSizeBytes: Long = 0L,
    val storagePath: String? = null,
    val publicUrl: String? = null,
    val localFilePath: String? = null,
    val targetClass: String = "All Classes",
    val uploadedBy: String = "School Administration",
    val uploadedRole: String = "principal",
    val createdAt: String = "",
    val isSynced: Boolean = false,
)

data class TopperAlumniRecord(
    val id: String,
    val studentName: String,
    val category: String, // "Board Topper" or "Notable Alumni"
    val classOrBatch: String,
    val scoreOrAchievement: String,
    val quote: String = "",
    val house: String = "Nalanda",
    val isFeatured: Boolean = true,
    val createdAt: String = "",
)

data class PtmSlotRecord(
    val id: String,
    val ptmDate: String,
    val timeSlot: String,
    val className: String,
    val teacherName: String,
    val teacherEmail: String = "",
    val studentName: String? = null,
    val parentName: String? = null,
    val studentEmail: String? = null,
    val tokenCode: String? = null,
    val parentTopic: String = "",
    val teacherNotes: String = "",
    val status: String = "Available", // Available, Booked, Completed, Cancelled
    val createdAt: String = "",
)

data class LibraryBookRecord(
    val id: String,
    val accessionNo: String,
    val title: String,
    val author: String,
    val category: String,
    val shelfCode: String,
    val totalCopies: Int,
    val availableCopies: Int,
)

data class LibraryLoanRecord(
    val id: String,
    val bookId: String,
    val bookTitle: String,
    val accessionNo: String,
    val studentId: String,
    val studentName: String,
    val className: String,
    val rollNo: String,
    val issuedDate: String,
    val dueDate: String,
    val returnedDate: String? = null,
    val status: String = "Issued", // Issued, Returned
    val remarks: String = "",
)

data class CertificateIssueRecord(
    val id: String,
    val serialNumber: String,
    val certificateType: String,
    val studentId: String,
    val studentName: String,
    val admissionNo: String,
    val rollNo: String,
    val className: String,
    val fatherOrGuardianName: String,
    val sessionYear: String,
    val purpose: String,
    val status: String = "Issued", // Requested, Issued
    val issuedBy: String = "",
    val issuedDate: String = "",
)


