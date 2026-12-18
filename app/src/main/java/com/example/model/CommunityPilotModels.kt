package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

data class CommunityRegion(
    val regionId: String,
    val name: String,
    val cityCountry: String,
    val centerLat: Double,
    val centerLng: Double,
    val radiusMeters: Int,
    val isActivePilot: Boolean,
    val description: String,
    val emergencyGuidance: String
)

enum class HostRole(val label: String, val badge: String) {
    PLATFORM_ADMIN("Platform Administrator", "Admin"),
    VERIFIED_HOST("Verified Community Host", "Verified Host"),
    REGULAR_USER("Regular Member", "Member");

    companion object {
        fun fromRaw(raw: String?): HostRole =
            entries.firstOrNull { it.name == raw } ?: REGULAR_USER
    }
}

enum class CommunityActivityType(val label: String) {
    BOARD_GAMES("Board Games"),
    HIKING("Hiking Groups"),
    CAFE_MEETUP("Cafe Meetups"),
    SPORTS("Sports Activities"),
    LANGUAGE_EXCHANGE("Language Exchange"),
    COOKING("Cooking Activities"),
    STUDY_INTEREST("Study & Interest Groups");

    companion object {
        fun fromRaw(raw: String?): CommunityActivityType =
            entries.firstOrNull { it.name == raw } ?: CAFE_MEETUP
    }
}

enum class SocialAtmosphere(val label: String) {
    QUIET_COZY("Quiet & Cozy"),
    CASUAL_PLAYFUL("Casual & Playful"),
    ACTIVE_OUTDOORS("Active & Outdoors"),
    STUDY_FRIENDLY("Study-Friendly");

    companion object {
        fun fromRaw(raw: String?): SocialAtmosphere =
            entries.firstOrNull { it.name == raw } ?: QUIET_COZY
    }
}

enum class EventDateWindow(val label: String) {
    ANY("Any Date"),
    THIS_WEEK("This Week"),
    WEEKEND("Weekend"),
    WEEKDAY_EVENING("Weekday Evening");

    companion object {
        fun fromRaw(raw: String?): EventDateWindow =
            entries.firstOrNull { it.name == raw } ?: ANY
    }
}

enum class DistanceFilter(val label: String, val maxKm: Double) {
    ANY("Any Distance", 99.0),
    WALKABLE_500M("≤ 0.5 km", 0.5),
    NEARBY_1_5KM("≤ 1.5 km", 1.5),
    AREA_3KM("≤ 3.0 km", 3.0)
}

enum class GroupSizeFilter(val label: String) {
    ANY("Any Size"),
    PILOT_SMALL("Small (4–6)"),
    MEDIUM("Medium (7–12)")
}

enum class CheckInStatus(val label: String) {
    NOT_CHECKED_IN("Not Checked In"),
    CHECKED_IN("Checked In"),
    CHECKED_OUT("Checked Out");

    companion object {
        fun fromRaw(raw: String?): CheckInStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_CHECKED_IN
    }
}

enum class SafetyTargetType(val label: String) {
    EVENT("Event"),
    USER("Member"),
    HOST("Host");

    companion object {
        fun fromRaw(raw: String?): SafetyTargetType =
            entries.firstOrNull { it.name == raw } ?: EVENT
    }
}

data class MapPlaceItem(
    val id: String,
    val regionId: String,
    val name: String,
    val category: VenueCategory,
    val neighborhood: String,
    val distanceKm: Double,
    val atmosphere: SocialAtmosphere,
    val budgetTier: BudgetTier,
    val activityTypes: List<CommunityActivityType>,
    val suggestedActivity: String,
    val upcomingEventTitle: String? = null,
    val upcomingEventDateWindow: EventDateWindow = EventDateWindow.ANY,
    val typicalGroupSize: Int = 5,
    val buddyModeWelcomed: Boolean = true,
    val isFromLivePlacesApi: Boolean = false,
    val isSamplePlaceholder: Boolean = true,
    val sourceDisclaimer: String = "Demo / Sample Location (Not a real business listing)",
    val latitude: Double = 3.0680,
    val longitude: Double = 101.6037,
    val mapX: Float = 0.5f,
    val mapY: Float = 0.5f,
    val linkedEventId: String? = null
) {
    val distanceLabel: String
        get() = String.format(java.util.Locale.US, "%.1f km", distanceKm)
}

data class MapFilterCriteria(
    val category: VenueCategory = VenueCategory.ALL,
    val activityType: CommunityActivityType? = null,
    val distanceFilter: DistanceFilter = DistanceFilter.ANY,
    val budgetFilter: BudgetTier? = null,
    val dateWindow: EventDateWindow = EventDateWindow.ANY,
    val groupSize: GroupSizeFilter = GroupSizeFilter.ANY,
    val atmosphere: SocialAtmosphere? = null
)

@Keep
@IgnoreExtraProperties
data class VerifiedHostRecord(
    @DocumentId val userId: String = "",
    val displayName: String = "",
    val regionId: String = "sunway_bandar_sunway",
    val grantedByAdminId: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventFriendInvite(
    @DocumentId val inviteCode: String = "",
    val eventId: String = "",
    val eventTitle: String = "",
    val regionId: String = "sunway_bandar_sunway",
    val inviterUid: String = "",
    val inviterDisplayName: String = "",
    val friendLabel: String = "",
    val status: String = "ACTIVE",
    val acceptedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyBlock(
    @DocumentId val id: String = "",
    val blockerId: String = "",
    val blockedUserId: String = "",
    val blockedLabel: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val reportId: String = "",
    val reporterId: String = "",
    val targetType: String = SafetyTargetType.EVENT.name,
    val targetId: String = "",
    val targetLabel: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "SUBMITTED",
    val moderationResponseHours: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EventFeedback(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val venueId: String = "",
    val regionId: String = "sunway_bandar_sunway",
    val userId: String = "",
    val optedIn: Boolean = true,
    val attendanceOutcome: String = AttendanceStatus.ATTENDED.name,
    val satisfactionRating: Int = 5,
    val interestedInFutureEvents: Boolean = true,
    val wouldMeetAgain: Boolean = true,
    val optionalNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VenueCommunityStats(
    @DocumentId val venueId: String = "",
    val venueName: String = "",
    val regionId: String = "sunway_bandar_sunway",
    val totalEventsCount: Int = 0,
    val totalRegistrations: Int = 0,
    val totalAttended: Int = 0,
    val totalCancelled: Int = 0,
    val feedbackCount: Int = 0,
    val satisfactionSum: Int = 0,
    val futureInterestCount: Int = 0,
    val meetAgainCount: Int = 0,
    val minimumThreshold: Int = 5,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hasSufficientData: Boolean
        get() = feedbackCount >= minimumThreshold

    val averageSatisfaction: Double
        get() = if (feedbackCount > 0) satisfactionSum.toDouble() / feedbackCount else 0.0

    val attendanceRatePercent: Int
        get() = if (totalRegistrations > 0) ((totalAttended * 100.0) / totalRegistrations).toInt() else 0

    val cancellationRatePercent: Int
        get() = if (totalRegistrations > 0) ((totalCancelled * 100.0) / totalRegistrations).toInt() else 0

    val futureInterestRatePercent: Int
        get() = if (feedbackCount > 0) ((futureInterestCount * 100.0) / feedbackCount).toInt() else 0

    val meetAgainRatePercent: Int
        get() = if (feedbackCount > 0) ((meetAgainCount * 100.0) / feedbackCount).toInt() else 0
}
