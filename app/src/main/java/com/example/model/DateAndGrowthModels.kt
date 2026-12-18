package com.example.model

/**
 * Collaborative preferences submitted independently by either connected member on a DatePlan
 * without exposing private calendars or exact locations.
 */
data class ParticipantDateInput(
    val userId: String = "",
    val preferredDateTime: String = "",
    val availableDays: List<String> = emptyList(),
    val budget: String = BudgetTier.LOW.name,
    val preferredActivities: List<String> = emptyList(),
    val travelDistance: String = "Short transit (≤ 3 km)",
    val preferredAtmosphere: String = SocialAtmosphere.QUIET_COZY.label,
    val foodPreferences: List<String> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "userId" to userId.take(128),
        "preferredDateTime" to preferredDateTime.take(60),
        "availableDays" to availableDays.take(7),
        "budget" to BudgetTier.fromRaw(budget).name,
        "preferredActivities" to preferredActivities.take(8),
        "travelDistance" to travelDistance.take(60),
        "preferredAtmosphere" to preferredAtmosphere.take(60),
        "foodPreferences" to foodPreferences.take(8)
    )

    companion object {
        fun fromMap(map: Map<*, *>): ParticipantDateInput {
            val days = (map["availableDays"] as? List<*>)?.filterIsInstance<String>().orEmpty()
            val acts = (map["preferredActivities"] as? List<*>)?.filterIsInstance<String>().orEmpty()
            val foods = (map["foodPreferences"] as? List<*>)?.filterIsInstance<String>().orEmpty()
            return ParticipantDateInput(
                userId = (map["userId"] as? String).orEmpty(),
                preferredDateTime = (map["preferredDateTime"] as? String).orEmpty(),
                availableDays = days,
                budget = (map["budget"] as? String).orEmpty().ifBlank { BudgetTier.LOW.name },
                preferredActivities = acts,
                travelDistance = (map["travelDistance"] as? String).orEmpty().ifBlank { "Short transit (≤ 3 km)" },
                preferredAtmosphere = (map["preferredAtmosphere"] as? String).orEmpty().ifBlank { SocialAtmosphere.QUIET_COZY.label },
                foodPreferences = foods
            )
        }
    }
}

/**
 * Activity option inside a shared DatePlan that both connected members can propose and vote on.
 */
data class DateActivityOption(
    val id: String = "",
    val title: String = "",
    val venueHint: String = "",
    val budgetTier: String = BudgetTier.LOW.name,
    val suggestedByUid: String = "",
    val votes: List<String> = emptyList()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(64),
        "title" to title.take(100),
        "venueHint" to venueHint.take(100),
        "budgetTier" to BudgetTier.fromRaw(budgetTier).name,
        "suggestedByUid" to suggestedByUid.take(128),
        "votes" to votes.distinct().take(2)
    )

    companion object {
        fun fromMap(map: Map<*, *>): DateActivityOption {
            val voteList = (map["votes"] as? List<*>)?.filterIsInstance<String>().orEmpty()
            return DateActivityOption(
                id = (map["id"] as? String).orEmpty(),
                title = (map["title"] as? String).orEmpty(),
                venueHint = (map["venueHint"] as? String).orEmpty(),
                budgetTier = (map["budgetTier"] as? String).orEmpty().ifBlank { BudgetTier.LOW.name },
                suggestedByUid = (map["suggestedByUid"] as? String).orEmpty(),
                votes = voteList
            )
        }
    }
}

data class SuggestedDateActivity(
    val title: String,
    val category: String,
    val defaultVenueHint: String,
    val budgetTier: BudgetTier,
    val reason: String
)

/**
 * Structured 6-question After-Date Reflection.
 * Private by default; user explicitly checks individual fields to share a highlight summary.
 */
data class AfterDateReflectionDraft(
    val comfortRating: Int = 4,
    val comfortNote: String = "",
    val enjoyedMost: String = "",
    val surprisedBy: String = "",
    val feltRespected: String = "Yes, completely",
    val respectedNote: String = "",
    val meetAgain: String = "Yes, would enjoy meeting again",
    val meetAgainNote: String = "",
    val understandBetter: String = "",
    val shareEnjoyedMost: Boolean = false,
    val shareSurprisedBy: Boolean = false,
    val shareMeetAgain: Boolean = false,
    val shareUnderstandBetter: Boolean = false
)

/**
 * Optional, customizable Relationship Milestone on a non-prescriptive visual journey.
 */
data class RelationshipMilestoneItem(
    val id: String = "",
    val title: String = "",
    val completed: Boolean = false,
    val skipped: Boolean = false,
    val isCustom: Boolean = false,
    val dateLabel: String = "",
    val memoryNote: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(64),
        "title" to title.take(100),
        "completed" to completed,
        "skipped" to skipped,
        "isCustom" to isCustom,
        "dateLabel" to dateLabel.take(40),
        "memoryNote" to memoryNote.take(240)
    )

    companion object {
        fun fromMap(map: Map<*, *>): RelationshipMilestoneItem = RelationshipMilestoneItem(
            id = (map["id"] as? String).orEmpty(),
            title = (map["title"] as? String).orEmpty(),
            completed = (map["completed"] as? Boolean) ?: false,
            skipped = (map["skipped"] as? Boolean) ?: false,
            isCustom = (map["isCustom"] as? Boolean) ?: false,
            dateLabel = (map["dateLabel"] as? String).orEmpty(),
            memoryNote = (map["memoryNote"] as? String).orEmpty()
        )
    }
}

