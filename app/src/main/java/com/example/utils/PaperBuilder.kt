package com.example.utils

import com.example.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PaperBuilder {
    fun buildQuestionPaper(
        examTitle: String,
        className: String,
        subject: String,
        totalMarks: Int,
        durationMinutes: Int,
        difficulty: String,
        bilingual: Boolean,
        prompt: String,
        session: String,
    ): GeneratedQuestionPaper {
        val cleanMarks = totalMarks.coerceIn(10, 100)
        val mcqCount = (cleanMarks / 5).coerceIn(2, 5)
        val mcqMarks = mcqCount * 1
        val remaining = cleanMarks - mcqMarks
        val shortCount = (remaining / 4).coerceIn(1, 5)
        val shortMarks = shortCount * 2
        val longMarksRemaining = remaining - shortMarks
        val longQMarks = if (longMarksRemaining >= 5) 5 else 3
        val longCount = (longMarksRemaining / longQMarks).coerceAtLeast(1)

        var qNum = 1
        val topicHint = prompt.trim().ifBlank { "$className $subject NCERT Chapters" }

        val mcqs = (1..mcqCount).map {
            val n = qNum++
            PaperQuestion(
                number = n,
                questionType = "MCQ",
                textEn = "Which fundamental principle best applies to '$topicHint' in $subject ($className)?",
                textHi = if (bilingual) "$className $subject के अंतर्गत '$topicHint' से संबंधित सही विकल्प चुनिए:" else null,
                optionsEn = listOf("(A) Primary Concept", "(B) Standard Law", "(C) Experimental Observation", "(D) All of the above"),
                optionsHi = if (bilingual) listOf("(A) मूल सिद्धांत", "(B) मानक नियम", "(C) प्रयोगात्मक अवलोकन", "(D) उपरोक्त सभी") else emptyList(),
                answerKey = "Option (D) — Conceptual integration based on NCERT blueprint.",
                marks = 1,
                bloomTag = "Remembering",
            )
        }

        val shorts = (1..shortCount).map {
            val n = qNum++
            PaperQuestion(
                number = n,
                questionType = "Short Answer",
                textEn = "Explain the key mechanism and illustrate with one example related to $topicHint.",
                textHi = if (bilingual) "$topicHint से संबंधित मुख्य नियम को एक उदाहरण सहित स्पष्ट कीजिए।" else null,
                answerKey = "Award 1 mark for definition/formula and 1 mark for real-world illustration.",
                marks = 2,
                bloomTag = "Understanding",
            )
        }

        val longs = (1..longCount).mapIndexed { idx, _ ->
            val n = qNum++
            val marks = if (idx == longCount - 1) (cleanMarks - mcqMarks - shortMarks - (longCount - 1) * longQMarks).coerceAtLeast(longQMarks) else longQMarks
            PaperQuestion(
                number = n,
                questionType = if (difficulty.contains("HOTS", ignoreCase = true)) "Case Study" else "Long Answer",
                textEn = "Analyze the core derivation, real-life application, and edge conditions for $topicHint in $subject.",
                textHi = if (bilingual) "$subject में '$topicHint' का विस्तृत विश्लेषण एवं व्यावहारिक उपयोग लिखिए।" else null,
                answerKey = "Full credit for structured derivation, labeled steps, and conclusion.",
                marks = marks,
                bloomTag = "Analyzing / HOTS",
            )
        }

        val computedTotal = (mcqs + shorts + longs).sumOf { it.marks }

        return GeneratedQuestionPaper(
            id = "QP-${System.currentTimeMillis() % 100000}",
            schoolName = SchoolConstants.SCHOOL_NAME,
            affiliationNo = SchoolConstants.AFFILIATION,
            session = session,
            examTitle = examTitle.ifBlank { "Unit Assessment Examination" },
            className = className,
            subject = subject,
            totalMarks = computedTotal,
            durationLabel = "$durationMinutes mins",
            difficulty = difficulty,
            bilingual = bilingual,
            medium = if (bilingual) "Bilingual" else "English",
            generatedByEngine = "SARASWATI CBSE Paper Engine",
            generalInstructionsEn = listOf(
                "All questions are compulsory unless internal choice is indicated.",
                "Marks for each question are indicated against it.",
                "Write neat, step-wise answers with labeled diagrams wherever required.",
            ),
            sections = listOf(
                PaperSection("Section A — Objective MCQs", "Each question carries 1 mark.", null, mcqs),
                PaperSection("Section B — Short Answer Questions", "Answer briefly in 30–50 words.", null, shorts),
                PaperSection("Section C — Long / Analytical Questions", "Show complete steps & reasoning.", null, longs),
            ),
            generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date()),
        )
    }
}
