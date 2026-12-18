package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommunityStatsFormatter
import com.example.model.AttendanceStatus
import com.example.model.BudgetTier
import com.example.model.CheckInStatus
import com.example.model.CommunityActivityType
import com.example.model.CommunityEvent
import com.example.model.CommunityRegion
import com.example.model.EventDateWindow
import com.example.model.EventFeedback
import com.example.model.EventFriendInvite
import com.example.model.EventRegistration
import com.example.model.EventStatus
import com.example.model.HostRole
import com.example.model.RegistrationStatus
import com.example.model.SafetyBlock
import com.example.model.SafetyReport
import com.example.model.SafetyTargetType
import com.example.model.SocialAtmosphere
import com.example.model.VenueCommunityStats
import com.example.ui.components.BringAFriendDialog
import com.example.ui.components.EmergencySafetySheetDialog
import com.example.ui.components.EventProposalDialog
import com.example.ui.components.OptInFeedbackDialog
import com.example.ui.components.SafetyReportDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.StoryRingAvatar
import com.example.ui.components.WarmSectionCard
import com.example.ui.theme.VividGradients

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityEventsScreen(
    activeRegion: CommunityRegion,
    hostRole: HostRole,
    currentUserId: String,
    currentUserDisplayName: String,
    publicEvents: List<CommunityEvent>,
    myHostedEvents: List<CommunityEvent>,
    pendingApprovals: List<CommunityEvent>,
    myRegistrations: List<EventRegistration>,
    hostedRegistrations: List<EventRegistration>,
    lastCreatedInvite: EventFriendInvite?,
    safetyBlocks: List<SafetyBlock>,
    safetyReports: List<SafetyReport>,
    myFeedbacks: List<EventFeedback>,
    venueStats: List<VenueCommunityStats>,
    isSaving: Boolean,
    onSubmitOrPublishEvent: (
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
    onApproveEvent: (String) -> Unit,
    onCancelEvent: (eventId: String, reason: String) -> Unit,
    onRsvpEvent: (CommunityEvent, RegistrationStatus) -> Unit,
    onUpdateCheckIn: (eventId: String, CheckInStatus) -> Unit,
    onMarkAttendance: (registrationId: String, AttendanceStatus) -> Unit,
    onGrantVerifiedHost: (targetUid: String, displayName: String) -> Unit,
    onCreateFriendInvite: (CommunityEvent, String) -> Unit,
    onClearLastInvite: () -> Unit,
    onRedeemFriendInvite: (String) -> Unit,
    onBlockUser: (targetUid: String, targetLabel: String, reason: String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onSubmitSafetyReport: (SafetyTargetType, String, String, String, String) -> Unit,
    onSubmitOptInFeedback: (CommunityEvent, AttendanceStatus, Int, Boolean, Boolean, String) -> Unit,
    onOpenPilotDashboard: () -> Unit = {}
) {
    var selectedActivityFilter by remember { mutableStateOf<CommunityActivityType?>(null) }
    var showProposalDialog by remember { mutableStateOf(false) }
    var showSafetyDialog by remember { mutableStateOf(false) }
    var friendInviteTargetEvent by remember { mutableStateOf<CommunityEvent?>(null) }
    var showStandaloneInviteDialog by remember { mutableStateOf(false) }
    var feedbackTargetEvent by remember { mutableStateOf<CommunityEvent?>(null) }
    var reportTarget by remember { mutableStateOf<Triple<SafetyTargetType, String, String>?>(null) }

    val regionEvents = remember(publicEvents, activeRegion, selectedActivityFilter) {
        publicEvents.filter { event ->
            event.regionId == activeRegion.regionId &&
                (selectedActivityFilter == null || event.activityType == selectedActivityFilter?.name)
        }
    }

    val regionStats = remember(venueStats, activeRegion) {
        venueStats.filter { it.regionId == activeRegion.regionId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "EXPERIENCE • ${activeRegion.name.uppercase()}",
                title = "Small-Group Community Events",
                subtitle = "Public-venue 4–6 person gatherings with a Host & Co-Host, check-in/out safety, and independent Bring-a-Friend invites.",
                icon = Icons.Outlined.Groups
            )
        }

        // Hub Role & Quick Actions Card
        item {
            WarmSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(activeRegion.name, style = MaterialTheme.typography.titleMedium)
                        Text(activeRegion.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SoftPillBadge(
                        text = hostRole.badge,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showProposalDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("propose_event_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hostRole == HostRole.REGULAR_USER) "Propose Event" else "Publish Event")
                    }
                    OutlinedButton(
                        onClick = {
                            onClearLastInvite()
                            friendInviteTargetEvent = null
                            showStandaloneInviteDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("redeem_friend_code_open")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bring a Friend Code")
                    }
                    OutlinedButton(
                        onClick = { showSafetyDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_emergency_safety_button")
                    ) {
                        Icon(Icons.Rounded.LocalPolice, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Safety & 999")
                    }
                }
            }
        }

        // Admin Moderation Queue (only visible to Platform Administrator)
        if (hostRole == HostRole.PLATFORM_ADMIN) {
            item {
                AdminModerationCard(
                    pendingApprovals = pendingApprovals,
                    safetyReports = safetyReports,
                    isSaving = isSaving,
                    onApprove = onApproveEvent,
                    onDecline = { id -> onCancelEvent(id, "Declined during moderation review") },
                    onGrantVerifiedHost = onGrantVerifiedHost,
                    onOpenPilotDashboard = onOpenPilotDashboard
                )
            }
        }

        // My Hosted / Proposed Gatherings + Roll-Call (never exposing attendee location)
        if (myHostedEvents.isNotEmpty()) {
            item {
                Text("My Hosted & Proposed Gatherings (${myHostedEvents.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(myHostedEvents, key = { "hosted_${it.eventId}" }) { event ->
                val attendees = hostedRegistrations.filter { it.eventId == event.eventId }
                HostedEventManagementCard(
                    event = event,
                    attendees = attendees,
                    isSaving = isSaving,
                    onCancelEvent = { onCancelEvent(event.eventId, "Cancelled by host") },
                    onMarkAttendance = onMarkAttendance
                )
            }
        }

        // Instagram-style Activity Story Highlights + Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Explore Public Gatherings", style = MaterialTheme.typography.titleLarge)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier.testTag("community_story_highlights")
                ) {
                    items(CommunityActivityType.entries) { type ->
                        val isSelected = selectedActivityFilter == type
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .width(68.dp)
                                .clickable {
                                    selectedActivityFilter = if (isSelected) null else type
                                }
                        ) {
                            StoryRingAvatar(
                                initials = type.label.take(2).uppercase(),
                                imageResId = eventPosterDrawable(type),
                                size = 58.dp,
                                isActiveStory = true,
                                isSelected = isSelected,
                                contentDescription = type.label,
                                onClick = {
                                    selectedActivityFilter = if (isSelected) null else type
                                }
                            )
                            Text(
                                text = type.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedActivityFilter == null,
                        onClick = { selectedActivityFilter = null },
                        label = { Text("All Activities") }
                    )
                    CommunityActivityType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedActivityFilter == type,
                            onClick = { selectedActivityFilter = if (selectedActivityFilter == type) null else type },
                            label = { Text(type.label) },
                            modifier = Modifier.testTag("activity_filter_${type.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (regionEvents.isEmpty()) {
            item {
                WarmSectionCard {
                    Text("No open gatherings match this filter yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Submit a small-group proposal (4–6 spots) above, or clear the activity filter to browse all Sunway events.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(regionEvents, key = { "public_ev_${it.eventId}" }) { event ->
                val myReg = myRegistrations.firstOrNull { it.eventId == event.eventId }
                val hasFeedback = myFeedbacks.any { it.eventId == event.eventId }
                PublicEventCard(
                    event = event,
                    myRegistration = myReg,
                    hasSubmittedFeedback = hasFeedback,
                    isOwnEvent = event.hostId == currentUserId,
                    isSaving = isSaving,
                    onRsvp = { status -> onRsvpEvent(event, status) },
                    onCheckIn = { status -> onUpdateCheckIn(event.eventId, status) },
                    onBringFriend = {
                        onClearLastInvite()
                        friendInviteTargetEvent = event
                    },
                    onOpenFeedback = { feedbackTargetEvent = event },
                    onBlockHost = {
                        onBlockUser(event.hostId, event.hostDisplayName, "Blocked from community event")
                    },
                    onReportEvent = {
                        reportTarget = Triple(SafetyTargetType.EVENT, event.eventId, event.title)
                    }
                )
            }
        }

        // Anonymized Venue Community Stats (Privacy-Threshold Protected)
        item {
            AnonymizedStatsSection(regionName = activeRegion.name, stats = regionStats)
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showProposalDialog) {
        EventProposalDialog(
            activeRegion = activeRegion,
            callerRole = hostRole,
            hostDisplayName = currentUserDisplayName,
            isSaving = isSaving,
            onSubmit = { title, desc, loc, venueId, type, date, window, cap, coId, coName, cost, budget, atm, dist, safety ->
                onSubmitOrPublishEvent(
                    title, desc, loc, venueId, type, date, window, cap,
                    coId, coName, cost, budget, atm, dist, safety
                )
                showProposalDialog = false
            },
            onDismiss = { showProposalDialog = false }
        )
    }

    if (showSafetyDialog) {
        EmergencySafetySheetDialog(
            activeRegion = activeRegion,
            safetyBlocks = safetyBlocks,
            onUnblockUser = onUnblockUser,
            onOpenGeneralReport = {
                showSafetyDialog = false
                reportTarget = Triple(SafetyTargetType.EVENT, activeRegion.regionId, activeRegion.name)
            },
            onDismiss = { showSafetyDialog = false }
        )
    }

    val inviteEvent = friendInviteTargetEvent
    if (inviteEvent != null || showStandaloneInviteDialog) {
        BringAFriendDialog(
            targetEvent = inviteEvent,
            lastCreatedInvite = lastCreatedInvite,
            isSaving = isSaving,
            onCreateInvite = { ev, hint -> onCreateFriendInvite(ev, hint) },
            onRedeemInvite = { code ->
                onRedeemFriendInvite(code)
                friendInviteTargetEvent = null
                showStandaloneInviteDialog = false
            },
            onDismiss = {
                friendInviteTargetEvent = null
                showStandaloneInviteDialog = false
            }
        )
    }

    val fbEvent = feedbackTargetEvent
    if (fbEvent != null) {
        OptInFeedbackDialog(
            event = fbEvent,
            isSaving = isSaving,
            onSubmit = { outcome, rating, future, meetAgain, note ->
                onSubmitOptInFeedback(fbEvent, outcome, rating, future, meetAgain, note)
                feedbackTargetEvent = null
            },
            onDismiss = { feedbackTargetEvent = null }
        )
    }

    val rep = reportTarget
    if (rep != null) {
        SafetyReportDialog(
            targetType = rep.first,
            targetId = rep.second,
            targetLabel = rep.third,
            isSaving = isSaving,
            onSubmit = { reason, details ->
                onSubmitSafetyReport(rep.first, rep.second, rep.third, reason, details)
                reportTarget = null
            },
            onDismiss = { reportTarget = null }
        )
    }
}

@Composable
private fun PublicEventCard(
    event: CommunityEvent,
    myRegistration: EventRegistration?,
    hasSubmittedFeedback: Boolean,
    isOwnEvent: Boolean,
    isSaving: Boolean,
    onRsvp: (RegistrationStatus) -> Unit,
    onCheckIn: (CheckInStatus) -> Unit,
    onBringFriend: () -> Unit,
    onOpenFeedback: () -> Unit,
    onBlockHost: () -> Unit,
    onReportEvent: () -> Unit
) {
    val regStatus = myRegistration?.let { RegistrationStatus.fromRaw(it.registrationStatus) }
    val checkInStatus = CheckInStatus.fromRaw(myRegistration?.checkInStatus)
    val coHostsLabel = event.coHostDisplayNames.ifEmpty { listOf("Co-host assigned") }.joinToString(", ")
    val activityType = CommunityActivityType.fromRaw(event.activityType)
    val spotProgress = if (event.capacity > 0) (event.registeredCount.toFloat() / event.capacity.toFloat()).coerceIn(0f, 1f) else 0f

    WarmSectionCard(modifier = Modifier.testTag("community_event_card_${event.eventId}")) {
        // Vibrant Visual Poster Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(18.dp))
        ) {
            Image(
                painter = painterResource(id = eventPosterDrawable(activityType)),
                contentDescription = "${event.title} venue highlight",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VividGradients.cardPhotoScrim)
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = activityType.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = event.costLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${event.date} • ${event.location}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(event.description, style = MaterialTheme.typography.bodyMedium)

        // Host Story Avatar + Details
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StoryRingAvatar(
                initials = event.hostDisplayName.firstOrNull()?.uppercase() ?: "H",
                size = 40.dp,
                ringWidth = 2.dp,
                contentDescription = "Host ${event.hostDisplayName}"
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Host: ${event.hostDisplayName}",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "Co-Host: $coHostsLabel • ${SocialAtmosphere.fromRaw(event.atmosphere).label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Visual Spot Meter
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Participants: ${event.registeredCount} / ${event.capacity} spots",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = regStatus?.label ?: if (event.registeredCount >= event.capacity) "Full" else "Open to Join",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = { spotProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
            Text("Safety: ${event.safetyInformation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }

        // RSVP + Bring a Friend
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val next = if (regStatus == RegistrationStatus.REGISTERED) RegistrationStatus.CANCELLED else RegistrationStatus.REGISTERED
                    onRsvp(next)
                },
                enabled = !isSaving && (regStatus == RegistrationStatus.REGISTERED || event.registeredCount < event.capacity),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("rsvp_event_${event.eventId}")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (regStatus == RegistrationStatus.REGISTERED) "Going (Cancel)" else "Join Event")
            }
            OutlinedButton(
                onClick = onBringFriend,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("invite_friend_${event.eventId}")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bring Friend")
            }
        }

        // Check-In & Check-Out controls when registered
        if (regStatus == RegistrationStatus.REGISTERED) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onCheckIn(CheckInStatus.CHECKED_IN) },
                    enabled = !isSaving && checkInStatus != CheckInStatus.CHECKED_IN,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("checkin_${event.eventId}")
                ) {
                    Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (checkInStatus == CheckInStatus.CHECKED_IN) "Checked In" else "Check In")
                }
                OutlinedButton(
                    onClick = { onCheckIn(CheckInStatus.CHECKED_OUT) },
                    enabled = !isSaving && checkInStatus != CheckInStatus.CHECKED_OUT,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("checkout_${event.eventId}")
                ) {
                    Text(if (checkInStatus == CheckInStatus.CHECKED_OUT) "Checked Out" else "Check Out")
                }
            }
        }

        // Opt-In Feedback + Safety Block / Report
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onOpenFeedback, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (hasSubmittedFeedback) "Feedback Saved" else "Opt-In Reflection")
            }
            if (!isOwnEvent) {
                Row {
                    TextButton(onClick = onBlockHost, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Block, contentDescription = "Block host", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Block")
                    }
                    TextButton(onClick = onReportEvent, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Report event", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Report")
                    }
                }
            }
        }
    }
}

