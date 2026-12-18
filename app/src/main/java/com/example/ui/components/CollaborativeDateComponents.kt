package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BudgetTier
import com.example.model.DateActivityOption
import com.example.model.DatePlan
import com.example.model.ParticipantDateInput
import com.example.model.RelationshipJourneyCatalog
import com.example.model.SocialAtmosphere

@Composable
fun CalendarPrivacyNoticeBanner() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Privacy first: your private device calendar and exact location are never read or shared. Only what you type here is visible to your plan partner.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatePreferenceFieldsSection(
    preferredDateTime: String,
    onPreferredDateTimeChange: (String) -> Unit,
    selectedDays: List<String>,
    onToggleDay: (String) -> Unit,
    budgetTier: BudgetTier,
    onSelectBudget: (BudgetTier) -> Unit,
    selectedActivities: List<String>,
    onToggleActivity: (String) -> Unit,
    travelDistance: String,
    onSelectTravelDistance: (String) -> Unit,
    atmosphereLabel: String,
    onSelectAtmosphere: (String) -> Unit,
    foodPreferences: List<String>,
    onToggleFoodPreference: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = preferredDateTime,
            onValueChange = { if (it.length <= 60) onPreferredDateTimeChange(it) },
            label = { Text("Preferred date & time") },
            placeholder = { Text("e.g., Sat • 2:30 PM or Weekends") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("plan_date_input")
        )

        Text("Available days", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelationshipJourneyCatalog.availableDays.forEach { day ->
                FilterChip(
                    selected = day in selectedDays,
                    onClick = { onToggleDay(day) },
                    label = { Text(day) },
                    modifier = Modifier.testTag("plan_day_chip_${day.lowercase()}")
                )
            }
        }

        Text("Budget comfort", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BudgetTier.entries.forEach { tier ->
                FilterChip(
                    selected = budgetTier == tier,
                    onClick = { onSelectBudget(tier) },
                    label = { Text("${tier.label} (${tier.badge})") },
                    modifier = Modifier.testTag("budget_chip_${tier.name.lowercase()}")
                )
            }
        }

        Text("Preferred activities", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelationshipJourneyCatalog.dateActivityTags.forEach { tag ->
                FilterChip(
                    selected = tag in selectedActivities,
                    onClick = { onToggleActivity(tag) },
                    label = { Text(tag) }
                )
            }
        }

        Text("Travel distance comfort", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelationshipJourneyCatalog.travelDistanceOptions.forEach { dist ->
                FilterChip(
                    selected = travelDistance == dist,
                    onClick = { onSelectTravelDistance(dist) },
                    label = { Text(dist) }
                )
            }
        }

        Text("Preferred atmosphere", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SocialAtmosphere.entries.forEach { atm ->
                FilterChip(
                    selected = atmosphereLabel == atm.label,
                    onClick = { onSelectAtmosphere(atm.label) },
                    label = { Text(atm.label) }
                )
            }
        }

        Text("Food & drink preferences", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelationshipJourneyCatalog.foodPreferenceOptions.forEach { food ->
                FilterChip(
                    selected = food in foodPreferences,
                    onClick = { onToggleFoodPreference(food) },
                    label = { Text(food) }
                )
            }
        }
    }
}

