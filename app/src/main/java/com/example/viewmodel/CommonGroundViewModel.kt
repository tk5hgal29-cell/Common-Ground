package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.Immutable
import com.example.data.CommonGroundRepository
import com.example.data.CommunityEventRepository
import com.example.data.CommunityMapFilterEngine
import com.example.data.CompatibilityEngine
import com.example.data.DynamicProfileAiService
import com.example.data.GooglePlacesService
import com.example.data.PlacesFetchResult
import com.example.data.SampleCommunityData
import com.example.model.AfterDateReflectionDraft
import com.example.model.AgreementCategory
import com.example.model.AttendanceStatus
import com.example.model.BudgetTier
import com.example.model.CheckInStatus
import com.example.model.CommunityActivityType
import com.example.model.CommunityEvent
import com.example.model.CommunityRegion
import com.example.model.CoupleQuestItem
import com.example.model.DateActivityOption
import com.example.model.DatePlan
import com.example.model.DynamicAiInsight
import com.example.model.EventDateWindow
import com.example.model.EventFeedback
import com.example.model.EventFriendInvite
import com.example.model.EventRegistration
import com.example.model.EventStatus
import com.example.model.HostRole
import com.example.model.InsightAccuracyFeedback
import com.example.model.MapFilterCriteria
import com.example.model.MapPlaceItem
import com.example.model.MatchEvaluationOutcome
import com.example.model.MatchFeedbackEntry
import com.example.model.MatchRecommendation
import com.example.model.MatchingPreferences
import com.example.model.ParticipantDateInput
import com.example.model.PilotAggregationEngine
import com.example.model.PilotCohortMetrics
import com.example.model.PilotDataSourceMode
import com.example.model.PilotIntentionFilter
import com.example.model.PilotSummaryMetrics
import com.example.model.PilotTimeframeFilter
import com.example.model.PlanStatus
import com.example.model.ProfileTimelineEntry
import com.example.model.PublishedProfile
import com.example.model.ReflectionType
import com.example.model.RegistrationStatus
import com.example.model.RelationshipAgreement
import com.example.model.RelationshipMilestoneItem
import com.example.model.RelationshipMode
import com.example.model.RelationshipReflection
import com.example.model.SafetyBlock
import com.example.model.SafetyReport
import com.example.model.SafetyTargetType
import com.example.model.SampleMatchProfile
import com.example.model.SharedRelationship
import com.example.model.SocialAtmosphere
import com.example.model.TimelineCategory
import com.example.model.UserRelationshipProfile
import com.example.model.VenueCommunityStats
import com.example.model.VerifiedHostRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab(val title: String, val stageTag: String) {
    DISCOVER("Discover", "DAILY DECK & COMPATIBILITY"),
    EXPLORE("Explore", "CONNECTION MAP"),
    COMMUNITY("Community", "DATE PLANNER & GATHERINGS"),
    RELATIONSHIP("Relationship", "RELATIONSHIP SPACE"),
    PROFILE("Profile", "MY PROFILE & SETTINGS")
}

data class DateDraftPrefill(
    val partnerName: String = "",
    val partnerUid: String? = null,
    val activityTitle: String = "",
    val venueName: String = "",
    val venueCategory: String = "Cafe",
    val budgetTier: BudgetTier = BudgetTier.LOW,
    val buddyModeFriendly: Boolean = false
)

data class ReflectionDraftPrefill(
    val type: ReflectionType = ReflectionType.AFTER_DATE,
    val title: String = ""
)

enum class CommunitySubSection(val label: String) {
    EVENTS("Community Events"),
    DATE_PLANNER("Date Planner")
}

@Immutable
data class DiscoveryMatchesUiState(
    val rankedPeers: List<Pair<PublishedProfile, MatchRecommendation>> = emptyList(),
    val rankedSamples: List<Pair<SampleMatchProfile, MatchRecommendation>> = emptyList(),
    val allFilteredOut: List<MatchEvaluationOutcome.FilteredOut> = emptyList()
)

@Immutable
data class MapPlacesUiState(
    val filteredPlaces: List<MapPlaceItem> = emptyList()
)