@Composable
private fun HostedEventManagementCard(
    event: CommunityEvent,
    attendees: List<EventRegistration>,
    isSaving: Boolean,
    onCancelEvent: () -> Unit,
    onMarkAttendance: (String, AttendanceStatus) -> Unit
) {
    WarmSectionCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium)
                Text("${event.date} • ${event.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SoftPillBadge(
                text = EventStatus.fromRaw(event.status).label,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        if (attendees.isNotEmpty()) {
            HorizontalDivider()
            Text("Participant Check-In & Attendance (${attendees.size})", style = MaterialTheme.typography.labelLarge)
            attendees.forEach { reg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reg.participantLabel.ifBlank { "Member" }, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${reg.registrationStatus} • ${CheckInStatus.fromRaw(reg.checkInStatus).label} • ${reg.attendanceStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        TextButton(onClick = { onMarkAttendance(reg.id, AttendanceStatus.ATTENDED) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Text("Attended")
                        }
                        TextButton(onClick = { onMarkAttendance(reg.id, AttendanceStatus.NO_SHOW) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Text("No-Show")
                        }
                    }
                }
            }
        }

        if (event.status != EventStatus.CANCELLED.name && event.status != EventStatus.COMPLETED.name) {
            OutlinedButton(
                onClick = onCancelEvent,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Text("Cancel Gathering")
            }
        }
    }
}

