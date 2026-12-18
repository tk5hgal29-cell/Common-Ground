package com.example.data

import com.example.BuildConfig
import com.example.model.BudgetTier
import com.example.model.CommunityActivityType
import com.example.model.CommunityRegion
import com.example.model.EventDateWindow
import com.example.model.MapPlaceItem
import com.example.model.SocialAtmosphere
import com.example.model.VenueCategory
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class PlacesFetchResult(
    val apiConfigured: Boolean,
    val livePlacesLoaded: Boolean,
    val places: List<MapPlaceItem>,
    val statusNote: String
)

@JsonClass(generateAdapter = true)
internal data class NearbySearchRequestDto(
    val includedTypes: List<String>,
    val maxResultCount: Int,
    val locationRestriction: LocationRestrictionDto
)

@JsonClass(generateAdapter = true)
internal data class LocationRestrictionDto(
    val circle: CircleDto
)

@JsonClass(generateAdapter = true)
internal data class CircleDto(
    val center: LatLngDto,
    val radius: Double
)

@JsonClass(generateAdapter = true)
internal data class LatLngDto(
    val latitude: Double,
    val longitude: Double
)

@JsonClass(generateAdapter = true)
internal data class NearbySearchResponseDto(
    val places: List<PlaceItemDto>? = null
)

@JsonClass(generateAdapter = true)
internal data class PlaceItemDto(
    val id: String? = null,
    val displayName: DisplayNameDto? = null,
    val formattedAddress: String? = null,
    val location: LatLngDto? = null,
    val primaryType: String? = null,
    val priceLevel: String? = null
)

@JsonClass(generateAdapter = true)
internal data class DisplayNameDto(
    val text: String? = null
)

/**
 * Integrates Google Maps Platform / Places API (New) when GOOGLE_MAPS_API_KEY is configured
 * in Secrets -> BuildConfig. Gracefully falls back to clearly labeled mock locations when
 * unavailable, and never fetches or scrapes Google Maps reviews.
 */
