package com.example

import com.example.data.CompatibilityEngine
import com.example.model.AgreementCategory
import com.example.model.AgreementStatus
import com.example.model.AttendanceStatus
import com.example.model.CheckInStatus
import com.example.model.DatePlan
import com.example.model.EthicalMonetizationCatalog
import com.example.model.EventFeedback
import com.example.model.EventRegistration
import com.example.model.MatchEvaluationOutcome
import com.example.model.MatchingPreferences
import com.example.model.PlanStatus
import com.example.model.PreferenceStrictness
import com.example.model.PublishedProfile
import com.example.model.ReflectionType
import com.example.model.RelationshipAgreement
import com.example.model.RelationshipIntention
import com.example.model.RelationshipMode
import com.example.model.RelationshipReflection
import com.example.model.RelationshipStructure
import com.example.model.SharedRelationship
import com.example.model.SharedRelationshipStatus
import com.example.model.SuccessMetricsCalculator
import com.example.model.UserRelationshipProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StructureAgreementsMetricsTest {

    @Test
    fun `relationship intention and relationship structure stay distinct and incompatible structures are excluded`() {
        val monogamousSeriousUser = UserRelationshipProfile(
            userId = "u_mono",
            displayName = "Aria",
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP.name,
            relationshipStructure = RelationshipStructure.MONOGAMOUS.name,
            shareRelationshipStructurePublicly = false,
            matchingPreferences = MatchingPreferences(intentionStrictness = PreferenceStrictness.FLEXIBLE)
        )

        val openLongTermPeer = PublishedProfile(
            userId = "peer_open",
            published = true,
            approvedPublicProfileFields = mapOf("displayName" to "Rohan", "profilePhoto" to "coral_sun", "bio" to "Kind & clear."),
            relationshipIntent = RelationshipIntention.LONG_TERM_PARTNERSHIP.name,
            relationshipStructure = RelationshipStructure.ETHICAL_NON_MONOGAMY.name,
            values = listOf("Honesty")
        )

        val monogamousPeer = PublishedProfile(
            userId = "peer_mono",
            published = true,
            approvedPublicProfileFields = mapOf("displayName" to "Mei", "profilePhoto" to "sage_leaf", "bio" to "Warm & steady."),
            relationshipIntent = RelationshipIntention.LONG_TERM_PARTNERSHIP.name,
            relationshipStructure = RelationshipStructure.MONOGAMOUS.name,
            values = listOf("Honesty")
        )

        val incompatibleOutcome = CompatibilityEngine.evaluatePublishedPeerOutcome(monogamousSeriousUser, openLongTermPeer)
        val compatibleOutcome = CompatibilityEngine.evaluatePublishedPeerOutcome(monogamousSeriousUser, monogamousPeer)

        assertTrue(incompatibleOutcome is MatchEvaluationOutcome.FilteredOut)
        assertTrue(compatibleOutcome is MatchEvaluationOutcome.Recommended)
        val rec = (compatibleOutcome as MatchEvaluationOutcome.Recommended).recommendation
        assertEquals("Long-term partnership", rec.intentionLabel)
        assertEquals("Monogamous", rec.structureLabel)
    }

    @Test
    fun `agreement approval requires every affected partner and adult boundaries require opt-in`() {
        val partnerA = "uid_alice"
        val partnerB = "uid_bob"

        val proposedSingleConsent = RelationshipAgreement(
            agreementId = "agr_1",
            relationshipId = "rel_1",
            affectedPartnerIds = listOf(partnerA, partnerB),
            category = AgreementCategory.COMMUNICATION.name,
            title = "Quiet exam weeks",
            terms = "Check in once in the evening during finals week.",
            proposedByUid = partnerA,
            lastEditedByUid = partnerA,
            consentedUids = listOf(partnerA),
            consentDates = mapOf(partnerA to "Dec 7, 2026"),
            status = AgreementStatus.APPROVED.name // Even if status string were forged, invariant checks consentedUids
        )
        assertFalse(proposedSingleConsent.isApprovedByAll)
        assertEquals(listOf(partnerB), proposedSingleConsent.pendingPartnerIds())

        val mutuallyConsented = proposedSingleConsent.copy(
            consentedUids = listOf(partnerA, partnerB),
            consentDates = mapOf(partnerA to "Dec 7, 2026", partnerB to "Dec 7, 2026"),
            status = AgreementStatus.APPROVED.name
        )
        assertTrue(mutuallyConsented.isApprovedByAll)
        assertTrue(AgreementCategory.SEXUAL_BOUNDARIES.requiresExplicitAdultOptIn)
        assertFalse(AgreementCategory.COMMUNICATION.requiresExplicitAdultOptIn)
    }

    @Test
    fun `relationship graduation unlocks only after two partners independently confirm exclusivity`() {
        val oneConfirmed = SharedRelationship(
            relationshipId = "rel_ab",
            memberIds = listOf("alice", "bob"),
            initiatorId = "alice",
            partnerId = "bob",
            initiatorConsented = true,
            partnerConsented = true,
            status = SharedRelationshipStatus.ACTIVE.name,
            graduationConfirmedUids = listOf("alice")
        )
        assertFalse(oneConfirmed.isMutuallyGraduated)

        val bothConfirmed = oneConfirmed.copy(
            graduationConfirmedUids = listOf("alice", "bob"),
            graduatedAtLabel = "Dec 7, 2026"
        )
        assertTrue(bothConfirmed.isMutuallyGraduated)
    }

    @Test
    fun `success metrics calculator measures meaningful outcomes without swipe or screen time metrics`() {
        val profile = UserRelationshipProfile(
            userId = "alice",
            mode = RelationshipMode.GRADUATED.name,
            expressedInterestIds = listOf("peer_bob", "peer_maya")
        )
        val relationship = SharedRelationship(
            relationshipId = "rel_ab",
            memberIds = listOf("alice", "bob"),
            initiatorId = "alice",
            partnerId = "bob",
            initiatorConsented = true,
            partnerConsented = true,
            status = SharedRelationshipStatus.ACTIVE.name,
            graduationConfirmedUids = listOf("alice", "bob")
        )
        val agreement = RelationshipAgreement(
            agreementId = "agr_1",
            relationshipId = "rel_ab",
            affectedPartnerIds = listOf("alice", "bob"),
            status = AgreementStatus.APPROVED.name,
            consentedUids = listOf("alice", "bob")
        )
        val plans = listOf(
            DatePlan(planId = "p1", confirmationStatus = PlanStatus.COMPLETED.name),
            DatePlan(planId = "p2", confirmationStatus = PlanStatus.CONFIRMED.name)
        )
        val reflections = listOf(
            RelationshipReflection(
                reflectionId = "r1",
                reflectionType = ReflectionType.AFTER_DATE.name,
                privateAnswers = mapOf("comfortRating" to "5/5", "meetAgain" to "Yes, would enjoy meeting again")
            ),
            RelationshipReflection(
                reflectionId = "r2",
                reflectionType = ReflectionType.WEEKLY_CHECKIN.name
            )
        )
        val registrations = listOf(
            EventRegistration(
                id = "ev1_alice",
                checkInStatus = CheckInStatus.CHECKED_OUT.name,
                attendanceStatus = AttendanceStatus.ATTENDED.name
            )
        )
        val feedback = listOf(
            EventFeedback(
                id = "ev1_alice",
                attendanceOutcome = AttendanceStatus.ATTENDED.name,
                satisfactionRating = 5
            )
        )

        val summary = SuccessMetricsCalculator.calculate(
            profile = profile,
            relationships = listOf(relationship),
            agreements = listOf(agreement),
            datePlans = plans,
            reflections = reflections,
            registrations = registrations,
            eventFeedback = feedback
        )

        assertEquals(3, summary.meaningfulConnectionsCount)
        assertEquals(2, summary.realDatesCount)
        assertEquals(1, summary.secondDateIntentionsCount)
        assertEquals(2, summary.mutualProgressItemsCount)
        assertEquals("5.0 / 5.0", summary.averageSatisfactionLabel)
        assertTrue(summary.graduatedOrCoupleAchieved)
        assertEquals(1, summary.safeCommunityGatheringsCount)

        val labels = summary.tiles.map { it.label.lowercase() }
        assertFalse(labels.any { it.contains("swipe") || it.contains("screen time") })
        assertTrue(EthicalMonetizationCatalog.antiDarkPatternCommitments.any { it.contains("never", ignoreCase = true) })
        assertEquals(5, EthicalMonetizationCatalog.supportedEthicalOptions.size)
    }
}
