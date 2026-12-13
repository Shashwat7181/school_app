/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.utils

import com.example.model.*

object SmartHelpDeskEngine {
    fun getQuickTopics(role: UserRole?): List<String> = when (role) {
        UserRole.PRINCIPAL, UserRole.DESIGNER -> listOf(
            "School attendance & student count summary",
            "How many admission inquiries are new?",
            "Pending fees summary",
            "How to verify TC or issue report cards?",
        )
        UserRole.TEACHER -> listOf(
            "Show today's pending homework count",
            "Syllabus progress summary",
            "How to mark attendance & upload homework?",
            "Show upcoming school events",
        )
        UserRole.STUDENT -> listOf(
            "Meri attendance aur marks kitne hain?",
            "Pending homework dikhao",
            "Meri pending fees kitni hai?",
            "School timings aur contact details",
        )
        null -> listOf(
            "Admission process 2026-27 kya hai?",
            "School timings & location",
            "How to verify Transfer Certificate (TC)?",
            "Subjects & Academic Wings",
        )
    }

    fun answerQuery(
        query: String,
        role: UserRole?,
        profile: RoleProfile?,
        students: List<StudentRecord>,
        attendance: List<AttendanceRecord>,
        homework: List<HomeworkItem>,
        notices: List<NoticeItem>,
        inquiries: List<AdmissionInquiryRecord>,
        events: List<SchoolEventRecord>,
    ): String {
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            return "Namaste! Main SARASWATI Smart Help Desk hoon. Attendance, Fees, Homework, Admissions, ya CBSE Exams ke baare me poochhein."
        }

        val linked = AcademicLogic.findLinkedStudent(students, profile)

        return when {
            q.contains("timing") || q.contains("location") || q.contains("address") || q.contains("contact") || q.contains("phone") ->
                "📍 ${SchoolConstants.SCHOOL_NAME}\n" +
                    "Address: ${SchoolConstants.ADDRESS}\n" +
                    "Office Hours: ${SchoolConstants.OFFICE_HOURS}\n" +
                    "Phone: ${SchoolConstants.PHONE} | Email: ${SchoolConstants.EMAIL}"

            q.contains("developer") || q.contains("author") || q.contains("shashwat") || q.contains("made") || q.contains("kisne") ->
                "👨‍💻 Designed & Developed by ${SchoolConstants.DEVELOPER_NAME} (${SchoolConstants.DEVELOPER_ROLE}) for ${SchoolConstants.SCHOOL_NAME}, ${SchoolConstants.CITY}."

            q.contains("admission") || q.contains("inquir") || q.contains("pravesh") -> {
                val newCount = inquiries.count { it.status == "New" }
                if (role == UserRole.PRINCIPAL) {
                    "Live Admission Inquiries: ${inquiries.size} total (${newCount} New waiting for follow-up). Open the Admissions tab to call parents or send WhatsApp updates."
                } else {
                    "Admissions are open for Session 2026–27 (Play Group to Class XII). Submit the Online Admission Inquiry form on the Public School Website for an instant callback from our office."
                }
            }

            q.contains("tc") || q.contains("transfer") || q.contains("verify") ->
                "Parents and officials can verify Transfer Certificates (TC) 24×7 from the Home screen under 'Verify TC / Record' using Admission No or Roll No."

            q.contains("wing") || q.contains("subject") ->
                "Academic Wings at SSVM Musafirkhana:\n" +
                    "• Shishu Vatika (Play Group – UKG)\n" +
                    "• Primary & Middle (Class 1 – 8): Hindi, English, Maths, Science, Social Science, Sanskrit & Computer\n" +
                    "• Senior Secondary (Class 9 – 12): PCM, PCB, Commerce & Computer Science."

            q.contains("attend") || q.contains("upasthiti") -> {
                if (role == UserRole.STUDENT && linked != null) {
                    val myAtt = attendance.filter { it.studentId == linked.id }
                    val present = myAtt.count { it.status == "Present" || it.status == "Late" }
                    val pct = if (myAtt.isNotEmpty()) "${(present * 100) / myAtt.size}%" else "${linked.attendancePct}%"
                    "${linked.name} (${linked.className}-${linked.section}) ki live attendance: $pct (${present}/${myAtt.size} marked days)."
                } else {
                    val presentCount = attendance.count { it.status == "Present" || it.status == "Late" }
                    val rate = if (attendance.isNotEmpty()) "${(presentCount * 100) / attendance.size}%" else "No entries synced yet"
                    "Total active students synced: ${students.size}. Logged attendance entries: ${attendance.size} (Overall present rate: $rate)."
                }
            }

            q.contains("fee") || q.contains("shulk") || q.contains("receipt") -> {
                if (role == UserRole.STUDENT && linked != null) {
                    "Fee status for ${linked.name}: ${linked.feeStatus} · Pending due: ${AcademicLogic.formatInr(linked.feePendingAmount)}. Open the Fees tab to view or download official PDF receipts."
                } else {
                    val totalPending = students.sumOf { it.feePendingAmount }
                    val pendingCount = students.count { it.feePendingAmount > 0 || it.feeStatus != "Paid" }
                    "Pending fee accounts: $pendingCount student(s) with total recorded balance ${AcademicLogic.formatInr(totalPending)}. Open Fees Management to collect dues and generate PDF receipts."
                }
            }

            q.contains("homework") || q.contains("gruh") || q.contains("assignment") -> {
                val active = homework.filter {
                    it.status != "Completed" && (linked == null || it.className == linked.className)
                }
                if (active.isEmpty()) {
                    "Abhi koi pending homework record nahi mila."
                } else {
                    val preview = active.take(3).joinToString("\n") { "• [${it.subject}] ${it.title} (Due: ${it.dueDate})" }
                    "Active Homework (${active.size}):\n$preview"
                }
            }

            q.contains("notice") || q.contains("event") || q.contains("calendar") -> {
                val nStr = notices.take(2).joinToString("\n") { "• ${it.title} (${it.date})" }
                val eStr = events.take(2).joinToString("\n") { "• ${it.title} on ${it.date} [${it.category}]" }
                buildString {
                    if (nStr.isNotBlank()) append("Latest Notices:\n$nStr\n\n")
                    if (eStr.isNotBlank()) append("Upcoming Events:\n$eStr")
                    if (isBlank()) append("No live notices or events recorded in Supabase yet.")
                }.trim()
            }

            else ->
                "Namaste ${profile?.userName ?: "Guest"}! Live portal sync summary: ${students.size} students, ${homework.size} homework items, ${notices.size} notices, and ${events.size} calendar events. Ask about attendance, fees, homework, admissions, or TC verification!"
        }
    }
}
