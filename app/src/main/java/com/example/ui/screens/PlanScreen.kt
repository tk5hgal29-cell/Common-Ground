package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.DateSuggestionEngine
import com.example.data.SampleCommunityData
import com.example.model.BudgetTier
import com.example.model.DateActivityOption
import com.example.model.DatePlan
import com.example.model.ParticipantDateInput
import com.example.model.PlanStatus
import com.example.model.PublishedProfile
import com.example.model.RelationshipJourneyCatalog
import com.example.model.SafetyBlock
import com.example.model.SharedRelationship
import com.example.model.SocialAtmosphere
import com.example.model.UserRelationshipProfile
import com.example.ui.components.CalendarPrivacyNoticeBanner
import com.example.ui.components.ChangeDatePlanDialog
import com.example.ui.components.DatePreferenceFieldsSection
import com.example.ui.components.ProposeOptionDialog
import com.example.ui.components.RespectfulCancelDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.SubmitPreferencesDialog
import com.example.ui.components.VotingOptionRow
import com.example.ui.components.WarmSectionCard
import com.example.viewmodel.DateDraftPrefill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(
    currentUserId: String,
    profile: UserRelationshipProfile,
    publishedPeers: List<PublishedProfile>,
    relationships: List<SharedRelationship>,
    safetyBlocks: List<SafetyBlock> = emptyList(),
    plans: List<DatePlan>,
    prefill: DateDraftPrefill?,
    isSaving: Boolean,
    onConsumePrefill: () -> Unit,
    onCreatePlan: (
        partnerName: String,
        partnerUid: String?,
        activityTitle: String,
        location: String,
        venueCategory: String,
        budgetTier: BudgetTier,
        dateTime: String,
        notes: String,
        buddyModeFriendly: Boolean,
        myInput: ParticipantDateInput,
        partnerInterests: List<String>
    ) -> Unit,
    onSubmitMyDateInput: (planId: String, input: ParticipantDateInput) -> Unit,
    onProposeOption: (planId: String, existingOptions: List<DateActivityOption>, title: String, venueHint: String, budgetTier: BudgetTier) -> Unit,
    onVoteOption: (planId: String, existingOptions: List<DateActivityOption>, optionId: String) -> Unit,
    onConfirmOrModifyPlan: (planId: String, dateTime: String, location: String, proposedActivities: List<String>, notes: String, changeNote: String, status: PlanStatus, selectedOptionId: String) -> Unit,
    onCancelRespectfully: (plan: DatePlan, reason: String) -> Unit,
    onDeletePlan: (planId: String) -> Unit,
    onReflectOnPlan: (DatePlan) -> Unit
) {
    var partnerName by remember { mutableStateOf("") }
    var partnerUid by remember { mutableStateOf<String?>(null) }
    var partnerInterests by remember { mutableStateOf<List<String>>(emptyList()) }
    var activityTitle by remember { mutableStateOf("") }
    var venueName by remember { mutableStateOf(SampleCommunityData.sampleVenues.first().name) }
    var venueCategory by remember { mutableStateOf("Cafe") }
    var budgetTier by remember { mutableStateOf(BudgetTier.LOW) }
    var preferredDateTime by remember { mutableStateOf("Sat • 2:30 PM") }
    var availableDays by remember { mutableStateOf(listOf("Sat", "Sun")) }
    var preferredActivities by remember { mutableStateOf(listOf("Nature walks", "Cafe visits")) }
    var travelDistance by remember { mutableStateOf(RelationshipJourneyCatalog.travelDistanceOptions[1]) }
    var atmosphereLabel by remember { mutableStateOf(SocialAtmosphere.QUIET_COZY.label) }
    var foodPrefs by remember { mutableStateOf(listOf("Coffee & pastries")) }
    var notes by remember { mutableStateOf("") }
    var buddyModeFriendly by remember { mutableStateOf(false) }

    LaunchedEffect(prefill) {
        if (prefill != null) {
            if (prefill.partnerName.isNotBlank()) partnerName = prefill.partnerName
            partnerUid = prefill.partnerUid
            if (prefill.activityTitle.isNotBlank()) activityTitle = prefill.activityTitle
            if (prefill.venueName.isNotBlank()) venueName = prefill.venueName
            venueCategory = prefill.venueCategory
            budgetTier = prefill.budgetTier
            buddyModeFriendly = prefill.buddyModeFriendly
            onConsumePrefill()
        }
    }

    val liveDraftInput = remember(
        currentUserId, preferredDateTime, availableDays, budgetTier,
        preferredActivities, travelDistance, atmosphereLabel, foodPrefs
    ) {
        ParticipantDateInput(
            userId = currentUserId,
            preferredDateTime = preferredDateTime,
            availableDays = availableDays,
            budget = budgetTier.name,
            preferredActivities = preferredActivities,
            travelDistance = travelDistance,
            preferredAtmosphere = atmosphereLabel,
            foodPreferences = foodPrefs
        )
    }

    val suggestedActivities = remember(profile, liveDraftInput, partnerInterests) {
        DateSuggestionEngine.suggestSharedActivities(
            myProfile = profile,
            myInput = liveDraftInput,
            partnerInput = null,
            partnerInterests = partnerInterests
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "STAGE 4 • EXPERIENCE TOGETHER",
                title = "Collaborative Date Planner",
                subtitle = "Plan calm, real-world dates together—vote on ideas, swap preferences, and confirm at your own pace.",
                icon = Icons.Outlined.CalendarToday
            )
        }

        item { CalendarPrivacyNoticeBanner() }

        item {
            WarmSectionCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Suggested Shared Activities",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "Matched from your interests & partner cues—tap any idea to prefill your plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                suggestedActivities.forEach { idea ->
                    Surface(
                        color = if (activityTitle == idea.title) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(idea.title, style = MaterialTheme.typography.titleSmall)
                                TextButton(
                                    onClick = {
                                        activityTitle = idea.title
                                        venueName = idea.defaultVenueHint
                                        venueCategory = idea.category
                                        budgetTier = idea.budgetTier
                                    }
                                ) {
                                    Text(if (activityTitle == idea.title) "Selected" else "Use Idea")
                                }
                            }
                            Text(
                                text = "${idea.defaultVenueHint} • ${idea.budgetTier.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = idea.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            WarmSectionCard {
                Text("Propose a Shared Date Plan", style = MaterialTheme.typography.titleLarge)

                val blockedIds = remember(safetyBlocks) { safetyBlocks.map { it.blockedUserId }.toSet() }
                val visibleRelationships = remember(relationships, blockedIds) {
                    relationships.filter { rel -> rel.memberIds.none { it in blockedIds } }
                }
                val visiblePeers = remember(publishedPeers, blockedIds) {
                    publishedPeers.filterNot { it.userId in blockedIds }
                }

                if (visiblePeers.isNotEmpty() || visibleRelationships.isNotEmpty()) {
                    Text(
                        text = "Connected Members & Active Peers",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        visibleRelationships.forEach { rel ->
                            val otherId = rel.memberIds.firstOrNull { it != currentUserId }
                            val label = rel.partnerLabel.ifBlank { "Consented Partner" }
                            if (otherId != null) {
                                FilterChip(
                                    selected = partnerUid == otherId,
                                    onClick = {
                                        partnerName = label
                                        partnerUid = otherId
                                        partnerInterests = emptyList()
                                    },
                                    label = { Text("$label (Space)") }
                                )
                            }
                        }
                        visiblePeers.forEach { peer ->
                            FilterChip(
                                selected = partnerUid == peer.userId,
                                onClick = {
                                    partnerName = peer.publicDisplayName
                                    partnerUid = peer.userId
                                    partnerInterests = peer.interests
                                },
                                label = { Text(peer.publicDisplayName) }
                            )
                        }
                    }
                }

                Text(
                    text = "Or pick a sample companion / enter details",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SampleCommunityData.sampleMatches.forEach { match ->
                        FilterChip(
                            selected = partnerName == match.name && partnerUid == null,
                            onClick = {
                                partnerName = match.name
                                partnerUid = null
                                partnerInterests = match.interests + match.preferredActivities
                            },
                            label = { Text(match.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = partnerName,
                    onValueChange = { if (it.length <= 60) partnerName = it },
                    label = { Text("Who are you planning with?") },
                    placeholder = { Text("e.g., Maya or Aina") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plan_partner_input")
                )

                OutlinedTextField(
                    value = partnerUid.orEmpty(),
                    onValueChange = { partnerUid = it.trim().ifBlank { null } },
                    label = { Text("Partner Member ID (optional for real-time sync)") },
                    placeholder = { Text("Paste their Member ID so they can vote & edit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = activityTitle,
                    onValueChange = { if (it.length <= 100) activityTitle = it },
                    label = { Text("Initial activity option") },
                    placeholder = { Text("e.g., Botanical walk & tea") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plan_activity_input")
                )

                OutlinedTextField(
                    value = venueName,
                    onValueChange = { if (it.length <= 100) venueName = it },
                    label = { Text("Public meeting venue") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("plan_venue_input")
                )

                DatePreferenceFieldsSection(
                    preferredDateTime = preferredDateTime,
                    onPreferredDateTimeChange = { preferredDateTime = it },
                    selectedDays = availableDays,
                    onToggleDay = { d ->
                        availableDays = if (d in availableDays) availableDays - d else (availableDays + d).take(7)
                    },
                    budgetTier = budgetTier,
                    onSelectBudget = { budgetTier = it },
                    selectedActivities = preferredActivities,
                    onToggleActivity = { a ->
                        preferredActivities = if (a in preferredActivities) preferredActivities - a else (preferredActivities + a).take(8)
                    },
                    travelDistance = travelDistance,
                    onSelectTravelDistance = { travelDistance = it },
                    atmosphereLabel = atmosphereLabel,
                    onSelectAtmosphere = { atmosphereLabel = it },
                    foodPreferences = foodPrefs,
                    onToggleFoodPreference = { f ->
                        foodPrefs = if (f in foodPrefs) foodPrefs - f else (foodPrefs + f).take(8)
                    }
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 400) notes = it },
                    label = { Text("Comfort & meeting notes (optional)") },
                    placeholder = { Text("e.g., Daytime meetup at main entrance, ~75 mins") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Buddy Mode / bring-a-friend friendly", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Makes first meetups extra safe and relaxed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = buddyModeFriendly,
                        onCheckedChange = { buddyModeFriendly = it },
                        modifier = Modifier.testTag("plan_buddy_switch")
                    )
                }

                Button(
                    onClick = {
                        onCreatePlan(
                            partnerName,
                            partnerUid,
                            activityTitle,
                            venueName,
                            venueCategory,
                            budgetTier,
                            preferredDateTime,
                            notes,
                            buddyModeFriendly,
                            liveDraftInput,
                            partnerInterests
                        )
                        partnerName = ""
                        partnerUid = null
                        activityTitle = ""
                        notes = ""
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_date_plan_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isSaving) "Proposing..." else "Create Shared Date Plan")
                }
            }
        }

        item {
            Text(
                text = "Your Date Plans (${plans.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (plans.isEmpty()) {
            item {
                WarmSectionCard {
                    Text("No dates planned yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Pick a shared-interest suggestion above or a venue from Explore to draft a collaborative date plan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(plans, key = { it.planId }) { plan ->
                CollaborativeDatePlanCard(
                    currentUserId = currentUserId,
                    profile = profile,
                    plan = plan,
                    isSaving = isSaving,
                    onSubmitInput = { input -> onSubmitMyDateInput(plan.planId, input) },
                    onProposeOption = { title, venue, budget ->
                        onProposeOption(plan.planId, plan.parsedProposedOptions(), title, venue, budget)
                    },
                    onVoteOption = { optId ->
                        onVoteOption(plan.planId, plan.parsedProposedOptions(), optId)
                    },
                    onConfirmOrModify = { dt, loc, acts, planNotes, changeNote, nextStatus, selId ->
                        onConfirmOrModifyPlan(plan.planId, dt, loc, acts, planNotes, changeNote, nextStatus, selId)
                    },
                    onCancelRespectfully = { reason -> onCancelRespectfully(plan, reason) },
                    onDelete = { onDeletePlan(plan.planId) },
                    onReflect = { onReflectOnPlan(plan) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollaborativeDatePlanCard(
    currentUserId: String,
    profile: UserRelationshipProfile,
    plan: DatePlan,
    isSaving: Boolean,
    onSubmitInput: (ParticipantDateInput) -> Unit,
    onProposeOption: (title: String, venueHint: String, budgetTier: BudgetTier) -> Unit,
    onVoteOption: (optionId: String) -> Unit,
    onConfirmOrModify: (dateTime: String, location: String, proposedActivities: List<String>, notes: String, changeNote: String, status: PlanStatus, selectedOptionId: String) -> Unit,
    onCancelRespectfully: (reason: String) -> Unit,
    onDelete: () -> Unit,
    onReflect: () -> Unit
) {
    val status = PlanStatus.fromRaw(plan.confirmationStatus)
    val budget = BudgetTier.fromRaw(plan.budget)
    val inputsMap = remember(plan.participantInputs) { plan.parsedParticipantInputs() }
    val myInput = inputsMap[currentUserId]
    val partnerInput = inputsMap.entries.firstOrNull { it.key != currentUserId }?.value
    val overlappingDays = remember(myInput, partnerInput) {
        DateSuggestionEngine.findOverlappingDays(myInput, partnerInput)
    }
    val options = remember(plan.proposedOptions) { plan.parsedProposedOptions() }
    val sharedIdeas = remember(profile, myInput, partnerInput, plan.partnerInterests) {
        DateSuggestionEngine.suggestSharedActivities(profile, myInput, partnerInput, plan.partnerInterests)
    }
    val isEditable = status != PlanStatus.COMPLETED && status != PlanStatus.CANCELLED

    var showPrefsDialog by remember { mutableStateOf(false) }
    var showProposeDialog by remember { mutableStateOf(false) }
    var showChangeDialog by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }

    WarmSectionCard(modifier = Modifier.testTag("date_plan_card_${plan.planId}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(plan.primaryActivityTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "With ${plan.partnerName} • ${plan.dateTime}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${plan.location} • ${budget.label} (${budget.badge})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (plan.creatorId == currentUserId) {
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete date plan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SoftPillBadge(
                text = status.label,
                containerColor = when (status) {
                    PlanStatus.CONFIRMED, PlanStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer
                    PlanStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                contentColor = when (status) {
                    PlanStatus.CONFIRMED, PlanStatus.COMPLETED -> MaterialTheme.colorScheme.onSecondaryContainer
                    PlanStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
            if (plan.buddyModeFriendly) {
                SoftPillBadge(text = "Buddy Friendly", containerColor = MaterialTheme.colorScheme.surfaceVariant)
            }
            if (overlappingDays.isNotEmpty()) {
                SoftPillBadge(
                    text = "Shared days: ${overlappingDays.joinToString(", ")}",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            }
        }

        if (inputsMap.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Preferences submitted (${inputsMap.size}/${plan.participants.size} members)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    inputsMap.forEach { (uid, inp) ->
                        val who = if (uid == currentUserId) "You" else plan.partnerName
                        Text(
                            text = "$who: ${inp.availableDays.joinToString(", ").ifBlank { inp.preferredDateTime }} • ${inp.travelDistance} • ${inp.preferredAtmosphere}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (plan.notes.isNotBlank()) {
            Text(plan.notes, style = MaterialTheme.typography.bodyMedium)
        }
        if (plan.lastChangeNote.isNotBlank() && status != PlanStatus.CANCELLED) {
            Text(
                text = "Latest update: ${plan.lastChangeNote}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (plan.cancellationNote.isNotBlank() && status == PlanStatus.CANCELLED) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Cancellation note: ${plan.cancellationNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        if (options.isNotEmpty()) {
            Text("Activity Options & Voting", style = MaterialTheme.typography.titleSmall)
            options.forEach { opt ->
                VotingOptionRow(
                    option = opt,
                    currentUserId = currentUserId,
                    isLeadingOrSelected = opt.id == plan.selectedOptionId,
                    enabled = isEditable && !isSaving,
                    onVote = { onVoteOption(opt.id) }
                )
            }
        }

        if (isEditable) {
            Text(
                text = "Based on shared interests: ${sharedIdeas.take(3).joinToString(" • ") { it.title }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showPrefsDialog = true },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (myInput == null) "Add My Preferences" else "Edit My Preferences")
                }
                OutlinedButton(
                    onClick = { showProposeDialog = true },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("propose_activity_button_${plan.planId}")
                ) {
                    Icon(Icons.Rounded.HowToVote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Suggest Activity")
                }
                OutlinedButton(
                    onClick = { showChangeDialog = true },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Change Plans")
                }
                if (status != PlanStatus.CONFIRMED) {
                    Button(
                        onClick = {
                            val topOption = options.maxByOrNull { it.votes.size }
                            val chosenAct = topOption?.title ?: plan.primaryActivityTitle
                            val chosenLoc = topOption?.venueHint?.ifBlank { plan.location } ?: plan.location
                            onConfirmOrModify(
                                plan.dateTime,
                                chosenLoc,
                                (listOf(chosenAct) + plan.proposedActivities).distinct(),
                                plan.notes,
                                "Confirmed together",
                                PlanStatus.CONFIRMED,
                                topOption?.id ?: plan.selectedOptionId
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_date_button_${plan.planId}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Confirm Date")
                    }
                } else {
                    Button(
                        onClick = {
                            onConfirmOrModify(
                                plan.dateTime,
                                plan.location,
                                plan.proposedActivities,
                                plan.notes,
                                "Completed meetup",
                                PlanStatus.COMPLETED,
                                plan.selectedOptionId
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Mark Completed")
                    }
                }
                TextButton(
                    onClick = { showCancelDialog = true },
                    enabled = !isSaving
                ) {
                    Text("Cancel Respectfully")
                }
            }
        } else if (status == PlanStatus.COMPLETED) {
            OutlinedButton(
                onClick = onReflect,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("log_after_date_reflection_${plan.planId}")
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log After-Date Reflection")
            }
        }
    }

    if (showPrefsDialog) {
        SubmitPreferencesDialog(
            plan = plan,
            initialInput = myInput,
            onDismiss = { showPrefsDialog = false },
            onSubmit = { input ->
                showPrefsDialog = false
                onSubmitInput(input)
            }
        )
    }
    if (showProposeDialog) {
        ProposeOptionDialog(
            onDismiss = { showProposeDialog = false },
            onPropose = { title, venue, bTier ->
                showProposeDialog = false
                onProposeOption(title, venue, bTier)
            }
        )
    }
    if (showChangeDialog) {
        ChangeDatePlanDialog(
            plan = plan,
            onDismiss = { showChangeDialog = false },
            onSaveChanges = { dt, loc, act, updatedNotes, changeNote ->
                showChangeDialog = false
                onConfirmOrModify(
                    dt,
                    loc,
                    (listOf(act) + plan.proposedActivities).distinct(),
                    updatedNotes,
                    changeNote.ifBlank { "Updated schedule or venue details" },
                    PlanStatus.PROPOSED,
                    plan.selectedOptionId
                )
            }
        )
    }
    if (showCancelDialog) {
        RespectfulCancelDialog(
            partnerName = plan.partnerName,
            onDismiss = { showCancelDialog = false },
            onConfirmCancel = { reason ->
                showCancelDialog = false
                onCancelRespectfully(reason)
            }
        )
    }
}
