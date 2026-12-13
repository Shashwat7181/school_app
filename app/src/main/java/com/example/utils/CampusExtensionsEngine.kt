/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.utils

import com.example.model.*
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.Locale

@JsonClass(generateAdapter = true)
data class TopperAlumniDto(
    val id: String = "",
    @Json(name = "student_name") val studentName: String = "",
    val category: String = "Board Topper",
    @Json(name = "class_or_batch") val classOrBatch: String = "",
    @Json(name = "score_or_achievement") val scoreOrAchievement: String = "",
    val quote: String = "",
    val house: String = "Nalanda",
    @Json(name = "is_featured") val isFeatured: Boolean = true,
    @Json(name = "created_at") val createdAt: String = "",
)

@JsonClass(generateAdapter = true)
data class PtmSlotDto(
    val id: String = "",
    @Json(name = "ptm_date") val ptmDate: String = "",
    @Json(name = "time_slot") val timeSlot: String = "",
    @Json(name = "class_name") val className: String = "",
    @Json(name = "teacher_name") val teacherName: String = "",
    @Json(name = "teacher_email") val teacherEmail: String = "",
    @Json(name = "student_name") val studentName: String? = null,
    @Json(name = "parent_name") val parentName: String? = null,
    @Json(name = "student_email") val studentEmail: String? = null,
    @Json(name = "token_code") val tokenCode: String? = null,
    @Json(name = "parent_topic") val parentTopic: String = "",
    @Json(name = "teacher_notes") val teacherNotes: String = "",
    val status: String = "Available",
    @Json(name = "created_at") val createdAt: String = "",
)

@JsonClass(generateAdapter = true)
data class LibraryBookDto(
    val id: String = "",
    @Json(name = "accession_no") val accessionNo: String = "",
    val title: String = "",
    val author: String = "",
    val category: String = "Science",
    @Json(name = "shelf_code") val shelfCode: String = "",
    @Json(name = "total_copies") val totalCopies: Int = 1,
    @Json(name = "available_copies") val availableCopies: Int = 1,
)

@JsonClass(generateAdapter = true)
data class LibraryLoanDto(
    val id: String = "",
    @Json(name = "book_id") val bookId: String = "",
    @Json(name = "book_title") val bookTitle: String = "",
    @Json(name = "accession_no") val accessionNo: String = "",
    @Json(name = "student_id") val studentId: String = "",
    @Json(name = "student_name") val studentName: String = "",
    @Json(name = "class_name") val className: String = "",
    @Json(name = "roll_no") val rollNo: String = "",
    @Json(name = "issued_date") val issuedDate: String = "",
    @Json(name = "due_date") val dueDate: String = "",
    @Json(name = "returned_date") val returnedDate: String? = null,
    val status: String = "Issued",
    val remarks: String = "",
)

@JsonClass(generateAdapter = true)
data class CertificateIssueDto(
    val id: String = "",
    @Json(name = "serial_number") val serialNumber: String = "",
    @Json(name = "certificate_type") val certificateType: String = "",
    @Json(name = "student_id") val studentId: String = "",
    @Json(name = "student_name") val studentName: String = "",
    @Json(name = "admission_no") val admissionNo: String = "",
    @Json(name = "roll_no") val rollNo: String = "",
    @Json(name = "class_name") val className: String = "",
    @Json(name = "father_or_guardian_name") val fatherOrGuardianName: String = "",
    @Json(name = "session_year") val sessionYear: String = "Session 2026-27",
    val purpose: String = "",
    val status: String = "Issued",
    @Json(name = "issued_by") val issuedBy: String = "",
    @Json(name = "issued_date") val issuedDate: String = "",
)

