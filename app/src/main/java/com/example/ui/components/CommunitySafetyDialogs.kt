package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SampleCommunityData
import com.example.model.AttendanceStatus
import com.example.model.BudgetTier
import com.example.model.CommunityActivityType
import com.example.model.CommunityEvent
import com.example.model.CommunityRegion
import com.example.model.EventDateWindow
import com.example.model.EventFriendInvite
import com.example.model.HostRole
import com.example.model.SafetyBlock
import com.example.model.SafetyTargetType
import com.example.model.SocialAtmosphere

@Composable
fun EmergencySafetySheetDialog(
    activeRegion: CommunityRegion,
    safetyBlocks: List<SafetyBlock>,
    onUnblockUser: (String) -> Unit,
    onOpenGeneralReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.LocalPolice, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text("Safety & Emergency Info")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Malaysia Emergency Services",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = activeRegion.emergencyGuidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:999")))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dial_999_button")
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call 999")
                            }
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dial_112_button")
                            ) {
                                Text("Call 112")
                            }
                        }
                    }
                }

                Text("Community Safety Guidelines", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "• All gatherings take place in well-lit public venues around ${activeRegion.name}.\n" +
                        "• Early pilot groups are kept small (4–6 spots) with both a Host and Co-Host.\n" +
                        "• Check in on arrival and check out when leaving — no real-time GPS location is ever shared publicly.\n" +
                        "• Leave any gathering immediately if you feel uncomfortable, and reach out to campus security or a trusted friend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                var checkInNote by remember {
                    mutableStateOf("Meeting at a public spot in ${activeRegion.name}. I'll message you when I'm home safely.")
                }
                HorizontalDivider()
                Text("Trusted Friend Check-In", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Share your meetup venue with a trusted friend using your phone's share menu. Common Ground never uploads your live GPS or stores third-party contacts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = checkInNote,
                    onValueChange = { if (it.length <= 240) checkInNote = it },
                    label = { Text("Public venue & expected check-in time") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Common Ground Safety Check-In")
                            putExtra(Intent.EXTRA_TEXT, checkInNote)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Send Check-In to Trusted Friend"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("share_friend_checkin_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Check-In Note with Friend")
                }

                HorizontalDivider()

                Text("Blocked Members (${safetyBlocks.size})", style = MaterialTheme.typography.titleSmall)
                if (safetyBlocks.isEmpty()) {
                    Text(
                        text = "You have not blocked anyone. Blocking a member immediately hides their events and profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    safetyBlocks.forEach { block ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(block.blockedLabel.ifBlank { "Blocked member" }, style = MaterialTheme.typography.labelLarge)
                                if (block.reason.isNotBlank()) {
                                    Text(block.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            TextButton(
                                onClick = { onUnblockUser(block.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Unblock")
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenGeneralReport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_general_safety_report")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Report a Safety Concern")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SafetyReportDialog(
    targetType: SafetyTargetType,
    targetId: String,
    targetLabel: String,
    isSaving: Boolean,
    onSubmit: (reason: String, details: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedReason by remember { mutableStateOf(SampleCommunityData.safetyReportReasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report ${targetType.label}") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Reporting: $targetLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SampleCommunityData.safetyReportReasons.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) }
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 500) details = it },
                    label = { Text("Additional details (private to safety moderators)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                enabled = !isSaving,
                modifier = Modifier.testTag("submit_safety_report_button")
            ) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventProposalDialog(
    activeRegion: CommunityRegion,
    callerRole: HostRole,
    hostDisplayName: String,
    isSaving: Boolean,
    onSubmit: (
        title: String,
        description: String,
        location: String,
        venueId: String,
        activityType: CommunityActivityType,
        date: String,
        dateWindow: EventDateWindow,
        capacity: Int,
        coHostId: String,
        coHostName: String,
        costLabel: String,
        budgetTier: BudgetTier,
        atmosphere: SocialAtmosphere,
        distanceKm: Double,
        safetyInformation: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val regionVenues = remember(activeRegion.regionId) {
        SampleCommunityData.sampleVenues.filter { it.regionId == activeRegion.regionId }
    }
    val initialVenue = regionVenues.firstOrNull()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedVenueId by remember { mutableStateOf(initialVenue?.id.orEmpty()) }
    var location by remember { mutableStateOf(initialVenue?.name ?: "Sunway University Campus Hub") }
    var activityType by remember { mutableStateOf(CommunityActivityType.CAFE_MEETUP) }
    var dateText by remember { mutableStateOf("Sat • 2:30 PM") }
    var dateWindow by remember { mutableStateOf(EventDateWindow.WEEKEND) }
    var capacity by remember { mutableIntStateOf(5) }
    var coHostId by remember { mutableStateOf("") }
    var coHostName by remember { mutableStateOf("") }
    var budgetTier by remember { mutableStateOf(BudgetTier.FREE) }
    var costLabel by remember { mutableStateOf("Free (RM 0)") }
    var atmosphere by remember { mutableStateOf(SocialAtmosphere.QUIET_COZY) }
    var safetyInfo by remember {
        mutableStateOf("Public daytime venue in ${activeRegion.name}, Host + Co-Host present, Buddy Mode welcomed.")
    }

    val canDirectPublish = callerRole == HostRole.PLATFORM_ADMIN || callerRole == HostRole.VERIFIED_HOST
    val maxAllowedCapacity = if (canDirectPublish) 12 else 6

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (canDirectPublish) "Publish Community Event" else "Propose Community Event")
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (canDirectPublish) {
                            "Role: ${callerRole.label} — your event publishes directly to ${activeRegion.name} (Host + Co-Host + public venue required)."
                        } else {
                            "Role: Regular Member — pilot proposals target 4–6 participants and require moderator approval before becoming public."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Event title") },
                    placeholder = { Text("e.g., Sunway Co-op Board Games & Teh Tarik") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("proposal_title_input")
                )

                Text("Activity Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CommunityActivityType.entries.forEach { type ->
                        FilterChip(
                            selected = activityType == type,
                            onClick = { activityType = type },
                            label = { Text(type.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 500) description = it },
                    label = { Text("What will the group do?") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("proposal_description_input")
                )

                if (regionVenues.isNotEmpty()) {
                    Text("Suggested Public Venues (${activeRegion.name})", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        regionVenues.take(4).forEach { v ->
                            FilterChip(
                                selected = selectedVenueId == v.id,
                                onClick = {
                                    selectedVenueId = v.id
                                    location = v.name
                                },
                                label = { Text(v.name.substringBefore(" (")) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 120) location = it },
                    label = { Text("Public meeting location (required)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dateText,
                    onValueChange = { if (it.length <= 60) dateText = it },
                    label = { Text("Date & time") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Schedule Window & Atmosphere", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventDateWindow.entries.filter { it != EventDateWindow.ANY }.forEach { w ->
                        FilterChip(selected = dateWindow == w, onClick = { dateWindow = w }, label = { Text(w.label) })
                    }
                    SocialAtmosphere.entries.forEach { atm ->
                        FilterChip(selected = atmosphere == atm, onClick = { atmosphere = atm }, label = { Text(atm.label) })
                    }
                }

                Text("Group Size Target: $capacity participants (4–$maxAllowedCapacity)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (4..maxAllowedCapacity step 1).filter { it in listOf(4, 5, 6, 8, 10, 12) }.forEach { cap ->
                        FilterChip(
                            selected = capacity == cap,
                            onClick = { capacity = cap },
                            label = { Text("$cap spots") }
                        )
                    }
                }

                Text("Budget & Cost", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BudgetTier.entries.forEach { tier ->
                        FilterChip(
                            selected = budgetTier == tier,
                            onClick = {
                                budgetTier = tier
                                costLabel = when (tier) {
                                    BudgetTier.FREE -> "Free (RM 0)"
                                    BudgetTier.LOW -> "Low (~RM 15)"
                                    BudgetTier.MODERATE -> "Moderate (~RM 35)"
                                }
                            },
                            label = { Text(tier.badge) }
                        )
                    }
                }
                OutlinedTextField(
                    value = costLabel,
                    onValueChange = { if (it.length <= 40) costLabel = it },
                    label = { Text("Estimated cost label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = coHostName,
                    onValueChange = { if (it.length <= 60) coHostName = it },
                    label = { Text("Co-Host Name (2 hosts required for safety)") },
                    placeholder = { Text("e.g., Mei Ling (Campus Co-Host)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = coHostId,
                    onValueChange = { if (it.length <= 128) coHostId = it },
                    label = { Text("Co-Host Member ID (optional; assigned if pending)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = safetyInfo,
                    onValueChange = { if (it.length <= 300) safetyInfo = it },
                    label = { Text("Safety guidelines (required)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val dist = regionVenues.firstOrNull { it.id == selectedVenueId }?.distanceKm ?: 0.5
                    onSubmit(
                        title,
                        description,
                        location,
                        selectedVenueId,
                        activityType,
                        dateText,
                        dateWindow,
                        capacity.coerceIn(4, maxAllowedCapacity),
                        coHostId,
                        coHostName,
                        costLabel,
                        budgetTier,
                        atmosphere,
                        dist,
                        safetyInfo
                    )
                },
                enabled = !isSaving && title.isNotBlank() && description.isNotBlank(),
                modifier = Modifier.testTag("submit_event_proposal_button")
            ) {
                Text(if (canDirectPublish) "Publish Now" else "Submit Proposal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun BringAFriendDialog(
    targetEvent: CommunityEvent?,
    lastCreatedInvite: EventFriendInvite?,
    isSaving: Boolean,
    onCreateInvite: (CommunityEvent, String) -> Unit,
    onRedeemInvite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var friendHint by remember { mutableStateOf("") }
    var codeToRedeem by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Bring a Friend")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Independent Account & Privacy: Each friend signs in with their own Google account, accepts their own privacy settings, and registers separately. Inviting a friend never shares your private chats or dating profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                if (targetEvent != null) {
                    Text(
                        text = "Invite a friend to: ${targetEvent.title}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = friendHint,
                        onValueChange = { if (it.length <= 60) friendHint = it },
                        label = { Text("Friend's first name (optional note)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onCreateInvite(targetEvent, friendHint) },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("generate_friend_invite_button")
                    ) {
                        Text("Generate Friend Invite Code")
                    }

                    if (lastCreatedInvite != null && lastCreatedInvite.eventId == targetEvent.eventId) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Invite Code: ${lastCreatedInvite.inviteCode}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                OutlinedButton(
                                    onClick = {
                                        val shareText = "Join me at '${lastCreatedInvite.eventTitle}' on Common Ground (${lastCreatedInvite.regionId})! " +
                                            "Sign in with your own Common Ground account and enter invite code ${lastCreatedInvite.inviteCode} under Community Events -> Bring a Friend."
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share Event Invite"))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share via Android Sharesheet")
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                }

                Text("Have an invite code from a friend?", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = codeToRedeem,
                    onValueChange = { if (it.length <= 32) codeToRedeem = it.uppercase() },
                    label = { Text("Enter invite code (e.g. CG_1A2B3C4D)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("redeem_invite_code_input")
                )
                OutlinedButton(
                    onClick = { onRedeemInvite(codeToRedeem) },
                    enabled = !isSaving && codeToRedeem.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("redeem_invite_code_button")
                ) {
                    Text("Register Independently with Code")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OptInFeedbackDialog(
    event: CommunityEvent,
    isSaving: Boolean,
    onSubmit: (
        attendanceOutcome: AttendanceStatus,
        rating: Int,
        interestedFuture: Boolean,
        wouldMeetAgain: Boolean,
        note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var optedIn by remember { mutableStateOf(true) }
    var outcome by remember { mutableStateOf(AttendanceStatus.ATTENDED) }
    var rating by remember { mutableIntStateOf(4) }
    var interestedFuture by remember { mutableStateOf(true) }
    var wouldMeetAgain by remember { mutableStateOf(true) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Opt-In Event Reflection") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${event.title} • ${event.location}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Your individual answers stay private and are never shown to hosts or peers. Only anonymized aggregate counts are displayed after 5+ reflections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Opt in to contribute anonymized stats", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = optedIn, onCheckedChange = { optedIn = it })
                }

                Text("Attendance Outcome", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AttendanceStatus.ATTENDED to "Attended",
                        AttendanceStatus.NO_SHOW to "Couldn't Make It"
                    ).forEach { (status, label) ->
                        FilterChip(
                            selected = outcome == status,
                            onClick = { outcome = status },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Overall Experience ($rating / 5)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "Rate $star stars",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Interested in future events like this?", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = interestedFuture, onCheckedChange = { interestedFuture = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Open to meeting people from this group again?", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = wouldMeetAgain, onCheckedChange = { wouldMeetAgain = it })
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 400) note = it },
                    label = { Text("Private reflection note (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(outcome, rating, interestedFuture, wouldMeetAgain, note) },
                enabled = !isSaving && optedIn,
                modifier = Modifier.testTag("submit_opt_in_feedback_button")
            ) {
                Text("Save Reflection")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
