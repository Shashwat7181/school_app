package com.example.utils

import com.example.model.*
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

data class AttendanceRecoveryResult(
    val currentPct: Double,
    val targetPct: Double,
    val isEligibleNow: Boolean,
    val consecutiveDaysNeeded: Int,
    val maxMissableFutureDays: Int,
    val guidanceText: String,
)

data class NepHolisticReport(
    val studentName: String,
    val stageName: String,
    val academicScore: Double,
    val attendanceScore: Double,
    val coScholasticScore: Int,
    val compositeScore: Double,
    val hpcGrade: String,
    val shareSummary: String,
)

data class StreamMatchOption(
    val streamName: String,
    val subjectsCombo: String,
    val matchPct: Int,
    val careerHint: String,
)

data class Cbse80Plus20Status(
    val subject: String,
    val theory: Double,
    val internal: Double,
    val total: Double,
    val grade: String,
    val isPassing: Boolean,
    val note: String,
)

data class FeeInstallmentRow(
    val label: String,
    val dueWindow: String,
    val amountInr: Int,
)

data class SiblingConcessionSummary(
    val grossAnnualFee: Int,
    val discountPct: Int,
    val savingsInr: Int,
    val netAnnualPayable: Int,
    val ruleApplied: String,
)

data class DefaulterBucketSummary(
    val tierTitle: String,
    val count: Int,
    val totalDueInr: Int,
    val reminderTemplate: String,
    val sampleNames: List<String>,
)

data class LibraryIssueItem(
    val id: String,
    val bookTitle: String,
    val studentName: String,
    val classSection: String,
    val daysOverdue: Int,
    val returned: Boolean = false,
)

data class LostFoundEntry(
    val id: String,
    val itemName: String,
    val location: String,
    val status: String, // Found / Claimed
    val reportedBy: String,
)

data class VisitorPassRecord(
    val tokenCode: String,
    val visitorName: String,
    val purpose: String,
    val hostPerson: String,
    val validTime: String,
    val slipText: String,
)

data class AssemblyDutySlot(
    val day: String,
    val house: String,
    val duties: String,
    val suvicharHint: String,
)

data class LabStockItem(
    val id: String,
    val labName: String,
    val itemName: String,
    val qty: Int,
    val minRequired: Int,
)

data class RouteStopEta(
    val stopName: String,
    val pickupTime: String,
    val dropTime: String,
)

data class FreeTeacherMatch(
    val freeTeachers: List<String>,
    val busyCount: Int,
)

data class FormulaVaultEntry(
    val id: String,
    val category: String,
    val title: String,
    val expression: String,
    val note: String,
)

data class ClassVacancyRow(
    val className: String,
    val enrolled: Int,
    val capacity: Int,
    val vacant: Int,
)

data class StaffLeaveQuotaRow(
    val staffName: String,
    val role: String,
    val usedDays: Int,
    val remainingCl: Int,
)

data class DivisionSummary(
    val total: Int,
    val distinctionCount: Int,
    val firstDivCount: Int,
    val secondDivCount: Int,
    val supportCount: Int,
)

data class ParentReachMetrics(
    val totalStudents: Int,
    val validMobileCount: Int,
    val feeClearedCount: Int,
    val reachPct: Int,
)

object CampusPowerToolsEngine {

