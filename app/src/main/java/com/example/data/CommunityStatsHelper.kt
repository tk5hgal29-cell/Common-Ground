package com.example.data

import com.example.model.BudgetTier
import com.example.model.CommunityActivityType
import com.example.model.CommunityEvent
import com.example.model.CommunityRegion
import com.example.model.EventDateWindow
import com.example.model.EventStatus
import com.example.model.GroupSizeFilter
import com.example.model.MapFilterCriteria
import com.example.model.MapPlaceItem
import com.example.model.SampleVenue
import com.example.model.SocialAtmosphere
import com.example.model.VenueCategory
import com.example.model.VenueCommunityStats

object CommunityMapFilterEngine {

    fun buildRegionPlaces(
        region: CommunityRegion,
        liveGooglePlaces: List<MapPlaceItem>,
        liveEvents: List<CommunityEvent>,
        sampleVenues: List<SampleVenue> = SampleCommunityData.sampleVenues,
        blockedUserIds: Set<String> = emptySet()
    ): List<MapPlaceItem> {
        val basePlaces = if (liveGooglePlaces.isNotEmpty()) {
            liveGooglePlaces.filter { it.regionId == region.regionId }
        } else {
            sampleVenues
                .filter { it.regionId == region.regionId }
                .map { sample -> sample.toMapPlaceItem() }
        }

        val visibleEvents = liveEvents.filter { event ->
            event.regionId == region.regionId &&
                !blockedUserIds.contains(event.hostId) &&
                (event.status == EventStatus.OPEN.name || event.status == EventStatus.FULL.name)
        }

        val eventPins = visibleEvents.mapIndexed { idx, event ->
            val offsetAngle = (idx * 1.2)
            val px = (0.50f + 0.18f * kotlin.math.cos(offsetAngle).toFloat()).coerceIn(0.14f, 0.86f)
            val py = (0.50f + 0.18f * kotlin.math.sin(offsetAngle).toFloat()).coerceIn(0.14f, 0.86f)
            MapPlaceItem(
                id = "event_pin_${event.eventId}",
                regionId = event.regionId,
                name = event.title,
                category = VenueCategory.EVENT,
                neighborhood = event.location,
                distanceKm = event.distanceKm,
                atmosphere = SocialAtmosphere.fromRaw(event.atmosphere),
                budgetTier = BudgetTier.fromRaw(event.budgetTier),
                activityTypes = listOf(CommunityActivityType.fromRaw(event.activityType)),
                suggestedActivity = event.title,
                upcomingEventTitle = "${event.date} • ${event.registeredCount}/${event.capacity} joined",
                upcomingEventDateWindow = EventDateWindow.fromRaw(event.dateWindow),
                typicalGroupSize = event.capacity,
                buddyModeWelcomed = true,
                isFromLivePlacesApi = false,
                isSamplePlaceholder = false,
                sourceDisclaimer = "Live Approved Community Event",
                latitude = region.centerLat,
                longitude = region.centerLng,
                mapX = px,
                mapY = py,
                linkedEventId = event.eventId
            )
        }

        return eventPins + basePlaces
    }

    fun filterPlaces(places: List<MapPlaceItem>, criteria: MapFilterCriteria): List<MapPlaceItem> {
        return places.filter { item ->
            val categoryOk = criteria.category == VenueCategory.ALL || item.category == criteria.category
            val activityOk = criteria.activityType == null || item.activityTypes.contains(criteria.activityType)
            val distanceOk = item.distanceKm <= criteria.distanceFilter.maxKm
            val budgetOk = criteria.budgetFilter == null || item.budgetTier == criteria.budgetFilter
            val dateOk = criteria.dateWindow == EventDateWindow.ANY || item.upcomingEventDateWindow == criteria.dateWindow
            val groupSizeOk = when (criteria.groupSize) {
                GroupSizeFilter.ANY -> true
                GroupSizeFilter.PILOT_SMALL -> item.typicalGroupSize in 2..6
                GroupSizeFilter.MEDIUM -> item.typicalGroupSize in 7..24
            }
            val atmosphereOk = criteria.atmosphere == null || item.atmosphere == criteria.atmosphere
            categoryOk && activityOk && distanceOk && budgetOk && dateOk && groupSizeOk && atmosphereOk
        }
    }

    fun SampleVenue.toMapPlaceItem(): MapPlaceItem = MapPlaceItem(
        id = id,
        regionId = regionId,
        name = name,
        category = category,
        neighborhood = neighborhood,
        distanceKm = distanceKm,
        atmosphere = atmosphere,
        budgetTier = budgetTier,
        activityTypes = activityTypes,
        suggestedActivity = suggestedActivity,
        upcomingEventTitle = upcomingEvent,
        upcomingEventDateWindow = dateWindow,
        typicalGroupSize = typicalGroupSize,
        buddyModeWelcomed = buddyModeWelcomed,
        isFromLivePlacesApi = false,
        isSamplePlaceholder = true,
        sourceDisclaimer = "Demo / Sample Location (Not a real business listing)",
        latitude = latitude,
        longitude = longitude,
        mapX = mapX,
        mapY = mapY
    )
}

object CommunityStatsFormatter {
    const val MIN_PUBLIC_THRESHOLD = 5

    fun summarizeStats(stats: VenueCommunityStats): String {
        if (!stats.hasSufficientData) {
            val remaining = (stats.minimumThreshold - stats.feedbackCount).coerceAtLeast(1)
            return "Privacy threshold active: needs $remaining more opt-in reflection(s) before anonymized averages are displayed."
        }
        val avgSat = String.format(java.util.Locale.US, "%.1f", stats.averageSatisfaction)
        return "Avg satisfaction $avgSat/5 • ${stats.attendanceRatePercent}% attended • ${stats.cancellationRatePercent}% cancelled • ${stats.futureInterestRatePercent}% want future events • ${stats.meetAgainRatePercent}% open to meeting again"
    }
}
