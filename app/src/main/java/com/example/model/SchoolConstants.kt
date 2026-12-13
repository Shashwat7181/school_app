/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.model

import com.example.R

object SchoolConstants {
    const val PORTAL_NAME = "SARASWATI"
    const val PORTAL_TAGLINE = "Saraswati Smart School OS"
    const val DEVELOPER_NAME = "Shashwat Mishra"
    const val DEVELOPER_ROLE = "Lead Architect & Android Developer"
    const val DEVELOPER_CREDIT = "Designed & Developed by Shashwat Mishra"
    const val APP_VERSION_LABEL = "v1.0 · Build 2026"
    const val SCHOOL_NAME = "Saraswati Shishu Vidya Mandir"
    const val SHORT_NAME = "SARASWATI"
    const val MOTTO = "सा विद्या या विमुक्तये | Nurturing Values, Excellence & Modern Learning"
    const val MOTTO_SHORT = "सा विद्या या विमुक्तये"
    const val MOTTO_TRANSLATION = "Education That Liberates · Sanskar, Seva & Smart Learning"
    const val ADDRESS = "Near Railway Station, Musafirkhana, Amethi, Uttar Pradesh — 227813"
    const val CITY = "Musafirkhana, Amethi (U.P.)"
    const val AFFILIATION = "CBSE Affiliation No. 2730849"
    const val SCHOOL_CODE = "25148"
    const val PHONE = "+91 94150 25148"
    const val EMAIL = "office@saraswatividyamandir.edu.in"
    const val OFFICE_HOURS = "Monday – Saturday · 08:00 AM – 02:30 PM"
    const val FOUNDED = "Session 2026–27 · Musafirkhana Campus"
    const val PRINCIPAL_NAME = "Principal, Saraswati Shishu Vidya Mandir"
    const val PRINCIPAL_DESIGNATION = "Near Railway Station, Musafirkhana, Amethi (U.P.)"

    val ACADEMIC_SESSIONS = listOf("Session 2025-26", "Session 2026-27")

    val CLASSES_LIST = listOf(
        "Play Group", "Nursery", "LKG", "UKG",
        "Class 1", "Class 2", "Class 3", "Class 4", "Class 5",
        "Class 6", "Class 7", "Class 8", "Class 9", "Class 10",
        "Class 11", "Class 12"
    )

    val SECTIONS_LIST = listOf("A", "B", "C")

    val SUBJECTS_LIST = listOf(
        "Science",
        "Physics",
        "Chemistry",
        "Mathematics",
        "English",
        "Hindi",
        "Social Science",
        "Biology",
        "Computer Science"
    )

    val EXAM_TERMS = listOf(
        "First Monthly",
        "Second Monthly",
        "Third Monthly",
        "Half Yearly",
        "Yearly"
    )

