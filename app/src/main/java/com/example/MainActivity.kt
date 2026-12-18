package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CommonGroundRepository
import com.example.data.CommunityEventRepository
import com.example.model.UserRelationshipProfile
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.reauthenticateWithGoogle
import com.example.ui.auth.signOut
import com.example.ui.components.GuestPreviewBanner
import com.example.ui.components.WarmSectionCard
import com.example.ui.screens.CommunityEventsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.GrowScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.ProfileSectionTab
import com.example.ui.theme.CommonGroundTheme
import com.example.viewmodel.CommonGroundViewModel
import com.example.viewmodel.CommunitySubSection
import com.example.viewmodel.MainTab
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CommonGroundTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }
    var isGuestPreview by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                checkingAutoSignIn = false
                isGuestPreview = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestPreview = false
                    checkingAutoSignIn = false
                },
                onUnauthenticated = {
                    checkingAutoSignIn = false
                },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (checkingAutoSignIn && user == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    } else if (user == null && !isGuestPreview) {
        AuthScreen(
            onAuthSuccess = {
                isGuestPreview = false
                currentUser = Firebase.auth.currentUser
            },
            onContinueAsGuest = {
                isGuestPreview = true
            }
        )
    } else {
        val uid = user?.uid ?: "guest_local"
        val displayName = user?.displayName ?: "Guest Explorer"
        val guestActive = user == null && isGuestPreview
        key(uid, guestActive) {
            CommonGroundApp(
                currentUserId = uid,
                defaultDisplayName = displayName,
                isGuestMode = guestActive,
                onRequestGoogleSignIn = { onError ->
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isGuestPreview = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onAuthError = onError,
                        scope = scope,
                        onAuthCancelled = {
                            isGuestPreview = false
                        }
                    )
                },
                onSignOutConfirmed = {
                    if (guestActive) {
                        isGuestPreview = false
                    } else {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = {
                                currentUser = null
                            }
                        )
                    }
                },
                onDeleteAccountConfirmed = { deleteFirestoreData, onError ->
                    scope.launch {
                        val authUser = Firebase.auth.currentUser
                        if (authUser == null) {
                            currentUser = null
                            return@launch
                        }
                        // Ensure fresh sign-in session BEFORE irreversibly wiping Firestore documents
                        val lastSignIn = authUser.metadata?.lastSignInTimestamp ?: 0L
                        if (System.currentTimeMillis() - lastSignIn > 240_000L) {
                            val reauth = reauthenticateWithGoogle(context, credentialManager)
                            if (reauth.isFailure) {
                                onError(reauth.exceptionOrNull()?.localizedMessage ?: "Please re-authenticate with Google before deleting your account.")
                                return@launch
                            }
                        }
                        val dataResult = deleteFirestoreData()
                        if (dataResult.isFailure) {
                            return@launch
                        }
                        try {
                            authUser.delete().await()
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = { currentUser = null }
                            )
                        } catch (_: FirebaseAuthRecentLoginRequiredException) {
                            val reauth = reauthenticateWithGoogle(context, credentialManager)
                            if (reauth.isSuccess) {
                                try {
                                    Firebase.auth.currentUser?.delete()?.await()
                                    signOut(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = { currentUser = null }
                                    )
                                } catch (e: Exception) {
                                    onError(e.localizedMessage ?: "Account data was cleared, but sign-in removal failed. Please try again.")
                                }
                            } else {
                                onError(reauth.exceptionOrNull()?.localizedMessage ?: "Recent sign-in confirmation is required to delete your account.")
                            }
                        } catch (e: Exception) {
                            onError(e.localizedMessage ?: "Could not delete Firebase Auth account. Please try again.")
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommonGroundApp(
    currentUserId: String,
    defaultDisplayName: String,
    isGuestMode: Boolean = false,
    onRequestGoogleSignIn: ((String) -> Unit) -> Unit = {},
    onSignOutConfirmed: () -> Unit,
    onDeleteAccountConfirmed: (suspend () -> Result<Unit>, (String) -> Unit) -> Unit
) {
    val viewModel: CommonGroundViewModel = viewModel(
        key = "${currentUserId}_guest_$isGuestMode",
        factory = viewModelFactory {
            initializer {
                if (isGuestMode) {
                    CommonGroundViewModel(
                        repository = null,
                        communityRepo = null,
                        currentUserId = currentUserId,
                        defaultDisplayName = defaultDisplayName,
                        isGuestMode = true
                    )
                } else {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    CommonGroundViewModel(
                        repository = CommonGroundRepository(db),
                        communityRepo = CommunityEventRepository(db),
                        currentUserId = currentUserId,
                        defaultDisplayName = defaultDisplayName,
                        isGuestMode = false
                    )
                }
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var forceOnboarding by remember { mutableStateOf(false) }
    var requestedProfileSection by remember { mutableStateOf(ProfileSectionTab.MY_PROFILE) }

    StatusSnackbarEffect(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState
    )

    val loadedProfile = (profileState as? UiState.Success)?.data
    if (loadedProfile != null && (!loadedProfile.onboardingCompleted || forceOnboarding)) {
        val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
        OnboardingScreen(
            initialProfile = loadedProfile,
            isSaving = isSaving,
            onCompleteOnboarding = { updated ->
                forceOnboarding = false
                viewModel.completeOnboarding(updated)
            }
        )
        return
    }

    if (selectedTab != MainTab.DISCOVER) {
        BackHandler {
            viewModel.selectTab(MainTab.DISCOVER)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Common Ground",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = selectedTab.stageTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                requestedProfileSection = ProfileSectionTab.SETTINGS
                                viewModel.selectTab(MainTab.PROFILE)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Open Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showSignOutDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.PROFILE) {
                                        requestedProfileSection = ProfileSectionTab.MY_PROFILE
                                    }
                                    viewModel.selectTab(tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.title
                                    )
                                },
                                label = { Text(tab.title, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == MainTab.PROFILE) {
                                        requestedProfileSection = ProfileSectionTab.MY_PROFILE
                                    }
                                    viewModel.selectTab(tab)
                                },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.title
                                    )
                                },
                                label = { Text(tab.title) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                    ) {
                        if (isGuestMode) {
                            GuestPreviewBanner(
                                onSignInClick = {
                                    onRequestGoogleSignIn { err ->
                                        viewModel.postStatusMessage(err)
                                    }
                                }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            when (val pState = profileState) {
                                UiState.Loading -> LoadingPane()
                                is UiState.Error -> ErrorPane(pState.message)
                                is UiState.Success -> {
                                    ScopedTabRouter(
                                        selectedTab = selectedTab,
                                        currentUserId = currentUserId,
                                        profile = pState.data,
                                        requestedProfileSection = requestedProfileSection,
                                        viewModel = viewModel,
                                        onRerunOnboarding = { forceOnboarding = true },
                                        onOpenPilotDashboard = {
                                            requestedProfileSection = ProfileSectionTab.PILOT_ADMIN
                                            viewModel.selectTab(MainTab.PROFILE)
                                        },
                                        onOpenExportData = {
                                            requestedProfileSection = ProfileSectionTab.SETTINGS
                                            viewModel.selectTab(MainTab.PROFILE)
                                        },
                                        onDeleteAccount = {
                                            if (isGuestMode) {
                                                viewModel.postStatusMessage("Guest Preview does not have a cloud account. Exit Guest Preview to sign in.")
                                            } else {
                                                onDeleteAccountConfirmed(
                                                    { viewModel.deleteAllUserDataNow() },
                                                    { errMsg -> viewModel.postStatusMessage(errMsg) }
                                                )
                                            }
                                        },
                                        onSignOut = { showSignOutDialog = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(if (isGuestMode) "Exit Guest Preview?" else "Sign out of Common Ground?") },
            text = {
                Text(
                    if (isGuestMode) {
                        "Local Guest drafts stay only in this session. You can return to the welcome screen or sign in with Google."
                    } else {
                        "Your profile, date plans, and reflections remain saved securely in your account."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutConfirmed()
                    }
                ) {
                    Text(if (isGuestMode) "Exit Guest" else "Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Stay")
                }
            }
        )
    }
}

@Composable
private fun StatusSnackbarEffect(
    viewModel: CommonGroundViewModel,
    snackbarHostState: SnackbarHostState
) {
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }
}

@Composable
private fun ScopedTabRouter(
    selectedTab: MainTab,
    currentUserId: String,
    profile: UserRelationshipProfile,
    requestedProfileSection: ProfileSectionTab,
    viewModel: CommonGroundViewModel,
    onRerunOnboarding: () -> Unit,
    onOpenPilotDashboard: () -> Unit,
    onOpenExportData: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    when (selectedTab) {
        MainTab.DISCOVER -> DiscoverTabRoute(profile = profile, viewModel = viewModel)
        MainTab.EXPLORE -> ExploreTabRoute(viewModel = viewModel)
        MainTab.COMMUNITY -> CommunityTabRoute(
            currentUserId = currentUserId,
            profile = profile,
            viewModel = viewModel,
            onOpenPilotDashboard = onOpenPilotDashboard
        )
        MainTab.RELATIONSHIP -> RelationshipTabRoute(
            currentUserId = currentUserId,
            profile = profile,
            viewModel = viewModel,
            onOpenExportData = onOpenExportData,
            onDeleteAccount = onDeleteAccount
        )
        MainTab.PROFILE -> ProfileTabRoute(
            profile = profile,
            requestedProfileSection = requestedProfileSection,
            viewModel = viewModel,
            onRerunOnboarding = onRerunOnboarding,
            onDeleteAccount = onDeleteAccount,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun DiscoverTabRoute(
    profile: UserRelationshipProfile,
    viewModel: CommonGroundViewModel
) {
    val publishedPeers by viewModel.publishedPeersState.collectAsStateWithLifecycle()
    val discoveryMatches by viewModel.discoveryMatchesState.collectAsStateWithLifecycle()

    DiscoverScreen(
        userProfile = profile,
        publishedPeers = publishedPeers,
        precomputedMatches = discoveryMatches,
        onExpressInterest = { id, name ->
            viewModel.toggleExpressInterest(profile, id, name)
        },
        onUpdateMatchingPreferences = { prefs ->
            viewModel.updateMatchingPreferences(profile, prefs)
        },
        onRecordMatchFeedback = { candidateId, candidateName, helpful, reason ->
            viewModel.recordMatchFeedback(profile, candidateId, candidateName, helpful, reason)
        },
        onBlockUser = { targetUid, label, reason ->
            viewModel.blockUser(targetUid, label, reason)
        },
        onSubmitSafetyReport = { type, targetId, label, reason, details ->
            viewModel.submitSafetyReport(type, targetId, label, reason, details)
        },
        onResumeDiscovery = {
            viewModel.saveProfile(profile.copy(accountPaused = false), "Discovery resumed.")
        },
        onPlanDateWithMatch = viewModel::startDatePlanFromSuggestion,
        onOpenRelationshipTab = { viewModel.selectTab(MainTab.RELATIONSHIP) }
    )
}

@Composable
private fun ExploreTabRoute(
    viewModel: CommonGroundViewModel
) {
    val selectedRegion by viewModel.selectedRegionState.collectAsStateWithLifecycle()
    val mapFilter by viewModel.mapFilterState.collectAsStateWithLifecycle()
    val placesFetchResult by viewModel.placesFetchState.collectAsStateWithLifecycle()
    val liveEvents by viewModel.eventsState.collectAsStateWithLifecycle()
    val safetyBlocks by viewModel.safetyBlocksState.collectAsStateWithLifecycle()
    val venueStats by viewModel.venueStatsState.collectAsStateWithLifecycle()
    val mapPlacesState by viewModel.mapPlacesState.collectAsStateWithLifecycle()

    MapScreen(
        activeRegion = selectedRegion,
        mapFilter = mapFilter,
        placesFetchResult = placesFetchResult,
        liveEvents = liveEvents,
        safetyBlocks = safetyBlocks,
        venueStats = venueStats,
        precomputedFilteredPlaces = mapPlacesState.filteredPlaces,
        onSelectRegion = viewModel::selectRegion,
        onUpdateFilter = viewModel::updateMapFilter,
        onRefreshPlaces = viewModel::refreshGooglePlaces,
        onUnblockUser = viewModel::unblockUser,
        onOpenCommunityEvents = viewModel::openCommunityEventsTab,
        onUseVenueInPlanner = viewModel::startDatePlanFromSuggestion
    )
}

@Composable
private fun CommunityTabRoute(
    currentUserId: String,
    profile: UserRelationshipProfile,
    viewModel: CommonGroundViewModel,
    onOpenPilotDashboard: () -> Unit
) {
    val selectedCommunitySection by viewModel.selectedCommunitySection.collectAsStateWithLifecycle()
    val selectedRegion by viewModel.selectedRegionState.collectAsStateWithLifecycle()
    val safetyBlocks by viewModel.safetyBlocksState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CommunitySubSection.entries.forEach { section ->
                FilterChip(
                    selected = selectedCommunitySection == section,
                    onClick = { viewModel.selectCommunitySection(section) },
                    label = { Text(section.label) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("community_subtab_${section.name.lowercase()}")
                )
            }
        }
        when (selectedCommunitySection) {
            CommunitySubSection.EVENTS -> {
                val liveEvents by viewModel.eventsState.collectAsStateWithLifecycle()
                val myHostedEvents by viewModel.myHostedEventsState.collectAsStateWithLifecycle()
                val pendingApprovalEvents by viewModel.pendingApprovalEventsState.collectAsStateWithLifecycle()
                val registrations by viewModel.registrationsState.collectAsStateWithLifecycle()
                val hostedRegistrations by viewModel.hostedRegistrationsState.collectAsStateWithLifecycle()
                val hostRole by viewModel.hostRoleState.collectAsStateWithLifecycle()
                val lastCreatedInvite by viewModel.lastCreatedInvite.collectAsStateWithLifecycle()
                val safetyReports by viewModel.safetyReportsState.collectAsStateWithLifecycle()
                val myFeedbacks by viewModel.myEventFeedbackState.collectAsStateWithLifecycle()
                val venueStats by viewModel.venueStatsState.collectAsStateWithLifecycle()

                CommunityEventsScreen(
                    activeRegion = selectedRegion,
                    hostRole = hostRole,
                    currentUserId = currentUserId,
                    currentUserDisplayName = profile.displayName,
                    publicEvents = liveEvents,
                    myHostedEvents = myHostedEvents,
                    pendingApprovals = pendingApprovalEvents,
                    myRegistrations = registrations,
                    hostedRegistrations = hostedRegistrations,
                    lastCreatedInvite = lastCreatedInvite,
                    safetyBlocks = safetyBlocks,
                    safetyReports = safetyReports,
                    myFeedbacks = myFeedbacks,
                    venueStats = venueStats,
                    isSaving = isSaving,
                    onSubmitOrPublishEvent = { title, desc, loc, venueId, type, date, window, cap, coId, coName, cost, budget, atm, dist, safety ->
                        viewModel.submitOrPublishEvent(
                            title = title,
                            description = desc,
                            location = loc,
                            regionId = selectedRegion.regionId,
                            venueId = venueId,
                            activityType = type,
                            date = date,
                            dateWindow = window,
                            capacity = cap,
                            coHostId = coId,
                            coHostName = coName,
                            hostDisplayName = profile.displayName,
                            costLabel = cost,
                            budgetTier = budget,
                            atmosphere = atm,
                            distanceKm = dist,
                            safetyInformation = safety
                        )
                    },
                    onApproveEvent = viewModel::approveEventProposal,
                    onCancelEvent = viewModel::cancelEvent,
                    onRsvpEvent = { event, status -> viewModel.rsvpToEvent(event, status, profile.displayName) },
                    onUpdateCheckIn = viewModel::updateCheckInStatus,
                    onMarkAttendance = viewModel::markAttendeeAttendance,
                    onGrantVerifiedHost = { uid, name ->
                        viewModel.grantVerifiedHost(uid, name, selectedRegion.regionId)
                    },
                    onCreateFriendInvite = { event, hint ->
                        viewModel.createFriendInvite(event, profile.displayName, hint)
                    },
                    onClearLastInvite = viewModel::clearLastCreatedInvite,
                    onRedeemFriendInvite = { code ->
                        viewModel.redeemFriendInvite(code, profile.displayName)
                    },
                    onBlockUser = viewModel::blockUser,
                    onUnblockUser = viewModel::unblockUser,
                    onSubmitSafetyReport = viewModel::submitSafetyReport,
                    onSubmitOptInFeedback = viewModel::submitOptInFeedback,
                    onOpenPilotDashboard = onOpenPilotDashboard
                )
            }
            CommunitySubSection.DATE_PLANNER -> {
                val publishedPeers by viewModel.publishedPeersState.collectAsStateWithLifecycle()
                val relationships by viewModel.relationshipsState.collectAsStateWithLifecycle()
                val datePlansState by viewModel.datePlansState.collectAsStateWithLifecycle()
                val datePrefill by viewModel.datePrefill.collectAsStateWithLifecycle()

                when (val dpState = datePlansState) {
                    UiState.Loading -> LoadingPane()
                    is UiState.Error -> ErrorPane(dpState.message)
                    is UiState.Success -> {
                        PlanScreen(
                            currentUserId = currentUserId,
                            profile = profile,
                            publishedPeers = publishedPeers,
                            relationships = relationships,
                            safetyBlocks = safetyBlocks,
                            plans = dpState.data,
                            prefill = datePrefill,
                            isSaving = isSaving,
                            onConsumePrefill = viewModel::consumeDatePrefill,
                            onCreatePlan = viewModel::createDatePlan,
                            onSubmitMyDateInput = viewModel::submitMyDateInput,
                            onProposeOption = viewModel::proposeDateActivityOption,
                            onVoteOption = viewModel::voteOnDateOption,
                            onConfirmOrModifyPlan = viewModel::confirmOrModifyDatePlan,
                            onCancelRespectfully = viewModel::cancelDatePlanRespectfully,
                            onDeletePlan = viewModel::deleteDatePlan,
                            onReflectOnPlan = viewModel::startReflectionFromDate
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RelationshipTabRoute(
    currentUserId: String,
    profile: UserRelationshipProfile,
    viewModel: CommonGroundViewModel,
    onOpenExportData: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val datePlansState by viewModel.datePlansState.collectAsStateWithLifecycle()
    val relationships by viewModel.relationshipsState.collectAsStateWithLifecycle()
    val agreements by viewModel.agreementsState.collectAsStateWithLifecycle()
    val reflectionsState by viewModel.reflectionsState.collectAsStateWithLifecycle()
    val reflectionPrefill by viewModel.reflectionPrefill.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val plans = (datePlansState as? UiState.Success)?.data ?: emptyList()
    when (val rState = reflectionsState) {
        UiState.Loading -> LoadingPane()
        is UiState.Error -> ErrorPane(rState.message)
        is UiState.Success -> {
            GrowScreen(
                profile = profile,
                currentUserId = currentUserId,
                relationships = relationships,
                agreements = agreements,
                reflections = rState.data,
                datePlansCount = plans.size,
                prefill = reflectionPrefill,
                isSaving = isSaving,
                onConsumePrefill = viewModel::consumeReflectionPrefill,
                onChangeMode = { viewModel.updateRelationshipMode(profile, it) },
                onInviteRelationship = viewModel::inviteRelationship,
                onAcceptRelationship = viewModel::acceptRelationshipConsent,
                onEndRelationship = viewModel::endRelationship,
                onConfirmExclusiveGraduation = viewModel::confirmExclusiveGraduation,
                onApplyGraduationChoice = { pause, hide, mode, msg ->
                    viewModel.applyGraduationChoice(profile, pause, hide, mode, msg)
                },
                onProposeAgreement = { rel, cat, title, terms, adultOptIn ->
                    viewModel.proposeAgreement(rel, cat, title, terms, adultOptIn, profile.ageConfirmed18Plus)
                },
                onConsentAgreement = viewModel::consentToAgreement,
                onReviseAgreement = { agreement, cat, title, terms, adultOptIn ->
                    viewModel.reviseAgreement(agreement, cat, title, terms, adultOptIn, profile.ageConfirmed18Plus)
                },
                onRevokeAgreement = viewModel::revokeAgreement,
                onOpenDatePlanner = {
                    viewModel.selectCommunitySection(CommunitySubSection.DATE_PLANNER)
                    viewModel.selectTab(MainTab.COMMUNITY)
                },
                onOpenExportData = onOpenExportData,
                onDeleteAccount = onDeleteAccount,
                onUpdateJourney = { activeRel, milestones, quests, message ->
                    viewModel.updateRelationshipJourney(profile, activeRel, milestones, quests, message)
                },
                onSubmitAfterDate = viewModel::submitAfterDateReflection,
                onSubmitWeeklyCheckIn = viewModel::submitWeeklyCheckIn,
                onDeleteReflection = viewModel::deleteReflection
            )
        }
    }
}

@Composable
private fun ProfileTabRoute(
    profile: UserRelationshipProfile,
    requestedProfileSection: ProfileSectionTab,
    viewModel: CommonGroundViewModel,
    onRerunOnboarding: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val datePlansState by viewModel.datePlansState.collectAsStateWithLifecycle()
    val reflectionsState by viewModel.reflectionsState.collectAsStateWithLifecycle()
    val registrations by viewModel.registrationsState.collectAsStateWithLifecycle()
    val relationships by viewModel.relationshipsState.collectAsStateWithLifecycle()
    val agreements by viewModel.agreementsState.collectAsStateWithLifecycle()
    val myFeedbacks by viewModel.myEventFeedbackState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val aiInsightState by viewModel.aiInsightState.collectAsStateWithLifecycle()
    val hostRole by viewModel.hostRoleState.collectAsStateWithLifecycle()
    val pilotSummary by viewModel.pilotSummaryState.collectAsStateWithLifecycle()
    val pilotRegionFilter by viewModel.pilotRegionFilter.collectAsStateWithLifecycle()
    val pilotTimeframeFilter by viewModel.pilotTimeframeFilter.collectAsStateWithLifecycle()
    val pilotIntentionFilter by viewModel.pilotIntentionFilter.collectAsStateWithLifecycle()
    val pilotDataSourceMode by viewModel.pilotDataSourceMode.collectAsStateWithLifecycle()
    val venueStats by viewModel.venueStatsState.collectAsStateWithLifecycle()
    val safetyReports by viewModel.safetyReportsState.collectAsStateWithLifecycle()

    val plans = (datePlansState as? UiState.Success)?.data ?: emptyList()
    val reflections = (reflectionsState as? UiState.Success)?.data ?: emptyList()

    ProfileAndSettingsScreen(
        profile = profile,
        plans = plans,
        reflections = reflections,
        registrations = registrations,
        relationships = relationships,
        agreements = agreements,
        eventFeedback = myFeedbacks,
        isSaving = isSaving,
        aiInsightState = aiInsightState,
        initialSection = requestedProfileSection,
        hostRole = hostRole,
        pilotSummary = pilotSummary,
        pilotRegionId = pilotRegionFilter,
        pilotTimeframe = pilotTimeframeFilter,
        pilotIntention = pilotIntentionFilter,
        pilotDataSourceMode = pilotDataSourceMode,
        venueStats = venueStats,
        safetyReports = safetyReports,
        onSelectPilotRegion = viewModel::setPilotRegionFilter,
        onSelectPilotTimeframe = viewModel::setPilotTimeframeFilter,
        onSelectPilotIntention = viewModel::setPilotIntentionFilter,
        onSelectPilotDataSourceMode = viewModel::setPilotDataSourceMode,
        onInitializePilotMetrics = viewModel::initializeSunwayPilotMetrics,
        onResolveSafetyReport = viewModel::resolveSafetyReport,
        onSaveProfile = viewModel::saveProfile,
        onGenerateAiInsights = { draft ->
            viewModel.generateDynamicAiInsights(draft, reflections)
        },
        onUpdateAiInsight = viewModel::updateDynamicAiInsight,
        onRecordTimelineEntry = viewModel::recordTimelineEntry,
        onRerunOnboarding = onRerunOnboarding,
        onBuildExportJson = { viewModel.buildExportJson(profile, plans, reflections, registrations, agreements) },
        onDeleteAllData = { viewModel.deleteAllData() },
        onDeleteAccount = onDeleteAccount,
        onSignOut = onSignOut
    )
}

@Composable
private fun LoadingPane() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ErrorPane(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        WarmSectionCard {
            Text(
                text = "Something went wrong",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.DISCOVER -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
    MainTab.EXPLORE -> if (selected) Icons.Rounded.LocationOn else Icons.Outlined.LocationOn
    MainTab.COMMUNITY -> if (selected) Icons.Rounded.CalendarToday else Icons.Outlined.CalendarToday
    MainTab.RELATIONSHIP -> if (selected) Icons.Rounded.Spa else Icons.Outlined.Spa
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
