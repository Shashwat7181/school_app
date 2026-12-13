package com.example.utils

import com.example.model.*
import kotlin.math.roundToInt

enum class StudentRiskLevel(val label: String) {
    CRITICAL("Critical"),
    WATCH("Watch"),
    HEALTHY("Healthy"),
}

data class StudentRiskProfile(
    val student: StudentRecord,
    val attendancePct: Double,
    val examAvgPct: Double?,
    val feeStatus: String,
    val feeDueAmount: Int,
    val riskScore: Int,
    val level: StudentRiskLevel,
    val reasons: List<String>,
)

data class ClassPerformanceMetric(
    val className: String,
    val studentCount: Int,
    val avgAttendancePct: Double,
    val avgExamPct: Double?,
    val totalPaidFee: Int,
    val totalPendingFee: Int,
    val collectionRatePct: Double,
    val syllabusCompletionPct: Int,
)

data class HouseStanding(
    val houseName: String,
    val studentCount: Int,
    val avgAttendancePct: Double,
    val avgExamPct: Double,
    val compositePoints: Double,
    val rank: Int,
)

data class PaymentMixSlice(
    val label: String,
    val amount: Int,
    val sharePct: Double,
)

data class AdmissionsFunnelMetrics(
    val totalInquiries: Int,
    val newCount: Int,
    val contactedCount: Int,
    val visitedCount: Int,
    val enrolledCount: Int,
    val conversionRatePct: Double,
)

data class NepReadinessMetrics(
    val totalStudents: Int,
    val penReadyCount: Int,
    val apaarReadyCount: Int,
    val portalReadyCount: Int,
    val readinessPct: Double,
)

data class InstitutionalHealthSummary(
    val compositeScore: Int,
    val attendanceScorePct: Double,
    val feeCollectionPct: Double,
    val syllabusPct: Double,
    val examPassRatePct: Double,
    val totalCollectedFee: Int,
    val totalPendingDue: Int,
    val criticalRiskCount: Int,
    val watchRiskCount: Int,
    val classMetrics: List<ClassPerformanceMetric>,
    val riskProfiles: List<StudentRiskProfile>,
    val houseStandings: List<HouseStanding>,
    val paymentMix: List<PaymentMixSlice>,
    val admissionsFunnel: AdmissionsFunnelMetrics,
    val nepReadiness: NepReadinessMetrics,
)

/**
 * Pure deterministic Executive BI, Predictive Dropout Risk Radar, House Championship,
 * and NEP-2020 Compliance analytics derived 100% from live school records.
 */
object ExecutiveAnalyticsLogic {

    private fun round1(value: Double): Double =
        if (!value.isFinite()) 0.0 else (value * 10.0).roundToInt() / 10.0

    fun computeStudentAttendancePct(
        student: StudentRecord,
        attendance: List<AttendanceRecord>,
    ): Double {
        val rows = attendance.filter { it.studentId == student.id }
        if (rows.isEmpty()) return round1(student.attendancePct.coerceIn(0.0, 100.0))
        val present = rows.count {
            it.status.equals("Present", ignoreCase = true) ||
                it.status.equals("Late", ignoreCase = true)
        }
        return round1((present * 100.0) / rows.size)
    }

    fun computeStudentExamPct(
        student: StudentRecord,
        marksRows: List<MarksEntryRow>,
    ): Double? {
        val rows = marksRows.filter { it.studentId == student.id }
        if (rows.isNotEmpty()) {
            val totalObtained = rows.sumOf { it.theoryMarks + it.practicalMarks }
            val totalMax = rows.sumOf { it.maxTheory + it.maxPractical }.toDouble()
            if (totalMax > 0.0) {
                return round1((totalObtained / totalMax) * 100.0)
            }
        }
        return if (student.lastExamPct > 0.0) round1(student.lastExamPct.coerceIn(0.0, 100.0)) else null
    }

