package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CommunityMapFilterEngine
import com.example.data.CommunityStatsFormatter
import com.example.data.PlacesFetchResult
import com.example.data.SampleCommunityData
import com.example.model.BudgetTier
import com.example.model.CommunityActivityType
import com.example.model.CommunityEvent
import com.example.model.CommunityRegion
import com.example.model.DistanceFilter
import com.example.model.EventDateWindow
import com.example.model.GroupSizeFilter
import com.example.model.MapFilterCriteria
import com.example.model.MapPlaceItem
import com.example.model.SafetyBlock
import com.example.model.SocialAtmosphere
import com.example.model.VenueCategory
import com.example.model.VenueCommunityStats
import com.example.ui.components.EmergencySafetySheetDialog
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.WarmSectionCard
import com.example.viewmodel.DateDraftPrefill
import kotlin.math.hypot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapScreen(
    activeRegion: CommunityRegion,
    mapFilter: MapFilterCriteria,
    placesFetchResult: PlacesFetchResult,
    liveEvents: List<CommunityEvent>,
    safetyBlocks: List<SafetyBlock>,
    venueStats: List<VenueCommunityStats>,
    precomputedFilteredPlaces: List<MapPlaceItem>? = null,
    onSelectRegion: (CommunityRegion) -> Unit,
    onUpdateFilter: (MapFilterCriteria) -> Unit,
    onRefreshPlaces: () -> Unit,
    onUnblockUser: (String) -> Unit,
    onOpenCommunityEvents: () -> Unit,
    onUseVenueInPlanner: (DateDraftPrefill) -> Unit
) {
    val context = LocalContext.current
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showSafetySheet by remember { mutableStateOf(false) }

    val filteredPlaces = remember(precomputedFilteredPlaces, activeRegion, placesFetchResult, liveEvents, safetyBlocks, mapFilter) {
        if (precomputedFilteredPlaces != null) {
            precomputedFilteredPlaces
        } else {
            val blockedIds = safetyBlocks.map { it.blockedUserId }.toSet()
            val allRegionPlaces = CommunityMapFilterEngine.buildRegionPlaces(
                region = activeRegion,
                liveGooglePlaces = placesFetchResult.places,
                liveEvents = liveEvents,
                blockedUserIds = blockedIds
            )
            CommunityMapFilterEngine.filterPlaces(allRegionPlaces, mapFilter)
        }
    }

    var selectedPlaceId by remember(activeRegion.regionId) {
        mutableStateOf(filteredPlaces.firstOrNull()?.id.orEmpty())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "EXPLORE • CONNECTION MAP",
                title = activeRegion.name,
                subtitle = "${activeRegion.cityCountry} • Public cafes, parks, bookstores, campus spaces & community events.",
                icon = Icons.Outlined.LocationOn
            )
        }

        // Expandable Region Selector (Sunway Pilot + Upcoming Hubs)
        item {
            WarmSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Community Region", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = onRefreshPlaces, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh places", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync")
                        }
                        TextButton(onClick = { showSafetySheet = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.LocalPolice, contentDescription = "Emergency & Safety", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Safety")
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SampleCommunityData.supportedRegions.forEach { region ->
                        FilterChip(
                            selected = region.regionId == activeRegion.regionId,
                            onClick = { onSelectRegion(region) },
                            label = {
                                Text(if (region.isActivePilot) "${region.name} (Pilot)" else region.name)
                            },
                            modifier = Modifier.testTag("region_chip_${region.regionId}")
                        )
                    }
                }
                Text(
                    text = activeRegion.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Places API vs Clearly Labeled Mock Location Notice
        item {
            SampleDataBanner(
                title = if (placesFetchResult.livePlacesLoaded) {
                    "Google Places Connected (${activeRegion.name})"
                } else {
                    "Clearly Labeled Demo Locations (Fallback Mode)"
                },
                subtitle = placesFetchResult.statusNote
            )
        }

        // 9 Map Categories + Expandable 6-Dimension Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VenueCategory.entries.forEach { category ->
                        FilterChip(
                            selected = mapFilter.category == category,
                            onClick = { onUpdateFilter(mapFilter.copy(category = category)) },
                            label = { Text(category.label) },
                            modifier = Modifier.testTag("map_filter_${category.name.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_map_filters")
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showAdvancedFilters) "Hide Filters" else "Activity, Distance, Budget & Mood")
                    }
                    if (mapFilter != MapFilterCriteria()) {
                        TextButton(
                            onClick = { onUpdateFilter(MapFilterCriteria()) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Reset")
                        }
                    }
                }

                AnimatedVisibility(visible = showAdvancedFilters) {
                    MapAdvancedFilterCard(filter = mapFilter, onUpdateFilter = onUpdateFilter)
                }
            }
        }

        // Interactive Connection Map Canvas
        item {
            ConnectionMapCanvas(
                places = filteredPlaces,
                selectedPlaceId = selectedPlaceId,
                onSelectPlace = { selectedPlaceId = it }
            )
        }

        if (filteredPlaces.isEmpty()) {
            item {
                WarmSectionCard {
                    Text("No venues or events match these filters", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Try widening your distance, budget, or social atmosphere filters above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredPlaces, key = { it.id }) { place ->
                val placeStats = venueStats.firstOrNull { it.venueId == place.id }
                MapPlaceCard(
                    place = place,
                    stats = placeStats,
                    isSelected = place.id == selectedPlaceId,
                    onSelect = { selectedPlaceId = place.id },
                    onOpenInGoogleMaps = {
                        val uri = Uri.parse("geo:${place.latitude},${place.longitude}?q=${Uri.encode(place.name)}")
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    },
                    onPrimaryAction = {
                        if (place.linkedEventId != null) {
                            onOpenCommunityEvents()
                        } else {
                            onUseVenueInPlanner(
                                DateDraftPrefill(
                                    partnerName = "",
                                    activityTitle = place.suggestedActivity,
                                    venueName = place.name,
                                    venueCategory = place.category.label,
                                    budgetTier = place.budgetTier,
                                    buddyModeFriendly = place.buddyModeWelcomed
                                )
                            )
                        }
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showSafetySheet) {
        EmergencySafetySheetDialog(
            activeRegion = activeRegion,
            safetyBlocks = safetyBlocks,
            onUnblockUser = onUnblockUser,
            onOpenGeneralReport = {
                showSafetySheet = false
                onOpenCommunityEvents()
            },
            onDismiss = { showSafetySheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MapAdvancedFilterCard(
    filter: MapFilterCriteria,
    onUpdateFilter: (MapFilterCriteria) -> Unit
) {
    WarmSectionCard {
        Text("Activity Type", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CommunityActivityType.entries.forEach { type ->
                FilterChip(
                    selected = filter.activityType == type,
                    onClick = {
                        onUpdateFilter(filter.copy(activityType = if (filter.activityType == type) null else type))
                    },
                    label = { Text(type.label) }
                )
            }
        }

        Text("Distance & Budget", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DistanceFilter.entries.forEach { d ->
                FilterChip(
                    selected = filter.distanceFilter == d,
                    onClick = { onUpdateFilter(filter.copy(distanceFilter = d)) },
                    label = { Text(d.label) }
                )
            }
            BudgetTier.entries.forEach { b ->
                FilterChip(
                    selected = filter.budgetFilter == b,
                    onClick = { onUpdateFilter(filter.copy(budgetFilter = if (filter.budgetFilter == b) null else b)) },
                    label = { Text(b.badge) }
                )
            }
        }

        Text("Event Date & Group Size", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EventDateWindow.entries.forEach { w ->
                FilterChip(
                    selected = filter.dateWindow == w,
                    onClick = { onUpdateFilter(filter.copy(dateWindow = w)) },
                    label = { Text(w.label) }
                )
            }
            GroupSizeFilter.entries.forEach { gs ->
                FilterChip(
                    selected = filter.groupSize == gs,
                    onClick = { onUpdateFilter(filter.copy(groupSize = gs)) },
                    label = { Text(gs.label) }
                )
            }
        }

        Text("Social Atmosphere", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SocialAtmosphere.entries.forEach { atm ->
                FilterChip(
                    selected = filter.atmosphere == atm,
                    onClick = { onUpdateFilter(filter.copy(atmosphere = if (filter.atmosphere == atm) null else atm)) },
                    label = { Text(atm.label) }
                )
            }
        }
    }
}

@Composable
private fun ConnectionMapCanvas(
    places: List<MapPlaceItem>,
    selectedPlaceId: String,
    onSelectPlace: (String) -> Unit
) {
    val mapBg = MaterialTheme.colorScheme.surfaceVariant
    val parkPatch = MaterialTheme.colorScheme.secondaryContainer
    val roadColor = MaterialTheme.colorScheme.surface
    val coralPin = MaterialTheme.colorScheme.primary
    val sagePin = MaterialTheme.colorScheme.secondary
    val navyInk = MaterialTheme.colorScheme.onBackground
    val roadPath = remember { Path() }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = mapBg,
        modifier = Modifier.fillMaxWidth().height(220.dp).testTag("connection_map_canvas")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(places) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val nearest = places.minByOrNull { place ->
                                hypot(place.mapX * w - tapOffset.x, place.mapY * h - tapOffset.y)
                            }
                            if (nearest != null) onSelectPlace(nearest.id)
                        }
                    }
            ) {
                drawCircle(color = parkPatch, radius = size.minDimension * 0.36f, center = Offset(size.width * 0.72f, size.height * 0.30f))
                drawCircle(color = parkPatch.copy(alpha = 0.6f), radius = size.minDimension * 0.25f, center = Offset(size.width * 0.24f, size.height * 0.72f))

                roadPath.reset()
                roadPath.moveTo(0f, size.height * 0.58f)
                roadPath.quadraticTo(size.width * 0.45f, size.height * 0.38f, size.width, size.height * 0.52f)
                drawPath(path = roadPath, color = roadColor, style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawLine(color = roadColor, start = Offset(size.width * 0.36f, 0f), end = Offset(size.width * 0.52f, size.height), strokeWidth = 12f)

                places.forEach { place ->
                    val center = Offset(size.width * place.mapX, size.height * place.mapY)
                    val isSelected = place.id == selectedPlaceId
                    val pinColor = when {
                        place.linkedEventId != null -> coralPin
                        place.category == VenueCategory.PARK || place.category == VenueCategory.SPORTS -> sagePin
                        place.category == VenueCategory.UNIVERSITY -> navyInk
                        else -> coralPin
                    }
                    if (isSelected) {
                        drawCircle(color = pinColor.copy(alpha = 0.25f), radius = 34f, center = center)
                    }
                    drawCircle(color = roadColor, radius = if (isSelected) 20f else 15f, center = center)
                    drawCircle(color = pinColor, radius = if (isSelected) 14f else 10f, center = center)
                }
            }

            val selected = places.firstOrNull { it.id == selectedPlaceId } ?: places.firstOrNull()
            if (selected != null) {
                val tagPrefix = when {
                    selected.linkedEventId != null -> "Event"
                    selected.isFromLivePlacesApi -> "Places"
                    else -> "Demo"
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                ) {
                    Text(
                        text = "$tagPrefix Pin: ${selected.name} (${selected.distanceLabel})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MapPlaceCard(
    place: MapPlaceItem,
    stats: VenueCommunityStats?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onOpenInGoogleMaps: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    WarmSectionCard(
        containerColor = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        modifier = Modifier.clickable(onClick = onSelect).testTag("venue_card_${place.id}")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(place.name, style = MaterialTheme.typography.titleMedium)
                Text("${place.neighborhood} • ${place.distanceLabel} • ${place.atmosphere.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SoftPillBadge(
                text = "${place.category.label} • ${place.budgetTier.badge}",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }

        Text(place.sourceDisclaimer, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)

        if (!place.upcomingEventTitle.isNullOrBlank()) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(place.upcomingEventTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        if (stats != null) {
            Text(
                text = CommunityStatsFormatter.summarizeStats(stats),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (place.buddyModeWelcomed) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                Text("Small-group (${place.typicalGroupSize} spots) & Buddy Mode welcoming", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("use_venue_${place.id}")
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (place.linkedEventId != null) "View Gathering" else "Plan Date Here")
            }
            OutlinedButton(
                onClick = onOpenInGoogleMaps,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Map, contentDescription = "Open in Google Maps", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Maps")
            }
        }
    }
}