@Composable
private fun AdminModerationCard(
    pendingApprovals: List<CommunityEvent>,
    safetyReports: List<SafetyReport>,
    isSaving: Boolean,
    onApprove: (String) -> Unit,
    onDecline: (String) -> Unit,
    onGrantVerifiedHost: (String, String) -> Unit,
    onOpenPilotDashboard: () -> Unit
) {
    var hostUidInput by remember { mutableStateOf("") }
    var hostNameInput by remember { mutableStateOf("") }

    WarmSectionCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Text("Admin Moderation & Host Verification", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        Text("Pending Event Proposals: ${pendingApprovals.size} • Safety Reports: ${safetyReports.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)

        Button(
            onClick = onOpenPilotDashboard,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("open_pilot_dashboard_button")
        ) {
            Text("Open Pilot Evaluation Dashboard")
        }

        pendingApprovals.forEach { prop ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(prop.title, style = MaterialTheme.typography.titleSmall)
                    Text("${prop.location} • ${prop.date} • Cap ${prop.capacity}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onApprove(prop.eventId) }, enabled = !isSaving, modifier = Modifier.weight(1f)) {
                            Text("Approve Public")
                        }
                        OutlinedButton(onClick = { onDecline(prop.eventId) }, enabled = !isSaving, modifier = Modifier.weight(1f)) {
                            Text("Decline")
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Text("Grant Verified Community Host", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
        OutlinedTextField(value = hostUidInput, onValueChange = { hostUidInput = it }, label = { Text("Member UID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = hostNameInput, onValueChange = { hostNameInput = it }, label = { Text("Host Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(
            onClick = {
                onGrantVerifiedHost(hostUidInput, hostNameInput)
                hostUidInput = ""
                hostNameInput = ""
            },
            enabled = !isSaving && hostUidInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
        ) {
            Text("Grant Verified Host Role")
        }
    }
}

@Composable
private fun AnonymizedStatsSection(regionName: String, stats: List<VenueCommunityStats>) {
    WarmSectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Community Venue Insights ($regionName)", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = "Anonymized opt-in community feedback only (never scraped from Google Maps reviews). Individual attendance and relationship outcomes are never exposed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (stats.isEmpty()) {
            Text(
                text = "Venue insights appear automatically after members opt in to share post-event reflections (minimum 5 reflections per venue).",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            stats.forEach { stat ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stat.venueName, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = CommunityStatsFormatter.summarizeStats(stat),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun eventPosterDrawable(type: CommunityActivityType): Int = when (type) {
    CommunityActivityType.CAFE_MEETUP -> R.drawable.img_story_botanical_1796777817644
    CommunityActivityType.BOARD_GAMES -> R.drawable.img_hero_welcome
    CommunityActivityType.HIKING, CommunityActivityType.SPORTS -> R.drawable.img_story_campus_sunset_1796777818403
    CommunityActivityType.STUDY_INTEREST, CommunityActivityType.LANGUAGE_EXCHANGE -> R.drawable.img_story_bookstore_1796777816822
    CommunityActivityType.COOKING -> R.drawable.img_stage_growth
}