    val DAYS_OF_WEEK = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )

    // Exact 10 marquee highlights from PublicSchoolWebsite.tsx
    val CAMPUS_HIGHLIGHTS = listOf(
        "Smart Digital Classrooms",
        "CBSE Curriculum",
        "Physics · Chemistry · Biology Labs",
        "Saraswati Vandana Assembly",
        "Yoga & Value Education",
        "Digital Report Cards",
        "CCTV Safe Campus",
        "Transport Coverage",
        "Smart Exam Preparation",
        "Parent Connect Portal"
    )

    val SCHOOL_FACILITIES = listOf(
        SchoolFacilityInfo(
            id = "smart-classrooms",
            title = "Smart Classrooms",
            category = "Digital Pedagogy",
            description = "Audio-visual boards, NCERT concept visualization, and teacher-guided digital learning in clean, well-ventilated rooms."
        ),
        SchoolFacilityInfo(
            id = "science-labs",
            title = "Computer & Science Labs",
            category = "Practical Inquiry",
            description = "Dedicated Physics, Chemistry, Biology apparatus and Computer Systems supporting board practicals and modern digital skills."
        ),
        SchoolFacilityInfo(
            id = "cultural-values",
            title = "Cultural & Moral Education",
            category = "Morning Assembly & Yoga",
            description = "Daily Saraswati Vandana, Sanskrit shlokas, yoga practice, and value-led character formation."
        ),
        SchoolFacilityInfo(
            id = "digital-tracking",
            title = "Digital Homework & Result Tracking",
            category = "SARASWATI OS",
            description = "Online daily attendance, worksheets, CBSE marksheets, and instant fee receipts for parents."
        ),
        SchoolFacilityInfo(
            id = "safe-campus",
            title = "Safe Campus",
            category = "Care & Security",
            description = "Structured gate supervision, CCTV monitoring, verified parent pickup, and caring transport routes across Amethi."
        ),
    )

    // Exact 3-Stage Academic Architecture from PublicSchoolWebsite.tsx
    val ACADEMIC_WINGS = listOf(
        AcademicWingInfo(
            id = "primary",
            title = "Primary (Nursery–5)",
            subtitle = "Nursery to Class V",
            badge = "Foundational & Preparatory Years",
            highlights = listOf(
                "Small-group reading corners and tactile math kits ensure zero learning gaps.",
                "Daily Saraswati Vandana, moral stories, and polite communication habits.",
                "Digital homework notes and attendance tracking via SARASWATI Parent Connect."
            ),
            focusTitle = "Joyful literacy, numeracy, Hindi–English fluency & daily sanskar",
            summary = "Activity-based foundational classrooms designed to build strong reading habits, early mathematical reasoning, spoken confidence, and respectful daily conduct.",
            subjects = listOf(
                "English Language & Phonics",
                "Hindi & Sanskrit Shloka Recitation",
                "Foundational Mathematics",
                "Environmental Studies (EVS)",
                "Art, Craft, Music & Yoga",
                "Digital Smart-Board Storytelling"
            ),
            pillars = listOf(
                "Foundational Literacy & Numeracy" to "Small-group reading corners and tactile math kits ensure zero learning gaps.",
                "Cultural Roots & Morning Vandana" to "Daily Saraswati Vandana, moral stories, and polite communication habits.",
                "Parent Weekly Updates" to "Digital homework notes and attendance tracking via SARASWATI Parent Connect."
            )
        ),
        AcademicWingInfo(
            id = "middle",
            title = "Middle (6–8)",
            subtitle = "Class VI to Class VIII",
            badge = "Exploratory & Analytical Stage",
            highlights = listOf(
                "Weekly guided experiments in Physics, Chemistry, Biology, and Computer Labs.",
                "Balanced English and Hindi academic support for confident expression.",
                "Regular unit evaluations and detailed digital report cards for parents."
            ),
            focusTitle = "Conceptual Science, structured Mathematics & coding foundations",
            summary = "Transitioning students from memorization to active inquiry through dedicated Science & Computer Lab practicals, bilingual comprehension, and NCERT mastery.",
            subjects = listOf(
                "Integrated Science (Physics, Chemistry, Biology)",
                "Mathematics & Vedic Mental Math",
                "English & Hindi Sahitya",
                "Sanskrit Grammar & Heritage",
                "Social Science (History, Civics, Geography)",
                "Computer Science & Logical Thinking"
            ),
            pillars = listOf(
                "Hands-On Laboratory Discovery" to "Weekly guided experiments in Physics, Chemistry, Biology, and Computer Labs.",
                "Bilingual Concept Clarity" to "Balanced English and Hindi academic support for confident expression.",
                "Olympiad & Formative Assessments" to "Regular unit evaluations and detailed digital report cards for parents."
            )
        ),
        AcademicWingInfo(
            id = "senior",
            title = "Senior Secondary (9–12)",
            subtitle = "Class IX to Class XII",
            badge = "Board Mastery & Career Readiness",
            highlights = listOf(
                "Chapter-wise pre-boards crafted with SARASWATI Paper Studio and teacher review.",
                "Full CBSE practical readiness with structured lab manuals and supervision.",
                "Subject-wise marks registers, rank analysis, and parent-teacher review sessions."
            ),
            focusTitle = "CBSE Board preparation, Science & Commerce streams with smart practice",
            summary = "Rigorous board-aligned mentoring combining NCERT depth, practical lab assessments, SARASWATI curated mock test papers, and personalized teacher feedback.",
            subjects = listOf(
                "Physics, Chemistry & Biology / Mathematics",
                "Accountancy, Business Studies & Economics",
                "English Core & Hindi Core",
                "Computer Science (Python & SQL)",
                "Physical Education & Value Education",
                "Board Mock Series & Practical Viva"
            ),
            pillars = listOf(
                "Board-Pattern Test Series" to "Chapter-wise pre-boards crafted with SARASWATI Paper Studio and teacher review.",
                "Dedicated Practical Labs" to "Full CBSE practical readiness with structured lab manuals and supervision.",
                "Individual Progress Tracking" to "Subject-wise marks registers, rank analysis, and parent-teacher review sessions."
            )
        ),
    )

    // Exact 4 fallback notices from publicSiteService.ts
    val PUBLIC_NOTICES_FALLBACK = listOf(
        PublicBulletinItem(
            id = "pub-2026-01",
            title = "Admissions Open for Academic Session 2026–27 (Nursery to Class IX & XI)",
            date = "15 Mar 2026",
            tag = "Urgent",
            category = "Admissions",
            summary = "Registration forms and campus counselling are available Monday to Saturday (08:00 AM – 02:30 PM) at the School Administrative Office near Railway Station, Musafirkhana.",
            audience = "Parents & Prospective Students",
            issuedBy = "Principal Office · Musafirkhana",
        ),
        PublicBulletinItem(
            id = "pub-2026-02",
            title = "SARASWATI Smart Academic Portal Rollout for Parents & Faculty",
            date = "02 Apr 2026",
            tag = "Academic",
            category = "Academic",
            summary = "Live daily attendance, digital homework sheets, admit cards, and CBSE term report cards are now accessible securely through the SARASWATI Parent & Student Portal.",
            audience = "All Classes (Nursery – Class XII)",
            issuedBy = "Academic Coordinator",
        ),
        PublicBulletinItem(
            id = "pub-2026-03",
            title = "Science Exhibition & Sanskar Mahotsav Annual Calendar",
            date = "18 Apr 2026",
            tag = "General",
            category = "Campus",
            summary = "Project mentorship begins in our upgraded Physics, Chemistry, Biology, and Computer Laboratories alongside morning Yoga and Vedic Sanskrit assembly.",
            audience = "Students & Guardians",
            issuedBy = "Cultural & Science Committee",
        ),
        PublicBulletinItem(
            id = "pub-2026-04",
            title = "Summer School Timings & Safe Transport Route Schedule",
            date = "25 Apr 2026",
            tag = "General",
            category = "Campus",
            summary = "School hours run from 07:45 AM to 01:30 PM during peak summer months. Guardian ID verification remains mandatory at bus stops and campus gates.",
            audience = "All Routes · Musafirkhana & Amethi",
            issuedBy = "Transport & Campus Safety Desk",
        ),
    )

    val GALLERY_MOMENTS_FALLBACK = listOf(
        EventGalleryRecord(
            id = "gal-campus",
            eventTitle = "Saraswati Shishu Vidya Mandir Main Campus",
            functionName = "Campus Showcase",
            eventDate = "2026-02-15",
            category = "Annual Function",
            imageUrl = "",
            description = "Clean, serene learning courtyard near Railway Station, Musafirkhana, Amethi.",
            localDrawableRes = R.drawable.img_campus_hero_1796619703766
        ),
        EventGalleryRecord(
            id = "gal-smart",
            eventTitle = "Interactive Smart Classroom Session",
            functionName = "Digital Learning",
            eventDate = "2026-03-04",
            category = "Science & Academic",
            imageUrl = "",
            description = "Teachers guiding students through bilingual interactive concept diagrams.",
            localDrawableRes = R.drawable.img_smart_classroom_1796619705148
        ),
        EventGalleryRecord(
            id = "gal-lab",
            eventTitle = "Composite Science & STEM Experiment Lab",
            functionName = "Vigyan Mela",
            eventDate = "2026-02-28",
            category = "Science & Academic",
            imageUrl = "",
            description = "Hands-on titration, microscopy, optics, and CBSE board practicals.",
            localDrawableRes = R.drawable.img_science_lab_1796619705178
        ),
        EventGalleryRecord(
            id = "gal-cultural",
            eventTitle = "Annual Sanskar Mahotsav & Saraswati Vandana",
            functionName = "Annual Function",
            eventDate = "2026-01-26",
            category = "National Festival",
            imageUrl = "",
            description = "Students celebrating cultural heritage, folk arts, and discipline.",
            localDrawableRes = R.drawable.img_cultural_pavilion_1796619705615
        ),
    )

    val WORKFLOW_STAGES = listOf(
        Triple("1_SUBJECT_ENTRY", "1. Subject Entry", "Subject Teachers"),
        Triple("2_DHADHA_READY_FOR_CT", "2. Dhadha Ready", "Class Teacher"),
        Triple("3_DHADHA_AT_PRINCIPAL", "3. At Principal", "Principal"),
        Triple("4_OBJECTION_RETURNED", "4. Objection", "Flagged Subject"),
        Triple("5_DHADHA_APPROVED_FOR_RESULT", "5. Dhadha Approved", "Class Teacher"),
        Triple("6_RESULT_AT_PRINCIPAL_FOR_SIGN", "6. For Sign", "Principal"),
        Triple("7_SIGNED_READY_TO_PUBLISH", "7. Signed & Sealed", "Class Teacher"),
        Triple("8_PUBLISHED", "8. Published Live", "Students Unlocked"),
    )
}
