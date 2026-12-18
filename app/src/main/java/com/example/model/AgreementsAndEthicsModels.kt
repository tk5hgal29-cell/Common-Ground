package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------------------------------------------------------------------
// Module 2: Relationship Agreements (/relationshipAgreements/{agreementId})
// ---------------------------------------------------------------------------

enum class AgreementCategory(
    val label: String,
    val promptHint: String,
    val requiresExplicitAdultOptIn: Boolean = false
) {
    EXCLUSIVITY(
        "Exclusivity",
        "Clear shared understanding of romantic or dating exclusivity."
    ),
    SOCIAL_BOUNDARIES(
        "Social boundaries",
        "How you handle social media, parties, and introducing each other to circles."
    ),
    FRIENDSHIPS(
        "Friendships",
        "Respecting close friendships, exes, and individual social time."
    ),
    PERSONAL_SPACE(
        "Personal space",
        "Solo recharge time, study blocks, and quiet independence."
    ),
    TIME_TOGETHER(
        "Time together",
        "Weekly rhythms, quality dates, and balancing schedules."
    ),
    COMMUNICATION(
        "Communication",
        "Check-in cadence, conflict pause rules, and preferred channels."
    ),
    MONEY_EXPECTATIONS(
        "Money expectations",
        "Splitting dates, shared budgets, and low-cost activity norms."
    ),
    PRIVACY(
        "Privacy",
        "Phone privacy, keeping personal journals/reflections private, and photo sharing consent."
    ),
    SEXUAL_BOUNDARIES(
        "Sexual boundaries",
        "Optional adult-only agreement created only when both 18+ partners opt in voluntarily.",
        requiresExplicitAdultOptIn = true
    ),
    FUTURE_EXPECTATIONS(
        "Future expectations",
        "Academic, career, relocation, or long-term partnership milestones."
    );

    companion object {
        fun fromRaw(raw: String?): AgreementCategory =
            entries.firstOrNull { it.name == raw } ?: COMMUNICATION
    }
}

enum class AgreementStatus(val label: String) {
    PROPOSED("Awaiting Mutual Consent"),
    APPROVED("Mutually Approved"),
    REVOKED("Revoked");

    companion object {
        fun fromRaw(raw: String?): AgreementStatus =
            entries.firstOrNull { it.name == raw } ?: PROPOSED
    }
}

@Keep
@IgnoreExtraProperties
data class RelationshipAgreement(
    @DocumentId val agreementId: String = "",
    val relationshipId: String = "",
    val affectedPartnerIds: List<String> = emptyList(),
    val category: String = AgreementCategory.COMMUNICATION.name,
    val title: String = "",
    val terms: String = "",
    val proposedByUid: String = "",
    val lastEditedByUid: String = "",
    val consentedUids: List<String> = emptyList(),
    val consentDates: Map<String, String> = emptyMap(),
    val version: Int = 1,
    val status: String = AgreementStatus.PROPOSED.name,
    val adultBoundaryOptIn: Boolean = false,
    val revokedByUid: String = "",
    val revokedAtLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: AgreementCategory
        get() = AgreementCategory.fromRaw(category)

    val parsedStatus: AgreementStatus
        get() = AgreementStatus.fromRaw(status)

    val isApprovedByAll: Boolean
        get() = parsedStatus == AgreementStatus.APPROVED &&
            affectedPartnerIds.isNotEmpty() &&
            affectedPartnerIds.all { consentedUids.contains(it) }

    fun hasConsented(uid: String): Boolean = consentedUids.contains(uid)

    fun pendingPartnerIds(): List<String> =
        affectedPartnerIds.filterNot { consentedUids.contains(it) }
}

// ---------------------------------------------------------------------------
// Module 5: Ethical Monetization Catalog (No Loneliness Dark Patterns)
// ---------------------------------------------------------------------------

data class EthicalRevenueOption(
    val id: String,
    val title: String,
    val categoryTag: String,
    val priceDisplay: String,
    val description: String,
    val transparencyGuarantee: String
)

object EthicalMonetizationCatalog {
    val freeForeverCoreGuarantees = listOf(
        "Explainable compatibility matching & filtering (never hidden behind a paywall)",
        "100% visibility of mutual interest — never pay to see who likes you",
        "Full self-understanding modules, after-date reflections, and privacy controls",
        "Relationship agreements, weekly check-ins, milestones & graduation tools",
        "Instant data export (JSON) and permanent account deletion anytime"
    )

