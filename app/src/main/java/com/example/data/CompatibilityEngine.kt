package com.example.data

import com.example.model.CompatibilityBreakdown
import com.example.model.MatchEvaluationOutcome
import com.example.model.MatchFeedbackEntry
import com.example.model.MatchRecommendation
import com.example.model.MatchingPreferences
import com.example.model.PersonalityInsightItem
import com.example.model.PotentialDifferenceItem
import com.example.model.PreferenceStrictness
import com.example.model.PublishedProfile
import com.example.model.RelationshipIntention
import com.example.model.RelationshipStructure
import com.example.model.SampleMatchProfile
import com.example.model.UserRelationshipProfile

/**
 * Explainable, modular 8-dimension compatibility engine for Common Ground.
 *
 * Design invariants:
 * 1. Never computes or displays an unsupported "compatibility percentage".
 * 2. Never labels anyone a "perfect partner".
 * 3. Never uses inferred sensitive characteristics or payment status.
 * 4. Strictly enforces mutual intention & relationship-structure alignment plus explicit dealbreakers.
 * 5. Explains both shared ground and constructive differences worth discussing.
 */
object CompatibilityEngine {

    private data class CandidateInput(
        val id: String,
        val name: String,
        val intention: RelationshipIntention,
        val structure: RelationshipStructure?,
        val values: List<String>,
        val interests: List<String>,
        val preferredActivities: List<String>,
        val communicationStyle: String?,
        val communicationFrequency: String?,
        val personalSpaceNeed: String?,
        val emotionalNeeds: List<String>,
        val lifestyleRhythm: String?,
        val relationshipPace: String?,
        val futureFocus: String?,
        val boundaries: List<String>,
        val boundaryHighlight: String,
        val isPublishedPublicOnly: Boolean
    )

    private fun fromSample(candidate: SampleMatchProfile): CandidateInput = CandidateInput(
        id = candidate.id,
        name = candidate.name,
        intention = candidate.intention,
        structure = if (candidate.structureDisclosedPublicly) candidate.structure else null,
        values = candidate.coreValues,
        interests = candidate.interests,
        preferredActivities = candidate.preferredActivities,
        communicationStyle = candidate.communicationStyle,
        communicationFrequency = candidate.communicationFrequency,
        personalSpaceNeed = candidate.personalSpaceNeed,
        emotionalNeeds = candidate.emotionalNeeds,
        lifestyleRhythm = candidate.lifestyleRhythm,
        relationshipPace = candidate.relationshipPace,
        futureFocus = candidate.futureFocus,
        boundaries = candidate.boundaries,
        boundaryHighlight = candidate.boundaryHighlight,
        isPublishedPublicOnly = false
    )

