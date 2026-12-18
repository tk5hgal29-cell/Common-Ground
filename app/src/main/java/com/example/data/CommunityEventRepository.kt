package com.example.data

import com.example.model.AttendanceStatus
import com.example.model.BudgetTier
import com.example.model.CheckInStatus
import com.example.model.CommunityActivityType
import com.example.model.CommunityEvent
import com.example.model.EventDateWindow
import com.example.model.EventFeedback
import com.example.model.EventFriendInvite
import com.example.model.EventRegistration
import com.example.model.EventStatus
import com.example.model.HostRole
import com.example.model.PilotAggregationEngine
import com.example.model.PilotCohortMetrics
import com.example.model.RegistrationStatus
import com.example.model.SafetyBlock
import com.example.model.SafetyReport
import com.example.model.SafetyTargetType
import com.example.model.SocialAtmosphere
import com.example.model.VenueCommunityStats
import com.example.model.VerifiedHostRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CommunityEventRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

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

    fun resolveHostRole(verifiedHosts: List<VerifiedHostRecord>): HostRole {
        val user = auth.currentUser ?: return HostRole.REGULAR_USER
        val email = user.email.orEmpty()
        if (user.isEmailVerified && email.equals(PLATFORM_ADMIN_EMAIL, ignoreCase = true)) {
            return HostRole.PLATFORM_ADMIN
        }
        val uid = user.uid
        if (verifiedHosts.any { it.userId == uid && it.active }) {
            return HostRole.VERIFIED_HOST
        }
        return HostRole.REGULAR_USER
    }

    // -----------------------------------------------------------------------
    // Events (Public OPEN/FULL + Own Proposals + Admin Moderation Queue)
    // -----------------------------------------------------------------------
    fun observePublicEvents(): Flow<List<CommunityEvent>> = flow {
        val path = "events"
        emitAll(
            db.collection("events")
                .whereIn("status", listOf(EventStatus.OPEN.name, EventStatus.FULL.name))
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyHostedOrProposedEvents(userId: String): Flow<List<CommunityEvent>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "events(host=$userId)"
        emitAll(
            db.collection("events")
                .whereEqualTo("hostId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePendingApprovalQueue(isAdmin: Boolean): Flow<List<CommunityEvent>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        val path = "events(PENDING_APPROVAL)"
        emitAll(
            db.collection("events")
                .whereEqualTo("status", EventStatus.PENDING_APPROVAL.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun submitOrPublishEvent(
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
        safetyInformation: String,
        callerRole: HostRole
    ): Result<EventStatus> {
        var docPath = "events"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanLoc = location.trim()
            val cleanDate = date.trim()
            val cleanSafety = safetyInformation.trim()
            val cleanCoHostId = coHostId.trim().ifBlank { "cohost_${uid.take(12)}" }.take(128)
            val cleanCoHostName = coHostName.trim().ifBlank { "Community Co-Host" }.take(60)
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 100) { "Title must be 1–100 characters." }
            require(cleanDesc.isNotEmpty() && cleanDesc.length <= 500) { "Description must be 1–500 characters." }
            require(cleanLoc.isNotEmpty() && cleanLoc.length <= 120) { "Public venue location is required." }
            require(cleanDate.isNotEmpty() && cleanDate.length <= 60) { "Date & time is required." }
            require(cleanSafety.isNotEmpty() && cleanSafety.length <= 300) { "Safety guidelines are required." }

            // Regular members cannot publish unrestricted public events directly in the MVP
            val targetStatus = if (callerRole == HostRole.PLATFORM_ADMIN || callerRole == HostRole.VERIFIED_HOST) {
                EventStatus.OPEN
            } else {
                EventStatus.PENDING_APPROVAL
            }
            val safeCapacity = if (targetStatus == EventStatus.PENDING_APPROVAL) {
                capacity.coerceIn(4, 6)
            } else {
                capacity.coerceIn(4, 12)
            }

            val docRef = db.collection("events").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "description" to cleanDesc,
                "location" to cleanLoc,
                "category" to activityType.label,
                "date" to cleanDate,
                "capacity" to safeCapacity,
                "hostId" to uid,
                "coHostIds" to listOf(cleanCoHostId),
                "status" to targetStatus.name,
                "safetyInformation" to cleanSafety,
                "regionId" to regionId.take(64),
                "venueId" to venueId.take(128),
                "isPublicVenue" to true,
                "activityType" to activityType.name,
                "hostDisplayName" to hostDisplayName.trim().ifBlank { "Community Host" }.take(60),
                "coHostDisplayNames" to listOf(cleanCoHostName),
                "registeredCount" to 0,
                "costLabel" to costLabel.trim().ifBlank { budgetTier.badge }.take(40),
                "budgetTier" to budgetTier.name,
                "atmosphere" to atmosphere.name,
                "dateWindow" to dateWindow.name,
                "distanceKm" to distanceKm.coerceIn(0.1, 50.0),
                "hostRoleAtCreation" to callerRole.name,
                "approvedByAdminId" to if (targetStatus == EventStatus.OPEN) uid else "",
                "cancellationReason" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(targetStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveEventProposal(eventId: String): Result<Unit> {
        var docPath = "events/$eventId"
        return try {
            val uid = requireUserId()
            db.collection("events").document(eventId).update(
                mapOf(
                    "status" to EventStatus.OPEN.name,
                    "approvedByAdminId" to uid,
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

    suspend fun cancelEvent(eventId: String, reason: String): Result<Unit> {
        var docPath = "events/$eventId"
        return try {
            requireUserId()
            val cleanReason = reason.trim().ifBlank { "Cancelled by host" }.take(200)
            db.collection("events").document(eventId).update(
                mapOf(
                    "status" to EventStatus.CANCELLED.name,
                    "cancellationReason" to cleanReason,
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
    // Registrations + Check-in / Check-out
    // -----------------------------------------------------------------------
    fun observeHostedEventRegistrations(hostUid: String): Flow<List<EventRegistration>> = flow {
        require(hostUid.isNotBlank()) { "hostUid must not be blank" }
        val path = "eventRegistrations(host=$hostUid)"
        emitAll(
            db.collection("eventRegistrations")
                .whereEqualTo("hostId", hostUid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EventRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, hostUid)
                    throw error
                }
        )
    }

    suspend fun registerOrUpdateRsvp(
        event: CommunityEvent,
        targetStatus: RegistrationStatus,
        participantName: String,
        invitedByCode: String = ""
    ): Result<Unit> {
        var docPath = "eventRegistrations"
        return try {
            val uid = requireUserId()
            require(event.eventId.isNotBlank()) { "Event ID missing." }
            val regId = "${event.eventId}_$uid"
            val regRef = db.collection("eventRegistrations").document(regId)
            val eventRef = db.collection("events").document(event.eventId)
            docPath = regRef.path

            val snap = regRef.get().await()
            val prevStatus = snap.getString("registrationStatus")
            val delta = when {
                prevStatus != RegistrationStatus.REGISTERED.name && targetStatus == RegistrationStatus.REGISTERED -> 1
                prevStatus == RegistrationStatus.REGISTERED.name && targetStatus != RegistrationStatus.REGISTERED -> -1
                else -> 0
            }

            if (!snap.exists()) {
                val payload = mapOf(
                    "eventId" to event.eventId,
                    "userId" to uid,
                    "hostId" to event.hostId,
                    "coHostIds" to event.coHostIds.take(5),
                    "registrationStatus" to targetStatus.name,
                    "attendanceStatus" to AttendanceStatus.PENDING.name,
                    "checkInStatus" to CheckInStatus.NOT_CHECKED_IN.name,
                    "checkedInAtLabel" to "",
                    "checkedOutAtLabel" to "",
                    "invitedByCode" to invitedByCode.take(64),
                    "participantLabel" to participantName.trim().ifBlank { "Member" }.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                regRef.set(payload).await()
            } else {
                regRef.update(
                    mapOf(
                        "registrationStatus" to targetStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (delta != 0) {
                val newCount = (event.registeredCount + delta).coerceIn(0, event.capacity)
                val nextEventStatus = if (newCount >= event.capacity) EventStatus.FULL.name else EventStatus.OPEN.name
                eventRef.update(
                    mapOf(
                        "registeredCount" to newCount,
                        "status" to nextEventStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (event.venueId.isNotBlank() && delta != 0) {
                bumpVenueRegistrationAggregate(
                    venueId = event.venueId,
                    venueName = event.location,
                    regionId = event.regionId,
                    regDelta = if (delta > 0) 1 else 0,
                    cancelDelta = if (delta < 0) 1 else 0
                )
            }
            if (delta > 0) {
                recordPilotCounter(mapOf("eventRegistrations" to 1L))
            } else if (delta < 0) {
                recordPilotCounter(mapOf("eventCancellations" to 1L))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCheckInStatus(eventId: String, nextStatus: CheckInStatus): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val regId = "${eventId}_$uid"
        val docPath = "eventRegistrations/$regId"
        return try {
            val timeLabel = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
            val updates = mutableMapOf<String, Any>(
                "checkInStatus" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus == CheckInStatus.CHECKED_IN) updates["checkedInAtLabel"] = timeLabel
            if (nextStatus == CheckInStatus.CHECKED_OUT) updates["checkedOutAtLabel"] = timeLabel
            db.collection("eventRegistrations").document(regId).update(updates).await()
            if (nextStatus == CheckInStatus.CHECKED_IN) {
                recordPilotCounter(mapOf("eventAttendance" to 1L))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAttendeeAttendance(registrationId: String, attendance: AttendanceStatus): Result<Unit> {
        val docPath = "eventRegistrations/$registrationId"
        return try {
            requireUserId()
            db.collection("eventRegistrations").document(registrationId).update(
                mapOf(
                    "attendanceStatus" to attendance.name,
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
    // Verified Hosts (Admin-Managed)
    // -----------------------------------------------------------------------
    fun observeVerifiedHosts(): Flow<List<VerifiedHostRecord>> = flow {
        val path = "verifiedHosts"
        emitAll(
            db.collection("verifiedHosts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VerifiedHostRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun grantVerifiedHost(targetUid: String, displayName: String, regionId: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val docPath = "verifiedHosts/$cleanUid"
        return try {
            val adminUid = requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid Member ID format." }
            db.collection("verifiedHosts").document(cleanUid).set(
                mapOf(
                    "userId" to cleanUid,
                    "displayName" to displayName.trim().ifBlank { "Verified Host" }.take(60),
                    "regionId" to regionId.take(64),
                    "grantedByAdminId" to adminUid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Bring a Friend (Independent Account & Privacy Enforced)
    // -----------------------------------------------------------------------
    fun observeMyFriendInvites(userId: String): Flow<List<EventFriendInvite>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "eventFriendInvites"
        emitAll(
            db.collection("eventFriendInvites")
                .whereEqualTo("inviterUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EventFriendInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createFriendInvite(
        event: CommunityEvent,
        inviterDisplayName: String,
        friendHint: String
    ): Result<EventFriendInvite> {
        val code = "CG_${UUID.randomUUID().toString().replace("-", "").take(8).uppercase()}"
        val docPath = "eventFriendInvites/$code"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "eventId" to event.eventId,
                "eventTitle" to event.title.take(100),
                "regionId" to event.regionId.take(64),
                "inviterUid" to uid,
                "inviterDisplayName" to inviterDisplayName.trim().ifBlank { "Friend" }.take(60),
                "friendLabel" to friendHint.trim().take(60),
                "status" to "ACTIVE",
                "acceptedByUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("eventFriendInvites").document(code).set(payload).await()
            Result.success(
                EventFriendInvite(
                    inviteCode = code,
                    eventId = event.eventId,
                    eventTitle = event.title,
                    regionId = event.regionId,
                    inviterUid = uid,
                    inviterDisplayName = inviterDisplayName,
                    friendLabel = friendHint,
                    status = "ACTIVE"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemFriendInviteAndRegister(
        inviteCode: String,
        ownDisplayName: String
    ): Result<String> {
        val cleanCode = inviteCode.trim().uppercase()
        val docPath = "eventFriendInvites/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9_\\-]{4,32}$"))) { "Enter a valid invite code (e.g. CG_1A2B3C4D)." }
            val inviteSnap = db.collection("eventFriendInvites").document(cleanCode).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invite code not found."))
            }
            val status = inviteSnap.getString("status").orEmpty()
            val inviterUid = inviteSnap.getString("inviterUid").orEmpty()
            val eventId = inviteSnap.getString("eventId").orEmpty()
            if (status != "ACTIVE") {
                return Result.failure(IllegalStateException("This invite has already been used or revoked."))
            }
            if (inviterUid == uid) {
                return Result.failure(IllegalArgumentException("You created this invite — share it with a friend who has their own account."))
            }

            val eventSnap = db.collection("events").document(eventId).get().await()
            val event = eventSnap.toObject(CommunityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Referenced event is no longer available."))

            db.collection("eventFriendInvites").document(cleanCode).update(
                mapOf(
                    "status" to "USED",
                    "acceptedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            registerOrUpdateRsvp(
                event = event,
                targetStatus = RegistrationStatus.REGISTERED,
                participantName = ownDisplayName,
                invitedByCode = cleanCode
            ).getOrThrow()

            Result.success(event.title)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Block & Report Safety Tools
    // -----------------------------------------------------------------------
    fun observeSafetyBlocks(userId: String): Flow<List<SafetyBlock>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "safetyBlocks"
        emitAll(
            db.collection("safetyBlocks")
                .whereEqualTo("blockerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SafetyBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun blockUser(targetUid: String, targetLabel: String, reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val cleanTarget = targetUid.trim()
        val blockId = "${uid}_$cleanTarget"
        val docPath = "safetyBlocks/$blockId"
        return try {
            require(cleanTarget.isNotEmpty() && cleanTarget != uid) { "Cannot block self or empty ID." }
            db.collection("safetyBlocks").document(blockId).set(
                mapOf(
                    "blockerId" to uid,
                    "blockedUserId" to cleanTarget,
                    "blockedLabel" to targetLabel.trim().ifBlank { "Member" }.take(60),
                    "reason" to reason.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordPilotCounter(mapOf("safetyBlocksCount" to 1L))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockId: String): Result<Unit> {
        val docPath = "safetyBlocks/$blockId"
        return try {
            requireUserId()
            db.collection("safetyBlocks").document(blockId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeSafetyReports(userId: String, isAdmin: Boolean): Flow<List<SafetyReport>> = flow {
        val path = "safetyReports"
        val query = if (isAdmin) {
            db.collection("safetyReports")
        } else {
            db.collection("safetyReports").whereEqualTo("reporterId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, if (isAdmin) null else userId)
                    throw error
                }
        )
    }

    suspend fun submitSafetyReport(
        targetType: SafetyTargetType,
        targetId: String,
        targetLabel: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var docPath = "safetyReports"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("safetyReports").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType.name,
                    "targetId" to targetId.trim().take(128),
                    "targetLabel" to targetLabel.trim().ifBlank { "Reported item" }.take(100),
                    "reason" to reason.trim().ifBlank { "Safety concern" }.take(120),
                    "details" to details.trim().take(500),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val pilotSafetyDelta = mutableMapOf("safetyReportsCount" to 1L)
            if (targetType == SafetyTargetType.EVENT) {
                pilotSafetyDelta["eventIncidentsCount"] = 1L
            }
            recordPilotCounter(pilotSafetyDelta)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveSafetyReport(report: SafetyReport, nextStatus: String = "RESOLVED"): Result<Unit> {
        val docPath = "safetyReports/${report.reportId}"
        return try {
            requireUserId()
            require(nextStatus == "REVIEWED" || nextStatus == "RESOLVED") { "Invalid target status." }
            val createdMs = report.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            val elapsedHrs = ((System.currentTimeMillis() - createdMs).coerceAtLeast(60_000L) / 3_600_000.0)
            val roundedHrs = kotlin.math.round(elapsedHrs * 100.0) / 100.0
            db.collection("safetyReports").document(report.reportId).update(
                mapOf(
                    "status" to nextStatus,
                    "moderationResponseHours" to roundedHrs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (report.status == "SUBMITTED") {
                try {
                    db.collection("pilotMetrics").document(PilotCohortMetrics.LIVE_COHORT_DOC_ID).update(
                        mapOf(
                            "moderationResponseHoursSum" to FieldValue.increment(roundedHrs),
                            "moderationResponsesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Live doc may not exist yet; SLA also reads directly when admin opens dashboard
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Opt-In Event Feedback + Anonymized Aggregate Stats
    // -----------------------------------------------------------------------
    fun observeMyEventFeedback(userId: String): Flow<List<EventFeedback>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "eventFeedback"
        emitAll(
            db.collection("eventFeedback")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EventFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeVenueCommunityStats(): Flow<List<VenueCommunityStats>> = flow {
        val path = "venueCommunityStats"
        emitAll(
            db.collection("venueCommunityStats")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VenueCommunityStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun submitOptInFeedback(
        event: CommunityEvent,
        attendanceOutcome: AttendanceStatus,
        satisfactionRating: Int,
        interestedInFutureEvents: Boolean,
        wouldMeetAgain: Boolean,
        optionalNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val feedbackId = "${event.eventId}_$uid"
        val docPath = "eventFeedback/$feedbackId"
        return try {
            val safeRating = satisfactionRating.coerceIn(1, 5)
            val feedbackRef = db.collection("eventFeedback").document(feedbackId)
            val alreadySubmitted = feedbackRef.get().await().exists()

            feedbackRef.set(
                mapOf(
                    "eventId" to event.eventId,
                    "venueId" to event.venueId.take(128),
                    "regionId" to event.regionId.take(64),
                    "userId" to uid,
                    "optedIn" to true,
                    "attendanceOutcome" to attendanceOutcome.name,
                    "satisfactionRating" to safeRating,
                    "interestedInFutureEvents" to interestedInFutureEvents,
                    "wouldMeetAgain" to wouldMeetAgain,
                    "optionalNote" to optionalNote.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val statsVenueId = event.venueId.ifBlank { "venue_sunway_event_hub" }
            if (!alreadySubmitted) {
                val statsRef = db.collection("venueCommunityStats").document(statsVenueId)
                val snap = statsRef.get().await()
                if (!snap.exists()) {
                    statsRef.set(
                        mapOf(
                            "venueName" to event.location.take(120),
                            "regionId" to event.regionId.take(64),
                            "totalEventsCount" to 1,
                            "totalRegistrations" to 1,
                            "totalAttended" to if (attendanceOutcome == AttendanceStatus.ATTENDED) 1 else 0,
                            "totalCancelled" to if (attendanceOutcome == AttendanceStatus.NO_SHOW) 1 else 0,
                            "feedbackCount" to 1,
                            "satisfactionSum" to safeRating,
                            "futureInterestCount" to if (interestedInFutureEvents) 1 else 0,
                            "meetAgainCount" to if (wouldMeetAgain) 1 else 0,
                            "minimumThreshold" to CommunityStatsFormatter.MIN_PUBLIC_THRESHOLD,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    statsRef.update(
                        mapOf(
                            "totalAttended" to FieldValue.increment(if (attendanceOutcome == AttendanceStatus.ATTENDED) 1L else 0L),
                            "totalCancelled" to FieldValue.increment(if (attendanceOutcome == AttendanceStatus.NO_SHOW) 1L else 0L),
                            "feedbackCount" to FieldValue.increment(1L),
                            "satisfactionSum" to FieldValue.increment(safeRating.toLong()),
                            "futureInterestCount" to FieldValue.increment(if (interestedInFutureEvents) 1L else 0L),
                            "meetAgainCount" to FieldValue.increment(if (wouldMeetAgain) 1L else 0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (!alreadySubmitted) {
                val pilotUpdates = mutableMapOf<String, Long>(
                    "eventSatisfactionSum" to safeRating.toLong(),
                    "eventSatisfactionCount" to 1L,
                    "eventMeetAgainTotal" to 1L
                )
                if (wouldMeetAgain) {
                    pilotUpdates["eventMeetAgainYes"] = 1L
                }
                recordPilotCounter(pilotUpdates)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // -----------------------------------------------------------------------
    // Admin-Only Bandar Sunway Pilot Metrics (Aggregate Only, Zero PII)
    // -----------------------------------------------------------------------
    fun observePilotCohortMetrics(isAdmin: Boolean): Flow<List<PilotCohortMetrics>> {
        if (!isAdmin) return kotlinx.coroutines.flow.flowOf(emptyList())
        return flow {
            val path = "pilotMetrics"
            emitAll(
                db.collection("pilotMetrics")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(PilotCohortMetrics::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.weekNumber }
                    }
                    .catch { error ->
                        handleStreamError(error, OperationType.LIST, path, null)
                        throw error
                    }
            )
        }
    }

    suspend fun initializeSunwayPilotMetrics(): Result<Unit> {
        val docPath = "pilotMetrics/${PilotCohortMetrics.LIVE_COHORT_DOC_ID}"
        return try {
            requireUserId()
            val liveRef = db.collection("pilotMetrics").document(PilotCohortMetrics.LIVE_COHORT_DOC_ID)
            val batch = db.batch()
            if (!liveRef.get().await().exists()) {
                batch.set(
                    liveRef,
                    mapOf(
                        "regionId" to "sunway_bandar_sunway",
                        "communityLabel" to "Sunway University & Bandar Sunway",
                        "weekNumber" to 1,
                        "timeframeLabel" to "Week 1",
                        "intentionFocus" to "ALL",
                        "isSampleBenchmark" to false,
                        "minimumThreshold" to PilotCohortMetrics.MIN_DEMOGRAPHIC_COHORT_SIZE,
                        "registrationsStarted" to 0,
                        "registrationsCompleted" to 0,
                        "personalityTestCompleted" to 0,
                        "relationshipProfileCompleted" to 0,
                        "profilesViewed" to 0,
                        "mutualInterests" to 0,
                        "meaningfulConnections" to 0,
                        "relevancePositiveFeedback" to 0,
                        "relevanceTotalFeedback" to 0,
                        "eventViews" to 0,
                        "eventRegistrations" to 0,
                        "eventAttendance" to 0,
                        "eventCancellations" to 0,
                        "eventSatisfactionSum" to 0,
                        "eventSatisfactionCount" to 0,
                        "eventMeetAgainYes" to 0,
                        "eventMeetAgainTotal" to 0,
                        "datePlansCreated" to 0,
                        "datesMutuallyConfirmed" to 0,
                        "datesCompletedByBoth" to 0,
                        "secondDateIntentions" to 0,
                        "weeklyReflectionParticipants" to 0,
                        "coupleModeActivations" to 0,
                        "relationshipGraduations" to 0,
                        "safetyReportsCount" to 0,
                        "safetyBlocksCount" to 0,
                        "eventIncidentsCount" to 0,
                        "moderationResponseHoursSum" to 0.0,
                        "moderationResponsesCount" to 0,
                        "optionalAgeBandCounts" to emptyMap<String, Int>(),
                        "optionalCampusRoleCounts" to emptyMap<String, Int>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            PilotAggregationEngine.sunwayBenchmarkCohorts().forEach { cohort ->
                val ref = db.collection("pilotMetrics").document(cohort.cohortId)
                batch.set(
                    ref,
                    mapOf(
                        "regionId" to cohort.regionId,
                        "communityLabel" to cohort.communityLabel,
                        "weekNumber" to cohort.weekNumber,
                        "timeframeLabel" to cohort.timeframeLabel,
                        "intentionFocus" to cohort.intentionFocus,
                        "isSampleBenchmark" to true,
                        "minimumThreshold" to cohort.minimumThreshold,
                        "registrationsStarted" to cohort.registrationsStarted,
                        "registrationsCompleted" to cohort.registrationsCompleted,
                        "personalityTestCompleted" to cohort.personalityTestCompleted,
                        "relationshipProfileCompleted" to cohort.relationshipProfileCompleted,
                        "profilesViewed" to cohort.profilesViewed,
                        "mutualInterests" to cohort.mutualInterests,
                        "meaningfulConnections" to cohort.meaningfulConnections,
                        "relevancePositiveFeedback" to cohort.relevancePositiveFeedback,
                        "relevanceTotalFeedback" to cohort.relevanceTotalFeedback,
                        "eventViews" to cohort.eventViews,
                        "eventRegistrations" to cohort.eventRegistrations,
                        "eventAttendance" to cohort.eventAttendance,
                        "eventCancellations" to cohort.eventCancellations,
                        "eventSatisfactionSum" to cohort.eventSatisfactionSum,
                        "eventSatisfactionCount" to cohort.eventSatisfactionCount,
                        "eventMeetAgainYes" to cohort.eventMeetAgainYes,
                        "eventMeetAgainTotal" to cohort.eventMeetAgainTotal,
                        "datePlansCreated" to cohort.datePlansCreated,
                        "datesMutuallyConfirmed" to cohort.datesMutuallyConfirmed,
                        "datesCompletedByBoth" to cohort.datesCompletedByBoth,
                        "secondDateIntentions" to cohort.secondDateIntentions,
                        "weeklyReflectionParticipants" to cohort.weeklyReflectionParticipants,
                        "coupleModeActivations" to cohort.coupleModeActivations,
                        "relationshipGraduations" to cohort.relationshipGraduations,
                        "safetyReportsCount" to cohort.safetyReportsCount,
                        "safetyBlocksCount" to cohort.safetyBlocksCount,
                        "eventIncidentsCount" to cohort.eventIncidentsCount,
                        "moderationResponseHoursSum" to cohort.moderationResponseHoursSum,
                        "moderationResponsesCount" to cohort.moderationResponsesCount,
                        "optionalAgeBandCounts" to cohort.optionalAgeBandCounts,
                        "optionalCampusRoleCounts" to cohort.optionalCampusRoleCounts,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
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

    suspend fun recordPilotCounter(increments: Map<String, Long>) {
        if (increments.isEmpty() || auth.currentUser == null) return
        try {
            val payload = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            increments.forEach { (key, delta) ->
                val bounded = if (key == "eventSatisfactionSum") delta.coerceIn(0L, 5L) else delta.coerceIn(0L, 1L)
                if (bounded > 0L) {
                    payload[key] = FieldValue.increment(bounded)
                }
            }
            if (payload.size > 1) {
                db.collection("pilotMetrics")
                    .document(PilotCohortMetrics.LIVE_COHORT_DOC_ID)
                    .update(payload)
                    .await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking aggregate telemetry (live doc initializes when admin opens dashboard)
        }
    }

    private suspend fun bumpVenueRegistrationAggregate(
        venueId: String,
        venueName: String,
        regionId: String,
        regDelta: Int,
        cancelDelta: Int
    ) {
        try {
            val statsRef = db.collection("venueCommunityStats").document(venueId)
            val snap = statsRef.get().await()
            if (!snap.exists()) {
                statsRef.set(
                    mapOf(
                        "venueName" to venueName.take(120),
                        "regionId" to regionId.take(64),
                        "totalEventsCount" to 1,
                        "totalRegistrations" to regDelta.coerceAtLeast(0),
                        "totalAttended" to 0,
                        "totalCancelled" to cancelDelta.coerceAtLeast(0),
                        "feedbackCount" to 0,
                        "satisfactionSum" to 0,
                        "futureInterestCount" to 0,
                        "meetAgainCount" to 0,
                        "minimumThreshold" to CommunityStatsFormatter.MIN_PUBLIC_THRESHOLD,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                statsRef.update(
                    mapOf(
                        "totalRegistrations" to FieldValue.increment(regDelta.toLong()),
                        "totalCancelled" to FieldValue.increment(cancelDelta.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking aggregate update
        }
    }

    companion object {
        const val PLATFORM_ADMIN_EMAIL = "tk5.hgal29@gmail.com"
    }
}
