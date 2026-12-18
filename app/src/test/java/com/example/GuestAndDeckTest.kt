package com.example

import com.example.data.CompatibilityEngine
import com.example.data.SampleCommunityData
import com.example.model.AfterDateReflectionDraft
import com.example.model.BudgetTier
import com.example.model.CommunityActivityType
import com.example.model.EventDateWindow
import com.example.model.RegistrationStatus
import com.example.model.SocialAtmosphere
import com.example.model.UserRelationshipProfile
import com.example.ui.components.DAILY_DECK_LIMIT
import com.example.viewmodel.CommonGroundViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GuestAndDeckTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `guest preview initializes without firestore and allows local drafts while gating cloud actions`() {
        val vm = CommonGroundViewModel(
            repository = null,
            communityRepo = null,
            currentUserId = "guest_local",
            defaultDisplayName = "Guest Explorer",
            isGuestMode = true
        )

        val profileState = vm.profileState.value
        assertTrue(profileState is UiState.Success)
        val guestProfile = (profileState as UiState.Success<UserRelationshipProfile>).data
        assertTrue(guestProfile.onboardingCompleted)
        assertTrue(guestProfile.ageConfirmed18Plus)
        assertTrue(vm.eventsState.value.isNotEmpty())

        // Local interest toggle updates guest profile in memory
        vm.toggleExpressInterest(guestProfile, "sample_maya", "Maya")
        val afterInterest = (vm.profileState.value as UiState.Success).data
        assertTrue(afterInterest.expressedInterestIds.contains("sample_maya"))

        // Local date plan draft works offline
        vm.createDatePlan(
            partnerName = "Maya",
            partnerUid = null,
            activityTitle = "Daytime botanical walk",
            location = "Demo Public Park — Sunway Green Trail",
            venueCategory = "Park",
            budgetTier = BudgetTier.FREE,
            dateTime = "Sat 10:00 AM",
            notes = "Meet at main trail entrance",
            buddyModeFriendly = true
        )
        val plans = (vm.datePlansState.value as UiState.Success).data
        assertEquals(1, plans.size)
        assertEquals("Maya", plans.first().partnerName)

        // Local reflection draft works offline
        vm.submitAfterDateReflection(
            title = "Walk with Maya",
            feelingTone = "Calm & Seen",
            draft = AfterDateReflectionDraft(
                comfortRating = 5,
                enjoyedMost = "Unhurried conversation",
                feltRespected = "Yes",
                meetAgain = "Yes — interested"
            ),
            activeRelationship = null
        )
        val reflections = (vm.reflectionsState.value as UiState.Success).data
        assertEquals(1, reflections.size)

        // Cloud/social actions require Google Sign-In
        vm.rsvpToEvent(
            event = SampleCommunityData.guestPreviewEvents.first(),
            status = RegistrationStatus.REGISTERED,
            participantName = "Guest Explorer"
        )
        assertTrue(vm.statusMessage.value?.contains("Sign in with Google", ignoreCase = true) == true)

        vm.inviteRelationship("peer_123", "Peer")
        assertTrue(vm.statusMessage.value?.contains("Sign in with Google", ignoreCase = true) == true)

        vm.submitOrPublishEvent(
            title = "Coffee Circle",
            description = "Small group meetup",
            location = "Demo Cafe",
            regionId = "sunway_bandar_sunway",
            venueId = "venue_sunway_cafe",
            activityType = CommunityActivityType.CAFE_MEETUP,
            date = "Sun 11 AM",
            dateWindow = EventDateWindow.WEEKEND,
            capacity = 5,
            coHostId = "co_1",
            coHostName = "Sam",
            hostDisplayName = "Guest Explorer",
            costLabel = "Free",
            budgetTier = BudgetTier.FREE,
            atmosphere = SocialAtmosphere.QUIET_COZY,
            distanceKm = 0.5,
            safetyInformation = "Public cafe"
        )
        assertTrue(vm.statusMessage.value?.contains("Sign in with Google", ignoreCase = true) == true)
    }

    @Test
    fun `daily deck cap limits swipe deck to five explainable matches`() {
        val guestProfile = SampleCommunityData.defaultGuestProfile()
        val (rankedSamples, _) = CompatibilityEngine.rankAndFilterSamples(
            guestProfile,
            SampleCommunityData.sampleMatches
        )
        val cappedDeck = rankedSamples.take(DAILY_DECK_LIMIT)

        assertEquals(5, DAILY_DECK_LIMIT)
        assertTrue(cappedDeck.size <= DAILY_DECK_LIMIT)
        assertTrue(cappedDeck.isNotEmpty())
        cappedDeck.forEach { (_, rec) ->
            assertTrue(rec.recommendationReasons.isNotEmpty())
        }
    }
}
