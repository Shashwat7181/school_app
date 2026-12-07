package com.example.utils

import com.example.model.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

object AcademicLogic {

    fun getSubjectsForClass(className: String?): List<String> = when (className) {
        "Play Group", "Nursery", "LKG", "UKG" -> listOf("Hindi", "English", "Mathematics")
        "Class 1", "Class 2", "Class 3", "Class 4", "Class 5" ->
            listOf("Hindi", "English", "Mathematics", "Science", "Social Science", "Computer Science")
        "Class 6", "Class 7", "Class 8", "Class 9", "Class 10" ->
            listOf("Hindi", "English", "Mathematics", "Science", "Social Science", "Computer Science")
        "Class 11", "Class 12" ->
            listOf("Physics", "Chemistry", "Mathematics", "Biology", "English", "Hindi", "Computer Science")
        else -> SchoolConstants.SUBJECTS_LIST
    }

    fun getExamTermsForClass(className: String?): List<String> =
        if (className == "Class 10" || className == "Class 12") {
            listOf("Pre-Board I (2026-27)", "Pre-Board II (2026-27)", "Half Yearly", "Yearly")
        } else {
            listOf("First Monthly", "Second Monthly", "Third Monthly", "Half Yearly", "Yearly")
        }

    fun calculateMarksSummary(
        theory: Double,
        practical: Double,
        maxTheory: Int = 80,
        maxPractical: Int = 20,
    ): MarksSummary {
        val total = ((theory + practical) * 10.0).roundToInt() / 10.0
        val maxTotal = (maxTheory + maxPractical).toDouble()
        val pct = if (maxTotal > 0.0) ((total / maxTotal) * 1000.0).roundToInt() / 10.0 else 0.0
        val grade = when {
            pct >= 91.0 -> "A1"
            pct >= 81.0 -> "A2"
            pct >= 71.0 -> "B1"
            pct >= 61.0 -> "B2"
            pct >= 51.0 -> "C1"
            pct >= 41.0 -> "C2"
            pct >= 33.0 -> "D"
            else -> "E"
        }
        return MarksSummary(
            total = total,
            maxTotal = maxTotal,
            percentage = pct,
            grade = grade,
            status = if (pct >= 33.0) "Pass" else "Needs Improvement",
        )
    }

    fun computeStudentRanks(rows: List<MarksEntryRow>): Map<String, StudentRankSummary> {
        val grouped = rows.groupBy { it.studentId }
        val scored = grouped.map { (id, list) ->
            val tot = list.sumOf { it.theoryMarks + it.practicalMarks }
            val max = list.sumOf { it.maxTheory + it.maxPractical }.toDouble()
            val summary = calculateMarksSummary(tot, 0.0, max.toInt(), 0)
            id to summary
        }.sortedWith(compareByDescending<Pair<String, MarksSummary>> { it.second.percentage }
            .thenByDescending { it.second.total })

        val out = mutableMapOf<String, StudentRankSummary>()
        var currentRank = 0
        var lastPct = -1.0
        scored.forEachIndexed { index, (id, summary) ->
            if (summary.percentage != lastPct) {
                currentRank = index + 1
                lastPct = summary.percentage
            }
            out[id] = StudentRankSummary(
                studentId = id,
                totalMarks = summary.total,
                maxMarks = summary.maxTotal,
                percentage = summary.percentage,
                grade = summary.grade,
                rank = currentRank,
            )
        }
        return out
    }

    fun sortStudentsNumerically(students: List<StudentRecord>): List<StudentRecord> =
        students.sortedWith { a, b ->
            val clsCmp = a.className.compareTo(b.className)
            if (clsCmp != 0) clsCmp else compareRoll(a.rollNo, b.rollNo)
        }

    fun compareRoll(a: String, b: String): Int {
        val na = a.filter { it.isDigit() }.toIntOrNull()
        val nb = b.filter { it.isDigit() }.toIntOrNull()
        return if (na != null && nb != null && na != nb) na.compareTo(nb) else a.compareTo(b, ignoreCase = true)
    }

    fun computeDashboardMetrics(
        students: List<StudentRecord>,
        profiles: List<UserProfileRecord>,
        attendance: List<AttendanceRecord>,
        homework: List<HomeworkItem>,
    ): DashboardMetrics {
        val activeTeachers = profiles.count { it.role == UserRole.TEACHER }
        val pendingHomework = homework.count { it.status == "Active" || it.status == "Due Today" }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val lblFmt = SimpleDateFormat("dd MMM", Locale.ENGLISH)
        val todayIso = isoFmt.format(Calendar.getInstance().time)

        val todayRows = attendance.filter { it.attendanceDate == todayIso }
        val todayPresent = todayRows.count { it.status == "Present" || it.status == "Late" }
        val todayPct = if (todayRows.isNotEmpty()) ((todayPresent * 1000.0) / todayRows.size).roundToInt() / 10.0 else null

        val trend = (4 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val dateStr = isoFmt.format(cal.time)
            val label = lblFmt.format(cal.time)
            val dayRows = attendance.filter { it.attendanceDate == dateStr }
            val present = dayRows.count { it.status == "Present" || it.status == "Late" }
            val pct = if (dayRows.isNotEmpty()) ((present * 1000.0) / dayRows.size).roundToInt() / 10.0 else 0.0
            AttendanceTrendPoint(
                date = dateStr,
                label = label,
                presentPct = pct,
                presentCount = present,
                totalCount = dayRows.size,
            )
        }

        return DashboardMetrics(
            totalStudents = students.size,
            activeTeachers = activeTeachers,
            todayAttendancePct = todayPct,
            todayPresentCount = todayPresent,
            todayMarkedCount = todayRows.size,
            pendingHomeworkCount = pendingHomework,
            attendanceTrend = trend,
        )
    }

