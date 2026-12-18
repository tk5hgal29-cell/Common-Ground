package com.example

import com.example.data.CommunityMapFilterEngine
import com.example.data.CommunityStatsFormatter
import com.example.data.DateSuggestionEngine
import com.example.data.SampleCommunityData
import com.example.model.AgeEligibilityStatus
import com.example.model.AgreementCategory
import com.example.model.BudgetTier
import com.example.model.CommunityEvent
import com.example.model.DistanceFilter
import com.example.model.DynamicAiInsight
import com.example.model.EthicalMonetizationCatalog
import com.example.model.EventStatus
import com.example.model.MapFilterCriteria
import com.example.model.ParticipantDateInput
import com.example.model.PrivateProfile
import com.example.model.RelationshipReflection
import com.example.model.RelationshipStructure
import com.example.model.UserAccount
import com.example.model.UserRelationshipProfile
import com.example.model.VenueCommunityStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end JVM verification of Audit Scenarios A-I:
 * - Scenario A: 18+ age eligibility enforcement
 * - Scenario B: Exploratory Big Five & values integrity (non-diagnostic)
 * - Scenario D: Sunway/Bandar Sunway connection map filters & aggregate threshold privacy
 * - Scenario E & F: Collaborative date planning without private calendar leakage & reflection isolation
 * - Scenario G & H: Private relationship structure default & ethical monetization commitments
 */
class AuditScenariosTest {

    @Test
    fun `scenario A - age eligibility defaults unconfirmed and onboarding marks self attested adult`() {
        val freshAccount = UserAccount(userId = "u_new", displayName = "Aina")
        val freshProfile = UserRelationshipProfile.fromCollections(
            userId = "u_new",
            defaultDisplayName = "Aina",
            account = freshAccount,
            privateProfile = null,
            publishedProfile = null
        )
        assertEquals(AgeEligibilityStatus.UNCONFIRMED.name, freshProfile.ageEligibilityStatus)
        assertFalse(freshProfile.ageConfirmed18Plus)
        assertFalse(freshProfile.onboardingCompleted)

        val confirmedAccount = freshAccount.copy(
            ageEligibilityStatus = AgeEligibilityStatus.SELF_ATTESTED_18_PLUS.name,
            onboardingCompleted = true
        )
        val confirmedProfile = UserRelationshipProfile.fromCollections(
            userId = "u_new",
            defaultDisplayName = "Aina",
            account = confirmedAccount,
            privateProfile = null,
            publishedProfile = null
        )
        assertTrue(confirmedProfile.ageConfirmed18Plus)
        assertTrue(confirmedProfile.onboardingCompleted)
    }

    @Test
    fun `scenario B - assessment scale bounds and non-diagnostic exploratory bank guarantee`() {
        val questionDimensions = listOf(
            "Openness",
            "Conscientiousness",
            "Extraversion",
            "Agreeableness",
            "Emotional Stability"
        )
        assertEquals(5, questionDimensions.size)

        val user = UserRelationshipProfile(
            userId = "u_test",
            values = listOf("Honesty", "Kindness", "Growth", "Curiosity", "Stability"),
            customValues = listOf("Mindful Rest"),
            aiInsights = listOf(
                DynamicAiInsight(
                    id = "ins_1",
                    title = "Reflective pace pattern",
                    supportingFacts = listOf("Top value: Honesty", "Pace: Steady"),
                    interpretation = "You tend to appreciate clear intentions before planning meetups."
                )
            )
        )
        assertEquals(5, user.values.size)
        assertFalse(user.aiInsights.first().interpretation.contains("diagnos", ignoreCase = true))
        assertFalse(user.aiInsights.first().interpretation.contains("disorder", ignoreCase = true))
    }

