package com.example

import com.example.model.*
import com.example.utils.BroadcastCategory
import com.example.utils.SmartCampusToolsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCampusToolsTest {

    private fun sampleStudents() = listOf(
        StudentRecord(
            id = "s1", admissionNo = "ADM101", rollNo = "1", name = "Aarav Mishra",
            className = "Class 10", section = "A", guardianName = "Rakesh Mishra",
            mobile = "9876543210", attendancePct = 94.0, feePendingAmount = 0, lastExamPct = 93.5,
        ),
        StudentRecord(
            id = "s2", admissionNo = "ADM102", rollNo = "2", name = "Kavya Tiwari",
            className = "Class 10", section = "A", guardianName = "Suman Tiwari",
            mobile = "9876543211", attendancePct = 68.0, feePendingAmount = 7500, lastExamPct = 71.0,
        ),
    )

    @Test
    fun bilingualBroadcastBuildsHindiAndEnglishOutreach() {
        val msg = SmartCampusToolsEngine.buildBilingualBroadcast(
            BroadcastCategory.FEE_REMINDER,
            sampleStudents(),
            "",
        )
        assertEquals(1, msg.targetCount)
        assertTrue(msg.hindiText.contains("अभिभावक"))
        assertTrue(msg.englishText.contains("7500"))
    }

    @Test
    fun ptmSchedulerAssignsConflictFreeSlots() {
        val slots = SmartCampusToolsEngine.generatePtmSchedule(sampleStudents(), startHour = 9, startMinute = 0, slotDurationMin = 10)
        assertEquals(2, slots.size)
        assertEquals("09:00 – 09:10", slots[0].timeWindow)
        assertEquals("09:10 – 09:20", slots[1].timeWindow)
        assertTrue(slots[1].focusTopic.contains("Attendance Review"))
    }

    @Test
    fun whatIfMarksSimulatorImprovesGradeAndCgpa() {
        val rows = listOf(
            MarksEntryRow("s2", "2", "Kavya Tiwari", "Class 10", "A", "Maths", "Half Yearly", 50.0, 15.0, 80, 20),
            MarksEntryRow("s2", "2", "Kavya Tiwari", "Class 10", "A", "Science", "Half Yearly", 52.0, 15.0, 80, 20),
        )
        val sim = SmartCampusToolsEngine.simulateWhatIfMarks(rows, bonusMarksPerSubject = 20.0)
        assertTrue(sim.simulatedPct > sim.baselinePct)
        assertTrue(sim.simulatedCgpa > sim.baselineCgpa)
    }

    @Test
    fun liveBellDetectsMorningAssemblyAndPeriods() {
        val assembly = SmartCampusToolsEngine.computeLiveCampusBell(7, 50)
        assertTrue(assembly.inSession)
        assertTrue(assembly.periodTitle.contains("Assembly"))

        val afterHours = SmartCampusToolsEngine.computeLiveCampusBell(16, 15)
        assertTrue(!afterHours.inSession)
    }

    @Test
    fun scholarshipScannerAndSafetyScoreComputeAccurately() {
        val cands = SmartCampusToolsEngine.scanScholarshipEligibility(sampleStudents(), emptyList(), emptyList())
        assertEquals(1, cands.size)
        assertEquals(50, cands.first().waiverPct)

        val score = SmartCampusToolsEngine.computeSafetyComplianceScore(SmartCampusToolsEngine.DEFAULT_SAFETY_CHECKS)
        assertEquals(80, score)
    }
}
