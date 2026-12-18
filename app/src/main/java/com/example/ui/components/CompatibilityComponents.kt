package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SampleCommunityData
import com.example.model.MatchFeedbackEntry
import com.example.model.MatchRecommendation
import com.example.model.MatchingPreferences
import com.example.model.PreferenceStrictness

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchingPreferencesCard(
    preferences: MatchingPreferences,
    onUpdatePreferences: (MatchingPreferences) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var localPrefs by remember(preferences) { mutableStateOf(preferences) }

    val mandatoryCount = listOf(
        localPrefs.intentionStrictness,
        localPrefs.valuesStrictness,
        localPrefs.communicationStrictness,
        localPrefs.lifestyleStrictness,
        localPrefs.boundariesStrictness
    ).count { it == PreferenceStrictness.MANDATORY }

    WarmSectionCard(modifier = Modifier.testTag("matching_preferences_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Matching Controls & Boundaries",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$mandatoryCount mandatory dimensions • ${localPrefs.dealbreakers.size} dealbreakers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_matching_controls")
            ) {
                Text(if (expanded) "Done" else "Customize")
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                Text(
                    text = "Decide which areas must align closely (Mandatory) and which can stay open to conversation (Flexible). Conflicting intentions or structures are excluded, and all compatible matches & interests stay 100% free.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                DimensionStrictnessRow(
                    label = "Relationship Intention",
                    tagKey = "intention",
                    current = localPrefs.intentionStrictness,
                    onSelect = { next ->
                        val updated = localPrefs.copy(intentionStrictness = next)
                        localPrefs = updated
                        onUpdatePreferences(updated)
                    }
                )
                DimensionStrictnessRow(
                    label = "Ranked Personal Values",
                    tagKey = "values",
                    current = localPrefs.valuesStrictness,
                    onSelect = { next ->
                        val updated = localPrefs.copy(valuesStrictness = next)
                        localPrefs = updated
                        onUpdatePreferences(updated)
                    }
                )
                DimensionStrictnessRow(
                    label = "Communication Cadence",
                    tagKey = "communication",
                    current = localPrefs.communicationStrictness,
                    onSelect = { next ->
                        val updated = localPrefs.copy(communicationStrictness = next)
                        localPrefs = updated
                        onUpdatePreferences(updated)
                    }
                )
                DimensionStrictnessRow(
                    label = "Lifestyle & Activities",
                    tagKey = "lifestyle",
                    current = localPrefs.lifestyleStrictness,
                    onSelect = { next ->
                        val updated = localPrefs.copy(lifestyleStrictness = next)
                        localPrefs = updated
                        onUpdatePreferences(updated)
                    }
                )
                DimensionStrictnessRow(
                    label = "Boundaries & Dealbreakers",
                    tagKey = "boundaries",
                    current = localPrefs.boundariesStrictness,
                    onSelect = { next ->
                        val updated = localPrefs.copy(boundariesStrictness = next)
                        localPrefs = updated
                        onUpdatePreferences(updated)
                    }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                Text(
                    text = "Explicit Boundary Requirements (Dealbreakers)",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SampleCommunityData.matchDealbreakerOptions.forEachIndexed { idx, option ->
                        val selected = localPrefs.dealbreakers.contains(option)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val nextList = if (selected) {
                                    localPrefs.dealbreakers - option
                                } else {
                                    (localPrefs.dealbreakers + option).take(8)
                                }
                                val updated = localPrefs.copy(dealbreakers = nextList)
                                localPrefs = updated
                                onUpdatePreferences(updated)
                            },
                            label = { Text(option) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dealbreaker_chip_$idx")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionStrictnessRow(
    label: String,
    tagKey: String,
    current: PreferenceStrictness,
    onSelect: (PreferenceStrictness) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = current == PreferenceStrictness.FLEXIBLE,
                onClick = { onSelect(PreferenceStrictness.FLEXIBLE) },
                label = { Text("Flexible") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pref_${tagKey}_flexible")
            )
            FilterChip(
                selected = current == PreferenceStrictness.MANDATORY,
                onClick = { onSelect(PreferenceStrictness.MANDATORY) },
                label = { Text("Mandatory") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pref_${tagKey}_mandatory")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExplainableMatchCard(
    recommendation: MatchRecommendation,
    age: Int?,
    contextLabel: String,
    bioSnippet: String,
    avatarInitials: String,
    avatarToneIndex: Int,
    isLiveMember: Boolean,
    interestExpressed: Boolean,
    existingFeedback: MatchFeedbackEntry?,
    onExpressInterest: () -> Unit,
    onPlanDate: (suggestedActivity: String) -> Unit,
    onSubmitFeedback: (helpful: Boolean, reason: String) -> Unit,
    onBlockMember: (() -> Unit)? = null,
    onReportMember: (() -> Unit)? = null
) {
    var expanded by remember(recommendation.candidateId) { mutableStateOf(false) }
    var selectedFeedbackHelpful by remember(recommendation.candidateId, existingFeedback) {
        mutableStateOf(existingFeedback?.helpful)
    }
    var selectedFeedbackReason by remember(recommendation.candidateId, existingFeedback) {
        mutableStateOf(existingFeedback?.reason.orEmpty())
    }

    val avatarBg = when (avatarToneIndex % 4) {
        0 -> MaterialTheme.colorScheme.primaryContainer
        1 -> MaterialTheme.colorScheme.secondaryContainer
        2 -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val avatarFg = when (avatarToneIndex % 4) {
        0 -> MaterialTheme.colorScheme.onPrimaryContainer
        1 -> MaterialTheme.colorScheme.onSecondaryContainer
        2 -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    WarmSectionCard(
        modifier = Modifier.testTag(
            if (isLiveMember) "live_peer_card_${recommendation.candidateId}" else "match_card_${recommendation.candidateId}"
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StoryRingAvatar(
                initials = avatarInitials,
                imageResId = matchStoryDrawable(recommendation.candidateId, avatarToneIndex),
                size = 58.dp,
                isActiveStory = true,
                contentDescription = "${recommendation.candidateName} avatar"
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (age != null) "${recommendation.candidateName}, $age" else recommendation.candidateName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = contextLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SoftPillBadge(
                text = if (isLiveMember) {
                    "${recommendation.intentionLabel} • Live Member"
                } else {
                    "${recommendation.intentionLabel} • Demo Profile"
                },
                containerColor = if (isLiveMember) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                contentColor = if (isLiveMember) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
            if (recommendation.structureLabel.isNotBlank()) {
                SoftPillBadge(
                    text = "Structure: ${recommendation.structureLabel}",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }

        Text(
            text = bioSnippet,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        // Transparent reasons behind the recommendation (no percentages)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                    contentDescription = "Why recommended",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Why ${recommendation.candidateName} is recommended",
                        style = MaterialTheme.typography.labelLarge
                    )
                    recommendation.recommendationReasons.forEach { reason ->
                        Text(
                            text = "• $reason",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Shared Values
        if (recommendation.sharedValues.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Shared Values",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recommendation.sharedValues.forEach { value ->
                        SoftPillBadge(text = value)
                    }
                }
                if (recommendation.rankedValueHighlights.isNotEmpty()) {
                    Text(
                        text = recommendation.rankedValueHighlights.first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Shared Activities
        if (recommendation.sharedActivities.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Shared Activities",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recommendation.sharedActivities.forEach { activity ->
                        SoftPillBadge(
                            text = activity,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { expanded = !expanded },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("toggle_details_${recommendation.candidateId}")
        ) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (expanded) {
                    "Hide Differences, Questions & Date Ideas"
                } else {
                    "Differences, Questions & First-Date Ideas"
                }
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                if (recommendation.similarCommunication.isNotEmpty() || recommendation.futureAndBoundaryNotes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Communication, Future Focus & Boundaries",
                            style = MaterialTheme.typography.titleSmall
                        )
                        (recommendation.similarCommunication + recommendation.futureAndBoundaryNotes).forEach { note ->
                            LabeledBulletRow(
                                icon = Icons.Outlined.Diversity3,
                                text = note,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                if (recommendation.potentialDifferences.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Potential Differences to Understand",
                            style = MaterialTheme.typography.titleSmall
                        )
                        recommendation.potentialDifferences.forEach { diff ->
                            LabeledBulletRow(
                                icon = Icons.Rounded.Handshake,
                                text = "${diff.dimension}: ${diff.explanation}",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }

                if (recommendation.topicsWorthDiscussing.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Topics Worth Discussing",
                            style = MaterialTheme.typography.titleSmall
                        )
                        recommendation.topicsWorthDiscussing.forEach { topic ->
                            LabeledBulletRow(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                text = topic,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (recommendation.suggestedFirstDateIdeas.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Suggested First-Date Ideas",
                            style = MaterialTheme.typography.titleSmall
                        )
                        recommendation.suggestedFirstDateIdeas.forEach { idea ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• $idea",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                TextButton(
                                    onClick = { onPlanDate(idea) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Plan")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                // User feedback on recommendation helpfulness
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "How does this suggestion feel?",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedFeedbackHelpful == true,
                            onClick = {
                                selectedFeedbackHelpful = true
                                onSubmitFeedback(true, selectedFeedbackReason)
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Helpful") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("feedback_helpful_${recommendation.candidateId}")
                        )
                        FilterChip(
                            selected = selectedFeedbackHelpful == false,
                            onClick = {
                                selectedFeedbackHelpful = false
                                onSubmitFeedback(false, selectedFeedbackReason)
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Not quite right") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("feedback_not_right_${recommendation.candidateId}")
                        )
                    }
                    if (selectedFeedbackHelpful != null) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SampleCommunityData.matchFeedbackReasons.forEach { reason ->
                                FilterChip(
                                    selected = selectedFeedbackReason == reason,
                                    onClick = {
                                        selectedFeedbackReason = reason
                                        onSubmitFeedback(selectedFeedbackHelpful ?: true, reason)
                                    },
                                    label = { Text(reason) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onExpressInterest,
                shape = RoundedCornerShape(14.dp),
                colors = if (interestExpressed) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("express_interest_${recommendation.candidateId}")
            ) {
                Icon(
                    imageVector = if (interestExpressed) Icons.Rounded.Check else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (interestExpressed) "Interest Sent" else "Express Interest")
            }

            OutlinedButton(
                onClick = {
                    onPlanDate(
                        recommendation.suggestedFirstDateIdeas.firstOrNull()
                            ?: SampleCommunityData.sampleVenues.first().suggestedActivity
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("plan_date_with_${recommendation.candidateId}")
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Plan Date")
            }
        }

        if (isLiveMember && (onBlockMember != null || onReportMember != null)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBlockMember != null) {
                    TextButton(
                        onClick = onBlockMember,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("block_member_${recommendation.candidateId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Block", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (onReportMember != null) {
                    TextButton(
                        onClick = onReportMember,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("report_member_${recommendation.candidateId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Report", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