@Composable
fun VotingOptionRow(
    option: DateActivityOption,
    currentUserId: String,
    isLeadingOrSelected: Boolean,
    enabled: Boolean,
    onVote: () -> Unit
) {
    val myVote = currentUserId in option.votes
    val budget = BudgetTier.fromRaw(option.budgetTier)
    Surface(
        color = if (isLeadingOrSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = option.title,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = buildString {
                        if (option.venueHint.isNotBlank()) append("${option.venueHint} • ")
                        append("${budget.label} • ${option.votes.size} vote${if (option.votes.size == 1) "" else "s"}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onVote,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("vote_option_${option.id}")
            ) {
                Icon(
                    imageVector = if (myVote) Icons.Rounded.Check else Icons.Rounded.ThumbUp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (myVote) "Voted" else "Vote")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubmitPreferencesDialog(
    plan: DatePlan,
    initialInput: ParticipantDateInput?,
    onDismiss: () -> Unit,
    onSubmit: (ParticipantDateInput) -> Unit
) {
    var preferredDateTime by remember { mutableStateOf(initialInput?.preferredDateTime ?: plan.dateTime) }
    var selectedDays by remember { mutableStateOf(initialInput?.availableDays ?: listOf("Sat")) }
    var budgetTier by remember { mutableStateOf(BudgetTier.fromRaw(initialInput?.budget ?: plan.budget)) }
    var selectedActivities by remember {
        mutableStateOf(initialInput?.preferredActivities ?: listOf("Cafe visits"))
    }
    var travelDistance by remember {
        mutableStateOf(initialInput?.travelDistance ?: RelationshipJourneyCatalog.travelDistanceOptions[1])
    }
    var atmosphere by remember {
        mutableStateOf(initialInput?.preferredAtmosphere ?: SocialAtmosphere.QUIET_COZY.label)
    }
    var foodPrefs by remember { mutableStateOf(initialInput?.foodPreferences ?: emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Your Date Preferences") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CalendarPrivacyNoticeBanner()
                DatePreferenceFieldsSection(
                    preferredDateTime = preferredDateTime,
                    onPreferredDateTimeChange = { preferredDateTime = it },
                    selectedDays = selectedDays,
                    onToggleDay = { d ->
                        selectedDays = if (d in selectedDays) selectedDays - d else (selectedDays + d).take(7)
                    },
                    budgetTier = budgetTier,
                    onSelectBudget = { budgetTier = it },
                    selectedActivities = selectedActivities,
                    onToggleActivity = { a ->
                        selectedActivities = if (a in selectedActivities) selectedActivities - a else (selectedActivities + a).take(8)
                    },
                    travelDistance = travelDistance,
                    onSelectTravelDistance = { travelDistance = it },
                    atmosphereLabel = atmosphere,
                    onSelectAtmosphere = { atmosphere = it },
                    foodPreferences = foodPrefs,
                    onToggleFoodPreference = { f ->
                        foodPrefs = if (f in foodPrefs) foodPrefs - f else (foodPrefs + f).take(8)
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        ParticipantDateInput(
                            preferredDateTime = preferredDateTime.ifBlank { "Flexible" },
                            availableDays = selectedDays,
                            budget = budgetTier.name,
                            preferredActivities = selectedActivities,
                            travelDistance = travelDistance,
                            preferredAtmosphere = atmosphere,
                            foodPreferences = foodPrefs
                        )
                    )
                }
            ) {
                Text("Save My Preferences")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ProposeOptionDialog(
    onDismiss: () -> Unit,
    onPropose: (title: String, venueHint: String, budgetTier: BudgetTier) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var venueHint by remember { mutableStateOf("") }
    var budgetTier by remember { mutableStateOf(BudgetTier.LOW) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Suggest an Activity Option") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Both of you can vote on options before confirming.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Activity idea") },
                    placeholder = { Text("e.g., Cooking class or Cafe board games") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("propose_option_title_input")
                )
                OutlinedTextField(
                    value = venueHint,
                    onValueChange = { if (it.length <= 100) venueHint = it },
                    label = { Text("Suggested public venue") },
                    placeholder = { Text("e.g., Sunway Pyramid Cafe or Public Park") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BudgetTier.entries.forEach { tier ->
                        FilterChip(
                            selected = budgetTier == tier,
                            onClick = { budgetTier = tier },
                            label = { Text(tier.badge) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPropose(title, venueHint, budgetTier) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_propose_option_button")
            ) {
                Icon(Icons.Rounded.HowToVote, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add for Voting")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ChangeDatePlanDialog(
    plan: DatePlan,
    onDismiss: () -> Unit,
    onSaveChanges: (dateTime: String, location: String, activity: String, notes: String, changeNote: String) -> Unit
) {
    var dateTime by remember { mutableStateOf(plan.dateTime) }
    var location by remember { mutableStateOf(plan.location) }
    var activity by remember { mutableStateOf(plan.primaryActivityTitle) }
    var notes by remember { mutableStateOf(plan.notes) }
    var changeNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Plans Together") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = activity,
                    onValueChange = { if (it.length <= 100) activity = it },
                    label = { Text("Selected activity") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 100) location = it },
                    label = { Text("Public venue") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateTime,
                    onValueChange = { if (it.length <= 60) dateTime = it },
                    label = { Text("Date & time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 400) notes = it },
                    label = { Text("Comfort & meetup notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = changeNote,
                    onValueChange = { if (it.length <= 300) changeNote = it },
                    label = { Text("Brief note about this change") },
                    placeholder = { Text("e.g., Moving to Sunday afternoon so we aren't rushed") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveChanges(dateTime, location, activity, notes, changeNote) }
            ) {
                Text("Update Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep As Is") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RespectfulCancelDialog(
    partnerName: String,
    onDismiss: () -> Unit,
    onConfirmCancel: (reason: String) -> Unit
) {
    val quickTemplates = listOf(
        "Schedule got hectic this week — could we reschedule for another day?",
        "Thank you for planning together, though I feel we may not be the right match right now.",
        "I need a bit of rest this weekend and would appreciate rain-checking."
    )
    var note by remember { mutableStateOf(quickTemplates.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cancel Respectfully") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cancelling kindly respects $partnerName's time and leaves space for honest communication.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTemplates.forEachIndexed { idx, tpl ->
                        FilterChip(
                            selected = note == tpl,
                            onClick = { note = tpl },
                            label = {
                                Text(
                                    when (idx) {
                                        0 -> "Reschedule warmly"
                                        1 -> "Kind honesty"
                                        else -> "Need rest"
                                    }
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 300) note = it },
                    label = { Text("Respectful note to $partnerName") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("cancel_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCancel(note) },
                modifier = Modifier.testTag("confirm_respectful_cancel_button")
            ) {
                Text("Cancel Plan Kindly")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Go Back") }
        }
    )
}
