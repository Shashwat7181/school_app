package com.example.utils

import com.example.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppReviewAuth {
    const val REVIEW_PROFILE_ID = "review-sandbox-principal"
    const val REVIEW_SANDBOX_MARKER = "ssvm-review-sandbox-session"
    private const val REVIEW_EMAIL = "demo@sarswati.com"
    private const val REVIEW_PASS = "Demo@1234"
    private const val REVIEW_OTP = "123456"

    fun matchesReviewCredentials(email: String, password: String): Boolean {
        return email.trim().equals(REVIEW_EMAIL, ignoreCase = true) && password == REVIEW_PASS
    }

    fun verifyReviewOtp(otp: String): Boolean = otp.trim() == REVIEW_OTP

    fun isReviewProfile(profile: RoleProfile?): Boolean = profile?.id == REVIEW_PROFILE_ID

    fun buildReviewerProfile(): RoleProfile = RoleProfile(
        id = REVIEW_PROFILE_ID,
        role = UserRole.PRINCIPAL,
        label = UserRole.PRINCIPAL.label,
        shortLabel = UserRole.PRINCIPAL.shortLabel,
        userName = "App Review Principal",
        designation = "Principal (प्रधानाचार्य) · Review Access",
        email = REVIEW_EMAIL,
        departmentOrClass = "School Administration",
        assignedClass = null,
        initials = "AR",
    )

    private fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun todayDisplay(): String = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())

    fun sampleProfiles(): List<UserProfileRecord> = listOf(
        UserProfileRecord(
            id = REVIEW_PROFILE_ID,
            fullName = "App Review Principal",
            email = REVIEW_EMAIL,
            role = UserRole.PRINCIPAL,
            departmentOrClass = "School Administration",
            designation = "Principal (प्रधानाचार्य)",
            qualification = "M.A., B.Ed.",
            subjectSpecialty = "School Leadership",
            avatarInitials = "AR",
        ),
        UserProfileRecord(
            id = "rev-t1",
            fullName = "Acharya Rajeshwar Tripathi",
            email = "rajeshwar@saraswatividyamandir.edu.in",
            role = UserRole.TEACHER,
            departmentOrClass = "Science & Mathematics",
            assignedClass = "Class 10",
            phone = "9415025101",
            designation = "Senior Acharya · Class 10",
            qualification = "M.Sc. Physics, B.Ed.",
            subjectSpecialty = "Physics & Science",
            avatarInitials = "RT",
        ),
        UserProfileRecord(
            id = "rev-t2",
            fullName = "Acharya Sunita Tiwari",
            email = "sunita@saraswatividyamandir.edu.in",
            role = UserRole.TEACHER,
            departmentOrClass = "Languages & Sanskrit",
            assignedClass = "Class 8",
            phone = "9415025102",
            designation = "Class Teacher · Class 8",
            qualification = "M.A. Hindi, Shiksha Shastri",
            subjectSpecialty = "Hindi & Sanskrit",
            avatarInitials = "ST",
        ),
        UserProfileRecord(
            id = "rev-t3",
            fullName = "Acharya Vivek Dubey",
            email = "vivek@saraswatividyamandir.edu.in",
            role = UserRole.TEACHER,
            departmentOrClass = "Mathematics & Computer",
            assignedClass = "Class 9",
            phone = "9415025103",
            designation = "Senior Acharya · Class 9",
            qualification = "M.Sc. Maths, MCA",
            subjectSpecialty = "Mathematics",
            avatarInitials = "VD",
        ),
    )

    fun sampleStudents(): List<StudentRecord> = listOf(
        StudentRecord(
            id = "rev-s1",
            admissionNo = "SSVM-2601",
            rollNo = "1",
            name = "Aarav Mishra",
            className = "Class 10",
            section = "A",
            guardianName = "Ramesh Mishra",
            mobile = "9415011001",
            attendancePct = 96.0,
            feeStatus = "Paid",
            feePendingAmount = 0,
            house = "Nalanda",
            bloodGroup = "O+",
            address = "Station Road, Musafirkhana",
            lastExamPct = 91.5,
            fatherName = "Ramesh Mishra",
        ),
        StudentRecord(
            id = "rev-s2",
            admissionNo = "SSVM-2602",
            rollNo = "2",
            name = "Ananya Pandey",
            className = "Class 10",
            section = "A",
            guardianName = "Suresh Pandey",
            mobile = "9415011002",
            attendancePct = 94.0,
            feeStatus = "Paid",
            feePendingAmount = 0,
            house = "Takshashila",
            bloodGroup = "A+",
            address = "Gauriganj Road, Amethi",
            lastExamPct = 89.0,
            fatherName = "Suresh Pandey",
        ),
        StudentRecord(
            id = "rev-s3",
            admissionNo = "SSVM-2603",
            rollNo = "3",
            name = "Vivaan Verma",
            className = "Class 10",
            section = "A",
            guardianName = "Mahesh Verma",
            mobile = "9415011003",
            attendancePct = 82.0,
            feeStatus = "Pending",
            feePendingAmount = 3200,
            house = "Vikramshila",
            bloodGroup = "B+",
            address = "Civil Lines, Musafirkhana",
            lastExamPct = 74.5,
            fatherName = "Mahesh Verma",
        ),
        StudentRecord(
            id = "rev-s4",
            admissionNo = "SSVM-2604",
            rollNo = "1",
            name = "Diya Shukla",
            className = "Class 9",
            section = "A",
            guardianName = "Dinesh Shukla",
            mobile = "9415011004",
            attendancePct = 92.0,
            feeStatus = "Paid",
            feePendingAmount = 0,
            house = "Ujjaini",
            bloodGroup = "AB+",
            address = "Ramnagar, Musafirkhana",
            lastExamPct = 87.0,
            fatherName = "Dinesh Shukla",
        ),
        StudentRecord(
            id = "rev-s5",
            admissionNo = "SSVM-2605",
            rollNo = "2",
            name = "Ishaan Tiwari",
            className = "Class 9",
            section = "A",
            guardianName = "Prakash Tiwari",
            mobile = "9415011005",
            attendancePct = 73.0,
            feeStatus = "Pending",
            feePendingAmount = 2400,
            house = "Nalanda",
            bloodGroup = "O-",
            address = "Jagdishpur Road, Amethi",
            lastExamPct = 68.0,
            fatherName = "Prakash Tiwari",
        ),
        StudentRecord(
            id = "rev-s6",
            admissionNo = "SSVM-2606",
            rollNo = "1",
            name = "Kavya Srivastava",
            className = "Class 8",
            section = "A",
            guardianName = "Alok Srivastava",
            mobile = "9415011006",
            attendancePct = 97.5,
            feeStatus = "Paid",
            feePendingAmount = 0,
            house = "Takshashila",
            bloodGroup = "A+",
            address = "Near Railway Station, Musafirkhana",
            lastExamPct = 93.0,
            fatherName = "Alok Srivastava",
        ),
    )

    fun sampleAttendance(): List<AttendanceRecord> {
        val date = todayIso()
        return sampleStudents().mapIndexed { idx, s ->
            AttendanceRecord(
                id = "rev-att-${idx + 1}",
                studentId = s.id,
                attendanceDate = date,
                className = s.className,
                section = s.section,
                status = if (s.attendancePct < 75.0) "Absent" else "Present",
            )
        }
    }

    fun sampleHomework(): List<HomeworkItem> = listOf(
        HomeworkItem(
            id = "rev-hw-1",
            title = "NCERT Light: Reflection & Refraction Numericals",
            description = "Solve Exercise Questions 1 to 10 in Physics notebook with neat ray diagrams.",
            className = "Class 10",
            section = "A",
            subject = "Science",
            teacherName = "Acharya Rajeshwar Tripathi",
            assignedDate = todayDisplay(),
            dueDate = "Tomorrow · 08:30 AM",
            status = "Active",
            submittedCount = 24,
            totalStudents = 30,
        ),
        HomeworkItem(
            id = "rev-hw-2",
            title = "Quadratic Equations Practice Sheet",
            description = "Complete factorization and quadratic formula problems from Chapter 4.",
            className = "Class 10",
            section = "A",
            subject = "Mathematics",
            teacherName = "Acharya Vivek Dubey",
            assignedDate = todayDisplay(),
            dueDate = "Friday · 09:00 AM",
            status = "Active",
            submittedCount = 19,
            totalStudents = 30,
        ),
        HomeworkItem(
            id = "rev-hw-3",
            title = "Sanskrit Subhashitani Shloka Writing",
            description = "Write and memorize 5 Subhashitani shlokas with Hindi meaning.",
            className = "Class 8",
            section = "A",
            subject = "Hindi",
            teacherName = "Acharya Sunita Tiwari",
            assignedDate = todayDisplay(),
            dueDate = "Saturday",
            status = "Active",
            submittedCount = 27,
            totalStudents = 32,
        ),
    )

    fun sampleNotices(): List<NoticeItem> = listOf(
        NoticeItem(
            id = "rev-not-1",
            title = "Half Yearly Practical & Viva Schedule Released (Classes 9–12)",
            audience = "All Classes",
            date = todayDisplay(),
            priority = "Urgent",
            issuedBy = "Principal Office",
        ),
        NoticeItem(
            id = "rev-not-2",
            title = "Monthly Parent-Teacher Samvad Scheduled This Saturday (09:00 AM)",
            audience = "Parents & Teachers",
            date = todayDisplay(),
            priority = "Academic",
            issuedBy = "Academic Coordinator",
        ),
        NoticeItem(
            id = "rev-not-3",
            title = "Morning Saraswati Vandana & Yoga Assembly Timings",
            audience = "Students & Staff",
            date = todayDisplay(),
            priority = "General",
            issuedBy = "Cultural Desk",
        ),
    )

    fun sampleMarks(): List<MarksEntryRow> = listOf(
        MarksEntryRow("rev-s1", "1", "Aarav Mishra", "Class 10", "A", "Science", "Half Yearly", 74.0, 19.0, 80, 20, "Excellent"),
        MarksEntryRow("rev-s2", "2", "Ananya Pandey", "Class 10", "A", "Science", "Half Yearly", 71.0, 19.0, 80, 20, "Very Good"),
        MarksEntryRow("rev-s3", "3", "Vivaan Verma", "Class 10", "A", "Science", "Half Yearly", 58.0, 16.0, 80, 20, "Good progress"),
        MarksEntryRow("rev-s1", "1", "Aarav Mishra", "Class 10", "A", "Mathematics", "Half Yearly", 76.0, 18.0, 80, 20, "Top scorer"),
        MarksEntryRow("rev-s2", "2", "Ananya Pandey", "Class 10", "A", "Mathematics", "Half Yearly", 70.0, 18.0, 80, 20, "Strong concepts"),
    )

    fun sampleSyllabus(): List<SyllabusTopicRecord> = listOf(
        SyllabusTopicRecord("rev-syl-1", "Class 10", "Science", 1, "Chemical Reactions & Equations", "2026-04-30", "Completed"),
        SyllabusTopicRecord("rev-syl-2", "Class 10", "Science", 2, "Acids, Bases and Salts", "2026-05-20", "In Progress"),
        SyllabusTopicRecord("rev-syl-3", "Class 10", "Mathematics", 1, "Real Numbers & Polynomials", "2026-04-28", "Completed"),
        SyllabusTopicRecord("rev-syl-4", "Class 10", "Mathematics", 4, "Quadratic Equations", "2026-06-10", "Pending"),
    )

    fun sampleTimetables(): List<TimetableSlotRecord> = listOf(
        TimetableSlotRecord("rev-tt-1", "Class 10", "Monday", 1, "08:15", "09:00", "Mathematics", "Acharya Vivek Dubey"),
        TimetableSlotRecord("rev-tt-2", "Class 10", "Monday", 2, "09:00", "09:45", "Science", "Acharya Rajeshwar Tripathi"),
        TimetableSlotRecord("rev-tt-3", "Class 10", "Monday", 3, "09:45", "10:30", "Hindi", "Acharya Sunita Tiwari"),
        TimetableSlotRecord("rev-tt-4", "Class 10", "Tuesday", 1, "08:15", "09:00", "Science", "Acharya Rajeshwar Tripathi"),
        TimetableSlotRecord("rev-tt-5", "Class 10", "Tuesday", 2, "09:00", "09:45", "English", "Acharya Sunita Tiwari"),
        TimetableSlotRecord("rev-tt-6", "Class 9", "Monday", 1, "08:15", "09:00", "Science", "Acharya Rajeshwar Tripathi"),
    )

    fun sampleEvents(): List<SchoolEventRecord> = listOf(
        SchoolEventRecord("rev-ev-1", "Vigyan Mela & Robotics Exhibition", "2026-05-12", "Academic", "Student Science & STEM innovation showcase in main hall."),
        SchoolEventRecord("rev-ev-2", "Annual Yoga & Sanskar Divas", "2026-06-21", "Cultural", "Morning Surya Namaskar, shloka chanting, and wellness session."),
    )

    fun sampleFees(): List<FeeRecord> = listOf(
        FeeRecord("rev-fee-1", "1", "Aarav Mishra", "Class 10", "April–June 2026", 4800, 4800, 0, "UPI", "SSVM-REC-2601", "Paid", todayIso()),
        FeeRecord("rev-fee-2", "2", "Ananya Pandey", "Class 10", "April–June 2026", 4800, 4800, 0, "Bank", "SSVM-REC-2602", "Paid", todayIso()),
        FeeRecord("rev-fee-3", "3", "Vivaan Verma", "Class 10", "April–June 2026", 4800, 1600, 3200, "Cash", "SSVM-REC-2603", "Partial", todayIso()),
    )

    fun sampleTransportRoutes(): List<TransportRouteRecord> = listOf(
        TransportRouteRecord(
            id = "rev-tr-1",
            routeName = "Route 01 · Musafirkhana – Gauriganj",
            vehicleNumber = "UP 36 T 2548",
            driverName = "Rakesh Yadav",
            driverPhone = "9415099001",
            pickupStops = listOf("Railway Crossing", "Block Chauraha", "Nandmahar", "Main Campus"),
            morningTime = "07:10 AM",
            afternoonTime = "02:15 PM",
            status = "Active",
        ),
        TransportRouteRecord(
            id = "rev-tr-2",
            routeName = "Route 02 · Jagdishpur – Civil Lines",
            vehicleNumber = "UP 36 T 4109",
            driverName = "Satyendra Singh",
            driverPhone = "9415099002",
            pickupStops = listOf("Jagdishpur Tiraha", "Bazar Shukla Mod", "Main Campus"),
            morningTime = "07:05 AM",
            afternoonTime = "02:20 PM",
            status = "Active",
        ),
    )

    fun sampleLeaves(): List<LeaveApplicationRecord> = listOf(
        LeaveApplicationRecord(
            id = "rev-lv-1",
            applicantName = "Acharya Sunita Tiwari",
            applicantEmail = "sunita@saraswatividyamandir.edu.in",
            applicantRole = "teacher",
            className = "Class 8",
            fromDate = "2026-05-14",
            toDate = "2026-05-15",
            reason = "Family social ceremony; proxy syllabus shared.",
            status = "Pending",
        ),
    )

    fun sampleNotifications(): List<NotificationItem> = listOf(
        NotificationItem(
            id = "rev-nf-1",
            targetRole = "Principal",
            title = "App Review Sandbox Session Active",
            detail = "All SARASWATI School OS modules, Smart Campus 10x Tools, and ERP reports are ready for inspection.",
            category = "academic",
            unread = true,
            targetView = "dashboard",
            time = todayDisplay(),
        ),
    )

    fun sampleSessions(): List<AcademicSessionRecord> = listOf(
        AcademicSessionRecord("rev-ses-1", "Session 2025-26", "2025-26", isCurrent = false, isArchived = false),
        AcademicSessionRecord("rev-ses-2", "Session 2026-27", "2026-27", isCurrent = true, isArchived = false),
    )
}
