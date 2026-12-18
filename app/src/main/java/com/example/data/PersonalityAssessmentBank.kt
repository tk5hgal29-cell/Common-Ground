package com.example.data

import com.example.model.UserRelationshipProfile
import kotlin.math.roundToInt

data class ScenarioChoice(
    val score: Int,
    val label: String
)

data class BigFiveScenarioQuestion(
    val id: String,
    val dimensionKey: String,
    val dimensionTitle: String,
    val scenarioPrompt: String,
    val whyItMatters: String,
    val choices: List<ScenarioChoice>
)

object PersonalityAssessmentBank {

    val testModuleTitles = listOf(
        "Personality",
        "Preferences",
        "Values Top 5",
        "Lifestyle",
        "Dynamic Profile"
    )

    // Clearly labeled exploratory scenario-based reflection questions (not a clinical or medical test).
    val bigFiveScenarios: List<BigFiveScenarioQuestion> = listOf(
        BigFiveScenarioQuestion(
            id = "openness_1",
            dimensionKey = "openness",
            dimensionTitle = "Openness to Experience",
            scenarioPrompt = "You have a free Saturday afternoon with someone new. Which setting sounds most energizing?",
            whyItMatters = "Helps match activity styles—from familiar cozy rituals to exploring unfamiliar exhibits or ideas.",
            choices = listOf(
                ScenarioChoice(1, "A familiar cafe we both already know well"),
                ScenarioChoice(2, "Walking a reliable neighborhood route"),
                ScenarioChoice(3, "Trying a new tea spot plus casual conversation"),
                ScenarioChoice(4, "An indie museum exhibit followed by a reflection walk"),
                ScenarioChoice(5, "An unusual workshop or spontaneous creative pop-up")
            )
        ),
        BigFiveScenarioQuestion(
            id = "openness_2",
            dimensionKey = "openness",
            dimensionTitle = "Openness to Experience",
            scenarioPrompt = "During a late-evening talk, your date brings up a worldview very different from yours. Your usual reaction?",
            whyItMatters = "Shows how much philosophical curiosity vs. grounded practicality feels natural to you.",
            choices = listOf(
                ScenarioChoice(1, "Prefer steering back to practical everyday topics"),
                ScenarioChoice(2, "Listen politely, then move to concrete plans"),
                ScenarioChoice(3, "Ask a few questions while sharing my perspective"),
                ScenarioChoice(4, "Get genuinely curious and explore why they think that"),
                ScenarioChoice(5, "Love diving deep into abstract \"what if\" questions")
            )
        ),
        BigFiveScenarioQuestion(
            id = "conscientiousness_1",
            dimensionKey = "conscientiousness",
            dimensionTitle = "Conscientiousness & Structure",
            scenarioPrompt = "You're planning a weekend meetup during a busy semester or workweek. How do you approach it?",
            whyItMatters = "Aligning expectations around punctuality, advance planning, and spontaneity prevents early friction.",
            choices = listOf(
                ScenarioChoice(1, "Decide last minute based on how the day feels"),
                ScenarioChoice(2, "Pick a loose afternoon window and improvise"),
                ScenarioChoice(3, "Agree on a place and time a day or two ahead"),
                ScenarioChoice(4, "Choose time, backup indoor spot, and budget clearly"),
                ScenarioChoice(5, "Put it on the calendar early and confirm details calmly")
            )
        ),
        BigFiveScenarioQuestion(
            id = "conscientiousness_2",
            dimensionKey = "conscientiousness",
            dimensionTitle = "Conscientiousness & Structure",
            scenarioPrompt = "If plans need to shift unexpectedly because an assignment or shift runs late, what helps most?",
            whyItMatters = "Clarifies how both partners handle reliability and sudden schedule changes.",
            choices = listOf(
                ScenarioChoice(1, "Reschedule casually whenever energy lines up"),
                ScenarioChoice(2, "Quick text an hour before is totally fine"),
                ScenarioChoice(3, "Let each other know a couple hours ahead"),
                ScenarioChoice(4, "Give early notice plus suggest two concrete new times"),
                ScenarioChoice(5, "Very intentional follow-through and clear commitments")
            )
        ),
        BigFiveScenarioQuestion(
            id = "extraversion_1",
            dimensionKey = "extraversion",
            dimensionTitle = "Extraversion & Social Energy",
            scenarioPrompt = "You're invited to a lively community gathering where you only know one person. After 90 minutes, you usually feel:",
            whyItMatters = "Helps balance quiet 1-on-1 dates with group/Buddy Mode hangouts without draining your battery.",
            choices = listOf(
                ScenarioChoice(1, "Ready for quiet solo rest and 1-on-1 next time"),
                ScenarioChoice(2, "Glad I came, prefer smaller chats in a quiet corner"),
                ScenarioChoice(3, "Balanced—happy to mingle then head out on time"),
                ScenarioChoice(4, "Warmed up and enjoying meeting new faces"),
                ScenarioChoice(5, "Fully energized and wanting to organize the next hangout")
            )
        ),
        BigFiveScenarioQuestion(
            id = "extraversion_2",
            dimensionKey = "extraversion",
            dimensionTitle = "Extraversion & Social Energy",
            scenarioPrompt = "After an exhausting week, what kind of connection feels most restorative?",
            whyItMatters = "Reveals whether connection restores you through quiet companionship or lively shared energy.",
            choices = listOf(
                ScenarioChoice(1, "Quiet alone time first, then a brief warm voice note"),
                ScenarioChoice(2, "Sitting together reading or cooking with minimal small talk"),
                ScenarioChoice(3, "An unhurried walk with one person"),
                ScenarioChoice(4, "Cooking dinner with two or three close friends"),
                ScenarioChoice(5, "Going out to trivia, music, or a bustling campus event")
            )
        ),
        BigFiveScenarioQuestion(
            id = "agreeableness_1",
            dimensionKey = "agreeableness",
            dimensionTitle = "Agreeableness & Warmth",
            scenarioPrompt = "You and someone you're seeing disagree on where to eat or spend Sunday afternoon. What comes naturally?",
            whyItMatters = "Highlights how you balance harmony and empathy with voicing your own clear preferences.",
            choices = listOf(
                ScenarioChoice(1, "State my preference directly and stick with what works"),
                ScenarioChoice(2, "Debate options playfully until the stronger case wins"),
                ScenarioChoice(3, "Trade off cleanly—this week yours, next week mine"),
                ScenarioChoice(4, "Check what they're craving and find overlap cheerfully"),
                ScenarioChoice(5, "Prioritize their comfort and warmth first")
            )
        ),
        BigFiveScenarioQuestion(
            id = "agreeableness_2",
            dimensionKey = "agreeableness",
            dimensionTitle = "Agreeableness & Warmth",
            scenarioPrompt = "A friend or partner shares a mistake they feel embarrassed about. Your instinct is to:",
            whyItMatters = "Shows how reassurance, honesty, and emotional generosity blend in your support style.",
            choices = listOf(
                ScenarioChoice(1, "Give straightforward objective feedback right away"),
                ScenarioChoice(2, "Help them troubleshoot practical next steps quickly"),
                ScenarioChoice(3, "Listen first, then offer honest gentle perspective"),
                ScenarioChoice(4, "Validate how they feel before problem-solving"),
                ScenarioChoice(5, "Lead with deep patience, warmth, and zero judgment")
            )
        ),
        BigFiveScenarioQuestion(
            id = "stability_1",
            dimensionKey = "stability",
            dimensionTitle = "Emotional Stability & Steadiness",
            scenarioPrompt = "Someone you care about hasn't replied for several hours during a busy day. What happens inside?",
            whyItMatters = "Helps partners understand what kind of reassurance or pacing helps you feel grounded.",
            choices = listOf(
                ScenarioChoice(1, "I worry easily that something might be wrong"),
                ScenarioChoice(2, "I check my phone a few times until hearing back"),
                ScenarioChoice(3, "I notice the silence briefly, then refocus on my day"),
                ScenarioChoice(4, "I assume they're busy and enjoy my own focus"),
                ScenarioChoice(5, "Completely steady—no stress until we catch up later")
            )
        ),
        BigFiveScenarioQuestion(
            id = "stability_2",
            dimensionKey = "stability",
            dimensionTitle = "Emotional Stability & Steadiness",
            scenarioPrompt = "When a misunderstanding comes up between you and a date, how quickly do you feel centered again?",
            whyItMatters = "Clarifies emotional recovery time so neither person feels rushed or shut out during conflict.",
            choices = listOf(
                ScenarioChoice(1, "It lingers strongly and takes a couple days to settle"),
                ScenarioChoice(2, "I feel tense and need extra reassurance afterward"),
                ScenarioChoice(3, "A short walk or breathing room helps me reset"),
                ScenarioChoice(4, "I can usually talk calmly within twenty minutes"),
                ScenarioChoice(5, "I stay grounded in the moment and focus on repair")
            )
        )
    )