    fun computeDynamicStudentFeeStatus(
        student: StudentRecord,
        feeRecords: List<FeeRecord>,
        feeAccounts: List<StudentFeeAccount>,
        feeStructures: List<ClassFeeStructure>,
    ): Pair<String, Int> {
        val account = feeAccounts.firstOrNull { it.studentId == student.id }
        if (account != null) {
            val status = when {
                account.pendingDue <= 0 -> "Paid"
                account.totalPaid > 0 -> "Partial"
                else -> "Pending"
            }
            return status to account.pendingDue.coerceAtLeast(0)
        }
        val records = feeRecords.filter {
            it.studentRollNo.equals(student.rollNo, ignoreCase = true) &&
                it.className.equals(student.className, ignoreCase = true)
        }
        val structure = feeStructures.firstOrNull { it.className == student.className }
        val annualTarget = if (structure != null) {
            structure.monthlyTuition * 12 + structure.examFee + structure.annualCharges
        } else 0
        if (records.isNotEmpty()) {
            val paid = records.sumOf { it.paidAmount }
            val pending = if (annualTarget > 0) (annualTarget - paid).coerceAtLeast(0) else records.sumOf { it.dueAmount }
            val status = if (pending <= 0) "Paid" else if (paid > 0) "Partial" else "Pending"
            return status to pending
        }
        return student.feeStatus to student.feePendingAmount
    }

    fun findLinkedStudent(students: List<StudentRecord>, profile: RoleProfile?): StudentRecord? {
        if (profile == null || students.isEmpty()) return null
        students.firstOrNull { it.userId == profile.id }?.let { return it }
        students.firstOrNull { it.email.equals(profile.email, ignoreCase = true) }?.let { return it }
        val localPart = profile.email.substringBefore("@").lowercase().replace(Regex("[^a-z0-9]"), "")
        students.firstOrNull {
            it.name.lowercase().replace(Regex("[^a-z0-9]"), "") == localPart
        }?.let { return it }
        return students.firstOrNull {
            it.name.equals(profile.userName, ignoreCase = true)
        }
    }

    fun isNotificationTargetedToUser(n: NotificationItem, profile: RoleProfile, linkedStudent: StudentRecord?): Boolean {
        val role = n.targetRole.lowercase()
        val emailMatch = !n.targetUserEmail.isNullOrBlank() && n.targetUserEmail.equals(profile.email, ignoreCase = true)
        if (!n.targetUserEmail.isNullOrBlank() && !emailMatch) return false
        return when (profile.role) {
            UserRole.PRINCIPAL, UserRole.DESIGNER -> role == "all" || role == "principal"
            UserRole.TEACHER -> role == "all" || role == "teacher" || role == "classteacher"
            UserRole.STUDENT -> {
                val roleOk = role == "all" || role == "student"
                val classOk = n.targetClass.isNullOrBlank() || linkedStudent?.className == n.targetClass
                roleOk && classOk
            }
        }
    }

    fun validatePublicInquiry(
        studentName: String,
        parentName: String,
        phone: String,
        applyingClass: String,
    ): String? {
        if (studentName.trim().length < 2) return "Enter student's full name (at least 2 characters)."
        if (parentName.trim().length < 2) return "Enter parent / guardian name."
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 10) return "Enter a valid 10-digit parent mobile number."
        if (applyingClass.isBlank()) return "Select target class."
        return null
    }

    fun formatInr(amount: Int): String {
        val fmt = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${fmt.format(amount)}"
    }

    fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        text.lines().forEach { line ->
            if (line.isBlank()) return@forEach
            val cells = mutableListOf<String>()
            val sb = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val c = line[i]
                when {
                    c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                        sb.append('"')
                        i++
                    }
                    c == '"' -> inQuotes = !inQuotes
                    c == ',' && !inQuotes -> {
                        cells.add(sb.toString().trim())
                        sb.clear()
                    }
                    else -> sb.append(c)
                }
                i++
            }
            cells.add(sb.toString().trim())
            rows.add(cells)
        }
        return rows
    }
}