object CampusExtensionsEngine {
    private val moshi: Moshi = Moshi.Builder().build()
    private val topperListAdapter = moshi.adapter<List<TopperAlumniDto>>(
        Types.newParameterizedType(List::class.java, TopperAlumniDto::class.java)
    )
    private val ptmListAdapter = moshi.adapter<List<PtmSlotDto>>(
        Types.newParameterizedType(List::class.java, PtmSlotDto::class.java)
    )
    private val bookListAdapter = moshi.adapter<List<LibraryBookDto>>(
        Types.newParameterizedType(List::class.java, LibraryBookDto::class.java)
    )
    private val loanListAdapter = moshi.adapter<List<LibraryLoanDto>>(
        Types.newParameterizedType(List::class.java, LibraryLoanDto::class.java)
    )
    private val certListAdapter = moshi.adapter<List<CertificateIssueDto>>(
        Types.newParameterizedType(List::class.java, CertificateIssueDto::class.java)
    )

    val TOPPER_CATEGORIES = listOf("All", "Board Topper", "Notable Alumni")
    val BOOK_CATEGORIES = listOf("All", "Science", "Mathematics", "Literature", "Competitive", "Hindi & Sanskrit")
    val CERTIFICATE_TYPES = listOf(
        "Bonafide Certificate",
        "Character Certificate",
        "Scholarship Recommendation",
        "Fee Clearance Certificate",
        "Merit Appreciation",
    )

    val DEFAULT_TOPPERS_ALUMNI = listOf(
        TopperAlumniRecord(
            id = "top-1",
            studentName = "Ananya Tiwari",
            category = "Board Topper",
            classOrBatch = "Class 12 · CBSE Science (2025-26)",
            scoreOrAchievement = "98.4% · Campus Topper",
            quote = "Daily Saraswati Vandana, NCERT revision, and teacher mock tests helped me stay calm in Boards.",
            house = "Nalanda",
            createdAt = "2026-05-14",
        ),
        TopperAlumniRecord(
            id = "top-2",
            studentName = "Rohan Verma",
            category = "Board Topper",
            classOrBatch = "Class 10 · CBSE High School (2025-26)",
            scoreOrAchievement = "97.6% · 100/100 in Maths",
            quote = "Weekly practical labs and evening doubt clinics built my strong foundation.",
            house = "Takshashila",
            createdAt = "2026-05-14",
        ),
        TopperAlumniRecord(
            id = "top-3",
            studentName = "Shubham Pandey",
            category = "Notable Alumni",
            classOrBatch = "Batch 2020 · B.Tech CSE",
            scoreOrAchievement = "Software Engineer · NIT Allahabad",
            quote = "SSVM Musafirkhana taught me discipline, sanskar, and curiosity that guide me even today.",
            house = "Vikramshila",
            createdAt = "2026-03-10",
        ),
        TopperAlumniRecord(
            id = "top-4",
            studentName = "Dr. Priya Shukla",
            category = "Notable Alumni",
            classOrBatch = "Batch 2018 · MBBS, KGMU Lucknow",
            scoreOrAchievement = "Resident Medical Officer",
            quote = "Grateful to our Biology and Chemistry faculty for igniting my passion for medical science.",
            house = "Ujjaini",
            createdAt = "2026-03-10",
        ),
    )

    val DEFAULT_PTM_SLOTS = listOf(
        PtmSlotRecord(
            id = "ptm-1",
            ptmDate = "2026-12-20",
            timeSlot = "09:00 AM – 09:20 AM",
            className = "Class 10",
            teacherName = "Acharya Rajeev Sharma",
            teacherEmail = "rajeev.sharma@saraswatividyamandir.edu.in",
            status = "Available",
            createdAt = "2026-12-10",
        ),
        PtmSlotRecord(
            id = "ptm-2",
            ptmDate = "2026-12-20",
            timeSlot = "09:25 AM – 09:45 AM",
            className = "Class 10",
            teacherName = "Acharya Rajeev Sharma",
            teacherEmail = "rajeev.sharma@saraswatividyamandir.edu.in",
            studentName = "Aarav Sharma",
            parentName = "Rajesh Sharma",
            studentEmail = "demo@sarswati.com",
            tokenCode = "PTM-101",
            parentTopic = "Pre-board Maths & Science revision plan",
            status = "Booked",
            createdAt = "2026-12-10",
        ),
        PtmSlotRecord(
            id = "ptm-3",
            ptmDate = "2026-12-20",
            timeSlot = "10:00 AM – 10:20 AM",
            className = "Class 8",
            teacherName = "Smt. Meenakshi Dubey",
            teacherEmail = "meenakshi@saraswatividyamandir.edu.in",
            status = "Available",
            createdAt = "2026-12-10",
        ),
        PtmSlotRecord(
            id = "ptm-4",
            ptmDate = "2026-12-20",
            timeSlot = "10:30 AM – 10:50 AM",
            className = "Class 12",
            teacherName = "Acharya Arvind Mishra",
            teacherEmail = "arvind@saraswatividyamandir.edu.in",
            status = "Available",
            createdAt = "2026-12-10",
        ),
    )