    val communicationFrequencyOptions = listOf(
        "Steady daily check-ins",
        "Thoughtful evening catch-ups",
        "Unhurried every-other-day texts",
        "Mostly in-person + logistics texts"
    )

    val personalSpaceOptions = listOf(
        "High solo recharge time",
        "Balanced together & solo recharge",
        "High shared togetherness"
    )

    val affectionSupportOptions = listOf(
        "Warm words & reassurance",
        "Quiet presence & active listening",
        "Thoughtful acts & practical help",
        "Quality unhurried time",
        "Gentle physical closeness"
    )

    val conflictPreferenceOptions = listOf(
        "Talk through calmly right away",
        "Pause briefly to stay calm, then talk it through",
        "Write thoughts clearly before speaking",
        "Gentle check-in with clear boundaries"
    )

    val relationshipPaceOptions = listOf(
        "Slow & friendship-first",
        "Steady, intentional steps",
        "Clear milestones & regular check-ins"
    )

    val coreValuesCatalog = listOf(
        "Honesty",
        "Kindness",
        "Growth",
        "Independence",
        "Curiosity",
        "Family",
        "Adventure",
        "Stability",
        "Respect",
        "Patience",
        "Empathy"
    )

    val dailyRoutineOptions = listOf(
        "Structured weekday rhythm",
        "Balanced study/work & evening rest",
        "Flexible & spontaneous days"
    )