    private fun computeStudentPaidAndDue(
        student: StudentRecord,
        feeRecords: List<FeeRecord>,
        feeAccounts: List<StudentFeeAccount>,
        feeStructures: List<ClassFeeStructure>,
        feeTransactions: List<FeeTransaction>,
    ): Triple<String, Int, Int> { // status, paid, due
        val (status, due) = AcademicLogic.computeDynamicStudentFeeStatus(
            student = student,
            feeRecords = feeRecords,
            feeAccounts = feeAccounts,
            feeStructures = feeStructures,
        )
        val account = feeAccounts.firstOrNull { it.studentId == student.id }
        val txPaid = feeTransactions.filter { it.studentId == student.id }.sumOf { it.amountPaid }
        val recPaid = feeRecords.filter {
            it.studentRollNo.equals(student.rollNo, ignoreCase = true) &&
                it.className.equals(student.className, ignoreCase = true)
        }.sumOf { it.paidAmount }
        val paid = maxOf(account?.totalPaid ?: 0, txPaid, recPaid)
        return Triple(status, paid.coerceAtLeast(0), due.coerceAtLeast(0))
    }

    fun evaluateStudentRisk(
        student: StudentRecord,
        attendance: List<AttendanceRecord>,
        marksRows: List<MarksEntryRow>,
        feeRecords: List<FeeRecord>,
        feeAccounts: List<StudentFeeAccount>,
        feeStructures: List<ClassFeeStructure>,
        feeTransactions: List<FeeTransaction>,
    ): StudentRiskProfile {
        val attPct = computeStudentAttendancePct(student, attendance)
        val examPct = computeStudentExamPct(student, marksRows)
        val (feeStatus, _, feeDue) = computeStudentPaidAndDue(
            student, feeRecords, feeAccounts, feeStructures, feeTransactions
        )

        var score = 0
        val reasons = mutableListOf<String>()

        when {
            attPct < 60.0 -> {
                score += 50
                reasons += "Attendance critical (${attPct}%)"
            }
            attPct < 75.0 -> {
                score += 32
                reasons += "Attendance below 75% (${attPct}%)"
            }
        }

        if (examPct != null) {
            when {
                examPct < 35.0 -> {
                    score += 40
                    reasons += "Academic failure risk (${examPct}%)"
                }
                examPct < 50.0 -> {
                    score += 20
                    reasons += "Low exam standing (${examPct}%)"
                }
            }
        }

        when {
            feeDue >= 5000 -> {
                score += 25
                reasons += "High fee due (${AcademicLogic.formatInr(feeDue)})"
            }
            feeDue >= 1500 -> {
                score += 12
                reasons += "Pending fee (${AcademicLogic.formatInr(feeDue)})"
            }
        }

        val cappedScore = score.coerceIn(0, 100)
        val level = when {
            cappedScore >= 50 -> StudentRiskLevel.CRITICAL
            cappedScore >= 25 -> StudentRiskLevel.WATCH
            else -> StudentRiskLevel.HEALTHY
        }

        return StudentRiskProfile(
            student = student,
            attendancePct = attPct,
            examAvgPct = examPct,
            feeStatus = feeStatus,
            feeDueAmount = feeDue,
            riskScore = cappedScore,
            level = level,
            reasons = reasons,
        )
    }

    fun computeHouseStandings(
        students: List<StudentRecord>,
        attendance: List<AttendanceRecord>,
        marksRows: List<MarksEntryRow>,
    ): List<HouseStanding> {
        if (students.isEmpty()) return emptyList()
        val grouped = students.groupBy { it.house.ifBlank { "Nalanda" }.trim() }
        val scored = grouped.map { (house, members) ->
            val avgAtt = members.map { computeStudentAttendancePct(it, attendance) }.average()
            val examList = members.mapNotNull { computeStudentExamPct(it, marksRows) }
            val avgExam = if (examList.isNotEmpty()) examList.average() else 0.0
            val composite = round1((avgAtt * 0.45) + (avgExam * 0.55) + (members.size.coerceAtMost(20) * 0.25))
            HouseStanding(
                houseName = house,
                studentCount = members.size,
                avgAttendancePct = round1(avgAtt),
                avgExamPct = round1(avgExam),
                compositePoints = composite,
                rank = 1,
            )
        }.sortedByDescending { it.compositePoints }

        return scored.mapIndexed { idx, item -> item.copy(rank = idx + 1) }
    }

