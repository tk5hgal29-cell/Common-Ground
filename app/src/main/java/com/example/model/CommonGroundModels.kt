package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RelationshipMode(val label: String, val subtitle: String) {
    DATING("Dating & Discovery", "Exploring intentional connections at your own pace"),
    COUPLE("Couple Mode", "Building rituals, check-ins, and shared goals together"),
    GRADUATED("Graduated", "Left discovery after finding a meaningful relationship");

    companion object {
        fun fromRaw(raw: String?): RelationshipMode =
            entries.firstOrNull { it.name == raw } ?: DATING
    }
}

enum class AgeEligibilityStatus(val label: String) {
    UNCONFIRMED("Unconfirmed"),
    SELF_ATTESTED_18_PLUS("Self-Attested 18+ (Not ID Verified)");

    companion object {
        fun fromRaw(raw: String?): AgeEligibilityStatus =
            entries.firstOrNull { it.name == raw } ?: UNCONFIRMED
    }
}

enum class RelationshipIntention(
    val label: String,
    val description: String,
    val isSeparateAdultCategory: Boolean = false,
    val isSelectableInUi: Boolean = true
) {
    SERIOUS_PARTNERSHIP(
        "Serious relationship",
        "Looking for committed partnership, shared values, and long-term mutual growth."
    ),
    CASUAL_DATING(
        "Casual dating",
        "Enjoying unhurried, respectful dates while keeping expectations light and clear."
    ),
    LONG_TERM_PARTNERSHIP(
        "Long-term partnership",
        "Intentionally building a life-partner bond grounded in shared future plans."
    ),
    EXPLORING(
        "Exploring",
        "Thoughtfully clarifying what kind of connection and rhythm fits you best."
    ),
    FWB_ADULT_DISCLOSED(
        "Friends with benefits",
        "Separate adult-only category for consensual casual intimacy without romantic expectation.",
        isSeparateAdultCategory = true
    ),
    // Legacy enum constants retained for backward compatibility with existing Firestore records & tests
    INTENTIONAL_DATING(
        "Long-term partnership",
        "Getting to know someone thoughtfully with openness to a committed relationship.",
        isSelectableInUi = false
    ),
    CONSENSUAL_NON_MONOGAMY(
        "Casual dating",
        "Legacy intention migrated to Relationship Structure for clearer separation.",
        isSelectableInUi = false
    );

    companion object {
        fun selectableEntries(includeAdultCasual: Boolean): List<RelationshipIntention> =
            entries.filter { it.isSelectableInUi && (!it.isSeparateAdultCategory || includeAdultCasual) }

        fun fromRaw(raw: String?): RelationshipIntention =
            entries.firstOrNull { it.name == raw } ?: LONG_TERM_PARTNERSHIP
    }
}

enum class RelationshipStructure(
    val label: String,
    val description: String
) {
    MONOGAMOUS(
        "Monogamous",
        "Exclusive romantic commitment between two partners."
    ),
    OPEN_RELATIONSHIP(
        "Open relationship",
        "A primary partnership with explicit, mutually agreed openness."
    ),
    ETHICAL_NON_MONOGAMY(
        "Ethical non-monogamy",
        "Transparent multi-partner connections with explicit ongoing consent."
    ),
    OTHER_CONSENSUAL(
        "Other consensual arrangements",
        "A clearly defined, mutually agreed arrangement discussed upfront."
    ),
    NOT_SURE_YET(
        "Not sure yet",
        "Still reflecting on which relationship structure fits best."
    );

    companion object {
        fun fromRaw(raw: String?): RelationshipStructure? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class BudgetTier(val label: String, val badge: String) {
    FREE("Free / Outdoors", "$0"),
    LOW("Low-Key", "$–$$"),
    MODERATE("Sit-Down / Ticketed", "$$");

    companion object {
        fun fromRaw(raw: String?): BudgetTier =
            entries.firstOrNull { it.name == raw } ?: LOW
    }
}

enum class PlanStatus(val label: String) {
    DRAFTING("Drafting"),
    PROPOSED("Proposed"),
    CONFIRMED("Confirmed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): PlanStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFTING
    }
}

enum class EventStatus(val label: String) {
    PENDING_APPROVAL("Pending Approval"),
    OPEN("Open"),
    FULL("Full"),
    CANCELLED("Cancelled"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String?): EventStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_APPROVAL
    }
}

enum class RegistrationStatus(val label: String) {
    REGISTERED("Going"),
    WAITLISTED("Waitlisted"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): RegistrationStatus =
            entries.firstOrNull { it.name == raw } ?: REGISTERED
    }
}

