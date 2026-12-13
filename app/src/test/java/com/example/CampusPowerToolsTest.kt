package com.example

import com.example.model.*
import com.example.utils.CampusPowerToolsEngine
import org.junit.Assert.*
import org.junit.Test

class CampusPowerToolsTest {

    private fun sampleStudent(
        id: String = "s1",
        name: String = "Aarav Mishra",
        className: String = "Class 10",
        roll: String = "1001",
        pct: Double = 88.0,
        att: Double = 91.0,
        due: Int = 0,
        mobile: String = "9839001122",
    ) = StudentRecord(
        id = id,
        admissionNo = "ADM-101",
        rollNo = roll,
        name = name,
        className = className,
        section = "A",
        guardianName = "R. K. Mishra",
        mobile = mobile,
        attendancePct = att,
        feePendingAmount = due,
        lastExamPct = pct,
    )

    @Test
    fun attendanceRecoveryCalculatesConsecutiveDaysNeededAndSafeBuffer() {
        val low = CampusPowerToolsEngine.computeAttendanceRecovery(60, 100, 75.0)
        assertFalse(low.isEligibleNow)
        assertEquals(60, low.consecutiveDaysNeeded)

        val safe = CampusPowerToolsEngine.computeAttendanceRecovery(90, 100, 75.0)
        assertTrue(safe.isEligibleNow)
        assertEquals(20, safe.maxMissableFutureDays)
    }

    @Test
    fun nepHolisticIndexBlendsStagesAndGrades() {
        val stu = sampleStudent(className = "Class 10", pct = 92.0, att = 95.0)
        val report = CampusPowerToolsEngine.computeNepHolisticIndex(stu, emptyList(), 90)
        assertEquals("Secondary Stage (NEP 5+3+3+4)", report.stageName)
        assertTrue(report.compositeScore >= 90.0)
        assertTrue(report.hpcGrade.contains("Praveen+"))
    }

    @Test
    fun streamMatcherRanksPcmFirstForStrongMathAndScience() {
        val ranked = CampusPowerToolsEngine.recommendClass11Streams(96.0, 92.0, 70.0, 80.0)
        assertEquals("Science (PCM)", ranked.first().streamName)
        assertTrue(ranked.first().matchPct >= ranked.last().matchPct)
    }

    @Test
    fun cbse80Plus20EnforcesMinimumTheoryThreshold() {
        val failTheory = CampusPowerToolsEngine.evaluateCbse80Plus20("Mathematics", 20.0, 19.0)
        assertFalse(failTheory.isPassing)

        val pass = CampusPowerToolsEngine.evaluateCbse80Plus20("Mathematics", 72.0, 19.0)
        assertTrue(pass.isPassing)
        assertEquals("A1", pass.grade)
    }

    @Test
    fun feeInstallmentAndSiblingConcessionMatchExactTotals() {
        val plan = CampusPowerToolsEngine.buildFeeInstallmentPlan(18000, 500, "Quarterly")
        assertEquals(4, plan.size)
        assertEquals(24000, plan.sumOf { it.amountInr })

        val sibling = CampusPowerToolsEngine.calculateSiblingConcession(10000, 2, isStaffWard = false)
        assertEquals(10, sibling.discountPct)
        assertEquals(2000, sibling.savingsInr)
        assertEquals(18000, sibling.netAnnualPayable)

        val staff = CampusPowerToolsEngine.calculateSiblingConcession(10000, 1, isStaffWard = true)
        assertEquals(50, staff.discountPct)
        assertEquals(5000, staff.netAnnualPayable)
    }

    @Test
    fun defaulterLadderAndLibraryFineWorkAccurately() {
        val students = listOf(
            sampleStudent("1", due = 1200),
            sampleStudent("2", due = 3200),
            sampleStudent("3", due = 6500),
        )
        val tiers = CampusPowerToolsEngine.segmentFeeDefaulters(students)
        assertEquals(3, tiers.size)
        assertEquals(1, tiers[0].count)
        assertEquals(1, tiers[1].count)
        assertEquals(1, tiers[2].count)
        assertEquals(8, CampusPowerToolsEngine.computeLibraryFine(4))
    }

    @Test
    fun proxyFinderDivisionsVacancyHashAndParentReachAreConsistent() {
        val slots = listOf(
            TimetableSlotRecord("t1", "Class 10", "Monday", 2, "08:40", "09:20", "Math", "Alok Sir"),
        )
        val profiles = listOf(
            UserProfileRecord("p1", "Alok Sir", "a@s.com", UserRole.TEACHER, "Faculty", avatarInitials = "AS"),
            UserProfileRecord("p2", "Meera Mam", "m@s.com", UserRole.TEACHER, "Faculty", avatarInitials = "MM"),
        )
        val free = CampusPowerToolsEngine.findFreeTeachers(slots, profiles, "Monday", 2)
        assertEquals(listOf("Meera Mam"), free.freeTeachers)
        assertEquals(1, free.busyCount)

        val students = listOf(
            sampleStudent("1", className = "Class 10", pct = 82.0, due = 0, mobile = "9876543210"),
            sampleStudent("2", className = "Class 10", pct = 64.0, due = 1000, mobile = "12345"),
        )
        val div = CampusPowerToolsEngine.analyzeClassDivisions(students, "Class 10")
        assertEquals(1, div.distinctionCount)
        assertEquals(1, div.firstDivCount)

        val vac = CampusPowerToolsEngine.computeSeatVacancies(students, 40).first { it.className == "Class 10" }
        assertEquals(2, vac.enrolled)
        assertEquals(38, vac.vacant)

        val h1 = CampusPowerToolsEngine.generateVerificationHash("TC", "1001", "2026-27")
        val h2 = CampusPowerToolsEngine.generateVerificationHash("TC", "1001", "2026-27")
        assertEquals(h1, h2)
        assertTrue(h1.startsWith("SSVM-TC-"))

        val reach = CampusPowerToolsEngine.computeParentReachPulse(students)
        assertEquals(1, reach.validMobileCount)
        assertEquals(50, reach.reachPct)
    }
}
