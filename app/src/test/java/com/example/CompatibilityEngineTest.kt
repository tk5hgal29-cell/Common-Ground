package com.example

import com.example.data.CompatibilityEngine
import com.example.data.SampleCommunityData
import com.example.model.MatchEvaluationOutcome
import com.example.model.MatchFeedbackEntry
import com.example.model.MatchingPreferences
import com.example.model.PreferenceStrictness
import com.example.model.PublishedProfile
import com.example.model.RelationshipIntention
import com.example.model.SampleMatchProfile
import com.example.model.UserRelationshipProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityEngineTest {

    private fun baseUser(
        intention: RelationshipIntention = RelationshipIntention.SERIOUS_PARTNERSHIP,
        prefs: MatchingPreferences = MatchingPreferences()
    ) = UserRelationshipProfile(
        userId = "user_1",
        displayName = "Alex",
        intention = intention.name,
        values = listOf("Emotional Honesty", "Curiosity", "Kindness", "Growth Mindset", "Calm Presence"),
        communicationStyle = "Warm & Reflective",
        communicationFrequency = "Steady daily check-ins",
        personalSpaceNeed = "Balanced together & solo recharge",
        emotionalNeeds = listOf("Active listening", "Honest check-ins"),
        lifestylePreferences = listOf("Morning walks & coffee", "Outdoors & parks"),
        hobbies = listOf("Coffee & long walks", "Books & journaling"),
        preferredMeetingWays = listOf("Quiet coffee or tea chat", "Daytime park or botanical walk"),
        boundaries = listOf("Daytime first meetings in public spaces", "Slow, intentional pacing"),
        relationshipPace = "Steady, intentional steps",
        studyCareerPriority = "Balanced focus on growth & connection",
        matchingPreferences = prefs
    )

    @Test
    fun `conflicting intentions are filtered out even when strictness is flexible`() {
        val user = baseUser(
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP,
            prefs = MatchingPreferences(intentionStrictness = PreferenceStrictness.FLEXIBLE)
        )
        val cnmCandidate = SampleCommunityData.sampleMatches.first {
            it.id == "sample_leila"
        }
        val fwbCandidate = SampleMatchProfile(
            id = "sample_fwb",
            name = "Jordan",
            age = 24,
            contextLabel = "Grad Student",
            intention = RelationshipIntention.FWB_ADULT_DISCLOSED,
            coreValues = listOf("Honesty", "Respect"),
            interests = listOf("Coffee & long walks"),
            communicationStyle = "Direct & Thoughtful",
            lifestyleRhythm = "Quiet weeknights",
            boundaryHighlight = "Clear adult consent",
            bioSnippet = "Keeping things casual.",
            avatarInitials = "J",
            avatarToneIndex = 0
        )

        val cnmOutcome = CompatibilityEngine.evaluateSampleOutcome(user, cnmCandidate)
        val fwbOutcome = CompatibilityEngine.evaluateSampleOutcome(user, fwbCandidate)

        assertTrue(cnmOutcome is MatchEvaluationOutcome.FilteredOut)
        assertTrue(fwbOutcome is MatchEvaluationOutcome.FilteredOut)
    }

    @Test
    fun `mandatory intention strictness excludes adjacent intentions while flexible allows them`() {
        val devon = SampleCommunityData.sampleMatches.first { it.id == "sample_devon" } // INTENTIONAL_DATING

        val strictUser = baseUser(
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP,
            prefs = MatchingPreferences(intentionStrictness = PreferenceStrictness.MANDATORY)
        )
        val flexUser = baseUser(
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP,
            prefs = MatchingPreferences(intentionStrictness = PreferenceStrictness.FLEXIBLE)
        )

        val strictOutcome = CompatibilityEngine.evaluateSampleOutcome(strictUser, devon)
        val flexOutcome = CompatibilityEngine.evaluateSampleOutcome(flexUser, devon)

        assertTrue(strictOutcome is MatchEvaluationOutcome.FilteredOut)
        assertTrue(flexOutcome is MatchEvaluationOutcome.Recommended)
    }

    @Test
    fun `ranked values highlight #1 priority and explain without percentages`() {
        val user = baseUser(intention = RelationshipIntention.SERIOUS_PARTNERSHIP)
        val maya = SampleCommunityData.sampleMatches.first { it.id == "sample_maya" }

        val outcome = CompatibilityEngine.evaluateSampleOutcome(user, maya)
        assertTrue(outcome is MatchEvaluationOutcome.Recommended)
        val rec = (outcome as MatchEvaluationOutcome.Recommended).recommendation

        assertTrue(rec.rankedValueHighlights.any { it.contains("#1 top priority for you") })
        assertTrue(rec.sharedActivities.isNotEmpty())
        assertTrue(rec.suggestedFirstDateIdeas.isNotEmpty())
        val allText = (rec.recommendationReasons + rec.topicsWorthDiscussing + rec.rankedValueHighlights).joinToString(" ")
        assertFalse(allText.contains("%"))
        assertFalse(allText.contains("perfect partner", ignoreCase = true))
    }

    @Test
    fun `mandatory explicit dealbreaker filters out candidate missing required boundary`() {
        val user = baseUser(
            intention = RelationshipIntention.INTENTIONAL_DATING,
            prefs = MatchingPreferences(
                boundariesStrictness = PreferenceStrictness.MANDATORY,
                dealbreakers = listOf("Option to bring a friend (Buddy Mode)")
            )
        )
        val sam = SampleCommunityData.sampleMatches.first { it.id == "sample_sam" } // lacks Buddy Mode boundary
        val devon = SampleCommunityData.sampleMatches.first { it.id == "sample_devon" } // includes Buddy Mode boundary

        assertTrue(CompatibilityEngine.evaluateSampleOutcome(user, sam) is MatchEvaluationOutcome.FilteredOut)
        assertTrue(CompatibilityEngine.evaluateSampleOutcome(user, devon) is MatchEvaluationOutcome.Recommended)
    }

    @Test
    fun `communication frequency difference generates constructive explanation and discussion question`() {
        val user = baseUser(
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP,
            prefs = MatchingPreferences(communicationStrictness = PreferenceStrictness.FLEXIBLE)
        )
        val elena = SampleCommunityData.sampleMatches.first { it.id == "sample_elena" } // Unhurried every-other-day texts

        val outcome = CompatibilityEngine.evaluateSampleOutcome(user, elena)
        assertTrue(outcome is MatchEvaluationOutcome.Recommended)
        val rec = (outcome as MatchEvaluationOutcome.Recommended).recommendation

        assertTrue(rec.potentialDifferences.any { it.dimension == "Communication Frequency" })
        assertTrue(
            rec.topicsWorthDiscussing.any {
                it.contains("How do you balance regular communication and personal time?")
            }
        )
    }

    @Test
    fun `negative recommendation feedback lowers candidate priority below peer matches`() {
        val maya = SampleCommunityData.sampleMatches.first { it.id == "sample_maya" }
        val elena = SampleCommunityData.sampleMatches.first { it.id == "sample_elena" }

        val userWithFeedback = baseUser(
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP
        ).copy(
            matchFeedback = listOf(
                MatchFeedbackEntry(
                    candidateId = maya.id,
                    helpful = false,
                    reason = "Different lifestyle rhythm",
                    dateLabel = "Dec 6, 2026"
                )
            )
        )

        val (ranked, _) = CompatibilityEngine.rankAndFilterSamples(userWithFeedback, listOf(maya, elena))
        assertEquals(2, ranked.size)
        assertEquals(elena.id, ranked.first().first.id)
    }

    @Test
    fun `published peer evaluation uses only public fields and keeps unknown private dimensions transparent`() {
        val user = baseUser(intention = RelationshipIntention.INTENTIONAL_DATING)
        val peer = PublishedProfile(
            userId = "peer_99",
            published = true,
            approvedPublicProfileFields = mapOf(
                "displayName" to "Taylor",
                "profilePhoto" to "sage_leaf",
                "bio" to "Bookshop walks and tea."
            ),
            interests = listOf("Books & journaling", "Coffee & long walks"),
            publicPersonalitySummary = "",
            relationshipIntent = RelationshipIntention.INTENTIONAL_DATING.name,
            values = listOf("Emotional Honesty", "Curiosity")
        )

        val outcome = CompatibilityEngine.evaluatePublishedPeerOutcome(user, peer)
        assertTrue(outcome is MatchEvaluationOutcome.Recommended)
        val rec = (outcome as MatchEvaluationOutcome.Recommended).recommendation
        assertTrue(rec.sharedValues.contains("Emotional Honesty"))
        assertTrue(rec.similarCommunication.any { it.contains("private until connecting") })
    }
}