    // 11. 75% Board Attendance Recovery Calculator
    fun computeAttendanceRecovery(attendedDays: Int, totalDays: Int, targetPct: Double = 75.0): AttendanceRecoveryResult {
        val safeTotal = totalDays.coerceAtLeast(1)
        val safeAttended = attendedDays.coerceIn(0, safeTotal)
        val curPct = ((safeAttended * 1000.0) / safeTotal).roundToInt() / 10.0
        val t = (targetPct / 100.0).coerceIn(0.50, 0.95)
        if (curPct >= targetPct) {
            val maxMiss = ((safeAttended / t) - safeTotal).toInt().coerceAtLeast(0)
            return AttendanceRecoveryResult(
                currentPct = curPct,
                targetPct = targetPct,
                isEligibleNow = true,
                consecutiveDaysNeeded = 0,
                maxMissableFutureDays = maxMiss,
                guidanceText = "Eligible for CBSE Board Exams ($curPct%). Buffer of $maxMiss absence day(s).",
            )
        }
        val needed = ceil(((t * safeTotal) - safeAttended) / (1.0 - t)).toInt().coerceAtLeast(1)
        return AttendanceRecoveryResult(
            currentPct = curPct,
            targetPct = targetPct,
            isEligibleNow = false,
            consecutiveDaysNeeded = needed,
            maxMissableFutureDays = 0,
            guidanceText = "Attend $needed consecutive school days without absence to cross ${targetPct.toInt()}%.",
        )
    }

    // 12. NEP 2020 360 Holistic Progress Index
    fun computeNepHolisticIndex(
        student: StudentRecord,
        marksRows: List<MarksEntryRow>,
        coScholasticScore: Int,
    ): NepHolisticReport {
        val stuMarks = marksRows.filter { it.studentId == student.id }
        val acad = if (stuMarks.isNotEmpty()) {
            val obt = stuMarks.sumOf { it.theoryMarks + it.practicalMarks }
            val max = stuMarks.sumOf { (it.maxTheory + it.maxPractical).toDouble() }.coerceAtLeast(1.0)
            (obt / max) * 100.0
        } else student.lastExamPct.coerceIn(0.0, 100.0)
        val att = student.attendancePct.coerceIn(0.0, 100.0)
        val co = coScholasticScore.coerceIn(0, 100)
        val composite = (((acad * 0.60) + (att * 0.25) + (co * 0.15)) * 10.0).roundToInt() / 10.0
        val stage = when {
            student.className in listOf("Play Group", "Nursery", "LKG", "UKG", "Class 1", "Class 2") -> "Foundational Stage"
            student.className in listOf("Class 3", "Class 4", "Class 5") -> "Preparatory Stage"
            student.className in listOf("Class 6", "Class 7", "Class 8") -> "Middle Stage"
            else -> "Secondary Stage (NEP 5+3+3+4)"
        }
        val hpcGrade = when {
            composite >= 90.0 -> "Praveen+ (Outstanding)"
            composite >= 78.0 -> "Utkarsh (Proficient)"
            composite >= 60.0 -> "Pragati (Developing)"
            else -> "Sahyog (Guided Focus)"
        }
        val share = "NEP 2020 360° HPC · ${student.name} (${student.className}-${student.section})\n" +
            "$stage | Composite: $composite% ($hpcGrade)\nAcademics: ${acad.roundToInt()}% · Attendance: ${att.roundToInt()}% · Sanskar & Labs: $co%"
        return NepHolisticReport(student.name, stage, (acad * 10.0).roundToInt() / 10.0, (att * 10.0).roundToInt() / 10.0, co, composite, hpcGrade, share)
    }

    // 13. Class 10 -> 11 Stream & Career Matcher
    fun recommendClass11Streams(mathPct: Double, sciPct: Double, socialPct: Double, langPct: Double): List<StreamMatchOption> {
        val pcm = ((mathPct * 0.50 + sciPct * 0.40 + langPct * 0.10)).roundToInt().coerceIn(0, 100)
        val pcb = ((sciPct * 0.55 + mathPct * 0.25 + langPct * 0.20)).roundToInt().coerceIn(0, 100)
        val com = ((mathPct * 0.40 + socialPct * 0.35 + langPct * 0.25)).roundToInt().coerceIn(0, 100)
        val hum = ((socialPct * 0.50 + langPct * 0.40 + sciPct * 0.10)).roundToInt().coerceIn(0, 100)
        return listOf(
            StreamMatchOption("Science (PCM)", "Physics, Chemistry, Mathematics, Computer/Eng", pcm, "Engineering, NDA, Architecture, Data Science"),
            StreamMatchOption("Science (PCB)", "Physics, Chemistry, Biology, English", pcb, "MBBS/NEET, Pharmacy, Biotech, Nursing"),
            StreamMatchOption("Commerce", "Accountancy, Business Studies, Economics, Math/CS", com, "CA, CS, Banking, Management, FinTech"),
            StreamMatchOption("Humanities & Arts", "History, Political Science, Geography, Hindi/Sanskrit", hum, "UPSC Civil Services, Law (CLAT), Teaching, Media"),
        ).sortedByDescending { it.matchPct }
    }

