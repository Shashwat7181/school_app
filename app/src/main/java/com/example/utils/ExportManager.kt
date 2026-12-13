package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.*
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object ExportManager {

    fun buildStudentsCsv(students: List<StudentRecord>): String {
        val rows = mutableListOf(
            listOf("Admission No", "Roll No", "Student Name", "Class", "Section", "Guardian", "Mobile", "Fee Status", "Pending Due", "House", "Session")
        )
        students.forEach { s ->
            rows.add(
                listOf(
                    s.admissionNo, s.rollNo, s.name, s.className, s.section,
                    s.guardianName, s.mobile, s.feeStatus, s.feePendingAmount.toString(),
                    s.house, s.academicSession
                )
            )
        }
        return toCsv(rows)
    }

    fun buildAttendanceCsv(attendance: List<AttendanceRecord>, students: List<StudentRecord>): String {
        val byId = students.associateBy { it.id }
        val rows = mutableListOf(listOf("Date", "Class", "Section", "Roll No", "Student Name", "Status"))
        attendance.forEach { a ->
            val stu = byId[a.studentId]
            rows.add(listOf(a.attendanceDate, a.className, a.section, stu?.rollNo ?: "-", stu?.name ?: a.studentId, a.status))
        }
        return toCsv(rows)
    }

    fun buildMarksCsv(marks: List<MarksEntryRow>): String {
        val rows = mutableListOf(
            listOf("Term", "Roll No", "Student Name", "Class", "Section", "Subject", "Theory", "Practical", "Total", "Max", "Percentage", "Grade", "Remarks")
        )
        marks.forEach { m ->
            val sum = AcademicLogic.calculateMarksSummary(m.theoryMarks, m.practicalMarks, m.maxTheory, m.maxPractical)
            rows.add(
                listOf(
                    m.examTerm, m.rollNo, m.studentName, m.className, m.section,
                    m.subject, m.theoryMarks.toString(), m.practicalMarks.toString(),
                    sum.total.toString(), sum.maxTotal.toString(), "${sum.percentage}%", sum.grade, m.remarks
                )
            )
        }
        return toCsv(rows)
    }

    fun buildFeesCsv(transactions: List<FeeTransaction>, feeRecords: List<FeeRecord>): String {
        val rows = mutableListOf(listOf("Receipt No", "Date", "Roll No", "Student Name", "Class", "Months", "Amount Paid", "Mode"))
        if (transactions.isNotEmpty()) {
            transactions.forEach { t ->
                rows.add(listOf(t.receiptNo, t.paymentDate, t.rollNo, t.studentName, t.className, t.feeMonths, t.amountPaid.toString(), t.paymentMode))
            }
        } else {
            feeRecords.forEach { f ->
                rows.add(listOf(f.receiptNo, f.paymentDate, f.studentRollNo, f.studentName, f.className, f.feeMonth, f.paidAmount.toString(), f.paymentMode))
            }
        }
        return toCsv(rows)
    }

    fun writeReportCardPdf(
        output: OutputStream,
        student: StudentRecord,
        marks: List<MarksEntryRow>,
        examTerm: String,
        session: String,
        verification: com.example.enterprise.DocumentVerificationRecord? = null,
    ) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val headerPaint = Paint().apply { color = Color.rgb(55, 48, 163) }
        c.drawRect(0f, 0f, 595f, 104f, headerPaint)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(253, 230, 138)
            textSize = 11f
            isAntiAlias = true
        }
        c.drawText(SchoolConstants.SCHOOL_NAME.uppercase(), 32f, 38f, titlePaint)
        c.drawText("${SchoolConstants.AFFILIATION} · ${SchoolConstants.CITY}", 32f, 58f, subPaint)
        c.drawText("OFFICIAL ACADEMIC REPORT CARD · $session ($examTerm)", 32f, 80f, subPaint)

        val bodyPaint = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 12f; isAntiAlias = true }
        val boldPaint = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 12f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }

        var y = 136f
        c.drawText("Student: ${student.name}", 32f, y, boldPaint)
        c.drawText("Roll No: ${student.rollNo}", 360f, y, boldPaint)
        y += 22f
        c.drawText("Class: ${student.className}-${student.section}", 32f, y, bodyPaint)
        c.drawText("Admission No: ${student.admissionNo}", 360f, y, bodyPaint)
        y += 22f
        c.drawText("Guardian: ${student.guardianName}", 32f, y, bodyPaint)
        c.drawText("Attendance: ${student.attendancePct}%", 360f, y, bodyPaint)

        y += 28f
        c.drawRect(32f, y, 563f, y + 26f, headerPaint)
        val thPaint = Paint().apply { color = Color.WHITE; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        c.drawText("Subject", 42f, y + 17f, thPaint)
        c.drawText("Theory", 240f, y + 17f, thPaint)
        c.drawText("Practical", 320f, y + 17f, thPaint)
        c.drawText("Total", 410f, y + 17f, thPaint)
        c.drawText("Grade", 495f, y + 17f, thPaint)
        y += 26f

        var grandObtained = 0.0
        var grandMax = 0.0
        marks.forEach { row ->
            val sum = AcademicLogic.calculateMarksSummary(row.theoryMarks, row.practicalMarks, row.maxTheory, row.maxPractical)
            grandObtained += sum.total
            grandMax += sum.maxTotal
            y += 24f
            c.drawText(row.subject, 42f, y, bodyPaint)
            c.drawText("${row.theoryMarks}/${row.maxTheory}", 240f, y, bodyPaint)
            c.drawText("${row.practicalMarks}/${row.maxPractical}", 320f, y, bodyPaint)
            c.drawText("${sum.total}/${sum.maxTotal.toInt()}", 410f, y, boldPaint)
            c.drawText("${sum.grade} (${sum.percentage}%)", 495f, y, boldPaint)
            c.drawLine(32f, y + 8f, 563f, y + 8f, linePaint)
        }

        if (grandMax > 0) {
            val agg = AcademicLogic.calculateMarksSummary(grandObtained, 0.0, grandMax.toInt(), 0)
            y += 38f
            c.drawText("Grand Aggregate: ${agg.total.toInt()} / ${agg.maxTotal.toInt()}   (${agg.percentage}% · Grade ${agg.grade} · ${agg.status})", 32f, y, boldPaint)
        }

        verification?.let { ver ->
            drawVerificationQrStamp(c, ver, x = 32f, y = 656f)
        }

        val footerY = 760f
        c.drawLine(32f, footerY, 170f, footerY, linePaint)
        c.drawLine(225f, footerY, 370f, footerY, linePaint)
        c.drawLine(420f, footerY, 563f, footerY, linePaint)
        c.drawText("Class Teacher", 62f, footerY + 18f, bodyPaint)
        c.drawText("Exam Controller", 252f, footerY + 18f, bodyPaint)
        c.drawText("Principal (${SchoolConstants.PRINCIPAL_NAME})", 422f, footerY + 18f, bodyPaint)

        verification?.let { ver ->
            drawVerificationQrStamp(c, ver, x = 32f, y = 374f)
        }

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun writeFeeReceiptPdf(
        output: OutputStream,
        tx: FeeTransaction,
        verification: com.example.enterprise.DocumentVerificationRecord? = null,
    ) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 480, 1).create())
        val c: Canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.rgb(30, 27, 75) }
        c.drawRect(0f, 0f, 595f, 88f, headerPaint)

        val whiteBold = Paint().apply { color = Color.WHITE; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val amberSub = Paint().apply { color = Color.rgb(251, 191, 36); textSize = 11f; isAntiAlias = true }
        c.drawText(SchoolConstants.SCHOOL_NAME.uppercase(), 32f, 34f, whiteBold)
        c.drawText("${SchoolConstants.ADDRESS}", 32f, 54f, amberSub)
        c.drawText("OFFICIAL FEE RECEIPT · ${tx.receiptNo}", 32f, 74f, amberSub)

        val body = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 12f; isAntiAlias = true }
        val bold = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 13f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val boxStroke = Paint().apply { color = Color.rgb(203, 213, 225); style = Paint.Style.STROKE; strokeWidth = 1.5f }

        var y = 122f
        c.drawText("Student Name: ${tx.studentName}", 32f, y, bold)
        c.drawText("Date: ${tx.paymentDate}", 410f, y, body)
        y += 22f
        c.drawText("Class & Roll No: ${tx.className} · Roll ${tx.rollNo}", 32f, y, body)
        c.drawText("Session: ${tx.sessionYear}", 410f, y, body)

        y += 30f
        c.drawRect(32f, y, 563f, y + 90f, boxStroke)
        c.drawText("Fee Particulars / Months:", 48f, y + 26f, body)
        c.drawText(tx.feeMonths, 230f, y + 26f, bold)
        c.drawText("Payment Mode:", 48f, y + 50f, body)
        c.drawText(tx.paymentMode, 230f, y + 50f, bold)
        c.drawText("Amount Received:", 48f, y + 74f, bold)
        c.drawText("${AcademicLogic.formatInr(tx.amountPaid)} (PAID)", 230f, y + 74f, bold)

        y += 126f
        c.drawText("Remarks: ${tx.remarks.ifBlank { "Received with thanks." }}", 32f, y, body)
        y += 50f
        c.drawText("Collected By: ${tx.collectedBy.ifBlank { "School Accounts Office" }}", 32f, y, body)
        c.drawText("Authorized Signatory", 415f, y, bold)

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun writeSchoolSummaryPdf(
        output: OutputStream,
        students: List<StudentRecord>,
        notices: List<NoticeItem>,
        homework: List<HomeworkItem>,
        session: String,
    ) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        val headerPaint = Paint().apply { color = Color.rgb(55, 48, 163) }
        c.drawRect(0f, 0f, 595f, 92f, headerPaint)
        val whiteBold = Paint().apply { color = Color.WHITE; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val sub = Paint().apply { color = Color.rgb(253, 230, 138); textSize = 11f; isAntiAlias = true }
        c.drawText("SARASWATI — SCHOOL EXECUTIVE SUMMARY", 32f, 38f, whiteBold)
        c.drawText("${SchoolConstants.SCHOOL_NAME} · $session", 32f, 62f, sub)

        val bold = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 13f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val body = Paint().apply { color = Color.rgb(51, 65, 85); textSize = 11.5f; isAntiAlias = true }

        var y = 130f
        c.drawText("Live Synchronized Metrics", 32f, y, bold)
        y += 22f
        c.drawText("• Total Enrolled Students: ${students.size}", 40f, y, body); y += 18f
        c.drawText("• Active Homework Items: ${homework.size}", 40f, y, body); y += 18f
        c.drawText("• Published Notices: ${notices.size}", 40f, y, body); y += 18f
        val totalPending = students.sumOf { it.feePendingAmount }
        c.drawText("• Total Recorded Fee Dues: ${AcademicLogic.formatInr(totalPending)}", 40f, y, body); y += 30f

        c.drawText("Student Roster Snapshot (Top 22)", 32f, y, bold); y += 22f
        students.take(22).forEach { s ->
            c.drawText("${s.rollNo.padEnd(6)} ${s.name.take(26).padEnd(28)} ${s.className}-${s.section}   Fee: ${s.feeStatus}", 36f, y, body)
            y += 17f
        }

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun writeCumulativeReportCardPdf(
        output: OutputStream,
        data: CumulativeReportCardData,
        verification: com.example.enterprise.DocumentVerificationRecord? = null,
    ) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas
        val headerPaint = Paint().apply { color = Color.rgb(30, 27, 75) }
        c.drawRect(0f, 0f, 595f, 96f, headerPaint)
        val whiteBold = Paint().apply { color = Color.WHITE; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val amberSub = Paint().apply { color = Color.rgb(251, 191, 36); textSize = 10.5f; isAntiAlias = true }
        c.drawText(SchoolConstants.SCHOOL_NAME.uppercase(), 28f, 34f, whiteBold)
        c.drawText("${SchoolConstants.AFFILIATION} · ${SchoolConstants.CITY}", 28f, 52f, amberSub)
        c.drawText("PRAGATI PATRA (CUMULATIVE REPORT CARD) · SESSION ${data.sessionYear}", 28f, 74f, amberSub)

        val body = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 10.5f; isAntiAlias = true }
        val bold = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val line = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }

        var y = 122f
        c.drawText("Name: ${data.student.name}", 28f, y, bold)
        c.drawText("Class: ${data.student.className}-${data.student.section}", 290f, y, bold)
        c.drawText("Roll No: ${data.student.rollNo}", 450f, y, bold)
        y += 18f
        c.drawText("Guardian: ${data.student.guardianName}", 28f, y, body)
        c.drawText("Adm No: ${data.student.admissionNo}", 290f, y, body)
        c.drawText("Rank: ${data.rankLabel}", 450f, y, bold)

        y += 22f
        c.drawRect(28f, y, 567f, y + 22f, headerPaint)
        val th = Paint().apply { color = Color.WHITE; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        c.drawText("Subject", 34f, y + 15f, th)
        c.drawText("M1", 175f, y + 15f, th)
        c.drawText("M2", 215f, y + 15f, th)
        c.drawText("M3", 255f, y + 15f, th)
        c.drawText("Half Yearly", 300f, y + 15f, th)
        c.drawText("Yearly", 385f, y + 15f, th)
        c.drawText("Whole Exam", 455f, y + 15f, th)
        c.drawText("Lvl", 535f, y + 15f, th)
        y += 24f

        data.subjectLines.forEach { l ->
            y += 19f
            c.drawText("${l.serialNo}. ${l.englishLabel}", 34f, y, bold)
            c.drawText("${l.firstMonthly.toInt()}", 175f, y, body)
            c.drawText("${l.secondMonthly.toInt()}", 215f, y, body)
            c.drawText("${l.thirdMonthly.toInt()}", 255f, y, body)
            c.drawText("${l.hyTotal.toInt()}/${l.hyMax.toInt()}", 300f, y, body)
            c.drawText("${l.yrTotal.toInt()}/${l.yrMax.toInt()}", 385f, y, body)
            c.drawText("${l.wholeExamObtained.toInt()}/${l.wholeExamMax.toInt()}", 455f, y, bold)
            c.drawText(l.level, 535f, y, bold)
            c.drawLine(28f, y + 6f, 567f, y + 6f, line)
        }

        y += 28f
        c.drawText(
            "GRAND TOTAL: ${data.wholeExamObtained.toInt()} / ${data.wholeExamMax.toInt()}   |   PERCENTAGE: ${data.percentage}%   |   DIVISION: ${data.division}   |   RESULT: ${data.result.uppercase()}",
            28f,
            y,
            bold,
        )
        y += 22f
        val em = data.evaluationMeta
        c.drawText(
            "Evaluation (HY/YR out of 10): Neat & Homework ${em.hyNeatHome}/${em.yrNeatHome} · Self Study ${em.hySelfStudy}/${em.yrSelfStudy} · Co-Action ${em.hyCoAction}/${em.yrCoAction}",
            28f,
            y,
            body,
        )
        if (em.attendanceSummary.isNotBlank() || data.remarkText.isNotBlank()) {
            y += 18f
            c.drawText("Attendance: ${em.attendanceSummary.ifBlank { "Regular" }}   Level/Remark: ${data.level} ${data.remarkText}", 28f, y, body)
        }

        y += 28f
        c.drawText("Term Performance Summary:", 28f, y, bold)
        data.termSummaries.forEach { ts ->
            y += 16f
            c.drawText("${ts.term}: ${ts.obtained.toInt()}/${ts.max.toInt()} (${ts.percentage}%) · ${ts.division} · Rank ${ts.rankLabel} [${ts.result}]", 34f, y, body)
        }

        verification?.let { ver ->
            drawVerificationQrStamp(c, ver, x = 28f, y = 668f)
        }

        val fy = 770f
        c.drawLine(28f, fy, 170f, fy, line)
        c.drawLine(220f, fy, 365f, fy, line)
        c.drawLine(415f, fy, 567f, fy, line)
        c.drawText("Class Teacher (कक्षाचार्य)", 45f, fy + 16f, body)
        c.drawText("Exam Controller", 248f, fy + 16f, body)
        c.drawText("Principal (प्रधानाचार्य)", 442f, fy + 16f, body)

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    private fun drawVerificationQrStamp(
        c: Canvas,
        record: com.example.enterprise.DocumentVerificationRecord,
        x: Float,
        y: Float,
    ) {
        val boxBg = Paint().apply { color = Color.rgb(248, 250, 252) }
        val boxBorder = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val boxW = 535f
        val boxH = 82f
        c.drawRect(x, y, x + boxW, y + boxH, boxBg)
        c.drawRect(x, y, x + boxW, y + boxH, boxBorder)

        val qrMatrix = com.example.enterprise.DocumentIntegrityEngine.generateQrMatrix(
            com.example.enterprise.DocumentIntegrityEngine.verifyUriForCode(record.verificationCode),
        )
        val cellSize = 68f / qrMatrix.size
        val qrPaint = Paint().apply { color = Color.rgb(15, 23, 42) }
        val qrX = x + 8f
        val qrY = y + 7f
        for (r in qrMatrix.indices) {
            for (col in qrMatrix[r].indices) {
                if (qrMatrix[r][col]) {
                    val left = qrX + col * cellSize
                    val top = qrY + r * cellSize
                    c.drawRect(left, top, left + cellSize, top + cellSize, qrPaint)
                }
            }
        }

        val headPaint = Paint().apply {
            color = Color.rgb(30, 27, 75)
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            isAntiAlias = true
        }
        val monoPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9f
            isAntiAlias = true
        }
        val tx = qrX + 78f
        c.drawText("TAMPER-PROOF SHA-256 DIGITAL VERIFICATION SEAL", tx, y + 20f, headPaint)
        c.drawText("Code: ${record.verificationCode}   (${record.docType})", tx, y + 36f, monoPaint)
        c.drawText("SHA-256: ${record.sha256Digest.take(40)}...", tx, y + 51f, monoPaint)
        c.drawText("Verify online: #verify=${record.verificationCode} · Developed by ${SchoolConstants.DEVELOPER_NAME}", tx, y + 67f, subPaint)
    }

    fun writeExecutiveBriefPdf(
        output: OutputStream,
        summary: InstitutionalHealthSummary,
        session: String,
    ) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        val headerPaint = Paint().apply { color = Color.rgb(30, 27, 75) }
        c.drawRect(0f, 0f, 595f, 100f, headerPaint)
        val whiteBold = Paint().apply { color = Color.WHITE; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val amberSub = Paint().apply { color = Color.rgb(251, 191, 36); textSize = 10.5f; isAntiAlias = true }
        c.drawText(SchoolConstants.SCHOOL_NAME.uppercase(), 28f, 36f, whiteBold)
        c.drawText("${SchoolConstants.AFFILIATION} · ${SchoolConstants.CITY}", 28f, 54f, amberSub)
        c.drawText("EXECUTIVE INSTITUTIONAL INTELLIGENCE BRIEF · $session", 28f, 76f, amberSub)

        val body = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 10.5f; isAntiAlias = true }
        val bold = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 11f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val accent = Paint().apply { color = Color.rgb(55, 48, 163); textSize = 12f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val line = Paint().apply { color = Color.rgb(203, 213, 225); strokeWidth = 1f }

        var y = 130f
        c.drawText("CAMPUS HEALTH COMPOSITE INDEX: ${summary.compositeScore} / 100", 28f, y, accent)
        y += 22f
        c.drawText("Students Enrolled: ${summary.nepReadiness.totalStudents}   |   Avg Attendance: ${summary.attendanceScorePct}%   |   Pass Rate: ${summary.examPassRatePct}%", 28f, y, bold)
        y += 18f
        c.drawText("Fees Collected: ${AcademicLogic.formatInr(summary.totalCollectedFee)}   |   Pending Dues: ${AcademicLogic.formatInr(summary.totalPendingDue)} (${summary.feeCollectionPct}%)", 28f, y, body)
        y += 18f
        c.drawText("Syllabus Completed: ${summary.syllabusPct}%   |   NEP-2020 (PEN/APAAR) Readiness: ${summary.nepReadiness.readinessPct}%", 28f, y, body)
        y += 18f
        c.drawText("Early-Warning Risk Radar: ${summary.criticalRiskCount} Critical · ${summary.watchRiskCount} Watch · Admissions: ${summary.admissionsFunnel.enrolledCount}/${summary.admissionsFunnel.totalInquiries} Enrolled", 28f, y, body)

        y += 22f
        c.drawLine(28f, y, 567f, y, line)
        y += 22f
        c.drawText("CLASS-WISE PERFORMANCE & COLLECTION MATRIX", 28f, y, accent)
        y += 18f
        c.drawText("Class", 28f, y, bold)
        c.drawText("Stu", 145f, y, bold)
        c.drawText("Attend.", 195f, y, bold)
        c.drawText("Exam Avg", 265f, y, bold)
        c.drawText("Collected", 345f, y, bold)
        c.drawText("Pending", 440f, y, bold)
        c.drawText("Syl.", 525f, y, bold)
        y += 6f
        c.drawLine(28f, y, 567f, y, line)

        summary.classMetrics.take(14).forEach { m ->
            y += 17f
            c.drawText(m.className, 28f, y, bold)
            c.drawText("${m.studentCount}", 145f, y, body)
            c.drawText("${m.avgAttendancePct}%", 195f, y, body)
            c.drawText(m.avgExamPct?.let { "$it%" } ?: "—", 265f, y, body)
            c.drawText(AcademicLogic.formatInr(m.totalPaidFee), 345f, y, body)
            c.drawText(AcademicLogic.formatInr(m.totalPendingFee), 440f, y, body)
            c.drawText("${m.syllabusCompletionPct}%", 525f, y, body)
        }

        if (summary.houseStandings.isNotEmpty()) {
            y += 28f
            c.drawLine(28f, y, 567f, y, line)
            y += 20f
            c.drawText("INTER-HOUSE CHAMPIONSHIP STANDINGS", 28f, y, accent)
            summary.houseStandings.take(4).forEach { h ->
                y += 16f
                c.drawText("#${h.rank}  ${h.houseName} (${h.studentCount} students) — Score: ${h.compositePoints} · Att: ${h.avgAttendancePct}% · Exam: ${h.avgExamPct}%", 32f, y, body)
            }
        }

        val flagged = summary.riskProfiles.filter { it.level != StudentRiskLevel.HEALTHY }
        if (flagged.isNotEmpty() && y < 680f) {
            y += 26f
            c.drawLine(28f, y, 567f, y, line)
            y += 20f
            c.drawText("PRIORITY STUDENT INTERVENTIONS (${flagged.size} FLAGGED)", 28f, y, accent)
            flagged.take(6).forEach { r ->
                if (y < 775f) {
                    y += 16f
                    c.drawText("• ${r.student.name} (${r.student.className}-${r.student.section}) [${r.level.label}]: ${r.reasons.joinToString(", ")}", 32f, y, body)
                }
            }
        }

        val fy = 790f
        c.drawLine(28f, fy, 567f, fy, line)
        c.drawText("Generated from Live Institutional ERP · ${SchoolConstants.PORTAL_NAME}", 28f, fy + 16f, body)
        c.drawText("Principal / Management Review", 410f, fy + 16f, bold)

        doc.finishPage(page)
        doc.writeTo(output)
        doc.close()
    }

    fun shareFile(context: Context, fileName: String, mimeType: String, writer: (OutputStream) -> Unit) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use(writer)
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $fileName"))
    }

    private fun toCsv(rows: List<List<String>>): String =
        rows.joinToString("\r\n") { row ->
            row.joinToString(",") { cell ->
                if (cell.contains(',') || cell.contains('"') || cell.contains('\n')) {
                    "\"${cell.replace("\"", "\"\"")}\""
                } else cell
            }
        }
}