    val antiDarkPatternCommitments = listOf(
        "Never manipulate daily like limits or throttle free discovery exposure",
        "Never hide compatible users or genuine mutual interest behind paywalls",
        "Never create fake notifications, fake likes, or synthetic profiles",
        "Never sell, rent, or monetize private reflection or questionnaire data"
    )

    val supportedEthicalOptions = listOf(
        EthicalRevenueOption(
            id = "eth_personalization",
            title = "Optional Premium Personalization",
            categoryTag = "Optional Aesthetics",
            priceDisplay = "Optional • Free essentials always unlocked",
            description = "Warm seasonal journal themes, custom profile color palettes, and extended guided reflection prompts.",
            transparencyGuarantee = "Zero matching advantage or algorithmic boost—purely personal expression."
        ),
        EthicalRevenueOption(
            id = "eth_paid_events",
            title = "Ticketed Community Events",
            categoryTag = "Community Gatherings",
            priceDisplay = "Transparent at-cost pass (e.g., RM 15–RM 35)",
            description = "Small-group pottery, cooking sessions, and guided board game nights hosted by verified community organizers.",
            transparencyGuarantee = "Every event shows exact venue cost, host identity, and free community alternatives side by side."
        ),
        EthicalRevenueOption(
            id = "eth_venue_partnerships",
            title = "Transparent Venue Partnerships",
            categoryTag = "Local Neighborhood Perks",
            priceDisplay = "Clearly labeled partner discounts",
            description = "Daytime tea/coffee tables or quiet study corner perks with local Bandar Sunway & campus cafes.",
            transparencyGuarantee = "Partner venues are explicitly marked 'Sponsored Perk'—never mixed disguised as organic recommendations."
        ),
        EthicalRevenueOption(
            id = "eth_date_experiences",
            title = "Curated Date Experiences",
            categoryTag = "Real-World Dates",
            priceDisplay = "Optional per-activity booking",
            description = "Guided botanical scavenger walks, acoustic evening tickets, or beginner two-person cooking kits.",
            transparencyGuarantee = "Only shown as optional ideas inside Date Planner—free park & library dates remain first-class."
        ),
        EthicalRevenueOption(
            id = "eth_couple_learning",
            title = "Optional Couple Learning Programs",
            categoryTag = "Relationship Growth",
            priceDisplay = "Optional workshop pack",
            description = "Self-paced conversation packs on conflict repair, boundary setting, and shared life transitions.",
            transparencyGuarantee = "Core check-ins, shared agreements, and milestones stay 100% free before and after graduation."
        )
    )
}

// ---------------------------------------------------------------------------
// Module 6: Success Metrics (Meaningful Outcomes Only)
// ---------------------------------------------------------------------------

data class SuccessMetricTile(
    val id: String,
    val label: String,
    val valueText: String,
    val explanation: String
)

data class SuccessMetricsSummary(
    val meaningfulConnectionsCount: Int,
    val realDatesCount: Int,
    val secondDateIntentionsCount: Int,
    val mutualProgressItemsCount: Int,
    val averageSatisfactionLabel: String,
    val graduatedOrCoupleAchieved: Boolean,
    val safeCommunityGatheringsCount: Int,
    val tiles: List<SuccessMetricTile>
)

object SuccessMetricsCalculator {