    // 14. CBSE 80+20 Practical & Internal Marks Tracker
    fun evaluateCbse80Plus20(subject: String, theoryOutOf80: Double, internalOutOf20: Double): Cbse80Plus20Status {
        val t = theoryOutOf80.coerceIn(0.0, 80.0)
        val i = internalOutOf20.coerceIn(0.0, 20.0)
        val tot = ((t + i) * 10.0).roundToInt() / 10.0
        val summary = AcademicLogic.calculateMarksSummary(t, i, 80, 20)
        val passTheory = t >= 26.4
        val passTotal = tot >= 33.0
        val note = when {
            !passTheory -> "Needs ${(27.0 - t).coerceAtLeast(1.0).roundToInt()} more marks in 80-mark theory paper."
            !passTotal -> "Combined total below 33% CBSE passing bar."
            tot >= 90.0 -> "Board Distinction Zone (A1 Track)."
            else -> "Qualified · +${(tot - 33.0).roundToInt()} marks above pass threshold."
        }
        return Cbse80Plus20Status(subject, t, i, tot, summary.grade, passTheory && passTotal, note)
    }

    // 15. Smart Fee Installment & EMI Split Planner
    fun buildFeeInstallmentPlan(annualTotal: Int, transportMonthly: Int, planType: String): List<FeeInstallmentRow> {
        val total = annualTotal.coerceAtLeast(0) + (transportMonthly.coerceAtLeast(0) * 12)
        return when (planType) {
            "Monthly" -> {
                val per = (total / 12.0).roundToInt()
                listOf("Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec", "Jan", "Feb", "Mar").mapIndexed { i, m ->
                    FeeInstallmentRow("Month ${i + 1} ($m)", "By 10th $m", per)
                }
            }
            "Half-Yearly" -> {
                val half = total / 2
                listOf(
                    FeeInstallmentRow("Term 1 (Apr–Sep)", "Due April 15", half),
                    FeeInstallmentRow("Term 2 (Oct–Mar)", "Due October 15", total - half),
                )
            }
            else -> {
                val q = total / 4
                listOf(
                    FeeInstallmentRow("Q1 (Apr–Jun)", "Due April 15", q),
                    FeeInstallmentRow("Q2 (Jul–Sep)", "Due July 15", q),
                    FeeInstallmentRow("Q3 (Oct–Dec)", "Due October 15", q),
                    FeeInstallmentRow("Q4 (Jan–Mar)", "Due January 15", total - q * 3),
                )
            }
        }
    }

    // 16. Sibling & Staff Concession Calculator
    fun calculateSiblingConcession(baseAnnualFee: Int, childCount: Int, isStaffWard: Boolean): SiblingConcessionSummary {
        val gross = baseAnnualFee.coerceAtLeast(0) * childCount.coerceIn(1, 5)
        val discPct = when {
            isStaffWard -> 50
            childCount >= 3 -> 25
            childCount == 2 -> 10
            else -> 0
        }
        val savings = ((gross * discPct) / 100.0).roundToInt()
        val rule = when {
            isStaffWard -> "Acharya / Staff Ward Welfare Concession (50%)"
            childCount >= 3 -> "3+ Siblings Family Support Concession (25%)"
            childCount == 2 -> "2nd Sibling Tuition Relief (10%)"
            else -> "Standard Fee Slab (No Sibling Discount)"
        }
        return SiblingConcessionSummary(gross, discPct, savings, gross - savings, rule)
    }