enum class AttendanceStatus(val label: String) {
    PENDING("Pending"),
    ATTENDED("Attended"),
    NO_SHOW("No-Show");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SharedRelationshipStatus(val label: String) {
    PENDING_CONSENT("Awaiting Partner Consent"),
    ACTIVE("Active Mutual Space"),
    ENDED("Ended");

    companion object {
        fun fromRaw(raw: String?): SharedRelationshipStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_CONSENT
    }
}

enum class ReflectionType(val label: String) {
    AFTER_DATE("After-Date Reflection"),
    MILESTONE("Relationship Milestone"),
    WEEKLY_CHECKIN("Weekly Check-In"),
    COUPLE_GOAL("Couple Goal");

    companion object {
        fun fromRaw(raw: String?): ReflectionType =
            entries.firstOrNull { it.name == raw } ?: AFTER_DATE
    }
}

enum class TimelineCategory(val label: String) {
    INITIAL_PREFERENCES("Initial Preferences"),
    VALUES_SHIFT("Values Update"),
    DATING_INSIGHT("Dating Experience Insight"),
    COMMUNICATION_CHANGE("Communication Shift"),
    PERSONAL_REFLECTION("Personal Reflection");

    companion object {
        fun fromRaw(raw: String?): TimelineCategory =
            entries.firstOrNull { it.name == raw } ?: PERSONAL_REFLECTION
    }
}

enum class InsightAccuracyFeedback(val label: String) {
    UNRATED("Not rated yet"),
    ACCURATE("Feels accurate"),
    PARTIAL("Partially fits"),
    INACCURATE("Doesn't fit");

    companion object {
        fun fromRaw(raw: String?): InsightAccuracyFeedback =
            entries.firstOrNull { it.name == raw } ?: UNRATED
    }
}

data class ProfileTimelineEntry(
    val id: String = "",
    val category: String = TimelineCategory.PERSONAL_REFLECTION.name,
    val title: String = "",
    val summary: String = "",
    val dateLabel: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(64),
        "category" to TimelineCategory.fromRaw(category).name,
        "title" to title.take(100),
        "summary" to summary.take(300),
        "dateLabel" to dateLabel.take(40)
    )

    companion object {
        fun fromMap(raw: Map<*, *>): ProfileTimelineEntry? {
            val title = (raw["title"] as? String).orEmpty()
            val summary = (raw["summary"] as? String).orEmpty()
            if (title.isBlank() && summary.isBlank()) return null
            return ProfileTimelineEntry(
                id = (raw["id"] as? String).orEmpty().ifBlank { "${title.hashCode()}" },
                category = (raw["category"] as? String).orEmpty(),
                title = title,
                summary = summary,
                dateLabel = (raw["dateLabel"] as? String).orEmpty()
            )
        }
    }
}

data class DynamicAiInsight(
    val id: String = "",
    val title: String = "",
    val supportingFacts: List<String> = emptyList(),
    val interpretation: String = "",
    val accuracyFeedback: String = InsightAccuracyFeedback.UNRATED.name,
    val editedInterpretation: String = "",
    val rejected: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(64),
        "title" to title.take(120),
        "supportingFacts" to supportingFacts.take(5).map { it.take(180) },
        "interpretation" to interpretation.take(500),
        "accuracyFeedback" to InsightAccuracyFeedback.fromRaw(accuracyFeedback).name,
        "editedInterpretation" to editedInterpretation.take(500),
        "rejected" to rejected
    )

    companion object {
        fun fromMap(raw: Map<*, *>): DynamicAiInsight? {
            val title = (raw["title"] as? String).orEmpty()
            val interp = (raw["interpretation"] as? String).orEmpty()
            if (title.isBlank() || interp.isBlank()) return null
            val facts = (raw["supportingFacts"] as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()
            return DynamicAiInsight(
                id = (raw["id"] as? String).orEmpty().ifBlank { "${title.hashCode()}" },
                title = title,
                supportingFacts = facts,
                interpretation = interp,
                accuracyFeedback = (raw["accuracyFeedback"] as? String).orEmpty()
                    .ifBlank { InsightAccuracyFeedback.UNRATED.name },
                editedInterpretation = (raw["editedInterpretation"] as? String).orEmpty(),
                rejected = raw["rejected"] as? Boolean ?: false
            )
        }
    }
}

enum class PreferenceStrictness(val label: String) {
    FLEXIBLE("Flexible"),
    MANDATORY("Mandatory");

    companion object {
        fun fromRaw(raw: String?): PreferenceStrictness =
            entries.firstOrNull { it.name == raw } ?: FLEXIBLE
    }
}

