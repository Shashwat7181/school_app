/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example

import com.example.model.*
import com.example.utils.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.charset.StandardCharsets

class CampusExtensionsAndBrandingTest {

    @Test
    fun `Shashwat Mishra is credited cleanly and no AI branding remains in constants or help desk`() {
        assertEquals("Shashwat Mishra", SchoolConstants.DEVELOPER_NAME)
        assertTrue(SchoolConstants.DEVELOPER_CREDIT.contains("Shashwat Mishra"))

        SchoolConstants.CAMPUS_HIGHLIGHTS.forEach { item ->
            assertFalse("Highlight should not reference AI: $item", Regex("\\bAI\\b").containsMatchIn(item))
        }
        SchoolConstants.ACADEMIC_WINGS.forEach { wing ->
            assertFalse(wing.focusTitle.contains("AI-", ignoreCase = true))
            assertFalse(wing.summary.contains("SARASWATI AI", ignoreCase = true))
        }

        val devReply = SmartHelpDeskEngine.answerQuery(
            query = "Who is the developer of this app?",
            role = UserRole.STUDENT,
            profile = null,
            students = emptyList(),
            attendance = emptyList(),
            homework = emptyList(),
            notices = emptyList(),
            inquiries = emptyList(),
            events = emptyList(),
        )
        assertTrue(devReply.contains("Shashwat Mishra"))
    }

    @Test
    fun `topper alumni filter validation and Moshi roundtrip succeed`() {
        val list = CampusExtensionsEngine.DEFAULT_TOPPERS_ALUMNI
        assertEquals(2, CampusExtensionsEngine.filterToppers(list, "Board Topper").size)
        assertEquals(2, CampusExtensionsEngine.filterToppers(list, "Notable Alumni").size)
        assertNotNull(CampusExtensionsEngine.validateTopperInput("A", "Class 12", "99%"))
        assertNull(CampusExtensionsEngine.validateTopperInput("Priya Verma", "Class 12", "98.8%"))

        val json = CampusExtensionsEngine.serializeToppers(list)
        val parsed = CampusExtensionsEngine.parseToppers(json)
        assertEquals(list.size, parsed.size)
        assertEquals(list.first().studentName, parsed.first().studentName)
    }

    @Test
    fun `PTM booking prevents duplicate booking supports cancel and complete notes`() {
        val initial = CampusExtensionsEngine.DEFAULT_PTM_SLOTS
        val bookedRes = CampusExtensionsEngine.bookPtmSlot(
            slots = initial,
            slotId = "ptm-3",
            studentName = "Riya Gupta",
            parentName = "Suresh Gupta",
            studentEmail = "riya@sarswati.com",
            topic = "Maths practice",
        )
        assertTrue(bookedRes.isSuccess)
        val afterBook = bookedRes.getOrThrow()
        val bookedSlot = afterBook.first { it.id == "ptm-3" }
        assertEquals("Booked", bookedSlot.status)
        assertTrue(bookedSlot.tokenCode?.startsWith("PTM-") == true)

        // Attempt booking same day/class twice for same student
        val dupRes = CampusExtensionsEngine.bookPtmSlot(
            slots = afterBook,
            slotId = "ptm-1",
            studentName = "Aarav Sharma",
            parentName = "Rajesh Sharma",
            studentEmail = "demo@sarswati.com",
            topic = "Second slot attempt",
        )
        assertTrue(dupRes.isFailure)

        val completed = CampusExtensionsEngine.completePtmSlot(afterBook, "ptm-3", "Needs extra NCERT examples")
        assertEquals("Completed", completed.first { it.id == "ptm-3" }.status)
        assertEquals("Needs extra NCERT examples", completed.first { it.id == "ptm-3" }.teacherNotes)

        val cancelled = CampusExtensionsEngine.cancelPtmSlot(completed, "ptm-3")
        assertEquals("Available", cancelled.first { it.id == "ptm-3" }.status)
        assertNull(cancelled.first { it.id == "ptm-3" }.tokenCode)
    }

    @Test
    fun `smart library book issue return and overdue calculations work accurately`() {
        val books = CampusExtensionsEngine.DEFAULT_LIBRARY_BOOKS
        val loans = CampusExtensionsEngine.DEFAULT_LIBRARY_LOANS
        val student = StudentRecord("stu-2", "SSVM-102", "2", "Kavya Tiwari", "Class 10", "A", "Mohan Tiwari", "9999999999")

        val issueRes = CampusExtensionsEngine.issueBook(books, loans, "lib-1", student, "2026-12-01", "Physics prep")
        assertTrue(issueRes.isSuccess)
        val (booksAfterIssue, loansAfterIssue) = issueRes.getOrThrow()
        assertEquals(9, booksAfterIssue.first { it.id == "lib-1" }.availableCopies)
        val newLoan = loansAfterIssue.first()
        assertEquals("2026-12-15", newLoan.dueDate)
        assertFalse(CampusExtensionsEngine.isLoanOverdue(newLoan, "2026-12-14"))
        assertTrue(CampusExtensionsEngine.isLoanOverdue(newLoan, "2026-12-16"))

        // Prevent duplicate active issue of same book to same student
        val dupIssue = CampusExtensionsEngine.issueBook(booksAfterIssue, loansAfterIssue, "lib-1", student, "2026-12-02")
        assertTrue(dupIssue.isFailure)

        val returnRes = CampusExtensionsEngine.returnBook(booksAfterIssue, loansAfterIssue, newLoan.id, "2026-12-10")
        assertTrue(returnRes.isSuccess)
        val (booksAfterReturn, loansAfterReturn) = returnRes.getOrThrow()
        assertEquals(10, booksAfterReturn.first { it.id == "lib-1" }.availableCopies)
        assertEquals("Returned", loansAfterReturn.first { it.id == newLoan.id }.status)
    }

    @Test
    fun `certificate serial and PDF 1_4 output contain valid structure and details`() {
        val serial = CampusExtensionsEngine.generateCertificateSerial(0, 2026)
        assertEquals("SSVM-CERT-2026-0101", serial)

        val cert = CampusExtensionsEngine.DEFAULT_CERTIFICATES.first()
        val pdfBytes = CampusExtensionsEngine.buildCertificatePdfBytes(cert)
        val pdfText = String(pdfBytes, StandardCharsets.US_ASCII)
        assertTrue(pdfText.startsWith("%PDF-1.4"))
        assertTrue(pdfText.contains("%%EOF"))
        assertTrue(pdfText.contains(cert.serialNumber))
        assertTrue(pdfText.contains(cert.studentName))

        val roundtrip = CampusExtensionsEngine.parseCertificates(CampusExtensionsEngine.serializeCertificates(listOf(cert)))
        assertEquals(1, roundtrip.size)
        assertEquals(cert.serialNumber, roundtrip.first().serialNumber)
    }
}
