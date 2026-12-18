package com.example.data

import com.example.model.BudgetTier
import com.example.model.ParticipantDateInput
import com.example.model.SuggestedDateActivity
import com.example.model.UserRelationshipProfile

/**
 * Pure-Kotlin suggestion engine matching two mutually connected people's shared interests,
 * preferred activities, budgets, atmospheres, and food tastes without reading private calendars.
 */
object DateSuggestionEngine {

    private data class CatalogActivity(
        val title: String,
        val category: String,
        val defaultVenueHint: String,
        val budgetTier: BudgetTier,
        val interestKeywords: Set<String>
    )

    private val catalog = listOf(
        CatalogActivity(
            title = "Nature walks",
            category = "Parks",
            defaultVenueHint = "Public botanical garden or Sunway Green Trail",
            budgetTier = BudgetTier.FREE,
            interestKeywords = setOf("nature", "outdoors", "hiking", "park", "parks", "walk", "walking", "botanical")
        ),
        CatalogActivity(
            title = "Cafe visits",
            category = "Cafes",
            defaultVenueHint = "Sunlit public coffee or tea house",
            budgetTier = BudgetTier.LOW,
            interestKeywords = setOf("coffee", "tea", "cafe", "cafes", "books", "journaling", "quiet", "chat", "new activities")
        ),
        CatalogActivity(
            title = "Cooking classes",
            category = "Restaurants",
            defaultVenueHint = "Beginner small-group kitchen or cooking workshop",
            budgetTier = BudgetTier.MODERATE,
            interestKeywords = setOf("cooking", "baking", "food", "new activities", "trying new")
        ),
        CatalogActivity(
            title = "Board games",
            category = "Social Venues",
            defaultVenueHint = "Co-op board game cafe or campus student lounge",
            budgetTier = BudgetTier.LOW,
            interestKeywords = setOf("board games", "trivia", "games", "playful", "new activities", "trying new")
        ),
        CatalogActivity(
            title = "Outdoor sports",
            category = "Sports Facilities",
            defaultVenueHint = "Public badminton court, jogging track, or park lawn",
            budgetTier = BudgetTier.LOW,
            interestKeywords = setOf("sports", "badminton", "fitness", "running", "yoga", "outdoors", "active", "new activities")
        ),
        CatalogActivity(
            title = "Bookstores & reading",
            category = "Bookstores",
            defaultVenueHint = "Local independent bookstore & reading nook",
            budgetTier = BudgetTier.FREE,
            interestKeywords = setOf("books", "reading", "journaling", "art", "museums", "study")
        )
    )

    fun suggestSharedActivities(
        myProfile: UserRelationshipProfile,
        myInput: ParticipantDateInput?,
        partnerInput: ParticipantDateInput?,
        partnerInterests: List<String> = emptyList()
    ): List<SuggestedDateActivity> {
        val myTokens = buildTokenSet(
            myProfile.lifestylePreferences + myProfile.hobbies + (myInput?.preferredActivities.orEmpty())
        )
        val partnerTokens = buildTokenSet(
            partnerInterests + (partnerInput?.preferredActivities.orEmpty())
        )
        val combinedTokens = myTokens + partnerTokens

        val myMaxBudget = BudgetTier.fromRaw(myInput?.budget)
        val partnerMaxBudget = partnerInput?.let { BudgetTier.fromRaw(it.budget) }
        val effectiveBudgetCap = if (partnerMaxBudget != null) {
            minOf(myMaxBudget.ordinal, partnerMaxBudget.ordinal)
        } else {
            BudgetTier.MODERATE.ordinal
        }

        val scored = catalog.map { item ->
            val sharedMatches = item.interestKeywords.filter { kw ->
                myTokens.any { it.contains(kw) || kw.contains(it) } &&
                    (partnerTokens.isEmpty() || partnerTokens.any { it.contains(kw) || kw.contains(it) })
            }
            val anyMatches = item.interestKeywords.filter { kw ->
                combinedTokens.any { it.contains(kw) || kw.contains(it) }
            }
            val budgetBonus = if (item.budgetTier.ordinal <= effectiveBudgetCap) 2 else 0
            val score = (sharedMatches.size * 4) + (anyMatches.size * 2) + budgetBonus

            val reason = when {
                sharedMatches.isNotEmpty() ->
                    "Matches shared interests (${sharedMatches.take(2).joinToString(", ")}) and fits your preferred pace."
                anyMatches.isNotEmpty() ->
                    "Aligned with your activity preferences (${anyMatches.first()}) in a public setting."
                else ->
                    "Calm, low-pressure way to connect in person at your own comfort level."
            }

            score to SuggestedDateActivity(
                title = item.title,
                category = item.category,
                defaultVenueHint = item.defaultVenueHint,
                budgetTier = item.budgetTier,
                reason = reason
            )
        }.sortedByDescending { it.first }

        return scored.map { it.second }.take(5)
    }

    fun findOverlappingDays(
        first: ParticipantDateInput?,
        second: ParticipantDateInput?
    ): List<String> {
        if (first == null || second == null) return emptyList()
        if (first.availableDays.isEmpty() || second.availableDays.isEmpty()) return emptyList()
        val secondSet = second.availableDays.toSet()
        return first.availableDays.filter { it in secondSet }
    }

    private fun buildTokenSet(rawItems: List<String>): Set<String> =
        rawItems
            .flatMap { it.lowercase().split("&", ",", "/") }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
}
