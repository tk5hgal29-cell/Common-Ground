package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CompatibilityEngine
import com.example.data.SampleCommunityData
import com.example.model.AgeEligibilityStatus
import com.example.model.DatePlan
import com.example.model.DynamicAiInsight
import com.example.model.EventFeedback
import com.example.model.EventRegistration
import com.example.model.HostRole
import com.example.model.PilotDataSourceMode
import com.example.model.PilotIntentionFilter
import com.example.model.PilotSummaryMetrics
import com.example.model.PilotTimeframeFilter
import com.example.model.RelationshipAgreement
import com.example.model.RelationshipIntention
import com.example.model.RelationshipReflection
import com.example.model.RelationshipStructure
import com.example.model.SafetyReport
import com.example.model.SharedRelationship
import com.example.model.SuccessMetricsCalculator
import com.example.model.TimelineCategory
import com.example.model.UserRelationshipProfile
import com.example.model.VenueCommunityStats
import com.example.ui.components.EthicalMonetizationCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.SuccessMetricsCard
import com.example.ui.components.WarmSectionCard
import com.example.viewmodel.UiState

enum class ProfileSectionTab(val label: String) {
    MY_PROFILE("My Profile"),
    SELF_DISCOVERY("Self-Profile"),
    SETTINGS("Settings"),
    PILOT_ADMIN("Pilot Admin")
}