    // 17. Fee Defaulter Escalation Ladder
    fun segmentFeeDefaulters(students: List<StudentRecord>): List<DefaulterBucketSummary> {
        val pending = students.filter { it.feePendingAmount > 0 }
        val gentle = pending.filter { it.feePendingAmount < 2500 }
        val formal = pending.filter { it.feePendingAmount in 2500 until 5000 }
        val principal = pending.filter { it.feePendingAmount >= 5000 }
        return listOf(
            DefaulterBucketSummary(
                "Level 1 · Gentle Reminder (< ₹2,500)",
                gentle.size,
                gentle.sumOf { it.feePendingAmount },
                "Namaste Parent, kind reminder to clear pending school fee dues via UPI or office counter.",
                gentle.take(4).map { "${it.name} (₹${it.feePendingAmount})" },
            ),
            DefaulterBucketSummary(
                "Level 2 · Office Notice (₹2,500 – ₹4,999)",
                formal.size,
                formal.sumOf { it.feePendingAmount },
                "Important Fee Notice from ${SchoolConstants.SCHOOL_NAME}: Please clear pending balance before term exam admit card release.",
                formal.take(4).map { "${it.name} (₹${it.feePendingAmount})" },
            ),
            DefaulterBucketSummary(
                "Level 3 · Principal Desk Call (₹5,000+)",
                principal.size,
                principal.sumOf { it.feePendingAmount },
                "Urgent Office Request: Kindly contact Principal Office regarding long-pending fee installment clearance.",
                principal.take(4).map { "${it.name} (₹${it.feePendingAmount})" },
            ),
        )
    }

    // 18. Library Book Issue & Fine Calculator
    val DEFAULT_LIBRARY_ISSUES = listOf(
        LibraryIssueItem("lib-1", "NCERT Vigyan Class 10", "Aarav Mishra", "Class 10-A", 0, false),
        LibraryIssueItem("lib-2", "RD Sharma Mathematics", "Vivaan Verma", "Class 10-A", 4, false),
        LibraryIssueItem("lib-3", "Sanskrit Vyakaran Kaumudi", "Kavya Srivastava", "Class 8-A", 2, false),
    )

    fun computeLibraryFine(daysOverdue: Int, dailyRateInr: Int = 2): Int =
        daysOverdue.coerceAtLeast(0) * dailyRateInr.coerceAtLeast(1)

    // 19. Lost & Found Register
    val DEFAULT_LOST_FOUND = listOf(
        LostFoundEntry("lf-1", "Maroon School Blazer (Size 32)", "Assembly Ground", "Found", "Sports Teacher"),
        LostFoundEntry("lf-2", "Steel Water Bottle (Blue Cap)", "Class 8-A Bench", "Found", "Monitor"),
        LostFoundEntry("lf-3", "Geometry Box + Compass", "Science Lab 1", "Claimed", "Lab Assistant"),
    )

    // 20. Visitor Gate Token Pass Generator
    fun generateVisitorToken(visitorName: String, purpose: String, hostPerson: String, validTime: String): VisitorPassRecord {
        val code = "SSVM-VP-${abs((visitorName + purpose + System.currentTimeMillis()).hashCode()) % 9000 + 1000}"
        val cleanVisitor = visitorName.trim().ifBlank { "Parent / Guardian" }
        val cleanHost = hostPerson.trim().ifBlank { "Principal Office" }
        val slip = "VISITOR GATE PASS $code\n${SchoolConstants.SCHOOL_NAME}\nVisitor: $cleanVisitor\nPurpose: $purpose\nTo Meet: $cleanHost\nValid: $validTime"
        return VisitorPassRecord(code, cleanVisitor, purpose, cleanHost, validTime, slip)
    }