/**
 * Cooperative Couple Quest (zero competition or partner scoring).
 */
data class CoupleQuestItem(
    val id: String = "",
    val title: String = "",
    val prompt: String = "",
    val completed: Boolean = false,
    val sharedMemoryNote: String = "",
    val completedDateLabel: String = "",
    val isCustom: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(64),
        "title" to title.take(100),
        "prompt" to prompt.take(240),
        "completed" to completed,
        "sharedMemoryNote" to sharedMemoryNote.take(300),
        "completedDateLabel" to completedDateLabel.take(40),
        "isCustom" to isCustom
    )

    companion object {
        fun fromMap(map: Map<*, *>): CoupleQuestItem = CoupleQuestItem(
            id = (map["id"] as? String).orEmpty(),
            title = (map["title"] as? String).orEmpty(),
            prompt = (map["prompt"] as? String).orEmpty(),
            completed = (map["completed"] as? Boolean) ?: false,
            sharedMemoryNote = (map["sharedMemoryNote"] as? String).orEmpty(),
            completedDateLabel = (map["completedDateLabel"] as? String).orEmpty(),
            isCustom = (map["isCustom"] as? Boolean) ?: false
        )
    }
}

object RelationshipJourneyCatalog {
    val availableDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    val travelDistanceOptions = listOf(
        "Walking (≤ 1 km)",
        "Short transit (≤ 3 km)",
        "City-wide (≤ 10 km)"
    )

    val dateActivityTags = listOf(
        "Nature walks",
        "Cafe visits",
        "Cooking classes",
        "Board games",
        "Outdoor sports",
        "Bookstores & reading",
        "Museum & art"
    )

    val foodPreferenceOptions = listOf(
        "Coffee & pastries",
        "Tea & dessert",
        "Casual local / hawker",
        "Halal-friendly",
        "Vegetarian / plant-forward",
        "Sit-down cozy dinner"
    )

    val respectOptions = listOf(
        "Yes, completely",
        "Mostly yes",
        "Unsure — want to pause & think",
        "No, felt uncomfortable"
    )

    val meetAgainOptions = listOf(
        "Yes, would enjoy meeting again",
        "Maybe — taking time to reflect",
        "No, prefer not to meet again"
    )

    val defaultMilestones: List<RelationshipMilestoneItem> = listOf(
        RelationshipMilestoneItem(id = "ms_first_interaction", title = "First interaction"),
        RelationshipMilestoneItem(id = "ms_meaningful_convo", title = "First meaningful conversation"),
        RelationshipMilestoneItem(id = "ms_first_call", title = "First call"),
        RelationshipMilestoneItem(id = "ms_first_date", title = "First date"),
        RelationshipMilestoneItem(id = "ms_second_date", title = "Second date"),
        RelationshipMilestoneItem(id = "ms_third_date", title = "Third date"),
        RelationshipMilestoneItem(id = "ms_exclusivity", title = "Discussed exclusivity"),
        RelationshipMilestoneItem(id = "ms_committed", title = "Started a committed relationship")
    )

    val defaultQuests: List<CoupleQuestItem> = listOf(
        CoupleQuestItem(
            id = "quest_cook_meal",
            title = "Cook a new meal",
            prompt = "Pick an unfamiliar recipe, shop together, and enjoy figuring it out side by side."
        ),
        CoupleQuestItem(
            id = "quest_explore_location",
            title = "Explore a new location",
            prompt = "Visit a neighborhood park, campus corner, or local spot neither of you has explored."
        ),
        CoupleQuestItem(
            id = "quest_share_book",
            title = "Share a favorite book",
            prompt = "Trade a meaningful chapter, poem, or podcast and talk about why it stayed with you."
        ),
        CoupleQuestItem(
            id = "quest_try_sport",
            title = "Try a new sport",
            prompt = "Play casual badminton, go bouldering, or take a beginner walk-and-stretch session together."
        ),
        CoupleQuestItem(
            id = "quest_future_goal",
            title = "Discuss a future goal",
            prompt = "Share one personal aspiration for the next six months and how you can cheer each other on."
        ),
        CoupleQuestItem(
            id = "quest_exchange_appreciation",
            title = "Exchange appreciation",
            prompt = "Take five unhurried minutes to name two specific things you appreciate about each other."
        )
    )

    val feelOptions = listOf("heard", "calm", "appreciated", "overwhelmed", "uncertain", "connected")
    val needOptions = listOf(
        "a quick check-in before plans change",
        "quiet uninterrupted time together",
        "reassurance when things get busy",
        "more space to recharge solo"
    )
}
