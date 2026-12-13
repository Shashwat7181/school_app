package com.example.utils

import com.example.model.*
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class BroadcastCategory(val label: String) {
    FEE_REMINDER("Fee Reminder"),
    ATTENDANCE_ALERT("Low Attendance (<75%)"),
    MERIT_PRAISE("Topper Appreciation"),
    GENERAL_CIRCULAR("General Circular"),
}

data class BilingualBroadcastMessage(
    val title: String,
    val englishText: String,
    val hindiText: String,
    val combinedShareText: String,
    val targetCount: Int,
)

data class PtmSlotEntry(
    val slotNo: Int,
    val timeWindow: String,
    val studentName: String,
    val rollNo: String,
    val parentName: String,
    val mobile: String,
    val focusTopic: String,
)

data class MarksWhatIfSimulation(
    val baselinePct: Double,
    val simulatedPct: Double,
    val baselineGrade: String,
    val simulatedGrade: String,
    val baselineCgpa: Double,
    val simulatedCgpa: Double,
    val deltaPct: Double,
)

data class LiveCampusBellState(
    val periodTitle: String,
    val subtitle: String,
    val timeRange: String,
    val minutesLeft: Int,
    val progressFraction: Float,
    val nextUpLabel: String,
    val inSession: Boolean,
)

data class ScholarshipCandidate(
    val student: StudentRecord,
    val examPct: Double,
    val attendancePct: Double,
    val tierTitle: String,
    val waiverPct: Int,
    val estimatedAnnualReliefInr: Int,
    val reason: String,
)

data class ClassTopperMerit(
    val rank: Int,
    val medalLabel: String,
    val studentName: String,
    val rollNo: String,
    val className: String,
    val percentage: Double,
    val grade: String,
    val certificateShareText: String,
)

