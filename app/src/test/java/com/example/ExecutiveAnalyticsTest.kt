package com.example

import com.example.model.*
import com.example.utils.*
import org.junit.Assert.*
import org.junit.Test

class ExecutiveAnalyticsTest {

    private fun sampleStudent(
        id: String,
        name: String,
        cls: String,
        house: String,
        attPct: Double,
        feeDue: Int,
        penId: String = "",
        apaarId: String = "",
        email: String = "",
    ) = StudentRecord(
        id = id,
        admissionNo = "ADM-$id",
        rollNo = id,
        name = name,
        className = cls,
        section = "A",
        guardianName = "Guardian $name",
        mobile = "9876543210",
        attendancePct = attPct,
        feeStatus = if (feeDue <= 0) "Paid" else "Pending",
        feePendingAmount = feeDue,
        house = house,
        penId = penId,
        apaarId = apaarId,
        email = email,
    )

    @Test
    fun testStudentRiskEvaluationLevels() {
        val criticalStu = sampleStudent("1", "Aarav", "Class 10", "Nalanda", attPct = 55.0, feeDue = 6500)
        val watchStu = sampleStudent("2", "Diya", "Class 10", "Takshashila", attPct = 72.0, feeDue = 0)
        val healthyStu = sampleStudent("3", "Kabir", "Class 10", "Nalanda", attPct = 96.0, feeDue = 0)

        val marks = listOf(
            MarksEntryRow("1", "1", "Aarav", "Class 10", "A", "Maths", "Half Yearly", 18.0, 5.0, 80, 20), // 23%
            MarksEntryRow("2", "2", "Diya", "Class 10", "A", "Maths", "Half Yearly", 62.0, 18.0, 80, 20),  // 80%
            MarksEntryRow("3", "3", "Kabir", "Class 10", "A", "Maths", "Half Yearly", 75.0, 19.0, 80, 20), // 94%
        )

        val criticalProfile = ExecutiveAnalyticsLogic.evaluateStudentRisk(
            criticalStu, emptyList(), marks, emptyList(), emptyList(), emptyList(), emptyList()
        )
        assertEquals(StudentRiskLevel.CRITICAL, criticalProfile.level)
        assertTrue(criticalProfile.riskScore >= 50)
        assertTrue(criticalProfile.reasons.size >= 3)

        val watchProfile = ExecutiveAnalyticsLogic.evaluateStudentRisk(
            watchStu, emptyList(), marks, emptyList(), emptyList(), emptyList(), emptyList()
        )
        assertEquals(StudentRiskLevel.WATCH, watchProfile.level)

        val healthyProfile = ExecutiveAnalyticsLogic.evaluateStudentRisk(
            healthyStu, emptyList(), marks, emptyList(), emptyList(), emptyList(), emptyList()
        )
        assertEquals(StudentRiskLevel.HEALTHY, healthyProfile.level)
        assertEquals(0, healthyProfile.riskScore)
    }

    @Test
    fun testHouseStandingsAndPaymentMixAndNepReadiness() {
        val students = listOf(
            sampleStudent("1", "Aarav", "Class 10", "Nalanda", 95.0, 0, penId = "PEN1", apaarId = "APAAR1", email = "a@s.edu"),
            sampleStudent("2", "Diya", "Class 10", "Takshashila", 70.0, 2000, penId = "PEN2", apaarId = "", email = ""),
        )
        val marks = listOf(
            MarksEntryRow("1", "1", "Aarav", "Class 10", "A", "Science", "Half Yearly", 72.0, 18.0, 80, 20),
            MarksEntryRow("2", "2", "Diya", "Class 10", "A", "Science", "Half Yearly", 40.0, 10.0, 80, 20),
        )
        val txs = listOf(
            FeeTransaction("tx1", "RCP-1", "2026-27", "1", "Aarav", "1", "Class 10", "Apr-Jun", 6000, "UPI / QR", "2026-04-05"),
            FeeTransaction("tx2", "RCP-2", "2026-27", "2", "Diya", "2", "Class 10", "Apr", 2000, "Cash", "2026-04-06"),
        )
        val inquiries = listOf(
            AdmissionInquiryRecord("i1", "X", "P", "9999999999", "Class 6", "Old", "Enrolled", "2026-04-01", "2026-04-01"),
            AdmissionInquiryRecord("i2", "Y", "Q", "8888888888", "Class 7", "Old", "New", "2026-04-02", "2026-04-02"),
        )

        val summary = ExecutiveAnalyticsLogic.buildInstitutionalSummary(
            students = students,
            attendance = emptyList(),
            marksRows = marks,
            feeRecords = emptyList(),
            feeAccounts = emptyList(),
            feeStructures = emptyList(),
            feeTransactions = txs,
            syllabusTopics = listOf(
                SyllabusTopicRecord("s1", "Class 10", "Science", 1, "Motion", "2026-08-01", "Completed"),
                SyllabusTopicRecord("s2", "Class 10", "Science", 2, "Light", "2026-09-01", "Pending"),
            ),
            inquiries = inquiries,
        )

        assertEquals(2, summary.houseStandings.size)
        assertEquals("Nalanda", summary.houseStandings.first().houseName)
        assertEquals(1, summary.houseStandings.first().rank)

        assertEquals(2, summary.paymentMix.size)
        assertEquals("UPI / QR", summary.paymentMix.first().label)
        assertEquals(75.0, summary.paymentMix.first().sharePct, 0.1)

        assertEquals(50.0, summary.admissionsFunnel.conversionRatePct, 0.1)
        assertEquals(50.0, summary.syllabusPct, 0.1)
        assertEquals(2, summary.nepReadiness.penReadyCount)
        assertEquals(1, summary.nepReadiness.apaarReadyCount)
        assertTrue(summary.compositeScore in 50..100)
    }
}