    fun computeClassMetrics(
        students: List<StudentRecord>,
        attendance: List<AttendanceRecord>,
        marksRows: List<MarksEntryRow>,
        feeRecords: List<FeeRecord>,
        feeAccounts: List<StudentFeeAccount>,
        feeStructures: List<ClassFeeStructure>,
        feeTransactions: List<FeeTransaction>,
        syllabusTopics: List<SyllabusTopicRecord>,
    ): List<ClassPerformanceMetric> {
        if (students.isEmpty()) return emptyList()
        val distinctClasses = students.map { it.className }.distinct()
        val orderedClasses = SchoolConstants.CLASSES_LIST.filter { it in distinctClasses } +
            distinctClasses.filter { it !in SchoolConstants.CLASSES_LIST }

        return orderedClasses.map { cls ->
            val clsStudents = students.filter { it.className == cls }
            val avgAtt = if (clsStudents.isNotEmpty()) {
                round1(clsStudents.map { computeStudentAttendancePct(it, attendance) }.average())
            } else 0.0
            val examList = clsStudents.mapNotNull { computeStudentExamPct(it, marksRows) }
            val avgExam = if (examList.isNotEmpty()) round1(examList.average()) else null

            var paidSum = 0
            var dueSum = 0
            clsStudents.forEach { stu ->
                val (_, paid, due) = computeStudentPaidAndDue(
                    stu, feeRecords, feeAccounts, feeStructures, feeTransactions
                )
                paidSum += paid
                dueSum += due
            }
            val expected = paidSum + dueSum
            val collectionRate = if (expected > 0) round1((paidSum * 100.0) / expected) else 100.0

            val clsTopics = syllabusTopics.filter { it.className == cls }
            val sylPct = if (clsTopics.isNotEmpty()) {
                (clsTopics.count { it.status.equals("Completed", ignoreCase = true) } * 100) / clsTopics.size
            } else 0

            ClassPerformanceMetric(
                className = cls,
                studentCount = clsStudents.size,
                avgAttendancePct = avgAtt,
                avgExamPct = avgExam,
                totalPaidFee = paidSum,
                totalPendingFee = dueSum,
                collectionRatePct = collectionRate,
                syllabusCompletionPct = sylPct,
            )
        }
    }

    fun computePaymentMix(
        feeTransactions: List<FeeTransaction>,
        feeRecords: List<FeeRecord>,
    ): List<PaymentMixSlice> {
        val grouped = linkedMapOf<String, Int>()
        if (feeTransactions.isNotEmpty()) {
            feeTransactions.forEach { tx ->
                val mode = tx.paymentMode.ifBlank { "Cash" }
                grouped[mode] = (grouped[mode] ?: 0) + tx.amountPaid.coerceAtLeast(0)
            }
        } else {
            feeRecords.forEach { rec ->
                if (rec.paidAmount > 0) {
                    val mode = rec.paymentMode.ifBlank { "Cash" }
                    grouped[mode] = (grouped[mode] ?: 0) + rec.paidAmount
                }
            }
        }
        val total = grouped.values.sum().coerceAtLeast(1)
        return grouped.entries
            .filter { it.value > 0 }
            .sortedByDescending { it.value }
            .map { (mode, amt) ->
                PaymentMixSlice(
                    label = mode,
                    amount = amt,
                    sharePct = round1((amt * 100.0) / total),
                )
            }
    }

    fun computeAdmissionsFunnel(inquiries: List<AdmissionInquiryRecord>): AdmissionsFunnelMetrics {
        val total = inquiries.size
        val newC = inquiries.count { it.status.equals("New", ignoreCase = true) }
        val contactedC = inquiries.count { it.status.equals("Contacted", ignoreCase = true) }
        val visitedC = inquiries.count {
            it.status.equals("Visited", ignoreCase = true) ||
                it.status.equals("Scheduled", ignoreCase = true)
        }
        val enrolledC = inquiries.count {
            it.status.equals("Enrolled", ignoreCase = true) ||
                it.status.equals("Admitted", ignoreCase = true) ||
                it.status.equals("Approved", ignoreCase = true)
        }
        val conv = if (total > 0) round1((enrolledC * 100.0) / total) else 0.0
        return AdmissionsFunnelMetrics(
            totalInquiries = total,
            newCount = newC,
            contactedCount = contactedC,
            visitedCount = visitedC,
            enrolledCount = enrolledC,
            conversionRatePct = conv,
        )
    }

