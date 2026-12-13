package com.example

import com.example.model.*
import com.example.utils.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Date

class EnterpriseAndExamLogicTest {

    @Test
    fun testGstinValidationAndGstBreakdown() {
        // Valid GSTIN: 22AAAAA0000A1Z5
        assertTrue(EnterpriseErpLogic.validateGstin("22AAAAA0000A1Z5"))
        assertFalse(EnterpriseErpLogic.validateGstin("INVALID_GSTIN"))

        val intra = EnterpriseErpLogic.computeGstBreakdown(10000.0, 18, "Intra-State")
        assertEquals(10000.0, intra.taxableAmount, 0.01)
        assertEquals(900.0, intra.cgstAmount, 0.01)
        assertEquals(900.0, intra.sgstAmount, 0.01)
        assertEquals(0.0, intra.igstAmount, 0.01)
        assertEquals(11800.0, intra.totalAmount, 0.01)

        val inter = EnterpriseErpLogic.computeGstBreakdown(10000.0, 18, "Inter-State")
        assertEquals(1800.0, inter.igstAmount, 0.01)
        assertEquals(0.0, inter.cgstAmount, 0.01)
        assertEquals(11800.0, inter.totalAmount, 0.01)
    }

    @Test
    fun testPayrollCalculations() {
        val profile = StaffSalaryProfile(
            staffId = "st-1",
            staffEmail = "teacher@saraswati.edu",
            staffName = "Ramesh Sharma",
            designation = "Senior Acharya",
            department = "Science",
            branchId = "branch-hq",
            basicPay = 20000.0,
            daPct = 18.0,
            hraPct = 15.0,
            specialAllowance = 2000.0,
            pfEnabled = true,
            esiEnabled = true,
            professionalTax = 200.0,
            tdsMonthly = 0.0,
        )
        val line = EnterpriseErpLogic.calculatePayrollLine(profile, "2026-12", 26, 2)
        assertEquals("2026-12", line.monthKey)
        assertTrue(line.grossEarnings > 0.0)
        assertTrue(line.netPay < line.grossEarnings)
        assertEquals(2, line.lwpDays)
    }

    @Test
    fun testSecurityAuditHashChain() {
        val entry1 = EnterpriseErpLogic.createChainedAuditEntry(
            timestamp = "2026-12-06T10:00:00Z",
            branchId = "branch-hq",
            module = "EXAM",
            severity = "INFO",
            actorName = "Principal",
            actorRole = "Principal",
            action = "UNLOCK_MARKS",
            targetResource = "Class 10",
            summary = "Unlocked marks entry for Class 10",
            metadataJson = "{}",
            userAgentShort = "Android",
            previousHeadHash = "",
        )
        assertNotNull(entry1.entryHash)
        assertEquals("GENESIS_00000000", entry1.prevHash)

        val entry2 = EnterpriseErpLogic.createChainedAuditEntry(
            timestamp = "2026-12-06T11:00:00Z",
            branchId = "branch-hq",
            module = "FEES",
            severity = "INFO",
            actorName = "Cashier",
            actorRole = "Teacher",
            action = "FEE_COLLECTION",
            targetResource = "Roll 101",
            summary = "Collected fee ₹5000",
            metadataJson = "{}",
            userAgentShort = "Android",
            previousHeadHash = entry1.entryHash,
        )
        assertEquals(entry1.entryHash, entry2.prevHash)

        val verification = EnterpriseErpLogic.verifyAuditLogChain(listOf(entry2, entry1))
        assertTrue(verification.valid)
        assertEquals(2, verification.checkedCount)
    }

    @Test
    fun testExamEngineTermSchemesAndDivision() {
        val monthlySchemes = ExamEngineLogic.buildDefaultSchemesForClassTerm("2026-27", "Class 10", "First Monthly")
        assertEquals(10, monthlySchemes.size)
        assertEquals(20.0, monthlySchemes.first().maxWritten, 0.01)

        assertEquals("First", ExamEngineLogic.computeDivision(75.5))
        assertEquals("Second", ExamEngineLogic.computeDivision(50.0))
        assertEquals("Fail", ExamEngineLogic.computeDivision(25.0))
        assertEquals("Ist", ExamEngineLogic.formatOrdinalRank(1))
        assertEquals("IIIrd", ExamEngineLogic.formatOrdinalRank(3))
        assertEquals("12th", ExamEngineLogic.formatOrdinalRank(12))
    }

    @Test
    fun testFestivalThemeEngine() {
        val explicit = FestivalThemeEngine.resolveActiveFestival("diwali")
        assertNotNull(explicit)
        assertEquals("Diwali", explicit?.festival?.label)

        val off = FestivalThemeEngine.resolveActiveFestival("off")
        assertNull(off)

        val lunar = FestivalThemeEngine.computeLunarFestivalsForYear(2026)
        assertTrue(lunar.diwali.isNotBlank())
        assertTrue(lunar.holi.isNotBlank())
    }
}