    val DEFAULT_LIBRARY_BOOKS = listOf(
        LibraryBookRecord("lib-1", "LIB-1001", "NCERT Physics Part I & II", "NCERT Editorial", "Science", "Rack A-1", 12, 10),
        LibraryBookRecord("lib-2", "LIB-1002", "Mathematics Exemplar Problems", "NCERT / R.D. Sharma", "Mathematics", "Rack B-3", 10, 8),
        LibraryBookRecord("lib-3", "LIB-1003", "Godan & Hindi Sahitya Sangrah", "Munshi Premchand", "Hindi & Sanskrit", "Rack C-2", 8, 7),
        LibraryBookRecord("lib-4", "LIB-1004", "Olympiad Reasoning & Mental Ability", "MTG Academic", "Competitive", "Rack D-1", 6, 5),
        LibraryBookRecord("lib-5", "LIB-1005", "Wings of Fire (School Edition)", "Dr. A.P.J. Abdul Kalam", "Literature", "Rack C-5", 10, 9),
    )

    val DEFAULT_LIBRARY_LOANS = listOf(
        LibraryLoanRecord(
            id = "loan-1",
            bookId = "lib-1",
            bookTitle = "NCERT Physics Part I & II",
            accessionNo = "LIB-1001",
            studentId = "stu-demo-1",
            studentName = "Aarav Sharma",
            className = "Class 10",
            rollNo = "1",
            issuedDate = "2026-12-01",
            dueDate = "2026-12-15",
            status = "Issued",
            remarks = "Board practical reference",
        ),
    )

    val DEFAULT_CERTIFICATES = listOf(
        CertificateIssueRecord(
            id = "cert-1",
            serialNumber = "SSVM-CERT-2026-0101",
            certificateType = "Bonafide Certificate",
            studentId = "stu-demo-1",
            studentName = "Aarav Sharma",
            admissionNo = "SSVM-2026-101",
            rollNo = "1",
            className = "Class 10",
            fatherOrGuardianName = "Rajesh Sharma",
            sessionYear = "Session 2026-27",
            purpose = "Passport & National Scholarship Portal Verification",
            status = "Issued",
            issuedBy = "Principal · SSVM Musafirkhana",
            issuedDate = "2026-12-05",
        ),
    )

    // --- Validation & Filtering ---
    fun filterToppers(records: List<TopperAlumniRecord>, category: String): List<TopperAlumniRecord> =
        if (category == "All") records else records.filter { it.category.equals(category, ignoreCase = true) }

    fun validateTopperInput(name: String, classOrBatch: String, scoreOrAchievement: String): String? = when {
        name.trim().length < 2 -> "Enter student or alumni full name."
        classOrBatch.trim().length < 2 -> "Enter class or pass-out batch."
        scoreOrAchievement.trim().length < 2 -> "Enter board score or achievement."
        else -> null
    }