    fun calculate(
        profile: UserRelationshipProfile,
        relationships: List<SharedRelationship>,
        agreements: List<RelationshipAgreement>,
        datePlans: List<DatePlan>,
        reflections: List<RelationshipReflection>,
        registrations: List<EventRegistration>,
        eventFeedback: List<EventFeedback>
    ): SuccessMetricsSummary {
        val activeRel = relationships.firstOrNull {
            SharedRelationshipStatus.fromRaw(it.status) == SharedRelationshipStatus.ACTIVE &&
                it.initiatorConsented && it.partnerConsented
        }

        // 1. Meaningful Connections: intentional expressed interests + active consented shared space
        val meaningfulConnections = profile.expressedInterestIds.size + if (activeRel != null) 1 else 0

        // 2. Real Dates: confirmed or completed real-world DatePlans
        val realDates = datePlans.count {
            val status = PlanStatus.fromRaw(it.confirmationStatus)
            status == PlanStatus.CONFIRMED || status == PlanStatus.COMPLETED
        }

        // 3. Second-Date Intentions: private/shared After-Date reflections expressing interest to meet again
        val secondDateIntentions = reflections.count { entry ->
            ReflectionType.fromRaw(entry.reflectionType) == ReflectionType.AFTER_DATE &&
                (
                    entry.privateAnswers["meetAgain"].orEmpty().contains("Yes", ignoreCase = true) ||
                        entry.sharedAnswers["meetAgain"].orEmpty().contains("Yes", ignoreCase = true)
                    )
        }

        // 4. Mutual Relationship Progress: completed milestones + couple quests + weekly check-ins + approved agreements
        val milestonesDone = (activeRel?.parsedMilestones() ?: profile.personalMilestones).count { it.completed }
        val questsDone = (activeRel?.parsedCoupleQuests() ?: profile.soloQuests).count { it.completed }
        val weeklyCheckIns = reflections.count {
            ReflectionType.fromRaw(it.reflectionType) == ReflectionType.WEEKLY_CHECKIN
        }
        val approvedAgreements = agreements.count { it.isApprovedByAll }
        val mutualProgress = milestonesDone + questsDone + weeklyCheckIns + approvedAgreements

        // 5. User-Reported Satisfaction: average comfort rating ("X/5") & event satisfaction
        val comfortRatings = reflections.mapNotNull { entry ->
            entry.privateAnswers["comfortRating"]
                ?.substringBefore("/")
                ?.trim()
                ?.toDoubleOrNull()
        }
        val eventRatings = eventFeedback.map { it.satisfactionRating.toDouble() }
        val combinedRatings = comfortRatings + eventRatings
        val avgSatisfactionLabel = if (combinedRatings.isEmpty()) {
            "No ratings yet"
        } else {
            val avg = combinedRatings.average()
            val rounded = kotlin.math.round(avg * 10.0) / 10.0
            "$rounded / 5.0"
        }

        // 6. Successful Relationship Graduation
        val mode = RelationshipMode.fromRaw(profile.mode)
        val graduated = mode == RelationshipMode.GRADUATED ||
            mode == RelationshipMode.COUPLE ||
            (activeRel?.isMutuallyGraduated == true)

        // 7. Event Safety & Quality: attended/checked-in public gatherings + safety-verified checkouts
        val safeEventsCount = registrations.count { reg ->
            reg.checkInStatus == CheckInStatus.CHECKED_IN.name ||
                reg.checkInStatus == CheckInStatus.CHECKED_OUT.name ||
                reg.attendanceStatus == AttendanceStatus.ATTENDED.name
        }.coerceAtLeast(eventFeedback.count { it.attendanceOutcome == AttendanceStatus.ATTENDED.name })

        val tiles = listOf(
            SuccessMetricTile(
                id = "meaningful_connections",
                label = "Meaningful Connections",
                valueText = "$meaningfulConnections",
                explanation = "Intentional interests & active consented partner spaces."
            ),
            SuccessMetricTile(
                id = "real_dates",
                label = "Real-World Dates",
                valueText = "$realDates",
                explanation = "Confirmed or completed offline plans beyond chat."
            ),
            SuccessMetricTile(
                id = "second_date_intentions",
                label = "Second-Date Intentions",
                valueText = "$secondDateIntentions",
                explanation = "After-date reflections feeling respected & wanting to meet again."
            ),
            SuccessMetricTile(
                id = "mutual_progress",
                label = "Mutual Progress",
                valueText = "$mutualProgress",
                explanation = "Approved agreements ($approvedAgreements), check-ins ($weeklyCheckIns), milestones & quests."
            ),
            SuccessMetricTile(
                id = "reported_satisfaction",
                label = "Reported Comfort & Satisfaction",
                valueText = avgSatisfactionLabel,
                explanation = "Directly from your private date comfort & opt-in event ratings."
            ),
            SuccessMetricTile(
                id = "graduation_status",
                label = "Relationship Graduation",
                valueText = if (graduated) "Achieved" else "In Journey",
                explanation = if (graduated) "Transitioned to Couple Mode or Graduated with full tools free." else "Measured by healthy connection—never keeping you stuck."
            ),
            SuccessMetricTile(
                id = "event_safety_quality",
                label = "Event Safety & Quality",
                valueText = "$safeEventsCount verified",
                explanation = "Public-venue, co-hosted gatherings with check-in & opt-in feedback."
            )
        )

        return SuccessMetricsSummary(
            meaningfulConnectionsCount = meaningfulConnections,
            realDatesCount = realDates,
            secondDateIntentionsCount = secondDateIntentions,
            mutualProgressItemsCount = mutualProgress,
            averageSatisfactionLabel = avgSatisfactionLabel,
            graduatedOrCoupleAchieved = graduated,
            safeCommunityGatheringsCount = safeEventsCount,
            tiles = tiles
        )
    }
}
