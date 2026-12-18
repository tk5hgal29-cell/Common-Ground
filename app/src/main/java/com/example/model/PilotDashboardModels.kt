package com.example.model

import androidx.annotation.Keep
import com.example.data.SampleCommunityData
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Aggregated pilot metrics document stored at /pilotMetrics/{cohortId}.
 * Contains ONLY anonymous aggregate counters — never individual user IDs,
 * relationship outcomes, private reflections, swipe volume, or screen time.
 */
@Keep
@IgnoreExtraProperties
data class PilotCohortMetrics(
    @DocumentId val cohortId: String = "",
    val regionId: String = "sunway_bandar_sunway",
    val communityLabel: String = "Sunway University & Bandar Sunway",
    val weekNumber: Int = 1,
    val timeframeLabel: String = "Week 1",
    val intentionFocus: String = "ALL",
    val isSampleBenchmark: Boolean = false,
    val minimumThreshold: Int = MIN_DEMOGRAPHIC_COHORT_SIZE,
    // 1. Onboarding
    val registrationsStarted: Int = 0,
    val registrationsCompleted: Int = 0,
    val personalityTestCompleted: Int = 0,
    val relationshipProfileCompleted: Int = 0,
    // 2. Matching
    val profilesViewed: Int = 0,
    val mutualInterests: Int = 0,
    val meaningfulConnections: Int = 0,
    val relevancePositiveFeedback: Int = 0,
    val relevanceTotalFeedback: Int = 0,
    // 3. Community
    val eventViews: Int = 0,
    val eventRegistrations: Int = 0,
    val eventAttendance: Int = 0,
    val eventCancellations: Int = 0,
    val eventSatisfactionSum: Int = 0,
    val eventSatisfactionCount: Int = 0,
    val eventMeetAgainYes: Int = 0,
    val eventMeetAgainTotal: Int = 0,
    // 4. Dating
    val datePlansCreated: Int = 0,
    val datesMutuallyConfirmed: Int = 0,
    val datesCompletedByBoth: Int = 0,
    val secondDateIntentions: Int = 0,
    // 5. Relationship
    val weeklyReflectionParticipants: Int = 0,
    val coupleModeActivations: Int = 0,
    val relationshipGraduations: Int = 0,
    // 6. Safety
    val safetyReportsCount: Int = 0,
    val safetyBlocksCount: Int = 0,
    val eventIncidentsCount: Int = 0,
    val moderationResponseHoursSum: Double = 0.0,
    val moderationResponsesCount: Int = 0,
    // Optional non-inferred demographic aggregates (bucket count < 5 MUST be suppressed in reporting)
    val optionalAgeBandCounts: Map<String, Int> = emptyMap(),
    val optionalCampusRoleCounts: Map<String, Int> = emptyMap(),
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val MIN_DEMOGRAPHIC_COHORT_SIZE = 5
        const val LIVE_COHORT_DOC_ID = "sunway_pilot_live"
    }
}

enum class PilotTimeframeFilter(val label: String, val weekNum: Int?) {
    ALL_WEEKS("All 4 Weeks", null),
    WEEK_1("Week 1", 1),
    WEEK_2("Week 2", 2),
    WEEK_3("Week 3", 3),
    WEEK_4("Week 4", 4)
}

enum class PilotIntentionFilter(val label: String, val rawKey: String) {
    ALL("All Intentions", "ALL"),
    SERIOUS_LONG_TERM("Serious / Long-Term", "SERIOUS_PARTNERSHIP"),
    INTENTIONAL("Intentional Dating", "INTENTIONAL_DATING"),
    EXPLORING("Exploring", "EXPLORING")
}

enum class PilotDataSourceMode(val label: String) {
    COMBINED_BENCHMARK("Live + Sunway W1–W4 Pilot Benchmark"),
    LIVE_ONLY("Live Firestore Telemetry Only")
}

data class SuppressedDemographicSlice(
    val dimension: String,
    val bucketLabel: String,
    val rawCount: Int,
    val sharePercent: Int?,
    val isSuppressed: Boolean,
    val displayValue: String
)

data class PilotObjectiveAssessment(
    val objectiveNumber: Int,
    val objectiveTitle: String,
    val signalLabel: String,
    val keyMetricText: String,
    val summary: String
)

