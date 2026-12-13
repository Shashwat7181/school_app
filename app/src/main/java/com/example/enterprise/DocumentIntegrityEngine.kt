/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.enterprise

import com.example.model.CertificateIssueRecord
import com.example.model.FeeTransaction
import com.example.model.MarksEntryRow
import com.example.model.SchoolConstants
import com.example.model.StudentRecord
import com.example.utils.AcademicLogic
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class IntegrityVerdict(val label: String) {
    VERIFIED_AUTHENTIC("Verified Authentic"),
    TAMPERED_MISMATCH("Tampered / Mismatch"),
    NOT_FOUND("Code Not Found"),
}

data class DocumentVerificationRecord(
    val verificationCode: String,
    val docType: String,
    val studentName: String,
    val rollNo: String,
    val className: String,
    val sessionYear: String,
    val issuedAtIso: String,
    val sha256Digest: String,
    val payloadSnapshotJson: String,
)

data class DocumentVerificationOutcome(
    val verdict: IntegrityVerdict,
    val verificationCode: String,
    val record: DocumentVerificationRecord? = null,
    val recomputedDigest: String = "",
    val detailMessage: String,
)

/**
 * SHA-256 Tamper-Proof Document Integrity Engine
 * Produces deterministic canonical JSON payloads, cryptographic SHA-256 digests,
 * QR verification bit matrices, and `#verify=<code>` route helpers.
 */
object DocumentIntegrityEngine {

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyUriForCode(code: String): String =
        "https://saraswati.edu.in/#verify=${code.trim().uppercase()}"

