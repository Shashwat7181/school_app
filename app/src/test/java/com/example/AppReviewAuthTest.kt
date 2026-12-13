package com.example

import com.example.model.UserRole
import com.example.utils.AppReviewAuth
import org.junit.Assert.*
import org.junit.Test

class AppReviewAuthTest {

    @Test
    fun reviewerCredentialsMatchAndBuildPrincipalProfile() {
        assertTrue(AppReviewAuth.matchesReviewCredentials("demo@sarswati.com", "Demo@1234"))
        assertTrue(AppReviewAuth.matchesReviewCredentials("  DEMO@SARSWATI.COM ", "Demo@1234"))
        assertFalse(AppReviewAuth.matchesReviewCredentials("demo@sarswati.com", "wrong"))
        assertFalse(AppReviewAuth.matchesReviewCredentials("other@sarswati.com", "Demo@1234"))

        val profile = AppReviewAuth.buildReviewerProfile()
        assertEquals(UserRole.PRINCIPAL, profile.role)
        assertEquals("demo@sarswati.com", profile.email)
        assertTrue(AppReviewAuth.isReviewProfile(profile))
    }

    @Test
    fun reviewOtpAcceptsOnly123456() {
        assertTrue(AppReviewAuth.verifyReviewOtp("123456"))
        assertTrue(AppReviewAuth.verifyReviewOtp(" 123456 "))
        assertFalse(AppReviewAuth.verifyReviewOtp("000000"))
    }

    @Test
    fun reviewSandboxSampleCollectionsArePopulated() {
        assertTrue(AppReviewAuth.sampleProfiles().isNotEmpty())
        assertTrue(AppReviewAuth.sampleStudents().isNotEmpty())
        assertTrue(AppReviewAuth.sampleAttendance().isNotEmpty())
        assertTrue(AppReviewAuth.sampleHomework().isNotEmpty())
        assertTrue(AppReviewAuth.sampleNotices().isNotEmpty())
        assertTrue(AppReviewAuth.sampleMarks().isNotEmpty())
        assertTrue(AppReviewAuth.sampleSyllabus().isNotEmpty())
        assertTrue(AppReviewAuth.sampleTimetables().isNotEmpty())
        assertTrue(AppReviewAuth.sampleEvents().isNotEmpty())
        assertTrue(AppReviewAuth.sampleFees().isNotEmpty())
        assertTrue(AppReviewAuth.sampleTransportRoutes().isNotEmpty())
        assertTrue(AppReviewAuth.sampleLeaves().isNotEmpty())
        assertTrue(AppReviewAuth.sampleNotifications().isNotEmpty())
        assertTrue(AppReviewAuth.sampleSessions().isNotEmpty())
    }
}
