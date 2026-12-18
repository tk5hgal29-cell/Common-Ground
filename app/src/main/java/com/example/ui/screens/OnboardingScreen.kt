package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SampleCommunityData
import com.example.model.RelationshipIntention
import com.example.model.RelationshipStructure
import com.example.model.UserRelationshipProfile
import com.example.ui.components.RelationshipStructureSelectorCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.WarmSectionCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserRelationshipProfile,
    isSaving: Boolean,
    onCompleteOnboarding: (UserRelationshipProfile) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 5

    var ageConfirmed by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.ageConfirmed18Plus)
    }
    var displayName by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.displayName)
    }
    var ageRange by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.ageRange.ifBlank { "18–25" })
    }
    var selectedIntention by remember(initialProfile.userId) {
        mutableStateOf(RelationshipIntention.fromRaw(initialProfile.intention))
    }
    var showAdultFwb by remember(initialProfile.userId) {
        mutableStateOf(RelationshipIntention.fromRaw(initialProfile.intention).isSeparateAdultCategory)
    }
    var relationshipStructure by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.relationshipStructure)
    }
    var shareRelationshipStructurePublicly by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.shareRelationshipStructurePublicly)
    }
    var idealRelationship by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.idealRelationship)
    }
    var selectedValues by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.values)
    }
    var selectedLifestyle by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.lifestylePreferences)
    }
    var selectedMeetingWays by remember(initialProfile.userId) {
        mutableStateOf(initialProfile.preferredMeetingWays)
    }

    if (step > 0) {
        BackHandler { step -= 1 }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "STEP ${step + 1} OF $totalSteps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                LinearProgressIndicator(
                    progress = { (step + 1) / totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (step) {
                    0 -> {
                        SectionHeader(
                            eyebrow = "SAFETY & ELIGIBILITY",
                            title = "First, let's confirm your age",
                            subtitle = "Common Ground is built exclusively for adults 18 and older."
                        )
                        WarmSectionCard {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { if (it.length <= 60) displayName = it },
                                label = { Text("First name or preferred nickname") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )

                            Text(
                                text = "Age bracket",
                                style = MaterialTheme.typography.titleSmall
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("18–21", "22–25", "26–30", "30+").forEach { bracket ->
                                    FilterChip(
                                        selected = ageRange == bracket,
                                        onClick = { ageRange = bracket },
                                        label = { Text(bracket) }
                                    )
                                }
                            }

                            Surface(
                                onClick = { ageConfirmed = !ageConfirmed },
                                shape = RoundedCornerShape(16.dp),
                                color = if (ageConfirmed) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("age_18_plus_confirm")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Checkbox(
                                        checked = ageConfirmed,
                                        onCheckedChange = { ageConfirmed = it }
                                    )
                                    Text(
                                        text = "I confirm that I am 18 years of age or older.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(
                                text = "Self-attestation only: checking this box records your 18+ declaration on your account. It does not perform government ID or production-level age verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    1 -> {
                        SectionHeader(
                            eyebrow = "INTENTIONS & IDEAL DYNAMIC",
                            title = "What kind of connection are you seeking?",
                            subtitle = "Clarity saves emotional energy and helps you meet people on the same page."
                        )
                        WarmSectionCard {
                            RelationshipIntention.selectableEntries(showAdultFwb)
                                .forEach { intention ->
                                    val selected = selectedIntention == intention
                                    Surface(
                                        onClick = { selectedIntention = intention },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = intention.label,
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = intention.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Show separate adult casual category",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = showAdultFwb,
                                    onCheckedChange = {
                                        showAdultFwb = it
                                        if (!it && selectedIntention.isSeparateAdultCategory) {
                                            selectedIntention = RelationshipIntention.LONG_TERM_PARTNERSHIP
                                        }
                                    }
                                )
                            }

                            OutlinedTextField(
                                value = idealRelationship,
                                onValueChange = { if (it.length <= 500) idealRelationship = it },
                                label = { Text("Ideal relationship preferences") },
                                placeholder = { Text("e.g., Honest communication, quiet Sunday walks, mutual encouragement") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        RelationshipStructureSelectorCard(
                            selectedStructureRaw = relationshipStructure,
                            sharePublicly = shareRelationshipStructurePublicly,
                            onSelectStructure = { relationshipStructure = it },
                            onToggleSharePublicly = { shareRelationshipStructurePublicly = it }
                        )
                    }

                    2 -> {
                        SectionHeader(
                            eyebrow = "CORE VALUES",
                            title = "Which values guide you?",
                            subtitle = "Pick up to 6 values that matter most in how you show up with someone."
                        )
                        WarmSectionCard {
                            Text(
                                text = "${selectedValues.size} / 6 selected",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SampleCommunityData.availableValues.forEach { value ->
                                    val selected = selectedValues.contains(value)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedValues = if (selected) selectedValues - value
                                            else if (selectedValues.size < 6) selectedValues + value
                                            else selectedValues
                                        },
                                        label = { Text(value) }
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        SectionHeader(
                            eyebrow = "LIFESTYLE & INTERESTS",
                            title = "How do you spend ordinary weeks?",
                            subtitle = "Shared rhythms make planning real-world dates feel natural."
                        )
                        WarmSectionCard {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SampleCommunityData.availableLifestylePrefs.forEach { pref ->
                                    val selected = selectedLifestyle.contains(pref)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedLifestyle = if (selected) selectedLifestyle - pref
                                            else if (selectedLifestyle.size < 8) selectedLifestyle + pref
                                            else selectedLifestyle
                                        },
                                        label = { Text(pref) }
                                    )
                                }
                            }
                        }
                    }

                    4 -> {
                        SectionHeader(
                            eyebrow = "MEETING IN REAL LIFE",
                            title = "Preferred ways to meet people",
                            subtitle = "Choose the settings where you feel most comfortable and safe."
                        )
                        WarmSectionCard {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SampleCommunityData.preferredMeetingWays.forEach { way ->
                                    val selected = selectedMeetingWays.contains(way)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            selectedMeetingWays = if (selected) selectedMeetingWays - way
                                            else if (selectedMeetingWays.size < 8) selectedMeetingWays + way
                                            else selectedMeetingWays
                                        },
                                        label = { Text(way) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Back")
                    }
                }

                val canProceed = when (step) {
                    0 -> ageConfirmed && displayName.isNotBlank()
                    else -> true
                }

                Button(
                    onClick = {
                        if (step < totalSteps - 1) {
                            step += 1
                        } else {
                            onCompleteOnboarding(
                                initialProfile.copy(
                                    displayName = displayName.trim(),
                                    ageRange = ageRange,
                                    ageConfirmed18Plus = ageConfirmed,
                                    onboardingCompleted = true,
                                    intention = selectedIntention.name,
                                    relationshipStructure = relationshipStructure,
                                    shareRelationshipStructurePublicly = shareRelationshipStructurePublicly && relationshipStructure.isNotBlank(),
                                    idealRelationship = idealRelationship.trim(),
                                    values = selectedValues,
                                    lifestylePreferences = selectedLifestyle,
                                    preferredMeetingWays = selectedMeetingWays
                                )
                            )
                        }
                    },
                    enabled = canProceed && !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(if (step > 0) 1.4f else 1f)
                        .height(52.dp)
                        .testTag(if (step < totalSteps - 1) "onboarding_next_button" else "onboarding_finish_button")
                ) {
                    Text(
                        text = when {
                            isSaving -> "Saving..."
                            step < totalSteps - 1 -> "Continue"
                            else -> "Enter Common Ground"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (step < totalSteps - 1) {
                        Spacer(modifier = Modifier.size(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