data class SanskarQuizQuestion(
    val id: String,
    val category: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

data class RemedialStudyTask(
    val priority: String,
    val subject: String,
    val chapterTitle: String,
    val status: String,
    val recommendedMinutes: Int,
    val actionNote: String,
)

data class DigitalGatePass(
    val passCode: String,
    val studentName: String,
    val classSection: String,
    val rollNo: String,
    val reasonType: String,
    val guardianPickup: String,
    val validUntil: String,
    val issuedBy: String,
    val shareSlipText: String,
)

data class CampusSafetyCheckItem(
    val id: String,
    val area: String,
    val requirement: String,
    val weight: Int,
    val checked: Boolean,
)

object SmartCampusToolsEngine {

    // 1. Bilingual WhatsApp / SMS Parent Broadcast Drafter
    fun buildBilingualBroadcast(
        category: BroadcastCategory,
        students: List<StudentRecord>,
        customHeadline: String,
    ): BilingualBroadcastMessage {
        val cleanHeadline = customHeadline.trim().ifBlank { category.label }
        return when (category) {
            BroadcastCategory.FEE_REMINDER -> {
                val pending = students.filter { it.feePendingAmount > 0 }
                val totalDue = pending.sumOf { it.feePendingAmount }
                val en = "Dear Parent, gentle reminder from ${SchoolConstants.SCHOOL_NAME}: Pending fee dues (${pending.size} active accounts, total ₹$totalDue) are open for online UPI / cash clearance at the school counter."
                val hi = "प्रिय अभिभावक, ${SchoolConstants.SCHOOL_NAME} की ओर से विनम्र अनुरोध है कि कृपया अपने पाल्य का बकाया विद्यालय शुल्क शीघ्र जमा करें (UPI / विद्यालय कार्यालय)।"
                BilingualBroadcastMessage(
                    title = "Fee Reminder (${pending.size} Parents)",
                    englishText = en,
                    hindiText = hi,
                    combinedShareText = "$en\n\n$hi",
                    targetCount = pending.size,
                )
            }
            BroadcastCategory.ATTENDANCE_ALERT -> {
                val lowAtt = students.filter { it.attendancePct < 75.0 }
                val en = "Attendance Alert (${SchoolConstants.SCHOOL_NAME}): ${lowAtt.size} students are currently below 75% CBSE minimum attendance. Regular presence is mandatory for Board Exam eligibility."
                val hi = "उपस्थिति सूचना: CBSE बोर्ड परीक्षा हेतु कम से कम 75% उपस्थिति अनिवार्य है। कृपया अपने पाल्य को नियमित विद्यालय भेजें।"
                BilingualBroadcastMessage(
                    title = "Low Attendance Outreach (${lowAtt.size})",
                    englishText = en,
                    hindiText = hi,
                    combinedShareText = "$en\n\n$hi",
                    targetCount = lowAtt.size,
                )
            }
            BroadcastCategory.MERIT_PRAISE -> {
                val toppers = students.filter { it.lastExamPct >= 85.0 }
                val en = "Congratulations from ${SchoolConstants.SCHOOL_NAME}! Our ${toppers.size} bright scholars have achieved 85%+ distinction. स्वयमेव मृगेन्द्रता!"
                val hi = "हार्दिक बधाई! सरस्वती शिशु विद्या मन्दिर के होनहार विद्यार्थियों ने 85%+ अंक प्राप्त कर विद्यालय का गौरव बढ़ाया है।"
                BilingualBroadcastMessage(
                    title = "Merit Appreciation (${toppers.size} Scholars)",
                    englishText = en,
                    hindiText = hi,
                    combinedShareText = "$en\n\n$hi",
                    targetCount = toppers.size,
                )
            }
            BroadcastCategory.GENERAL_CIRCULAR -> {
                val en = "${SchoolConstants.SCHOOL_NAME} Notice: $cleanHeadline. Kindly note the updated schedule in the SARASWATI Portal."
                val hi = "${SchoolConstants.SCHOOL_NAME} सूचना: $cleanHeadline। विस्तृत विवरण सरस्वती ऐप पर देखें।"
                BilingualBroadcastMessage(
                    title = "Campus Circular (${students.size} Families)",
                    englishText = en,
                    hindiText = hi,
                    combinedShareText = "$en\n\n$hi",
                    targetCount = students.size,
                )
            }
        }
    }

    // 2. Conflict-Free Smart PTM Slot Scheduler
    fun generatePtmSchedule(
        students: List<StudentRecord>,
        startHour: Int = 9,
        startMinute: Int = 0,
        slotDurationMin: Int = 10,
        includeTeaBreakAfterSlot: Int = 6,
    ): List<PtmSlotEntry> {
        val sorted = students.sortedBy { it.rollNo.toIntOrNull() ?: 999 }
        var curMinutes = startHour.coerceIn(7, 16) * 60 + startMinute.coerceIn(0, 59)
        val dur = slotDurationMin.coerceIn(5, 30)
        return sorted.mapIndexed { idx, stu ->
            if (idx > 0 && includeTeaBreakAfterSlot > 0 && idx % includeTeaBreakAfterSlot == 0) {
                curMinutes += 15 // 15 min tea/teacher break
            }
            val startH = curMinutes / 60
            val startM = curMinutes % 60
            val endTotal = curMinutes + dur
            val endH = endTotal / 60
            val endM = endTotal % 60
            curMinutes = endTotal
            val focus = when {
                stu.attendancePct < 75.0 -> "Attendance Review (${stu.attendancePct.roundToInt()}%)"
                stu.feePendingAmount > 0 -> "Fee Clearance (₹${stu.feePendingAmount}) & Progress"
                stu.lastExamPct >= 85.0 -> "Merit Excellence & Olympiad Prep"
                else -> "Holistic Term Progress & Homework"
            }
            PtmSlotEntry(
                slotNo = idx + 1,
                timeWindow = String.format(Locale.US, "%02d:%02d – %02d:%02d", startH, startM, endH, endM),
                studentName = stu.name,
                rollNo = stu.rollNo,
                parentName = stu.guardianName.ifBlank { stu.fatherName.ifBlank { "Parent" } },
                mobile = stu.mobile,
                focusTopic = focus,
            )
        }
    }

    private fun gradeForPct(pct: Double): String =
        AcademicLogic.calculateMarksSummary(pct, 0.0, 100, 0).grade

    // 3. Board Exam "What-If" Marks & CGPA Simulator
    fun simulateWhatIfMarks(
        marksRows: List<MarksEntryRow>,
        bonusMarksPerSubject: Double,
    ): MarksWhatIfSimulation {
        if (marksRows.isEmpty()) {
            val simPct = (72.0 + bonusMarksPerSubject).coerceIn(0.0, 100.0)
            return MarksWhatIfSimulation(
                baselinePct = 72.0,
                simulatedPct = simPct,
                baselineGrade = gradeForPct(72.0),
                simulatedGrade = gradeForPct(simPct),
                baselineCgpa = 7.6,
                simulatedCgpa = ((simPct / 9.5).coerceAtMost(10.0) * 10.0).roundToInt() / 10.0,
                deltaPct = ((simPct - 72.0) * 10.0).roundToInt() / 10.0,
            )
        }
        val baseTotal = marksRows.sumOf { it.theoryMarks + it.practicalMarks }
        val maxTotal = marksRows.sumOf { (it.maxTheory + it.maxPractical).toDouble() }.coerceAtLeast(1.0)
        val simTotal = marksRows.sumOf { row ->
            val rowMax = (row.maxTheory + row.maxPractical).toDouble()
            (row.theoryMarks + row.practicalMarks + bonusMarksPerSubject).coerceIn(0.0, rowMax)
        }
        val basePct = ((baseTotal / maxTotal) * 1000.0).roundToInt() / 10.0
        val simPct = ((simTotal / maxTotal) * 1000.0).roundToInt() / 10.0
        val baseCgpa = ((basePct / 9.5).coerceIn(0.0, 10.0) * 10.0).roundToInt() / 10.0
        val simCgpa = ((simPct / 9.5).coerceIn(0.0, 10.0) * 10.0).roundToInt() / 10.0
        return MarksWhatIfSimulation(
            baselinePct = basePct,
            simulatedPct = simPct,
            baselineGrade = gradeForPct(basePct),
            simulatedGrade = gradeForPct(simPct),
            baselineCgpa = baseCgpa,
            simulatedCgpa = simCgpa,
            deltaPct = ((simPct - basePct) * 10.0).roundToInt() / 10.0,
        )
    }

    // 4. Live Campus Bell & Period Countdown Ticker
    private data class BellBlock(val title: String, val sub: String, val startMin: Int, val endMin: Int)

    private val STANDARD_BELL_SCHEDULE = listOf(
        BellBlock("Prarthana & Morning Assembly", "Gayatri Mantra · Suvichar · Word of the Day", 7 * 60 + 45, 8 * 60 + 10),
        BellBlock("Period 1", "Core Subject Instruction", 8 * 60 + 10, 8 * 60 + 55),
        BellBlock("Period 2", "Language & Literature", 8 * 60 + 55, 9 * 60 + 40),
        BellBlock("Period 3", "Science / Mathematics", 9 * 60 + 40, 10 * 60 + 25),
        BellBlock("Madhyahna Bhojan (Recess)", "Bhojan Mantra · Lunch Break", 10 * 60 + 25, 10 * 60 + 50),
        BellBlock("Period 4", "Social Studies / Sanskrit", 10 * 60 + 50, 11 * 60 + 35),
        BellBlock("Period 5", "Computer / Lab Practical", 11 * 60 + 35, 12 * 60 + 20),
        BellBlock("Period 6 & Shanti Path", "Revision & Closing Assembly", 12 * 60 + 20, 13 * 60 + 5),
    )

    fun computeLiveCampusBell(hourOfDay: Int, minuteOfHour: Int, timetableHints: List<TimetableSlotRecord> = emptyList()): LiveCampusBellState {
        val nowMin = hourOfDay * 60 + minuteOfHour
        val activeIdx = STANDARD_BELL_SCHEDULE.indexOfFirst { nowMin in it.startMin until it.endMin }
        if (activeIdx >= 0) {
            val blk = STANDARD_BELL_SCHEDULE[activeIdx]
            val periodNo = Regex("Period (\\d+)").find(blk.title)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val slotHint = if (periodNo != null) timetableHints.firstOrNull { it.periodNumber == periodNo } else null
            val displaySub = if (slotHint != null) "${slotHint.subject} · ${slotHint.teacherName} (${slotHint.className})" else blk.sub
            val totalDur = (blk.endMin - blk.startMin).coerceAtLeast(1)
            val elapsed = (nowMin - blk.startMin).coerceIn(0, totalDur)
            val left = (blk.endMin - nowMin).coerceAtLeast(0)
            val next = STANDARD_BELL_SCHEDULE.getOrNull(activeIdx + 1)
            return LiveCampusBellState(
                periodTitle = blk.title,
                subtitle = displaySub,
                timeRange = "${fmtMin(blk.startMin)} – ${fmtMin(blk.endMin)}",
                minutesLeft = left,
                progressFraction = (elapsed.toFloat() / totalDur.toFloat()).coerceIn(0.05f, 1f),
                nextUpLabel = next?.let { "Next: ${it.title} (${fmtMin(it.startMin)})" } ?: "Dispersal after Shanti Path",
                inSession = true,
            )
        }
        val beforeFirst = nowMin < STANDARD_BELL_SCHEDULE.first().startMin
        return LiveCampusBellState(
            periodTitle = if (beforeFirst) "Pre-Assembly Arrival" else "After-School / Homework Hours",
            subtitle = if (beforeFirst) "Morning Assembly starts at 07:45 AM" else "Campus closed for regular classes · Next assembly 07:45 AM",
            timeRange = "07:45 – 13:05 IST",
            minutesLeft = if (beforeFirst) STANDARD_BELL_SCHEDULE.first().startMin - nowMin else 0,
            progressFraction = if (beforeFirst) 0.15f else 1f,
            nextUpLabel = "07:45 AM · Prarthana & Suvichar",
            inSession = false,
        )
    }

    private fun fmtMin(totalMin: Int): String = String.format(Locale.US, "%02d:%02d", totalMin / 60, totalMin % 60)

    // 5. Scholarship & Fee Concession Eligibility Scanner
    fun scanScholarshipEligibility(
        students: List<StudentRecord>,
        marksRows: List<MarksEntryRow>,
        feeAccounts: List<StudentFeeAccount>,
        meritThresholdPct: Double = 85.0,
    ): List<ScholarshipCandidate> {
        val marksByStu = marksRows.groupBy { it.studentId }
        val acctByStu = feeAccounts.associateBy { it.studentId }
        return students.mapNotNull { stu ->
            val rows = marksByStu[stu.id].orEmpty()
            val examPct = if (rows.isNotEmpty()) {
                val obt = rows.sumOf { it.theoryMarks + it.practicalMarks }
                val max = rows.sumOf { (it.maxTheory + it.maxPractical).toDouble() }.coerceAtLeast(1.0)
                ((obt / max) * 1000.0).roundToInt() / 10.0
            } else stu.lastExamPct

            val annualFee = acctByStu[stu.id]?.totalAnnualFee ?: 18000
            when {
                examPct >= 92.0 && stu.attendancePct >= 90.0 -> ScholarshipCandidate(
                    student = stu,
                    examPct = examPct,
                    attendancePct = stu.attendancePct,
                    tierTitle = "Saraswati Pratibha Samman",
                    waiverPct = 50,
                    estimatedAnnualReliefInr = (annualFee * 0.50).roundToInt(),
                    reason = "Merit ${examPct}% + Attendance ${stu.attendancePct.roundToInt()}%",
                )
                examPct >= meritThresholdPct && stu.attendancePct >= 82.0 -> ScholarshipCandidate(
                    student = stu,
                    examPct = examPct,
                    attendancePct = stu.attendancePct,
                    tierTitle = "Vidya Bharti Merit Grant",
                    waiverPct = 25,
                    estimatedAnnualReliefInr = (annualFee * 0.25).roundToInt(),
                    reason = "Merit ${examPct}% above ${meritThresholdPct.toInt()}% cutoff",
                )
                stu.feePendingAmount >= 6000 && stu.attendancePct >= 88.0 -> ScholarshipCandidate(
                    student = stu,
                    examPct = examPct,
                    attendancePct = stu.attendancePct,
                    tierTitle = "Swavalamban Fee Support",
                    waiverPct = 20,
                    estimatedAnnualReliefInr = (annualFee * 0.20).roundToInt(),
                    reason = "High attendance (${stu.attendancePct.roundToInt()}%) + Fee balance ₹${stu.feePendingAmount}",
                )
                else -> null
            }
        }.sortedByDescending { it.waiverPct * 100 + it.examPct }
    }

    // 6. Class Toppers & Instant Merit Certificate Generator
    fun computeClassToppers(
        students: List<StudentRecord>,
        marksRows: List<MarksEntryRow>,
        classFilter: String = "All",
    ): List<ClassTopperMerit> {
        val filtered = if (classFilter == "All") students else students.filter { it.className == classFilter }
        val marksByStu = marksRows.groupBy { it.studentId }
        val scored = filtered.mapNotNull { stu ->
            val rows = marksByStu[stu.id].orEmpty()
            val pct = if (rows.isNotEmpty()) {
                val obt = rows.sumOf { it.theoryMarks + it.practicalMarks }
                val max = rows.sumOf { (it.maxTheory + it.maxPractical).toDouble() }.coerceAtLeast(1.0)
                ((obt / max) * 1000.0).roundToInt() / 10.0
            } else stu.lastExamPct
            if (pct <= 0.0) null else Triple(stu, pct, gradeForPct(pct))
        }.sortedByDescending { it.second }.take(5)

        return scored.mapIndexed { idx, (stu, pct, grade) ->
            val rank = idx + 1
            val medal = when (rank) {
                1 -> "Gold Scholar"
                2 -> "Silver Scholar"
                3 -> "Bronze Scholar"
                else -> "Merit Honour"
            }
            val certText = "CERTIFICATE OF MERIT · ${SchoolConstants.SCHOOL_NAME}\n" +
                "Awarded to ${stu.name} (${stu.className}-${stu.section}, Roll ${stu.rollNo}) " +
                "for securing Rank #$rank ($medal) with $pct% (Grade $grade).\n" +
                "\"${SchoolConstants.MOTTO}\" — Principal, ${SchoolConstants.CITY}"
            ClassTopperMerit(rank, medal, stu.name, stu.rollNo, "${stu.className}-${stu.section}", pct, grade, certText)
        }
    }

    // 7. Daily Sanskar, Heritage & CBSE STEM Quiz Bank
    val DAILY_QUIZ_BANK: List<SanskarQuizQuestion> = listOf(
        SanskarQuizQuestion(
            id = "q1",
            category = "Sanskrit & Motto",
            question = "What does the Vidya Bharati motto 'स्वयमेव मृगेन्द्रता' signify?",
            options = listOf(
                "One earns leadership by noble deeds & courage",
                "Only kings attend ancient universities",
                "Wealth is greater than wisdom",
                "Silence is superior to action",
            ),
            correctIndex = 0,
            explanation = "Like the lion earns sovereignty through strength and character rather than coronation, true leadership comes from merit and virtue.",
        ),
        SanskarQuizQuestion(
            id = "q2",
            category = "CBSE Science",
            question = "Which gas keeps the daytime sky blue through Rayleigh scattering and also supports plant photosynthesis indirectly via ozone shielding?",
            options = listOf("Argon", "Nitrogen & Oxygen Atmosphere", "Carbon Monoxide", "Neon"),
            correctIndex = 1,
            explanation = "Short-wavelength blue light scatters strongly off Nitrogen (78%) and Oxygen (21%) molecules in Earth's atmosphere.",
        ),
        SanskarQuizQuestion(
            id = "q3",
            category = "Vedic Mathematics",
            question = "Using 'Ekadhikena Purvena' sutra, what is 85² quickly computed in the mind?",
            options = listOf("6425", "7225", "8125", "7025"),
            correctIndex = 1,
            explanation = "8 × (8 + 1) = 72 followed by 5² = 25 → 7225!",
        ),
        SanskarQuizQuestion(
            id = "q4",
            category = "NEP 2020 & Civics",
            question = "Under CBSE NEP 2020's 5+3+3+4 curricular structure, Classes 9–12 belong to which stage?",
            options = listOf("Foundational", "Preparatory", "Middle", "Secondary Stage"),
            correctIndex = 3,
            explanation = "Foundational (3–8 yrs), Preparatory (Classes 3–5), Middle (Classes 6–8), and Secondary (Classes 9–12).",
        ),
        SanskarQuizQuestion(
            id = "q5",
            category = "Indian Knowledge",
            question = "Which ancient Indian mathematician authored 'Aryabhatiya' at age 23 and approximated π cleanly as 3.1416?",
            options = listOf("Aryabhata", "Varahamihira", "Charaka", "Panini"),
            correctIndex = 0,
            explanation = "Aryabhata (476 CE) in Kusumapura explained place-value zero, trigonometry (jya), and planetary rotation.",
        ),
    )

    // 8. Weak-Topic Remedial Booster & Exam Study Planner
    fun buildRemedialStudyPlan(
        syllabusTopics: List<SyllabusTopicRecord>,
        marksRows: List<MarksEntryRow>,
    ): List<RemedialStudyTask> {
        val avgBySubject = marksRows.groupBy { it.subject.lowercase() }.mapValues { (_, list) ->
            val obt = list.sumOf { it.theoryMarks + it.practicalMarks }
            val max = list.sumOf { (it.maxTheory + it.maxPractical).toDouble() }.coerceAtLeast(1.0)
            (obt / max) * 100.0
        }
        val pendingTopics = syllabusTopics.filter { it.status != "Completed" }
        val sourceList = if (pendingTopics.isNotEmpty()) pendingTopics else syllabusTopics
        return sourceList.map { topic ->
            val subjScore = avgBySubject[topic.subject.lowercase()] ?: 72.0
            val priority = when {
                subjScore < 60.0 || topic.status == "Pending" -> "High Priority"
                subjScore < 78.0 -> "Medium"
                else -> "Revision"
            }
            val mins = when (priority) {
                "High Priority" -> 45
                "Medium" -> 30
                else -> 20
            }
            val note = if (subjScore < 65.0) {
                "Subj avg ${subjScore.roundToInt()}% — solve NCERT examples + 5 past CBSE questions"
            } else {
                "Target by ${topic.targetDate.ifBlank { "this week" }} — quick summary & flashcard drill"
            }
            RemedialStudyTask(priority, topic.subject, "Ch.${topic.chapterNo}: ${topic.chapterTitle}", topic.status, mins, note)
        }.sortedBy {
            when (it.priority) {
                "High Priority" -> 0
                "Medium" -> 1
                else -> 2
            }
        }
    }

    // 9. Digital Gate Pass & Early Pickup Slip Generator
    fun generateGatePass(
        student: StudentRecord,
        reasonType: String,
        guardianPickup: String,
        validUntil: String,
        issuedBy: String,
    ): DigitalGatePass {
        val seed = abs((student.admissionNo + reasonType + System.currentTimeMillis()).hashCode()) % 9000 + 1000
        val code = "SSVM-GP-$seed"
        val classSec = "${student.className}-${student.section}"
        val guardian = guardianPickup.ifBlank { student.guardianName.ifBlank { "Parent / Authorized Guardian" } }
        val slip = """
            |DIGITAL GATE PASS · $code
            |${SchoolConstants.SCHOOL_NAME} (${SchoolConstants.CITY})
            |Student: ${student.name} ($classSec · Roll ${student.rollNo})
            |Reason: $reasonType
            |Pickup Guardian: $guardian (${student.mobile})
            |Valid Until: $validUntil
            |Authorized By: $issuedBy
        """.trimMargin()
        return DigitalGatePass(code, student.name, classSec, student.rollNo, reasonType, guardian, validUntil, issuedBy, slip)
    }

    // 10. CBSE Safe-Campus Readiness Checklist
    val DEFAULT_SAFETY_CHECKS: List<CampusSafetyCheckItem> = listOf(
        CampusSafetyCheckItem("sc1", "Transport & Bus", "Bus first-aid box, speed governor & attendant log verified", 15, true),
        CampusSafetyCheckItem("sc2", "Drinking Water", "RO water TDS & clean tank sanitation checked", 15, true),
        CampusSafetyCheckItem("sc3", "Fire & Lab Safety", "Fire extinguishers pressure green in Science Lab & corridor", 15, true),
        CampusSafetyCheckItem("sc4", "CCTV & Gate Security", "Main gate visitor register & CCTV NVR recording active", 15, true),
        CampusSafetyCheckItem("sc5", "Sick Bay & Medical", "Infirmary kit & emergency parent contact sync ready", 10, true),
        CampusSafetyCheckItem("sc6", "Sanitation & Washrooms", "Hygiene & soap dispensers verified before Assembly", 10, false),
        CampusSafetyCheckItem("sc7", "Attendance Lock", "Morning 1st period absent parent alert SMS queued", 10, false),
        CampusSafetyCheckItem("sc8", "Electric & Earthing", "MCB panels & smart-board surge protectors inspected", 10, true),
    )

    fun computeSafetyComplianceScore(items: List<CampusSafetyCheckItem>): Int {
        val totalW = items.sumOf { it.weight }.coerceAtLeast(1)
        val passedW = items.filter { it.checked }.sumOf { it.weight }
        return ((passedW * 100.0) / totalW).roundToInt().coerceIn(0, 100)
    }
}
