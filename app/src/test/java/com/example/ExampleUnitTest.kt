package com.example

import com.example.model.*
import com.example.utils.*
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun cbseGradesAndMarksSummaryWorkCorrectly() {
        val a1 = AcademicLogic.calculateMarksSummary(76.0, 18.0, 80, 20)
        assertEquals(94.0, a1.total, 0.01)
        assertEquals("A1", a1.grade)
        assertEquals("Pass", a1.status)

        val needsImp = AcademicLogic.calculateMarksSummary(20.0, 10.0, 80, 20)
        assertEquals("E", needsImp.grade)
        assertEquals("Needs Improvement", needsImp.status)
    }

    @Test
    fun studentRanksTieBreakingAndNumericalSort() {
        val marks = listOf(
            MarksEntryRow("s1", "10", "Ananya", "Class 10", "A", "Maths", "Half Yearly", 75.0, 20.0),
            MarksEntryRow("s2", "2", "Rohan", "Class 10", "A", "Maths", "Half Yearly", 75.0, 20.0),
            MarksEntryRow("s3", "5", "Kabir", "Class 10", "A", "Maths", "Half Yearly", 60.0, 18.0),
        )
        val ranks = AcademicLogic.computeStudentRanks(marks)
        assertEquals(1, ranks["s1"]?.rank)
        assertEquals(1, ranks["s2"]?.rank)
        assertEquals(3, ranks["s3"]?.rank)

        val sorted = AcademicLogic.sortStudentsNumerically(
            listOf(
                StudentRecord("a", "A1", "10", "Z", "Class 10", "A", "G", "9999999999"),
                StudentRecord("b", "A2", "2", "A", "Class 10", "A", "G", "9999999999"),
            )
        )
        assertEquals("2", sorted.first().rollNo)
    }

    @Test
    fun inquiryValidationAndCsvParsing() {
        assertNotNull(AcademicLogic.validatePublicInquiry("A", "Parent", "9876543210", "Class 6"))
        assertNotNull(AcademicLogic.validatePublicInquiry("Aarav", "Parent", "12345", "Class 6"))
        assertNull(AcademicLogic.validatePublicInquiry("Aarav", "Ramesh", "9876543210", "Class 6"))

        val parsed = AcademicLogic.parseCsv("adm,roll,name\nSSVM-1,1,\"Mishra, Aman\"")
        assertEquals(2, parsed.size)
        assertEquals("Mishra, Aman", parsed[1][2])
    }

    @Test
    fun revisionFlashcardsAndPaperBuilderProduceValidOutput() {
        val (tier, cards) = RevisionFlashcardsData.getDailyCardsForClass("Class 10")
        assertEquals("Class 9–12", tier)
        assertTrue(cards.isNotEmpty())

        val paper = PaperBuilder.buildQuestionPaper(
            examTitle = "Unit Test",
            className = "Class 10",
            subject = "Science",
            totalMarks = 40,
            durationMinutes = 90,
            difficulty = "Balanced",
            bilingual = true,
            prompt = "Light & Acids",
            session = "Session 2026-27",
        )
        assertEquals(40, paper.totalMarks)
        assertEquals(3, paper.sections.size)
        assertTrue(paper.sections.first().questions.all { !it.textHi.isNullOrBlank() })
    }

    @Test
    fun dailySpotlightAndConstantsMatchWeb() {
        assertEquals("25148", SchoolConstants.SCHOOL_CODE)
        assertEquals("CBSE Affiliation No. 2730849", SchoolConstants.AFFILIATION)
        assertEquals(10, SchoolConstants.CAMPUS_HIGHLIGHTS.size)
        assertEquals(3, SchoolConstants.ACADEMIC_WINGS.size)
        assertEquals(4, SchoolConstants.PUBLIC_NOTICES_FALLBACK.size)

        val spot = DailySpotlightBank.getDailySpotlight()
        assertTrue(spot.thought.hindi.isNotBlank())
        assertTrue(spot.thought.english.isNotBlank())
        assertTrue(spot.word.word.isNotBlank())
        assertTrue(spot.word.hindiMeaning.isNotBlank())
    }
}
