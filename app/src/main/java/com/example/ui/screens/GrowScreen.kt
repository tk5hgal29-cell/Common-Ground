package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AfterDateReflectionDraft
import com.example.model.AgreementCategory
import com.example.model.AgreementStatus
import com.example.model.CoupleQuestItem
import com.example.model.ReflectionType
import com.example.model.RelationshipAgreement
import com.example.model.RelationshipMilestoneItem
import com.example.model.RelationshipMode
import com.example.model.RelationshipReflection
import com.example.model.SharedRelationship
import com.example.model.SharedRelationshipStatus
import com.example.model.UserRelationshipProfile
import com.example.ui.components.AfterDateReflectionSection
import com.example.ui.components.CoupleQuestsSection
import com.example.ui.components.GraduationFlowCard
import com.example.ui.components.RelationshipAgreementsSection
import com.example.ui.components.RelationshipMilestonesSection
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.WarmSectionCard
import com.example.ui.components.WeeklyCheckInDialog
import com.example.viewmodel.ReflectionDraftPrefill

enum class GrowSubSection(val label: String) {
    OVERVIEW("Connected Space"),
    AGREEMENTS("Agreements"),
    AFTER_DATE("After-Date"),
    MILESTONES("Milestones"),
    CHECK_IN_QUESTS("Check-In & Quests")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrowScreen(
    profile: UserRelationshipProfile,
    currentUserId: String,
    relationships: List<SharedRelationship>,
    agreements: List<RelationshipAgreement>,
    reflections: List<RelationshipReflection>,
    datePlansCount: Int,
    prefill: ReflectionDraftPrefill?,
    isSaving: Boolean,
    onConsumePrefill: () -> Unit,
    onChangeMode: (RelationshipMode) -> Unit,
    onInviteRelationship: (partnerUid: String, partnerLabel: String) -> Unit,
    onAcceptRelationship: (relationshipId: String) -> Unit,
    onEndRelationship: (relationshipId: String) -> Unit,
    onConfirmExclusiveGraduation: (SharedRelationship) -> Unit,
    onApplyGraduationChoice: (Boolean, Boolean, RelationshipMode, String) -> Unit,
    onProposeAgreement: (SharedRelationship, AgreementCategory, String, String, Boolean) -> Unit,
    onConsentAgreement: (RelationshipAgreement) -> Unit,
    onReviseAgreement: (RelationshipAgreement, AgreementCategory, String, String, Boolean) -> Unit,
    onRevokeAgreement: (String) -> Unit,
    onOpenDatePlanner: () -> Unit,
    onOpenExportData: () -> Unit,
    onDeleteAccount: () -> Unit,
    onUpdateJourney: (
        activeRelationship: SharedRelationship?,
        milestones: List<RelationshipMilestoneItem>,
        quests: List<CoupleQuestItem>,
        message: String
    ) -> Unit,
    onSubmitAfterDate: (title: String, feelingTone: String, draft: AfterDateReflectionDraft, activeRelationship: SharedRelationship?) -> Unit,
    onSubmitWeeklyCheckIn: (
        title: String,
        feelingTone: String,
        appreciation: String,
        favoriteMoment: String,
        feltDifficult: String,
        emotionalNeeds: String,
        practicalImprovement: String,
        sharedGoal: String,
        skippedSections: List<String>,
        turnOrderNote: String,
        activeRelationship: SharedRelationship?,
        shareSummary: Boolean
    ) -> Unit,
    onDeleteReflection: (String) -> Unit
) {
    val context = LocalContext.current
    val currentMode = RelationshipMode.fromRaw(profile.mode)
    val activeRelationship = remember(relationships) {
        relationships.firstOrNull {
            SharedRelationshipStatus.fromRaw(it.status) == SharedRelationshipStatus.ACTIVE &&
                it.initiatorConsented && it.partnerConsented
        }
    }
    val pendingInvites = remember(relationships) {
        relationships.filter {
            SharedRelationshipStatus.fromRaw(it.status) == SharedRelationshipStatus.PENDING_CONSENT
        }
    }

    var selectedSection by remember { mutableStateOf(GrowSubSection.AFTER_DATE) }
    var afterDateTitlePrefill by remember { mutableStateOf("") }
    var showWeeklyCheckInDialog by remember { mutableStateOf(false) }

    var partnerUidInput by remember { mutableStateOf("") }
    var partnerLabelInput by remember { mutableStateOf("") }

    LaunchedEffect(prefill) {
        if (prefill != null) {
            selectedSection = when (prefill.type) {
                ReflectionType.AFTER_DATE -> GrowSubSection.AFTER_DATE
                ReflectionType.MILESTONE -> GrowSubSection.MILESTONES
                ReflectionType.WEEKLY_CHECKIN, ReflectionType.COUPLE_GOAL -> GrowSubSection.CHECK_IN_QUESTS
            }
            if (prefill.title.isNotBlank()) afterDateTitlePrefill = prefill.title
            onConsumePrefill()
        }
    }

    val activeMilestones = remember(activeRelationship, profile.personalMilestones) {
        activeRelationship?.parsedMilestones() ?: profile.personalMilestones
    }
    val activeQuests = remember(activeRelationship, profile.soloQuests) {
        activeRelationship?.parsedCoupleQuests() ?: profile.soloQuests
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "STAGE 5 • GROW TOGETHER",
                title = "Reflections, Milestones & Quests",
                subtitle = "Keep after-date reflections private by default, move at your own pace, and nurture calm weekly check-ins.",
                icon = Icons.Outlined.Spa
            )
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GrowSubSection.entries.forEach { section ->
                    FilterChip(
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                        label = { Text(section.label) },
                        modifier = Modifier.testTag("grow_subtab_${section.name.lowercase()}")
                    )
                }
            }
        }

        when (selectedSection) {
            GrowSubSection.OVERVIEW -> {
                item {
                    Image(
                        painter = painterResource(id = R.drawable.img_stage_growth),
                        contentDescription = "Two plants growing side by side in warm sunlight",
                        modifier = Modifier.fillMaxWidth().height(155.dp).clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                item {
                    MutualConsentSpaceCard(
                        currentUserId = currentUserId,
                        context = context,
                        activeRelationship = activeRelationship,
                        pendingInvites = pendingInvites,
                        partnerUidInput = partnerUidInput,
                        onPartnerUidChange = { partnerUidInput = it },
                        partnerLabelInput = partnerLabelInput,
                        onPartnerLabelChange = { partnerLabelInput = it },
                        isSaving = isSaving,
                        onInvite = {
                            onInviteRelationship(partnerUidInput, partnerLabelInput)
                            partnerUidInput = ""
                            partnerLabelInput = ""
                        },
                        onAccept = onAcceptRelationship,
                        onEnd = onEndRelationship
                    )
                }
                if (activeRelationship != null) {
                    item {
                        ConnectedPartnerHubCard(
                            partnerLabel = activeRelationship.partnerLabel.ifBlank { "Connected Partner" },
                            approvedAgreementsCount = agreements.count {
                                it.relationshipId == activeRelationship.relationshipId &&
                                    it.parsedStatus == AgreementStatus.APPROVED
                            },
                            weeklyCheckInsCount = reflections.count {
                                ReflectionType.fromRaw(it.reflectionType) == ReflectionType.WEEKLY_CHECKIN
                            },
                            milestonesCompleted = activeMilestones.count { it.completed },
                            milestonesTotal = activeMilestones.size,
                            questsCompleted = activeQuests.count { it.completed },
                            questsTotal = activeQuests.size,
                            datePlansCount = datePlansCount,
                            onSelectSection = { selectedSection = it },
                            onOpenDatePlanner = onOpenDatePlanner
                        )
                    }
                }
                item {
                    GraduationFlowCard(
                        profile = profile,
                        currentUserId = currentUserId,
                        activeRelationship = activeRelationship,
                        isSaving = isSaving,
                        onChangeMode = onChangeMode,
                        onConfirmExclusiveGraduation = onConfirmExclusiveGraduation,
                        onApplyGraduationChoice = onApplyGraduationChoice,
                        onEndRelationship = onEndRelationship,
                        onOpenExportData = onOpenExportData,
                        onDeleteDatingAccount = onDeleteAccount
                    )
                }
            }

            GrowSubSection.AGREEMENTS -> {
                item {
                    RelationshipAgreementsSection(
                        currentUserId = currentUserId,
                        isUserAdultConfirmed = profile.ageConfirmed18Plus,
                        activeRelationship = activeRelationship,
                        agreements = agreements,
                        isSaving = isSaving,
                        onProposeAgreement = onProposeAgreement,
                        onConsentAgreement = onConsentAgreement,
                        onReviseAgreement = onReviseAgreement,
                        onRevokeAgreement = onRevokeAgreement
                    )
                }
            }

            GrowSubSection.AFTER_DATE -> {
                item {
                    AfterDateReflectionSection(
                        initialTitle = afterDateTitlePrefill,
                        activeRelationship = activeRelationship,
                        isSaving = isSaving,
                        onSubmitAfterDate = { title, tone, draft ->
                            onSubmitAfterDate(title, tone, draft, activeRelationship)
                            afterDateTitlePrefill = ""
                        }
                    )
                }
            }

            GrowSubSection.MILESTONES -> {
                item {
                    RelationshipMilestonesSection(
                        milestones = activeMilestones,
                        isSharedSpace = activeRelationship != null,
                        isSaving = isSaving,
                        onUpdateMilestones = { updatedList, msg ->
                            onUpdateJourney(activeRelationship, updatedList, activeQuests, msg)
                        }
                    )
                }
            }

            GrowSubSection.CHECK_IN_QUESTS -> {
                item {
                    WarmSectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Weekly Relationship Check-In", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "A gentle 10–20 minute conversation with speaker/listener turns, constructive \"I\" language prompts, optional skipped questions, and a 10-minute pause option anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Button(
                            onClick = { showWeeklyCheckInDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_weekly_checkin_button")
                        ) {
                            Text("Start Calm Weekly Check-In")
                        }
                    }
                }
                item {
                    CoupleQuestsSection(
                        quests = activeQuests,
                        isSharedSpace = activeRelationship != null,
                        isSaving = isSaving,
                        onUpdateQuests = { updatedQuests, msg ->
                            onUpdateJourney(activeRelationship, activeMilestones, updatedQuests, msg)
                        }
                    )
                }
            }
        }

        item {
            Text(
                text = "Saved Reflections & Check-Ins (${reflections.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (reflections.isEmpty()) {
            item {
                WarmSectionCard {
                    Text("No reflections logged yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Your after-date notes and weekly check-ins stay strictly private unless you explicitly choose items to share.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(reflections, key = { it.reflectionId }) { entry ->
                ReflectionHistoryCard(
                    entry = entry,
                    currentUserId = currentUserId,
                    onDelete = { onDeleteReflection(entry.reflectionId) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showWeeklyCheckInDialog) {
        WeeklyCheckInDialog(
            activeRelationship = activeRelationship,
            onDismiss = { showWeeklyCheckInDialog = false },
            onSubmitCheckIn = { t, tone, app, fav, diff, needs, imp, goal, skipped, turn, share ->
                showWeeklyCheckInDialog = false
                onSubmitWeeklyCheckIn(t, tone, app, fav, diff, needs, imp, goal, skipped, turn, activeRelationship, share)
            }
        )
    }
}

@Composable
private fun MutualConsentSpaceCard(
    currentUserId: String,
    context: Context,
    activeRelationship: SharedRelationship?,
    pendingInvites: List<SharedRelationship>,
    partnerUidInput: String,
    onPartnerUidChange: (String) -> Unit,
    partnerLabelInput: String,
    onPartnerLabelChange: (String) -> Unit,
    isSaving: Boolean,
    onInvite: () -> Unit,
    onAccept: (String) -> Unit,
    onEnd: (String) -> Unit
) {
    WarmSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Mutual-Consent Shared Space", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = "Both partners must consent before sharing selected takeaways, milestones, or quests. Private reflection answers remain invisible to everyone else.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Your Member ID", style = MaterialTheme.typography.labelMedium)
                    Text(currentUserId, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Common Ground Member ID", currentUserId))
                    }
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Member ID", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (activeRelationship != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Active Mutual Space${if (activeRelationship.partnerLabel.isNotBlank()) " • ${activeRelationship.partnerLabel}" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Both partners consented. Choose per question or milestone what stays private vs. shared.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    OutlinedButton(
                        onClick = { onEnd(activeRelationship.relationshipId) },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("End Shared Space")
                    }
                }
            }
        } else {
            pendingInvites.forEach { invite ->
                val isIncoming = invite.partnerId == currentUserId
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isIncoming) {
                                "Incoming Shared Space Invite from ${invite.initiatorId.take(10)}..."
                            } else {
                                "Awaiting partner consent (${invite.partnerLabel.ifBlank { invite.partnerId.take(10) }})"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (isIncoming) {
                            Button(
                                onClick = { onAccept(invite.relationshipId) },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Consent & Activate Shared Space")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onEnd(invite.relationshipId) },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Withdraw Invite")
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = partnerUidInput,
                onValueChange = { onPartnerUidChange(it.trim()) },
                label = { Text("Partner Member ID") },
                placeholder = { Text("Paste your partner's Member ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = partnerLabelInput,
                onValueChange = { if (it.length <= 60) onPartnerLabelChange(it) },
                label = { Text("Partner nickname (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onInvite,
                enabled = !isSaving && partnerUidInput.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Send Mutual Consent Invite")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConnectedPartnerHubCard(
    partnerLabel: String,
    approvedAgreementsCount: Int,
    weeklyCheckInsCount: Int,
    milestonesCompleted: Int,
    milestonesTotal: Int,
    questsCompleted: Int,
    questsTotal: Int,
    datePlansCount: Int,
    onSelectSection: (GrowSubSection) -> Unit,
    onOpenDatePlanner: () -> Unit
) {
    WarmSectionCard(modifier = Modifier.testTag("connected_partner_hub_card")) {
        Text("Connected Space with $partnerLabel", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Only shared goals, activities, approved agreements, weekly check-in summaries, milestones, and date plans appear here. Private reflections, private questionnaires, exact location, and personal notes stay strictly isolated.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftPillBadge(text = "Joint Goals & Quests: $questsCompleted/$questsTotal")
            SoftPillBadge(text = "Approved Agreements: $approvedAgreementsCount")
            SoftPillBadge(text = "Weekly Check-Ins: $weeklyCheckInsCount")
            SoftPillBadge(text = "Milestones: $milestonesCompleted/$milestonesTotal")
            SoftPillBadge(text = "Date Plans: $datePlansCount")
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onSelectSection(GrowSubSection.AGREEMENTS) },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Agreements") }
            OutlinedButton(
                onClick = { onSelectSection(GrowSubSection.MILESTONES) },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Milestones") }
            OutlinedButton(
                onClick = { onSelectSection(GrowSubSection.CHECK_IN_QUESTS) },
                shape = RoundedCornerShape(12.dp)
            ) { Text("Check-Ins & Goals") }
            OutlinedButton(
                onClick = onOpenDatePlanner,
                shape = RoundedCornerShape(12.dp)
            ) { Text("Date Plans") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReflectionHistoryCard(
    entry: RelationshipReflection,
    currentUserId: String,
    onDelete: () -> Unit
) {
    val type = ReflectionType.fromRaw(entry.reflectionType)
    val answers = if (entry.sharedOnly) entry.sharedAnswers else entry.privateAnswers

    WarmSectionCard(modifier = Modifier.testTag("reflection_card_${entry.reflectionId}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoftPillBadge(text = type.label)
                    SoftPillBadge(
                        text = if (entry.sharedOnly) "Shared Summary" else "Strictly Private",
                        containerColor = if (entry.sharedOnly) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (entry.sharedOnly) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SoftPillBadge(
                        text = entry.feelingTone,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(entry.title, style = MaterialTheme.typography.titleMedium)
            }
            if (entry.userId == currentUserId) {
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry")
                }
            }
        }

        if (entry.promptResponse.isNotBlank()) {
            Text(entry.promptResponse, style = MaterialTheme.typography.bodyMedium)
        }
        answers["enjoyedMost"]?.takeIf { it.isNotBlank() }?.let {
            Text("Enjoyed most: $it", style = MaterialTheme.typography.bodySmall)
        }
        answers["surprisedBy"]?.takeIf { it.isNotBlank() }?.let {
            Text("Surprised by: $it", style = MaterialTheme.typography.bodySmall)
        }
        answers["understandBetter"]?.takeIf { it.isNotBlank() }?.let {
            Text("Want to understand better: $it", style = MaterialTheme.typography.bodySmall)
        }
        answers["favoriteMoment"]?.takeIf { it.isNotBlank() }?.let {
            Text("Favorite moment: $it", style = MaterialTheme.typography.bodySmall)
        }
        answers["feltDifficult"]?.takeIf { it.isNotBlank() }?.let {
            Text("What felt difficult: $it", style = MaterialTheme.typography.bodySmall)
        }
        answers["emotionalNeeds"]?.takeIf { it.isNotBlank() }?.let {
            Text("Emotional needs: $it", style = MaterialTheme.typography.bodySmall)
        }
        answers["practicalImprovement"]?.takeIf { it.isNotBlank() }?.let {
            Text("One practical step: $it", style = MaterialTheme.typography.bodySmall)
        }
        if (entry.appreciationNote.isNotBlank()) {
            Text(
                text = "Appreciation: ${entry.appreciationNote}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        if (entry.sharedGoal.isNotBlank()) {
            Text(
                text = "Shared goal: ${entry.sharedGoal}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
