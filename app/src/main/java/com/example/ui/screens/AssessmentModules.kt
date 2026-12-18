package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.data.PersonalityAssessmentBank
import com.example.data.SampleCommunityData
import com.example.model.RelationshipIntention
import com.example.ui.components.RelationshipStructureSelectorCard
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.WarmSectionCard
import kotlin.math.roundToInt

@Composable
fun WhyItMattersNote(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(16.dp)
            )
            Text(
                text = "Why this matters: $text",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun PersonalityReflectionModule(
    scenarioAnswers: Map<String, Int>,
    openness: Int,
    conscientiousness: Int,
    extraversion: Int,
    agreeableness: Int,
    stability: Int,
    onSelectScenarioAnswer: (String, Int) -> Unit,
    onUpdateTrait: (String, Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WarmSectionCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)) {
            Text(
                text = "Module 1 • Exploratory Big Five Reflection",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "These everyday scenarios are exploratory reflection prompts across Openness, Conscientiousness, Extraversion, Agreeableness, and Emotional Stability. They are not a medical or clinical diagnosis, and never claim to predict relationship success.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SoftPillBadge(
                text = "${scenarioAnswers.size}/${PersonalityAssessmentBank.bigFiveScenarios.size} scenarios answered",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        PersonalityAssessmentBank.bigFiveScenarios.forEachIndexed { idx, scenario ->
            val currentChoice = scenarioAnswers[scenario.id]
            WarmSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftPillBadge(text = "${idx + 1}. ${scenario.dimensionTitle}")
                    if (currentChoice != null) {
                        Text(
                            text = "Answered",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Text(
                    text = scenario.scenarioPrompt,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                WhyItMattersNote(scenario.whyItMatters)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    scenario.choices.forEach { choice ->
                        val isSelected = currentChoice == choice.score
                        Surface(
                            onClick = { onSelectScenarioAnswer(scenario.id, choice.score) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("scenario_${scenario.id}_${choice.score}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = choice.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        WarmSectionCard {
            Text(
                text = "Fine-Tune Your Self-Reflection Summary",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Scenario choices update these automatically, and you can adjust any dimension directly if it doesn't feel quite right.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TraitSliderRow("Openness to new ideas & experiences", openness) { onUpdateTrait("openness", it) }
            TraitSliderRow("Conscientiousness & structured planning", conscientiousness) { onUpdateTrait("conscientiousness", it) }
            TraitSliderRow("Extraversion & social energy", extraversion) { onUpdateTrait("extraversion", it) }
            TraitSliderRow("Agreeableness & warmth", agreeableness) { onUpdateTrait("agreeableness", it) }
            TraitSliderRow("Emotional stability & steadiness", stability) { onUpdateTrait("stability", it) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipPreferencesModule(
    displayName: String,
    selectedIntention: RelationshipIntention,
    showAdultFwbCategory: Boolean,
    relationshipStructure: String,
    shareRelationshipStructurePublicly: Boolean,
    communicationFrequency: String,
    communicationStyle: String,
    personalSpaceNeed: String,
    affectionAndSupport: List<String>,
    conflictStyle: String,
    relationshipPace: String,
    idealRelationship: String,
    futureGoals: String,
    selectedBoundaries: List<String>,
    expectationsNote: String,
    onDisplayNameChange: (String) -> Unit,
    onIntentionChange: (RelationshipIntention) -> Unit,
    onToggleAdultFwb: (Boolean) -> Unit,
    onRelationshipStructureChange: (String) -> Unit,
    onShareRelationshipStructurePubliclyChange: (Boolean) -> Unit,
    onCommunicationFrequencyChange: (String) -> Unit,
    onCommunicationStyleChange: (String) -> Unit,
    onPersonalSpaceChange: (String) -> Unit,
    onToggleAffectionSupport: (String) -> Unit,
    onConflictStyleChange: (String) -> Unit,
    onRelationshipPaceChange: (String) -> Unit,
    onIdealRelationshipChange: (String) -> Unit,
    onFutureGoalsChange: (String) -> Unit,
    onToggleBoundary: (String) -> Unit,
    onExpectationsNoteChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WarmSectionCard {
            Text(
                text = "Module 2 • Relationship Preferences",
                style = MaterialTheme.typography.titleLarge
            )
            WhyItMattersNote("Naming your pacing, space, communication, and conflict needs upfront prevents guesswork and helps match people who want the same day-to-day dynamic.")

            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 60) onDisplayNameChange(it) },
                label = { Text("First name or preferred nickname") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )

            Text("Long-Term Intentions", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RelationshipIntention.selectableEntries(showAdultFwbCategory)
                    .forEach { intention ->
                        val selected = selectedIntention == intention
                        Surface(
                            onClick = { onIntentionChange(intention) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("intention_${intention.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(intention.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = intention.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Show separate adult casual category", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Clearly separated Friends-with-Benefits option (off by default).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showAdultFwbCategory,
                    onCheckedChange = onToggleAdultFwb,
                    modifier = Modifier.testTag("toggle_adult_category")
                )
            }
        }

        RelationshipStructureSelectorCard(
            selectedStructureRaw = relationshipStructure,
            sharePublicly = shareRelationshipStructurePublicly,
            onSelectStructure = onRelationshipStructureChange,
            onToggleSharePublicly = onShareRelationshipStructurePubliclyChange
        )

        WarmSectionCard {
            Text("Communication & Personal Space", style = MaterialTheme.typography.titleMedium)
            WhyItMattersNote("Differences in texting cadence or alone time are rarely personal—aligning them builds trust early.")

            Text("Desired Communication Frequency", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.communicationFrequencyOptions.forEach { option ->
                    FilterChip(
                        selected = communicationFrequency == option,
                        onClick = { onCommunicationFrequencyChange(option) },
                        label = { Text(option) }
                    )
                }
            }

            Text("Overall Communication Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SampleCommunityData.communicationStyles.forEach { style ->
                    FilterChip(
                        selected = communicationStyle == style,
                        onClick = { onCommunicationStyleChange(style) },
                        label = { Text(style) }
                    )
                }
            }

            Text("Need for Personal Space", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.personalSpaceOptions.forEach { space ->
                    FilterChip(
                        selected = personalSpaceNeed == space,
                        onClick = { onPersonalSpaceChange(space) },
                        label = { Text(space) }
                    )
                }
            }
        }

        WarmSectionCard {
            Text("Affection, Conflict & Relationship Pace", style = MaterialTheme.typography.titleMedium)

            Text("Preferred Affection & Support (pick up to 4)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.affectionSupportOptions.forEach { item ->
                    FilterChip(
                        selected = affectionAndSupport.contains(item),
                        onClick = { onToggleAffectionSupport(item) },
                        label = { Text(item) }
                    )
                }
            }

            Text("Conflict Preferences", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.conflictPreferenceOptions.forEach { option ->
                    FilterChip(
                        selected = conflictStyle == option,
                        onClick = { onConflictStyleChange(option) },
                        label = { Text(option) }
                    )
                }
            }

            Text("Desired Relationship Pace", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.relationshipPaceOptions.forEach { pace ->
                    FilterChip(
                        selected = relationshipPace == pace,
                        onClick = { onRelationshipPaceChange(pace) },
                        label = { Text(pace) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Text("Boundaries & Goals", style = MaterialTheme.typography.titleSmall)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SampleCommunityData.availableBoundaries.forEach { boundary ->
                    FilterChip(
                        selected = selectedBoundaries.contains(boundary),
                        onClick = { onToggleBoundary(boundary) },
                        label = { Text(boundary) }
                    )
                }
            }

            OutlinedTextField(
                value = idealRelationship,
                onValueChange = { if (it.length <= 500) onIdealRelationshipChange(it) },
                label = { Text("Ideal relationship dynamic") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ideal_relationship_input")
            )

            OutlinedTextField(
                value = futureGoals,
                onValueChange = { if (it.length <= 500) onFutureGoalsChange(it) },
                label = { Text("Future goals (next 1–3 years)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("future_goals_input")
            )

            OutlinedTextField(
                value = expectationsNote,
                onValueChange = { if (it.length <= 500) onExpectationsNoteChange(it) },
                label = { Text("Personal boundary or pacing note") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalValuesRankingModule(
    rankedValues: List<String>,
    customValues: List<String>,
    onToggleValue: (String) -> Unit,
    onMoveValueUp: (Int) -> Unit,
    onMoveValueDown: (Int) -> Unit,
    onAddCustomValue: (String) -> Unit
) {
    var customInput by remember { mutableStateOf("") }
    val allChoices = remember(customValues) {
        (PersonalityAssessmentBank.coreValuesCatalog + customValues).distinct()
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WarmSectionCard {
            Text("Module 3 • Personal Values Ranking", style = MaterialTheme.typography.titleLarge)
            WhyItMattersNote("Choosing and ranking your Top 5 values clarifies what you refuse to compromise on and helps spotlight genuine compatibility beyond surface hobbies.")

            Text(
                text = "1. Pick up to 5 core values (${rankedValues.size}/5 selected)",
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allChoices.forEach { value ->
                    val selected = rankedValues.contains(value)
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleValue(value) },
                        label = { Text(value) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("value_chip_${value.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { if (it.length <= 40) customInput = it },
                    label = { Text("Add your own value") },
                    placeholder = { Text("e.g., Humor, Faith, Creativity") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_value_input")
                )
                Button(
                    onClick = {
                        val trimmed = customInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCustomValue(trimmed)
                            customInput = ""
                        }
                    },
                    enabled = customInput.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_custom_value_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add value", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        WarmSectionCard {
            Text(
                text = "2. Rank Your Top 5 (#1 = Most Essential)",
                style = MaterialTheme.typography.titleMedium
            )
            if (rankedValues.isEmpty()) {
                Text(
                    text = "Select values above to rank them in priority order.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rankedValues.take(5).forEachIndexed { index, value ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onMoveValueUp(index) },
                                    enabled = index > 0,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("move_value_up_$index")
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $value up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMoveValueDown(index) },
                                    enabled = index < rankedValues.take(5).lastIndex,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("move_value_down_$index")
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $value down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onToggleValue(value) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove $value", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifestyleModule(
    dailyRoutine: String,
    sleepActivity: String,
    hobbies: List<String>,
    indoorOutdoorBalance: String,
    socialHabits: String,
    studyCareerPriority: String,
    onDailyRoutineChange: (String) -> Unit,
    onSleepActivityChange: (String) -> Unit,
    onToggleHobby: (String) -> Unit,
    onAddCustomHobby: (String) -> Unit,
    onIndoorOutdoorChange: (String) -> Unit,
    onSocialHabitsChange: (String) -> Unit,
    onStudyCareerChange: (String) -> Unit
) {
    var hobbyInput by remember { mutableStateOf("") }
    val allHobbies = remember(hobbies) {
        (PersonalityAssessmentBank.hobbyCatalog + hobbies).distinct()
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WarmSectionCard {
            Text("Module 4 • Life & Lifestyle", style = MaterialTheme.typography.titleLarge)
            WhyItMattersNote("Real-world relationships live inside your weekly calendar—matching sleep rhythms, hobbies, and study/work priorities helps dates feel effortless.")

            Text("Daily Routines", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.dailyRoutineOptions.forEach { option ->
                    FilterChip(
                        selected = dailyRoutine == option,
                        onClick = { onDailyRoutineChange(option) },
                        label = { Text(option) }
                    )
                }
            }

            Text("Sleep & Activity Preferences", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.sleepActivityOptions.forEach { option ->
                    FilterChip(
                        selected = sleepActivity == option,
                        onClick = { onSleepActivityChange(option) },
                        label = { Text(option) }
                    )
                }
            }

            Text("Outdoor & Indoor Preferences", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.indoorOutdoorOptions.forEach { option ->
                    FilterChip(
                        selected = indoorOutdoorBalance == option,
                        onClick = { onIndoorOutdoorChange(option) },
                        label = { Text(option) }
                    )
                }
            }
        }

        WarmSectionCard {
            Text("Hobbies & Community Habits", style = MaterialTheme.typography.titleMedium)

            Text("Hobbies & Interests (${hobbies.size}/10 selected)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                allHobbies.forEach { hobby ->
                    FilterChip(
                        selected = hobbies.contains(hobby),
                        onClick = { onToggleHobby(hobby) },
                        label = { Text(hobby) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hobbyInput,
                    onValueChange = { if (it.length <= 40) hobbyInput = it },
                    label = { Text("Add another hobby") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = hobbyInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCustomHobby(trimmed)
                            hobbyInput = ""
                        }
                    },
                    enabled = hobbyInput.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Add")
                }
            }

            Text("Social Habits", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.socialHabitOptions.forEach { option ->
                    FilterChip(
                        selected = socialHabits == option,
                        onClick = { onSocialHabitsChange(option) },
                        label = { Text(option) }
                    )
                }
            }

            Text("Study & Career Priorities", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalityAssessmentBank.studyCareerPriorityOptions.forEach { option ->
                    FilterChip(
                        selected = studyCareerPriority == option,
                        onClick = { onStudyCareerChange(option) },
                        label = { Text(option) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TraitSliderRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$value / 5",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(1, 5)) },
            valueRange = 1f..5f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
