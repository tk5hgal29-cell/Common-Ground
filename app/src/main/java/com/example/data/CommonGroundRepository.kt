package com.example.data

import com.example.model.AgeEligibilityStatus
import com.example.model.AgreementCategory
import com.example.model.AgreementStatus
import com.example.model.AttendanceStatus
import com.example.model.BudgetTier
import com.example.model.CommunityEvent
import com.example.model.CoupleQuestItem
import com.example.model.DateActivityOption
import com.example.model.DatePlan
import com.example.model.EventRegistration
import com.example.model.EventStatus
import com.example.model.ParticipantDateInput
import com.example.model.PlanStatus
import com.example.model.PrivateProfile
import com.example.model.PublishedProfile
import com.example.model.ReflectionType
import com.example.model.RegistrationStatus
import com.example.model.RelationshipAgreement
import com.example.model.RelationshipIntention
import com.example.model.RelationshipMilestoneItem
import com.example.model.RelationshipMode
import com.example.model.RelationshipReflection
import com.example.model.RelationshipStructure
import com.example.model.SharedRelationship
import com.example.model.SharedRelationshipStatus
import com.example.model.UserAccount
import com.example.model.UserRelationshipProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommonGroundRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private suspend fun requireNotBlocked(uid: String, targetUid: String) {
        if (targetUid.isBlank() || targetUid == uid) return
        val blockSnap = db.collection("safetyBlocks").document("${uid}_$targetUid").get().await()
        require(!blockSnap.exists()) {
            "You have blocked this member. Unblock them in Safety Settings before connecting."
        }
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, expectedUserId: String? = null) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUserId == null || auth.currentUser?.uid == expectedUserId)) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // -----------------------------------------------------------------------
    // 1–3. users + privateProfiles + publishedProfiles
    // -----------------------------------------------------------------------
    private fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    private fun observePrivateProfile(userId: String): Flow<PrivateProfile?> = flow {
        val path = "privateProfiles/$userId"
        emitAll(
            db.collection("privateProfiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(PrivateProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    private fun observeOwnPublishedProfile(userId: String): Flow<PublishedProfile?> = flow {
        val path = "publishedProfiles/$userId"
        emitAll(
            db.collection("publishedProfiles").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(PublishedProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeProfileBundle(userId: String, defaultDisplayName: String): Flow<UserRelationshipProfile> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        return combine(
            observeUserAccount(userId),
            observePrivateProfile(userId),
            observeOwnPublishedProfile(userId)
        ) { account, privateProfile, publishedProfile ->
            UserRelationshipProfile.fromCollections(
                userId = userId,
                defaultDisplayName = defaultDisplayName,
                account = account,
                privateProfile = privateProfile,
                publishedProfile = publishedProfile
            )
        }
    }

    fun observePublishedPeers(currentUserId: String): Flow<List<PublishedProfile>> = flow {
        val path = "publishedProfiles"
        emitAll(
            db.collection("publishedProfiles")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PublishedProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.userId != currentUserId }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, currentUserId)
                    throw error
                }
        )
    }

    suspend fun saveProfileBundle(profile: UserRelationshipProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in with Google."))
        val docPath = "users/$uid (+privateProfiles/+publishedProfiles)"
        return try {
            val cleanName = profile.displayName.trim().ifBlank {
                auth.currentUser?.displayName?.take(60) ?: "Common Ground Member"
            }.take(60)
            val safeMode = RelationshipMode.fromRaw(profile.mode).name
            val safeIntention = RelationshipIntention.fromRaw(profile.intention).name
            val ageStatus = if (profile.ageConfirmed18Plus) {
                AgeEligibilityStatus.SELF_ATTESTED_18_PLUS.name
            } else {
                AgeEligibilityStatus.UNCONFIRMED.name
            }
            val cleanPhoto = profile.avatarPresetId.ifBlank { "coral_sun" }.take(200)
            val cleanBio = profile.bio.trim().take(400)

            val userRef = db.collection("users").document(uid)
            val privateRef = db.collection("privateProfiles").document(uid)
            val publishedRef = db.collection("publishedProfiles").document(uid)

            val (userSnap, privateSnap, publishedSnap) = coroutineScope {
                val uDeferred = async { userRef.get().await() }
                val prDeferred = async { privateRef.get().await() }
                val puDeferred = async { publishedRef.get().await() }
                Triple(uDeferred.await(), prDeferred.await(), puDeferred.await())
            }

            val batch = db.batch()

            // 1. /users/{uid}
            val userPayload = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "ageEligibilityStatus" to ageStatus,
                "profilePhoto" to cleanPhoto,
                "bio" to cleanBio,
                "relationshipIntent" to safeIntention,
                "preferredMeetingStyle" to profile.preferredMeetingWays.take(8),
                "onboardingCompleted" to profile.onboardingCompleted,
                "mode" to safeMode,
                "accountPaused" to profile.accountPaused,
                "expressedInterestIds" to profile.expressedInterestIds.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!userSnap.exists()) {
                userPayload["userId"] = uid
                userPayload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(userRef, userPayload)
            } else {
                batch.update(userRef, userPayload)
            }

            // 2. /privateProfiles/{uid}
            val safeScenarioAnswers = profile.scenarioAnswers.entries
                .take(15)
                .associate { (k, v) -> k.take(40) to v.coerceIn(1, 5) }

            val privatePayload = mutableMapOf<String, Any>(
                "personalityResponses" to mapOf(
                    "openness" to profile.bigFiveOpenness.coerceIn(1, 5),
                    "conscientiousness" to profile.bigFiveConscientiousness.coerceIn(1, 5),
                    "extraversion" to profile.bigFiveExtraversion.coerceIn(1, 5),
                    "agreeableness" to profile.bigFiveAgreeableness.coerceIn(1, 5),
                    "stability" to profile.bigFiveStability.coerceIn(1, 5)
                ),
                "relationshipPreferences" to mapOf(
                    "idealRelationship" to profile.idealRelationship.trim().take(500),
                    "ageRange" to profile.ageRange.take(20),
                    "expectationsNote" to profile.expectationsNote.trim().take(500)
                ),
                "communicationPreferences" to mapOf(
                    "style" to profile.communicationStyle.take(100),
                    "emotionalNeeds" to profile.emotionalNeeds.take(8)
                ),
                "personalValues" to profile.values.take(8),
                "futureGoals" to profile.futureGoals.trim().take(500),
                "boundaries" to profile.boundaries.take(10),
                "privacySettings" to mapOf(
                    "showBioPublicly" to profile.privacyShowBioPublicly,
                    "sharePersonalitySummary" to profile.privacySharePersonalitySummary,
                    "notifyDateReminders" to profile.notifyDateReminders,
                    "notifyWeeklyCheckIns" to profile.notifyWeeklyCheckIns,
                    "notifyCommunityEvents" to profile.notifyCommunityEvents
                ),
                "lifestyleInterests" to profile.lifestylePreferences.take(12),
                "editedInsights" to profile.editedInsights.take(6),
                "dismissedInsightIds" to profile.dismissedInsightIds.take(12),
                "testProgress" to mapOf(
                    "currentModule" to profile.currentTestModule.coerceIn(0, 4),
                    "completedModules" to profile.completedTestModules.distinct().take(5),
                    "scenarioAnswers" to safeScenarioAnswers
                ),
                "detailedPreferences" to mapOf(
                    "communicationFrequency" to profile.communicationFrequency.take(100),
                    "personalSpaceNeed" to profile.personalSpaceNeed.take(100),
                    "affectionAndSupport" to profile.affectionAndSupport.take(6),
                    "conflictStyle" to profile.conflictStyle.take(100),
                    "relationshipPace" to profile.relationshipPace.take(100)
                ),
                "customValues" to profile.customValues.map { it.trim().take(40) }.filter { it.isNotEmpty() }.distinct().take(10),
                "lifestyleDetails" to mapOf(
                    "dailyRoutine" to profile.dailyRoutine.take(100),
                    "sleepActivity" to profile.sleepActivity.take(100),
                    "hobbies" to profile.hobbies.take(12),
                    "indoorOutdoorBalance" to profile.indoorOutdoorBalance.take(100),
                    "socialHabits" to profile.socialHabits.take(100),
                    "studyCareerPriority" to profile.studyCareerPriority.take(120)
                ),
                "evolutionTimeline" to profile.evolutionTimeline.take(30).map { it.toMap() },
                "aiInsights" to profile.aiInsights.take(10).map { it.toMap() },
                "matchingPreferences" to profile.matchingPreferences.toMap(),
                "matchFeedback" to profile.matchFeedback.take(30).map { it.toMap() },
                "personalMilestones" to profile.personalMilestones.take(20).map { it.toMap() },
                "soloQuests" to profile.soloQuests.take(20).map { it.toMap() },
                "relationshipStructure" to (RelationshipStructure.fromRaw(profile.relationshipStructure)?.name ?: ""),
                "shareRelationshipStructurePublicly" to profile.shareRelationshipStructurePublicly,
                "optionalAgeBand" to profile.optionalAgeBand.trim().take(48),
                "optionalCampusAffiliation" to profile.optionalCampusAffiliation.trim().take(48),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!privateSnap.exists()) {
                privatePayload["userId"] = uid
                privatePayload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(privateRef, privatePayload)
            } else {
                batch.update(privateRef, privatePayload)
            }

            // 3. /publishedProfiles/{uid} (only explicitly approved public fields; never private questionnaire answers)
            val isDiscoverable = profile.onboardingCompleted &&
                !profile.accountPaused &&
                profile.publishToDiscover &&
                safeMode == RelationshipMode.DATING.name
            val approvedBio = if (profile.privacyShowBioPublicly) cleanBio else ""
            val publicSummary = if (profile.privacySharePersonalitySummary) {
                "Communication style: ${profile.communicationStyle.take(60)}".take(300)
            } else {
                ""
            }
            val safePublicStructure = if (profile.shareRelationshipStructurePublicly) {
                RelationshipStructure.fromRaw(profile.relationshipStructure)?.name ?: ""
            } else {
                ""
            }
            val publishedPayload = mutableMapOf<String, Any>(
                "published" to isDiscoverable,
                "approvedPublicProfileFields" to mapOf(
                    "displayName" to cleanName,
                    "profilePhoto" to cleanPhoto,
                    "bio" to approvedBio
                ),
                "interests" to profile.lifestylePreferences.take(8),
                "publicPersonalitySummary" to publicSummary,
                "relationshipIntent" to safeIntention,
                "relationshipStructure" to safePublicStructure,
                "values" to profile.values.take(8),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!publishedSnap.exists()) {
                publishedPayload["userId"] = uid
                publishedPayload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(publishedRef, publishedPayload)
            } else {
                batch.update(publishedRef, publishedPayload)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // 4–5. Registrations query (community events & moderation live in CommunityEventRepository)
    // -----------------------------------------------------------------------
    fun observeMyRegistrations(userId: String): Flow<List<EventRegistration>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "eventRegistrations"
        emitAll(
            db.collection("eventRegistrations")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        EventRegistration::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    // -----------------------------------------------------------------------
    // 6. datePlans (top-level, participant-scoped)
    // -----------------------------------------------------------------------
    fun observeDatePlans(userId: String): Flow<List<DatePlan>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "datePlans"
        emitAll(
            db.collection("datePlans")
                .whereArrayContains("participants", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DatePlan::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createDatePlan(plan: DatePlan): Result<Unit> {
        var docPath = "datePlans"
        return try {
            val uid = requireUserId()
            val partner = plan.partnerName.trim()
            val activity = plan.primaryActivityTitle.trim()
            val location = plan.location.trim()
            val dateTime = plan.dateTime.trim()
            require(partner.isNotEmpty() && partner.length <= 60) { "Partner name must be 1–60 characters." }
            require(activity.isNotEmpty() && activity.length <= 100) { "Activity title must be 1–100 characters." }
            require(location.isNotEmpty() && location.length <= 100) { "Location must be 1–100 characters." }
            require(dateTime.isNotEmpty() && dateTime.length <= 60) { "Date & time must be 1–60 characters." }

            val participants = plan.participants
                .filter { it.isNotBlank() }
                .distinct()
                .let { if (it.contains(uid)) it else listOf(uid) + it }
                .take(2)
            participants.filter { it != uid }.forEach { otherUid ->
                requireNotBlocked(uid, otherUid)
            }

            val docRef = db.collection("datePlans").document()
            docPath = docRef.path

            val safeActivities = plan.proposedActivities
                .map { it.trim().take(100) }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf(activity) }
                .take(8)

            val payload = mapOf(
                "creatorId" to uid,
                "participants" to participants,
                "partnerName" to partner,
                "location" to location,
                "venueCategory" to plan.venueCategory.take(40),
                "proposedActivities" to safeActivities,
                "budget" to BudgetTier.fromRaw(plan.budget).name,
                "dateTime" to dateTime,
                "notes" to plan.notes.trim().take(400),
                "buddyModeFriendly" to plan.buddyModeFriendly,
                "confirmationStatus" to PlanStatus.fromRaw(plan.confirmationStatus).name,
                "participantInputs" to plan.participantInputs,
                "proposedOptions" to plan.proposedOptions.take(12),
                "selectedOptionId" to plan.selectedOptionId.take(64),
                "cancellationNote" to plan.cancellationNote.take(300),
                "lastChangeNote" to plan.lastChangeNote.take(300),
                "partnerInterests" to plan.partnerInterests.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitDateParticipantInput(
        planId: String,
        input: ParticipantDateInput
    ): Result<Unit> {
        var docPath = "datePlans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank()) { "Plan ID must not be blank." }
            val docRef = db.collection("datePlans").document(planId)
            docPath = docRef.path
            val snap = docRef.get().await()
            val existingInputs = (snap.get("participantInputs") as? Map<*, *>)
                ?.entries
                ?.mapNotNull { (k, v) ->
                    val key = k as? String
                    val value = v as? Map<*, *>
                    if (key != null && value != null) key to ParticipantDateInput.fromMap(value).toMap() else null
                }?.toMap().orEmpty()
            val updatedInputs = existingInputs.toMutableMap().apply {
                this[uid] = input.copy(userId = uid).toMap()
            }
            docRef.update(
                mapOf(
                    "participantInputs" to updatedInputs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun proposeDateOption(
        planId: String,
        existingOptions: List<DateActivityOption>,
        option: DateActivityOption
    ): Result<Unit> {
        var docPath = "datePlans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank()) { "Plan ID must not be blank." }
            require(option.title.isNotBlank()) { "Activity title must not be empty." }
            val cleanOption = option.copy(
                id = option.id.ifBlank { "opt_${System.currentTimeMillis()}" }.take(64),
                title = option.title.trim().take(100),
                venueHint = option.venueHint.trim().take(100),
                suggestedByUid = uid,
                votes = (option.votes + uid).distinct().take(2)
            )
            val updated = (existingOptions + cleanOption).takeLast(12)
            val docRef = db.collection("datePlans").document(planId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "proposedOptions" to updated.map { it.toMap() },
                    "proposedActivities" to updated.map { it.title }.distinct().take(8),
                    "confirmationStatus" to PlanStatus.PROPOSED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun voteDateOption(
        planId: String,
        existingOptions: List<DateActivityOption>,
        optionId: String
    ): Result<Unit> {
        var docPath = "datePlans/$planId"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank()) { "Plan ID must not be blank." }
            val updated = existingOptions.map { opt ->
                if (opt.id == optionId) {
                    val nextVotes = if (opt.votes.contains(uid)) opt.votes - uid else (opt.votes + uid).distinct().take(2)
                    opt.copy(votes = nextVotes)
                } else {
                    opt
                }
            }
            val topOption = updated.maxByOrNull { it.votes.size }
            val updates = mutableMapOf<String, Any>(
                "proposedOptions" to updated.map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (topOption != null && topOption.votes.isNotEmpty()) {
                updates["selectedOptionId"] = topOption.id.take(64)
            }
            val docRef = db.collection("datePlans").document(planId)
            docPath = docRef.path
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSharedDateDetails(
        planId: String,
        dateTime: String,
        location: String,
        proposedActivities: List<String>,
        notes: String,
        changeNote: String,
        newStatus: PlanStatus,
        selectedOptionId: String = "",
        cancellationNote: String = ""
    ): Result<Unit> {
        var docPath = "datePlans/$planId"
        return try {
            requireUserId()
            require(planId.isNotBlank()) { "Plan ID must not be blank." }
            val cleanActivities = proposedActivities.map { it.trim().take(100) }.filter { it.isNotEmpty() }.take(8)
            val updates = mutableMapOf<String, Any>(
                "dateTime" to dateTime.trim().ifBlank { "Flexible this week" }.take(60),
                "location" to location.trim().ifBlank { "Public cafe or park" }.take(100),
                "notes" to notes.trim().take(400),
                "lastChangeNote" to changeNote.trim().take(300),
                "confirmationStatus" to newStatus.name,
                "selectedOptionId" to selectedOptionId.trim().take(64),
                "cancellationNote" to cancellationNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanActivities.isNotEmpty()) {
                updates["proposedActivities"] = cleanActivities
            }
            val docRef = db.collection("datePlans").document(planId)
            docPath = docRef.path
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDatePlanStatus(planId: String, newStatus: PlanStatus): Result<Unit> {
        var docPath = "datePlans/$planId"
        return try {
            requireUserId()
            require(planId.isNotBlank()) { "Plan ID must not be blank." }
            val docRef = db.collection("datePlans").document(planId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "confirmationStatus" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDatePlan(planId: String): Result<Unit> {
        var docPath = "datePlans/$planId"
        return try {
            requireUserId()
            require(planId.isNotBlank()) { "Plan ID must not be blank." }
            val docRef = db.collection("datePlans").document(planId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // 7. relationships (two-party mutual consent gate)
    // -----------------------------------------------------------------------
    fun observeRelationships(userId: String): Flow<List<SharedRelationship>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "relationships"
        emitAll(
            db.collection("relationships")
                .whereArrayContains("memberIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SharedRelationship::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun inviteRelationship(partnerUid: String, partnerLabel: String): Result<Unit> {
        var docPath = "relationships"
        return try {
            val uid = requireUserId()
            val cleanPartner = partnerUid.trim()
            require(cleanPartner.isNotEmpty() && cleanPartner != uid) {
                "Enter a valid partner Member ID different from your own."
            }
            require(cleanPartner.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Partner Member ID contains unsupported characters."
            }
            requireNotBlocked(uid, cleanPartner)

            val docRef = db.collection("relationships").document()
            docPath = docRef.path
            val payload = mapOf(
                "memberIds" to listOf(uid, cleanPartner),
                "initiatorId" to uid,
                "partnerId" to cleanPartner,
                "partnerLabel" to partnerLabel.trim().ifBlank { "Partner" }.take(60),
                "initiatorConsented" to true,
                "partnerConsented" to false,
                "status" to SharedRelationshipStatus.PENDING_CONSENT.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptRelationshipConsent(relationshipId: String): Result<Unit> {
        var docPath = "relationships/$relationshipId"
        return try {
            requireUserId()
            require(relationshipId.isNotBlank()) { "Relationship ID must not be blank." }
            val docRef = db.collection("relationships").document(relationshipId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "partnerConsented" to true,
                    "status" to SharedRelationshipStatus.ACTIVE.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSharedRelationshipJourney(
        relationshipId: String,
        milestones: List<RelationshipMilestoneItem>,
        coupleQuests: List<CoupleQuestItem>
    ): Result<Unit> {
        var docPath = "relationships/$relationshipId"
        return try {
            requireUserId()
            require(relationshipId.isNotBlank()) { "Relationship ID must not be blank." }
            val docRef = db.collection("relationships").document(relationshipId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "milestones" to milestones.take(20).map { it.toMap() },
                    "coupleQuests" to coupleQuests.take(20).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmExclusiveGraduation(
        relationship: SharedRelationship,
        dateLabel: String
    ): Result<Unit> {
        var docPath = "relationships/${relationship.relationshipId}"
        return try {
            val uid = requireUserId()
            require(relationship.relationshipId.isNotBlank()) { "Relationship ID must not be blank." }
            require(
                relationship.status == SharedRelationshipStatus.ACTIVE.name &&
                    relationship.initiatorConsented &&
                    relationship.partnerConsented
            ) {
                "Both partners must belong to an active Relationship Space before confirming graduation."
            }
            val updatedUids = (relationship.graduationConfirmedUids + uid).distinct().take(2)
            val graduatedDate = if (updatedUids.size >= 2) dateLabel.take(40) else relationship.graduatedAtLabel.take(40)
            val docRef = db.collection("relationships").document(relationship.relationshipId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "graduationConfirmedUids" to updatedUids,
                    "graduatedAtLabel" to graduatedDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun endRelationship(relationshipId: String): Result<Unit> {
        var docPath = "relationships/$relationshipId"
        return try {
            requireUserId()
            require(relationshipId.isNotBlank()) { "Relationship ID must not be blank." }
            val docRef = db.collection("relationships").document(relationshipId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to SharedRelationshipStatus.ENDED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // 7B. relationshipAgreements (explicit consent from every affected partner)
    // -----------------------------------------------------------------------
    fun observeRelationshipAgreements(userId: String): Flow<List<RelationshipAgreement>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "relationshipAgreements"
        emitAll(
            db.collection("relationshipAgreements")
                .whereArrayContains("affectedPartnerIds", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RelationshipAgreement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun proposeAgreement(
        relationship: SharedRelationship,
        category: AgreementCategory,
        title: String,
        terms: String,
        adultBoundaryOptIn: Boolean,
        consentDateLabel: String,
        isUserAdultConfirmed: Boolean
    ): Result<Unit> {
        var docPath = "relationshipAgreements"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanTerms = terms.trim().take(1000)
            require(cleanTitle.isNotEmpty()) { "Agreement title must not be empty." }
            require(cleanTerms.isNotEmpty()) { "Agreement details must not be empty." }
            require(
                relationship.status == SharedRelationshipStatus.ACTIVE.name &&
                    relationship.initiatorConsented &&
                    relationship.partnerConsented &&
                    relationship.memberIds.contains(uid)
            ) {
                "Both partners must activate a Relationship Space before proposing shared agreements."
            }
            if (category.requiresExplicitAdultOptIn) {
                require(isUserAdultConfirmed && adultBoundaryOptIn) {
                    "Sexual boundary agreements are optional and require adult 18+ confirmation plus explicit opt-in."
                }
            }

            val docRef = db.collection("relationshipAgreements").document()
            docPath = docRef.path
            val payload = mapOf(
                "relationshipId" to relationship.relationshipId,
                "affectedPartnerIds" to relationship.memberIds,
                "category" to category.name,
                "title" to cleanTitle,
                "terms" to cleanTerms,
                "proposedByUid" to uid,
                "lastEditedByUid" to uid,
                "consentedUids" to listOf(uid),
                "consentDates" to mapOf(uid to consentDateLabel.take(40)),
                "version" to 1,
                "status" to AgreementStatus.PROPOSED.name,
                "adultBoundaryOptIn" to (if (category.requiresExplicitAdultOptIn) adultBoundaryOptIn else false),
                "revokedByUid" to "",
                "revokedAtLabel" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun consentToAgreement(
        agreement: RelationshipAgreement,
        consentDateLabel: String
    ): Result<Unit> {
        var docPath = "relationshipAgreements/${agreement.agreementId}"
        return try {
            val uid = requireUserId()
            require(agreement.agreementId.isNotBlank()) { "Agreement ID must not be blank." }
            require(agreement.affectedPartnerIds.contains(uid)) { "Only affected partners can consent." }
            require(agreement.parsedStatus != AgreementStatus.REVOKED) { "Cannot consent to a revoked agreement." }
            require(!agreement.consentedUids.contains(uid)) { "You have already recorded your consent for this version." }

            val updatedConsented = (agreement.consentedUids + uid).distinct()
            val updatedDates = agreement.consentDates.toMutableMap().apply {
                this[uid] = consentDateLabel.take(40)
            }
            val nextStatus = if (agreement.affectedPartnerIds.all { updatedConsented.contains(it) }) {
                AgreementStatus.APPROVED.name
            } else {
                AgreementStatus.PROPOSED.name
            }

            val docRef = db.collection("relationshipAgreements").document(agreement.agreementId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "consentedUids" to updatedConsented,
                    "consentDates" to updatedDates,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reviseAgreement(
        agreement: RelationshipAgreement,
        category: AgreementCategory,
        title: String,
        terms: String,
        adultBoundaryOptIn: Boolean,
        consentDateLabel: String,
        isUserAdultConfirmed: Boolean
    ): Result<Unit> {
        var docPath = "relationshipAgreements/${agreement.agreementId}"
        return try {
            val uid = requireUserId()
            require(agreement.agreementId.isNotBlank()) { "Agreement ID must not be blank." }
            require(agreement.parsedStatus != AgreementStatus.REVOKED) { "Revoked agreements cannot be edited; propose a new one instead." }
            val cleanTitle = title.trim().take(120)
            val cleanTerms = terms.trim().take(1000)
            require(cleanTitle.isNotEmpty() && cleanTerms.isNotEmpty()) { "Title and terms must not be empty." }
            if (category.requiresExplicitAdultOptIn) {
                require(isUserAdultConfirmed && adultBoundaryOptIn) {
                    "Sexual boundary agreements require adult 18+ confirmation and explicit opt-in."
                }
            }

            val docRef = db.collection("relationshipAgreements").document(agreement.agreementId)
            docPath = docRef.path
            // Editing ALWAYS resets approvals to only the editor so nothing silently changes without fresh partner consent
            docRef.update(
                mapOf(
                    "category" to category.name,
                    "title" to cleanTitle,
                    "terms" to cleanTerms,
                    "lastEditedByUid" to uid,
                    "consentedUids" to listOf(uid),
                    "consentDates" to mapOf(uid to consentDateLabel.take(40)),
                    "version" to (agreement.version + 1),
                    "status" to AgreementStatus.PROPOSED.name,
                    "adultBoundaryOptIn" to (if (category.requiresExplicitAdultOptIn) adultBoundaryOptIn else false),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun revokeAgreement(
        agreementId: String,
        revokedDateLabel: String
    ): Result<Unit> {
        var docPath = "relationshipAgreements/$agreementId"
        return try {
            val uid = requireUserId()
            require(agreementId.isNotBlank()) { "Agreement ID must not be blank." }
            val docRef = db.collection("relationshipAgreements").document(agreementId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to AgreementStatus.REVOKED.name,
                    "revokedByUid" to uid,
                    "revokedAtLabel" to revokedDateLabel.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // 8. reflections (strict privateAnswers isolation + mutual-consent sharing)
    // -----------------------------------------------------------------------
    fun observeReflections(userId: String): Flow<List<RelationshipReflection>> {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "reflections"

        val ownFlow = flow {
            emitAll(
                db.collection("reflections")
                    .whereEqualTo("userId", userId)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            RelationshipReflection::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        handleStreamError(error, OperationType.LIST, path, userId)
                        throw error
                    }
            )
        }

        val sharedFlow = flow {
            emitAll(
                db.collection("reflections")
                    .whereArrayContains("relationshipMemberIds", userId)
                    .whereEqualTo("sharedOnly", true)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            RelationshipReflection::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        handleStreamError(error, OperationType.LIST, path, userId)
                        throw error
                    }
            )
        }

        return combine(ownFlow, sharedFlow) { own, shared ->
            (own + shared)
                .distinctBy { it.reflectionId }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun createReflection(
        type: ReflectionType,
        title: String,
        feelingTone: String,
        promptResponse: String,
        appreciationNote: String,
        sharedGoal: String,
        activeRelationship: SharedRelationship?,
        shareWithPartner: Boolean
    ): Result<Unit> {
        var docPath = "reflections"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanResponse = promptResponse.trim()
            val cleanTone = feelingTone.trim().ifBlank { "Grounded" }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 100) { "Title must be 1–100 characters." }
            require(cleanResponse.isNotEmpty() && cleanResponse.length <= 800) { "Reflection must be 1–800 characters." }
            require(cleanTone.length <= 40) { "Feeling tone must be 1–40 characters." }

            if (shareWithPartner) {
                require(
                    activeRelationship != null &&
                        activeRelationship.status == SharedRelationshipStatus.ACTIVE.name &&
                        activeRelationship.initiatorConsented &&
                        activeRelationship.partnerConsented
                ) {
                    "Both partners must consent to an active Relationship Space before sharing entries."
                }
            }

            val answersMap = buildMap<String, String> {
                put("promptResponse", cleanResponse)
                put("feelingTone", cleanTone)
                val appNote = appreciationNote.trim().take(500)
                if (appNote.isNotEmpty()) put("appreciationNote", appNote)
                val goalText = sharedGoal.trim().take(300)
                if (goalText.isNotEmpty()) put("sharedGoal", goalText)
            }

            val memberIds = if (shareWithPartner && activeRelationship != null) {
                activeRelationship.memberIds
            } else {
                listOf(uid)
            }
            val relId = if (shareWithPartner && activeRelationship != null) {
                activeRelationship.relationshipId
            } else {
                ""
            }

            val docRef = db.collection("reflections").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "relationshipId" to relId,
                "relationshipMemberIds" to memberIds,
                "sharedOnly" to shareWithPartner,
                "reflectionType" to type.name,
                "title" to cleanTitle,
                "feelingTone" to cleanTone,
                "privateAnswers" to if (shareWithPartner) emptyMap<String, String>() else answersMap,
                "sharedAnswers" to if (shareWithPartner) answersMap else emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Always stores full private answers in an owner-only document (`sharedOnly = false`).
     * Only if `createSharedSummary` is true AND an ACTIVE mutually-consented relationship exists
     * AND the user explicitly selected at least one field to share, writes a second separate
     * summary document containing strictly those selected fields (`privateAnswers = emptyMap()`).
     */
    suspend fun createStructuredReflection(
        type: ReflectionType,
        title: String,
        feelingTone: String,
        privateAnswers: Map<String, String>,
        sharedAnswers: Map<String, String>,
        activeRelationship: SharedRelationship?,
        createSharedSummary: Boolean
    ): Result<Unit> {
        var docPath = "reflections"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanTone = feelingTone.trim().ifBlank { "Grounded" }.take(40)
            require(cleanTitle.isNotEmpty()) { "Title must not be empty." }
            val sanitizedPrivate = privateAnswers
                .filterValues { it.isNotBlank() }
                .mapValues { (_, v) -> v.trim().take(800) }
            val sanitizedShared = sharedAnswers
                .filterValues { it.isNotBlank() }
                .mapValues { (_, v) -> v.trim().take(800) }

            if (createSharedSummary && sanitizedShared.isNotEmpty()) {
                require(
                    activeRelationship != null &&
                        activeRelationship.status == SharedRelationshipStatus.ACTIVE.name &&
                        activeRelationship.initiatorConsented &&
                        activeRelationship.partnerConsented
                ) {
                    "Both partners must consent to an active Relationship Space before sharing reflections."
                }
            }

            val batch = db.batch()
            val privateRef = db.collection("reflections").document()
            docPath = privateRef.path
            batch.set(
                privateRef,
                mapOf(
                    "userId" to uid,
                    "relationshipId" to (activeRelationship?.relationshipId ?: ""),
                    "relationshipMemberIds" to listOf(uid),
                    "sharedOnly" to false,
                    "reflectionType" to type.name,
                    "title" to cleanTitle,
                    "feelingTone" to cleanTone,
                    "privateAnswers" to sanitizedPrivate,
                    "sharedAnswers" to emptyMap<String, String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (createSharedSummary && activeRelationship != null && sanitizedShared.isNotEmpty()) {
                val sharedRef = db.collection("reflections").document()
                batch.set(
                    sharedRef,
                    mapOf(
                        "userId" to uid,
                        "relationshipId" to activeRelationship.relationshipId,
                        "relationshipMemberIds" to activeRelationship.memberIds,
                        "sharedOnly" to true,
                        "reflectionType" to type.name,
                        "title" to "$cleanTitle (Shared Takeaways)".take(100),
                        "feelingTone" to cleanTone,
                        "privateAnswers" to emptyMap<String, String>(),
                        "sharedAnswers" to sanitizedShared,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReflection(reflectionId: String): Result<Unit> {
        var docPath = "reflections/$reflectionId"
        return try {
            requireUserId()
            require(reflectionId.isNotBlank()) { "Reflection ID must not be blank." }
            val docRef = db.collection("reflections").document(reflectionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Full Data Deletion across all collections
    // -----------------------------------------------------------------------
    suspend fun deleteAllUserData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()

            val queries = coroutineScope {
                val reflectionsDeferred = async { db.collection("reflections").whereEqualTo("userId", uid).get().await() }
                val plansDeferred = async { db.collection("datePlans").whereArrayContains("participants", uid).get().await() }
                val regsDeferred = async { db.collection("eventRegistrations").whereEqualTo("userId", uid).get().await() }
                val invitesDeferred = async { db.collection("eventFriendInvites").whereEqualTo("inviterUid", uid).get().await() }
                val blocksDeferred = async { db.collection("safetyBlocks").whereEqualTo("blockerId", uid).get().await() }
                val reportsDeferred = async { db.collection("safetyReports").whereEqualTo("reporterId", uid).get().await() }
                val feedbackDeferred = async { db.collection("eventFeedback").whereEqualTo("userId", uid).get().await() }
                val eventsDeferred = async { db.collection("events").whereEqualTo("hostId", uid).get().await() }
                val agreementsDeferred = async { db.collection("relationshipAgreements").whereArrayContains("affectedPartnerIds", uid).get().await() }
                val relsDeferred = async { db.collection("relationships").whereArrayContains("memberIds", uid).get().await() }
                listOf(
                    reflectionsDeferred,
                    plansDeferred,
                    regsDeferred,
                    invitesDeferred,
                    blocksDeferred,
                    reportsDeferred,
                    feedbackDeferred,
                    eventsDeferred,
                    agreementsDeferred,
                    relsDeferred
                ).awaitAll()
            }

            val ownReflections = queries[0]
            val myPlans = queries[1]
            val directDeleteRefs = mutableListOf(
                db.collection("publishedProfiles").document(uid),
                db.collection("privateProfiles").document(uid),
                db.collection("users").document(uid)
            )
            directDeleteRefs.addAll(ownReflections.documents.map { it.reference })
            for (snap in queries.drop(2)) {
                directDeleteRefs.addAll(snap.documents.map { it.reference })
            }

            val planUpdates = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            myPlans.documents.forEach { snap ->
                val status = snap.getString("confirmationStatus").orEmpty()
                if (snap.getString("creatorId") == uid) {
                    directDeleteRefs.add(snap.reference)
                } else if (status != PlanStatus.COMPLETED.name && status != PlanStatus.CANCELLED.name) {
                    val inputs = (snap.get("participantInputs") as? Map<*, *>)
                        ?.entries
                        ?.mapNotNull { (k, v) ->
                            val key = k as? String
                            if (key != null && key != uid && v != null) key to v else null
                        }?.toMap().orEmpty()
                    planUpdates.add(
                        snap.reference to mapOf(
                            "participantInputs" to inputs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            // Execute deletions and plan updates in Firestore batches (max 450 ops per batch)
            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            directDeleteRefs.forEach { ref -> ops.add { batch -> batch.delete(ref) } }
            planUpdates.forEach { (ref, payload) -> ops.add { batch -> batch.update(ref, payload) } }
            ops.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