    fun extractVerifyCode(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        val hashMatch = Regex("#verify=([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(trimmed)
        if (hashMatch != null) return hashMatch.groupValues[1].uppercase()

        val queryMatch = Regex("[?&]verify=([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(trimmed)
        if (queryMatch != null) return queryMatch.groupValues[1].uppercase()

        val pathMatch = Regex("verify/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(trimmed)
        if (pathMatch != null) return pathMatch.groupValues[1].uppercase()

        return trimmed.uppercase()
    }

    fun sealReportCard(
        student: StudentRecord,
        marks: List<MarksEntryRow>,
        examTerm: String,
        sessionYear: String,
        issuedAtIso: String = nowIso(),
    ): DocumentVerificationRecord {
        val normalizedMarks = marks.sortedBy { it.subject }.map { m ->
            val sum = AcademicLogic.calculateMarksSummary(m.theoryMarks, m.practicalMarks, m.maxTheory, m.maxPractical)
            linkedMapOf(
                "subject" to m.subject,
                "theory" to m.theoryMarks,
                "practical" to m.practicalMarks,
                "total" to sum.total,
                "max" to sum.maxTotal,
                "grade" to sum.grade,
            )
        }
        val payloadMap = linkedMapOf<String, Any?>(
            "doc_type" to "Report Card",
            "school" to SchoolConstants.SCHOOL_NAME,
            "school_code" to SchoolConstants.SCHOOL_CODE,
            "session" to sessionYear,
            "exam_term" to examTerm,
            "student_id" to student.id,
            "admission_no" to student.admissionNo,
            "roll_no" to student.rollNo,
            "student_name" to student.name,
            "class_section" to "${student.className}-${student.section}",
            "issued_at" to issuedAtIso,
            "marks" to normalizedMarks,
        )
        val canonicalJson = CanonicalJson.canonicalize(payloadMap)
        val digest = sha256Hex(canonicalJson)
        val code = "SAR-RC-${digest.take(10).uppercase()}"
        return DocumentVerificationRecord(
            verificationCode = code,
            docType = "Report Card",
            studentName = student.name,
            rollNo = student.rollNo,
            className = "${student.className}-${student.section}",
            sessionYear = sessionYear,
            issuedAtIso = issuedAtIso,
            sha256Digest = digest,
            payloadSnapshotJson = canonicalJson,
        )
    }

    fun sealTransferCertificate(
        student: StudentRecord,
        sessionYear: String,
        tcSerial: String = "TC-${student.admissionNo}",
        issuedAtIso: String = nowIso(),
    ): DocumentVerificationRecord {
        val payloadMap = linkedMapOf<String, Any?>(
            "doc_type" to "Transfer Certificate",
            "tc_serial" to tcSerial,
            "school" to SchoolConstants.SCHOOL_NAME,
            "school_code" to SchoolConstants.SCHOOL_CODE,
            "session" to sessionYear,
            "student_id" to student.id,
            "admission_no" to student.admissionNo,
            "roll_no" to student.rollNo,
            "student_name" to student.name,
            "guardian_name" to student.guardianName,
            "class_section" to "${student.className}-${student.section}",
            "status" to student.status.ifBlank { "TC_Issued" },
            "issued_at" to issuedAtIso,
        )
        val canonicalJson = CanonicalJson.canonicalize(payloadMap)
        val digest = sha256Hex(canonicalJson)
        val code = "SAR-TC-${digest.take(10).uppercase()}"
        return DocumentVerificationRecord(
            verificationCode = code,
            docType = "Transfer Certificate",
            studentName = student.name,
            rollNo = student.rollNo,
            className = "${student.className}-${student.section}",
            sessionYear = sessionYear,
            issuedAtIso = issuedAtIso,
            sha256Digest = digest,
            payloadSnapshotJson = canonicalJson,
        )
    }

    fun sealFeeReceipt(
        tx: FeeTransaction,
        issuedAtIso: String = nowIso(),
    ): DocumentVerificationRecord {
        val payloadMap = linkedMapOf<String, Any?>(
            "doc_type" to "Fee Receipt",
            "receipt_no" to tx.receiptNo,
            "school" to SchoolConstants.SCHOOL_NAME,
            "school_code" to SchoolConstants.SCHOOL_CODE,
            "session" to tx.sessionYear,
            "student_id" to tx.studentId,
            "roll_no" to tx.rollNo,
            "student_name" to tx.studentName,
            "class_name" to tx.className,
            "fee_months" to tx.feeMonths,
            "amount_paid" to tx.amountPaid,
            "payment_mode" to tx.paymentMode,
            "payment_date" to tx.paymentDate,
            "issued_at" to issuedAtIso,
        )
        val canonicalJson = CanonicalJson.canonicalize(payloadMap)
        val digest = sha256Hex(canonicalJson)
        val code = "SAR-FEE-${digest.take(10).uppercase()}"
        return DocumentVerificationRecord(
            verificationCode = code,
            docType = "Fee Receipt",
            studentName = tx.studentName,
            rollNo = tx.rollNo,
            className = tx.className,
            sessionYear = tx.sessionYear,
            issuedAtIso = issuedAtIso,
            sha256Digest = digest,
            payloadSnapshotJson = canonicalJson,
        )
    }

    fun sealCertificate(cert: CertificateIssueRecord): DocumentVerificationRecord {
        val payloadMap = linkedMapOf<String, Any?>(
            "doc_type" to cert.certificateType,
            "serial_number" to cert.serialNumber,
            "school" to SchoolConstants.SCHOOL_NAME,
            "school_code" to SchoolConstants.SCHOOL_CODE,
            "session" to cert.sessionYear,
            "admission_no" to cert.admissionNo,
            "roll_no" to cert.rollNo,
            "student_name" to cert.studentName,
            "father_guardian" to cert.fatherOrGuardianName,
            "class_name" to cert.className,
            "purpose" to cert.purpose,
            "issued_date" to cert.issuedDate,
        )
        val canonicalJson = CanonicalJson.canonicalize(payloadMap)
        val digest = sha256Hex(canonicalJson)
        val code = "SAR-DOC-${digest.take(10).uppercase()}"
        return DocumentVerificationRecord(
            verificationCode = code,
            docType = cert.certificateType,
            studentName = cert.studentName,
            rollNo = cert.rollNo,
            className = cert.className,
            sessionYear = cert.sessionYear,
            issuedAtIso = cert.issuedDate,
            sha256Digest = digest,
            payloadSnapshotJson = canonicalJson,
        )
    }

    /**
     * Recomputes the SHA-256 digest directly from `payloadSnapshotJson` (normalized canonically)
     * and checks whether it matches the stored `sha256Digest`.
     */
    fun verifyRecord(record: DocumentVerificationRecord?): DocumentVerificationOutcome {
        if (record == null) {
            return DocumentVerificationOutcome(
                verdict = IntegrityVerdict.NOT_FOUND,
                verificationCode = "",
                detailMessage = "No digital verification record matched this code.",
            )
        }
        val canonicalRecomputed = CanonicalJson.canonicalizeRawJson(record.payloadSnapshotJson)
        val digestDirect = sha256Hex(record.payloadSnapshotJson)
        val digestCanonical = sha256Hex(canonicalRecomputed)
        val isMatch = record.sha256Digest.equals(digestDirect, ignoreCase = true) ||
            record.sha256Digest.equals(digestCanonical, ignoreCase = true)

        return if (isMatch) {
            DocumentVerificationOutcome(
                verdict = IntegrityVerdict.VERIFIED_AUTHENTIC,
                verificationCode = record.verificationCode,
                record = record,
                recomputedDigest = record.sha256Digest.lowercase(),
                detailMessage = "SHA-256 cryptographic signature matches sealed institutional payload.",
            )
        } else {
            DocumentVerificationOutcome(
                verdict = IntegrityVerdict.TAMPERED_MISMATCH,
                verificationCode = record.verificationCode,
                record = record,
                recomputedDigest = digestCanonical,
                detailMessage = "Payload digest mismatch! Document snapshot was altered after issuance.",
            )
        }
    }

    /**
     * Generates a deterministic 25x25 QR-style verification matrix with 3 finder patterns
     * and SHA-256 derived payload modules for crisp rendering in both Compose Canvas & PDF.
     */
    fun generateQrMatrix(content: String): Array<BooleanArray> {
        val size = 25
        val grid = Array(size) { BooleanArray(size) }

        fun stampFinder(top: Int, left: Int) {
            for (r in 0 until 7) {
                for (c in 0 until 7) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val inner = r in 2..4 && c in 2..4
                    grid[top + r][left + c] = border || inner
                }
            }
        }
        stampFinder(0, 0)
        stampFinder(0, size - 7)
        stampFinder(size - 7, 0)

        // Small alignment pattern near bottom-right
        for (r in 16..20) {
            for (c in 16..20) {
                val border = r == 16 || r == 20 || c == 16 || c == 20
                grid[r][c] = border || (r == 18 && c == 18)
            }
        }

        // Timing bands
        for (i in 8 until size - 8) {
            grid[6][i] = i % 2 == 0
            grid[i][6] = i % 2 == 0
        }

        val hashBytes = MessageDigest.getInstance("SHA-256").digest(content.toByteArray(Charsets.UTF_8))
        val hashBytes2 = MessageDigest.getInstance("SHA-256").digest((content + "|v2").toByteArray(Charsets.UTF_8))
        val combined = hashBytes + hashBytes2
        var bitIdx = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= size - 8
                val inBottomLeft = r >= size - 8 && c < 8
                val inAlign = r in 16..20 && c in 16..20
                val inTiming = r == 6 || c == 6
                if (!inTopLeft && !inTopRight && !inBottomLeft && !inAlign && !inTiming) {
                    val b = combined[(bitIdx / 8) % combined.size].toInt() and 0xFF
                    grid[r][c] = ((b shr (bitIdx % 8)) and 1) == 1
                    bitIdx++
                }
            }
        }
        return grid
    }

