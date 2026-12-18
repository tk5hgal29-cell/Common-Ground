package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PersonalityAssessmentBank
import com.example.data.SampleCommunityData
import com.example.model.DynamicAiInsight
import com.example.model.ProfileTimelineEntry
import com.example.model.RelationshipIntention
import com.example.model.TimelineCategory
import com.example.model.UserRelationshipProfile
import com.example.ui.components.ModuleProgressStrip
import com.example.ui.components.SectionHeader
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun UnderstandScreen(
    profile: UserRelationshipProfile,
    isSaving: Boolean,
    aiInsightState: UiState<Unit>,
    onSaveProfile: (UserRelationshipProfile, String) -> Unit,
    onGenerateAiInsights: (UserRelationshipProfile) -> Unit,
    onUpdateAiInsight: (UserRelationshipProfile, DynamicAiInsight, String) -> Unit,
    onRecordTimelineEntry: (UserRelationshipProfile, TimelineCategory, String, String) -> Unit
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var activeModule by remember(profile.userId) {
        mutableIntStateOf(profile.currentTestModule.coerceIn(0, 4))
    }
    var completedModules by remember(profile.userId, profile.completedTestModules) {
        mutableStateOf(profile.completedTestModules)
    }

    // Module 1 state
    var scenarioAnswers by remember(profile.userId, profile.scenarioAnswers) {
        mutableStateOf(profile.scenarioAnswers)
    }
    var openness by remember(profile.userId, profile.bigFiveOpenness) { mutableIntStateOf(profile.bigFiveOpenness) }
    var conscientiousness by remember(profile.userId, profile.bigFiveConscientiousness) { mutableIntStateOf(profile.bigFiveConscientiousness) }
    var extraversion by remember(profile.userId, profile.bigFiveExtraversion) { mutableIntStateOf(profile.bigFiveExtraversion) }
    var agreeableness by remember(profile.userId, profile.bigFiveAgreeableness) { mutableIntStateOf(profile.bigFiveAgreeableness) }
    var stability by remember(profile.userId, profile.bigFiveStability) { mutableIntStateOf(profile.bigFiveStability) }

    // Module 2 state
    var displayName by remember(profile.userId, profile.displayName) { mutableStateOf(profile.displayName) }
    var selectedIntention by remember(profile.userId, profile.intention) {
        mutableStateOf(RelationshipIntention.fromRaw(profile.intention))
    }
    var showAdultFwbCategory by remember(profile.userId, profile.intention) {
        mutableStateOf(RelationshipIntention.fromRaw(profile.intention).isSeparateAdultCategory)
    }
    var relationshipStructure by remember(profile.userId, profile.relationshipStructure) {
        mutableStateOf(profile.relationshipStructure)
    }
    var shareRelationshipStructurePublicly by remember(profile.userId, profile.shareRelationshipStructurePublicly) {
        mutableStateOf(profile.shareRelationshipStructurePublicly)
    }
    var communicationFrequency by remember(profile.userId, profile.communicationFrequency) {
        mutableStateOf(profile.communicationFrequency)
    }
    var communicationStyle by remember(profile.userId, profile.communicationStyle) {
        mutableStateOf(profile.communicationStyle.ifBlank { SampleCommunityData.communicationStyles.first() })
    }
    var personalSpaceNeed by remember(profile.userId, profile.personalSpaceNeed) {
        mutableStateOf(profile.personalSpaceNeed)
    }
    var affectionAndSupport by remember(profile.userId, profile.affectionAndSupport) {
        mutableStateOf(profile.affectionAndSupport)
    }
    var conflictStyle by remember(profile.userId, profile.conflictStyle) {
        mutableStateOf(profile.conflictStyle)
    }
    var relationshipPace by remember(profile.userId, profile.relationshipPace) {
        mutableStateOf(profile.relationshipPace)
    }
    var idealRelationship by remember(profile.userId, profile.idealRelationship) {
        mutableStateOf(profile.idealRelationship)
    }
    var futureGoals by remember(profile.userId, profile.futureGoals) {
        mutableStateOf(profile.futureGoals)
    }
    var selectedBoundaries by remember(profile.userId, profile.boundaries) {
        mutableStateOf(profile.boundaries)
    }
    var expectationsNote by remember(profile.userId, profile.expectationsNote) {
        mutableStateOf(profile.expectationsNote)
    }

    // Module 3 state
    var rankedValues by remember(profile.userId, profile.values) {
        mutableStateOf(profile.values.take(5))
    }
    var customValues by remember(profile.userId, profile.customValues) {
        mutableStateOf(profile.customValues)
    }

    // Module 4 state
    var dailyRoutine by remember(profile.userId, profile.dailyRoutine) { mutableStateOf(profile.dailyRoutine) }
    var sleepActivity by remember(profile.userId, profile.sleepActivity) { mutableStateOf(profile.sleepActivity) }
    var hobbies by remember(profile.userId, profile.hobbies) { mutableStateOf(profile.hobbies) }
    var indoorOutdoorBalance by remember(profile.userId, profile.indoorOutdoorBalance) {
        mutableStateOf(profile.indoorOutdoorBalance)
    }
    var socialHabits by remember(profile.userId, profile.socialHabits) { mutableStateOf(profile.socialHabits) }
    var studyCareerPriority by remember(profile.userId, profile.studyCareerPriority) {
        mutableStateOf(profile.studyCareerPriority)
    }

    // Module 5 manual notes
    var editedInsights by remember(profile.userId, profile.editedInsights) {
        mutableStateOf(profile.editedInsights)
    }

    val draftProfile = remember(
        profile, activeModule, completedModules, scenarioAnswers, openness, conscientiousness,
        extraversion, agreeableness, stability, displayName, selectedIntention,
        relationshipStructure, shareRelationshipStructurePublicly,
        communicationFrequency, communicationStyle, personalSpaceNeed, affectionAndSupport,
        conflictStyle, relationshipPace, idealRelationship, futureGoals, selectedBoundaries,
        expectationsNote, rankedValues, customValues, dailyRoutine, sleepActivity, hobbies,
        indoorOutdoorBalance, socialHabits, studyCareerPriority, editedInsights
    ) {
        val mergedLifestyle = (hobbies + profile.lifestylePreferences).distinct().take(12)
        profile.copy(
            displayName = displayName,
            intention = selectedIntention.name,
            relationshipStructure = relationshipStructure,
            shareRelationshipStructurePublicly = shareRelationshipStructurePublicly && relationshipStructure.isNotBlank(),
            idealRelationship = idealRelationship,
            futureGoals = futureGoals,
            values = rankedValues.take(5),
            customValues = customValues,
            boundaries = selectedBoundaries,
            expectationsNote = expectationsNote,
            bigFiveOpenness = openness,
            bigFiveConscientiousness = conscientiousness,
            bigFiveExtraversion = extraversion,
            bigFiveAgreeableness = agreeableness,
            bigFiveStability = stability,
            communicationStyle = communicationStyle,
            lifestylePreferences = mergedLifestyle,
            editedInsights = editedInsights,
            currentTestModule = activeModule,
            completedTestModules = completedModules,
            scenarioAnswers = scenarioAnswers,
            communicationFrequency = communicationFrequency,
            personalSpaceNeed = personalSpaceNeed,
            affectionAndSupport = affectionAndSupport,
            conflictStyle = conflictStyle,
            relationshipPace = relationshipPace,
            dailyRoutine = dailyRoutine,
            sleepActivity = sleepActivity,
            hobbies = hobbies,
            indoorOutdoorBalance = indoorOutdoorBalance,
            socialHabits = socialHabits,
            studyCareerPriority = studyCareerPriority
        )
    }

    fun buildProfileWithChangeSnapshots(base: UserRelationshipProfile): UserRelationshipProfile {
        val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        val additions = mutableListOf<ProfileTimelineEntry>()
        if (profile.values != base.values && base.values.isNotEmpty()) {
            additions.add(
                ProfileTimelineEntry(
                    id = "val_${UUID.randomUUID().toString().take(8)}",
                    category = TimelineCategory.VALUES_SHIFT.name,
                    title = "Updated Top 5 personal values",
                    summary = "Prioritized: ${base.values.take(5).joinToString(" > ")}",
                    dateLabel = dateLabel
                )
            )
        }
        if (profile.communicationStyle != base.communicationStyle ||
            profile.communicationFrequency != base.communicationFrequency
        ) {
            additions.add(
                ProfileTimelineEntry(
                    id = "comm_${UUID.randomUUID().toString().take(8)}",
                    category = TimelineCategory.COMMUNICATION_CHANGE.name,
                    title = "Updated communication preferences",
                    summary = "${base.communicationStyle} • ${base.communicationFrequency}",
                    dateLabel = dateLabel
                )
            )
        }
        if (additions.isEmpty() && base.evolutionTimeline.isEmpty()) {
            additions.add(
                ProfileTimelineEntry(
                    id = "init_${UUID.randomUUID().toString().take(8)}",
                    category = TimelineCategory.INITIAL_PREFERENCES.name,
                    title = "Saved initial self-understanding baseline",
                    summary = "Intention: ${RelationshipIntention.fromRaw(base.intention).label}",
                    dateLabel = dateLabel
                )
            )
        }
        return if (additions.isEmpty()) base
        else base.copy(evolutionTimeline = (additions + base.evolutionTimeline).take(30))
    }

    LaunchedEffect(activeModule) {
        listState.animateScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "STAGE 1 • UNDERSTAND YOURSELF",
                title = "Personality, Values & Dynamic Profile",
                subtitle = "Clarify your tendencies, values, and preferences over time. Saved privately to your account—you can pause and resume anytime.",
                icon = Icons.Outlined.Psychology
            )
        }

        item {
            ModuleProgressStrip(
                currentModule = activeModule,
                completedModules = completedModules,
                isSaving = isSaving,
                onSelectModule = { target ->
                    activeModule = target.coerceIn(0, 4)
                },
                onSaveAndContinueLater = {
                    val prepared = buildProfileWithChangeSnapshots(
                        draftProfile.copy(currentTestModule = activeModule)
                    )
                    onSaveProfile(prepared, "Progress saved at Module ${activeModule + 1}. Pick up anytime!")
                }
            )
        }

        item {
            when (activeModule) {
                0 -> PersonalityReflectionModule(
                    scenarioAnswers = scenarioAnswers,
                    openness = openness,
                    conscientiousness = conscientiousness,
                    extraversion = extraversion,
                    agreeableness = agreeableness,
                    stability = stability,
                    onSelectScenarioAnswer = { qId, score ->
                        val nextAnswers = scenarioAnswers + (qId to score)
                        scenarioAnswers = nextAnswers
                        val computed = PersonalityAssessmentBank.computeDimensionRatings(nextAnswers, draftProfile)
                        openness = computed["openness"] ?: openness
                        conscientiousness = computed["conscientiousness"] ?: conscientiousness
                        extraversion = computed["extraversion"] ?: extraversion
                        agreeableness = computed["agreeableness"] ?: agreeableness
                        stability = computed["stability"] ?: stability
                    },
                    onUpdateTrait = { dim, score ->
                        when (dim) {
                            "openness" -> openness = score
                            "conscientiousness" -> conscientiousness = score
                            "extraversion" -> extraversion = score
                            "agreeableness" -> agreeableness = score
                            "stability" -> stability = score
                        }
                    }
                )

                1 -> RelationshipPreferencesModule(
                    displayName = displayName,
                    selectedIntention = selectedIntention,
                    showAdultFwbCategory = showAdultFwbCategory,
                    relationshipStructure = relationshipStructure,
                    shareRelationshipStructurePublicly = shareRelationshipStructurePublicly,
                    communicationFrequency = communicationFrequency,
                    communicationStyle = communicationStyle,
                    personalSpaceNeed = personalSpaceNeed,
                    affectionAndSupport = affectionAndSupport,
                    conflictStyle = conflictStyle,
                    relationshipPace = relationshipPace,
                    idealRelationship = idealRelationship,
                    futureGoals = futureGoals,
                    selectedBoundaries = selectedBoundaries,
                    expectationsNote = expectationsNote,
                    onDisplayNameChange = { displayName = it },
                    onIntentionChange = { selectedIntention = it },
                    onToggleAdultFwb = { enabled ->
                        showAdultFwbCategory = enabled
                        if (!enabled && selectedIntention.isSeparateAdultCategory) {
                            selectedIntention = RelationshipIntention.LONG_TERM_PARTNERSHIP
                        }
                    },
                    onRelationshipStructureChange = { relationshipStructure = it },
                    onShareRelationshipStructurePubliclyChange = { shareRelationshipStructurePublicly = it },
                    onCommunicationFrequencyChange = { communicationFrequency = it },
                    onCommunicationStyleChange = { communicationStyle = it },
                    onPersonalSpaceChange = { personalSpaceNeed = it },
                    onToggleAffectionSupport = { item ->
                        affectionAndSupport = if (affectionAndSupport.contains(item)) {
                            affectionAndSupport - item
                        } else if (affectionAndSupport.size < 4) {
                            affectionAndSupport + item
                        } else {
                            affectionAndSupport
                        }
                    },
                    onConflictStyleChange = { conflictStyle = it },
                    onRelationshipPaceChange = { relationshipPace = it },
                    onIdealRelationshipChange = { idealRelationship = it },
                    onFutureGoalsChange = { futureGoals = it },
                    onToggleBoundary = { b ->
                        selectedBoundaries = if (selectedBoundaries.contains(b)) selectedBoundaries - b
                        else if (selectedBoundaries.size < 10) selectedBoundaries + b
                        else selectedBoundaries
                    },
                    onExpectationsNoteChange = { expectationsNote = it }
                )

                2 -> PersonalValuesRankingModule(
                    rankedValues = rankedValues,
                    customValues = customValues,
                    onToggleValue = { value ->
                        rankedValues = if (rankedValues.contains(value)) {
                            rankedValues - value
                        } else if (rankedValues.size < 5) {
                            rankedValues + value
                        } else {
                            rankedValues
                        }
                    },
                    onMoveValueUp = { idx ->
                        if (idx > 0 && idx < rankedValues.size) {
                            rankedValues = rankedValues.toMutableList().apply {
                                val item = removeAt(idx)
                                add(idx - 1, item)
                            }
                        }
                    },
                    onMoveValueDown = { idx ->
                        if (idx >= 0 && idx < rankedValues.lastIndex) {
                            rankedValues = rankedValues.toMutableList().apply {
                                val item = removeAt(idx)
                                add(idx + 1, item)
                            }
                        }
                    },
                    onAddCustomValue = { newVal ->
                        if (!customValues.any { it.equals(newVal, ignoreCase = true) }) {
                            customValues = (customValues + newVal).take(10)
                        }
                        if (!rankedValues.any { it.equals(newVal, ignoreCase = true) } && rankedValues.size < 5) {
                            rankedValues = rankedValues + newVal
                        }
                    }
                )

                3 -> LifestyleModule(
                    dailyRoutine = dailyRoutine,
                    sleepActivity = sleepActivity,
                    hobbies = hobbies,
                    indoorOutdoorBalance = indoorOutdoorBalance,
                    socialHabits = socialHabits,
                    studyCareerPriority = studyCareerPriority,
                    onDailyRoutineChange = { dailyRoutine = it },
                    onSleepActivityChange = { sleepActivity = it },
                    onToggleHobby = { hobby ->
                        hobbies = if (hobbies.contains(hobby)) hobbies - hobby
                        else if (hobbies.size < 10) hobbies + hobby
                        else hobbies
                    },
                    onAddCustomHobby = { custom ->
                        if (!hobbies.any { it.equals(custom, ignoreCase = true) } && hobbies.size < 10) {
                            hobbies = hobbies + custom
                        }
                    },
                    onIndoorOutdoorChange = { indoorOutdoorBalance = it },
                    onSocialHabitsChange = { socialHabits = it },
                    onStudyCareerChange = { studyCareerPriority = it }
                )

                else -> DynamicProfileSection(
                    profile = draftProfile,
                    aiInsightState = aiInsightState,
                    isSaving = isSaving,
                    onGenerateAiInsights = { currentDraft ->
                        val updatedDone = (completedModules + "module_4").distinct().take(5)
                        completedModules = updatedDone
                        onGenerateAiInsights(
                            buildProfileWithChangeSnapshots(
                                currentDraft.copy(
                                    currentTestModule = 4,
                                    completedTestModules = updatedDone
                                )
                            )
                        )
                    },
                    onUpdateAiInsight = { updatedInsight, msg ->
                        onUpdateAiInsight(draftProfile, updatedInsight, msg)
                    },
                    onRestoreRejectedInsights = {
                        val restored = draftProfile.aiInsights.map { it.copy(rejected = false) }
                        onSaveProfile(
                            draftProfile.copy(aiInsights = restored),
                            "Restored hidden AI reflections."
                        )
                    },
                    onRecordTimelineEntry = { cat, title, summary ->
                        onRecordTimelineEntry(draftProfile, cat, title, summary)
                    },
                    onUpdateManualNotes = { nextNotes ->
                        editedInsights = nextNotes
                        onSaveProfile(
                            draftProfile.copy(editedInsights = nextNotes),
                            "Updated personal self-notes."
                        )
                    }
                )
            }
        }

        // Bottom Navigation & Save Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeModule > 0) {
                    OutlinedButton(
                        onClick = {
                            activeModule = (activeModule - 1).coerceAtLeast(0)
                            coroutineScope.launch { listState.animateScrollToItem(0) }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("previous_module_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back")
                    }
                }

                if (activeModule < 4) {
                    Button(
                        onClick = {
                            val previousModule = activeModule
                            val finishedId = "module_$previousModule"
                            val nextCompleted = (completedModules + finishedId).distinct().take(5)
                            val nextModule = (previousModule + 1).coerceAtMost(4)
                            completedModules = nextCompleted
                            activeModule = nextModule
                            val prepared = buildProfileWithChangeSnapshots(
                                draftProfile.copy(
                                    currentTestModule = nextModule,
                                    completedTestModules = nextCompleted
                                )
                            )
                            onSaveProfile(
                                prepared,
                                "Saved ${PersonalityAssessmentBank.testModuleTitles[previousModule]}. Moving to ${PersonalityAssessmentBank.testModuleTitles[nextModule]}."
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(2f)
                            .height(52.dp)
                            .testTag("save_next_module_button")
                    ) {
                        Text(if (isSaving) "Saving..." else "Save & Next Module")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = {
                            val nextCompleted = (completedModules + "module_4").distinct().take(5)
                            completedModules = nextCompleted
                            val prepared = buildProfileWithChangeSnapshots(
                                draftProfile.copy(
                                    currentTestModule = 4,
                                    completedTestModules = nextCompleted
                                )
                            )
                            onSaveProfile(prepared, "Dynamic Personality Profile saved to Cloud.")
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(2f)
                            .height(52.dp)
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSaving) "Saving..." else "Save Full Self-Profile")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