    // 21. Morning Assembly & House Duty Roster
    fun buildWeeklyAssemblyRoster(): List<AssemblyDutySlot> = listOf(
        AssemblyDutySlot("Monday", "Nalanda House", "Saraswati Vandana, Hindi News & Yoga", "विद्या ददाति विनयम्।"),
        AssemblyDutySlot("Tuesday", "Takshashila House", "Gayatri Mantra, English Word & Science Fact", "सत्यमेव जयते नानृतम्।"),
        AssemblyDutySlot("Wednesday", "Vikramshila House", "Sanskrit Shloka, Vedic Math & Uniform Check", "अभ्यास से असाध्य भी साध्य होता है।"),
        AssemblyDutySlot("Thursday", "Ujjaini House", "Guru Vandana, Moral Story & Cleanliness Pledge", "परिश्रम ही सफलता की कुंजी है।"),
        AssemblyDutySlot("Friday", "Nalanda + Takshashila", "National Anthem, Quiz Recap & Fitness Drill", "स्वस्थ शरीर में ही स्वस्थ मन रहता है।"),
        AssemblyDutySlot("Saturday", "All Houses Joint", "Patriotic Song, Topper Shoutout & Shanti Path", "स्वयमेव मृगेन्द्रता!"),
    )

    // 22. Science & Computer Lab Stock Monitor
    val DEFAULT_LAB_STOCK = listOf(
        LabStockItem("lab-1", "Physics Lab", "Optical Bench & Convex Lenses", 14, 10),
        LabStockItem("lab-2", "Chemistry Lab", "Titration Burettes (50ml)", 6, 12),
        LabStockItem("lab-3", "Biology Lab", "Compound Microscopes", 9, 8),
        LabStockItem("lab-4", "Computer Lab", "Student Workstations (UPS Ready)", 22, 20),
        LabStockItem("lab-5", "Chemistry Lab", "Litmus & pH Indicator Strips", 4, 15),
    )

    // 23. Bus Route Stop-wise ETA & Fee Estimator
    fun estimateRouteStopsEta(route: TransportRouteRecord, startHour: Int = 7, startMin: Int = 10): List<RouteStopEta> {
        val stops = route.pickupStops.ifEmpty { listOf("Main Crossing", "Bazar Chowk", "Main Campus") }
        return stops.mapIndexed { idx, stop ->
            val m = startHour * 60 + startMin + idx * 9
            val d = 14 * 60 + 10 + idx * 9
            val pStr = String.format("%02d:%02d AM", m / 60, m % 60)
            val dStr = String.format("%02d:%02d PM", (d / 60).let { if (it > 12) it - 12 else it }, d % 60)
            RouteStopEta(stop, pStr, dStr)
        }
    }

    // 24. Teacher Workload & Free-Period Proxy Finder
    fun findFreeTeachers(
        timetables: List<TimetableSlotRecord>,
        profiles: List<UserProfileRecord>,
        day: String,
        periodNo: Int,
    ): FreeTeacherMatch {
        val teachers = profiles.filter { it.role == UserRole.TEACHER }.map { it.fullName }.ifEmpty {
            timetables.map { it.teacherName }.distinct()
        }
        val busy = timetables.filter { it.dayOfWeek.equals(day, true) && it.periodNumber == periodNo }
            .map { it.teacherName.lowercase() }.toSet()
        val free = teachers.filter { it.lowercase() !in busy }
        return FreeTeacherMatch(freeTeachers = free, busyCount = busy.size)
    }

    // 25. Pomodoro Study Presets
    val POMODORO_PRESETS = listOf(
        "25m Deep Focus" to 25 * 60,
        "45m Board Drill" to 45 * 60,
        "15m Quick Sprint" to 15 * 60,
        "5m Short Break" to 5 * 60,
    )