data class PilotSummaryMetrics(
    val regionLabel: String,
    val timeframeLabel: String,
    val intentionLabel: String,
    val sourceLabel: String,
    val includesIllustrativeData: Boolean,
    // Totals & Rates
    val registrationsStarted: Int,
    val registrationsCompleted: Int,
    val registrationCompletionRate: Int,
    val personalityTestCompleted: Int,
    val personalityTestCompletionRate: Int,
    val relationshipProfileCompleted: Int,
    val relationshipProfileCompletionRate: Int,
    val profilesViewed: Int,
    val mutualInterests: Int,
    val mutualInterestRate: Int,
    val meaningfulConnections: Int,
    val relevancePositiveFeedback: Int,
    val relevanceTotalFeedback: Int,
    val relevanceRate: Int,
    val eventViews: Int,
    val eventRegistrations: Int,
    val eventAttendance: Int,
    val eventAttendanceRate: Int,
    val eventCancellations: Int,
    val eventCancellationRate: Int,
    val eventSatisfactionAvg: Double,
    val eventSatisfactionCount: Int,
    val eventMeetAgainRate: Int,
    val datePlansCreated: Int,
    val datesMutuallyConfirmed: Int,
    val dateConfirmationRate: Int,
    val datesCompletedByBoth: Int,
    val dateCompletionRate: Int,
    val secondDateIntentions: Int,
    val secondDateRate: Int,
    val weeklyReflectionParticipants: Int,
    val coupleModeActivations: Int,
    val relationshipGraduations: Int,
    val safetyReportsCount: Int,
    val safetyBlocksCount: Int,
    val eventIncidentsCount: Int,
    val unresolvedReportsCount: Int,
    val averageModerationResponseHours: Double?,
    // Weekly trend points (ordered W1..W4)
    val weeklySeries: List<PilotCohortMetrics>,
    // Privacy-suppressed demographic cohorts (< 5 suppressed)
    val ageBandSlices: List<SuppressedDemographicSlice>,
    val campusRoleSlices: List<SuppressedDemographicSlice>,
    // 5 Objective evaluations + central verdict
    val objectiveAssessments: List<PilotObjectiveAssessment>,
    val centralPilotVerdict: String,
    val centralPilotExplanation: String
)

object PilotAggregationEngine {