@Composable
fun ProfileAndSettingsScreen(
    profile: UserRelationshipProfile,
    plans: List<DatePlan>,
    reflections: List<RelationshipReflection>,
    registrations: List<EventRegistration>,
    relationships: List<SharedRelationship>,
    agreements: List<RelationshipAgreement>,
    eventFeedback: List<EventFeedback>,
    isSaving: Boolean,
    aiInsightState: UiState<Unit>,
    initialSection: ProfileSectionTab = ProfileSectionTab.MY_PROFILE,
    hostRole: HostRole = HostRole.REGULAR_USER,
    pilotSummary: PilotSummaryMetrics? = null,
    pilotRegionId: String = "sunway_bandar_sunway",
    pilotTimeframe: PilotTimeframeFilter = PilotTimeframeFilter.ALL_WEEKS,
    pilotIntention: PilotIntentionFilter = PilotIntentionFilter.ALL,
    pilotDataSourceMode: PilotDataSourceMode = PilotDataSourceMode.COMBINED_BENCHMARK,
    venueStats: List<VenueCommunityStats> = emptyList(),
    safetyReports: List<SafetyReport> = emptyList(),
    onSelectPilotRegion: (String) -> Unit = {},
    onSelectPilotTimeframe: (PilotTimeframeFilter) -> Unit = {},
    onSelectPilotIntention: (PilotIntentionFilter) -> Unit = {},
    onSelectPilotDataSourceMode: (PilotDataSourceMode) -> Unit = {},
    onInitializePilotMetrics: () -> Unit = {},
    onResolveSafetyReport: (SafetyReport, String) -> Unit = { _, _ -> },
    onSaveProfile: (UserRelationshipProfile, String) -> Unit,
    onGenerateAiInsights: (UserRelationshipProfile) -> Unit,
    onUpdateAiInsight: (UserRelationshipProfile, DynamicAiInsight, String) -> Unit,
    onRecordTimelineEntry: (UserRelationshipProfile, TimelineCategory, String, String) -> Unit,
    onRerunOnboarding: () -> Unit,
    onBuildExportJson: () -> String,
    onDeleteAllData: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val visibleTabs = remember(hostRole) {
        if (hostRole == HostRole.PLATFORM_ADMIN) {
            ProfileSectionTab.entries
        } else {
            ProfileSectionTab.entries.filter { it != ProfileSectionTab.PILOT_ADMIN }
        }
    }
    var selectedSection by remember(initialSection, visibleTabs) {
        mutableStateOf(
            if (initialSection in visibleTabs) initialSection else ProfileSectionTab.MY_PROFILE
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            visibleTabs.forEachIndexed { index, tab ->
                SegmentedButton(
                    selected = selectedSection == tab,
                    onClick = { selectedSection = tab },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = visibleTabs.size
                    ),
                    modifier = Modifier.testTag("profile_subtab_${tab.name.lowercase()}")
                ) {
                    Text(tab.label, maxLines = 1)
                }
            }
        }

        when (selectedSection) {
            ProfileSectionTab.MY_PROFILE -> MyProfileView(
                profile = profile,
                isSaving = isSaving,
                onSaveProfile = { updated -> onSaveProfile(updated, "Profile saved.") },
                onRerunOnboarding = onRerunOnboarding,
                onOpenSelfEditor = { selectedSection = ProfileSectionTab.SELF_DISCOVERY }
            )
            ProfileSectionTab.SELF_DISCOVERY -> UnderstandScreen(
                profile = profile,
                isSaving = isSaving,
                aiInsightState = aiInsightState,
                onSaveProfile = onSaveProfile,
                onGenerateAiInsights = onGenerateAiInsights,
                onUpdateAiInsight = onUpdateAiInsight,
                onRecordTimelineEntry = onRecordTimelineEntry
            )
            ProfileSectionTab.SETTINGS -> SettingsView(
                profile = profile,
                plans = plans,
                reflections = reflections,
                registrations = registrations,
                relationships = relationships,
                agreements = agreements,
                eventFeedback = eventFeedback,
                isSaving = isSaving,
                onSaveProfile = { updated -> onSaveProfile(updated, "Settings updated.") },
                onBuildExportJson = onBuildExportJson,
                onDeleteAllData = onDeleteAllData,
                onDeleteAccount = onDeleteAccount,
                onSignOut = onSignOut
            )
            ProfileSectionTab.PILOT_ADMIN -> {
                if (pilotSummary != null) {
                    PilotAdminDashboardScreen(
                        hostRole = hostRole,
                        summary = pilotSummary,
                        selectedRegionId = pilotRegionId,
                        selectedTimeframe = pilotTimeframe,
                        selectedIntention = pilotIntention,
                        dataSourceMode = pilotDataSourceMode,
                        venueStats = venueStats,
                        safetyReports = safetyReports,
                        isSaving = isSaving,
                        onSelectRegionFilter = onSelectPilotRegion,
                        onSelectTimeframeFilter = onSelectPilotTimeframe,
                        onSelectIntentionFilter = onSelectPilotIntention,
                        onSelectDataSourceMode = onSelectPilotDataSourceMode,
                        onInitializePilotMetrics = onInitializePilotMetrics,
                        onResolveSafetyReport = onResolveSafetyReport
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyProfileView(
    profile: UserRelationshipProfile,
    isSaving: Boolean,
    onSaveProfile: (UserRelationshipProfile) -> Unit,
    onRerunOnboarding: () -> Unit,
    onOpenSelfEditor: () -> Unit
) {
    var previewPublicView by remember { mutableStateOf(false) }
    var editingBio by remember { mutableStateOf(false) }
    var bioDraft by remember(profile.bio) { mutableStateOf(profile.bio) }
    var selectedAvatarPreset by remember(profile.avatarPresetId) { mutableStateOf(profile.avatarPresetId) }
    var selectedPhotoLabel by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoLabel = "Photo selected on device"
        }
    }

    val intention = RelationshipIntention.fromRaw(profile.intention)
    val structure = RelationshipStructure.fromRaw(profile.relationshipStructure)
    val insights = remember(profile) { CompatibilityEngine.buildSelfInsights(profile) }

    val avatarColor = when (selectedAvatarPreset) {
        "sage_leaf" -> MaterialTheme.colorScheme.secondaryContainer
        "navy_moon" -> MaterialTheme.colorScheme.surfaceVariant
        "amber_glow" -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val avatarTextColor = when (selectedAvatarPreset) {
        "sage_leaf" -> MaterialTheme.colorScheme.onSecondaryContainer
        "navy_moon" -> MaterialTheme.colorScheme.onSurfaceVariant
        "amber_glow" -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "MY PROFILE",
                title = profile.displayName.ifBlank { "Your Profile" },
                subtitle = "Private answers stay hidden unless you choose to share them publicly."
            )
        }

        // Public Preview Switch
        item {
            WarmSectionCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Preview Public Profile", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (previewPublicView) "Showing what others see — private notes are hidden." else "Showing your full private profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = previewPublicView,
                        onCheckedChange = { previewPublicView = it },
                        modifier = Modifier.testTag("preview_public_switch")
                    )
                }
            }
        }

        // Avatar & Bio Card
        item {
            WarmSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = avatarColor,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = profile.displayName.firstOrNull()?.uppercase() ?: "C",
                                style = MaterialTheme.typography.headlineMedium,
                                color = avatarTextColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${profile.displayName.ifBlank { "Member" }} • ${profile.ageRange}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SoftPillBadge(
                                text = intention.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (structure != null && (!previewPublicView || profile.shareRelationshipStructurePublicly)) {
                                SoftPillBadge(
                                    text = if (!previewPublicView && !profile.shareRelationshipStructurePublicly) {
                                        "Structure: ${structure.label} (Private)"
                                    } else {
                                        "Structure: ${structure.label}"
                                    },
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        if (!previewPublicView) {
                            Text(
                                text = AgeEligibilityStatus.fromRaw(profile.ageEligibilityStatus).label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedPhotoLabel != null) {
                            Text(
                                text = selectedPhotoLabel!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                if (!previewPublicView) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Photo")
                        }
                        OutlinedButton(
                            onClick = { editingBio = !editingBio },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Bio")
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SampleCommunityData.avatarPresets.forEach { (id, label) ->
                            FilterChip(
                                selected = selectedAvatarPreset == id,
                                onClick = {
                                    selectedAvatarPreset = id
                                    onSaveProfile(profile.copy(avatarPresetId = id))
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (editingBio && !previewPublicView) {
                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { if (it.length <= 400) bioDraft = it },
                        label = { Text("Short biography") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveProfile(profile.copy(bio = bioDraft.trim()))
                            editingBio = false
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Biography")
                    }
                } else {
                    Text(
                        text = "Biography",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (previewPublicView && !profile.privacyShowBioPublicly) {
                        Text(
                            text = "Hidden by your privacy settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = profile.bio.ifBlank { "Add a short biography about what brings you joy." },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }

        // Values, Interests, Communication, Goals
        item {
            WarmSectionCard {
                Text("Important Values", style = MaterialTheme.typography.titleMedium)
                if (profile.values.isEmpty()) {
                    Text("None selected yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        profile.values.forEach { SoftPillBadge(text = it) }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Text("Interests & Lifestyle", style = MaterialTheme.typography.titleMedium)
                if (profile.lifestylePreferences.isEmpty()) {
                    Text("None selected yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        profile.lifestylePreferences.forEach {
                            SoftPillBadge(
                                text = it,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Text("Communication Preferences", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = profile.communicationStyle.ifBlank { "Warm & Reflective" },
                    style = MaterialTheme.typography.bodyMedium
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Text("Future Goals", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = profile.futureGoals.ifBlank { "Add your 1–3 year goals in Self-Profile." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (profile.futureGoals.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Personality Summary (Privacy-aware!)
        item {
            WarmSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Personality Summary", style = MaterialTheme.typography.titleMedium)
                }

                if (previewPublicView && !profile.privacySharePersonalitySummary) {
                    Text(
                        text = "Private by default. Your Big Five self-ratings, boundaries, and personal reflections are hidden from public view.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Openness ${profile.bigFiveOpenness}/5 • Conscientiousness ${profile.bigFiveConscientiousness}/5 • Extraversion ${profile.bigFiveExtraversion}/5 • Agreeableness ${profile.bigFiveAgreeableness}/5 • Steadiness ${profile.bigFiveStability}/5",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    insights.take(2).forEach { insight ->
                        Text(
                            text = "• ${insight.suggestedText}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (!previewPublicView) {
                    val completedCount = profile.completedTestModules.distinct().size.coerceAtMost(5)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Personality & Values Assessment ($completedCount/5 Modules)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Explore scenario-based Big Five reflections, relationship preferences, your Top 5 ranked values, lifestyle rhythm, and your Dynamic AI Profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(
                                onClick = onOpenSelfEditor,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_personality_test_button")
                            ) {
                                Text(if (completedCount > 0) "Continue Self-Profile & Dynamic Insights" else "Start 5-Module Self-Understanding Test")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenSelfEditor,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Edit Full Profile")
                        }
                        OutlinedButton(
                            onClick = onRerunOnboarding,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Revisit Onboarding")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsView(
    profile: UserRelationshipProfile,
    plans: List<DatePlan>,
    reflections: List<RelationshipReflection>,
    registrations: List<EventRegistration>,
    relationships: List<SharedRelationship>,
    agreements: List<RelationshipAgreement>,
    eventFeedback: List<EventFeedback>,
    isSaving: Boolean,
    onSaveProfile: (UserRelationshipProfile) -> Unit,
    onBuildExportJson: () -> String,
    onDeleteAllData: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val exportScope = rememberCoroutineScope()
    var exportedPreview by remember { mutableStateOf<String?>(null) }
    var showDeleteDataDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val metricsSummary = remember(
        profile,
        relationships,
        agreements,
        plans,
        reflections,
        registrations,
        eventFeedback
    ) {
        SuccessMetricsCalculator.calculate(
            profile = profile,
            relationships = relationships,
            agreements = agreements,
            datePlans = plans,
            reflections = reflections,
            registrations = registrations,
            eventFeedback = eventFeedback
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "SETTINGS",
                title = "Privacy, Ethics, Outcomes & Control",
                subtitle = "You control your public published profile, private questionnaire answers, notifications, export, and account deletion.",
                icon = Icons.Outlined.Settings
            )
        }

        // Privacy Controls
        item {
            WarmSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Privacy & Public Profile Controls", style = MaterialTheme.typography.titleLarge)
                }

                SettingsToggleRow(
                    title = "Publish approved profile to Discover",
                    subtitle = "Only publishes display name, photo preset, intention, interests, values, and opted-in fields. Private answers stay in privateProfiles.",
                    checked = profile.publishToDiscover,
                    testTag = "publish_discover_switch",
                    onCheckedChange = { onSaveProfile(profile.copy(publishToDiscover = it)) }
                )

                SettingsToggleRow(
                    title = "Share relationship structure publicly",
                    subtitle = "Off by default—when enabled, discloses your selected relationship structure clearly on Discover.",
                    checked = profile.shareRelationshipStructurePublicly,
                    testTag = "privacy_structure_switch",
                    onCheckedChange = {
                        onSaveProfile(profile.copy(shareRelationshipStructurePublicly = it && profile.relationshipStructure.isNotBlank()))
                    }
                )

                SettingsToggleRow(
                    title = "Show biography on public profile",
                    subtitle = "When off, your bio is omitted from publishedProfiles until you share it.",
                    checked = profile.privacyShowBioPublicly,
                    testTag = "privacy_bio_switch",
                    onCheckedChange = { onSaveProfile(profile.copy(privacyShowBioPublicly = it)) }
                )

                SettingsToggleRow(
                    title = "Share personality summary publicly",
                    subtitle = "Off by default so Big Five responses, boundaries, and goals remain strictly private.",
                    checked = profile.privacySharePersonalitySummary,
                    testTag = "privacy_personality_switch",
                    onCheckedChange = { onSaveProfile(profile.copy(privacySharePersonalitySummary = it)) }
                )
            }
        }

        // Optional Non-Inferred Research Demographics
        item {
            OptionalResearchDemographicsCard(
                profile = profile,
                onSaveProfile = onSaveProfile
            )
        }

        item { SuccessMetricsCard(summary = metricsSummary) }

        item { EthicalMonetizationCard() }

        // Notification Preferences
        item {
            WarmSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Notification Preferences", style = MaterialTheme.typography.titleLarge)
                }

                SettingsToggleRow(
                    title = "Scheduled date reminders",
                    subtitle = "Gentle reminders for upcoming real-world dates.",
                    checked = profile.notifyDateReminders,
                    testTag = "notify_dates_switch",
                    onCheckedChange = { onSaveProfile(profile.copy(notifyDateReminders = it)) }
                )

                SettingsToggleRow(
                    title = "Weekly check-in prompts",
                    subtitle = "Calm weekly reflection nudges — never spammy.",
                    checked = profile.notifyWeeklyCheckIns,
                    testTag = "notify_checkins_switch",
                    onCheckedChange = { onSaveProfile(profile.copy(notifyWeeklyCheckIns = it)) }
                )

                SettingsToggleRow(
                    title = "Local community events",
                    subtitle = "Occasional updates on nearby small-group gatherings.",
                    checked = profile.notifyCommunityEvents,
                    testTag = "notify_events_switch",
                    onCheckedChange = { onSaveProfile(profile.copy(notifyCommunityEvents = it)) }
                )
            }
        }

        // Account Pause
        item {
            WarmSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Account Pause", style = MaterialTheme.typography.titleLarge)
                }

                SettingsToggleRow(
                    title = "Pause Discovery Account",
                    subtitle = "Take a break without losing your profile, date plans, or reflections.",
                    checked = profile.accountPaused,
                    testTag = "account_pause_switch",
                    onCheckedChange = { onSaveProfile(profile.copy(accountPaused = it)) }
                )
            }
        }

        // Data Export & Deletion
        item {
            WarmSectionCard {
                Text("Data Export & Deletion", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Currently stored: 1 account & private profile, ${plans.size} date plans, ${registrations.size} event RSVPs, ${agreements.size} agreements, and ${reflections.size} reflections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        exportScope.launch {
                            exportedPreview = withContext(Dispatchers.Default) {
                                onBuildExportJson()
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_data_button")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export My Data (JSON)")
                }

                OutlinedButton(
                    onClick = { showDeleteDataDialog = true },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_data_button")
                ) {
                    Text(
                        text = "Delete All Saved Data",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = { showDeleteAccountDialog = true },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete Account")
                }

                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sign Out")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (exportedPreview != null) {
        val jsonText = exportedPreview!!
        AlertDialog(
            onDismissRequest = { exportedPreview = null },
            title = { Text("Your Exported Data") },
            text = {
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Common Ground Data", jsonText))
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Common Ground Data Export")
                            putExtra(Intent.EXTRA_TEXT, jsonText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share exported data"))
                        exportedPreview = null
                    }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy & Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { exportedPreview = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showDeleteDataDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDataDialog = false },
            title = { Text("Delete all saved data?") },
            text = { Text("This removes your profile, date plans, and reflections from Cloud Firestore. Your Google account remains signed in.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDataDialog = false
                        onDeleteAllData()
                    }
                ) {
                    Text("Delete Data", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDataDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete your account?") },
            text = { Text("This permanently deletes your saved Common Ground data and removes your app account.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    }
                ) {
                    Text("Delete Account", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionalResearchDemographicsCard(
    profile: UserRelationshipProfile,
    onSaveProfile: (UserRelationshipProfile) -> Unit
) {
    val ageBandOptions = listOf(
        "" to "Prefer not to say",
        "18–21" to "18–21",
        "22–25" to "22–25",
        "26+" to "26+"
    )
    val campusOptions = listOf(
        "" to "Prefer not to say",
        "Sunway University" to "Sunway University",
        "Sunway College / nearby" to "Sunway College / nearby",
        "Working young adult (Bandar Sunway)" to "Working young adult",
        "Community friend / other" to "Community friend"
    )

    WarmSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Optional Pilot Research Context", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = "100% optional. Never shown on Discover, never used for matching, and we never infer gender or relationship status. Demographic slices with fewer than 5 members are automatically suppressed in pilot reports.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("Optional Age Band", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ageBandOptions.forEach { (raw, label) ->
                FilterChip(
                    selected = profile.optionalAgeBand == raw,
                    onClick = { onSaveProfile(profile.copy(optionalAgeBand = raw)) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("opt_age_band_${raw.ifBlank { "none" }}")
                )
            }
        }

        Text("Optional Campus / Community Context", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            campusOptions.forEach { (raw, label) ->
                FilterChip(
                    selected = profile.optionalCampusAffiliation == raw,
                    onClick = { onSaveProfile(profile.copy(optionalCampusAffiliation = raw)) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("opt_campus_${raw.ifBlank { "none" }}")
                )
            }
        }
    }
}