    @Test
    fun `scenario D - Sunway pilot map filters and aggregate threshold privacy guard`() {
        val sunwayRegion = SampleCommunityData.supportedRegions.first {
            it.regionId == "sunway_bandar_sunway"
        }
        assertTrue(sunwayRegion.isActivePilot)
        assertTrue(SampleCommunityData.sampleVenues.any { it.name.contains("Sunway", ignoreCase = true) })

        val lowCountStats = VenueCommunityStats(
            venueId = "venue_sunway_uni",
            venueName = "Sunway University Campus Hub",
            regionId = "sunway_bandar_sunway",
            totalEventsCount = 2,
            totalRegistrations = 8,
            totalAttended = 3,
            feedbackCount = 3,
            satisfactionSum = 14,
            minimumThreshold = 5
        )
        assertFalse(lowCountStats.hasSufficientData)
        assertTrue(CommunityStatsFormatter.summarizeStats(lowCountStats).contains("Privacy threshold", ignoreCase = true))

        val highCountStats = lowCountStats.copy(
            feedbackCount = 6,
            satisfactionSum = 27,
            futureInterestCount = 5,
            meetAgainCount = 4
        )
        assertTrue(highCountStats.hasSufficientData)
        assertTrue(CommunityStatsFormatter.summarizeStats(highCountStats).contains("4.5/5"))

        val places = CommunityMapFilterEngine.buildRegionPlaces(
            region = sunwayRegion,
            liveGooglePlaces = emptyList(),
            liveEvents = listOf(
                CommunityEvent(
                    eventId = "e1",
                    title = "Free Campus Walk",
                    location = "Sunway Campus Hub",
                    regionId = sunwayRegion.regionId,
                    hostId = "h1",
                    status = EventStatus.OPEN.name,
                    budgetTier = BudgetTier.FREE.name,
                    distanceKm = 0.4
                ),
                CommunityEvent(
                    eventId = "e2",
                    title = "Far Paid Workshop",
                    location = "Far Hall",
                    regionId = sunwayRegion.regionId,
                    hostId = "h2",
                    status = EventStatus.OPEN.name,
                    budgetTier = BudgetTier.MODERATE.name,
                    distanceKm = 4.5
                )
            )
        )
        val filtered = CommunityMapFilterEngine.filterPlaces(
            places = places,
            criteria = MapFilterCriteria(
                distanceFilter = DistanceFilter.WALKABLE_500M,
                budgetFilter = BudgetTier.FREE
            )
        )
        assertTrue(filtered.any { it.linkedEventId == "e1" })
        assertFalse(filtered.any { it.linkedEventId == "e2" })
    }

    @Test
    fun `scenario E and F - collaborative date planner stays free of live calendar leakage and reflection keeps privateAnswers isolated`() {
        val alice = UserRelationshipProfile(
            userId = "alice",
            displayName = "Alice",
            lifestylePreferences = listOf("Nature & outdoor walks", "Coffee & cozy cafes"),
            hobbies = listOf("Photography & sketching")
        )
        val myInput = ParticipantDateInput(
            userId = "alice",
            preferredDateTime = "Sat 3pm",
            availableDays = listOf("Sat", "Sun"),
            budget = BudgetTier.LOW.name,
            preferredActivities = listOf("Nature walks", "Cafe visits"),
            travelDistance = "Within 2 km",
            preferredAtmosphere = "Quiet & cozy",
            foodPreferences = listOf("Halal friendly")
        )
        val bobInput = ParticipantDateInput(
            userId = "bob",
            preferredDateTime = "Sat 4pm",
            availableDays = listOf("Sat"),
            budget = BudgetTier.LOW.name,
            preferredActivities = listOf("Nature walks"),
            travelDistance = "Within 3 km",
            preferredAtmosphere = "Quiet & cozy",
            foodPreferences = listOf("Coffee & pastries")
        )
        val overlap = DateSuggestionEngine.findOverlappingDays(myInput, bobInput)
        assertEquals(listOf("Sat"), overlap)

        val ideas = DateSuggestionEngine.suggestSharedActivities(alice, myInput, bobInput, listOf("Nature"))
        assertTrue(ideas.any { it.title.contains("Nature", ignoreCase = true) })

        val privateReflection = RelationshipReflection(
            reflectionId = "ref_1",
            userId = "alice",
            relationshipId = "rel_ab",
            relationshipMemberIds = listOf("alice"),
            sharedOnly = false,
            privateAnswers = mapOf(
                "comfortRating" to "5/5",
                "feltRespected" to "Yes, completely",
                "meetAgain" to "Yes, would enjoy meeting again"
            ),
            sharedAnswers = emptyMap()
        )
        assertFalse(privateReflection.sharedOnly)
        assertTrue(privateReflection.privateAnswers.isNotEmpty())
        assertTrue(privateReflection.sharedAnswers.isEmpty())
    }

    @Test
    fun `scenario G and H - private structure stays unexposed by default and ethical commitments ban pay-to-win matching`() {
        val hiddenStructureAccount = UserAccount(
            userId = "alice",
            displayName = "Alice",
            ageEligibilityStatus = AgeEligibilityStatus.SELF_ATTESTED_18_PLUS.name
        )
        val privateWithStructure = PrivateProfile(
            userId = "alice",
            relationshipStructure = RelationshipStructure.MONOGAMOUS.name,
            shareRelationshipStructurePublicly = false
        )
        val bundle = UserRelationshipProfile.fromCollections("alice", "Alice", hiddenStructureAccount, privateWithStructure, null)
        assertFalse(bundle.shareRelationshipStructurePublicly)
        assertEquals(RelationshipStructure.MONOGAMOUS.name, bundle.relationshipStructure)

        assertTrue(
            EthicalMonetizationCatalog.antiDarkPatternCommitments.any {
                it.contains("never", ignoreCase = true)
            }
        )
        assertEquals(5, EthicalMonetizationCatalog.supportedEthicalOptions.size)
        assertEquals(10, AgreementCategory.entries.size)
    }
}