    // 26. NCERT Formula & Sanskrit Shloka Vault
    val FORMULA_SHLOKA_VAULT = listOf(
        FormulaVaultEntry("fv-1", "Mathematics", "Quadratic Formula", "x = (-b ± √(b² - 4ac)) / 2a", "Discriminant D = b² - 4ac decides real roots"),
        FormulaVaultEntry("fv-2", "Physics", "Lens & Mirror Formula", "1/f = 1/v - 1/u (Lens) | 1/f = 1/v + 1/u (Mirror)", "Use New Cartesian sign convention"),
        FormulaVaultEntry("fv-3", "Chemistry", "Molarity & Ideal Gas", "M = n / V(L)   |   PV = nRT", "R = 0.0821 L·atm·mol⁻¹·K⁻¹"),
        FormulaVaultEntry("fv-4", "Physics", "Ohm's Law & Power", "V = I·R   |   P = V·I = I²R", "1 kWh = 3.6 × 10⁶ Joules"),
        FormulaVaultEntry("fv-5", "Sanskrit", "Saraswati Vandana", "या कुन्देन्दुतुषारहारधवला या शुभ्रवस्त्रावृता", "Invoking Maa Saraswati for pure intellect & wisdom"),
        FormulaVaultEntry("fv-6", "Sanskrit", "Vidya Dadati Vinayam", "विद्या ददाति विनयं विनयाद्याति पात्रताम्", "Knowledge grants humility; humility brings worthiness"),
    )

    // 27. Dual Hindi-English Circular Builder
    fun buildDualNoticeTemplate(templateType: String, effectiveDate: String, customNote: String): Pair<String, String> {
        val dt = effectiveDate.ifBlank { "Tomorrow" }
        val extra = customNote.trim()
        return when (templateType) {
            "Summer/Winter Timing" -> (
                "School Timing Circular (w.e.f. $dt): Revised school hours are 07:30 AM to 01:15 PM. Students must arrive 10 mins early in clean uniform. $extra".trim() to
                    "विद्यालय समय सूचना ($dt से लागू): विद्यालय का समय प्रातः 07:30 से दोपहर 01:15 बजे तक रहेगा। सभी विद्यार्थी स्वच्छ गणवेश में समय से पूर्व उपस्थित हों।"
                )
            "Exam Date Sheet" -> (
                "Examination Notice ($dt): Term assessments begin from $dt. Admit cards & clear fee receipts are mandatory in the exam hall. $extra".trim() to
                    "परीक्षा सूचना ($dt से): सत्र परीक्षाएं प्रारंभ हो रही हैं। परीक्षा कक्ष में प्रवेश पत्र लाना अनिवार्य है।"
                )
            "PTM Invitation" -> (
                "Parent-Teacher Samvad ($dt): Guardians are invited between 09:00 AM – 01:00 PM to review attendance, notebooks & report card. $extra".trim() to
                    "अभिभावक-आचार्य संवाद ($dt): प्रातः 09:00 से 01:00 बजे तक विद्यार्थी की प्रगति समीक्षा हेतु सादर आमंत्रण।"
                )
            else -> (
                "Holiday Notice ($dt): School remains closed on $dt. Regular classes resume the next working day. $extra".trim() to
                    "अवकाश सूचना ($dt): विद्यालय में अवकाश रहेगा। अगले कार्यदिवस पर कक्षाएं यथावत चलेंगी।"
                )
        }
    }

    // 28. House Championship Leaderboard
    val DEFAULT_HOUSE_POINTS = linkedMapOf(
        "Nalanda" to 320,
        "Takshashila" to 295,
        "Vikramshila" to 280,
        "Ujjaini" to 270,
    )

    // 29. Greeting Card Text Builder
    fun buildGreetingCardText(student: StudentRecord, occasion: String): String = when (occasion) {
        "Birthday Blessing" -> "🎉 जन्मदिन की हार्दिक शुभकामनाएँ / Happy Birthday ${student.name}!\n" +
            "May Maa Saraswati bless you (${student.className}-${student.section}) with health, wisdom & bright success. — ${SchoolConstants.SCHOOL_NAME}"
        "Star of the Week" -> "🌟 Star Scholar Award — ${student.name} (${student.className}-${student.section}, Roll ${student.rollNo})\n" +
            "Recognized for exemplary discipline, ${student.attendancePct.roundToInt()}% attendance & academic dedication! स्वयमेव मृगेन्द्रता!"
        else -> "🏆 Best Wishes for Board & Term Exams, ${student.name}!\nGive your focused best — your teachers & parents are proud of you."
    }

