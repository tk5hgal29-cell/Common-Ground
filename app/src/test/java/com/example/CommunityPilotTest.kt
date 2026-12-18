package com.example

import com.example.data.CommunityMapFilterEngine
import com.example.data.CommunityStatsFormatter
import com.example.data.GooglePlacesService
import com.example.data.SampleCommunityData
import com.example.model.BudgetTier
import com.example.model.CommunityActivityType
import com.example.model.CommunityEvent
import com.example.model.DistanceFilter
import com.example.model.EventDateWindow
import com.example.model.EventStatus
import com.example.model.GroupSizeFilter
import com.example.model.MapFilterCriteria
import com.example.model.SocialAtmosphere
import com.example.model.VenueCategory
import com.example.model.VenueCommunityStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityPilotTest {

    private val sunwayRegion = SampleCommunityData.supportedRegions.first {
        it.regionId == "sunway_bandar_sunway"
    }

    @Test
    fun `sunway pilot region and all 8 map categories are represented with clearly labeled demo fallback`() {
        assertTrue(sunwayRegion.isActivePilot)
        assertTrue(sunwayRegion.name.contains("Sunway University"))

        val places = CommunityMapFilterEngine.buildRegionPlaces(
            region = sunwayRegion,
            liveGooglePlaces = emptyList(),
            liveEvents = emptyList()
        )
        assertTrue(places.isNotEmpty())
        assertTrue(places.all { it.isSamplePlaceholder && it.sourceDisclaimer.contains("Demo", ignoreCase = true) })

        val categoriesPresent = places.map { it.category }.toSet()
        assertTrue(categoriesPresent.contains(VenueCategory.CAFE))
        assertTrue(categoriesPresent.contains(VenueCategory.RESTAURANT))
        assertTrue(categoriesPresent.contains(VenueCategory.PARK))
        assertTrue(categoriesPresent.contains(VenueCategory.BOOKSTORE))
        assertTrue(categoriesPresent.contains(VenueCategory.SPORTS))
        assertTrue(categoriesPresent.contains(VenueCategory.UNIVERSITY))
        assertTrue(categoriesPresent.contains(VenueCategory.SOCIAL_VENUE))
        assertTrue(categoriesPresent.contains(VenueCategory.EVENT))
    }

    @Test
    fun `map filter engine filters across all 6 dimensions and excludes blocked hosts`() {
        val approvedEvent = CommunityEvent(
            eventId = "ev_sunway_1",
            title = "Sunway Board Games Night",
            location = "Sunway Campus Hub",
            regionId = sunwayRegion.regionId,
            hostId = "host_1",
            coHostIds = listOf("cohost_1"),
            status = EventStatus.OPEN.name,
            activityType = CommunityActivityType.BOARD_GAMES.name,
            capacity = 5,
            budgetTier = BudgetTier.FREE.name,
            atmosphere = SocialAtmosphere.CASUAL_PLAYFUL.name,
            dateWindow = EventDateWindow.WEEKEND.name,
            distanceKm = 0.4
        )
        val blockedEvent = approvedEvent.copy(
            eventId = "ev_blocked",
            title = "Blocked Host Meetup",
            hostId = "bad_host"
        )

        val places = CommunityMapFilterEngine.buildRegionPlaces(
            region = sunwayRegion,
            liveGooglePlaces = emptyList(),
            liveEvents = listOf(approvedEvent, blockedEvent),
            blockedUserIds = setOf("bad_host")
        )
        assertFalse(places.any { it.linkedEventId == "ev_blocked" })
        assertTrue(places.any { it.linkedEventId == "ev_sunway_1" })

        val filtered = CommunityMapFilterEngine.filterPlaces(
            places = places,
            criteria = MapFilterCriteria(
                category = VenueCategory.EVENT,
                activityType = CommunityActivityType.BOARD_GAMES,
                distanceFilter = DistanceFilter.WALKABLE_500M,
                budgetFilter = BudgetTier.FREE,
                dateWindow = EventDateWindow.WEEKEND,
                groupSize = GroupSizeFilter.PILOT_SMALL,
                atmosphere = SocialAtmosphere.CASUAL_PLAYFUL
            )
        )
        assertEquals(1, filtered.size)
        assertEquals("ev_sunway_1", filtered.first().linkedEventId)
    }

    @Test
    fun `google places parser maps response cleanly without review scraping`() {
        val service = GooglePlacesService(apiKeyProvider = { "" })
        assertFalse(service.isApiKeyConfigured())

        val json = """
            {
              "places": [
                {
                  "id": "abc123",
                  "displayName": { "text": "Sunway Campus Roasters" },
                  "formattedAddress": "Bandar Sunway, Subang Jaya",
                  "location": { "latitude": 3.0685, "longitude": 101.6041 },
                  "primaryType": "cafe",
                  "priceLevel": "PRICE_LEVEL_INEXPENSIVE"
                }
              ]
            }
        """.trimIndent()
        val parsed = service.parsePlacesResponse(json, sunwayRegion)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("Sunway Campus Roasters", item.name)
        assertEquals(VenueCategory.CAFE, item.category)
        assertEquals(BudgetTier.LOW, item.budgetTier)
        assertTrue(item.isFromLivePlacesApi)
        assertFalse(item.isSamplePlaceholder)
    }

    @Test
    fun `anonymized venue community stats withhold aggregates below 5 feedback responses`() {
        val belowThreshold = VenueCommunityStats(
            venueId = "venue_sunway_cafe",
            venueName = "Demo Cafe",
            totalRegistrations = 10,
            totalAttended = 8,
            totalCancelled = 2,
            feedbackCount = 4,
            satisfactionSum = 18,
            futureInterestCount = 4,
            meetAgainCount = 3,
            minimumThreshold = 5
        )
        assertFalse(belowThreshold.hasSufficientData)
        val withheldMsg = CommunityStatsFormatter.summarizeStats(belowThreshold)
        assertTrue(withheldMsg.contains("Privacy threshold active"))
        assertFalse(withheldMsg.contains("Avg satisfaction"))

        val sufficient = belowThreshold.copy(feedbackCount = 5, satisfactionSum = 22)
        assertTrue(sufficient.hasSufficientData)
        val publicMsg = CommunityStatsFormatter.summarizeStats(sufficient)
        assertTrue(publicMsg.contains("Avg satisfaction 4.4/5"))
        assertTrue(publicMsg.contains("80% attended"))
    }
}