    // --- PTM Booking Logic ---
    fun bookPtmSlot(
        slots: List<PtmSlotRecord>,
        slotId: String,
        studentName: String,
        parentName: String,
        studentEmail: String,
        topic: String,
    ): Result<List<PtmSlotRecord>> {
        val target = slots.firstOrNull { it.id == slotId }
            ?: return Result.failure(IllegalArgumentException("PTM slot not found."))
        if (target.status != "Available") {
            return Result.failure(IllegalStateException("This slot is already ${target.status}."))
        }
        val cleanStudent = studentName.trim()
        val cleanParent = parentName.trim()
        if (cleanStudent.isBlank() || cleanParent.isBlank()) {
            return Result.failure(IllegalArgumentException("Student and Parent name are required."))
        }
        val alreadyBookedSameDate = slots.any {
            it.ptmDate == target.ptmDate &&
                it.status == "Booked" &&
                it.studentEmail.equals(studentEmail, ignoreCase = true) &&
                it.className.equals(target.className, ignoreCase = true)
        }
        if (alreadyBookedSameDate) {
            return Result.failure(IllegalStateException("You already have an active PTM slot for ${target.className} on ${target.ptmDate}."))
        }
        val bookedNum = 101 + slots.count { !it.tokenCode.isNullOrBlank() }
        val token = "PTM-$bookedNum"
        val updated = slots.map {
            if (it.id == slotId) {
                it.copy(
                    studentName = cleanStudent,
                    parentName = cleanParent,
                    studentEmail = studentEmail.trim(),
                    tokenCode = token,
                    parentTopic = topic.trim(),
                    status = "Booked",
                )
            } else it
        }
        return Result.success(updated)
    }

    fun cancelPtmSlot(slots: List<PtmSlotRecord>, slotId: String): List<PtmSlotRecord> =
        slots.map {
            if (it.id == slotId) {
                it.copy(
                    studentName = null,
                    parentName = null,
                    studentEmail = null,
                    tokenCode = null,
                    parentTopic = "",
                    teacherNotes = "",
                    status = "Available",
                )
            } else it
        }

    fun completePtmSlot(slots: List<PtmSlotRecord>, slotId: String, teacherNotes: String): List<PtmSlotRecord> =
        slots.map {
            if (it.id == slotId) {
                it.copy(
                    teacherNotes = teacherNotes.trim(),
                    status = "Completed",
                )
            } else it
        }

    // --- Smart Library Issue & Return Logic ---
    fun computeDefaultDueDate(issuedDate: String, loanDays: Long = 14L): String =
        runCatching { LocalDate.parse(issuedDate.take(10)).plusDays(loanDays).toString() }
            .getOrDefault(issuedDate)

    fun isLoanOverdue(loan: LibraryLoanRecord, todayDate: String): Boolean {
        if (loan.status != "Issued") return false
        val due = runCatching { LocalDate.parse(loan.dueDate.take(10)) }.getOrNull() ?: return false
        val today = runCatching { LocalDate.parse(todayDate.take(10)) }.getOrNull() ?: return false
        return today.isAfter(due)
    }

    fun issueBook(
        books: List<LibraryBookRecord>,
        loans: List<LibraryLoanRecord>,
        bookId: String,
        student: StudentRecord,
        issuedDate: String,
        remarks: String = "",
    ): Result<Pair<List<LibraryBookRecord>, List<LibraryLoanRecord>>> {
        val book = books.firstOrNull { it.id == bookId }
            ?: return Result.failure(IllegalArgumentException("Selected book does not exist."))
        if (book.availableCopies <= 0) {
            return Result.failure(IllegalStateException("No available copies for '${book.title}'."))
        }
        val hasDuplicate = loans.any {
            it.status == "Issued" && it.bookId == bookId && it.studentId == student.id
        }
        if (hasDuplicate) {
            return Result.failure(IllegalStateException("${student.name} already holds an active issue of '${book.title}'."))
        }
        val newLoan = LibraryLoanRecord(
            id = "loan-${System.currentTimeMillis()}-${(10..99).random()}",
            bookId = book.id,
            bookTitle = book.title,
            accessionNo = book.accessionNo,
            studentId = student.id,
            studentName = student.name,
            className = student.className,
            rollNo = student.rollNo,
            issuedDate = issuedDate,
            dueDate = computeDefaultDueDate(issuedDate),
            status = "Issued",
            remarks = remarks.trim(),
        )
        val updatedBooks = books.map {
            if (it.id == book.id) it.copy(availableCopies = (it.availableCopies - 1).coerceAtLeast(0)) else it
        }
        val updatedLoans = listOf(newLoan) + loans
        return Result.success(updatedBooks to updatedLoans)
    }