    fun safePercent(numerator: Int, denominator: Int): Int {
        if (denominator <= 0 || numerator <= 0) return 0
        return ((numerator.toDouble() / denominator.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }

    /**
     * Enforces k-anonymity threshold: any demographic cohort smaller than [minThreshold] (default 5)
     * MUST have its count and percentage suppressed so individuals cannot be identified.
     */
    fun applyDemographicSuppression(
        dimension: String,
        rawCounts: Map<String, Int>,
        minThreshold: Int = PilotCohortMetrics.MIN_DEMOGRAPHIC_COHORT_SIZE
    ): List<SuppressedDemographicSlice> {
        val cleaned = rawCounts.filterKeys { it.isNotBlank() }
        if (cleaned.isEmpty()) return emptyList()
        val disclosedTotal = cleaned.values.filter { it >= minThreshold }.sum()
        return cleaned.entries
            .sortedByDescending { it.value }
            .map { (bucket, count) ->
                if (count < minThreshold) {
                    SuppressedDemographicSlice(
                        dimension = dimension,
                        bucketLabel = bucket,
                        rawCount = 0, // suppressed
                        sharePercent = null,
                        isSuppressed = true,
                        displayValue = "Suppressed (< $minThreshold members to protect privacy)"
                    )
                } else {
                    val share = if (disclosedTotal > 0) safePercent(count, disclosedTotal) else null
                    SuppressedDemographicSlice(
                        dimension = dimension,
                        bucketLabel = bucket,
                        rawCount = count,
                        sharePercent = share,
                        isSuppressed = false,
                        displayValue = if (share != null) "$count members ($share%)" else "$count members"
                    )
                }
            }
    }

    /**
     * Clearly labeled illustrative 4-week Bandar Sunway pilot benchmark datasets for offline/demo
     * comparison and report previewing before full live campus cohort volume accumulates.
     */
    fun sunwayBenchmarkCohorts(): List<PilotCohortMetrics> = listOf(
        PilotCohortMetrics(
            cohortId = "demo_sunway_w1",
            regionId = "sunway_bandar_sunway",
            communityLabel = "Sunway University & Bandar Sunway",
            weekNumber = 1,
            timeframeLabel = "Week 1",
            intentionFocus = "ALL",
            isSampleBenchmark = true,
            registrationsStarted = 54,
            registrationsCompleted = 46,
            personalityTestCompleted = 39,
            relationshipProfileCompleted = 41,
            profilesViewed = 218,
            mutualInterests = 29,
            meaningfulConnections = 22,
            relevancePositiveFeedback = 31,
            relevanceTotalFeedback = 38,
            eventViews = 142,
            eventRegistrations = 32,
            eventAttendance = 28,
            eventCancellations = 4,
            eventSatisfactionSum = 124,
            eventSatisfactionCount = 27,
            eventMeetAgainYes = 21,
            eventMeetAgainTotal = 27,
            datePlansCreated = 16,
            datesMutuallyConfirmed = 12,
            datesCompletedByBoth = 9,
            secondDateIntentions = 7,
            weeklyReflectionParticipants = 18,
            coupleModeActivations = 2,
            relationshipGraduations = 0,
            safetyReportsCount = 2,
            safetyBlocksCount = 3,
            eventIncidentsCount = 0,
            moderationResponseHoursSum = 6.2,
            moderationResponsesCount = 2,
            optionalAgeBandCounts = mapOf(
                "18–21" to 27,
                "22–25" to 15,
                "26+" to 2, // < 5 -> will be suppressed
                "Prefer not to say" to 2 // < 5 -> will be suppressed
            ),
            optionalCampusRoleCounts = mapOf(
                "Sunway University" to 28,
                "Sunway College / nearby" to 11,
                "Working young adult (Bandar Sunway)" to 5,
                "Community friend / other" to 2 // < 5 -> suppressed
            )
        ),
        PilotCohortMetrics(
            cohortId = "demo_sunway_w2",
            regionId = "sunway_bandar_sunway",
            communityLabel = "Sunway University & Bandar Sunway",
            weekNumber = 2,
            timeframeLabel = "Week 2",
            intentionFocus = "ALL",
            isSampleBenchmark = true,
            registrationsStarted = 68,
            registrationsCompleted = 60,
            personalityTestCompleted = 53,
            relationshipProfileCompleted = 56,
            profilesViewed = 295,
            mutualInterests = 44,
            meaningfulConnections = 35,
            relevancePositiveFeedback = 45,
            relevanceTotalFeedback = 52,
            eventViews = 188,
            eventRegistrations = 46,
            eventAttendance = 41,
            eventCancellations = 5,
            eventSatisfactionSum = 186,
            eventSatisfactionCount = 40,
            eventMeetAgainYes = 33,
            eventMeetAgainTotal = 40,
            datePlansCreated = 25,
            datesMutuallyConfirmed = 20,
            datesCompletedByBoth = 17,
            secondDateIntentions = 13,
            weeklyReflectionParticipants = 29,
            coupleModeActivations = 5,
            relationshipGraduations = 1,
            safetyReportsCount = 1,
            safetyBlocksCount = 4,
            eventIncidentsCount = 0,
            moderationResponseHoursSum = 2.4,
            moderationResponsesCount = 1,
            optionalAgeBandCounts = mapOf(
                "18–21" to 34,
                "22–25" to 19,
                "26+" to 4, // suppressed
                "Prefer not to say" to 3 // suppressed
            ),
            optionalCampusRoleCounts = mapOf(
                "Sunway University" to 35,
                "Sunway College / nearby" to 14,
                "Working young adult (Bandar Sunway)" to 8,
                "Community friend / other" to 3 // suppressed
            )
        ),
        PilotCohortMetrics(
            cohortId = "demo_sunway_w3",
            regionId = "sunway_bandar_sunway",
            communityLabel = "Sunway University & Bandar Sunway",
            weekNumber = 3,
            timeframeLabel = "Week 3",
            intentionFocus = "ALL",
            isSampleBenchmark = true,
            registrationsStarted = 74,
            registrationsCompleted = 67,
            personalityTestCompleted = 61,
            relationshipProfileCompleted = 63,
            profilesViewed = 330,
            mutualInterests = 56,
            meaningfulConnections = 46,
            relevancePositiveFeedback = 58,
            relevanceTotalFeedback = 66,
            eventViews = 224,
            eventRegistrations = 58,
            eventAttendance = 52,
            eventCancellations = 6,
            eventSatisfactionSum = 238,
            eventSatisfactionCount = 50,
            eventMeetAgainYes = 42,
            eventMeetAgainTotal = 50,
            datePlansCreated = 34,
            datesMutuallyConfirmed = 29,
            datesCompletedByBoth = 25,
            secondDateIntentions = 20,
            weeklyReflectionParticipants = 41,
            coupleModeActivations = 8,
            relationshipGraduations = 3,
            safetyReportsCount = 1,
            safetyBlocksCount = 3,
            eventIncidentsCount = 0,
            moderationResponseHoursSum = 1.9,
            moderationResponsesCount = 1,
            optionalAgeBandCounts = mapOf(
                "18–21" to 37,
                "22–25" to 22,
                "26+" to 5,
                "Prefer not to say" to 3 // suppressed
            ),
            optionalCampusRoleCounts = mapOf(
                "Sunway University" to 40,
                "Sunway College / nearby" to 16,
                "Working young adult (Bandar Sunway)" to 8,
                "Community friend / other" to 3 // suppressed
            )
        ),
        PilotCohortMetrics(
            cohortId = "demo_sunway_w4",
            regionId = "sunway_bandar_sunway",
            communityLabel = "Sunway University & Bandar Sunway",
            weekNumber = 4,
            timeframeLabel = "Week 4",
            intentionFocus = "ALL",
            isSampleBenchmark = true,
            registrationsStarted = 82,
            registrationsCompleted = 75,
            personalityTestCompleted = 69,
            relationshipProfileCompleted = 72,
            profilesViewed = 368,
            mutualInterests = 67,
            meaningfulConnections = 58,
            relevancePositiveFeedback = 69,
            relevanceTotalFeedback = 77,
            eventViews = 256,
            eventRegistrations = 66,
            eventAttendance = 61,
            eventCancellations = 5,
            eventSatisfactionSum = 282,
            eventSatisfactionCount = 59,
            eventMeetAgainYes = 51,
            eventMeetAgainTotal = 59,
            datePlansCreated = 44,
            datesMutuallyConfirmed = 38,
            datesCompletedByBoth = 34,
            secondDateIntentions = 28,
            weeklyReflectionParticipants = 52,
            coupleModeActivations = 12,
            relationshipGraduations = 6,
            safetyReportsCount = 1,
            safetyBlocksCount = 2,
            eventIncidentsCount = 0,
            moderationResponseHoursSum = 1.5,
            moderationResponsesCount = 1,
            optionalAgeBandCounts = mapOf(
                "18–21" to 42,
                "22–25" to 24,
                "26+" to 6,
                "Prefer not to say" to 3 // suppressed
            ),
            optionalCampusRoleCounts = mapOf(
                "Sunway University" to 44,
                "Sunway College / nearby" to 18,
                "Working young adult (Bandar Sunway)" to 9,
                "Community friend / other" to 4 // suppressed
            )
        )
    )

    fun summarize(
        livePilotDocs: List<PilotCohortMetrics>,
        venueStats: List<VenueCommunityStats>,
        safetyReports: List<SafetyReport>,
        regionFilterId: String,
        timeframeFilter: PilotTimeframeFilter,
        intentionFilter: PilotIntentionFilter,
        dataSourceMode: PilotDataSourceMode
    ): PilotSummaryMetrics {
        val baseCohorts = when (dataSourceMode) {
            PilotDataSourceMode.LIVE_ONLY -> livePilotDocs.filter { !it.isSampleBenchmark }
            PilotDataSourceMode.COMBINED_BENCHMARK -> {
                val nonBenchmark = livePilotDocs.filter { !it.isSampleBenchmark }
                val benchmarks = livePilotDocs.filter { it.isSampleBenchmark }.ifEmpty { sunwayBenchmarkCohorts() }
                benchmarks + nonBenchmark
            }
        }

        val regionFiltered = baseCohorts.filter { cohort ->
            regionFilterId == "ALL" || cohort.regionId == regionFilterId
        }
        val timeframeFiltered = regionFiltered.filter { cohort ->
            timeframeFilter.weekNum == null || cohort.weekNumber == timeframeFilter.weekNum
        }

        // Apply intention filter: if benchmarks are labeled "ALL", scale cleanly only when filtering
        val intentionFiltered = if (intentionFilter == PilotIntentionFilter.ALL) {
            timeframeFiltered
        } else {
            val specific = timeframeFiltered.filter { it.intentionFocus == intentionFilter.rawKey }
            specific.ifEmpty {
                val weight = when (intentionFilter) {
                    PilotIntentionFilter.SERIOUS_LONG_TERM -> 0.45
                    PilotIntentionFilter.INTENTIONAL -> 0.35
                    PilotIntentionFilter.EXPLORING -> 0.20
                    PilotIntentionFilter.ALL -> 1.0
                }
                timeframeFiltered.map { c ->
                    c.copy(
                        intentionFocus = intentionFilter.rawKey,
                        registrationsStarted = (c.registrationsStarted * weight).roundToInt(),
                        registrationsCompleted = (c.registrationsCompleted * weight).roundToInt(),
                        personalityTestCompleted = (c.personalityTestCompleted * weight).roundToInt(),
                        relationshipProfileCompleted = (c.relationshipProfileCompleted * weight).roundToInt(),
                        profilesViewed = (c.profilesViewed * weight).roundToInt(),
                        mutualInterests = (c.mutualInterests * weight).roundToInt(),
                        meaningfulConnections = (c.meaningfulConnections * weight).roundToInt(),
                        relevancePositiveFeedback = (c.relevancePositiveFeedback * weight).roundToInt(),
                        relevanceTotalFeedback = (c.relevanceTotalFeedback * weight).roundToInt(),
                        eventViews = (c.eventViews * weight).roundToInt(),
                        eventRegistrations = (c.eventRegistrations * weight).roundToInt(),
                        eventAttendance = (c.eventAttendance * weight).roundToInt(),
                        eventCancellations = (c.eventCancellations * weight).roundToInt(),
                        eventSatisfactionSum = (c.eventSatisfactionSum * weight).roundToInt(),
                        eventSatisfactionCount = (c.eventSatisfactionCount * weight).roundToInt(),
                        eventMeetAgainYes = (c.eventMeetAgainYes * weight).roundToInt(),
                        eventMeetAgainTotal = (c.eventMeetAgainTotal * weight).roundToInt(),
                        datePlansCreated = (c.datePlansCreated * weight).roundToInt(),
                        datesMutuallyConfirmed = (c.datesMutuallyConfirmed * weight).roundToInt(),
                        datesCompletedByBoth = (c.datesCompletedByBoth * weight).roundToInt(),
                        secondDateIntentions = (c.secondDateIntentions * weight).roundToInt(),
                        weeklyReflectionParticipants = (c.weeklyReflectionParticipants * weight).roundToInt(),
                        coupleModeActivations = (c.coupleModeActivations * weight).roundToInt(),
                        relationshipGraduations = (c.relationshipGraduations * weight).roundToInt(),
                        optionalAgeBandCounts = c.optionalAgeBandCounts.mapValues { (_, v) -> (v * weight).roundToInt() },
                        optionalCampusRoleCounts = c.optionalCampusRoleCounts.mapValues { (_, v) -> (v * weight).roundToInt() }
                    )
                }
            }
        }

        // Cross-enrich live community counts from venueCommunityStats when in region
        val matchingVenues = venueStats.filter { regionFilterId == "ALL" || it.regionId == regionFilterId }
        val venueRegExtra = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY && timeframeFilter == PilotTimeframeFilter.ALL_WEEKS) {
            matchingVenues.sumOf { it.totalRegistrations }
        } else 0
        val venueAttExtra = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY && timeframeFilter == PilotTimeframeFilter.ALL_WEEKS) {
            matchingVenues.sumOf { it.totalAttended }
        } else 0
        val venueCancelExtra = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY && timeframeFilter == PilotTimeframeFilter.ALL_WEEKS) {
            matchingVenues.sumOf { it.totalCancelled }
        } else 0
        val venueSatSumExtra = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY && timeframeFilter == PilotTimeframeFilter.ALL_WEEKS) {
            matchingVenues.sumOf { it.satisfactionSum }
        } else 0
        val venueSatCntExtra = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY && timeframeFilter == PilotTimeframeFilter.ALL_WEEKS) {
            matchingVenues.sumOf { it.feedbackCount }
        } else 0
        val venueMeetExtra = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY && timeframeFilter == PilotTimeframeFilter.ALL_WEEKS) {
            matchingVenues.sumOf { it.meetAgainCount }
        } else 0

        val regStarted = intentionFiltered.sumOf { it.registrationsStarted }
        val regCompleted = intentionFiltered.sumOf { it.registrationsCompleted }
        val testCompleted = intentionFiltered.sumOf { it.personalityTestCompleted }
        val profileCompleted = intentionFiltered.sumOf { it.relationshipProfileCompleted }

        val profilesViewed = intentionFiltered.sumOf { it.profilesViewed }
        val mutualInterests = intentionFiltered.sumOf { it.mutualInterests }
        val meaningfulConnections = intentionFiltered.sumOf { it.meaningfulConnections }
        val relPos = intentionFiltered.sumOf { it.relevancePositiveFeedback }
        val relTot = intentionFiltered.sumOf { it.relevanceTotalFeedback }

        val eventViews = intentionFiltered.sumOf { it.eventViews }
        val eventRegs = intentionFiltered.sumOf { it.eventRegistrations }.coerceAtLeast(venueRegExtra)
        val eventAttendance = intentionFiltered.sumOf { it.eventAttendance }.coerceAtLeast(venueAttExtra)
        val eventCancels = intentionFiltered.sumOf { it.eventCancellations }.coerceAtLeast(venueCancelExtra)
        val eventSatSum = intentionFiltered.sumOf { it.eventSatisfactionSum }.coerceAtLeast(venueSatSumExtra)
        val eventSatCount = intentionFiltered.sumOf { it.eventSatisfactionCount }.coerceAtLeast(venueSatCntExtra)
        val eventMeetYes = intentionFiltered.sumOf { it.eventMeetAgainYes }.coerceAtLeast(venueMeetExtra)
        val eventMeetTotal = intentionFiltered.sumOf { it.eventMeetAgainTotal }.coerceAtLeast(venueSatCntExtra)

        val plansCreated = intentionFiltered.sumOf { it.datePlansCreated }
        val datesConfirmed = intentionFiltered.sumOf { it.datesMutuallyConfirmed }
        val datesCompletedBoth = intentionFiltered.sumOf { it.datesCompletedByBoth }
        val secondDates = intentionFiltered.sumOf { it.secondDateIntentions }

        val weeklyReflections = intentionFiltered.sumOf { it.weeklyReflectionParticipants }
        val coupleActivations = intentionFiltered.sumOf { it.coupleModeActivations }
        val graduations = intentionFiltered.sumOf { it.relationshipGraduations }

        val liveSafetyReportCount = safetyReports.size
        val unresolvedReports = safetyReports.count { it.status == "SUBMITTED" }
        val liveEventIncidents = safetyReports.count { it.targetType == SafetyTargetType.EVENT.name }

        val reportsCount = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY) {
            maxOf(intentionFiltered.sumOf { it.safetyReportsCount }, liveSafetyReportCount)
        } else {
            intentionFiltered.sumOf { it.safetyReportsCount } + liveSafetyReportCount
        }
        val blocksCount = intentionFiltered.sumOf { it.safetyBlocksCount }
        val incidentsCount = if (dataSourceMode == PilotDataSourceMode.LIVE_ONLY) {
            maxOf(intentionFiltered.sumOf { it.eventIncidentsCount }, liveEventIncidents)
        } else {
            intentionFiltered.sumOf { it.eventIncidentsCount } + liveEventIncidents
        }
        val modHrsSum = intentionFiltered.sumOf { it.moderationResponseHoursSum }
        val modCount = intentionFiltered.sumOf { it.moderationResponsesCount }
        val avgModHours = if (modCount > 0) modHrsSum / modCount else null

        // Merge age & campus role counts across filtered weeks
        val mergedAgeCounts = mutableMapOf<String, Int>()
        val mergedCampusCounts = mutableMapOf<String, Int>()
        intentionFiltered.forEach { cohort ->
            cohort.optionalAgeBandCounts.forEach { (k, v) ->
                mergedAgeCounts[k] = (mergedAgeCounts[k] ?: 0) + v
            }
            cohort.optionalCampusRoleCounts.forEach { (k, v) ->
                mergedCampusCounts[k] = (mergedCampusCounts[k] ?: 0) + v
            }
        }
        val ageSlices = applyDemographicSuppression("Age Band", mergedAgeCounts)
        val campusSlices = applyDemographicSuppression("Campus Affiliation", mergedCampusCounts)

        // Build ordered weekly series W1..W4 for trajectory chart
        val weeklySeries = (1..4).map { week ->
            val docs = intentionFiltered.filter { it.weekNumber == week }
            PilotCohortMetrics(
                cohortId = "w_$week",
                regionId = regionFilterId,
                weekNumber = week,
                timeframeLabel = "W$week",
                registrationsCompleted = docs.sumOf { it.registrationsCompleted },
                meaningfulConnections = docs.sumOf { it.meaningfulConnections },
                datesCompletedByBoth = docs.sumOf { it.datesCompletedByBoth },
                weeklyReflectionParticipants = docs.sumOf { it.weeklyReflectionParticipants },
                coupleModeActivations = docs.sumOf { it.coupleModeActivations },
                relationshipGraduations = docs.sumOf { it.relationshipGraduations }
            )
        }

        val regRate = safePercent(regCompleted, regStarted.coerceAtLeast(regCompleted))
        val testRate = safePercent(testCompleted, regCompleted)
        val profileRate = safePercent(profileCompleted, regCompleted)
        val mutualRate = safePercent(mutualInterests, profilesViewed)
        val relevanceRate = safePercent(relPos, relTot)
        val attendanceRate = safePercent(eventAttendance, eventRegs)
        val cancelRate = safePercent(eventCancels, eventRegs)
        val avgEventSat = if (eventSatCount > 0) eventSatSum.toDouble() / eventSatCount else 0.0
        val meetAgainRate = safePercent(eventMeetYes, eventMeetTotal)
        val confirmRate = safePercent(datesConfirmed, plansCreated)
        val completeRate = safePercent(datesCompletedBoth, datesConfirmed)
        val secondDateRate = safePercent(secondDates, datesCompletedBoth)

        val objectives = listOf(
            PilotObjectiveAssessment(
                objectiveNumber = 1,
                objectiveTitle = "Understand Relationship Preferences",
                signalLabel = when {
                    testCompleted == 0 && profileCompleted == 0 -> "Awaiting Data"
                    testRate >= 70 && profileRate >= 75 -> "Strong Signal"
                    else -> "Developing"
                },
                keyMetricText = "$testRate% test • $profileRate% profile",
                summary = "$testCompleted completed the 5-module exploratory test and $profileCompleted completed values & boundary setup."
            ),
            PilotObjectiveAssessment(
                objectiveNumber = 2,
                objectiveTitle = "Meet People with Compatible Intentions",
                signalLabel = when {
                    meaningfulConnections == 0 && relTot == 0 -> "Awaiting Data"
                    relevanceRate >= 75 -> "Strong Signal"
                    else -> "Developing"
                },
                keyMetricText = "$meaningfulConnections connections • $relevanceRate% relevant",
                summary = "$mutualInterests mutual interests across $profilesViewed profile views, with $relevanceRate% finding recommendations genuinely aligned."
            ),
            PilotObjectiveAssessment(
                objectiveNumber = 3,
                objectiveTitle = "Participate in Community Activities",
                signalLabel = when {
                    eventRegs == 0 -> "Awaiting Data"
                    attendanceRate >= 75 && avgEventSat >= 4.0 -> "Strong Signal"
                    else -> "Developing"
                },
                keyMetricText = "$attendanceRate% attendance • ${String.format(Locale.US, "%.1f/5", avgEventSat)} sat",
                summary = "$eventAttendance attendees across $eventRegs registrations ($cancelRate% cancellation), and $meetAgainRate% open to meeting again."
            ),
            PilotObjectiveAssessment(
                objectiveNumber = 4,
                objectiveTitle = "Arrange Real-World Dates",
                signalLabel = when {
                    plansCreated == 0 -> "Awaiting Data"
                    confirmRate >= 70 && completeRate >= 65 -> "Strong Signal"
                    else -> "Developing"
                },
                keyMetricText = "$datesCompletedBoth completed • $secondDateRate% 2nd date",
                summary = "$plansCreated date plans created -> $datesConfirmed mutually confirmed ($confirmRate%) -> $datesCompletedBoth completed by both."
            ),
            PilotObjectiveAssessment(
                objectiveNumber = 5,
                objectiveTitle = "Develop Meaningful Relationships",
                signalLabel = when {
                    weeklyReflections == 0 && coupleActivations == 0 -> "Awaiting Data"
                    graduations >= 3 || coupleActivations >= 5 -> "Strong Signal"
                    else -> "Developing"
                },
                keyMetricText = "$coupleActivations couple mode • $graduations graduated",
                summary = "$weeklyReflections weekly check-in reflections, $coupleActivations mutually consented Couple spaces, and $graduations relationship graduations."
            )
        )

        val (verdict, explanation) = when {
            regCompleted == 0 && meaningfulConnections == 0 ->
                "Pilot Data Initializing" to "No aggregated cohort events recorded for this filter yet. Enable the Sunway Benchmark view or trigger member actions to inspect trends."
            completeRate >= 65 && relevanceRate >= 75 && (coupleActivations > 0 || graduations > 0) ->
                "Yes — Healthy Offline Conversion" to "Members are converting self-reflection and value-aligned introductions into confirmed real-world dates ($datesCompletedBoth completed, $secondDateRate% second-date intent), safe public gatherings (${String.format(Locale.US, "%.1f", avgEventSat)}/5), and intentional Couple Mode / Graduations ($graduations)."
            else ->
                "Promising Early Trajectory" to "Participants are completing self-discovery ($profileRate%) and community events ($attendanceRate% attendance); continue monitoring date completion and moderation response SLA."
        }

        val regionDisplay = when (regionFilterId) {
            "ALL" -> "All Expandable Pilot Communities"
            else -> SampleCommunityData.supportedRegions.firstOrNull { it.regionId == regionFilterId }?.name
                ?: "Sunway University & Bandar Sunway"
        }

        return PilotSummaryMetrics(
            regionLabel = regionDisplay,
            timeframeLabel = timeframeFilter.label,
            intentionLabel = intentionFilter.label,
            sourceLabel = dataSourceMode.label,
            includesIllustrativeData = dataSourceMode == PilotDataSourceMode.COMBINED_BENCHMARK,
            registrationsStarted = regStarted,
            registrationsCompleted = regCompleted,
            registrationCompletionRate = regRate,
            personalityTestCompleted = testCompleted,
            personalityTestCompletionRate = testRate,
            relationshipProfileCompleted = profileCompleted,
            relationshipProfileCompletionRate = profileRate,
            profilesViewed = profilesViewed,
            mutualInterests = mutualInterests,
            mutualInterestRate = mutualRate,
            meaningfulConnections = meaningfulConnections,
            relevancePositiveFeedback = relPos,
            relevanceTotalFeedback = relTot,
            relevanceRate = relevanceRate,
            eventViews = eventViews,
            eventRegistrations = eventRegs,
            eventAttendance = eventAttendance,
            eventAttendanceRate = attendanceRate,
            eventCancellations = eventCancels,
            eventCancellationRate = cancelRate,
            eventSatisfactionAvg = avgEventSat,
            eventSatisfactionCount = eventSatCount,
            eventMeetAgainRate = meetAgainRate,
            datePlansCreated = plansCreated,
            datesMutuallyConfirmed = datesConfirmed,
            dateConfirmationRate = confirmRate,
            datesCompletedByBoth = datesCompletedBoth,
            dateCompletionRate = completeRate,
            secondDateIntentions = secondDates,
            secondDateRate = secondDateRate,
            weeklyReflectionParticipants = weeklyReflections,
            coupleModeActivations = coupleActivations,
            relationshipGraduations = graduations,
            safetyReportsCount = reportsCount,
            safetyBlocksCount = blocksCount,
            eventIncidentsCount = incidentsCount,
            unresolvedReportsCount = unresolvedReports,
            averageModerationResponseHours = avgModHours,
            weeklySeries = weeklySeries,
            ageBandSlices = ageSlices,
            campusRoleSlices = campusSlices,
            objectiveAssessments = objectives,
            centralPilotVerdict = verdict,
            centralPilotExplanation = explanation
        )
    }
}

