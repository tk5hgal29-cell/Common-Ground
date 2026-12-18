package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.model.DynamicAiInsight
import com.example.model.InsightAccuracyFeedback
import com.example.model.TimelineCategory
import com.example.model.UserRelationshipProfile
import com.example.ui.components.BigFiveRadarChart
import com.example.ui.components.LabeledBulletRow
import com.example.ui.components.RankedValuesVisual
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.WarmSectionCard
import com.example.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DynamicProfileSection(
    profile: UserRelationshipProfile,
    aiInsightState: UiState<Unit>,
    isSaving: Boolean,
    onGenerateAiInsights: (UserRelationshipProfile) -> Unit,
    onUpdateAiInsight: (DynamicAiInsight, String) -> Unit,
    onRestoreRejectedInsights: () -> Unit,
    onRecordTimelineEntry: (TimelineCategory, String, String) -> Unit,
    onUpdateManualNotes: (List<String>) -> Unit
) {
    var showAddTimelineDialog by remember { mutableStateOf(false) }
    var editingInsight by remember { mutableStateOf<DynamicAiInsight?>(null) }
    var editingManualNoteText by remember { mutableStateOf<String?>(null) }
    var editingManualNoteIndex by remember { mutableStateOf<Int?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Visual Self-Portrait (Radar Chart + Ranked Values)
        WarmSectionCard {
            Text(
                text = "Your Dynamic Self-Understanding Portrait",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "A living growth snapshot of your current tendencies, values, and preferences—never a medical label or relationship prediction.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SoftPillBadge(
                text = "Exploratory Big Five Tendencies (Self-Reflected)",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )

            BigFiveRadarChart(
                openness = profile.bigFiveOpenness,
                conscientiousness = profile.bigFiveConscientiousness,
                extraversion = profile.bigFiveExtraversion,
                agreeableness = profile.bigFiveAgreeableness,
                stability = profile.bigFiveStability
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Text(
                text = "Ranked Top 5 Personal Values",
                style = MaterialTheme.typography.titleMedium
            )
            RankedValuesVisual(
                rankedValues = profile.values,
                customValues = profile.customValues
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Text(
                text = "Connection & Lifestyle Rhythm",
                style = MaterialTheme.typography.titleMedium
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Communication: ${profile.communicationStyle} • ${profile.communicationFrequency}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Space & Pace: ${profile.personalSpaceNeed} • ${profile.relationshipPace}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Conflict: ${profile.conflictStyle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Lifestyle: ${profile.dailyRoutine} • ${profile.indoorOutdoorBalance}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Profile Evolution Timeline
        WarmSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Self-Understanding Timeline",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                OutlinedButton(
                    onClick = { showAddTimelineDialog = true },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_timeline_entry_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log Shift")
                }
            }

            Text(
                text = "Track how your relationship intentions, top values, communication needs, and dating insights evolve over time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (profile.evolutionTimeline.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No timeline updates yet. Log a reflection or save updates in earlier modules to build your growth timeline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    profile.evolutionTimeline.forEach { entry ->
                        val category = TimelineCategory.fromRaw(entry.category)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SoftPillBadge(
                                        text = category.label,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    if (entry.dateLabel.isNotBlank()) {
                                        Text(
                                            text = entry.dateLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = entry.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Gemini AI Self-Reflections (Transparent Facts vs Interpretations, Accuracy Check, Edit/Reject)
        WarmSectionCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "AI Self-Understanding Reflections",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Privacy & Epistemic Boundary: Insights are generated solely from your self-submitted profile answers and self-logged reflections—never from messages or location data. Supporting facts are separated from tentative interpretations you can rate, edit, or reject.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Button(
                onClick = { onGenerateAiInsights(profile) },
                enabled = aiInsightState !is UiState.Loading && !isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("generate_ai_insights_button")
            ) {
                if (aiInsightState is UiState.Loading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating Grounded Reflections...")
                } else {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (profile.aiInsights.isEmpty()) "Generate Grounded AI Reflections"
                        else "Refresh AI Reflections from Updated Answers"
                    )
                }
            }

            if (aiInsightState is UiState.Error) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_insight_error_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Could not generate AI reflections",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = aiInsightState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            val visibleInsights = profile.aiInsights.filterNot { it.rejected }
            val rejectedCount = profile.aiInsights.count { it.rejected }

            if (visibleInsights.isEmpty()) {
                Text(
                    text = "Tap the button above whenever you want Gemini to synthesize patterns across your personality scenarios, ranked values, lifestyle, and timeline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    visibleInsights.forEach { insight ->
                        DynamicInsightCard(
                            insight = insight,
                            onRateAccuracy = { rating ->
                                onUpdateAiInsight(
                                    insight.copy(accuracyFeedback = rating.name),
                                    "Saved feedback: ${rating.label}."
                                )
                            },
                            onEdit = { editingInsight = insight },
                            onReject = {
                                onUpdateAiInsight(
                                    insight.copy(rejected = true),
                                    "Insight hidden from your profile."
                                )
                            }
                        )
                    }
                }
            }

            if (rejectedCount > 0) {
                TextButton(
                    onClick = onRestoreRejectedInsights,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Restore $rejectedCount hidden insight${if (rejectedCount > 1) "s" else ""}")
                }
            }
        }

        // 4. Personal Custom Notes
        WarmSectionCard {
            Text(
                text = "Your Personal Self-Notes",
                style = MaterialTheme.typography.titleMedium
            )
            if (profile.editedInsights.isNotEmpty()) {
                profile.editedInsights.forEachIndexed { idx, note ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    editingManualNoteText = note
                                    editingManualNoteIndex = idx
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit personal note", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    onUpdateManualNotes(
                                        profile.editedInsights.toMutableList().apply { removeAt(idx) }
                                    )
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove personal note", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    editingManualNoteText = ""
                    editingManualNoteIndex = null
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Write a personal self-understanding note")
            }
        }
    }

    if (showAddTimelineDialog) {
        AddTimelineEntryDialog(
            onDismiss = { showAddTimelineDialog = false },
            onSave = { category, title, summary ->
                onRecordTimelineEntry(category, title, summary)
                showAddTimelineDialog = false
            }
        )
    }

    editingInsight?.let { target ->
        var draftText by remember(target.id) {
            mutableStateOf(target.editedInterpretation.ifBlank { target.interpretation })
        }
        AlertDialog(
            onDismissRequest = { editingInsight = null },
            title = { Text("Edit Reflection in Your Words") },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { if (it.length <= 500) draftText = it },
                    label = { Text("What feels most accurate to you?") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = draftText.trim()
                        if (trimmed.isNotEmpty()) {
                            onUpdateAiInsight(
                                target.copy(
                                    editedInterpretation = trimmed,
                                    accuracyFeedback = InsightAccuracyFeedback.ACCURATE.name
                                ),
                                "Saved your edited reflection."
                            )
                        }
                        editingInsight = null
                    }
                ) {
                    Text("Save Edit")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingInsight = null }) { Text("Cancel") }
            }
        )
    }

    if (editingManualNoteText != null) {
        var noteDraft by remember(editingManualNoteText) { mutableStateOf(editingManualNoteText ?: "") }
        AlertDialog(
            onDismissRequest = { editingManualNoteText = null },
            title = { Text("Personal Self-Understanding Note") },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { if (it.length <= 240) noteDraft = it },
                    label = { Text("Write a reflection in your own words") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = noteDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            val idx = editingManualNoteIndex
                            val next = if (idx != null && idx in profile.editedInsights.indices) {
                                profile.editedInsights.toMutableList().apply { set(idx, trimmed) }
                            } else {
                                (profile.editedInsights + trimmed).take(6)
                            }
                            onUpdateManualNotes(next)
                        }
                        editingManualNoteText = null
                    }
                ) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingManualNoteText = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DynamicInsightCard(
    insight: DynamicAiInsight,
    onRateAccuracy: (InsightAccuracyFeedback) -> Unit,
    onEdit: () -> Unit,
    onReject: () -> Unit
) {
    val currentFeedback = InsightAccuracyFeedback.fromRaw(insight.accuracyFeedback)
    val displayInterpretation = insight.editedInterpretation.ifBlank { insight.interpretation }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_insight_card_${insight.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = insight.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_ai_insight_${insight.id}")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit interpretation", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onReject,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reject_ai_insight_${insight.id}")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Reject and hide insight", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Facts section (explicit user answers)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "FACTS • BASED ON YOUR ANSWERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (insight.supportingFacts.isEmpty()) {
                        Text(
                            text = "Drawn from your saved self-profile choices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        insight.supportingFacts.forEach { fact ->
                            LabeledBulletRow(
                                icon = Icons.Rounded.Check,
                                text = fact,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Interpretation section (clearly separated as tentative possibility)
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (insight.editedInterpretation.isNotBlank()) {
                            "YOUR EDITED INTERPRETATION"
                        } else {
                            "INTERPRETATION • EXPLORATORY POSSIBILITY"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = displayInterpretation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Accuracy check prompt
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Does this feel accurate to you?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        InsightAccuracyFeedback.ACCURATE,
                        InsightAccuracyFeedback.PARTIAL,
                        InsightAccuracyFeedback.INACCURATE
                    ).forEach { option ->
                        val selected = currentFeedback == option
                        FilterChip(
                            selected = selected,
                            onClick = { onRateAccuracy(option) },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("accuracy_${option.name.lowercase()}_${insight.id}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTimelineEntryDialog(
    onDismiss: () -> Unit,
    onSave: (TimelineCategory, String, String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(TimelineCategory.PERSONAL_REFLECTION) }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Profile Growth Update") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "What kind of shift or insight would you like to remember?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimelineCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Short headline") },
                    placeholder = { Text("e.g., Shifted focus to unhurried pacing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { if (it.length <= 300) summary = it },
                    label = { Text("What changed or stood out?") },
                    placeholder = { Text("e.g., Realized I feel most connected on daytime walks rather than late-night texting.") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(selectedCategory, title, summary) },
                enabled = title.isNotBlank() && summary.isNotBlank()
            ) {
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
