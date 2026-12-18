package com.example

import com.example.data.DateSuggestionEngine
import com.example.model.BudgetTier
import com.example.model.CoupleQuestItem
import com.example.model.DateActivityOption
import com.example.model.DatePlan
import com.example.model.ParticipantDateInput
import com.example.model.RelationshipJourneyCatalog
import com.example.model.RelationshipMilestoneItem
import com.example.model.SharedRelationship
import com.example.model.UserRelationshipProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateAndGrowthEngineTest {

    @Test
    fun `DateSuggestionEngine prioritizes shared nature and new activities without reading calendars`() {
        val profile = UserRelationshipProfile(
            userId = "u_me",
            lifestylePreferences = listOf("Nature", "Trying new activities"),
            hobbies = listOf("Outdoors", "Board games")
        )
        val myInput = ParticipantDateInput(
            userId = "u_me",
            availableDays = listOf("Sat", "Sun"),
            budget = BudgetTier.MODERATE.name,
            preferredActivities = listOf("Nature walks", "Cooking classes", "Outdoor sports")
        )
        val partnerInput = ParticipantDateInput(
            userId = "u_partner",
            availableDays = listOf("Fri", "Sat"),
            budget = BudgetTier.MODERATE.name,
            preferredActivities = listOf("Nature walks", "Cafe visits", "Board games")
        )

        val suggestions = DateSuggestionEngine.suggestSharedActivities(
            myProfile = profile,
            myInput = myInput,
            partnerInput = partnerInput,
            partnerInterests = listOf("Nature", "New activities", "Cooking")
        )

        assertTrue(suggestions.isNotEmpty())
        val titles = suggestions.map { it.title }
        assertTrue("Nature walks" in titles)
        assertTrue("Cafe visits" in titles || "Cooking classes" in titles || "Board games" in titles || "Outdoor sports" in titles)
        assertTrue(suggestions.first().reason.isNotBlank())

        val overlap = DateSuggestionEngine.findOverlappingDays(myInput, partnerInput)
        assertEquals(listOf("Sat"), overlap)
    }

    @Test
    fun `DatePlan parses collaborative participant inputs and voting options cleanly`() {
        val opt = DateActivityOption(
            id = "opt_1",
            title = "Board games",
            venueHint = "Sunway Lounge",
            budgetTier = BudgetTier.LOW.name,
            suggestedByUid = "alice",
            votes = listOf("alice", "bob")
        )
        val input = ParticipantDateInput(
            userId = "bob",
            preferredDateTime = "Sat 3pm",
            availableDays = listOf("Sat"),
            budget = BudgetTier.LOW.name,
            preferredActivities = listOf("Board games"),
            travelDistance = "Short transit (≤ 3 km)",
            preferredAtmosphere = "Casual & Playful",
            foodPreferences = listOf("Tea & dessert")
        )

        val plan = DatePlan(
            planId = "plan_1",
            creatorId = "alice",
            participants = listOf("alice", "bob"),
            partnerName = "Bob",
            participantInputs = mapOf("bob" to input.toMap()),
            proposedOptions = listOf(opt.toMap()),
            selectedOptionId = "opt_1"
        )

        val parsedInputs = plan.parsedParticipantInputs()
        val parsedOptions = plan.parsedProposedOptions()
        assertEquals(listOf("Sat"), parsedInputs["bob"]?.availableDays)
        assertEquals("Short transit (≤ 3 km)", parsedInputs["bob"]?.travelDistance)
        assertEquals(listOf("alice", "bob"), parsedOptions.first().votes)
    }

    @Test
    fun `Relationship catalog provides 8 optional milestones and 6 cooperative couple quests`() {
        assertEquals(8, RelationshipJourneyCatalog.defaultMilestones.size)
        assertEquals("First interaction", RelationshipJourneyCatalog.defaultMilestones.first().title)
        assertEquals("Started a committed relationship", RelationshipJourneyCatalog.defaultMilestones.last().title)

        assertEquals(6, RelationshipJourneyCatalog.defaultQuests.size)
        val questTitles = RelationshipJourneyCatalog.defaultQuests.map { it.title }
        assertTrue("Cook a new meal" in questTitles)
        assertTrue("Explore a new location" in questTitles)
        assertTrue("Share a favorite book" in questTitles)
        assertTrue("Try a new sport" in questTitles)
        assertTrue("Discuss a future goal" in questTitles)
        assertTrue("Exchange appreciation" in questTitles)
    }

    @Test
    fun `SharedRelationship parses customized milestones and quests`() {
        val customMs = RelationshipMilestoneItem(
            id = "ms_1",
            title = "First walk at Sunway",
            completed = true,
            skipped = false,
            isCustom = true,
            dateLabel = "Dec 7"
        )
        val customQuest = CoupleQuestItem(
            id = "q_1",
            title = "Cook a new meal",
            completed = true,
            sharedMemoryNote = "Made vegetable pasta together",
            completedDateLabel = "Dec 7"
        )
        val rel = SharedRelationship(
            relationshipId = "rel_1",
            milestones = listOf(customMs.toMap()),
            coupleQuests = listOf(customQuest.toMap())
        )

        assertEquals("First walk at Sunway", rel.parsedMilestones().first().title)
        assertTrue(rel.parsedMilestones().first().completed)
        assertFalse(rel.parsedMilestones().first().skipped)
        assertEquals("Made vegetable pasta together", rel.parsedCoupleQuests().first().sharedMemoryNote)
    }
}
