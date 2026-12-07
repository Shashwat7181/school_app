package com.example.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RevisionFlashcard(
    val id: String,
    val tierLabel: String,
    val subject: String,
    val question: String,
    val answer: String,
)

object RevisionFlashcardsData {
    private val earlyYears = listOf(
        RevisionFlashcard("ey-1", "Play Group–UKG", "English Phonics", "Which letter comes right after D in the English alphabet?", "E — as in Elephant!"),
        RevisionFlashcard("ey-2", "Play Group–UKG", "Numbers", "How many fingers do you have on BOTH hands together?", "10 fingers (5 on each hand)."),
        RevisionFlashcard("ey-3", "Play Group–UKG", "Shapes", "Which shape has 3 straight sides and 3 corners?", "A Triangle (त्रिभुज) — like a slice of samosa."),
        RevisionFlashcard("ey-4", "Play Group–UKG", "Hindi Varnamala", "हिंदी वर्णमाला का पहला स्वर कौन-सा है?", "अ — अ से अनार!"),
        RevisionFlashcard("ey-5", "Play Group–UKG", "Nature", "Which bird is the National Bird of India?", "The Peacock (मोर)."),
        RevisionFlashcard("ey-6", "Play Group–UKG", "Colours", "How many colours are there in a rainbow?", "7 colours (VIBGYOR)."),
    )

    private val primary = listOf(
        RevisionFlashcard("pr-1", "Class 1–5", "Science", "Which gas do green plants take in during photosynthesis?", "Carbon dioxide (CO₂) — and they release Oxygen."),
        RevisionFlashcard("pr-2", "Class 1–5", "Mathematics", "What is the perimeter of a square whose each side is 6 cm?", "24 cm (4 × 6 cm = 24 cm)."),
        RevisionFlashcard("pr-3", "Class 1–5", "English Grammar", "What is the simple past tense of the verb 'go'?", "'Went' — e.g., Riya went to the library."),
        RevisionFlashcard("pr-4", "Class 1–5", "Social Studies", "Who is known as the Father of the Indian Constitution?", "Dr. Bhimrao Ramji Ambedkar."),
        RevisionFlashcard("pr-5", "Class 1–5", "Hindi Vyakaran", "किसी व्यक्ति, वस्तु, स्थान या भाव के नाम को क्या कहते हैं?", "संज्ञा (Noun) — जैसे: राम, पुस्तक, अयोध्या, मिठास।"),
        RevisionFlashcard("pr-6", "Class 1–5", "EVS", "Which vitamin do we mainly get from morning sunlight?", "Vitamin D — builds strong bones and teeth."),
    )

    private val middle = listOf(
        RevisionFlashcard("md-1", "Class 6–8", "Science", "Which cell organelle is called the 'Powerhouse of the Cell'?", "Mitochondria — because it produces cellular ATP energy."),
        RevisionFlashcard("md-2", "Class 6–8", "Mathematics", "What is the sum of the three interior angles of any triangle?", "180° (Angle Sum Property of a Triangle)."),
        RevisionFlashcard("md-3", "Class 6–8", "Sanskrit", "संस्कृत में 'विद्या ददाति विनयम्' का क्या अर्थ है?", "विद्या (ज्ञान) मनुष्य को विनम्रता प्रदान करती है।"),
        RevisionFlashcard("md-4", "Class 6–8", "Computer Science", "What does CPU stand for, and what are its two main units?", "Central Processing Unit — ALU and Control Unit."),
        RevisionFlashcard("md-5", "Class 6–8", "Science", "What is the normal pH value of pure distilled water at 25°C?", "pH 7 (Neutral — neither acidic nor basic)."),
        RevisionFlashcard("md-6", "Class 6–8", "Geography", "Which atmospheric layer contains the protective Ozone layer?", "The Stratosphere (समताप मंडल)."),
    )

    private val senior = listOf(
        RevisionFlashcard("sr-1", "Class 9–12", "Physics", "State Ohm's Law and give the SI unit of electrical resistance.", "At constant temperature, V = I·R; unit is Ohm (Ω)."),
        RevisionFlashcard("sr-2", "Class 9–12", "Chemistry", "What is the IUPAC name and functional group of CH₃COOH?", "Ethanoic acid — Carboxylic acid group (–COOH)."),
        RevisionFlashcard("sr-3", "Class 9–12", "Mathematics", "What is the value of sin²θ + cos²θ for any real angle θ?", "Always equal to 1 (Pythagorean trigonometric identity)."),
        RevisionFlashcard("sr-4", "Class 9–12", "Biology", "What is the functional filtration unit of a human kidney?", "The Nephron (~1 million per kidney)."),
        RevisionFlashcard("sr-5", "Class 9–12", "Computer Science", "What is the time complexity of Binary Search on n sorted items?", "O(log₂ n) — search interval halves each step."),
        RevisionFlashcard("sr-6", "Class 9–12", "Polity", "Which Article is called the 'Heart and Soul' by Dr. Ambedkar?", "Article 32 — Right to Constitutional Remedies."),
    )

    fun getDailyCardsForClass(className: String?): Pair<String, List<RevisionFlashcard>> {
        val raw = (className ?: "").lowercase()
        val pool = when {
            raw.contains("play") || raw.contains("nursery") || raw.contains("lkg") || raw.contains("ukg") -> earlyYears
            Regex("(class\\s*)?([1-5])\\b").containsMatchIn(raw) -> primary
            Regex("(class\\s*)?([6-8])\\b").containsMatchIn(raw) -> middle
            Regex("(class\\s*)?(9|10|11|12)\\b").containsMatchIn(raw) -> senior
            else -> senior
        }
        val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val offset = kotlin.math.abs(dayKey.hashCode()) % pool.size
        val rotated = (0 until pool.size).map { idx -> pool[(idx + offset) % pool.size] }
        return (rotated.firstOrNull()?.tierLabel ?: "CBSE") to rotated
    }
}