    fun returnBook(
        books: List<LibraryBookRecord>,
        loans: List<LibraryLoanRecord>,
        loanId: String,
        returnedDate: String,
    ): Result<Pair<List<LibraryBookRecord>, List<LibraryLoanRecord>>> {
        val loan = loans.firstOrNull { it.id == loanId }
            ?: return Result.failure(IllegalArgumentException("Loan record not found."))
        if (loan.status == "Returned") {
            return Result.failure(IllegalStateException("This book has already been returned."))
        }
        val updatedLoans = loans.map {
            if (it.id == loanId) it.copy(status = "Returned", returnedDate = returnedDate) else it
        }
        val updatedBooks = books.map { b ->
            if (b.id == loan.bookId) {
                b.copy(availableCopies = (b.availableCopies + 1).coerceAtMost(b.totalCopies))
            } else b
        }
        return Result.success(updatedBooks to updatedLoans)
    }

    // --- Certificates & Bonafide PDF Engine ---
    fun generateCertificateSerial(existingCount: Int, year: Int = 2026): String =
        String.format(Locale.US, "SSVM-CERT-%d-%04d", year, existingCount + 101)

    fun buildCertificatePdfBytes(
        record: CertificateIssueRecord,
        verification: com.example.enterprise.DocumentVerificationRecord? = null,
    ): ByteArray {
        fun esc(text: String): String = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replace(Regex("[^\\x20-\\x7E]"), " ")

        val verLines = if (verification != null) {
            listOf(
                "",
                "SHA-256 TAMPER-PROOF VERIFICATION SEAL:",
                "  * Verify Code  : ${verification.verificationCode}",
                "  * SHA-256 Hash : ${verification.sha256Digest.take(44)}...",
                "  * Public Route : #verify=${verification.verificationCode}",
            )
        } else emptyList()

        val lines = listOf(
            SchoolConstants.SCHOOL_NAME.uppercase(Locale.US),
            "${SchoolConstants.CITY} | ${SchoolConstants.AFFILIATION} | Code ${SchoolConstants.SCHOOL_CODE}",
            "==========================================================================",
            "OFFICIAL ${record.certificateType.uppercase(Locale.US)}",
            "Serial No: ${record.serialNumber}        Issued Date: ${record.issuedDate}",
            "--------------------------------------------------------------------------",
            "",
            "TO WHOMSOEVER IT MAY CONCERN",
            "",
            "This is to certify that ${record.studentName}, Son/Daughter/Ward of",
            "${record.fatherOrGuardianName.ifBlank { "Parent / Guardian" }}, is a bonafide regular student of",
            "${SchoolConstants.SCHOOL_NAME}, ${SchoolConstants.CITY}.",
            "",
            "Student Particulars:",
            "  * Admission Number : ${record.admissionNo}",
            "  * Class & Roll No  : ${record.className} (Roll No. ${record.rollNo})",
            "  * Academic Session : ${record.sessionYear}",
            "  * Purpose          : ${record.purpose.ifBlank { "Academic / Scholarship / General Verification" }}",
            "",
            "During their tenure on campus, their conduct and academic discipline have",
            "been found satisfactory according to institutional records.",
            "",
            "--------------------------------------------------------------------------",
            "Issued By: ${record.issuedBy.ifBlank { "Principal Office" }}",
            "Verification Contact: ${SchoolConstants.PHONE} | ${SchoolConstants.EMAIL}",
            "Digital Portal System: ${SchoolConstants.PORTAL_TAGLINE}",
        ) + verLines

        val streamBody = buildString {
            append("BT\n/F1 11 Tf\n46 775 Td\n")
            lines.forEachIndexed { idx, line ->
                when (idx) {
                    0 -> append("/F2 14 Tf\n(${esc(line)}) Tj\n")
                    3 -> append("0 -22 Td\n/F2 13 Tf\n(${esc(line)}) Tj\n/F1 11 Tf\n")
                    else -> append("0 -18 Td\n(${esc(line)}) Tj\n")
                }
            }
            append("ET\n")
        }

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamBody.toByteArray(StandardCharsets.US_ASCII).size} >>\nstream\n${streamBody}endstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
            "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n",
        )

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        objects.forEach { obj ->
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefPos = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        for (i in 1..objects.size) {
            sb.append(String.format(Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        return sb.toString().toByteArray(StandardCharsets.US_ASCII)
    }

    // --- Moshi Serialization Helpers ---
    fun serializeToppers(list: List<TopperAlumniRecord>): String = topperListAdapter.toJson(
        list.map {
            TopperAlumniDto(
                id = it.id,
                studentName = it.studentName,
                category = it.category,
                classOrBatch = it.classOrBatch,
                scoreOrAchievement = it.scoreOrAchievement,
                quote = it.quote,
                house = it.house,
                isFeatured = it.isFeatured,
                createdAt = it.createdAt,
            )
        }
    )

    fun parseToppers(raw: String): List<TopperAlumniRecord> =
        if (raw.isBlank()) emptyList()
        else runCatching { topperListAdapter.fromJson(raw) }.getOrNull().orEmpty().mapIndexedNotNull { i, d ->
            if (d.studentName.isBlank()) null
            else TopperAlumniRecord(
                id = d.id.ifBlank { "top-$i" },
                studentName = d.studentName,
                category = d.category.ifBlank { "Board Topper" },
                classOrBatch = d.classOrBatch,
                scoreOrAchievement = d.scoreOrAchievement,
                quote = d.quote,
                house = d.house.ifBlank { "Nalanda" },
                isFeatured = d.isFeatured,
                createdAt = d.createdAt,
            )
        }

    fun serializePtmSlots(list: List<PtmSlotRecord>): String = ptmListAdapter.toJson(
        list.map {
            PtmSlotDto(
                id = it.id,
                ptmDate = it.ptmDate,
                timeSlot = it.timeSlot,
                className = it.className,
                teacherName = it.teacherName,
                teacherEmail = it.teacherEmail,
                studentName = it.studentName,
                parentName = it.parentName,
                studentEmail = it.studentEmail,
                tokenCode = it.tokenCode,
                parentTopic = it.parentTopic,
                teacherNotes = it.teacherNotes,
                status = it.status,
                createdAt = it.createdAt,
            )
        }
    )

    fun parsePtmSlots(raw: String): List<PtmSlotRecord> =
        if (raw.isBlank()) emptyList()
        else runCatching { ptmListAdapter.fromJson(raw) }.getOrNull().orEmpty().mapIndexedNotNull { i, d ->
            if (d.timeSlot.isBlank()) null
            else PtmSlotRecord(
                id = d.id.ifBlank { "ptm-$i" },
                ptmDate = d.ptmDate,
                timeSlot = d.timeSlot,
                className = d.className,
                teacherName = d.teacherName,
                teacherEmail = d.teacherEmail,
                studentName = d.studentName?.takeIf { it.isNotBlank() && it != "null" },
                parentName = d.parentName?.takeIf { it.isNotBlank() && it != "null" },
                studentEmail = d.studentEmail?.takeIf { it.isNotBlank() && it != "null" },
                tokenCode = d.tokenCode?.takeIf { it.isNotBlank() && it != "null" },
                parentTopic = d.parentTopic,
                teacherNotes = d.teacherNotes,
                status = d.status.ifBlank { "Available" },
                createdAt = d.createdAt,
            )
        }

    fun serializeBooks(list: List<LibraryBookRecord>): String = bookListAdapter.toJson(
        list.map {
            LibraryBookDto(
                id = it.id,
                accessionNo = it.accessionNo,
                title = it.title,
                author = it.author,
                category = it.category,
                shelfCode = it.shelfCode,
                totalCopies = it.totalCopies,
                availableCopies = it.availableCopies,
            )
        }
    )

    fun parseBooks(raw: String): List<LibraryBookRecord> =
        if (raw.isBlank()) emptyList()
        else runCatching { bookListAdapter.fromJson(raw) }.getOrNull().orEmpty().mapIndexedNotNull { i, d ->
            if (d.title.isBlank()) null
            else LibraryBookRecord(
                id = d.id.ifBlank { "lib-$i" },
                accessionNo = d.accessionNo,
                title = d.title,
                author = d.author,
                category = d.category.ifBlank { "Science" },
                shelfCode = d.shelfCode,
                totalCopies = d.totalCopies.coerceAtLeast(1),
                availableCopies = d.availableCopies.coerceIn(0, d.totalCopies.coerceAtLeast(1)),
            )
        }

    fun serializeLoans(list: List<LibraryLoanRecord>): String = loanListAdapter.toJson(
        list.map {
            LibraryLoanDto(
                id = it.id,
                bookId = it.bookId,
                bookTitle = it.bookTitle,
                accessionNo = it.accessionNo,
                studentId = it.studentId,
                studentName = it.studentName,
                className = it.className,
                rollNo = it.rollNo,
                issuedDate = it.issuedDate,
                dueDate = it.dueDate,
                returnedDate = it.returnedDate,
                status = it.status,
                remarks = it.remarks,
            )
        }
    )

    fun parseLoans(raw: String): List<LibraryLoanRecord> =
        if (raw.isBlank()) emptyList()
        else runCatching { loanListAdapter.fromJson(raw) }.getOrNull().orEmpty().mapIndexedNotNull { i, d ->
            if (d.bookTitle.isBlank()) null
            else LibraryLoanRecord(
                id = d.id.ifBlank { "loan-$i" },
                bookId = d.bookId,
                bookTitle = d.bookTitle,
                accessionNo = d.accessionNo,
                studentId = d.studentId,
                studentName = d.studentName,
                className = d.className,
                rollNo = d.rollNo,
                issuedDate = d.issuedDate,
                dueDate = d.dueDate,
                returnedDate = d.returnedDate?.takeIf { it.isNotBlank() && it != "null" },
                status = d.status.ifBlank { "Issued" },
                remarks = d.remarks,
            )
        }

    fun serializeCertificates(list: List<CertificateIssueRecord>): String = certListAdapter.toJson(
        list.map {
            CertificateIssueDto(
                id = it.id,
                serialNumber = it.serialNumber,
                certificateType = it.certificateType,
                studentId = it.studentId,
                studentName = it.studentName,
                admissionNo = it.admissionNo,
                rollNo = it.rollNo,
                className = it.className,
                fatherOrGuardianName = it.fatherOrGuardianName,
                sessionYear = it.sessionYear,
                purpose = it.purpose,
                status = it.status,
                issuedBy = it.issuedBy,
                issuedDate = it.issuedDate,
            )
        }
    )

    fun parseCertificates(raw: String): List<CertificateIssueRecord> =
        if (raw.isBlank()) emptyList()
        else runCatching { certListAdapter.fromJson(raw) }.getOrNull().orEmpty().mapIndexedNotNull { i, d ->
            if (d.studentName.isBlank()) null
            else CertificateIssueRecord(
                id = d.id.ifBlank { "cert-$i" },
                serialNumber = d.serialNumber,
                certificateType = d.certificateType,
                studentId = d.studentId,
                studentName = d.studentName,
                admissionNo = d.admissionNo,
                rollNo = d.rollNo,
                className = d.className,
                fatherOrGuardianName = d.fatherOrGuardianName,
                sessionYear = d.sessionYear,
                purpose = d.purpose,
                status = d.status.ifBlank { "Issued" },
                issuedBy = d.issuedBy,
                issuedDate = d.issuedDate,
            )
        }
}