    fun computeNepReadiness(students: List<StudentRecord>): NepReadinessMetrics {
        if (students.isEmpty()) return NepReadinessMetrics(0, 0, 0, 0, 0.0)
        val pen = students.count { it.penId.isNotBlank() }
        val apaar = students.count { it.apaarId.isNotBlank() }
        val portal = students.count { it.email.isNotBlank() }
        val avg = ((pen + apaar + portal) * 100.0) / (students.size * 3.0)
        return NepReadinessMetrics(
            totalStudents = students.size,
            penReadyCount = pen,
            apaarReadyCount = apaar,
            portalReadyCount = portal,
            readinessPct = round1(avg),
        )
    }

    fun buildInstitutionalSummary(
        students: List<StudentRecord>,
        attendance: List<AttendanceRecord>,
        marksRows: List<MarksEntryRow>,
        feeRecords: List<FeeRecord>,
        feeAccounts: List<StudentFeeAccount>,
        feeStructures: List<ClassFeeStructure>,
        feeTransactions: List<FeeTransaction>,
        syllabusTopics: List<SyllabusTopicRecord>,
        inquiries: List<AdmissionInquiryRecord>,
    ): InstitutionalHealthSummary {
        val riskProfiles = students.map { stu ->
            evaluateStudentRisk(
                stu, attendance, marksRows, feeRecords, feeAccounts, feeStructures, feeTransactions
            )
        }.sortedByDescending { it.riskScore }

        val classMetrics = computeClassMetrics(
            students, attendance, marksRows, feeRecords, feeAccounts, feeStructures, feeTransactions, syllabusTopics
        )
        val houseStandings = computeHouseStandings(students, attendance, marksRows)
        val paymentMix = computePaymentMix(feeTransactions, feeRecords)
        val funnel = computeAdmissionsFunnel(inquiries)
        val nep = computeNepReadiness(students)

        val avgAtt = if (riskProfiles.isNotEmpty()) {
            round1(riskProfiles.map { it.attendancePct }.average())
        } else 0.0

        val totalCollected = classMetrics.sumOf { it.totalPaidFee }
        val totalDue = classMetrics.sumOf { it.totalPendingFee }
        val totalExpected = totalCollected + totalDue
        val feeCollectionPct = if (totalExpected > 0) round1((totalCollected * 100.0) / totalExpected) else 0.0

        val syllabusPct = if (syllabusTopics.isNotEmpty()) {
            round1((syllabusTopics.count { it.status.equals("Completed", ignoreCase = true) } * 100.0) / syllabusTopics.size)
        } else 0.0

        val examScores = riskProfiles.mapNotNull { it.examAvgPct }
        val passRate = if (examScores.isNotEmpty()) {
            round1((examScores.count { it >= 33.0 } * 100.0) / examScores.size)
        } else 0.0

        // Composite Institutional Score (weighted average across populated signals)
        var weightSum = 0.0
        var weightedVal = 0.0
        if (students.isNotEmpty()) {
            weightedVal += avgAtt * 0.35
            weightSum += 0.35
        }
        if (totalExpected > 0) {
            weightedVal += feeCollectionPct * 0.30
            weightSum += 0.30
        }
        if (examScores.isNotEmpty()) {
            weightedVal += passRate * 0.20
            weightSum += 0.20
        }
        if (syllabusTopics.isNotEmpty()) {
            weightedVal += syllabusPct * 0.15
            weightSum += 0.15
        }
        val compositeScore = if (weightSum > 0.0) (weightedVal / weightSum).roundToInt().coerceIn(0, 100) else 0

        return InstitutionalHealthSummary(
            compositeScore = compositeScore,
            attendanceScorePct = avgAtt,
            feeCollectionPct = feeCollectionPct,
            syllabusPct = syllabusPct,
            examPassRatePct = passRate,
            totalCollectedFee = totalCollected,
            totalPendingDue = totalDue,
            criticalRiskCount = riskProfiles.count { it.level == StudentRiskLevel.CRITICAL },
            watchRiskCount = riskProfiles.count { it.level == StudentRiskLevel.WATCH },
            classMetrics = classMetrics,
            riskProfiles = riskProfiles,
            houseStandings = houseStandings,
            paymentMix = paymentMix,
            admissionsFunnel = funnel,
            nepReadiness = nep,
        )
    }
}
