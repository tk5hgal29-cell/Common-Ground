package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CompatibilityEngine
import com.example.data.SampleCommunityData
import com.example.model.BudgetTier
import com.example.model.MatchingPreferences
import com.example.model.PublishedProfile
import com.example.model.RelationshipIntention
import com.example.model.RelationshipMode
import com.example.model.SafetyTargetType
import com.example.model.UserRelationshipProfile
import com.example.ui.components.DAILY_DECK_LIMIT
import com.example.ui.components.DailyDeckCandidate
import com.example.ui.components.DailyStoryHighlightsStrip
import com.example.ui.components.ExplainableMatchCard
import com.example.ui.components.IntentionalSwipeDeckSection
import com.example.ui.components.MatchingPreferencesCard
import com.example.ui.components.SafetyReportDialog
import com.example.ui.components.SampleDataBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.WarmSectionCard
import com.example.viewmodel.DateDraftPrefill
import com.example.viewmodel.DiscoveryMatchesUiState

private enum class DiscoverViewMode { DECK, LIST }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    userProfile: UserRelationshipProfile,
    publishedPeers: List<PublishedProfile>,
    precomputedMatches: DiscoveryMatchesUiState? = null,
    onExpressInterest: (candidateId: String, candidateName: String) -> Unit,
    onUpdateMatchingPreferences: (MatchingPreferences) -> Unit,
    onRecordMatchFeedback: (candidateId: String, candidateName: String, helpful: Boolean, reason: String) -> Unit,
    onBlockUser: (targetUid: String, targetLabel: String, reason: String) -> Unit,
    onSubmitSafetyReport: (targetType: SafetyTargetType, targetId: String, targetLabel: String, reason: String, details: String) -> Unit,
    onResumeDiscovery: () -> Unit,
    onPlanDateWithMatch: (DateDraftPrefill) -> Unit,
    onOpenRelationshipTab: () -> Unit
) {
    val mode = RelationshipMode.fromRaw(userProfile.mode)
    var viewMode by remember { mutableStateOf(DiscoverViewMode.DECK) }
    var filterSameIntentionOnly by remember { mutableStateOf(false) }
    var showFilteredDetails by remember { mutableStateOf(false) }
    var peerToBlock by remember { mutableStateOf<Pair<String, String>?>(null) }
    var peerToReport by remember { mutableStateOf<Pair<String, String>?>(null) }
    var inspectedCandidate by remember { mutableStateOf<DailyDeckCandidate?>(null) }
    var reviewedDeckIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var undoHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    var lastMatchedCandidate by remember { mutableStateOf<DailyDeckCandidate?>(null) }

    val userIntention = RelationshipIntention.fromRaw(userProfile.intention)

    val fallbackMatches = remember(userProfile, publishedPeers, precomputedMatches) {
        if (precomputedMatches != null) {
            precomputedMatches
        } else {
            val (rankedPeersLocal, filteredPeersLocal) = CompatibilityEngine.rankAndFilterPeers(userProfile, publishedPeers)
            val (rankedSamplesLocal, filteredSamplesLocal) = CompatibilityEngine.rankAndFilterSamples(
                userProfile,
                SampleCommunityData.sampleMatches
            )
            DiscoveryMatchesUiState(
                rankedPeers = rankedPeersLocal,
                rankedSamples = rankedSamplesLocal,
                allFilteredOut = filteredPeersLocal + filteredSamplesLocal
            )
        }
    }
    val rankedPeers = fallbackMatches.rankedPeers
    val rankedSamples = fallbackMatches.rankedSamples
    val allFilteredOut = fallbackMatches.allFilteredOut

    val visibleLivePeers = remember(rankedPeers, filterSameIntentionOnly, userIntention) {
        if (filterSameIntentionOnly) {
            rankedPeers.filter { (_, rec) -> rec.intentionLabel == userIntention.label }
        } else {
            rankedPeers
        }
    }

    val visibleDemoMatches = remember(rankedSamples, filterSameIntentionOnly, userIntention) {
        if (filterSameIntentionOnly) {
            rankedSamples.filter { (candidate, _) -> candidate.intention == userIntention }
        } else {
            rankedSamples
        }
    }

    // Capped daily deck (max DAILY_DECK_LIMIT = 5 introductions per day)
    val dailyDeckCandidates = remember(visibleLivePeers, visibleDemoMatches) {
        val liveCards = visibleLivePeers.mapIndexed { idx, (peer, rec) ->
            DailyDeckCandidate(
                recommendation = rec,
                age = null,
                contextLabel = "Published Sunway Profile",
                bioSnippet = peer.publicBio.ifBlank { "Biography kept private until connecting." },
                avatarInitials = peer.publicDisplayName.firstOrNull()?.uppercase() ?: "M",
                avatarToneIndex = idx % 4,
                isLiveMember = true,
                buddyModeFriendly = true
            )
        }
        val demoCards = visibleDemoMatches.map { (candidate, rec) ->
            DailyDeckCandidate(
                recommendation = rec,
                age = candidate.age,
                contextLabel = candidate.contextLabel,
                bioSnippet = candidate.bioSnippet,
                avatarInitials = candidate.avatarInitials,
                avatarToneIndex = candidate.avatarToneIndex,
                isLiveMember = false,
                buddyModeFriendly = candidate.boundaryHighlight.contains("Buddy", ignoreCase = true) ||
                    candidate.boundaries.any { it.contains("Buddy", ignoreCase = true) }
            )
        }
        (liveCards + demoCards).take(DAILY_DECK_LIMIT)
    }

    val remainingDeckIndices = remember(dailyDeckCandidates, reviewedDeckIds) {
        val reviewedSet = reviewedDeckIds.toSet()
        dailyDeckCandidates.indices.filterNot { reviewedSet.contains(dailyDeckCandidates[it].recommendation.candidateId) }
    }

    val activeDeckCandidateId = remainingDeckIndices.firstOrNull()?.let {
        dailyDeckCandidates.getOrNull(it)?.recommendation?.candidateId
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "DISCOVER • DAILY 5-CARD DECK",
                title = "People Who Share Your Ground",
                subtitle = "Curated across 8 dimensions — showing why you align and what to talk about, never a compatibility percentage.",
                icon = Icons.Outlined.Explore
            )
        }

        // Instagram-style Story Highlights Strip
        if (dailyDeckCandidates.isNotEmpty()) {
            item {
                DailyStoryHighlightsStrip(
                    userInitial = userProfile.displayName.firstOrNull()?.uppercase() ?: "Y",
                    userIntentionLabel = userIntention.label,
                    deckCandidates = dailyDeckCandidates,
                    selectedCandidateId = activeDeckCandidateId,
                    expressedInterestIds = userProfile.expressedInterestIds,
                    onSelectCandidate = { tappedIndex ->
                        val tapped = dailyDeckCandidates.getOrNull(tappedIndex)
                        if (tapped != null) {
                            val cid = tapped.recommendation.candidateId
                            // Bring tapped story to front of deck if in deck, or inspect directly
                            reviewedDeckIds = reviewedDeckIds.filterNot { it == cid }
                            if (viewMode != DiscoverViewMode.DECK) {
                                viewMode = DiscoverViewMode.DECK
                            }
                            if (remainingDeckIndices.firstOrNull() != tappedIndex) {
                                // Move earlier unreviewed items temporarily after? Simply inspect cleanly if not first
                                inspectedCandidate = tapped
                            }
                        }
                    }
                )
            }
        }

        if (userProfile.accountPaused) {
            item {
                WarmSectionCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(
                        text = "Discovery is paused",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "You paused discovery in Settings. Your published profile is hidden from peers until you resume.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Button(
                        onClick = onResumeDiscovery,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Resume Discovery")
                    }
                }
            }
        }

        if (mode != RelationshipMode.DATING) {
            item {
                WarmSectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = if (mode == RelationshipMode.GRADUATED) {
                            "You have graduated from Discovery"
                        } else {
                            "Couple Mode is active"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Discovery stays calm while you focus on your relationship. Adjust anytime in Relationship Space.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    OutlinedButton(
                        onClick = onOpenRelationshipTab,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Open Relationship Space")
                    }
                }
            }
        }

        // View Mode + Intention Filter Strip
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = viewMode == DiscoverViewMode.DECK,
                    onClick = { viewMode = DiscoverViewMode.DECK },
                    leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Daily Deck (${dailyDeckCandidates.size})") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("view_mode_deck")
                )
                FilterChip(
                    selected = viewMode == DiscoverViewMode.LIST,
                    onClick = { viewMode = DiscoverViewMode.LIST },
                    leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Full List (${rankedPeers.size + rankedSamples.size})") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("view_mode_list")
                )
                FilterChip(
                    selected = !filterSameIntentionOnly,
                    onClick = { filterSameIntentionOnly = false },
                    label = { Text("Compatible Set (${rankedPeers.size + rankedSamples.size})") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("filter_all_intentions")
                )
                FilterChip(
                    selected = filterSameIntentionOnly,
                    onClick = { filterSameIntentionOnly = true },
                    label = { Text("Exact Intention Match") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("filter_same_intention")
                )
            }
        }

        item {
            MatchingPreferencesCard(
                preferences = userProfile.matchingPreferences,
                onUpdatePreferences = onUpdateMatchingPreferences
            )
        }

        if (viewMode == DiscoverViewMode.DECK) {
            item {
                IntentionalSwipeDeckSection(
                    deckCandidates = dailyDeckCandidates,
                    remainingIndices = remainingDeckIndices,
                    expressedInterestIds = userProfile.expressedInterestIds,
                    lastMatchedCandidate = lastMatchedCandidate,
                    canUndo = undoHistory.isNotEmpty(),
                    onLikeCandidate = { liked ->
                        val cid = liked.recommendation.candidateId
                        if (!userProfile.expressedInterestIds.contains(cid)) {
                            onExpressInterest(cid, liked.recommendation.candidateName)
                        }
                        lastMatchedCandidate = liked
                        reviewedDeckIds = (reviewedDeckIds + cid).distinct()
                        undoHistory = undoHistory + cid
                    },
                    onPassCandidate = { passed ->
                        val cid = passed.recommendation.candidateId
                        reviewedDeckIds = (reviewedDeckIds + cid).distinct()
                        undoHistory = undoHistory + cid
                    },
                    onUndoPass = {
                        val lastId = undoHistory.lastOrNull()
                        if (lastId != null) {
                            undoHistory = undoHistory.dropLast(1)
                            reviewedDeckIds = reviewedDeckIds.filterNot { it == lastId }
                        }
                    },
                    onRestartDeck = {
                        reviewedDeckIds = emptyList()
                        undoHistory = emptyList()
                        lastMatchedCandidate = null
                    },
                    onSwitchToList = { viewMode = DiscoverViewMode.LIST },
                    onInspectDetails = { candidate -> inspectedCandidate = candidate },
                    onPlanDate = { candidate, suggestedActivity ->
                        onPlanDateWithMatch(
                            DateDraftPrefill(
                                partnerName = candidate.recommendation.candidateName,
                                partnerUid = if (candidate.isLiveMember) candidate.recommendation.candidateId else null,
                                activityTitle = suggestedActivity,
                                venueName = SampleCommunityData.sampleVenues.first().name,
                                venueCategory = "Cafe",
                                budgetTier = BudgetTier.LOW,
                                buddyModeFriendly = candidate.buddyModeFriendly
                            )
                        )
                    },
                    onDismissMatchBanner = { lastMatchedCandidate = null }
                )
            }
        } else {
            if (visibleLivePeers.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Live Community Profiles (${visibleLivePeers.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }

                items(visibleLivePeers, key = { "live_${it.first.userId}" }) { (peer, rec) ->
                    val interestExpressed = userProfile.expressedInterestIds.contains(peer.userId)
                    val existingFeedback = userProfile.matchFeedback.lastOrNull { it.candidateId == peer.userId }
                    ExplainableMatchCard(
                        recommendation = rec,
                        age = null,
                        contextLabel = "Published Public Profile",
                        bioSnippet = peer.publicBio.ifBlank { "Biography kept private until connecting." },
                        avatarInitials = peer.publicDisplayName.firstOrNull()?.uppercase() ?: "M",
                        avatarToneIndex = 1,
                        isLiveMember = true,
                        interestExpressed = interestExpressed,
                        existingFeedback = existingFeedback,
                        onExpressInterest = { onExpressInterest(peer.userId, peer.publicDisplayName) },
                        onPlanDate = { suggestedActivity ->
                            onPlanDateWithMatch(
                                DateDraftPrefill(
                                    partnerName = peer.publicDisplayName,
                                    partnerUid = peer.userId,
                                    activityTitle = suggestedActivity,
                                    venueName = SampleCommunityData.sampleVenues.first().name,
                                    venueCategory = "Cafe",
                                    budgetTier = BudgetTier.LOW,
                                    buddyModeFriendly = true
                                )
                            )
                        },
                        onSubmitFeedback = { helpful, reason ->
                            onRecordMatchFeedback(peer.userId, peer.publicDisplayName, helpful, reason)
                        },
                        onBlockMember = {
                            peerToBlock = peer.userId to peer.publicDisplayName
                        },
                        onReportMember = {
                            peerToReport = peer.userId to peer.publicDisplayName
                        }
                    )
                }
            }

            item {
                SampleDataBanner(
                    title = "Demo Profiles (Illustrative Sample Data)",
                    subtitle = "These sample profiles preview explainable 8-dimension matching alongside live published members — they are not real people."
                )
            }

            if (visibleDemoMatches.isEmpty()) {
                item {
                    WarmSectionCard {
                        Text(
                            text = "No sample profiles fit your current mandatory boundaries and \"${userIntention.label}\" intention.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Adjust Mandatory vs. Flexible controls above or explore local spaces in the Explore tab.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(visibleDemoMatches, key = { it.first.id }) { (candidate, rec) ->
                    val interestExpressed = userProfile.expressedInterestIds.contains(candidate.id)
                    val existingFeedback = userProfile.matchFeedback.lastOrNull { it.candidateId == candidate.id }
                    ExplainableMatchCard(
                        recommendation = rec,
                        age = candidate.age,
                        contextLabel = candidate.contextLabel,
                        bioSnippet = candidate.bioSnippet,
                        avatarInitials = candidate.avatarInitials,
                        avatarToneIndex = candidate.avatarToneIndex,
                        isLiveMember = false,
                        interestExpressed = interestExpressed,
                        existingFeedback = existingFeedback,
                        onExpressInterest = { onExpressInterest(candidate.id, candidate.name) },
                        onPlanDate = { suggestedActivity ->
                            onPlanDateWithMatch(
                                DateDraftPrefill(
                                    partnerName = candidate.name,
                                    activityTitle = suggestedActivity,
                                    venueName = SampleCommunityData.sampleVenues.first().name,
                                    venueCategory = "Cafe",
                                    budgetTier = BudgetTier.LOW,
                                    buddyModeFriendly = candidate.boundaryHighlight.contains("Buddy", ignoreCase = true) ||
                                        candidate.boundaries.any { it.contains("Buddy", ignoreCase = true) }
                                )
                            )
                        },
                        onSubmitFeedback = { helpful, reason ->
                            onRecordMatchFeedback(candidate.id, candidate.name, helpful, reason)
                        }
                    )
                }
            }
        }

        if (allFilteredOut.isNotEmpty()) {
            item {
                WarmSectionCard(modifier = Modifier.testTag("filtered_out_summary_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FilterAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${allFilteredOut.size} profile(s) filtered out by intentions or boundaries",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        TextButton(
                            onClick = { showFilteredDetails = !showFilteredDetails },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_filtered_details")
                        ) {
                            Text(if (showFilteredDetails) "Hide" else "Why?")
                        }
                    }
                    AnimatedVisibility(visible = showFilteredDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            allFilteredOut.forEach { filtered ->
                                Text(
                                    text = "• ${filtered.candidateName}: ${filtered.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Common Ground never computes compatibility percentages, never labels anyone a \"perfect partner\", caps the daily swipe deck at $DAILY_DECK_LIMIT people, and keeps private questionnaire data strictly in privateProfiles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // Full 8D Inspection Dialog when tapped from Daily Deck or Story Circle
    val inspecting = inspectedCandidate
    if (inspecting != null) {
        val rec = inspecting.recommendation
        val cid = rec.candidateId
        val interestExpressed = userProfile.expressedInterestIds.contains(cid)
        val existingFeedback = userProfile.matchFeedback.lastOrNull { it.candidateId == cid }

        Dialog(
            onDismissRequest = { inspectedCandidate = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "8-Dimension Breakdown",
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(
                            onClick = { inspectedCandidate = null },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close match details")
                        }
                    }
                    ExplainableMatchCard(
                        recommendation = rec,
                        age = inspecting.age,
                        contextLabel = inspecting.contextLabel,
                        bioSnippet = inspecting.bioSnippet,
                        avatarInitials = inspecting.avatarInitials,
                        avatarToneIndex = inspecting.avatarToneIndex,
                        isLiveMember = inspecting.isLiveMember,
                        interestExpressed = interestExpressed,
                        existingFeedback = existingFeedback,
                        onExpressInterest = { onExpressInterest(cid, rec.candidateName) },
                        onPlanDate = { suggestedActivity ->
                            inspectedCandidate = null
                            onPlanDateWithMatch(
                                DateDraftPrefill(
                                    partnerName = rec.candidateName,
                                    partnerUid = if (inspecting.isLiveMember) cid else null,
                                    activityTitle = suggestedActivity,
                                    venueName = SampleCommunityData.sampleVenues.first().name,
                                    venueCategory = "Cafe",
                                    budgetTier = BudgetTier.LOW,
                                    buddyModeFriendly = inspecting.buddyModeFriendly
                                )
                            )
                        },
                        onSubmitFeedback = { helpful, reason ->
                            onRecordMatchFeedback(cid, rec.candidateName, helpful, reason)
                        },
                        onBlockMember = if (inspecting.isLiveMember) {
                            {
                                inspectedCandidate = null
                                peerToBlock = cid to rec.candidateName
                            }
                        } else null,
                        onReportMember = if (inspecting.isLiveMember) {
                            {
                                inspectedCandidate = null
                                peerToReport = cid to rec.candidateName
                            }
                        } else null
                    )
                }
            }
        }
    }

    val blockTarget = peerToBlock
    if (blockTarget != null) {
        AlertDialog(
            onDismissRequest = { peerToBlock = null },
            title = { Text("Block ${blockTarget.second}?") },
            text = {
                Text("Blocking hides ${blockTarget.second}'s profile and events from you immediately. You can unblock anytime in Safety & Emergency settings.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        peerToBlock = null
                        onBlockUser(blockTarget.first, blockTarget.second, "Blocked from Discover")
                    },
                    modifier = Modifier.testTag("confirm_block_member_button")
                ) {
                    Text("Block Member")
                }
            },
            dismissButton = {
                TextButton(onClick = { peerToBlock = null }) { Text("Cancel") }
            }
        )
    }

    val reportTarget = peerToReport
    if (reportTarget != null) {
        SafetyReportDialog(
            targetType = SafetyTargetType.USER,
            targetId = reportTarget.first,
            targetLabel = reportTarget.second,
            isSaving = false,
            onSubmit = { reason, details ->
                peerToReport = null
                onSubmitSafetyReport(SafetyTargetType.USER, reportTarget.first, reportTarget.second, reason, details)
            },
            onDismiss = { peerToReport = null }
        )
    }
}
