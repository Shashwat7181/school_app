package com.example.utils

import com.example.model.*
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object ExamEngineLogic {

    data class RegisterSubjectMeta(
        val key: String,
        val englishLabel: String,
        val hindiLabel: String,
        val shortHindi: String,
        val isCoreSix: Boolean,
        val includeInReportCard: Boolean,
        val defaultMaxWritten: Double,
        val defaultMaxOral: Double,
        val defaultMaxPractical: Double,
        val displayOrder: Int,
    )

    val EXAM_TERMS: List<String> = SchoolConstants.EXAM_TERMS

    val SARASWATI_REGISTER_SUBJECTS: List<RegisterSubjectMeta> = listOf(
        RegisterSubjectMeta("Hindi", "Hindi", "हिन्दी", "हिन्दी", true, true, 70.0, 0.0, 30.0, 1),
        RegisterSubjectMeta("English", "English", "अंग्रेजी", "अंग्रेजी", true, true, 70.0, 0.0, 30.0, 2),
        RegisterSubjectMeta("Sanskrit / Drawing", "Sanskrit / Drawing", "संस्कृत / कला", "संस्कृत/कला", true, true, 70.0, 0.0, 30.0, 3),
        RegisterSubjectMeta("Mathematics", "Math", "गणित", "गणित", true, true, 70.0, 0.0, 30.0, 4),
        RegisterSubjectMeta("Social Science", "St. Science", "सामाजिक विज्ञान", "सा० वि०", true, true, 70.0, 0.0, 30.0, 5),
        RegisterSubjectMeta("Science", "Science", "विज्ञान", "विज्ञान", true, true, 70.0, 0.0, 30.0, 6),
        RegisterSubjectMeta("Computer", "Computer", "कम्प्यूटर", "कम्प्यूटर", false, true, 70.0, 0.0, 30.0, 7),
        RegisterSubjectMeta("Moral / Phy. Edu. / Music", "Moral / Phy. Edu. / Music", "नैतिक शिक्षा / शा०शि० / संगीत", "नैतिक/संगीत", false, false, 50.0, 20.0, 30.0, 8),
        RegisterSubjectMeta("Craft / Agriculture", "Craft / Agriculture", "कला / काष्ठकला / कृषि", "काष्ठ/कृषि", false, false, 50.0, 20.0, 30.0, 9),
        RegisterSubjectMeta("Physical & Yoga Edu.", "Physical & Yoga Edu.", "शारीरिक एवं योग शिक्षा", "योग/शा०शि०", false, false, 50.0, 20.0, 30.0, 10),
    )

    private val subjectByKeyLower = SARASWATI_REGISTER_SUBJECTS.associateBy { it.key.lowercase() }

    fun findSubjectRegisterMeta(subjectName: String): RegisterSubjectMeta {
        return subjectByKeyLower[subjectName.trim().lowercase()] ?: RegisterSubjectMeta(
            key = subjectName,
            englishLabel = subjectName,
            hindiLabel = subjectName,
            shortHindi = subjectName.take(12),
            isCoreSix = false,
            includeInReportCard = true,
            defaultMaxWritten = 70.0,
            defaultMaxOral = 0.0,
            defaultMaxPractical = 30.0,
            displayOrder = 99,
        )
    }

    fun normalizeRoll(raw: String?): String = raw.orEmpty().trim().trimStart('0').lowercase()

    fun isMonthlyTerm(term: String): Boolean =
        term == "First Monthly" || term == "Second Monthly" || term == "Third Monthly"

    fun getTermDefaultMax(term: String): Triple<Double, Double, Double> =
        if (isMonthlyTerm(term)) Triple(20.0, 0.0, 0.0) else Triple(70.0, 0.0, 30.0)

    fun computeDivision(percentage: Double): String = when {
        percentage >= 60.0 -> "First"
        percentage >= 45.0 -> "Second"
        percentage >= 33.0 -> "Third"
        else -> "Fail"
    }

    fun formatOrdinalRank(rank: Int): String = when {
        rank <= 0 -> "—"
        rank == 1 -> "Ist"
        rank == 2 -> "IInd"
        rank == 3 -> "IIIrd"
        else -> "${rank}th"
    }

    fun computeLevelForPercentage(pct: Double): String = when {
        pct >= 90.0 -> "A+ (Pratibha)"
        pct >= 75.0 -> "A (Uttam)"
        pct >= 60.0 -> "B+ (First)"
        pct >= 45.0 -> "B (Second)"
        pct >= 33.0 -> "C (Third)"
        else -> "D (Prayas)"
    }

    fun buildDefaultSchemesForClassTerm(
        sessionYear: String,
        className: String,
        examTerm: String,
    ): List<ClassExamSchemeRecord> {
        val monthly = isMonthlyTerm(examTerm)
        return SARASWATI_REGISTER_SUBJECTS.map { s ->
            ClassExamSchemeRecord(
                sessionYear = sessionYear,
                className = className,
                examTerm = examTerm,
                subjectName = s.key,
                maxWritten = if (monthly) 20.0 else s.defaultMaxWritten,
                maxOral = if (monthly) 0.0 else s.defaultMaxOral,
                maxPractical = if (monthly) 0.0 else s.defaultMaxPractical,
                includeInTotal = s.isCoreSix,
                displayOrder = s.displayOrder,
                teacherPin = null,
            )
        }
    }

    fun resolveTermSchemes(
        schemes: List<ClassExamSchemeRecord>,
        sessionYear: String,
        className: String,
        examTerm: String,
    ): List<ClassExamSchemeRecord> {
        val defaults = buildDefaultSchemesForClassTerm(sessionYear, className, examTerm)
        val matching = schemes.filter {
            it.sessionYear == sessionYear && it.className == className && it.examTerm == examTerm
        }
        if (matching.isEmpty()) return defaults
        val byKey = matching.associateBy { it.subjectName.trim().lowercase() }
        val mergedDefaults = defaults.map { def -> byKey[def.subjectName.trim().lowercase()] ?: def }
        val defaultKeys = defaults.map { it.subjectName.trim().lowercase() }.toSet()
        val extra = matching.filter { it.subjectName.trim().lowercase() !in defaultKeys }
        return mergedDefaults + extra
    }

    fun resolveExamHierarchyTier(
        role: UserRole,
        assignedClass: String?,
        activeClass: String,
    ): ExamHierarchyTier = when {
        role == UserRole.PRINCIPAL || role == UserRole.DESIGNER -> ExamHierarchyTier.PRINCIPAL
        role == UserRole.STUDENT -> ExamHierarchyTier.STUDENT
        !assignedClass.isNullOrBlank() && assignedClass == activeClass -> ExamHierarchyTier.CLASS_TEACHER
        else -> ExamHierarchyTier.SUBJECT_TEACHER
    }

    fun extractObjectionFlaggedSubjects(
        objectionNote: String?,
        availableSubjects: List<String>,
    ): List<String> {
        val note = objectionNote.orEmpty().trim()
        if (note.isBlank()) return emptyList()
        val tagMatch = Regex("\\[SUBJECT:\\s*([^\\]]+)\\]", RegexOption.IGNORE_CASE).find(note)
        if (tagMatch != null) {
            val tags = tagMatch.groupValues[1].split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
            return availableSubjects.filter { subj ->
                tags.any { tag -> subj.equals(tag, ignoreCase = true) || subj.lowercase().contains(tag) }
            }
        }
        val lower = note.lowercase()
        return availableSubjects.filter { lower.contains(it.lowercase()) }
    }

    fun checkSubjectTeacherAssignment(
        tier: ExamHierarchyTier,
        teacherEmail: String?,
        className: String,
        subjectName: String,
        assignments: List<TeacherSubjectAssignmentRecord>,
    ): Triple<Boolean, String?, Boolean> {
        if (tier == ExamHierarchyTier.PRINCIPAL || tier == ExamHierarchyTier.CLASS_TEACHER) {
            val sub = assignments.firstOrNull {
                it.className == className && it.subjectName == subjectName && it.isSubmitted
            }
            return Triple(true, null, sub?.isSubmitted == true)
        }
        if (tier == ExamHierarchyTier.STUDENT) return Triple(false, null, false)
        val emailNorm = teacherEmail.orEmpty().trim().lowercase()
        val forSubject = assignments.filter { it.className == className && it.subjectName == subjectName }
        val mine = forSubject.firstOrNull { it.teacherEmail.trim().lowercase() == emailNorm }
        if (mine != null) return Triple(true, null, mine.isSubmitted)
        if (forSubject.isNotEmpty()) {
            return Triple(false, forSubject.first().teacherName.ifBlank { forSubject.first().teacherEmail }, forSubject.first().isSubmitted)
        }
        val hasAny = emailNorm.isNotBlank() && assignments.any { it.teacherEmail.trim().lowercase() == emailNorm }
        return if (hasAny) Triple(false, "another assigned faculty member", false) else Triple(true, null, false)
    }

    fun canEditExamData(
        tier: ExamHierarchyTier,
        isLocked: Boolean,
        schemePin: String? = null,
        enteredPin: String = "",
        workflowStage: String = "1_SUBJECT_ENTRY",
        principalObjectionNote: String? = null,
        subjectName: String? = null,
        availableSubjects: List<String> = emptyList(),
        subjectSubmitted: Boolean = false,
        assignedToTeacher: Boolean = true,
        assignedToOtherName: String? = null,
    ): Pair<Boolean, String?> {
        if (tier == ExamHierarchyTier.STUDENT) {
            return false to "Students have read-only access to published report cards."
        }
        if (tier == ExamHierarchyTier.PRINCIPAL) {
            return true to null
        }
        if (workflowStage == "4_OBJECTION_RETURNED") {
            val flagged = extractObjectionFlaggedSubjects(principalObjectionNote, availableSubjects)
            if (subjectName != null && flagged.isNotEmpty() && subjectName !in flagged) {
                return false to "Targeted Principal Objection is only for: ${flagged.joinToString(", ")}. Other subjects stay locked."
            }
            if (tier == ExamHierarchyTier.SUBJECT_TEACHER && !assignedToTeacher) {
                return false to "Strict Subject Isolation: $subjectName is assigned to ${assignedToOtherName ?: "another teacher"}."
            }
            return true to null
        }
        if (isLocked) {
            return false to "Locked by Principal (प्रधानाचार्य). Ask Principal to unlock before editing."
        }
        if (workflowStage in setOf("3_DHADHA_AT_PRINCIPAL", "6_RESULT_AT_PRINCIPAL_FOR_SIGN", "7_SIGNED_READY_TO_PUBLISH", "8_PUBLISHED")) {
            return false to "Records are frozen at stage \"$workflowStage\" awaiting Principal review / release."
        }
        if (tier == ExamHierarchyTier.CLASS_TEACHER) return true to null
        if (!assignedToTeacher) {
            return false to "Strict Subject Isolation: ${subjectName ?: "This subject"} is assigned to ${assignedToOtherName ?: "another faculty member"}."
        }
        if (subjectSubmitted) {
            return false to "Subject list has been locked & submitted to the Class Teacher."
        }
        if (!schemePin.isNullOrBlank() && enteredPin != schemePin.trim()) {
            return false to "Enter 4-digit Subject Teacher PIN to unlock marks entry for this subject."
        }
        return true to null
    }

    private fun r1(v: Double): Double = (v * 10.0).roundToLong() / 10.0

    fun computeDhadhaBroadsheet(
        students: List<StudentRecord>,
        ledgerRows: List<TermLedgerEntryRecord>,
        schemes: List<ClassExamSchemeRecord>,
        sessionYear: String,
        className: String,
        term: String, // either ExamTerm or "Cumulative"
    ): DhadhaBroadsheetResult {
        val classStudents = AcademicLogic.sortStudentsNumerically(
            students.filter { it.deletedAt.isNullOrBlank() && it.className == className }
        )
        val classLedger = ledgerRows.filter { it.sessionYear == sessionYear && it.className == className }
        val schemeTerm = if (term == "Cumulative") "Yearly" else term
        val resolvedSchemes = resolveTermSchemes(schemes, sessionYear, className, schemeTerm)
        val ledgerSubjects = classLedger.filter { term == "Cumulative" || it.examTerm == term }.map { it.subjectName }
        val allSubjects = (resolvedSchemes.map { it.subjectName } + ledgerSubjects).distinct()

        val activeSchemes = allSubjects.map { subj ->
            resolvedSchemes.firstOrNull { it.subjectName == subj } ?: ClassExamSchemeRecord(
                sessionYear = sessionYear,
                className = className,
                examTerm = schemeTerm,
                subjectName = subj,
                maxWritten = 70.0,
                maxOral = 0.0,
                maxPractical = 30.0,
                includeInTotal = true,
                displayOrder = 99,
            )
        }

        val columns = activeSchemes.map { sc ->
            val meta = findSubjectRegisterMeta(sc.subjectName)
            var maxW = sc.maxWritten
            var maxO = sc.maxOral
            var maxP = sc.maxPractical
            if (term == "Cumulative") {
                maxW = 0.0; maxO = 0.0; maxP = 0.0
                for (t in EXAM_TERMS) {
                    val m = resolveTermSchemes(schemes, sessionYear, className, t)
                        .firstOrNull { it.subjectName == sc.subjectName }
                    if (m != null) {
                        maxW += m.maxWritten; maxO += m.maxOral; maxP += m.maxPractical
                    }
                }
            }
            DhadhaSubjectColumn(
                subjectName = sc.subjectName,
                shortHindi = meta.shortHindi,
                englishLabel = meta.englishLabel,
                maxWritten = maxW,
                maxOral = maxO,
                maxPractical = maxP,
                maxTotal = r1(maxW + maxO + maxP),
                includeInTotal = sc.includeInTotal,
            )
        }

        val grouped = mutableMapOf<String, MutableList<TermLedgerEntryRecord>>()
        for (row in classLedger) {
            if (term != "Cumulative" && row.examTerm != term) continue
            val key = "${normalizeRoll(row.studentRollNo)}||${row.subjectName}"
            grouped.getOrPut(key) { mutableListOf() }.add(row)
        }

        val rawRows = classStudents.mapIndexed { idx, student ->
            val cells = mutableMapOf<String, DhadhaSubjectCell>()
            var writtenTotal = 0.0
            var pracOralTotal = 0.0
            var grandTotal = 0.0
            var grandMax = 0.0
            val failedList = mutableListOf<Pair<Double, Double>>()

            for (col in columns) {
                val entries = grouped["${normalizeRoll(student.rollNo)}||${col.subjectName}"].orEmpty()
                val hasEntry = entries.isNotEmpty()
                val isAbsent = hasEntry && entries.all { it.isAbsent }
                val w = entries.sumOf { if (it.isAbsent) 0.0 else it.writtenMarks }
                val o = entries.sumOf { if (it.isAbsent) 0.0 else it.oralMarks }
                val p = entries.sumOf { if (it.isAbsent) 0.0 else it.practicalMarks }
                val g = entries.sumOf { if (it.isAbsent) 0.0 else it.graceMarks }
                val supp = entries.any { it.isSupplementary }
                val op = r1(o + p)
                val tot = r1(w + o + p + g)
                cells[col.subjectName] = DhadhaSubjectCell(
                    subjectName = col.subjectName,
                    written = r1(w),
                    oral = r1(o),
                    practical = r1(p),
                    oralPlusPractical = op,
                    graceMarks = r1(g),
                    isSupplementary = supp,
                    total = tot,
                    isAbsent = isAbsent,
                    hasEntry = hasEntry,
                )
                if (col.includeInTotal) {
                    writtenTotal += w
                    pracOralTotal += op
                    grandTotal += tot
                    grandMax += col.maxTotal
                    if (hasEntry && col.maxTotal > 0.0 && (tot / col.maxTotal) * 100.0 < 33.0) {
                        failedList.add(tot to col.maxTotal)
                    }
                }
            }
            val pct = if (grandMax > 0.0) r1((grandTotal / grandMax) * 100.0) else 0.0
            val status = if (failedList.isNotEmpty()) {
                val deficit = failedList.sumOf { (t, m) -> max(0.0, ceil(0.33 * m - t)) }
                if (failedList.size <= 2 && deficit <= 5.0) "Grace" else "Fail"
            } else "Pass"
            val division = if (status == "Fail") "Fail" else computeDivision(pct)

            DhadhaStudentRow(
                serialNo = idx + 1,
                rollNo = student.rollNo,
                studentName = student.name,
                className = student.className,
                section = student.section,
                guardianName = student.guardianName,
                admissionNo = student.admissionNo,
                cells = cells,
                writtenTotal = r1(writtenTotal),
                practicalOralTotal = r1(pracOralTotal),
                grandTotal = r1(grandTotal),
                grandMax = r1(grandMax),
                percentage = pct,
                division = division,
                status = status,
                rank = 0,
                rankLabel = "—",
            )
        }

        val rankedOrder = rawRows.sortedWith(compareByDescending<DhadhaStudentRow> { it.percentage }.thenByDescending { it.grandTotal })
        var currentRank = 0
        var lastPct: Double? = null
        val rankByRoll = mutableMapOf<String, Int>()
        rankedOrder.forEachIndexed { idx, row ->
            if (row.grandTotal <= 0.0) {
                rankByRoll[row.rollNo] = 0
            } else {
                if (lastPct == null || row.percentage < lastPct!!) {
                    currentRank = idx + 1
                    lastPct = row.percentage
                }
                rankByRoll[row.rollNo] = currentRank
            }
        }
        val finalRows = rawRows.map { r ->
            val rank = rankByRoll[r.rollNo] ?: 0
            r.copy(rank = rank, rankLabel = formatOrdinalRank(rank))
        }
        return DhadhaBroadsheetResult(columns = columns, rows = finalRows)
    }

    fun computeGraceSuggestions(
        rows: List<DhadhaStudentRow>,
        columns: List<DhadhaSubjectColumn>,
        maxGraceCap: Double = 5.0,
    ): List<GraceSuggestion> {
        val suggestions = mutableListOf<GraceSuggestion>()
        for (row in rows) {
            val borderline = mutableListOf<Triple<DhadhaSubjectColumn, DhadhaSubjectCell, Pair<Double, Double>>>()
            for (col in columns) {
                if (!col.includeInTotal || col.maxTotal <= 0.0) continue
                val cell = row.cells[col.subjectName] ?: continue
                if (!cell.hasEntry || cell.isAbsent) continue
                val passMarks = ceil(col.maxTotal * 0.33)
                if (cell.total < passMarks) {
                    val gap = r1(ceil((passMarks - cell.total) * 10.0) / 10.0)
                    borderline.add(Triple(col, cell, gap to passMarks))
                }
            }
            val totalDeficit = borderline.sumOf { it.third.first }
            if (borderline.size in 1..2 && totalDeficit > 0.0 && totalDeficit <= maxGraceCap) {
                borderline.forEach { (col, cell, gp) ->
                    suggestions.add(
                        GraceSuggestion(
                            studentRollNo = row.rollNo,
                            studentName = row.studentName,
                            subjectName = col.subjectName,
                            currentTotal = cell.total,
                            passMarks = gp.second,
                            graceNeeded = gp.first,
                        )
                    )
                }
            }
        }
        return suggestions
    }

    fun computeCumulativeReportCard(
        student: StudentRecord,
        allClassLedgerRows: List<TermLedgerEntryRecord>,
        allClassSchemes: List<ClassExamSchemeRecord>,
        allClassStudents: List<StudentRecord>,
        evalMeta: StudentEvaluationMetaRecord?,
        sessionYear: String,
    ): CumulativeReportCardData {
        val baseSchemes = resolveTermSchemes(allClassSchemes, sessionYear, student.className, "Yearly")
            .filter { sc -> findSubjectRegisterMeta(sc.subjectName).includeInReportCard || sc.includeInTotal }
        val myLedger = allClassLedgerRows.filter {
            it.sessionYear == sessionYear && it.className == student.className &&
                normalizeRoll(it.studentRollNo) == normalizeRoll(student.rollNo)
        }

        fun cell(subjectName: String, term: String): Array<Double> {
            val entry = myLedger.firstOrNull { it.subjectName == subjectName && it.examTerm == term }
            val termSchemes = resolveTermSchemes(allClassSchemes, sessionYear, student.className, term)
            val sc = termSchemes.firstOrNull { it.subjectName == subjectName }
            val def = getTermDefaultMax(term)
            val maxTot = if (sc != null) sc.maxWritten + sc.maxOral + sc.maxPractical else def.first + def.second + def.third
            val w = if (entry != null && !entry.isAbsent) entry.writtenMarks else 0.0
            val p = if (entry != null && !entry.isAbsent) entry.oralMarks + entry.practicalMarks else 0.0
            val g = if (entry != null && !entry.isAbsent) entry.graceMarks else 0.0
            val tot = if (entry != null && !entry.isAbsent) (if (entry.totalMarks > 0.0) entry.totalMarks else w + p + g) else 0.0
            val supp = if (entry?.isSupplementary == true) 1.0 else 0.0
            val abs = if (entry?.isAbsent == true) 1.0 else 0.0
            return arrayOf(maxTot, r1(w), r1(p), r1(g), r1(tot), supp, abs)
        }

        val lines = baseSchemes.mapIndexed { idx, sc ->
            val meta = findSubjectRegisterMeta(sc.subjectName)
            val m1 = cell(sc.subjectName, "First Monthly")
            val m2 = cell(sc.subjectName, "Second Monthly")
            val m3 = cell(sc.subjectName, "Third Monthly")
            val hy = cell(sc.subjectName, "Half Yearly")
            val yr = cell(sc.subjectName, "Yearly")
            val wholeMax = m1[0] + m2[0] + m3[0] + hy[0] + yr[0]
            val wholeObt = r1(m1[4] + m2[4] + m3[4] + hy[4] + yr[4])
            val pct = if (wholeMax > 0.0) r1((wholeObt / wholeMax) * 100.0) else 0.0
            ReportCardSubjectLine(
                serialNo = idx + 1,
                subjectName = sc.subjectName,
                englishLabel = meta.englishLabel,
                hindiLabel = meta.hindiLabel,
                includeInTotal = sc.includeInTotal,
                firstMonthly = m1[4],
                firstMonthlyMax = m1[0],
                secondMonthly = m2[4],
                secondMonthlyMax = m2[0],
                thirdMonthly = m3[4],
                thirdMonthlyMax = m3[0],
                hyMax = hy[0],
                hyWritten = hy[1],
                hyParticulars = hy[2],
                hyTotal = hy[4],
                yrMax = yr[0],
                yrWritten = yr[1],
                yrParticulars = yr[2],
                yrTotal = yr[4],
                wholeExamMax = wholeMax,
                wholeExamObtained = wholeObt,
                graceTotal = r1(m1[3] + m2[3] + m3[3] + hy[3] + yr[3]),
                hasSupplementary = m1[5] > 0 || m2[5] > 0 || m3[5] > 0 || hy[5] > 0 || yr[5] > 0,
                level = if (wholeObt > 0.0) computeLevelForPercentage(pct).substringBefore(" ") else "—",
                isAbsent = hy[6] > 0 || yr[6] > 0,
            )
        }

        val coreLines = lines.filter { it.includeInTotal }
        val cumDhadha = computeDhadhaBroadsheet(allClassStudents, allClassLedgerRows, allClassSchemes, sessionYear, student.className, "Cumulative")
        val myCum = cumDhadha.rows.firstOrNull { normalizeRoll(it.rollNo) == normalizeRoll(student.rollNo) }
        val wholeObt = r1(coreLines.sumOf { it.wholeExamObtained })
        val wholeMax = r1(coreLines.sumOf { it.wholeExamMax })
        val pct = if (wholeMax > 0.0) r1((wholeObt / wholeMax) * 100.0) else 0.0
        val res = myCum?.status ?: if (pct >= 33.0) "Pass" else "Fail"
        val div = if (res == "Fail") "Fail" else computeDivision(pct)
        val rank = myCum?.rank ?: 0
        val resolvedMeta = evalMeta ?: StudentEvaluationMetaRecord(
            sessionYear = sessionYear,
            className = student.className,
            studentRollNo = student.rollNo,
        )

        val termSummaries = EXAM_TERMS.map { term ->
            val td = computeDhadhaBroadsheet(allClassStudents, allClassLedgerRows, allClassSchemes, sessionYear, student.className, term)
            val mine = td.rows.firstOrNull { normalizeRoll(it.rollNo) == normalizeRoll(student.rollNo) }
            val hasData = mine != null && mine.grandTotal > 0.0
            ReportCardTermSummary(
                term = term,
                shortLabel = term.uppercase(),
                obtained = mine?.grandTotal ?: 0.0,
                max = mine?.grandMax ?: if (isMonthlyTerm(term)) 120.0 else 600.0,
                percentage = mine?.percentage ?: 0.0,
                division = mine?.division ?: "Fail",
                rankLabel = if (hasData) mine!!.rankLabel else "—",
                result = if (hasData) mine!!.status else "Pending",
            )
        }

        val parsedRemark = parseLevelRemark(resolvedMeta.levelRemark)
        return CumulativeReportCardData(
            student = student,
            sessionYear = sessionYear,
            subjectLines = lines,
            wholeExamObtained = wholeObt,
            wholeExamMax = wholeMax,
            percentage = pct,
            division = div,
            rank = rank,
            rankLabel = formatOrdinalRank(rank),
            result = res,
            level = parsedRemark.first.ifBlank { computeLevelForPercentage(pct) },
            remarkText = parsedRemark.second,
            evaluationMeta = resolvedMeta,
            termSummaries = termSummaries,
        )
    }

    fun parseLevelRemark(raw: String?): Pair<String, String> {
        val text = raw.orEmpty().trim()
        if (text.isBlank()) return "" to ""
        if (text.startsWith("PCR_AI_V1::")) {
            return runCatching {
                val obj = JSONObject(text.removePrefix("PCR_AI_V1::"))
                obj.optString("level") to obj.optString("remark")
            }.getOrDefault("" to text)
        }
        return if (text.length <= 24) text to "" else "" to text
    }

    fun isPublishSettingLive(setting: ExamPublishSettingRecord?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (setting == null) return false
        if (setting.workflowStage == "8_PUBLISHED" || setting.resultStatus == "Published") return true
        if (setting.resultStatus == "Scheduled" && !setting.publishAt.isNullOrBlank()) {
            // ISO YYYY-MM-DD comparison fallback
            return runCatching {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                val targetMs = sdf.parse(setting.publishAt.take(10))?.time ?: Long.MAX_VALUE
                nowMs >= targetMs
            }.getOrDefault(false)
        }
        return false
    }

    fun buildReportCardQrPayload(data: CumulativeReportCardData): String = listOf(
        "SSVM-PRAGATI-PATRA",
        "SESSION:${data.sessionYear}",
        "NAME:${data.student.name}",
        "ROLL:${data.student.rollNo}",
        "CLASS:${data.student.className}-${data.student.section}",
        "TOTAL:${data.wholeExamObtained}/${data.wholeExamMax}",
        "PCT:${data.percentage}%",
        "RANK:${data.rankLabel}",
        "RESULT:${data.result}",
    ).joinToString(" | ")
}
