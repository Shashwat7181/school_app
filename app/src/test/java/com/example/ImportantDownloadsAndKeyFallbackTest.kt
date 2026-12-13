package com.example

import com.example.data.SupabaseConfig
import com.example.data.SupabaseException
import com.example.data.SupabaseKeyMissingException
import com.example.model.ImportantDownloadRecord
import com.example.model.UserRole
import com.example.utils.ImportantDownloadsEngine
import org.junit.Assert.*
import org.junit.Test
import java.nio.charset.StandardCharsets

class ImportantDownloadsAndKeyFallbackTest {

    @Test
    fun `only Principal and Designer can manage Important Downloads`() {
        assertTrue(ImportantDownloadsEngine.canManageDownloads(UserRole.PRINCIPAL))
        assertTrue(ImportantDownloadsEngine.canManageDownloads(UserRole.DESIGNER))
        assertFalse(ImportantDownloadsEngine.canManageDownloads(UserRole.TEACHER))
        assertFalse(ImportantDownloadsEngine.canManageDownloads(UserRole.STUDENT))
        assertFalse(ImportantDownloadsEngine.canManageDownloads(null))
    }

    @Test
    fun `upload validation accepts PDF DOC XLS and Image formats and rejects unsafe files`() {
        val pdfRes = ImportantDownloadsEngine.validateDownloadUpload(
            title = "Annual Syllabus 2026",
            category = "Syllabus",
            fileName = "Class 10 Syllabus (Final).pdf",
            mimeType = "application/pdf",
            sizeBytes = 512_000L,
        )
        assertTrue(pdfRes.isValid)
        assertEquals("PDF", pdfRes.formatLabel)
        assertEquals("Class_10_Syllabus_Final_.pdf", pdfRes.normalizedFileName)

        val docxRes = ImportantDownloadsEngine.validateDownloadUpload(
            title = "Holiday Notice",
            category = "Circulars",
            fileName = "winter_notice.docx",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            sizeBytes = 128_000L,
        )
        assertTrue(docxRes.isValid)
        assertEquals("DOC", docxRes.formatLabel)

        val xlsxRes = ImportantDownloadsEngine.validateDownloadUpload(
            title = "Bus Route Sheet",
            category = "Forms",
            fileName = "bus_stops.xlsx",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            sizeBytes = 64_000L,
        )
        assertTrue(xlsxRes.isValid)
        assertEquals("XLS", xlsxRes.formatLabel)

        val imgRes = ImportantDownloadsEngine.validateDownloadUpload(
            title = "Exam Timing Banner",
            category = "Date Sheet",
            fileName = "datesheet.png",
            mimeType = "image/png",
            sizeBytes = 250_000L,
        )
        assertTrue(imgRes.isValid)
        assertEquals("IMG", imgRes.formatLabel)

        val blockedApk = ImportantDownloadsEngine.validateDownloadUpload(
            title = "Installer File",
            category = "Circulars",
            fileName = "malware.apk",
            mimeType = "application/vnd.android.package-archive",
            sizeBytes = 100_000L,
        )
        assertFalse(blockedApk.isValid)

        val oversized = ImportantDownloadsEngine.validateDownloadUpload(
            title = "Huge Video",
            category = "Prospectus",
            fileName = "prospectus.pdf",
            mimeType = "application/pdf",
            sizeBytes = ImportantDownloadsEngine.MAX_UPLOAD_BYTES + 1024L,
        )
        assertFalse(oversized.isValid)
    }

    @Test
    fun `starter downloads and filtering work across categories and search queries`() {
        val starters = ImportantDownloadsEngine.STARTER_DOWNLOADS
        assertTrue(starters.size >= 5)

        val syllabusOnly = ImportantDownloadsEngine.filterDownloads(starters, "Syllabus", "")
        assertEquals(1, syllabusOnly.size)
        assertEquals("Syllabus", syllabusOnly.first().category)

        val prospectusSearch = ImportantDownloadsEngine.filterDownloads(starters, "All", "prospectus")
        assertTrue(prospectusSearch.any { it.category == "Prospectus" })
    }

    @Test
    fun `JSON roundtrip preserves ImportantDownloadRecord fields`() {
        val sample = ImportantDownloadRecord(
            id = "dl-test-1",
            title = "Half Yearly Date Sheet",
            category = "Date Sheet",
            description = "Morning shift schedule",
            fileName = "datesheet_hy.pdf",
            mimeType = "application/pdf",
            fileExtLabel = "PDF",
            fileSizeBytes = 4096L,
            targetClass = "Class 10",
            uploadedBy = "Web Designer",
            uploadedRole = "Designer",
            createdAt = "2026-12-13",
            isSynced = false,
        )
        val json = ImportantDownloadsEngine.serializeList(listOf(sample))
        val parsed = ImportantDownloadsEngine.parseList(json)
        assertEquals(1, parsed.size)
        assertEquals("Half Yearly Date Sheet", parsed.first().title)
        assertEquals("Date Sheet", parsed.first().category)
        assertEquals("Class 10", parsed.first().targetClass)
        assertFalse(parsed.first().isSynced)
    }

    @Test
    fun `starter PDF byte generator produces valid PDF 1_4 structure`() {
        val sample = ImportantDownloadsEngine.STARTER_DOWNLOADS.first()
        val bytes = ImportantDownloadsEngine.buildStarterPdfBytes(sample)
        val text = String(bytes, StandardCharsets.US_ASCII)
        assertTrue(text.startsWith("%PDF-1.4"))
        assertTrue(text.contains("%%EOF"))
        assertTrue(text.contains("SARASWATI SHISHU VIDYA MANDIR"))
    }

    @Test
    fun `SupabaseConfig validates key formats and classifies backend key issues cleanly`() {
        assertFalse(SupabaseConfig.validateKeyFormat(""))
        assertFalse(SupabaseConfig.validateKeyFormat("YOUR_SUPABASE_ANON_KEY"))
        assertFalse(SupabaseConfig.validateKeyFormat("\"YOUR_SUPABASE_ANON_KEY\""))
        assertFalse(SupabaseConfig.validateKeyFormat("short_key"))
        assertTrue(SupabaseConfig.validateKeyFormat("\"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.valid_payload_123456\""))

        assertTrue(SupabaseConfig.isBackendKeyIssue(SupabaseKeyMissingException()))
        assertTrue(SupabaseConfig.isBackendKeyIssue(SupabaseException("Invalid API key", 401)))
        assertTrue(SupabaseConfig.isBackendKeyIssue(SupabaseException("No API key found in request", 401)))
    }
}
