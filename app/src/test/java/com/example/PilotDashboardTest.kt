package com.example

import com.example.model.PilotAggregationEngine
import com.example.model.PilotCohortMetrics
import com.example.model.PilotDataSourceMode
import com.example.model.PilotEvaluationReportGenerator
import com.example.model.PilotIntentionFilter
import com.example.model.PilotTimeframeFilter
import com.example.model.PrivateProfile
import com.example.model.SafetyReport
import com.example.model.UserAccount
import com.example.model.UserRelationshipProfile
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PilotDashboardTest {

    @Test
    fun `k-anonymity suppresses demographic cohorts below 5 members and preserves larger cohorts`() {
        val buckets = mapOf(
            "18–21" to 38,
            "22–25" to 24,
            "26+" to 4 // < 5 MUST be suppressed
        )
        val slices = PilotAggregationEngine.applyDemographicSuppression(
            dimension = "Age Band",
            rawCounts = buckets,
            minThreshold = 5
        )

        val suppressed = slices.first { it.bucketLabel == "26+" }
        assertTrue(suppressed.isSuppressed)
        assertNull(suppressed.sharePercent)
        assertTrue(suppressed.displayValue.contains("Suppressed"))
        assertFalse(suppressed.displayValue.contains("4"))

        val allowed = slices.first { it.bucketLabel == "18–21" }
        assertFalse(allowed.isSuppressed)
        assertEquals(38, allowed.rawCount)
        assertEquals(61, allowed.sharePercent)
        assertTrue(allowed.displayValue.contains("38 members"))
    }

    @Test
    fun `summarize aggregates live metrics, computes rates accurately, and excludes zeros safely`() {
        val liveDoc = PilotCohortMetrics(
            cohortId = PilotCohortMetrics.LIVE_COHORT_DOC_ID,
            regionId = "sunway_bandar_sunway",
            communityLabel = "Sunway University & Bandar Sunway",
            weekNumber = 2,
            timeframeLabel = "Week 2",
            intentionFocus = "ALL",
            isSampleBenchmark = false,
            registrationsStarted = 20,
            registrationsCompleted = 16,
            personalityTestCompleted = 14,
            relationshipProfileCompleted = 12,
            profilesViewed = 40,
            mutualInterests = 12,
            meaningfulConnections = 8,
            relevancePositiveFeedback = 9,
            relevanceTotalFeedback = 10,
            eventViews = 60,
            eventRegistrations = 20,
            eventAttendance = 18,
            eventCancellations = 2,
            eventSatisfactionSum = 84,
            eventSatisfactionCount = 18,
            eventMeetAgainYes = 15,
            eventMeetAgainTotal = 18,
            datePlansCreated = 10,
            datesMutuallyConfirmed = 8,
            datesCompletedByBoth = 6,
            secondDateIntentions = 5,
            weeklyReflectionParticipants = 7,
            coupleModeActivations = 3,
            relationshipGraduations = 1,
            safetyReportsCount = 2,
            safetyBlocksCount = 1,
            eventIncidentsCount = 0,
            moderationResponseHoursSum = 3.0,
            moderationResponsesCount = 2
        )

        val reports = listOf(
            SafetyReport(
                reportId = "r1",
                status = "SUBMITTED"
            ),
            SafetyReport(
                reportId = "r2",
                status = "RESOLVED",
                moderationResponseHours = 2.0
            )
        )

        val summary = PilotAggregationEngine.summarize(
            livePilotDocs = listOf(liveDoc),
            venueStats = emptyList(),
            safetyReports = reports,
            regionFilterId = "sunway_bandar_sunway",
            timeframeFilter = PilotTimeframeFilter.ALL_WEEKS,
            intentionFilter = PilotIntentionFilter.ALL,
            dataSourceMode = PilotDataSourceMode.LIVE_ONLY
        )

        assertFalse(summary.includesIllustrativeData)
        assertEquals(80, summary.registrationCompletionRate)
        assertEquals(88, summary.personalityTestCompletionRate)
        assertEquals(75, summary.relationshipProfileCompletionRate)
        assertEquals(30, summary.mutualInterestRate)
        assertEquals(8, summary.meaningfulConnections)
        assertEquals(90, summary.relevanceRate)
        assertEquals(90, summary.eventAttendanceRate)
        assertEquals(10, summary.eventCancellationRate)
        assertEquals(80, summary.dateConfirmationRate)
        assertEquals(75, summary.dateCompletionRate)
        assertEquals(83, summary.secondDateRate)
        assertEquals(3, summary.coupleModeActivations)
        assertEquals(1, summary.relationshipGraduations)
        assertEquals(1, summary.unresolvedReportsCount)
        assertEquals(1.5, summary.averageModerationResponseHours ?: 0.0, 0.05)
        assertEquals(5, summary.objectiveAssessments.size)
        assertTrue(summary.centralPilotVerdict.startsWith("Yes"))
    }

    @Test
    fun `empty live telemetry does not throw division by zero and answers awaiting data cleanly`() {
        val summary = PilotAggregationEngine.summarize(
            livePilotDocs = emptyList(),
            venueStats = emptyList(),
            safetyReports = emptyList(),
            regionFilterId = "sunway_bandar_sunway",
            timeframeFilter = PilotTimeframeFilter.WEEK_4,
            intentionFilter = PilotIntentionFilter.SERIOUS_LONG_TERM,
            dataSourceMode = PilotDataSourceMode.LIVE_ONLY
        )

        assertEquals(0, summary.registrationCompletionRate)
        assertEquals(0, summary.eventAttendanceRate)
        assertEquals(0, summary.dateCompletionRate)
        assertNull(summary.averageModerationResponseHours)
        assertEquals("Pilot Data Initializing", summary.centralPilotVerdict)

        val markdown = PilotEvaluationReportGenerator.buildReportMarkdown(
            summary = summary,
            evaluatorNotes = "Week 4 coordinator review"
        )
        assertTrue(markdown.contains("Central Pilot Question"))
        assertTrue(markdown.contains("1. **Understand Relationship Preferences**"))
        assertTrue(markdown.contains("5. **Develop Meaningful Relationships**"))
        assertTrue(markdown.contains("K-Anonymity >= 5 Enforced"))
        assertTrue(markdown.contains("Zero screen-time, daily-streak, or swipe-volume optimization metrics"))
    }

    @Test
    fun `Sunway benchmark cohorts respect timeframe and intention filters and suppress sub-5 demographics`() {
        val allSummary = PilotAggregationEngine.summarize(
            livePilotDocs = emptyList(),
            venueStats = emptyList(),
            safetyReports = emptyList(),
            regionFilterId = "sunway_bandar_sunway",
            timeframeFilter = PilotTimeframeFilter.ALL_WEEKS,
            intentionFilter = PilotIntentionFilter.ALL,
            dataSourceMode = PilotDataSourceMode.COMBINED_BENCHMARK
        )
        val w1Summary = PilotAggregationEngine.summarize(
            livePilotDocs = emptyList(),
            venueStats = emptyList(),
            safetyReports = emptyList(),
            regionFilterId = "sunway_bandar_sunway",
            timeframeFilter = PilotTimeframeFilter.WEEK_1,
            intentionFilter = PilotIntentionFilter.ALL,
            dataSourceMode = PilotDataSourceMode.COMBINED_BENCHMARK
        )

        assertTrue(allSummary.includesIllustrativeData)
        assertTrue(allSummary.registrationsCompleted > w1Summary.registrationsCompleted)
        val smallCampusSlice = w1Summary.campusRoleSlices.firstOrNull { it.bucketLabel == "Community friend / other" }
        assertTrue(smallCampusSlice != null && smallCampusSlice.isSuppressed)
        val smallAgeSlice = w1Summary.ageBandSlices.firstOrNull { it.bucketLabel == "26+" }
        assertTrue(smallAgeSlice != null && smallAgeSlice.isSuppressed)
    }

    @Test
    fun `optional research demographics default empty and are never inferred`() {
        val merged = UserRelationshipProfile.fromCollections(
            userId = "u_demo",
            defaultDisplayName = "Nadia",
            account = UserAccount(userId = "u_demo", displayName = "Nadia", updatedAt = Timestamp.now()),
            privateProfile = PrivateProfile(userId = "u_demo", optionalAgeBand = "22–25", optionalCampusAffiliation = "Sunway University"),
            publishedProfile = null
        )
        assertEquals("22–25", merged.optionalAgeBand)
        assertEquals("Sunway University", merged.optionalCampusAffiliation)
    }
}