    // 30. Swachh Vidyalaya Green Audit
    val DEFAULT_SWACHH_CHECKS = listOf(
        CampusSafetyCheckItem("sw1", "Clean Classrooms", "All classrooms swept, dustbins lined & chalkboards wiped", 25, true),
        CampusSafetyCheckItem("sw2", "Energy & Solar Save", "Unused fans & smart-board mains switched off after dispersal", 25, true),
        CampusSafetyCheckItem("sw3", "Green Campus Plants", "Campus garden & herbal plants watered", 25, true),
        CampusSafetyCheckItem("sw4", "Zero-Plastic Zone", "Single-use plastic wrappers cleared from courtyard", 25, false),
    )

    // 31. Emergency SOS & Medical Quick Card
    val EMERGENCY_SOS_CONTACTS = listOf(
        "National Emergency Helpline" to "112",
        "Medical Ambulance" to "108",
        "Fire Brigade" to "101",
        "School Office & Principal Desk" to SchoolConstants.PHONE,
    )

    fun buildStudentMedicalSosCard(student: StudentRecord): String =
        "EMERGENCY MEDICAL CARD · ${SchoolConstants.SCHOOL_NAME}\n" +
            "Student: ${student.name} (${student.className}-${student.section}, Roll ${student.rollNo})\n" +
            "Blood Group: ${student.bloodGroup} · House: ${student.house}\n" +
            "Guardian: ${student.guardianName} · Mobile: +91 ${student.mobile}\n" +
            "Address: ${student.address.ifBlank { SchoolConstants.CITY }}"

    // 32. Class Result Division Breakdown
    fun analyzeClassDivisions(students: List<StudentRecord>, classFilter: String): DivisionSummary {
        val list = if (classFilter == "All") students else students.filter { it.className == classFilter }
        return DivisionSummary(
            total = list.size,
            distinctionCount = list.count { it.lastExamPct >= 75.0 },
            firstDivCount = list.count { it.lastExamPct in 60.0..74.99 },
            secondDivCount = list.count { it.lastExamPct in 45.0..59.99 },
            supportCount = list.count { it.lastExamPct in 0.1..44.99 },
        )
    }

    // 33. Admission Seat Vacancy Matrix
    fun computeSeatVacancies(students: List<StudentRecord>, capacityPerClass: Int = 40): List<ClassVacancyRow> {
        val grouped = students.groupBy { it.className }
        return listOf("Nursery", "LKG", "UKG", "Class 5", "Class 8", "Class 9", "Class 10", "Class 11", "Class 12").map { cls ->
            val enr = grouped[cls]?.size ?: 0
            ClassVacancyRow(cls, enr, capacityPerClass, (capacityPerClass - enr).coerceAtLeast(0))
        }
    }

    // 34. Staff Leave Quota & Balance Tracker
    fun computeStaffLeaveBalances(
        profiles: List<UserProfileRecord>,
        leaves: List<LeaveApplicationRecord>,
        annualClQuota: Int = 12,
    ): List<StaffLeaveQuotaRow> {
        val staff = profiles.filter { it.role != UserRole.STUDENT }
        return staff.map { p ->
            val used = leaves.count {
                (it.applicantEmail.equals(p.email, true) || it.applicantName.equals(p.fullName, true)) &&
                    !it.status.equals("Rejected", true)
            }
            StaffLeaveQuotaRow(p.fullName, p.shortLabelSafe(), used, (annualClQuota - used).coerceAtLeast(0))
        }
    }

    private fun UserProfileRecord.shortLabelSafe(): String = when (role) {
        UserRole.PRINCIPAL -> "Principal"
        UserRole.TEACHER -> "Teacher"
        UserRole.DESIGNER -> "Designer"
        UserRole.STUDENT -> "Student"
    }