    private fun fromPublishedPeer(peer: PublishedProfile): CandidateInput {
        val commStyleFromPublicSummary = peer.publicPersonalitySummary
            .takeIf { it.startsWith("Communication style:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        return CandidateInput(
            id = peer.userId,
            name = peer.publicDisplayName,
            intention = RelationshipIntention.fromRaw(peer.relationshipIntent),
            structure = RelationshipStructure.fromRaw(peer.relationshipStructure),
            values = peer.values,
            interests = peer.interests,
            preferredActivities = emptyList(),
            communicationStyle = commStyleFromPublicSummary,
            communicationFrequency = null,
            personalSpaceNeed = null,
            emotionalNeeds = emptyList(),
            lifestyleRhythm = null,
            relationshipPace = null,
            futureFocus = null,
            boundaries = emptyList(),
            boundaryHighlight = "Public profile only — pacing & personal boundaries are shared personally.",
            isPublishedPublicOnly = true
        )
    }

    // -----------------------------------------------------------------------
    // 1. Mutual Intention & Structure Compatibility Gates
    // -----------------------------------------------------------------------
    fun areIntentionsMutuallyCompatible(
        userIntention: RelationshipIntention,
        candidateIntention: RelationshipIntention,
        strictness: PreferenceStrictness
    ): Boolean {
        if (userIntention == candidateIntention) return true
        // Legacy INTENTIONAL_DATING and LONG_TERM_PARTNERSHIP represent the same commitment tier
        val longTermSet = setOf(RelationshipIntention.LONG_TERM_PARTNERSHIP, RelationshipIntention.INTENTIONAL_DATING)
        if (userIntention in longTermSet && candidateIntention in longTermSet) return true
        if (strictness == PreferenceStrictness.MANDATORY) return false
        return when (userIntention) {
            RelationshipIntention.SERIOUS_PARTNERSHIP ->
                candidateIntention in longTermSet
            RelationshipIntention.LONG_TERM_PARTNERSHIP,
            RelationshipIntention.INTENTIONAL_DATING ->
                candidateIntention == RelationshipIntention.SERIOUS_PARTNERSHIP ||
                    candidateIntention == RelationshipIntention.EXPLORING
            RelationshipIntention.CASUAL_DATING ->
                candidateIntention == RelationshipIntention.EXPLORING ||
                    candidateIntention == RelationshipIntention.CONSENSUAL_NON_MONOGAMY
            RelationshipIntention.EXPLORING ->
                candidateIntention in longTermSet ||
                    candidateIntention == RelationshipIntention.CASUAL_DATING
            RelationshipIntention.CONSENSUAL_NON_MONOGAMY ->
                candidateIntention == RelationshipIntention.CASUAL_DATING
            RelationshipIntention.FWB_ADULT_DISCLOSED -> false
        }
    }

    fun areStructuresMutuallyCompatible(
        userStructure: RelationshipStructure?,
        candidateStructure: RelationshipStructure?,
        strictness: PreferenceStrictness
    ): Boolean {
        if (userStructure == null || candidateStructure == null) return true
        if (userStructure == candidateStructure) return true
        if (userStructure == RelationshipStructure.NOT_SURE_YET ||
            candidateStructure == RelationshipStructure.NOT_SURE_YET
        ) {
            return strictness != PreferenceStrictness.MANDATORY
        }
        val nonMonogamousFamily = setOf(
            RelationshipStructure.OPEN_RELATIONSHIP,
            RelationshipStructure.ETHICAL_NON_MONOGAMY,
            RelationshipStructure.OTHER_CONSENSUAL
        )
        if (userStructure == RelationshipStructure.MONOGAMOUS ||
            candidateStructure == RelationshipStructure.MONOGAMOUS
        ) {
            return false
        }
        if (userStructure in nonMonogamousFamily && candidateStructure in nonMonogamousFamily) {
            return strictness != PreferenceStrictness.MANDATORY
        }
        return false
    }

    // -----------------------------------------------------------------------
    // Public Entry Points
    // -----------------------------------------------------------------------
    fun evaluateSampleOutcome(
        user: UserRelationshipProfile,
        candidate: SampleMatchProfile
    ): MatchEvaluationOutcome = evaluateCandidate(user, fromSample(candidate))

    fun evaluatePublishedPeerOutcome(
        user: UserRelationshipProfile,
        peer: PublishedProfile
    ): MatchEvaluationOutcome = evaluateCandidate(user, fromPublishedPeer(peer))

    fun rankAndFilterSamples(
        user: UserRelationshipProfile,
        candidates: List<SampleMatchProfile>
    ): Pair<List<Pair<SampleMatchProfile, MatchRecommendation>>, List<MatchEvaluationOutcome.FilteredOut>> {
        val recommended = mutableListOf<Pair<SampleMatchProfile, MatchRecommendation>>()
        val filtered = mutableListOf<MatchEvaluationOutcome.FilteredOut>()
        candidates.forEach { candidate ->
            when (val outcome = evaluateSampleOutcome(user, candidate)) {
                is MatchEvaluationOutcome.Recommended -> recommended.add(candidate to outcome.recommendation)
                is MatchEvaluationOutcome.FilteredOut -> filtered.add(outcome)
            }
        }
        return recommended.sortedByDescending { it.second.internalPriorityScore } to filtered
    }

    fun rankAndFilterPeers(
        user: UserRelationshipProfile,
        peers: List<PublishedProfile>
    ): Pair<List<Pair<PublishedProfile, MatchRecommendation>>, List<MatchEvaluationOutcome.FilteredOut>> {
        val recommended = mutableListOf<Pair<PublishedProfile, MatchRecommendation>>()
        val filtered = mutableListOf<MatchEvaluationOutcome.FilteredOut>()
        peers.forEach { peer ->
            when (val outcome = evaluatePublishedPeerOutcome(user, peer)) {
                is MatchEvaluationOutcome.Recommended -> recommended.add(peer to outcome.recommendation)
                is MatchEvaluationOutcome.FilteredOut -> filtered.add(outcome)
            }
        }
        return recommended.sortedByDescending { it.second.internalPriorityScore } to filtered
    }

    // Backward-compatible adapter used in legacy callers if needed
    fun evaluate(
        user: UserRelationshipProfile,
        candidate: SampleMatchProfile
    ): CompatibilityBreakdown {
        val rec = when (val outcome = evaluateSampleOutcome(user, candidate)) {
            is MatchEvaluationOutcome.Recommended -> outcome.recommendation
            is MatchEvaluationOutcome.FilteredOut -> return CompatibilityBreakdown(
                sharedValues = emptyList(),
                sharedInterests = emptyList(),
                whySuggested = outcome.reason,
                complementaryDifferences = emptyList(),
                conversationStarters = emptyList(),
                suggestedDateIdea = SampleCommunityData.sampleVenues.first().suggestedActivity
            )
        }
        return CompatibilityBreakdown(
            sharedValues = rec.sharedValues,
            sharedInterests = rec.sharedActivities,
            whySuggested = rec.recommendationReasons.joinToString(" "),
            complementaryDifferences = rec.potentialDifferences.map { it.explanation },
            conversationStarters = rec.topicsWorthDiscussing,
            suggestedDateIdea = rec.suggestedFirstDateIdeas.firstOrNull()
                ?: SampleCommunityData.sampleVenues.first().suggestedActivity
        )
    }

    fun evaluatePublishedPeer(
        user: UserRelationshipProfile,
        peer: PublishedProfile
    ): CompatibilityBreakdown {
        val rec = when (val outcome = evaluatePublishedPeerOutcome(user, peer)) {
            is MatchEvaluationOutcome.Recommended -> outcome.recommendation
            is MatchEvaluationOutcome.FilteredOut -> return CompatibilityBreakdown(
                sharedValues = emptyList(),
                sharedInterests = emptyList(),
                whySuggested = outcome.reason,
                complementaryDifferences = emptyList(),
                conversationStarters = emptyList(),
                suggestedDateIdea = SampleCommunityData.sampleVenues.first().suggestedActivity
            )
        }
        return CompatibilityBreakdown(
            sharedValues = rec.sharedValues,
            sharedInterests = rec.sharedActivities,
            whySuggested = rec.recommendationReasons.joinToString(" "),
            complementaryDifferences = rec.potentialDifferences.map { it.explanation },
            conversationStarters = rec.topicsWorthDiscussing,
            suggestedDateIdea = rec.suggestedFirstDateIdeas.firstOrNull()
                ?: SampleCommunityData.sampleVenues.first().suggestedActivity
        )
    }

    // -----------------------------------------------------------------------
    // Modular 8-Dimension Evaluator
    // -----------------------------------------------------------------------
    private fun evaluateCandidate(
        user: UserRelationshipProfile,
        candidate: CandidateInput
    ): MatchEvaluationOutcome {
        val prefs = user.matchingPreferences
        val userIntention = RelationshipIntention.fromRaw(user.intention)
        val userStructure = RelationshipStructure.fromRaw(user.relationshipStructure)

        // Dimension 1A: Relationship Intention (strict mutual compatibility)
        if (!areIntentionsMutuallyCompatible(userIntention, candidate.intention, prefs.intentionStrictness)) {
            val reason = if (userIntention == candidate.intention || prefs.intentionStrictness == PreferenceStrictness.MANDATORY) {
                "${candidate.name} is looking for \"${candidate.intention.label}\" (your Intentions setting is Mandatory for \"${userIntention.label}\")."
            } else {
                "Conflicting relationship intentions: you selected \"${userIntention.label}\" while ${candidate.name} selected \"${candidate.intention.label}\"."
            }
            return MatchEvaluationOutcome.FilteredOut(candidate.id, candidate.name, reason)
        }

        // Dimension 1B: Relationship Structure (strict separation & mutual alignment)
        if (!areStructuresMutuallyCompatible(userStructure, candidate.structure, prefs.intentionStrictness)) {
            val candLabel = candidate.structure?.label ?: "Another structure"
            val userLabel = userStructure?.label ?: "Not specified"
            return MatchEvaluationOutcome.FilteredOut(
                candidate.id,
                candidate.name,
                "Incompatible relationship structure: you prefer \"$userLabel\" while ${candidate.name} disclosed \"$candLabel\"."
            )
        }

        // Dimension 8: Boundaries & Explicit Dealbreakers
        if (!candidate.isPublishedPublicOnly && prefs.boundariesStrictness == PreferenceStrictness.MANDATORY) {
            val unmetDealbreaker = findUnmetDealbreaker(prefs, candidate)
            if (unmetDealbreaker != null) {
                return MatchEvaluationOutcome.FilteredOut(
                    candidate.id,
                    candidate.name,
                    "Excluded by your boundary requirement: \"$unmetDealbreaker\"."
                )
            }
        }

        // Dimension 2: Ranked Personal Values (Weighted by user's #1..#5 priority)
        val userValues = user.values.ifEmpty { listOf("Honesty", "Curiosity", "Kindness") }
        val (sharedValues, rankedValueHighlights, valuesScore) = evaluateValues(userValues, candidate.values)
        if (prefs.valuesStrictness == PreferenceStrictness.MANDATORY && sharedValues.isEmpty()) {
            return MatchEvaluationOutcome.FilteredOut(
                candidate.id,
                candidate.name,
                "No overlap with your ranked personal values (Values set to Mandatory)."
            )
        }

        // Dimensions 3 & 6: Lifestyle Preferences & Shared Interests / Activities
        val userActivities = (user.lifestylePreferences + user.hobbies + user.preferredMeetingWays)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .ifEmpty { listOf("Coffee & long walks", "Outdoors & parks") }
        val candidateActivities = (candidate.interests + candidate.preferredActivities).distinct()
        val sharedActivities = findSharedActivities(userActivities, candidateActivities)
        if (prefs.lifestyleStrictness == PreferenceStrictness.MANDATORY && sharedActivities.isEmpty()) {
            return MatchEvaluationOutcome.FilteredOut(
                candidate.id,
                candidate.name,
                "No shared activities or lifestyle rhythms yet (Lifestyle set to Mandatory)."
            )
        }

        // Dimensions 4 & 5: Communication Preferences & Emotional Needs
        val commResult = evaluateCommunicationAndNeeds(user, candidate)
        if (prefs.communicationStrictness == PreferenceStrictness.MANDATORY && commResult.hasMajorMismatch) {
            return MatchEvaluationOutcome.FilteredOut(
                candidate.id,
                candidate.name,
                "Communication cadence differs significantly (Communication set to Mandatory)."
            )
        }

        // Dimensions 7 & 8: Future Expectations & Boundary Notes
        val futureAndBoundaryNotes = evaluateFutureAndBoundaries(user, candidate)

        // Constructive Potential Differences + Topics Worth Discussing
        val potentialDifferences = buildList {
            addAll(commResult.differences)
            buildStructureDifference(userStructure, candidate)?.let { add(it) }
            buildLifestyleAndPaceDifference(user, candidate)?.let { add(it) }
        }

        val topicsWorthDiscussing = buildTopicsWorthDiscussing(
            candidate = candidate,
            sharedValues = sharedValues,
            sharedActivities = sharedActivities,
            differences = potentialDifferences
        )

        val suggestedFirstDates = buildFirstDateIdeas(user, candidate, sharedActivities)

        val recommendationReasons = buildRecommendationReasons(
            userIntention = userIntention,
            userStructure = userStructure,
            candidate = candidate,
            sharedValues = sharedValues,
            rankedValueHighlights = rankedValueHighlights,
            sharedActivities = sharedActivities,
            similarCommunication = commResult.similarities
        )

        val feedbackAdjustment = computeFeedbackAdjustment(candidate.id, user.matchFeedback)
        val internalScore = computeInternalPriorityOrder(
            exactIntentionMatch = userIntention == candidate.intention,
            valuesScore = valuesScore,
            sharedActivitiesCount = sharedActivities.size,
            commOverlapCount = commResult.similarities.size,
            feedbackAdjustment = feedbackAdjustment
        )

        val disclosedStructureLabel = candidate.structure?.label
            ?: "Structure kept private until connecting"

        return MatchEvaluationOutcome.Recommended(
            MatchRecommendation(
                candidateId = candidate.id,
                candidateName = candidate.name,
                intentionLabel = candidate.intention.label,
                structureLabel = disclosedStructureLabel,
                sharedValues = sharedValues,
                rankedValueHighlights = rankedValueHighlights,
                sharedActivities = sharedActivities,
                similarCommunication = commResult.similarities,
                futureAndBoundaryNotes = futureAndBoundaryNotes,
                potentialDifferences = potentialDifferences,
                topicsWorthDiscussing = topicsWorthDiscussing,
                suggestedFirstDateIdeas = suggestedFirstDates,
                recommendationReasons = recommendationReasons,
                internalPriorityScore = internalScore
            )
        )
    }

    private fun findUnmetDealbreaker(
        prefs: MatchingPreferences,
        candidate: CandidateInput
    ): String? {
        for (dealbreaker in prefs.dealbreakers) {
            val matchesBoundary = candidate.boundaries.any { b ->
                b.equals(dealbreaker, ignoreCase = true) ||
                    b.contains(dealbreaker.substringBefore(" "), ignoreCase = true)
            } || candidate.preferredActivities.any { a ->
                dealbreaker.contains("Buddy", ignoreCase = true) && a.contains("Buddy", ignoreCase = true)
            }
            if (!matchesBoundary) {
                return dealbreaker
            }
        }
        return null
    }

    private data class ValuesEvaluation(
        val sharedValues: List<String>,
        val highlights: List<String>,
        val priorityWeight: Int
    )

    private fun evaluateValues(
        userRankedValues: List<String>,
        candidateValues: List<String>
    ): ValuesEvaluation {
        val shared = mutableListOf<String>()
        val highlights = mutableListOf<String>()
        var totalWeight = 0

        userRankedValues.take(5).forEachIndexed { userIndex, uv ->
            val candIndex = candidateValues.indexOfFirst { cv ->
                cv.equals(uv, ignoreCase = true) ||
                    cv.contains(uv, ignoreCase = true) ||
                    uv.contains(cv, ignoreCase = true)
            }
            if (candIndex >= 0) {
                shared.add(uv)
                val userRankWeight = (5 - userIndex).coerceAtLeast(1)
                val candRankWeight = (5 - candIndex).coerceAtLeast(1)
                totalWeight += userRankWeight + candRankWeight
                val label = when {
                    userIndex == 0 -> "$uv (#1 top priority for you)"
                    userIndex <= 2 && candIndex <= 2 -> "$uv (high priority for both)"
                    else -> "$uv (shared core value)"
                }
                highlights.add(label)
            }
        }
        return ValuesEvaluation(shared, highlights, totalWeight)
    }

    private fun findSharedActivities(
        userActivities: List<String>,
        candidateActivities: List<String>
    ): List<String> {
        val keywordGroups = listOf(
            listOf("coffee", "tea", "cafe"),
            listOf("walk", "park", "outdoor", "hiking", "botanical", "trail"),
            listOf("book", "journal", "reading"),
            listOf("cook", "baking", "kitchen"),
            listOf("art", "museum", "sketch", "photo"),
            listOf("music", "acoustic", "concert"),
            listOf("club", "volunteer", "community", "workshop"),
            listOf("board game", "trivia"),
            listOf("fitness", "yoga", "run")
        )
        return candidateActivities.filter { cand ->
            val candLower = cand.lowercase()
            userActivities.any { userAct ->
                val userLower = userAct.lowercase()
                candLower.contains(userLower) ||
                    userLower.contains(candLower) ||
                    keywordGroups.any { group ->
                        group.any { kw -> candLower.contains(kw) } &&
                            group.any { kw -> userLower.contains(kw) }
                    }
            }
        }.distinct()
    }

    private data class CommNeedsEvaluation(
        val similarities: List<String>,
        val differences: List<PotentialDifferenceItem>,
        val hasMajorMismatch: Boolean
    )

    private fun evaluateCommunicationAndNeeds(
        user: UserRelationshipProfile,
        candidate: CandidateInput
    ): CommNeedsEvaluation {
        val similarities = mutableListOf<String>()
        val differences = mutableListOf<PotentialDifferenceItem>()
        var majorMismatch = false

        val candStyle = candidate.communicationStyle
        if (candStyle != null) {
            if (candStyle.equals(user.communicationStyle, ignoreCase = true)) {
                similarities.add("Communication style: Both prefer \"$candStyle\".")
            } else {
                differences.add(
                    PotentialDifferenceItem(
                        dimension = "Communication Style",
                        explanation = "You lean toward \"${user.communicationStyle}\", while ${candidate.name} prefers \"$candStyle\". Different styles can complement each other well when named openly.",
                        discussionQuestion = "\"What helps a conversation feel warm and natural to you—spontaneous sharing or structured reflection?\""
                    )
                )
            }
        } else if (candidate.isPublishedPublicOnly) {
            similarities.add("${candidate.name} keeps communication nuances private until connecting personally.")
        }

        val candFreq = candidate.communicationFrequency
        if (candFreq != null) {
            if (candFreq.equals(user.communicationFrequency, ignoreCase = true)) {
                similarities.add("Communication frequency: Both prefer \"$candFreq\".")
            } else {
                val userHighFreq = user.communicationFrequency.contains("daily", ignoreCase = true)
                val candLowFreq = candFreq.contains("every-other", ignoreCase = true) ||
                    candFreq.contains("logistics", ignoreCase = true)
                if (userHighFreq && candLowFreq) {
                    majorMismatch = true
                }
                differences.add(
                    PotentialDifferenceItem(
                        dimension = "Communication Frequency",
                        explanation = "One potential difference is communication frequency: you prefer \"${user.communicationFrequency}\", while ${candidate.name} prefers \"$candFreq\".",
                        discussionQuestion = "\"How do you balance regular communication and personal time?\""
                    )
                )
            }
        }

        val sharedNeeds = user.emotionalNeeds.filter { need ->
            candidate.emotionalNeeds.any { cn -> cn.equals(need, ignoreCase = true) }
        }
        if (sharedNeeds.isNotEmpty()) {
            similarities.add("Shared emotional needs: ${sharedNeeds.joinToString(", ")}.")
        }

        val candSpace = candidate.personalSpaceNeed
        if (candSpace != null && candSpace.equals(user.personalSpaceNeed, ignoreCase = true)) {
            similarities.add("Personal space rhythm: Both prefer \"$candSpace\".")
        }

        if (similarities.isEmpty() && !candidate.isPublishedPublicOnly) {
            similarities.add("Openness to clear check-ins around expectations.")
        }

        return CommNeedsEvaluation(
            similarities = similarities,
            differences = differences,
            hasMajorMismatch = majorMismatch
        )
    }

    private fun buildLifestyleAndPaceDifference(
        user: UserRelationshipProfile,
        candidate: CandidateInput
    ): PotentialDifferenceItem? {
        if (candidate.relationshipPace != null &&
            !candidate.relationshipPace.equals(user.relationshipPace, ignoreCase = true)
        ) {
            return PotentialDifferenceItem(
                dimension = "Relationship Pacing",
                explanation = "You prefer \"${user.relationshipPace}\", while ${candidate.name} leans toward \"${candidate.relationshipPace}\". Clarifying milestones keeps both people comfortable.",
                discussionQuestion = "\"What does taking things at a comfortable, healthy pace look like to you over the first month?\""
            )
        }
        if (candidate.personalSpaceNeed != null &&
            !candidate.personalSpaceNeed.equals(user.personalSpaceNeed, ignoreCase = true)
        ) {
            return PotentialDifferenceItem(
                dimension = "Solo Recharge & Space",
                explanation = "You prefer \"${user.personalSpaceNeed}\", while ${candidate.name} leans toward \"${candidate.personalSpaceNeed}\".",
                discussionQuestion = "\"How do you like to recharge after busy study or work weeks?\""
            )
        }
        return null
    }

    private fun evaluateFutureAndBoundaries(
        user: UserRelationshipProfile,
        candidate: CandidateInput
    ): List<String> = buildList {
        candidate.futureFocus?.let { focus ->
            if (focus.equals(user.studyCareerPriority, ignoreCase = true)) {
                add("Aligned life stage focus: \"$focus\".")
            } else {
                add("Life-stage rhythm: You focus on \"${user.studyCareerPriority}\", while ${candidate.name} notes \"$focus\".")
            }
        }
        val sharedBoundaries = user.boundaries.filter { ub ->
            candidate.boundaries.any { cb -> cb.equals(ub, ignoreCase = true) }
        }
        if (sharedBoundaries.isNotEmpty()) {
            add("Shared boundaries: ${sharedBoundaries.joinToString(", ")}.")
        } else {
            add(candidate.boundaryHighlight)
        }
    }

    private fun buildTopicsWorthDiscussing(
        candidate: CandidateInput,
        sharedValues: List<String>,
        sharedActivities: List<String>,
        differences: List<PotentialDifferenceItem>
    ): List<String> = buildList {
        differences.forEach { add(it.discussionQuestion) }
        if (sharedValues.isNotEmpty()) {
            add("\"I noticed we both value ${sharedValues.first()} — how does that show up in your everyday life?\"")
        }
        if (sharedActivities.isNotEmpty()) {
            add("\"What is your favorite spot nearby for ${sharedActivities.first().lowercase()}?\"")
        } else {
            add("\"${candidate.name}, what does an ideal, unhurried weekend look like for you lately?\"")
        }
    }.distinct().take(4)

    private fun buildFirstDateIdeas(
        user: UserRelationshipProfile,
        candidate: CandidateInput,
        sharedActivities: List<String>
    ): List<String> = buildList {
        val buddyPreferred = user.preferredMeetingWays.any { it.contains("Buddy", ignoreCase = true) } ||
            candidate.boundaries.any { it.contains("Buddy", ignoreCase = true) }

        val combined = (sharedActivities + candidate.interests + candidate.preferredActivities).joinToString(" ").lowercase()
        if (combined.contains("park") || combined.contains("botanical") || combined.contains("walk") || combined.contains("hiking")) {
            add("Daytime botanical walk & iced tea at Cedar Conservatory")
        }
        if (combined.contains("coffee") || combined.contains("book") || combined.contains("tea")) {
            add("Quiet pour-over tea & book chat at Elmwood Roastery")
        }
        if (combined.contains("cook") || combined.contains("workshop") || combined.contains("game")) {
            add("Small-group cooking or board game hour at Slow Table Community Kitchen")
        }
        if (combined.contains("art") || combined.contains("museum") || combined.contains("music")) {
            add("Daytime student gallery browse at Campus Art Annex")
        }
        if (isEmpty()) {
            add("Unhurried daytime coffee or park walk in a public neighborhood spot")
        }
        if (buddyPreferred) {
            add("Optional Buddy Mode: bring a friend to a relaxed local community social first")
        }
    }.distinct().take(3)

    private fun buildStructureDifference(
        userStructure: RelationshipStructure?,
        candidate: CandidateInput
    ): PotentialDifferenceItem? {
        val candStructure = candidate.structure ?: return null
        if (userStructure == null) {
            return PotentialDifferenceItem(
                dimension = "Relationship Structure",
                explanation = "${candidate.name} shared a preference for \"${candStructure.label}\". Clarifying your own preferred structure helps set honest expectations.",
                discussionQuestion = "\"What does a healthy ${candStructure.label.lowercase()} agreement look like to you?\""
            )
        }
        if (userStructure != candStructure) {
            return PotentialDifferenceItem(
                dimension = "Relationship Structure",
                explanation = "You selected \"${userStructure.label}\" while ${candidate.name} noted \"${candStructure.label}\". Talking openly early prevents mismatched assumptions.",
                discussionQuestion = "\"How do you think about exclusivity, boundaries, and relationship structure?\""
            )
        }
        return null
    }

    private fun buildRecommendationReasons(
        userIntention: RelationshipIntention,
        userStructure: RelationshipStructure?,
        candidate: CandidateInput,
        sharedValues: List<String>,
        rankedValueHighlights: List<String>,
        sharedActivities: List<String>,
        similarCommunication: List<String>
    ): List<String> = buildList {
        if (userIntention == candidate.intention) {
            add("Mutual intention match: both of you are seeking ${candidate.intention.label}.")
        } else {
            add("Compatible intentions: your ${userIntention.label} aligns openly with ${candidate.name}'s ${candidate.intention.label}.")
        }
        if (candidate.structure != null) {
            if (userStructure == candidate.structure) {
                add("Aligned relationship structure: both prefer ${candidate.structure.label}.")
            } else {
                add("Disclosed relationship structure: ${candidate.name} noted ${candidate.structure.label}.")
            }
        }
        if (rankedValueHighlights.isNotEmpty()) {
            add("You both prioritize ${sharedValues.take(2).joinToString(" & ")} (${rankedValueHighlights.first()}).")
        } else if (!candidate.isPublishedPublicOnly) {
            add("Complementary personal values that invite curious dialogue.")
        }
        if (sharedActivities.isNotEmpty()) {
            add("You enjoy overlapping activities: ${sharedActivities.take(2).joinToString(", ")}.")
        }
        if (similarCommunication.isNotEmpty() && !candidate.isPublishedPublicOnly) {
            add(similarCommunication.first())
        }
    }

    private fun computeFeedbackAdjustment(
        candidateId: String,
        feedback: List<MatchFeedbackEntry>
    ): Int {
        val latest = feedback.lastOrNull { it.candidateId == candidateId } ?: return 0
        return if (latest.helpful) 4 else -25
    }

    private fun computeInternalPriorityOrder(
        exactIntentionMatch: Boolean,
        valuesScore: Int,
        sharedActivitiesCount: Int,
        commOverlapCount: Int,
        feedbackAdjustment: Int
    ): Int {
        var score = 0
        if (exactIntentionMatch) score += 8
        score += valuesScore
        score += (sharedActivitiesCount * 2).coerceAtMost(8)
        score += (commOverlapCount * 2).coerceAtMost(6)
        score += feedbackAdjustment
        return score
    }

    fun buildSelfInsights(profile: UserRelationshipProfile): List<PersonalityInsightItem> {
        val candidates = listOf(
            PersonalityInsightItem(
                id = "insight_openness",
                categoryLabel = "Curiosity & Openness (Possibility)",
                suggestedText = if (profile.bigFiveOpenness >= 4) {
                    "You tend to feel energized by novel ideas, creative spaces, and open-ended conversations — activity-based dates may feel more natural than formal interviews."
                } else {
                    "You may feel most at ease in familiar, grounded settings where conversation can unfold predictably."
                }
            ),
            PersonalityInsightItem(
                id = "insight_social",
                categoryLabel = "Social Energy Rhythm (Possibility)",
                suggestedText = if (profile.bigFiveExtraversion <= 2) {
                    "Quiet one-on-one walks or calm cafes with clear end-times might help you stay present without feeling socially drained."
                } else if (profile.bigFiveExtraversion >= 4) {
                    "Community workshops, campus galleries, or Buddy Mode meetups may give you lively energy while getting to know someone."
                } else {
                    "A balanced mix of low-key cafes and occasional community events likely supports your comfort best."
                }
            ),
            PersonalityInsightItem(
                id = "insight_communication",
                categoryLabel = "Communication & Steadiness (Possibility)",
                suggestedText = "Your preference for \"${profile.communicationStyle}\" alongside emotional steadiness (${profile.bigFiveStability}/5) suggests naming pacing and boundaries early helps you feel safe."
            )
        )
        return candidates.filterNot { profile.dismissedInsightIds.contains(it.id) }
    }
}