class CommonGroundViewModel(
    private val repository: CommonGroundRepository? = null,
    private val communityRepo: CommunityEventRepository? = null,
    val currentUserId: String,
    private val defaultDisplayName: String,
    val isGuestMode: Boolean = false,
    private val aiService: DynamicProfileAiService = DynamicProfileAiService(),
    private val placesService: GooglePlacesService = GooglePlacesService()
) : ViewModel() {

    private val useLocalGuestBacking: Boolean = isGuestMode || repository == null || communityRepo == null

    private val _guestProfileState = MutableStateFlow<UiState<UserRelationshipProfile>>(
        UiState.Success(
            SampleCommunityData.defaultGuestProfile().copy(
                userId = currentUserId,
                displayName = defaultDisplayName.ifBlank { "Guest Explorer" }
            )
        )
    )
    private val _guestSafetyBlocks = MutableStateFlow<List<SafetyBlock>>(emptyList())
    private val _guestEvents = MutableStateFlow(SampleCommunityData.guestPreviewEvents)
    private val _guestDatePlansState = MutableStateFlow<UiState<List<DatePlan>>>(UiState.Success(emptyList()))
    private val _guestReflectionsState = MutableStateFlow<UiState<List<RelationshipReflection>>>(UiState.Success(emptyList()))

    private val _selectedTab = MutableStateFlow(MainTab.DISCOVER)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _selectedCommunitySection = MutableStateFlow(CommunitySubSection.EVENTS)
    val selectedCommunitySection: StateFlow<CommunitySubSection> = _selectedCommunitySection.asStateFlow()

    private val _selectedRegion = MutableStateFlow(SampleCommunityData.supportedRegions.first())
    val selectedRegionState: StateFlow<CommunityRegion> = _selectedRegion.asStateFlow()

    private val _mapFilterState = MutableStateFlow(MapFilterCriteria())
    val mapFilterState: StateFlow<MapFilterCriteria> = _mapFilterState.asStateFlow()

    private val _placesFetchState = MutableStateFlow(
        PlacesFetchResult(
            apiConfigured = placesService.isApiKeyConfigured(),
            livePlacesLoaded = false,
            places = emptyList(),
            statusNote = "Loading nearby venues for ${SampleCommunityData.supportedRegions.first().name}..."
        )
    )
    val placesFetchState: StateFlow<PlacesFetchResult> = _placesFetchState.asStateFlow()

    private val _lastCreatedInvite = MutableStateFlow<EventFriendInvite?>(null)
    val lastCreatedInvite: StateFlow<EventFriendInvite?> = _lastCreatedInvite.asStateFlow()

    private val _datePrefill = MutableStateFlow<DateDraftPrefill?>(null)
    val datePrefill: StateFlow<DateDraftPrefill?> = _datePrefill.asStateFlow()

    private val _reflectionPrefill = MutableStateFlow<ReflectionDraftPrefill?>(null)
    val reflectionPrefill: StateFlow<ReflectionDraftPrefill?> = _reflectionPrefill.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _aiInsightState = MutableStateFlow<UiState<Unit>>(UiState.Success(Unit))
    val aiInsightState: StateFlow<UiState<Unit>> = _aiInsightState.asStateFlow()

    private val _pilotRegionFilter = MutableStateFlow("sunway_bandar_sunway")
    val pilotRegionFilter: StateFlow<String> = _pilotRegionFilter.asStateFlow()

    private val _pilotTimeframeFilter = MutableStateFlow(PilotTimeframeFilter.ALL_WEEKS)
    val pilotTimeframeFilter: StateFlow<PilotTimeframeFilter> = _pilotTimeframeFilter.asStateFlow()

    private val _pilotIntentionFilter = MutableStateFlow(PilotIntentionFilter.ALL)
    val pilotIntentionFilter: StateFlow<PilotIntentionFilter> = _pilotIntentionFilter.asStateFlow()

    private val _pilotDataSourceMode = MutableStateFlow(PilotDataSourceMode.COMBINED_BENCHMARK)
    val pilotDataSourceMode: StateFlow<PilotDataSourceMode> = _pilotDataSourceMode.asStateFlow()

    init {
        loadPlacesForRegion(_selectedRegion.value)
    }

    private fun extractRootError(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    val safetyBlocksState: StateFlow<List<SafetyBlock>> =
        if (useLocalGuestBacking) {
            _guestSafetyBlocks.asStateFlow()
        } else {
            communityRepo!!.observeSafetyBlocks(currentUserId)
                .catch { error ->
                    val root = extractRootError(error)
                    Log.w(TAG, "Error observing safety blocks", root)
                    emit(emptyList())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = emptyList()
                )
        }

    val profileState: StateFlow<UiState<UserRelationshipProfile>> =
        if (useLocalGuestBacking) {
            _guestProfileState.asStateFlow()
        } else {
            repository!!.observeProfileBundle(currentUserId, defaultDisplayName)
                .map<UserRelationshipProfile, UiState<UserRelationshipProfile>> { UiState.Success(it) }
                .catch { error ->
                    val root = extractRootError(error)
                    Log.w(TAG, "Error observing profile bundle", root)
                    emit(UiState.Error(root.localizedMessage ?: "Could not load your profile."))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        }

    val publishedPeersState: StateFlow<List<PublishedProfile>> =
        if (useLocalGuestBacking) {
            MutableStateFlow<List<PublishedProfile>>(emptyList()).asStateFlow()
        } else {
            combine(
                repository!!.observePublishedPeers(currentUserId),
                safetyBlocksState
            ) { peers, blocks ->
                val blockedIds = blocks.map { it.blockedUserId }.toSet()
                peers.filterNot { blockedIds.contains(it.userId) }
            }
                .flowOn(Dispatchers.Default)
                .catch { error ->
                    val root = extractRootError(error)
                    Log.w(TAG, "Error observing published peers", root)
                    emit(emptyList())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = emptyList()
                )
        }

    val discoveryMatchesState: StateFlow<DiscoveryMatchesUiState> =
        combine(
            profileState,
            publishedPeersState
        ) { pState, peers ->
            val profile = (pState as? UiState.Success)?.data ?: return@combine DiscoveryMatchesUiState()
            val (rankedPeers, filteredPeers) = CompatibilityEngine.rankAndFilterPeers(profile, peers)
            val (rankedSamples, filteredSamples) = CompatibilityEngine.rankAndFilterSamples(
                profile,
                SampleCommunityData.sampleMatches
            )
            DiscoveryMatchesUiState(
                rankedPeers = rankedPeers,
                rankedSamples = rankedSamples,
                allFilteredOut = filteredPeers + filteredSamples
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DiscoveryMatchesUiState()
            )

    val eventsState: StateFlow<List<CommunityEvent>> =
        combine(
            if (useLocalGuestBacking) _guestEvents else communityRepo!!.observePublicEvents(),
            safetyBlocksState
        ) { events, blocks ->
            val blockedIds = blocks.map { it.blockedUserId }.toSet()
            events.filterNot { blockedIds.contains(it.hostId) }
        }
            .flowOn(Dispatchers.Default)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing public events", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = if (useLocalGuestBacking) SampleCommunityData.guestPreviewEvents else emptyList()
            )

    val mapPlacesState: StateFlow<MapPlacesUiState> =
        combine(
            selectedRegionState,
            placesFetchState,
            eventsState,
            safetyBlocksState,
            mapFilterState
        ) { region, placesFetch, liveEvents, blocks, criteria ->
            val blockedIds = blocks.map { it.blockedUserId }.toSet()
            val allRegionPlaces = CommunityMapFilterEngine.buildRegionPlaces(
                region = region,
                liveGooglePlaces = placesFetch.places,
                liveEvents = liveEvents,
                blockedUserIds = blockedIds
            )
            MapPlacesUiState(
                filteredPlaces = CommunityMapFilterEngine.filterPlaces(allRegionPlaces, criteria)
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = MapPlacesUiState()
            )

    val myHostedEventsState: StateFlow<List<CommunityEvent>> =
        if (useLocalGuestBacking) MutableStateFlow<List<CommunityEvent>>(emptyList()).asStateFlow()
        else communityRepo!!.observeMyHostedOrProposedEvents(currentUserId)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing hosted events", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val hostedRegistrationsState: StateFlow<List<EventRegistration>> =
        if (useLocalGuestBacking) MutableStateFlow<List<EventRegistration>>(emptyList()).asStateFlow()
        else communityRepo!!.observeHostedEventRegistrations(currentUserId)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing hosted registrations", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val verifiedHostsState: StateFlow<List<VerifiedHostRecord>> =
        if (useLocalGuestBacking) MutableStateFlow<List<VerifiedHostRecord>>(emptyList()).asStateFlow()
        else communityRepo!!.observeVerifiedHosts()
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing verified hosts", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val hostRoleState: StateFlow<HostRole> =
        if (useLocalGuestBacking) {
            MutableStateFlow(HostRole.REGULAR_USER).asStateFlow()
        } else {
            verifiedHostsState
                .map { communityRepo!!.resolveHostRole(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = communityRepo!!.resolveHostRole(emptyList())
                )
        }

    private val isAdminNow: Boolean
        get() = !useLocalGuestBacking && communityRepo!!.resolveHostRole(verifiedHostsState.value) == HostRole.PLATFORM_ADMIN

    val pendingApprovalEventsState: StateFlow<List<CommunityEvent>> =
        if (useLocalGuestBacking) MutableStateFlow<List<CommunityEvent>>(emptyList()).asStateFlow()
        else communityRepo!!.observePendingApprovalQueue(isAdminNow)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing pending approval queue", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val friendInvitesState: StateFlow<List<EventFriendInvite>> =
        if (useLocalGuestBacking) MutableStateFlow<List<EventFriendInvite>>(emptyList()).asStateFlow()
        else communityRepo!!.observeMyFriendInvites(currentUserId)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing friend invites", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val safetyReportsState: StateFlow<List<SafetyReport>> =
        if (useLocalGuestBacking) MutableStateFlow<List<SafetyReport>>(emptyList()).asStateFlow()
        else communityRepo!!.observeSafetyReports(currentUserId, isAdminNow)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing safety reports", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val myEventFeedbackState: StateFlow<List<EventFeedback>> =
        if (useLocalGuestBacking) MutableStateFlow<List<EventFeedback>>(emptyList()).asStateFlow()
        else communityRepo!!.observeMyEventFeedback(currentUserId)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing event feedback", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val venueStatsState: StateFlow<List<VenueCommunityStats>> =
        if (useLocalGuestBacking) MutableStateFlow<List<VenueCommunityStats>>(emptyList()).asStateFlow()
        else communityRepo!!.observeVenueCommunityStats()
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing venue stats", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val pilotCohortMetricsState: StateFlow<List<PilotCohortMetrics>> =
        if (useLocalGuestBacking) MutableStateFlow<List<PilotCohortMetrics>>(emptyList()).asStateFlow()
        else communityRepo!!.observePilotCohortMetrics(isAdminNow)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing pilot cohort metrics", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val pilotSummaryState: StateFlow<PilotSummaryMetrics> =
        combine(
            pilotCohortMetricsState,
            venueStatsState,
            safetyReportsState,
            combine(
                _pilotRegionFilter,
                _pilotTimeframeFilter,
                _pilotIntentionFilter,
                _pilotDataSourceMode
            ) { regionId, timeframe, intention, sourceMode ->
                listOf(regionId, timeframe, intention, sourceMode)
            }
        ) { pilotDocs, venues, reports, filters ->
            val regionId = filters[0] as String
            val timeframe = filters[1] as PilotTimeframeFilter
            val intention = filters[2] as PilotIntentionFilter
            val sourceMode = filters[3] as PilotDataSourceMode
            PilotAggregationEngine.summarize(
                livePilotDocs = pilotDocs,
                venueStats = venues,
                safetyReports = reports,
                regionFilterId = regionId,
                timeframeFilter = timeframe,
                intentionFilter = intention,
                dataSourceMode = sourceMode
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PilotAggregationEngine.summarize(
                livePilotDocs = emptyList(),
                venueStats = emptyList(),
                safetyReports = emptyList(),
                regionFilterId = "sunway_bandar_sunway",
                timeframeFilter = PilotTimeframeFilter.ALL_WEEKS,
                intentionFilter = PilotIntentionFilter.ALL,
                dataSourceMode = PilotDataSourceMode.COMBINED_BENCHMARK
            )
        )

    val registrationsState: StateFlow<List<EventRegistration>> =
        if (useLocalGuestBacking) MutableStateFlow<List<EventRegistration>>(emptyList()).asStateFlow()
        else repository!!.observeMyRegistrations(currentUserId)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing registrations", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val datePlansState: StateFlow<UiState<List<DatePlan>>> =
        if (useLocalGuestBacking) {
            _guestDatePlansState.asStateFlow()
        } else {
            repository!!.observeDatePlans(currentUserId)
                .map<List<DatePlan>, UiState<List<DatePlan>>> { UiState.Success(it) }
                .catch { error ->
                    val root = extractRootError(error)
                    Log.w(TAG, "Error observing date plans", root)
                    emit(UiState.Error(root.localizedMessage ?: "Could not load date plans."))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        }

    val relationshipsState: StateFlow<List<SharedRelationship>> =
        if (useLocalGuestBacking) MutableStateFlow<List<SharedRelationship>>(emptyList()).asStateFlow()
        else repository!!.observeRelationships(currentUserId)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing relationships", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val agreementsState: StateFlow<List<RelationshipAgreement>> =
        if (useLocalGuestBacking) MutableStateFlow<List<RelationshipAgreement>>(emptyList()).asStateFlow()
        else repository!!.observeRelationshipAgreements(currentUserId)
            .catch { error ->
                val root = extractRootError(error)
                Log.w(TAG, "Error observing relationship agreements", root)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val reflectionsState: StateFlow<UiState<List<RelationshipReflection>>> =
        if (useLocalGuestBacking) {
            _guestReflectionsState.asStateFlow()
        } else {
            repository!!.observeReflections(currentUserId)
                .map<List<RelationshipReflection>, UiState<List<RelationshipReflection>>> { UiState.Success(it) }
                .catch { error ->
                    val root = extractRootError(error)
                    Log.w(TAG, "Error observing reflections", root)
                    emit(UiState.Error(root.localizedMessage ?: "Could not load reflections."))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun selectCommunitySection(section: CommunitySubSection) {
        _selectedCommunitySection.value = section
    }

    fun openCommunityEventsTab() {
        _selectedCommunitySection.value = CommunitySubSection.EVENTS
        _selectedTab.value = MainTab.COMMUNITY
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun startDatePlanFromSuggestion(prefill: DateDraftPrefill) {
        _datePrefill.value = prefill
        _selectedCommunitySection.value = CommunitySubSection.DATE_PLANNER
        _selectedTab.value = MainTab.COMMUNITY
    }

    fun consumeDatePrefill() {
        _datePrefill.value = null
    }

    fun selectRegion(region: CommunityRegion) {
        _selectedRegion.value = region
        loadPlacesForRegion(region)
    }

    fun updateMapFilter(criteria: MapFilterCriteria) {
        _mapFilterState.value = criteria
    }

    fun refreshGooglePlaces() {
        loadPlacesForRegion(_selectedRegion.value)
    }

    private fun loadPlacesForRegion(region: CommunityRegion) {
        viewModelScope.launch {
            val res = placesService.fetchPlacesForRegion(region)
            _placesFetchState.value = res
        }
    }

    fun startReflectionFromDate(plan: DatePlan) {
        _reflectionPrefill.value = ReflectionDraftPrefill(
            type = ReflectionType.AFTER_DATE,
            title = "After ${plan.primaryActivityTitle} with ${plan.partnerName}"
        )
        _selectedTab.value = MainTab.RELATIONSHIP
    }

    fun consumeReflectionPrefill() {
        _reflectionPrefill.value = null
    }

    private fun requireCloudAuthFor(actionDescription: String): Boolean {
        if (useLocalGuestBacking) {
            _statusMessage.value = "Guest Preview: Sign in with Google to $actionDescription."
            return false
        }
        return true
    }

    fun saveProfile(profile: UserRelationshipProfile, successMessage: String = "Profile saved.") {
        if (useLocalGuestBacking) {
            _guestProfileState.value = UiState.Success(profile.copy(userId = currentUserId))
            _statusMessage.value = "$successMessage (Local Guest session)"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.saveProfileBundle(profile.copy(userId = currentUserId))
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                successMessage
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save profile."
            }
        }
    }

    fun completeOnboarding(profile: UserRelationshipProfile) {
        val initialTimeline = if (profile.evolutionTimeline.isEmpty()) {
            listOf(
                ProfileTimelineEntry(
                    id = "init_${UUID.randomUUID().toString().take(8)}",
                    category = TimelineCategory.INITIAL_PREFERENCES.name,
                    title = "Initial relationship preferences",
                    summary = "Started with ${profile.values.take(3).joinToString(", ").ifBlank { "core values" }} and ${profile.communicationStyle}.",
                    dateLabel = todayDateLabel()
                )
            )
        } else {
            profile.evolutionTimeline
        }
        saveProfile(
            profile = profile.copy(
                ageConfirmed18Plus = true,
                onboardingCompleted = true,
                evolutionTimeline = initialTimeline
            ),
            successMessage = "Welcome to Common Ground! Your preferences are saved."
        )
        if (!useLocalGuestBacking) {
            viewModelScope.launch {
                communityRepo?.recordPilotCounter(
                    mapOf(
                        "registrationsCompleted" to 1L,
                        "relationshipProfileCompleted" to 1L
                    )
                )
            }
        }
    }

    fun saveAssessmentProgress(
        profile: UserRelationshipProfile,
        moduleIndex: Int,
        completedModuleId: String?,
        successMessage: String = "Assessment progress saved. Continue anytime."
    ) {
        val updatedCompleted = if (completedModuleId != null) {
            (profile.completedTestModules + completedModuleId).distinct().take(5)
        } else {
            profile.completedTestModules
        }
        val justFinishedAll = updatedCompleted.size >= 5 && profile.completedTestModules.size < 5
        saveProfile(
            profile = profile.copy(
                currentTestModule = moduleIndex.coerceIn(0, 4),
                completedTestModules = updatedCompleted
            ),
            successMessage = successMessage
        )
        if (justFinishedAll && !useLocalGuestBacking) {
            viewModelScope.launch {
                communityRepo?.recordPilotCounter(mapOf("personalityTestCompleted" to 1L))
            }
        }
    }

    fun recordTimelineEntry(
        profile: UserRelationshipProfile,
        category: TimelineCategory,
        title: String,
        summary: String
    ) {
        val cleanTitle = title.trim().take(100)
        val cleanSummary = summary.trim().take(300)
        if (cleanTitle.isEmpty() || cleanSummary.isEmpty()) {
            _statusMessage.value = "Please enter both a short title and reflection summary."
            return
        }
        val entry = ProfileTimelineEntry(
            id = "tl_${UUID.randomUUID().toString().take(8)}",
            category = category.name,
            title = cleanTitle,
            summary = cleanSummary,
            dateLabel = todayDateLabel()
        )
        val updatedTimeline = (listOf(entry) + profile.evolutionTimeline).take(30)
        saveProfile(
            profile = profile.copy(evolutionTimeline = updatedTimeline),
            successMessage = "Timeline reflection logged."
        )
    }

    fun updateDynamicAiInsight(
        profile: UserRelationshipProfile,
        updatedInsight: DynamicAiInsight,
        successMessage: String = "Insight updated."
    ) {
        val updatedList = profile.aiInsights.map { existing ->
            if (existing.id == updatedInsight.id) updatedInsight else existing
        }
        saveProfile(
            profile = profile.copy(aiInsights = updatedList),
            successMessage = successMessage
        )
    }

    fun generateDynamicAiInsights(
        profile: UserRelationshipProfile,
        recentReflections: List<RelationshipReflection>
    ) {
        if (useLocalGuestBacking) {
            _statusMessage.value = "Guest Preview: Sign in with Google to generate cloud AI reflection insights."
            return
        }
        viewModelScope.launch {
            _aiInsightState.value = UiState.Loading
            try {
                val freshInsights = aiService.generateInsights(profile, recentReflections)
                val preserved = profile.aiInsights.filter {
                    it.accuracyFeedback != InsightAccuracyFeedback.UNRATED.name ||
                        it.editedInterpretation.isNotBlank() ||
                        it.rejected
                }.take(7)
                val combined = (freshInsights + preserved).take(10)
                val saveResult = repository!!.saveProfileBundle(
                    profile.copy(
                        userId = currentUserId,
                        aiInsights = combined
                    )
                )
                if (saveResult.isSuccess) {
                    _aiInsightState.value = UiState.Success(Unit)
                    _statusMessage.value = "Generated ${freshInsights.size} grounded self-reflection insights."
                } else {
                    val errMsg = saveResult.exceptionOrNull()?.localizedMessage
                        ?: "Generated insights, but could not save to Firestore."
                    _aiInsightState.value = UiState.Error(errMsg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI insight generation timed out", e)
                _aiInsightState.value = UiState.Error(
                    "Insight generation timed out. Check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate dynamic AI insights", e)
                _aiInsightState.value = UiState.Error(
                    e.localizedMessage ?: "Could not generate dynamic profile insights."
                )
            }
        }
    }

    private fun todayDateLabel(): String =
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())

    fun toggleExpressInterest(profile: UserRelationshipProfile, candidateId: String, candidateName: String) {
        val current = profile.expressedInterestIds
        val updated = if (current.contains(candidateId)) {
            current - candidateId
        } else {
            (current + candidateId).take(20)
        }
        val msg = if (updated.contains(candidateId)) {
            "Interest recorded for $candidateName."
        } else {
            "Removed interest from $candidateName."
        }
        val addedInterest = updated.contains(candidateId) && !current.contains(candidateId)
        saveProfile(profile.copy(expressedInterestIds = updated), successMessage = msg)
        if (addedInterest && !useLocalGuestBacking) {
            viewModelScope.launch {
                communityRepo?.recordPilotCounter(
                    mapOf(
                        "mutualInterests" to 1L,
                        "meaningfulConnections" to 1L
                    )
                )
            }
        }
    }

    fun updateMatchingPreferences(
        profile: UserRelationshipProfile,
        preferences: MatchingPreferences
    ) {
        saveProfile(
            profile = profile.copy(matchingPreferences = preferences),
            successMessage = "Matching preferences updated."
        )
    }

    fun recordMatchFeedback(
        profile: UserRelationshipProfile,
        candidateId: String,
        candidateName: String,
        helpful: Boolean,
        reason: String
    ) {
        val cleanReason = reason.trim().take(100)
        val entry = MatchFeedbackEntry(
            candidateId = candidateId,
            helpful = helpful,
            reason = cleanReason,
            dateLabel = todayDateLabel()
        )
        val updatedFeedback = (profile.matchFeedback.filterNot { it.candidateId == candidateId } + entry)
            .takeLast(30)
        val msg = if (helpful) {
            "Thanks — noted what worked well in $candidateName's suggestion."
        } else {
            "Got it — we'll adjust future suggestions based on your feedback."
        }
        saveProfile(
            profile = profile.copy(matchFeedback = updatedFeedback),
            successMessage = msg
        )
        if (!useLocalGuestBacking) {
            viewModelScope.launch {
                val delta = mutableMapOf("relevanceTotalFeedback" to 1L)
                if (helpful) delta["relevancePositiveFeedback"] = 1L
                communityRepo?.recordPilotCounter(delta)
            }
        }
    }

    fun updateRelationshipMode(currentProfile: UserRelationshipProfile, newMode: RelationshipMode) {
        saveProfile(currentProfile.copy(mode = newMode.name), successMessage = "Mode updated to ${newMode.label}.")
        if (!useLocalGuestBacking) {
            viewModelScope.launch {
                when (newMode) {
                    RelationshipMode.COUPLE -> communityRepo?.recordPilotCounter(mapOf("coupleModeActivations" to 1L))
                    RelationshipMode.GRADUATED -> communityRepo?.recordPilotCounter(mapOf("relationshipGraduations" to 1L))
                    RelationshipMode.DATING -> Unit
                }
            }
        }
    }

    fun submitOrPublishEvent(
        title: String,
        description: String,
        location: String,
        regionId: String,
        venueId: String,
        activityType: CommunityActivityType,
        date: String,
        dateWindow: EventDateWindow,
        capacity: Int,
        coHostId: String,
        coHostName: String,
        hostDisplayName: String,
        costLabel: String,
        budgetTier: BudgetTier,
        atmosphere: SocialAtmosphere,
        distanceKm: Double,
        safetyInformation: String
    ) {
        if (!requireCloudAuthFor("propose or publish public community events")) return
        if (title.isBlank() || description.isBlank() || location.isBlank() || date.isBlank() || safetyInformation.isBlank()) {
            _statusMessage.value = "Please fill in title, description, public venue, date, and safety guidelines."
            return
        }
        val role = hostRoleState.value
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.submitOrPublishEvent(
                title = title,
                description = description,
                location = location,
                regionId = regionId,
                venueId = venueId,
                activityType = activityType,
                date = date,
                dateWindow = dateWindow,
                capacity = capacity,
                coHostId = coHostId,
                coHostName = coHostName,
                hostDisplayName = hostDisplayName,
                costLabel = costLabel,
                budgetTier = budgetTier,
                atmosphere = atmosphere,
                distanceKm = distanceKm,
                safetyInformation = safetyInformation,
                callerRole = role
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                val createdStatus = result.getOrNull()
                if (createdStatus == EventStatus.OPEN) {
                    "Community event published openly to ${SampleCommunityData.supportedRegions.firstOrNull { it.regionId == regionId }?.name ?: "pilot area"}."
                } else {
                    "Proposal submitted for moderation approval (4–6 spots). An admin will review before public listing."
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not submit community event."
            }
        }
    }

    fun approveEventProposal(eventId: String) {
        if (!requireCloudAuthFor("approve community event proposals")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.approveEventProposal(eventId)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Event approved and now live for community registration."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not approve event proposal."
            }
        }
    }

    fun cancelEvent(eventId: String, reason: String) {
        if (!requireCloudAuthFor("cancel community events")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.cancelEvent(eventId, reason)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Gathering cancelled."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not cancel event."
            }
        }
    }

    fun rsvpToEvent(event: CommunityEvent, status: RegistrationStatus, participantName: String) {
        if (!requireCloudAuthFor("RSVP to community gatherings")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.registerOrUpdateRsvp(
                event = event,
                targetStatus = status,
                participantName = participantName
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                if (status == RegistrationStatus.REGISTERED) "RSVP confirmed for ${event.title}."
                else "Registration updated (${status.label})."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not update registration."
            }
        }
    }

    fun updateCheckInStatus(eventId: String, nextStatus: CheckInStatus) {
        if (!requireCloudAuthFor("check in at public venues")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.updateCheckInStatus(eventId, nextStatus)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                when (nextStatus) {
                    CheckInStatus.CHECKED_IN -> "Checked in safely at the public venue."
                    CheckInStatus.CHECKED_OUT -> "Checked out safely — thank you for joining!"
                    CheckInStatus.NOT_CHECKED_IN -> "Check-in reset."
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not update check-in status."
            }
        }
    }

    fun markAttendeeAttendance(registrationId: String, attendance: AttendanceStatus) {
        if (!requireCloudAuthFor("mark gathering attendance")) return
        viewModelScope.launch {
            val result = communityRepo!!.markAttendeeAttendance(registrationId, attendance)
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not update attendance."
            }
        }
    }

    fun grantVerifiedHost(targetUid: String, displayName: String, regionId: String) {
        if (!requireCloudAuthFor("manage host permissions")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.grantVerifiedHost(targetUid, displayName, regionId)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Verified Community Host role granted."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not grant verified host role."
            }
        }
    }

    fun createFriendInvite(event: CommunityEvent, inviterDisplayName: String, friendHint: String) {
        if (!requireCloudAuthFor("generate Bring-a-Friend invite codes")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.createFriendInvite(event, inviterDisplayName, friendHint)
            _isSaving.value = false
            if (result.isSuccess) {
                _lastCreatedInvite.value = result.getOrNull()
                _statusMessage.value = "Friend invite code generated (${result.getOrNull()?.inviteCode})."
            } else {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not create friend invite."
            }
        }
    }

    fun clearLastCreatedInvite() {
        _lastCreatedInvite.value = null
    }

    fun redeemFriendInvite(inviteCode: String, ownDisplayName: String) {
        if (!requireCloudAuthFor("redeem Bring-a-Friend invite codes")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.redeemFriendInviteAndRegister(inviteCode, ownDisplayName)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Registered independently for ${result.getOrNull()}! Your profile & privacy stay yours."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not redeem invite code."
            }
        }
    }

    fun blockUser(targetUid: String, targetLabel: String, reason: String) {
        if (useLocalGuestBacking) {
            val block = SafetyBlock(
                id = "guest_blk_${UUID.randomUUID().toString().take(8)}",
                blockerId = currentUserId,
                blockedUserId = targetUid,
                blockedLabel = targetLabel,
                reason = reason
            )
            _guestSafetyBlocks.value = (_guestSafetyBlocks.value.filterNot { it.blockedUserId == targetUid } + block)
            _statusMessage.value = "$targetLabel hidden locally in Guest Preview."
            return
        }
        viewModelScope.launch {
            val result = communityRepo!!.blockUser(targetUid, targetLabel, reason)
            _statusMessage.value = if (result.isSuccess) {
                "Member blocked. Their events & profile are now hidden from you."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not block member."
            }
        }
    }

    fun unblockUser(blockId: String) {
        if (useLocalGuestBacking) {
            _guestSafetyBlocks.value = _guestSafetyBlocks.value.filterNot { it.id == blockId }
            _statusMessage.value = "Member unblocked locally."
            return
        }
        viewModelScope.launch {
            val result = communityRepo!!.unblockUser(blockId)
            _statusMessage.value = if (result.isSuccess) "Member unblocked." else "Could not unblock."
        }
    }

    fun submitSafetyReport(
        targetType: SafetyTargetType,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String
    ) {
        if (!requireCloudAuthFor("submit moderated safety reports")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.submitSafetyReport(targetType, targetId, targetLabel, reason, details)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Safety report submitted for review. Thank you for helping keep Common Ground safe."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not submit safety report."
            }
        }
    }

    fun resolveSafetyReport(report: SafetyReport, nextStatus: String = "RESOLVED") {
        if (!requireCloudAuthFor("resolve safety reports")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.resolveSafetyReport(report, nextStatus)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Safety report marked $nextStatus and SLA response time recorded."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not update safety report."
            }
        }
    }

    fun setPilotRegionFilter(regionId: String) {
        _pilotRegionFilter.value = regionId
    }

    fun setPilotTimeframeFilter(timeframe: PilotTimeframeFilter) {
        _pilotTimeframeFilter.value = timeframe
    }

    fun setPilotIntentionFilter(intention: PilotIntentionFilter) {
        _pilotIntentionFilter.value = intention
    }

    fun setPilotDataSourceMode(mode: PilotDataSourceMode) {
        _pilotDataSourceMode.value = mode
    }

    fun initializeSunwayPilotMetrics() {
        if (!requireCloudAuthFor("initialize pilot metrics")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.initializeSunwayPilotMetrics()
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Initialized Sunway Pilot live telemetry document & Week 1–4 baseline cohorts."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not initialize pilot metrics."
            }
        }
    }

    fun submitOptInFeedback(
        event: CommunityEvent,
        attendanceOutcome: AttendanceStatus,
        satisfactionRating: Int,
        interestedInFutureEvents: Boolean,
        wouldMeetAgain: Boolean,
        optionalNote: String
    ) {
        if (!requireCloudAuthFor("submit anonymized event reflections")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = communityRepo!!.submitOptInFeedback(
                event = event,
                attendanceOutcome = attendanceOutcome,
                satisfactionRating = satisfactionRating,
                interestedInFutureEvents = interestedInFutureEvents,
                wouldMeetAgain = wouldMeetAgain,
                optionalNote = optionalNote
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Opt-in reflection saved privately and anonymized into community stats."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not submit feedback."
            }
        }
    }

    private fun updateGuestDatePlans(transform: (List<DatePlan>) -> List<DatePlan>) {
        val current = (_guestDatePlansState.value as? UiState.Success)?.data ?: emptyList()
        _guestDatePlansState.value = UiState.Success(transform(current))
    }

    private fun updateGuestReflections(transform: (List<RelationshipReflection>) -> List<RelationshipReflection>) {
        val current = (_guestReflectionsState.value as? UiState.Success)?.data ?: emptyList()
        _guestReflectionsState.value = UiState.Success(transform(current))
    }

    fun createDatePlan(
        partnerName: String,
        partnerUid: String?,
        activityTitle: String,
        location: String,
        venueCategory: String,
        budgetTier: BudgetTier,
        dateTime: String,
        notes: String,
        buddyModeFriendly: Boolean,
        myInput: ParticipantDateInput? = null,
        partnerInterests: List<String> = emptyList()
    ) {
        if (partnerName.isBlank() || activityTitle.isBlank() || location.isBlank() || dateTime.isBlank()) {
            _statusMessage.value = "Please fill in partner, activity, location, and date."
            return
        }
        val participantList = listOfNotNull(currentUserId, partnerUid?.takeIf { it.isNotBlank() && it != currentUserId })
        val initialOption = DateActivityOption(
            id = "opt_${System.currentTimeMillis()}",
            title = activityTitle.trim(),
            venueHint = location.trim(),
            budgetTier = budgetTier.name,
            suggestedByUid = currentUserId,
            votes = listOf(currentUserId)
        )
        val inputsMap = if (myInput != null) {
            mapOf(currentUserId to myInput.copy(userId = currentUserId).toMap())
        } else {
            emptyMap()
        }
        val newPlan = DatePlan(
            planId = if (useLocalGuestBacking) "guest_plan_${UUID.randomUUID().toString().take(8)}" else "",
            creatorId = currentUserId,
            participants = participantList,
            partnerName = partnerName.trim(),
            location = location.trim(),
            venueCategory = venueCategory.trim(),
            proposedActivities = listOf(activityTitle.trim()),
            budget = budgetTier.name,
            dateTime = dateTime.trim(),
            notes = notes.trim(),
            buddyModeFriendly = buddyModeFriendly,
            confirmationStatus = PlanStatus.PROPOSED.name,
            participantInputs = inputsMap,
            proposedOptions = listOf(initialOption.toMap()),
            selectedOptionId = initialOption.id,
            partnerInterests = partnerInterests.take(12)
        )
        if (useLocalGuestBacking) {
            updateGuestDatePlans { listOf(newPlan) + it }
            _statusMessage.value = "Date plan draft saved locally for this Guest session."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.createDatePlan(newPlan)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                communityRepo?.recordPilotCounter(mapOf("datePlansCreated" to 1L))
                "Shared date plan proposed."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save date plan."
            }
        }
    }

    fun submitMyDateInput(planId: String, input: ParticipantDateInput) {
        if (useLocalGuestBacking) {
            updateGuestDatePlans { list ->
                list.map { plan ->
                    if (plan.planId == planId) {
                        plan.copy(participantInputs = plan.participantInputs + (currentUserId to input.copy(userId = currentUserId).toMap()))
                    } else plan
                }
            }
            _statusMessage.value = "Date preferences updated locally."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.submitDateParticipantInput(planId, input)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Your preferences were added to the shared plan (private calendar stays hidden)."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save preferences."
            }
        }
    }

    fun proposeDateActivityOption(
        planId: String,
        existingOptions: List<DateActivityOption>,
        title: String,
        venueHint: String,
        budgetTier: BudgetTier
    ) {
        if (title.isBlank()) {
            _statusMessage.value = "Enter an activity name to suggest."
            return
        }
        val option = DateActivityOption(
            id = "opt_${System.currentTimeMillis()}",
            title = title.trim(),
            venueHint = venueHint.trim(),
            budgetTier = budgetTier.name,
            suggestedByUid = currentUserId,
            votes = listOf(currentUserId)
        )
        if (useLocalGuestBacking) {
            val nextOpts = (existingOptions + option).take(10).map { it.toMap() }
            updateGuestDatePlans { list ->
                list.map { if (it.planId == planId) it.copy(proposedOptions = nextOpts) else it }
            }
            _statusMessage.value = "Activity option added locally."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.proposeDateOption(planId, existingOptions, option)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Activity option added for voting."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not suggest activity."
            }
        }
    }

    fun voteOnDateOption(planId: String, existingOptions: List<DateActivityOption>, optionId: String) {
        if (useLocalGuestBacking) {
            val updated = existingOptions.map { opt ->
                if (opt.id == optionId) {
                    val votes = if (opt.votes.contains(currentUserId)) opt.votes - currentUserId else opt.votes + currentUserId
                    opt.copy(votes = votes).toMap()
                } else opt.toMap()
            }
            updateGuestDatePlans { list ->
                list.map { if (it.planId == planId) it.copy(proposedOptions = updated) else it }
            }
            return
        }
        viewModelScope.launch {
            val result = repository!!.voteDateOption(planId, existingOptions, optionId)
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not record vote."
            }
        }
    }

    fun confirmOrModifyDatePlan(
        planId: String,
        dateTime: String,
        location: String,
        proposedActivities: List<String>,
        notes: String,
        changeNote: String,
        newStatus: PlanStatus,
        selectedOptionId: String = ""
    ) {
        if (useLocalGuestBacking) {
            updateGuestDatePlans { list ->
                list.map {
                    if (it.planId == planId) {
                        it.copy(
                            dateTime = dateTime,
                            location = location,
                            proposedActivities = proposedActivities,
                            notes = notes,
                            confirmationStatus = newStatus.name,
                            selectedOptionId = selectedOptionId
                        )
                    } else it
                }
            }
            _statusMessage.value = "Guest draft plan updated locally."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.updateSharedDateDetails(
                planId = planId,
                dateTime = dateTime,
                location = location,
                proposedActivities = proposedActivities,
                notes = notes,
                changeNote = changeNote,
                newStatus = newStatus,
                selectedOptionId = selectedOptionId
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                when (newStatus) {
                    PlanStatus.CONFIRMED -> {
                        communityRepo?.recordPilotCounter(mapOf("datesMutuallyConfirmed" to 1L))
                        "Date confirmed!"
                    }
                    PlanStatus.COMPLETED -> {
                        communityRepo?.recordPilotCounter(mapOf("datesCompletedByBoth" to 1L))
                        "Marked completed — feel free to log a private After-Date Reflection."
                    }
                    else -> "Shared plan updated."
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not update plan."
            }
        }
    }

    fun cancelDatePlanRespectfully(
        plan: DatePlan,
        reason: String
    ) {
        val cleanReason = reason.trim().ifBlank {
            "Thank you for understanding — something came up and I need to reschedule or step back."
        }.take(300)
        if (useLocalGuestBacking) {
            updateGuestDatePlans { list ->
                list.map {
                    if (it.planId == plan.planId) {
                        it.copy(confirmationStatus = PlanStatus.CANCELLED.name, cancellationNote = cleanReason)
                    } else it
                }
            }
            _statusMessage.value = "Draft cancelled locally."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.updateSharedDateDetails(
                planId = plan.planId,
                dateTime = plan.dateTime,
                location = plan.location,
                proposedActivities = plan.proposedActivities,
                notes = plan.notes,
                changeNote = "Cancelled respectfully",
                newStatus = PlanStatus.CANCELLED,
                selectedOptionId = plan.selectedOptionId,
                cancellationNote = cleanReason
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Date cancelled respectfully."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not cancel plan."
            }
        }
    }

    fun updateDatePlanStatus(planId: String, newStatus: PlanStatus) {
        if (useLocalGuestBacking) {
            updateGuestDatePlans { list ->
                list.map { if (it.planId == planId) it.copy(confirmationStatus = newStatus.name) else it }
            }
            return
        }
        viewModelScope.launch {
            val result = repository!!.updateDatePlanStatus(planId, newStatus)
            if (result.isFailure) {
                _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not update status."
            }
        }
    }

    fun deleteDatePlan(planId: String) {
        if (useLocalGuestBacking) {
            updateGuestDatePlans { list -> list.filterNot { it.planId == planId } }
            _statusMessage.value = "Local date plan draft removed."
            return
        }
        viewModelScope.launch {
            val result = repository!!.deleteDatePlan(planId)
            _statusMessage.value = if (result.isSuccess) "Date plan removed." else "Could not remove date plan."
        }
    }

    fun inviteRelationship(partnerUid: String, partnerLabel: String) {
        if (!requireCloudAuthFor("send Relationship Space consent invites")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.inviteRelationship(partnerUid, partnerLabel)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Consent request sent. Both members must consent before sharing."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not send invite."
            }
        }
    }

    fun acceptRelationshipConsent(relationshipId: String) {
        if (!requireCloudAuthFor("accept Relationship Space consent")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.acceptRelationshipConsent(relationshipId)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                communityRepo?.recordPilotCounter(mapOf("coupleModeActivations" to 1L))
                "Mutual consent confirmed! Shared Relationship Space is now active."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not accept consent."
            }
        }
    }

    fun confirmExclusiveGraduation(relationship: SharedRelationship) {
        if (!requireCloudAuthFor("confirm Relationship Graduation with your partner")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.confirmExclusiveGraduation(relationship, todayDateLabel())
            _isSaving.value = false
            val willBothBeConfirmed = (relationship.graduationConfirmedUids + currentUserId).distinct().size >= 2
            _statusMessage.value = if (result.isSuccess) {
                if (willBothBeConfirmed) {
                    communityRepo?.recordPilotCounter(mapOf("relationshipGraduations" to 1L))
                    "Both partners independently confirmed exclusivity! Relationship Graduation options are unlocked."
                } else {
                    "Exclusivity confirmed on your side. Waiting for your partner's independent confirmation."
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not record graduation confirmation."
            }
        }
    }

    fun applyGraduationChoice(
        profile: UserRelationshipProfile,
        pauseDiscovery: Boolean,
        hideDatingProfile: Boolean,
        targetMode: RelationshipMode,
        feedbackMessage: String
    ) {
        saveProfile(
            profile = profile.copy(
                accountPaused = pauseDiscovery,
                publishToDiscover = !hideDatingProfile,
                mode = targetMode.name
            ),
            successMessage = feedbackMessage
        )
        if (!useLocalGuestBacking) {
            viewModelScope.launch {
                when (targetMode) {
                    RelationshipMode.COUPLE -> communityRepo?.recordPilotCounter(mapOf("coupleModeActivations" to 1L))
                    RelationshipMode.GRADUATED -> communityRepo?.recordPilotCounter(mapOf("relationshipGraduations" to 1L))
                    RelationshipMode.DATING -> Unit
                }
            }
        }
    }

    fun proposeAgreement(
        relationship: SharedRelationship,
        category: AgreementCategory,
        title: String,
        terms: String,
        adultBoundaryOptIn: Boolean,
        isUserAdultConfirmed: Boolean
    ) {
        if (!requireCloudAuthFor("propose shared partner agreements")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.proposeAgreement(
                relationship = relationship,
                category = category,
                title = title,
                terms = terms,
                adultBoundaryOptIn = adultBoundaryOptIn,
                consentDateLabel = todayDateLabel(),
                isUserAdultConfirmed = isUserAdultConfirmed
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Agreement proposed. Waiting for your partner's explicit review & consent."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not propose agreement."
            }
        }
    }

    fun consentToAgreement(agreement: RelationshipAgreement) {
        if (!requireCloudAuthFor("record consent on partner agreements")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.consentToAgreement(agreement, todayDateLabel())
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Consent recorded with today's date! Agreement is now active for both partners."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not record consent."
            }
        }
    }

    fun reviseAgreement(
        agreement: RelationshipAgreement,
        category: AgreementCategory,
        title: String,
        terms: String,
        adultBoundaryOptIn: Boolean,
        isUserAdultConfirmed: Boolean
    ) {
        if (!requireCloudAuthFor("revise shared partner agreements")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.reviseAgreement(
                agreement = agreement,
                category = category,
                title = title,
                terms = terms,
                adultBoundaryOptIn = adultBoundaryOptIn,
                consentDateLabel = todayDateLabel(),
                isUserAdultConfirmed = isUserAdultConfirmed
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Revision v${agreement.version + 1} proposed. Partner consent is required again before it takes effect."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not revise agreement."
            }
        }
    }

    fun revokeAgreement(agreementId: String) {
        if (!requireCloudAuthFor("revoke shared partner agreements")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.revokeAgreement(agreementId, todayDateLabel())
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Agreement revoked cleanly."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not revoke agreement."
            }
        }
    }

    fun endRelationship(relationshipId: String) {
        if (!requireCloudAuthFor("unlink shared partner spaces")) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.endRelationship(relationshipId)
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                "Shared Relationship Space unlinked. Your private notes and account remain yours."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not unlink relationship space."
            }
        }
    }

    fun updateRelationshipJourney(
        profile: UserRelationshipProfile,
        activeRelationship: SharedRelationship?,
        milestones: List<RelationshipMilestoneItem>,
        coupleQuests: List<CoupleQuestItem>,
        feedbackMessage: String = "Journey updated."
    ) {
        if (useLocalGuestBacking) {
            _guestProfileState.value = UiState.Success(
                profile.copy(
                    userId = currentUserId,
                    personalMilestones = milestones,
                    soloQuests = coupleQuests
                )
            )
            _statusMessage.value = "$feedbackMessage (Local Guest session)"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (activeRelationship != null) {
                repository!!.updateSharedRelationshipJourney(
                    relationshipId = activeRelationship.relationshipId,
                    milestones = milestones,
                    coupleQuests = coupleQuests
                )
            } else {
                repository!!.saveProfileBundle(
                    profile.copy(
                        userId = currentUserId,
                        personalMilestones = milestones,
                        soloQuests = coupleQuests
                    )
                )
            }
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                feedbackMessage
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not update milestones or quests."
            }
        }
    }

    fun submitAfterDateReflection(
        title: String,
        feelingTone: String,
        draft: AfterDateReflectionDraft,
        activeRelationship: SharedRelationship?
    ) {
        val summaryLine = buildString {
            append("Comfort: ${draft.comfortRating}/5")
            if (draft.feltRespected.isNotBlank()) append(" • Respected: ${draft.feltRespected}")
            if (draft.meetAgain.isNotBlank()) append(" • Meet again: ${draft.meetAgain}")
        }
        val privateAnswers = buildMap {
            put("promptResponse", summaryLine.take(800))
            put("comfortRating", "${draft.comfortRating}/5")
            if (draft.comfortNote.isNotBlank()) put("comfortNote", draft.comfortNote)
            if (draft.enjoyedMost.isNotBlank()) put("enjoyedMost", draft.enjoyedMost)
            if (draft.surprisedBy.isNotBlank()) put("surprisedBy", draft.surprisedBy)
            if (draft.feltRespected.isNotBlank()) put("feltRespected", draft.feltRespected)
            if (draft.respectedNote.isNotBlank()) put("respectedNote", draft.respectedNote)
            if (draft.meetAgain.isNotBlank()) put("meetAgain", draft.meetAgain)
            if (draft.meetAgainNote.isNotBlank()) put("meetAgainNote", draft.meetAgainNote)
            if (draft.understandBetter.isNotBlank()) put("understandBetter", draft.understandBetter)
        }
        val sharedAnswers = buildMap {
            if (draft.shareEnjoyedMost && draft.enjoyedMost.isNotBlank()) put("enjoyedMost", draft.enjoyedMost)
            if (draft.shareSurprisedBy && draft.surprisedBy.isNotBlank()) put("surprisedBy", draft.surprisedBy)
            if (draft.shareMeetAgain && draft.meetAgain.isNotBlank()) {
                put("meetAgain", draft.meetAgain)
                if (draft.meetAgainNote.isNotBlank()) put("meetAgainNote", draft.meetAgainNote)
            }
            if (draft.shareUnderstandBetter && draft.understandBetter.isNotBlank()) {
                put("understandBetter", draft.understandBetter)
            }
        }
        val shouldShareSummary = sharedAnswers.isNotEmpty() && activeRelationship != null

        if (useLocalGuestBacking) {
            val localReflection = RelationshipReflection(
                reflectionId = "guest_ref_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                relationshipId = activeRelationship?.relationshipId.orEmpty(),
                relationshipMemberIds = listOf(currentUserId),
                sharedOnly = false,
                reflectionType = ReflectionType.AFTER_DATE.name,
                title = title.ifBlank { "After-Date Reflection" },
                feelingTone = feelingTone,
                privateAnswers = privateAnswers,
                sharedAnswers = sharedAnswers
            )
            updateGuestReflections { listOf(localReflection) + it }
            _statusMessage.value = "After-date reflection saved privately on device (Guest session)."
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.createStructuredReflection(
                type = ReflectionType.AFTER_DATE,
                title = title.ifBlank { "After-Date Reflection" },
                feelingTone = feelingTone,
                privateAnswers = privateAnswers,
                sharedAnswers = sharedAnswers,
                activeRelationship = activeRelationship,
                createSharedSummary = shouldShareSummary
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                if (draft.meetAgain.contains("Yes", ignoreCase = true)) {
                    communityRepo?.recordPilotCounter(mapOf("secondDateIntentions" to 1L))
                }
                if (shouldShareSummary) {
                    "Saved privately. Selected takeaways shared with your consented partner."
                } else {
                    "After-date reflection saved strictly privately."
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save after-date reflection."
            }
        }
    }

    fun submitWeeklyCheckIn(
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
    ) {
        val summaryParts = listOfNotNull(
            appreciation.takeIf { it.isNotBlank() }?.let { "Appreciation: $it" },
            favoriteMoment.takeIf { it.isNotBlank() }?.let { "Favorite moment: $it" },
            emotionalNeeds.takeIf { it.isNotBlank() }?.let { "Needs: $it" }
        ).joinToString(" • ").ifBlank { "Calm weekly check-in completed (skipped optional questions)." }

        val fullMap = buildMap {
            put("promptResponse", summaryParts.take(800))
            put("feelingTone", feelingTone.take(40))
            if (appreciation.isNotBlank()) put("appreciationNote", appreciation.take(500))
            if (favoriteMoment.isNotBlank()) put("favoriteMoment", favoriteMoment.take(800))
            if (feltDifficult.isNotBlank()) put("feltDifficult", feltDifficult.take(800))
            if (emotionalNeeds.isNotBlank()) put("emotionalNeeds", emotionalNeeds.take(800))
            if (practicalImprovement.isNotBlank()) put("practicalImprovement", practicalImprovement.take(800))
            if (sharedGoal.isNotBlank()) put("sharedGoal", sharedGoal.take(300))
            if (skippedSections.isNotEmpty()) put("skippedSections", skippedSections.joinToString(", ").take(300))
            if (turnOrderNote.isNotBlank()) put("turnOrderNote", turnOrderNote.take(300))
        }

        val shareMap = if (shareSummary && activeRelationship != null) {
            buildMap {
                put("promptResponse", summaryParts.take(800))
                if (appreciation.isNotBlank()) put("appreciationNote", appreciation.take(500))
                if (favoriteMoment.isNotBlank()) put("favoriteMoment", favoriteMoment.take(800))
                if (emotionalNeeds.isNotBlank()) put("emotionalNeeds", emotionalNeeds.take(800))
                if (practicalImprovement.isNotBlank()) put("practicalImprovement", practicalImprovement.take(800))
                if (sharedGoal.isNotBlank()) put("sharedGoal", sharedGoal.take(300))
            }
        } else {
            emptyMap()
        }

        if (useLocalGuestBacking) {
            val localCheckIn = RelationshipReflection(
                reflectionId = "guest_chk_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                relationshipId = activeRelationship?.relationshipId.orEmpty(),
                relationshipMemberIds = listOf(currentUserId),
                sharedOnly = false,
                reflectionType = ReflectionType.WEEKLY_CHECKIN.name,
                title = title.ifBlank { "Weekly Relationship Check-In" },
                feelingTone = feelingTone,
                privateAnswers = fullMap,
                sharedAnswers = shareMap
            )
            updateGuestReflections { listOf(localCheckIn) + it }
            _statusMessage.value = "Weekly check-in saved locally (Guest session)."
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.createStructuredReflection(
                type = ReflectionType.WEEKLY_CHECKIN,
                title = title.ifBlank { "Weekly Relationship Check-In" },
                feelingTone = feelingTone,
                privateAnswers = fullMap,
                sharedAnswers = shareMap,
                activeRelationship = activeRelationship,
                createSharedSummary = shareSummary && activeRelationship != null
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                communityRepo?.recordPilotCounter(mapOf("weeklyReflectionParticipants" to 1L))
                if (shareSummary && activeRelationship != null) {
                    "Weekly check-in saved privately & selected summary shared."
                } else {
                    "Weekly check-in saved privately."
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save check-in."
            }
        }
    }

    fun createReflection(
        type: ReflectionType,
        title: String,
        feelingTone: String,
        promptResponse: String,
        appreciationNote: String,
        sharedGoal: String,
        activeRelationship: SharedRelationship?,
        shareWithPartner: Boolean
    ) {
        if (title.isBlank() || promptResponse.isBlank()) {
            _statusMessage.value = "Please add a title and your reflection."
            return
        }
        if (useLocalGuestBacking) {
            val answers = buildMap {
                put("promptResponse", promptResponse.trim())
                if (appreciationNote.isNotBlank()) put("appreciationNote", appreciationNote.trim())
                if (sharedGoal.isNotBlank()) put("sharedGoal", sharedGoal.trim())
            }
            val localEntry = RelationshipReflection(
                reflectionId = "guest_ref_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                relationshipId = activeRelationship?.relationshipId.orEmpty(),
                relationshipMemberIds = listOf(currentUserId),
                sharedOnly = false,
                reflectionType = type.name,
                title = title.trim(),
                feelingTone = feelingTone,
                privateAnswers = answers,
                sharedAnswers = if (shareWithPartner && activeRelationship != null) answers else emptyMap()
            )
            updateGuestReflections { listOf(localEntry) + it }
            _statusMessage.value = "Saved privately in this local Guest session."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.createReflection(
                type = type,
                title = title,
                feelingTone = feelingTone,
                promptResponse = promptResponse,
                appreciationNote = appreciationNote,
                sharedGoal = sharedGoal,
                activeRelationship = activeRelationship,
                shareWithPartner = shareWithPartner
            )
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                if (shareWithPartner) "Shared with your consented partner." else "Saved privately to Relationship Space."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not save entry."
            }
        }
    }

    fun deleteReflection(reflectionId: String) {
        if (useLocalGuestBacking) {
            updateGuestReflections { list -> list.filterNot { it.reflectionId == reflectionId } }
            _statusMessage.value = "Deleted local Guest reflection."
            return
        }
        viewModelScope.launch {
            val result = repository!!.deleteReflection(reflectionId)
            if (result.isFailure) {
                _statusMessage.value = "Could not delete entry."
            }
        }
    }

    fun postStatusMessage(message: String) {
        _statusMessage.value = message
    }

    suspend fun deleteAllUserDataNow(): Result<Unit> {
        if (useLocalGuestBacking) {
            _guestProfileState.value = UiState.Success(SampleCommunityData.defaultGuestProfile())
            _guestDatePlansState.value = UiState.Success(emptyList())
            _guestReflectionsState.value = UiState.Success(emptyList())
            _guestSafetyBlocks.value = emptyList()
            _statusMessage.value = "Cleared local Guest session data."
            return Result.success(Unit)
        }
        _isSaving.value = true
        val result = repository!!.deleteAllUserData()
        _isSaving.value = false
        if (result.isFailure) {
            _statusMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Could not delete user data."
        }
        return result
    }

    fun deleteAllData(onComplete: () -> Unit = {}) {
        if (useLocalGuestBacking) {
            _guestProfileState.value = UiState.Success(SampleCommunityData.defaultGuestProfile())
            _guestDatePlansState.value = UiState.Success(emptyList())
            _guestReflectionsState.value = UiState.Success(emptyList())
            _guestSafetyBlocks.value = emptyList()
            onComplete()
            _statusMessage.value = "Cleared all local Guest Preview data."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository!!.deleteAllUserData()
            _isSaving.value = false
            _statusMessage.value = if (result.isSuccess) {
                onComplete()
                "All saved user, private, published, plan, RSVP, and reflection data deleted."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not delete data."
            }
        }
    }

    suspend fun buildExportJsonAsync(
        profile: UserRelationshipProfile,
        plans: List<DatePlan>,
        reflections: List<RelationshipReflection>,
        registrations: List<EventRegistration>,
        agreements: List<RelationshipAgreement> = emptyList()
    ): String = withContext(Dispatchers.Default) {
        buildExportJson(profile, plans, reflections, registrations, agreements)
    }

    fun buildExportJson(
        profile: UserRelationshipProfile,
        plans: List<DatePlan>,
        reflections: List<RelationshipReflection>,
        registrations: List<EventRegistration>,
        agreements: List<RelationshipAgreement> = emptyList()
    ): String {
        val root = JSONObject().apply {
            put("app", "Common Ground")
            put("memberId", profile.userId)
            put("ageEligibilityStatus", profile.ageEligibilityStatus)
            put("profile", JSONObject().apply {
                put("displayName", profile.displayName)
                put("bio", profile.bio)
                put("mode", profile.mode)
                put("intention", profile.intention)
                put("relationshipStructure", profile.relationshipStructure)
                put("shareRelationshipStructurePublicly", profile.shareRelationshipStructurePublicly)
                put("idealRelationship", profile.idealRelationship)
                put("futureGoals", profile.futureGoals)
                put("values", JSONArray(profile.values))
                put("customValues", JSONArray(profile.customValues))
                put("boundaries", JSONArray(profile.boundaries))
                put("lifestylePreferences", JSONArray(profile.lifestylePreferences))
                put("communicationStyle", profile.communicationStyle)
                put("communicationFrequency", profile.communicationFrequency)
                put("personalSpaceNeed", profile.personalSpaceNeed)
                put("conflictStyle", profile.conflictStyle)
                put("relationshipPace", profile.relationshipPace)
                put("optionalAgeBand", profile.optionalAgeBand)
                put("optionalCampusAffiliation", profile.optionalCampusAffiliation)
            })
            put("evolutionTimeline", JSONArray(profile.evolutionTimeline.map {
                JSONObject().apply {
                    put("category", it.category)
                    put("title", it.title)
                    put("summary", it.summary)
                    put("dateLabel", it.dateLabel)
                }
            }))
            put("aiInsights", JSONArray(profile.aiInsights.map {
                JSONObject().apply {
                    put("title", it.title)
                    put("supportingFacts", JSONArray(it.supportingFacts))
                    put("interpretation", it.interpretation)
                    put("accuracyFeedback", it.accuracyFeedback)
                    put("editedInterpretation", it.editedInterpretation)
                    put("rejected", it.rejected)
                }
            }))
            put("matchingPreferences", JSONObject().apply {
                put("intentionStrictness", profile.matchingPreferences.intentionStrictness.name)
                put("valuesStrictness", profile.matchingPreferences.valuesStrictness.name)
                put("communicationStrictness", profile.matchingPreferences.communicationStrictness.name)
                put("lifestyleStrictness", profile.matchingPreferences.lifestyleStrictness.name)
                put("boundariesStrictness", profile.matchingPreferences.boundariesStrictness.name)
                put("dealbreakers", JSONArray(profile.matchingPreferences.dealbreakers))
            })
            put("matchFeedback", JSONArray(profile.matchFeedback.map {
                JSONObject().apply {
                    put("candidateId", it.candidateId)
                    put("helpful", it.helpful)
                    put("reason", it.reason)
                    put("dateLabel", it.dateLabel)
                }
            }))
            put("datePlans", JSONArray(plans.map {
                JSONObject().apply {
                    put("partnerName", it.partnerName)
                    put("proposedActivities", JSONArray(it.proposedActivities))
                    put("location", it.location)
                    put("budget", it.budget)
                    put("dateTime", it.dateTime)
                    put("confirmationStatus", it.confirmationStatus)
                }
            }))
            put("eventRegistrations", JSONArray(registrations.map {
                JSONObject().apply {
                    put("eventId", it.eventId)
                    put("registrationStatus", it.registrationStatus)
                    put("attendanceStatus", it.attendanceStatus)
                }
            }))
            put("milestones", JSONArray(profile.personalMilestones.map {
                JSONObject().apply {
                    put("title", it.title)
                    put("completed", it.completed)
                    put("skipped", it.skipped)
                    put("dateLabel", it.dateLabel)
                }
            }))
            put("coupleQuests", JSONArray(profile.soloQuests.map {
                JSONObject().apply {
                    put("title", it.title)
                    put("completed", it.completed)
                    put("sharedMemoryNote", it.sharedMemoryNote)
                }
            }))
            put("relationshipAgreements", JSONArray(agreements.map {
                JSONObject().apply {
                    put("category", it.category)
                    put("title", it.title)
                    put("terms", it.terms)
                    put("status", it.status)
                    put("version", it.version)
                    put("consentDates", JSONObject(it.consentDates))
                }
            }))
            put("reflections", JSONArray(reflections.map {
                JSONObject().apply {
                    put("type", it.reflectionType)
                    put("title", it.title)
                    put("feelingTone", it.feelingTone)
                    put("sharedOnly", it.sharedOnly)
                    put("promptResponse", it.promptResponse)
                }
            }))
        }
        return root.toString(2)
    }

    private companion object {
        const val TAG = "CommonGroundVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