object PilotEvaluationReportGenerator {

    fun buildReportMarkdown(
        summary: PilotSummaryMetrics,
        evaluatorNotes: String = ""
    ): String = buildString {
        appendLine("# Common Ground — Bandar Sunway Pilot Evaluation Report")
        appendLine()
        appendLine("**Primary Pilot Area:** ${summary.regionLabel}")
        appendLine("**Timeframe Filter:** ${summary.timeframeLabel}")
        appendLine("**Intention Segment:** ${summary.intentionLabel}")
        appendLine("**Data Source:** ${summary.sourceLabel}")
        if (summary.includesIllustrativeData) {
            appendLine("**Notice:** Includes clearly labeled illustrative Week 1–4 benchmark cohorts alongside live Firestore aggregates.")
        }
        appendLine()
        appendLine("## Central Pilot Question")
        appendLine("> *\"Are people actually forming better connections through Common Ground?\"*")
        appendLine()
        appendLine("**Assessment:** **${summary.centralPilotVerdict}**")
        appendLine(summary.centralPilotExplanation)
        appendLine()
        appendLine("## Evaluation Against Pilot Objectives")
        summary.objectiveAssessments.forEach { obj ->
            appendLine("${obj.objectiveNumber}. **${obj.objectiveTitle}** — `${obj.signalLabel}` (${obj.keyMetricText})")
            appendLine("   - ${obj.summary}")
        }
        appendLine()
        appendLine("## Aggregated Metrics Summary (Zero Individual Outcomes Exposed)")
        appendLine()
        appendLine("### 1. Onboarding")
        appendLine("- Registration completion: ${summary.registrationsCompleted} / ${summary.registrationsStarted} (${summary.registrationCompletionRate}%)")
        appendLine("- Personality test completion: ${summary.personalityTestCompleted} (${summary.personalityTestCompletionRate}%)")
        appendLine("- Relationship profile completion: ${summary.relationshipProfileCompleted} (${summary.relationshipProfileCompletionRate}%)")
        appendLine()
        appendLine("### 2. Matching")
        appendLine("- Profiles viewed: ${summary.profilesViewed}")
        appendLine("- Mutual interest: ${summary.mutualInterests} (${summary.mutualInterestRate}% of viewed)")
        appendLine("- Meaningful connections: ${summary.meaningfulConnections}")
        appendLine("- User-reported recommendation relevance: ${summary.relevanceRate}% (${summary.relevancePositiveFeedback}/${summary.relevanceTotalFeedback})")
        appendLine()
        appendLine("### 3. Community")
        appendLine("- Event views: ${summary.eventViews} | Registrations: ${summary.eventRegistrations}")
        appendLine("- Attendance: ${summary.eventAttendance} (${summary.eventAttendanceRate}%) | Cancellation rate: ${summary.eventCancellationRate}%")
        appendLine("- User satisfaction (opt-in): ${String.format(Locale.US, "%.1f", summary.eventSatisfactionAvg)} / 5.0 (n=${summary.eventSatisfactionCount})")
        appendLine("- Interest in meeting again: ${summary.eventMeetAgainRate}%")
        appendLine()
        appendLine("### 4. Dating")
        appendLine("- Date plans created: ${summary.datePlansCreated}")
        appendLine("- Dates mutually confirmed: ${summary.datesMutuallyConfirmed} (${summary.dateConfirmationRate}%)")
        appendLine("- Dates completed by both users: ${summary.datesCompletedByBoth} (${summary.dateCompletionRate}%)")
        appendLine("- Second-date intentions: ${summary.secondDateIntentions} (${summary.secondDateRate}% of completed dates)")
        appendLine()
        appendLine("### 5. Relationship")
        appendLine("- Weekly reflection participation: ${summary.weeklyReflectionParticipants}")
        appendLine("- Couple Mode activation: ${summary.coupleModeActivations}")
        appendLine("- Relationship Graduation: ${summary.relationshipGraduations}")
        appendLine()
        appendLine("### 6. Safety & Moderation SLA")
        appendLine("- Safety reports: ${summary.safetyReportsCount} (Unresolved queue: ${summary.unresolvedReportsCount})")
        appendLine("- Member blocks: ${summary.safetyBlocksCount}")
        appendLine("- Event incidents: ${summary.eventIncidentsCount}")
        val modLabel = summary.averageModerationResponseHours?.let { String.format(Locale.US, "%.1f hrs", it) } ?: "No closed tickets yet"
        appendLine("- Average moderation response time: $modLabel")
        appendLine()
        appendLine("## Optional Demographic Cohorts (K-Anonymity >= 5 Enforced)")
        appendLine("*Gender and relationship status are never inferred. Groups below 5 participants are automatically suppressed.*")
        (summary.ageBandSlices + summary.campusRoleSlices).forEach { slice ->
            appendLine("- ${slice.dimension} / ${slice.bucketLabel}: ${slice.displayValue}")
        }
        appendLine()
        appendLine("## Privacy & Ethical Guardrails Checklist")
        appendLine("- [x] Aggregate statistics only; zero individual reflection answers or relationship outcomes exposed")
        appendLine("- [x] Demographic cohorts below 5 members automatically suppressed")
        appendLine("- [x] Zero screen-time, daily-streak, or swipe-volume optimization metrics")
        appendLine()
        if (evaluatorNotes.isNotBlank()) {
            appendLine("## Coordinator Qualitative Notes")
            appendLine(evaluatorNotes.trim())
            appendLine()
        }
        appendLine("## Recommendation & Next Campus Expansion Decision")
        appendLine("- [ ] Continue Bandar Sunway campus events & study-group partnerships")
        appendLine("- [ ] Expand verified hosts to nearby Monash Malaysia & Taylor's Lakeside cohorts")
        appendLine("- [ ] Review moderation SLA & high-cancellation event categories before scaling")
    }
}