    fun serializeList(list: List<DocumentVerificationRecord>): String {
        val arr = list.map { r ->
            linkedMapOf<String, Any?>(
                "verification_code" to r.verificationCode,
                "doc_type" to r.docType,
                "student_name" to r.studentName,
                "roll_no" to r.rollNo,
                "class_name" to r.className,
                "session_year" to r.sessionYear,
                "issued_at" to r.issuedAtIso,
                "sha256_digest" to r.sha256Digest,
                "payload_snapshot" to r.payloadSnapshotJson,
            )
        }
        return CanonicalJson.canonicalize(arr)
    }

    fun parseList(rawJson: String): List<DocumentVerificationRecord> {
        return CanonicalJson.parseArrayOfObjects(rawJson).mapNotNull { m ->
            val code = m["verification_code"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            DocumentVerificationRecord(
                verificationCode = code,
                docType = m["doc_type"]?.toString().orEmpty(),
                studentName = m["student_name"]?.toString().orEmpty(),
                rollNo = m["roll_no"]?.toString().orEmpty(),
                className = m["class_name"]?.toString().orEmpty(),
                sessionYear = m["session_year"]?.toString().orEmpty(),
                issuedAtIso = m["issued_at"]?.toString().orEmpty(),
                sha256Digest = m["sha256_digest"]?.toString().orEmpty(),
                payloadSnapshotJson = m["payload_snapshot"]?.toString().orEmpty(),
            )
        }
    }

    private fun nowIso(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
}