class GooglePlacesService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build(),
    private val apiKeyProvider: () -> String = { BuildConfig.GOOGLE_MAPS_API_KEY }
) {
    private val moshi = Moshi.Builder().build()
    private val requestAdapter = moshi.adapter(NearbySearchRequestDto::class.java)
    private val responseAdapter = moshi.adapter(NearbySearchResponseDto::class.java)

    fun isApiKeyConfigured(): Boolean {
        val key = apiKeyProvider().trim()
        return key.isNotEmpty() &&
            key != "GOOGLE_MAPS_API_KEY_DEFAULT_VALUE" &&
            key != "YOUR_API_KEY"
    }

    suspend fun fetchPlacesForRegion(region: CommunityRegion): PlacesFetchResult = withContext(Dispatchers.IO) {
        val key = apiKeyProvider().trim()
        if (!isApiKeyConfigured()) {
            return@withContext PlacesFetchResult(
                apiConfigured = false,
                livePlacesLoaded = false,
                places = emptyList(),
                statusNote = "Google Maps & Places API not configured — showing clearly labeled demo locations for ${region.name}."
            )
        }

        try {
            val requestDto = NearbySearchRequestDto(
                includedTypes = listOf(
                    "cafe", "restaurant", "park", "book_store",
                    "gym", "sports_complex", "university", "community_center"
                ),
                maxResultCount = 15,
                locationRestriction = LocationRestrictionDto(
                    circle = CircleDto(
                        center = LatLngDto(latitude = region.centerLat, longitude = region.centerLng),
                        radius = region.radiusMeters.toDouble()
                    )
                )
            )
            val requestJson = requestAdapter.toJson(requestDto)

            val req = Request.Builder()
                .url("https://places.googleapis.com/v1/places:searchNearby")
                .addHeader("Content-Type", "application/json")
                .addHeader("X-Goog-Api-Key", key)
                // Intentionally exclude reviews/ratings so we never infer romantic success from reviews
                .addHeader(
                    "X-Goog-FieldMask",
                    "places.id,places.displayName,places.formattedAddress,places.location,places.primaryType,places.types,places.priceLevel"
                )
                .post(requestJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            client.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext PlacesFetchResult(
                        apiConfigured = true,
                        livePlacesLoaded = false,
                        places = emptyList(),
                        statusNote = "Google Places API unavailable (HTTP ${response.code}) — showing clearly labeled demo locations."
                    )
                }
                val body = response.body?.string().orEmpty()
                val parsed = parsePlacesResponse(body, region)
                if (parsed.isEmpty()) {
                    PlacesFetchResult(
                        apiConfigured = true,
                        livePlacesLoaded = false,
                        places = emptyList(),
                        statusNote = "No live Google Places results returned — showing demo locations for ${region.name}."
                    )
                } else {
                    PlacesFetchResult(
                        apiConfigured = true,
                        livePlacesLoaded = true,
                        places = parsed,
                        statusNote = "Loaded ${parsed.size} public venues via Google Places API for ${region.name}."
                    )
                }
            }
        } catch (_: Exception) {
            PlacesFetchResult(
                apiConfigured = true,
                livePlacesLoaded = false,
                places = emptyList(),
                statusNote = "Unable to reach Google Places API — keeping map functional with clearly labeled demo locations."
            )
        }
    }

    internal fun parsePlacesResponse(jsonBody: String, region: CommunityRegion): List<MapPlaceItem> {
        if (jsonBody.isBlank()) return emptyList()
        val parsed = responseAdapter.fromJson(jsonBody) ?: return emptyList()
        val rawPlaces = parsed.places.orEmpty()
        val items = mutableListOf<MapPlaceItem>()

        rawPlaces.forEachIndexed { idx, obj ->
            val id = obj.id?.takeIf { it.isNotBlank() } ?: "place_$idx"
            val name = obj.displayName?.text?.trim().orEmpty()
            if (name.isBlank()) return@forEachIndexed

            val address = obj.formattedAddress?.ifBlank { region.name } ?: region.name
            val loc = obj.location ?: return@forEachIndexed
            val lat = loc.latitude
            val lng = loc.longitude
            val category = mapGoogleTypeToCategory(obj.primaryType.orEmpty())
            val budget = when (obj.priceLevel.orEmpty()) {
                "PRICE_LEVEL_FREE" -> BudgetTier.FREE
                "PRICE_LEVEL_MODERATE", "PRICE_LEVEL_EXPENSIVE", "PRICE_LEVEL_VERY_EXPENSIVE" -> BudgetTier.MODERATE
                else -> BudgetTier.LOW
            }
            val distKm = haversineKm(region.centerLat, region.centerLng, lat, lng)
            val (mx, my) = normalizePinPosition(region, lat, lng)

            items.add(
                MapPlaceItem(
                    id = "gplace_$id",
                    regionId = region.regionId,
                    name = name,
                    category = category,
                    neighborhood = address.take(64),
                    distanceKm = distKm,
                    atmosphere = defaultAtmosphereForCategory(category),
                    budgetTier = budget,
                    activityTypes = defaultActivitiesForCategory(category),
                    suggestedActivity = "Public meetup at $name",
                    upcomingEventTitle = null,
                    upcomingEventDateWindow = EventDateWindow.ANY,
                    typicalGroupSize = 5,
                    buddyModeWelcomed = true,
                    isFromLivePlacesApi = true,
                    isSamplePlaceholder = false,
                    sourceDisclaimer = "Google Places public venue",
                    latitude = lat,
                    longitude = lng,
                    mapX = mx,
                    mapY = my
                )
            )
        }
        return items
    }

    private fun mapGoogleTypeToCategory(primaryType: String): VenueCategory = when (primaryType) {
        "cafe", "coffee_shop", "tea_house" -> VenueCategory.CAFE
        "restaurant", "bakery", "meal_takeaway" -> VenueCategory.RESTAURANT
        "park", "botanical_garden", "hiking_area" -> VenueCategory.PARK
        "book_store", "library" -> VenueCategory.BOOKSTORE
        "gym", "sports_complex", "stadium", "fitness_center" -> VenueCategory.SPORTS
        "university", "school" -> VenueCategory.UNIVERSITY
        else -> VenueCategory.SOCIAL_VENUE
    }

    private fun defaultAtmosphereForCategory(category: VenueCategory): SocialAtmosphere = when (category) {
        VenueCategory.CAFE -> SocialAtmosphere.QUIET_COZY
        VenueCategory.BOOKSTORE, VenueCategory.UNIVERSITY -> SocialAtmosphere.STUDY_FRIENDLY
        VenueCategory.PARK, VenueCategory.SPORTS -> SocialAtmosphere.ACTIVE_OUTDOORS
        else -> SocialAtmosphere.CASUAL_PLAYFUL
    }

    private fun defaultActivitiesForCategory(category: VenueCategory): List<CommunityActivityType> = when (category) {
        VenueCategory.CAFE -> listOf(CommunityActivityType.CAFE_MEETUP, CommunityActivityType.LANGUAGE_EXCHANGE)
        VenueCategory.RESTAURANT -> listOf(CommunityActivityType.COOKING, CommunityActivityType.CAFE_MEETUP)
        VenueCategory.PARK -> listOf(CommunityActivityType.HIKING)
        VenueCategory.BOOKSTORE, VenueCategory.UNIVERSITY -> listOf(CommunityActivityType.STUDY_INTEREST)
        VenueCategory.SPORTS -> listOf(CommunityActivityType.SPORTS)
        else -> listOf(CommunityActivityType.BOARD_GAMES, CommunityActivityType.LANGUAGE_EXCHANGE)
    }

    companion object {
        fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val r = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLng / 2) * sin(dLng / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return (r * c).coerceAtLeast(0.05)
        }

        fun normalizePinPosition(region: CommunityRegion, lat: Double, lng: Double): Pair<Float, Float> {
            val spanDeg = (region.radiusMeters / 111000.0).coerceAtLeast(0.015)
            val dx = ((lng - region.centerLng) / (spanDeg * 1.4) + 0.5).toFloat().coerceIn(0.10f, 0.90f)
            val dy = (0.5 - (lat - region.centerLat) / (spanDeg * 1.4)).toFloat().coerceIn(0.12f, 0.88f)
            return dx to dy
        }
    }
}
