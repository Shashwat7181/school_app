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
        assertEquals(FestivalMotif.DIYA_LIGHTS, explicit?.festival?.motif)

        val off = FestivalThemeEngine.resolveActiveFestival("off")
        assertNull(off)

        assertEquals(8, FestivalThemeEngine.FESTIVAL_THEMES.size)
        FestivalThemeEngine.FESTIVAL_THEMES.values.forEach { cfg ->
            assertNotEquals("Each festival must define a dedicated motif", FestivalMotif.STANDARD, cfg.motif)
            assertNotEquals("Light bg and primary must differ for ${cfg.id}", cfg.lightBgHex, cfg.lightPrimaryHex)
            assertNotEquals("Dark bg and primary must differ for ${cfg.id}", cfg.darkBgHex, cfg.darkPrimaryHex)
        }

        val lunar1 = FestivalThemeEngine.computeLunarFestivalsForYear(2026)
        val lunar2 = FestivalThemeEngine.computeLunarFestivalsForYear(2026)
        assertSame("Repeated lunar lookup should hit cache", lunar1, lunar2)
        assertTrue(lunar1.diwali.isNotBlank())
        assertTrue(lunar1.holi.isNotBlank())
    }

    @Test
    fun testCustomPagesLogic() {
        assertEquals("annual-sports-day-2026", CustomPagesLogic.sanitizeSlug("Annual Sports Day 2026!"))
        assertEquals("custom-page", CustomPagesLogic.sanitizeSlug("   "))

        val html = """
            <h2>Sports Schedule</h2>
            <div style="text-align: center"><strong>Opening Ceremony</strong> at <em>08:30 AM</em></div>
            <ul><li>100m Race</li><li>Relay</li></ul>
            <img src="https://example.com/track.jpg" alt="Track" />
            <a class="btn" href="#portal=events">View Events</a>
        """.trimIndent()
        val blocks = CustomPagesLogic.parseRichBlocks(html)
        assertTrue(blocks.any { it is RichBlock.Heading && it.text == "Sports Schedule" })
        assertTrue(blocks.any { it is RichBlock.Paragraph && it.align == "center" })
        assertTrue(blocks.any { it is RichBlock.BulletList && it.items.size == 2 })
        assertTrue(blocks.any { it is RichBlock.ImageBlock && it.url == "https://example.com/track.jpg" })
        assertTrue(blocks.any { it is RichBlock.ActionButtonBlock && it.href == "#portal=events" })

        val portalPage = CustomPageRecord("1", "Fees", "fees-link", redirectUrl = "#portal=fees")
        assertTrue(CustomPagesLogic.resolveCustomPageAction(portalPage) is CustomPageAction.RedirectPortal)

        val extPage = CustomPageRecord("2", "CBSE", "cbse", redirectUrl = "https://cbse.gov.in")
        assertTrue(CustomPagesLogic.resolveCustomPageAction(extPage) is CustomPageAction.RedirectExternal)

        val regularPage = CustomPageRecord("3", "About", "about-campus")
        assertTrue(CustomPagesLogic.resolveCustomPageAction(regularPage) is CustomPageAction.OpenPage)
    }
}