    // 36. Homework Load Balance Detector
    fun analyzeHomeworkLoad(homework: List<HomeworkItem>): Map<String, Int> =
        homework.groupBy { it.className }.mapValues { it.value.size }

    // 37. Tamper-Proof Verification Code Generator
    fun generateVerificationHash(docType: String, rollNo: String, session: String): String {
        val raw = "$docType|${rollNo.trim()}|${session.trim()}|${SchoolConstants.SCHOOL_CODE}"
        val num = abs(raw.hashCode()) % 900000 + 100000
        val prefix = docType.take(2).uppercase()
        return "SSVM-$prefix-$num"
    }

    // 38. Bonafide / Character / Tuition Fee Certificate Drafter
    fun draftOfficialCertificate(certType: String, student: StudentRecord, feePaidTotal: Int): String = when (certType) {
        "Character Certificate" -> "CHARACTER CERTIFICATE · ${SchoolConstants.SCHOOL_NAME}\n" +
            "This certifies that ${student.name}, ward of ${student.guardianName}, Roll No. ${student.rollNo} (${student.className}-${student.section}), " +
            "bears a good moral character and disciplined conduct during ${student.academicSession}.\nAuthorized Signatory — Principal, ${SchoolConstants.CITY}"
        "Tuition Fee Statement" -> "ANNUAL FEE STATEMENT · ${SchoolConstants.SCHOOL_NAME}\n" +
            "Student: ${student.name} (${student.className}-${student.section}, Adm No ${student.admissionNo})\n" +
            "Guardian: ${student.guardianName}\nTotal Verified Fee Paid (${student.academicSession}): ₹$feePaidTotal\n" +
            "Status: ${student.feeStatus} · Issued digitally for records."
        else -> "BONAFIDE STUDENT CERTIFICATE · ${SchoolConstants.SCHOOL_NAME} (${SchoolConstants.AFFILIATION})\n" +
            "This is to certify that ${student.name}, S/o / D/o ${student.guardianName}, is a bonafide regular student of " +
            "${student.className}-${student.section} (Admission No: ${student.admissionNo}, Roll No: ${student.rollNo}) during ${student.academicSession}."
    }

    // 39. Parent Connect Reach Pulse
    fun computeParentReachPulse(students: List<StudentRecord>): ParentReachMetrics {
        val total = students.size.coerceAtLeast(1)
        val mobiles = students.count { it.mobile.filter(Char::isDigit).length >= 10 }
        val cleared = students.count { it.feePendingAmount == 0 }
        val reach = ((mobiles * 100.0) / total).roundToInt().coerceIn(0, 100)
        return ParentReachMetrics(students.size, mobiles, cleared, reach)
    }

    // 40. Principal 60-Second Executive Morning Brief
    fun buildMorningExecutiveBrief(
        students: List<StudentRecord>,
        profiles: List<UserProfileRecord>,
        attendance: List<AttendanceRecord>,
        leaves: List<LeaveApplicationRecord>,
        notices: List<NoticeItem>,
    ): String {
        val present = attendance.count { it.status.equals("Present", true) }
        val attRate = if (attendance.isNotEmpty()) "${((present * 100.0) / attendance.size).roundToInt()}%" else "Pending"
        val pendingLeaves = leaves.count { it.status.equals("Pending", true) }
        val totalDue = students.sumOf { it.feePendingAmount }
        val teachers = profiles.count { it.role == UserRole.TEACHER }
        return """
            |☀️ MORNING BRIEF · ${SchoolConstants.SCHOOL_NAME}
            |• Active Students: ${students.size} | Faculty: $teachers
            |• Attendance Snapshot: $attRate (${attendance.size} logs)
            |• Pending Leave Requests: $pendingLeaves
            |• Total Pending Fee Balance: ₹$totalDue
            |• Active Circulars: ${notices.size}
            |— Ready via SARASWATI School OS
        """.trimMargin()
    }
}