data class MatchingPreferences(
    val intentionStrictness: PreferenceStrictness = PreferenceStrictness.FLEXIBLE,
    val valuesStrictness: PreferenceStrictness = PreferenceStrictness.FLEXIBLE,
    val communicationStrictness: PreferenceStrictness = PreferenceStrictness.FLEXIBLE,
    val lifestyleStrictness: PreferenceStrictness = PreferenceStrictness.FLEXIBLE,
    val boundariesStrictness: PreferenceStrictness = PreferenceStrictness.MANDATORY,
    val dealbreakers: List<String> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "intentionStrictness" to intentionStrictness.name,
        "valuesStrictness" to valuesStrictness.name,
        "communicationStrictness" to communicationStrictness.name,
        "lifestyleStrictness" to lifestyleStrictness.name,
        "boundariesStrictness" to boundariesStrictness.name,
        "dealbreakers" to dealbreakers.take(8).map { it.take(80) }
    )

    companion object {
        fun fromMap(raw: Map<*, *>): MatchingPreferences {
            val dealbreakersList = (raw["dealbreakers"] as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()
            return MatchingPreferences(
                intentionStrictness = PreferenceStrictness.fromRaw(raw["intentionStrictness"] as? String),
                valuesStrictness = PreferenceStrictness.fromRaw(raw["valuesStrictness"] as? String),
                communicationStrictness = PreferenceStrictness.fromRaw(raw["communicationStrictness"] as? String),
                lifestyleStrictness = PreferenceStrictness.fromRaw(raw["lifestyleStrictness"] as? String),
                boundariesStrictness = (raw["boundariesStrictness"] as? String)?.let {
                    PreferenceStrictness.fromRaw(it)
                } ?: PreferenceStrictness.MANDATORY,
                dealbreakers = dealbreakersList
            )
        }
    }
}