    val sleepActivityOptions = listOf(
        "Early bird mornings",
        "Balanced morning-to-evening rhythm",
        "Night owl evenings"
    )

    val hobbyCatalog = listOf(
        "Coffee & long walks",
        "Cooking & baking",
        "Books & journaling",
        "Acoustic music & concerts",
        "Art, museums & photography",
        "Hiking & botanical parks",
        "Board games & trivia",
        "Campus clubs & volunteering",
        "Fitness, yoga & running"
    )

    val indoorOutdoorOptions = listOf(
        "Mostly outdoors & parks",
        "Mix of parks, cafes & cozy indoor nights",
        "Cozy indoor creative & home nights"
    )

    val socialHabitOptions = listOf(
        "Deep 1-on-1 hangouts",
        "Small close-knit circles",
        "Lively community & campus events"
    )

    val studyCareerPriorityOptions = listOf(
        "Deep focus on study/career right now",
        "Balanced focus on growth & connection",
        "Exploring life paths with open availability"
    )

    fun computeDimensionRatings(
        answers: Map<String, Int>,
        fallback: UserRelationshipProfile
    ): Map<String, Int> {
        fun averageFor(dim: String, defaultVal: Int): Int {
            val matching = bigFiveScenarios
                .filter { it.dimensionKey == dim }
                .mapNotNull { answers[it.id] }
            return if (matching.isEmpty()) defaultVal
            else matching.average().roundToInt().coerceIn(1, 5)
        }
        return mapOf(
            "openness" to averageFor("openness", fallback.bigFiveOpenness),
            "conscientiousness" to averageFor("conscientiousness", fallback.bigFiveConscientiousness),
            "extraversion" to averageFor("extraversion", fallback.bigFiveExtraversion),
            "agreeableness" to averageFor("agreeableness", fallback.bigFiveAgreeableness),
            "stability" to averageFor("stability", fallback.bigFiveStability)
        )
    }
}