data class MatchFeedbackEntry(
    val candidateId: String = "",
    val helpful: Boolean = true,
    val reason: String = "",
    val dateLabel: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "candidateId" to candidateId.take(80),
        "helpful" to helpful,
        "reason" to reason.take(100),
        "dateLabel" to dateLabel.take(40)
    )

    companion object {
        fun fromMap(raw: Map<*, *>): MatchFeedbackEntry? {
            val id = (raw["candidateId"] as? String).orEmpty()
            if (id.isBlank()) return null
            return MatchFeedbackEntry(
                candidateId = id,
                helpful = raw["helpful"] as? Boolean ?: true,
                reason = (raw["reason"] as? String).orEmpty(),
                dateLabel = (raw["dateLabel"] as? String).orEmpty()
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 1. /users/{userId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class UserAccount(
    val userId: String = "",
    val displayName: String = "",
    val ageEligibilityStatus: String = AgeEligibilityStatus.UNCONFIRMED.name,
    val profilePhoto: String = "coral_sun",
    val bio: String = "",
    val relationshipIntent: String = RelationshipIntention.INTENTIONAL_DATING.name,
    val preferredMeetingStyle: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val mode: String = RelationshipMode.DATING.name,
    val accountPaused: Boolean = false,
    val expressedInterestIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------------------------------------------------------------------
// 2. /privateProfiles/{userId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class PrivateProfile(
    val userId: String = "",
    val personalityResponses: Map<String, Any> = mapOf(
        "openness" to 4,
        "conscientiousness" to 3,
        "extraversion" to 3,
        "agreeableness" to 4,
        "stability" to 3
    ),
    val relationshipPreferences: Map<String, String> = mapOf(
        "idealRelationship" to "",
        "ageRange" to "18–25",
        "expectationsNote" to ""
    ),
    val communicationPreferences: Map<String, Any> = mapOf(
        "style" to "Warm & Reflective",
        "emotionalNeeds" to emptyList<String>()
    ),
    val personalValues: List<String> = emptyList(),
    val futureGoals: String = "",
    val boundaries: List<String> = emptyList(),
    val privacySettings: Map<String, Boolean> = mapOf(
        "showBioPublicly" to true,
        "sharePersonalitySummary" to false,
        "notifyDateReminders" to true,
        "notifyWeeklyCheckIns" to true,
        "notifyCommunityEvents" to false
    ),
    val lifestyleInterests: List<String> = emptyList(),
    val editedInsights: List<String> = emptyList(),
    val dismissedInsightIds: List<String> = emptyList(),
    val testProgress: Map<String, Any> = emptyMap(),
    val detailedPreferences: Map<String, Any> = emptyMap(),
    val customValues: List<String> = emptyList(),
    val lifestyleDetails: Map<String, Any> = emptyMap(),
    val evolutionTimeline: List<Map<String, Any>> = emptyList(),
    val aiInsights: List<Map<String, Any>> = emptyList(),
    val matchingPreferences: Map<String, Any> = emptyMap(),
    val matchFeedback: List<Map<String, Any>> = emptyList(),
    val personalMilestones: List<Map<String, Any>> = emptyList(),
    val soloQuests: List<Map<String, Any>> = emptyList(),
    val relationshipStructure: String = "",
    val shareRelationshipStructurePublicly: Boolean = false,
    val optionalAgeBand: String = "",
    val optionalCampusAffiliation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------------------------------------------------------------------
// 3. /publishedProfiles/{userId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class PublishedProfile(
    val userId: String = "",
    val published: Boolean = false,
    val approvedPublicProfileFields: Map<String, String> = emptyMap(),
    val interests: List<String> = emptyList(),
    val publicPersonalitySummary: String = "",
    val relationshipIntent: String = RelationshipIntention.LONG_TERM_PARTNERSHIP.name,
    val relationshipStructure: String = "",
    val values: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val publicDisplayName: String
        get() = approvedPublicProfileFields["displayName"].orEmpty().ifBlank { "Member" }

    val publicBio: String
        get() = approvedPublicProfileFields["bio"].orEmpty()

    val publicPhotoPreset: String
        get() = approvedPublicProfileFields["profilePhoto"].orEmpty().ifBlank { "coral_sun" }
}

// ---------------------------------------------------------------------------
// 4. /events/{eventId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class CommunityEvent(
    @DocumentId val eventId: String = "",
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val category: String = "Cafe Meetups",
    val date: String = "",
    val capacity: Int = 6,
    val hostId: String = "",
    val coHostIds: List<String> = emptyList(),
    val status: String = EventStatus.PENDING_APPROVAL.name,
    val safetyInformation: String = "",
    val regionId: String = "sunway_bandar_sunway",
    val venueId: String = "",
    val isPublicVenue: Boolean = true,
    val activityType: String = CommunityActivityType.CAFE_MEETUP.name,
    val hostDisplayName: String = "Community Host",
    val coHostDisplayNames: List<String> = emptyList(),
    val registeredCount: Int = 0,
    val costLabel: String = "Free (RM 0)",
    val budgetTier: String = BudgetTier.FREE.name,
    val atmosphere: String = SocialAtmosphere.QUIET_COZY.name,
    val dateWindow: String = EventDateWindow.WEEKEND.name,
    val distanceKm: Double = 0.4,
    val hostRoleAtCreation: String = HostRole.REGULAR_USER.name,
    val approvedByAdminId: String = "",
    val cancellationReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------------------------------------------------------------------
// 5. /eventRegistrations/{eventId}_{userId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class EventRegistration(
    @DocumentId val id: String = "",
    val eventId: String = "",
    val userId: String = "",
    val hostId: String = "",
    val coHostIds: List<String> = emptyList(),
    val registrationStatus: String = RegistrationStatus.REGISTERED.name,
    val attendanceStatus: String = AttendanceStatus.PENDING.name,
    val checkInStatus: String = CheckInStatus.NOT_CHECKED_IN.name,
    val checkedInAtLabel: String = "",
    val checkedOutAtLabel: String = "",
    val invitedByCode: String = "",
    val participantLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------------------------------------------------------------------
// 6. /datePlans/{planId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class DatePlan(
    @DocumentId val planId: String = "",
    val creatorId: String = "",
    val participants: List<String> = emptyList(),
    val partnerName: String = "",
    val location: String = "",
    val venueCategory: String = "Cafe",
    val proposedActivities: List<String> = emptyList(),
    val budget: String = BudgetTier.LOW.name,
    val dateTime: String = "",
    val notes: String = "",
    val buddyModeFriendly: Boolean = false,
    val confirmationStatus: String = PlanStatus.DRAFTING.name,
    val participantInputs: Map<String, Map<String, Any>> = emptyMap(),
    val proposedOptions: List<Map<String, Any>> = emptyList(),
    val selectedOptionId: String = "",
    val cancellationNote: String = "",
    val lastChangeNote: String = "",
    val partnerInterests: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val primaryActivityTitle: String
        get() = proposedActivities.firstOrNull().orEmpty().ifBlank { "Shared Activity" }

    fun parsedParticipantInputs(): Map<String, ParticipantDateInput> =
        participantInputs.entries.associate { (uid, map) -> uid to ParticipantDateInput.fromMap(map) }

    fun parsedProposedOptions(): List<DateActivityOption> =
        proposedOptions.map { DateActivityOption.fromMap(it) }.filter { it.title.isNotBlank() }
}

// ---------------------------------------------------------------------------
// 7. /relationships/{relationshipId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class SharedRelationship(
    @DocumentId val relationshipId: String = "",
    val memberIds: List<String> = emptyList(),
    val initiatorId: String = "",
    val partnerId: String = "",
    val partnerLabel: String = "",
    val initiatorConsented: Boolean = false,
    val partnerConsented: Boolean = false,
    val status: String = SharedRelationshipStatus.PENDING_CONSENT.name,
    val milestones: List<Map<String, Any>> = emptyList(),
    val coupleQuests: List<Map<String, Any>> = emptyList(),
    val graduationConfirmedUids: List<String> = emptyList(),
    val graduatedAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isMutuallyGraduated: Boolean
        get() = memberIds.size == 2 && memberIds.all { graduationConfirmedUids.contains(it) }

    fun parsedMilestones(): List<RelationshipMilestoneItem> {
        val parsed = milestones.map { RelationshipMilestoneItem.fromMap(it) }.filter { it.title.isNotBlank() }
        return parsed.ifEmpty { RelationshipJourneyCatalog.defaultMilestones }
    }

    fun parsedCoupleQuests(): List<CoupleQuestItem> {
        val parsed = coupleQuests.map { CoupleQuestItem.fromMap(it) }.filter { it.title.isNotBlank() }
        return parsed.ifEmpty { RelationshipJourneyCatalog.defaultQuests }
    }
}

// ---------------------------------------------------------------------------
// 8. /reflections/{reflectionId}
// ---------------------------------------------------------------------------
@Keep
@IgnoreExtraProperties
data class RelationshipReflection(
    @DocumentId val reflectionId: String = "",
    val userId: String = "",
    val relationshipId: String = "",
    val relationshipMemberIds: List<String> = emptyList(),
    val sharedOnly: Boolean = false,
    val reflectionType: String = ReflectionType.AFTER_DATE.name,
    val title: String = "",
    val feelingTone: String = "Calm & Curious",
    val privateAnswers: Map<String, String> = emptyMap(),
    val sharedAnswers: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val promptResponse: String
        get() = if (sharedOnly) {
            sharedAnswers["promptResponse"].orEmpty()
        } else {
            privateAnswers["promptResponse"].orEmpty().ifBlank {
                sharedAnswers["promptResponse"].orEmpty()
            }
        }

    val appreciationNote: String
        get() = sharedAnswers["appreciationNote"].orEmpty()
            .ifBlank { privateAnswers["appreciationNote"].orEmpty() }

    val sharedGoal: String
        get() = sharedAnswers["sharedGoal"].orEmpty()
            .ifBlank { privateAnswers["sharedGoal"].orEmpty() }
}

// ---------------------------------------------------------------------------
// Combined In-Memory UI State Bundle (assembled from /users, /privateProfiles, /publishedProfiles)
// ---------------------------------------------------------------------------
data class UserRelationshipProfile(
    val userId: String = "",
    val displayName: String = "",
    val ageRange: String = "18–25",
    val ageConfirmed18Plus: Boolean = false,
    val ageEligibilityStatus: String = AgeEligibilityStatus.UNCONFIRMED.name,
    val onboardingCompleted: Boolean = false,
    val bio: String = "",
    val avatarPresetId: String = "coral_sun",
    val mode: String = RelationshipMode.DATING.name,
    val intention: String = RelationshipIntention.INTENTIONAL_DATING.name,
    val idealRelationship: String = "",
    val futureGoals: String = "",
    val values: List<String> = emptyList(),
    val customValues: List<String> = emptyList(),
    val boundaries: List<String> = emptyList(),
    val expectationsNote: String = "",
    val bigFiveOpenness: Int = 4,
    val bigFiveConscientiousness: Int = 3,
    val bigFiveExtraversion: Int = 3,
    val bigFiveAgreeableness: Int = 4,
    val bigFiveStability: Int = 3,
    val communicationStyle: String = "Warm & Reflective",
    val emotionalNeeds: List<String> = emptyList(),
    val lifestylePreferences: List<String> = emptyList(),
    val preferredMeetingWays: List<String> = emptyList(),
    val expressedInterestIds: List<String> = emptyList(),
    val editedInsights: List<String> = emptyList(),
    val dismissedInsightIds: List<String> = emptyList(),
    val privacyShowBioPublicly: Boolean = true,
    val privacySharePersonalitySummary: Boolean = false,
    val publishToDiscover: Boolean = true,
    val notifyDateReminders: Boolean = true,
    val notifyWeeklyCheckIns: Boolean = true,
    val notifyCommunityEvents: Boolean = false,
    val accountPaused: Boolean = false,
    // 5-Module Personality & Values Assessment state
    val currentTestModule: Int = 0,
    val completedTestModules: List<String> = emptyList(),
    val scenarioAnswers: Map<String, Int> = emptyMap(),
    // Module 2: Detailed Relationship Preferences
    val communicationFrequency: String = "Thoughtful evening catch-ups",
    val personalSpaceNeed: String = "Balanced together & solo recharge",
    val affectionAndSupport: List<String> = listOf("Warm words & reassurance", "Quiet presence & active listening"),
    val conflictStyle: String = "Pause briefly to stay calm, then talk it through",
    val relationshipPace: String = "Steady, intentional steps",
    // Module 4: Life and Lifestyle details
    val dailyRoutine: String = "Balanced study/work & evening rest",
    val sleepActivity: String = "Balanced morning-to-evening rhythm",
    val hobbies: List<String> = listOf("Coffee & long walks"),
    val indoorOutdoorBalance: String = "Mix of parks, cafes & cozy indoor nights",
    val socialHabits: String = "Small close-knit circles",
    val studyCareerPriority: String = "Balanced focus on growth & connection",
    // Module 5: Dynamic Personality Profile timeline & AI insights
    val evolutionTimeline: List<ProfileTimelineEntry> = emptyList(),
    val aiInsights: List<DynamicAiInsight> = emptyList(),
    // Compatibility Engine preferences & user feedback
    val matchingPreferences: MatchingPreferences = MatchingPreferences(),
    val matchFeedback: List<MatchFeedbackEntry> = emptyList(),
    // Personal relationship milestones & cooperative quests (before or alongside a shared space)
    val personalMilestones: List<RelationshipMilestoneItem> = RelationshipJourneyCatalog.defaultMilestones,
    val soloQuests: List<CoupleQuestItem> = RelationshipJourneyCatalog.defaultQuests,
    // Module 1: Separated Relationship Structure (optional, private by default)
    val relationshipStructure: String = "",
    val shareRelationshipStructurePublicly: Boolean = false,
    // Optional non-inferred research demographics (aggregated only; suppressed if cohort < 5)
    val optionalAgeBand: String = "",
    val optionalCampusAffiliation: String = ""
) {
    companion object {
        fun fromCollections(
            userId: String,
            defaultDisplayName: String,
            account: UserAccount?,
            privateProfile: PrivateProfile?,
            publishedProfile: PublishedProfile?
        ): UserRelationshipProfile {
            val personality = privateProfile?.personalityResponses.orEmpty()
            val relPrefs = privateProfile?.relationshipPreferences.orEmpty()
            val commPrefs = privateProfile?.communicationPreferences.orEmpty()
            val privacy = privateProfile?.privacySettings.orEmpty()
            val progress = privateProfile?.testProgress.orEmpty()
            val detailedPrefs = privateProfile?.detailedPreferences.orEmpty()
            val lifestyle = privateProfile?.lifestyleDetails.orEmpty()

            val needs = (commPrefs["emotionalNeeds"] as? List<*>)
                ?.filterIsInstance<String>()
                ?: listOf("Active listening", "Honest check-ins")

            val scenarioAnswersMap = (progress["scenarioAnswers"] as? Map<*, *>)
                ?.entries
                ?.mapNotNull { (k, v) ->
                    val key = k as? String
                    val score = (v as? Number)?.toInt()?.coerceIn(1, 5)
                    if (key != null && score != null) key to score else null
                }?.toMap().orEmpty()

            val completedModulesList = (progress["completedModules"] as? List<*>)
                ?.filterIsInstance<String>().orEmpty()

            val parsedTimeline = privateProfile?.evolutionTimeline
                ?.mapNotNull { ProfileTimelineEntry.fromMap(it) }
                .orEmpty()

            val parsedInsights = privateProfile?.aiInsights
                ?.mapNotNull { DynamicAiInsight.fromMap(it) }
                .orEmpty()

            val ageStatus = account?.ageEligibilityStatus
                ?: AgeEligibilityStatus.UNCONFIRMED.name

            return UserRelationshipProfile(
                userId = userId,
                displayName = account?.displayName?.ifBlank { defaultDisplayName }
                    ?: defaultDisplayName.ifBlank { "Member" }.take(60),
                ageRange = relPrefs["ageRange"].orEmpty().ifBlank { "18–25" },
                ageConfirmed18Plus = ageStatus == AgeEligibilityStatus.SELF_ATTESTED_18_PLUS.name,
                ageEligibilityStatus = ageStatus,
                onboardingCompleted = account?.onboardingCompleted ?: false,
                bio = account?.bio ?: "Looking forward to genuine conversations, shared curiosity, and unhurried dates.",
                avatarPresetId = account?.profilePhoto?.ifBlank { "coral_sun" } ?: "coral_sun",
                mode = account?.mode ?: RelationshipMode.DATING.name,
                intention = account?.relationshipIntent ?: RelationshipIntention.INTENTIONAL_DATING.name,
                idealRelationship = relPrefs["idealRelationship"].orEmpty(),
                futureGoals = privateProfile?.futureGoals.orEmpty(),
                values = privateProfile?.personalValues ?: listOf("Honesty", "Kindness", "Curiosity"),
                customValues = privateProfile?.customValues.orEmpty(),
                boundaries = privateProfile?.boundaries ?: listOf("Slow, intentional pacing", "Daytime first meetings in public spaces"),
                expectationsNote = relPrefs["expectationsNote"].orEmpty(),
                bigFiveOpenness = ((personality["openness"] as? Number)?.toInt() ?: 4).coerceIn(1, 5),
                bigFiveConscientiousness = ((personality["conscientiousness"] as? Number)?.toInt() ?: 3).coerceIn(1, 5),
                bigFiveExtraversion = ((personality["extraversion"] as? Number)?.toInt() ?: 3).coerceIn(1, 5),
                bigFiveAgreeableness = ((personality["agreeableness"] as? Number)?.toInt() ?: 4).coerceIn(1, 5),
                bigFiveStability = ((personality["stability"] as? Number)?.toInt() ?: 3).coerceIn(1, 5),
                communicationStyle = (commPrefs["style"] as? String).orEmpty().ifBlank { "Warm & Reflective" },
                emotionalNeeds = needs,
                lifestylePreferences = privateProfile?.lifestyleInterests ?: listOf("Morning walks & coffee", "Quiet weeknights"),
                preferredMeetingWays = account?.preferredMeetingStyle ?: listOf("Quiet coffee or tea chat", "Daytime park or botanical walk"),
                expressedInterestIds = account?.expressedInterestIds ?: emptyList(),
                editedInsights = privateProfile?.editedInsights ?: emptyList(),
                dismissedInsightIds = privateProfile?.dismissedInsightIds ?: emptyList(),
                privacyShowBioPublicly = privacy["showBioPublicly"] ?: true,
                privacySharePersonalitySummary = privacy["sharePersonalitySummary"] ?: false,
                publishToDiscover = publishedProfile?.published ?: true,
                notifyDateReminders = privacy["notifyDateReminders"] ?: true,
                notifyWeeklyCheckIns = privacy["notifyWeeklyCheckIns"] ?: true,
                notifyCommunityEvents = privacy["notifyCommunityEvents"] ?: false,
                accountPaused = account?.accountPaused ?: false,
                currentTestModule = ((progress["currentModule"] as? Number)?.toInt() ?: 0).coerceIn(0, 4),
                completedTestModules = completedModulesList,
                scenarioAnswers = scenarioAnswersMap,
                communicationFrequency = (detailedPrefs["communicationFrequency"] as? String).orEmpty()
                    .ifBlank { "Thoughtful evening catch-ups" },
                personalSpaceNeed = (detailedPrefs["personalSpaceNeed"] as? String).orEmpty()
                    .ifBlank { "Balanced together & solo recharge" },
                affectionAndSupport = (detailedPrefs["affectionAndSupport"] as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: listOf("Warm words & reassurance", "Quiet presence & active listening"),
                conflictStyle = (detailedPrefs["conflictStyle"] as? String).orEmpty()
                    .ifBlank { "Pause briefly to stay calm, then talk it through" },
                relationshipPace = (detailedPrefs["relationshipPace"] as? String).orEmpty()
                    .ifBlank { "Steady, intentional steps" },
                dailyRoutine = (lifestyle["dailyRoutine"] as? String).orEmpty()
                    .ifBlank { "Balanced study/work & evening rest" },
                sleepActivity = (lifestyle["sleepActivity"] as? String).orEmpty()
                    .ifBlank { "Balanced morning-to-evening rhythm" },
                hobbies = (lifestyle["hobbies"] as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: listOf("Coffee & long walks"),
                indoorOutdoorBalance = (lifestyle["indoorOutdoorBalance"] as? String).orEmpty()
                    .ifBlank { "Mix of parks, cafes & cozy indoor nights" },
                socialHabits = (lifestyle["socialHabits"] as? String).orEmpty()
                    .ifBlank { "Small close-knit circles" },
                studyCareerPriority = (lifestyle["studyCareerPriority"] as? String).orEmpty()
                    .ifBlank { "Balanced focus on growth & connection" },
                evolutionTimeline = parsedTimeline,
                aiInsights = parsedInsights,
                matchingPreferences = MatchingPreferences.fromMap(privateProfile?.matchingPreferences.orEmpty()),
                matchFeedback = privateProfile?.matchFeedback
                    ?.mapNotNull { MatchFeedbackEntry.fromMap(it) }
                    .orEmpty(),
                personalMilestones = privateProfile?.personalMilestones
                    ?.map { RelationshipMilestoneItem.fromMap(it) }
                    ?.filter { it.title.isNotBlank() }
                    ?.ifEmpty { RelationshipJourneyCatalog.defaultMilestones }
                    ?: RelationshipJourneyCatalog.defaultMilestones,
                soloQuests = privateProfile?.soloQuests
                    ?.map { CoupleQuestItem.fromMap(it) }
                    ?.filter { it.title.isNotBlank() }
                    ?.ifEmpty { RelationshipJourneyCatalog.defaultQuests }
                    ?: RelationshipJourneyCatalog.defaultQuests,
                relationshipStructure = privateProfile?.relationshipStructure.orEmpty(),
                shareRelationshipStructurePublicly = privateProfile?.shareRelationshipStructurePublicly ?: false,
                optionalAgeBand = privateProfile?.optionalAgeBand.orEmpty(),
                optionalCampusAffiliation = privateProfile?.optionalCampusAffiliation.orEmpty()
            )
        }
    }
}

enum class VenueCategory(val label: String) {
    ALL("All"),
    CAFE("Cafes"),
    RESTAURANT("Restaurants"),
    PARK("Public Parks"),
    BOOKSTORE("Bookstores"),
    SPORTS("Sports Facilities"),
    UNIVERSITY("Universities"),
    SOCIAL_VENUE("Social Venues"),
    EVENT("Community Events")
}

data class SampleVenue(
    val id: String,
    val name: String,
    val category: VenueCategory,
    val neighborhood: String,
    val distanceLabel: String,
    val atmosphereTag: String,
    val upcomingEvent: String?,
    val suggestedActivity: String,
    val budgetTier: BudgetTier,
    val buddyModeWelcomed: Boolean,
    val mapX: Float,
    val mapY: Float,
    val regionId: String = "sunway_bandar_sunway",
    val distanceKm: Double = 0.5,
    val atmosphere: SocialAtmosphere = SocialAtmosphere.QUIET_COZY,
    val activityTypes: List<CommunityActivityType> = listOf(CommunityActivityType.CAFE_MEETUP),
    val typicalGroupSize: Int = 5,
    val dateWindow: EventDateWindow = EventDateWindow.WEEKEND,
    val latitude: Double = 3.0680,
    val longitude: Double = 101.6037
)

data class SampleMatchProfile(
    val id: String,
    val name: String,
    val age: Int,
    val contextLabel: String,
    val intention: RelationshipIntention,
    val coreValues: List<String>,
    val interests: List<String>,
    val preferredActivities: List<String> = emptyList(),
    val communicationStyle: String,
    val communicationFrequency: String = "Thoughtful evening catch-ups",
    val personalSpaceNeed: String = "Balanced together & solo recharge",
    val emotionalNeeds: List<String> = listOf("Active listening", "Honest check-ins"),
    val lifestyleRhythm: String,
    val relationshipPace: String = "Steady, intentional steps",
    val futureFocus: String = "Balanced focus on growth & connection",
    val boundaryHighlight: String,
    val boundaries: List<String> = emptyList(),
    val bioSnippet: String,
    val avatarInitials: String,
    val avatarToneIndex: Int,
    val structure: RelationshipStructure = RelationshipStructure.MONOGAMOUS,
    val structureDisclosedPublicly: Boolean = true
)

data class PotentialDifferenceItem(
    val dimension: String,
    val explanation: String,
    val discussionQuestion: String
)

data class MatchRecommendation(
    val candidateId: String,
    val candidateName: String,
    val intentionLabel: String,
    val structureLabel: String = "Structure shared privately upon connecting",
    val sharedValues: List<String>,
    val rankedValueHighlights: List<String>,
    val sharedActivities: List<String>,
    val similarCommunication: List<String>,
    val futureAndBoundaryNotes: List<String>,
    val potentialDifferences: List<PotentialDifferenceItem>,
    val topicsWorthDiscussing: List<String>,
    val suggestedFirstDateIdeas: List<String>,
    val recommendationReasons: List<String>,
    val internalPriorityScore: Int
)

sealed interface MatchEvaluationOutcome {
    data class Recommended(val recommendation: MatchRecommendation) : MatchEvaluationOutcome
    data class FilteredOut(
        val candidateId: String,
        val candidateName: String,
        val reason: String
    ) : MatchEvaluationOutcome
}

data class CompatibilityBreakdown(
    val sharedValues: List<String>,
    val sharedInterests: List<String>,
    val whySuggested: String,
    val complementaryDifferences: List<String>,
    val conversationStarters: List<String>,
    val suggestedDateIdea: String
)

data class PersonalityInsightItem(
    val id: String,
    val categoryLabel: String,
    val suggestedText: String
)
