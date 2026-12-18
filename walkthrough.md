# Security Summary

**Reviewed Files**: 36 Kotlin, Gradle, Manifest, XML, and Firestore security rules/test files
**Issues Resolved**: 10

### Issues Resolved

| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Server-Side 18+ Age Gate | `firestore.rules` | 79–83, 300, 314, 375, 554, 623, 724 | Users with `ageEligibilityStatus == 'UNCONFIRMED'` could only be blocked on the client before publishing profiles or creating events, date plans, relationships, and agreements. | High | Fixed | Added `isAdultConfirmed()` checking `/users/$(uid).ageEligibilityStatus == 'SELF_ATTESTED_18_PLUS'` and enforced it on publishing profiles (`published == true`) and creating `events`, `datePlans`, `relationships`, and `relationshipAgreements`. |
| Co-Host Privilege Escalation | `firestore.rules` | 418–425 | An invited event co-host could update `coHostIds` / `coHostDisplayNames` to add arbitrary third parties with co-host privileges. | High | Fixed | Split event update rules so only the primary `hostId` can modify `coHostIds` and `coHostDisplayNames`, restricting co-hosts to logistics, cancellation, and attendance completion. |
| Unverified Event Counter Mutation | `firestore.rules` | 427–434 | Signed-in users could bump `registeredCount` on an event without proving they hold a deterministic registration document, or mark a non-full event `FULL`. | Medium | Fixed | Required `exists(.../eventRegistrations/{eventId}_{uid})` and enforced strict `registeredCount < capacity => OPEN` / `registeredCount >= capacity => FULL` consistency. |
| Venue Aggregate Stat Spoofing | `firestore.rules` | 994–1063 | Any signed-in user could overwrite immutable venue metadata (`venueName`, `minimumThreshold`) or inflate `venueCommunityStats` counters arbitrarily. | Medium | Fixed | Locked `venueName`, `regionId`, and `minimumThreshold == 5`, constrained creation counts (`totalRegistrations <= 24`, single-event increments `0..1`), and enforced monotonic update bounds (`+0..+1` counts, `+0..+5` `satisfactionSum`). |
| Destructive Ordering on Account Deletion | `MainActivity.kt` | 207–245 | If the Google session was stale, `deleteAllUserData()` deleted Firestore data first and then failed on `authUser.delete()` (`FirebaseAuthRecentLoginRequiredException`), leaving a signed-in shell account without data recovery. | High | Fixed | Checked `lastSignInTimestamp` freshness and triggered Credential Manager `reauthenticateWithGoogle()` **before** deleting Firestore data, plus added recovery retry if `FirebaseAuthRecentLoginRequiredException` still triggers. |
| Partner Plan Residue on Deletion | `CommonGroundRepository.kt` | 1243–1262 | Account deletion deleted creator-owned `datePlans` but left the deleted user's entry inside `participantInputs` of partner-created active plans. | Medium | Fixed | Updated `deleteAllUserData()` to also scrub the caller's `participantInputs` entry from partner-created active `datePlans`. |
| Client Backup Exposure Risk | `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml` | 8–10 | Default Android cloud/device backup allowed OS backup extraction of local preferences and app files containing cached session context. | Medium | Fixed | Set `android:allowBackup="false"` and explicitly excluded `sharedpref`, `database`, and `file` domains in `backup_rules.xml` and `data_extraction_rules.xml`. |
| Discover Moderation & Block Enforcement | `CompatibilityComponents.kt`, `DiscoverScreen.kt`, `PlanScreen.kt`, `CommonGroundRepository.kt` | 673, 393, 252, 57–63 | Users could block/report members inside Community Events, but lacked direct Block/Report actions on live Discover match cards and blocked peers were not re-checked in plan creation or relationship invites. | Medium | Fixed | Added direct Block/Report actions on live Discover cards, filtered blocked UIDs from `PlanScreen` quick-picks and `Discover` recommendations, and enforced `requireNotBlocked()` in `createDatePlan()` and `inviteRelationship()`. |
| Offline Friend Check-In Without GPS Tracking | `CommunitySafetyDialogs.kt` | 145–180 | Users attending public first meetings had emergency dialers (`999`/`112`) but no quick trusted-friend check-in sharesheet without uploading third-party contacts or GPS coordinates. | Low | Fixed | Added a local Trusted Friend Check-In composer in `EmergencySafetySheetDialog` using Android `Intent.ACTION_SEND` so no contacts or background GPS leave the device. |
| Unused Dependencies in APK Build | `app/build.gradle.kts` | 55–80 | Unused networking and local database artifacts (`retrofit`, `converter-moshi`, `logging-interceptor`, `androidx-room-*`) remained active in the APK build configuration. | Low | Fixed | Verified zero active usages via codebase search and commented out unused dependencies in `app/build.gradle.kts`. |

### Safeguards Verified

| Area | File | How It's Protected |
|---|---|---|
| Authentication & Session State | `ui/auth/AuthComponents.kt` | Exclusively uses Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` for explicit sign-in and `GetGoogleIdOption` for auto-sign-in; zero anonymous auth). |
| Secrets & API Key Handling | `.env.example`, `app/build.gradle.kts`, `GooglePlacesService.kt` | No secrets are hardcoded in Kotlin/XML; optional `GOOGLE_MAPS_API_KEY` is injected safely via Secrets Gradle Plugin (`BuildConfig`) and falls back to clearly labeled demo locations when blank. |
| Private Profile & Reflection Isolation | `firestore.rules` | `users/{userId}` and `privateProfiles/{userId}` allow strictly owner-only `get` (`list: if false`); `reflections` blocks cross-user reads whenever `sharedOnly == false` or `privateAnswers.size() > 0`. |
| Mutual Consent & Agreement Revocation | `firestore.rules` | `relationships` cannot enter `ACTIVE` without explicit `partnerConsented` write by `partnerId`; `relationshipAgreements` resets consent on term edits (`version + 1`), requires `adultBoundaryOptIn == true` for `SEXUAL_BOUNDARIES`, and allows unilateral revocation. |
| Permissions & Play Compliance | `AndroidManifest.xml`, `CommonGroundViewModel.kt` | Requests only `INTERNET`; zero broad storage (`READ_MEDIA_*`), location (`ACCESS_FINE_LOCATION`), background service, or calendar read permissions. |
| Non-Diagnostic AI & Ethics | `CompatibilityEngine.kt`, `PersonalGrowthModels.kt` | Uses transparent rule-based matching and exploratory Big Five reflection prompts with zero psychological diagnosis claims and zero private message sentiment scraping. |

---

## PoC Verification

All fixes were verified against both the live Firebase Firestore Rules Emulator suite and the Android JVM + Robolectric unit test suite:

- **Firestore Emulator Security Suite** (`FIRESTORE_EMULATOR_HOST=127.0.0.1:8085 node --test firestore.test.js`): **10/10 test suites passed, 0 failed**.
- **Android JVM & Robolectric Test Suite** (`./gradlew :app:testDebugUnitTest`): **`BUILD SUCCESSFUL` — 26 unit and Robolectric tests passed, 0 failed** across `AuditScenariosTest`, `CompatibilityEngineTest`, `CommunityPilotTest`, `DateAndGrowthEngineTest`, `StructureAgreementsMetricsTest`, `ExampleUnitTest`, and `ExampleRobolectricTest`.

### 1. Server-Side 18+ Adult Eligibility Gate

#### Summary
| Field | Value |
|---|---|
| Issue Type | Missing server-side age eligibility gate on public/social collections |
| Impact | High |
| Affected File | `firestore.rules:79-83, 300, 314, 375, 554, 623, 724` |
| Test Scenario | Authenticated account `minor_unconfirmed_01` with `ageEligibilityStatus: "UNCONFIRMED"` attempts to publish a `publishedProfiles` doc (`published: true`), create an `events` doc, create a `datePlans` doc, and initiate a `relationships` document (`firestore.test.js:1160-1235`). |

#### How It Was Fixed
Added `isAdultConfirmed()` in `firestore.rules` to verify the caller's `/users/$(request.auth.uid)` record holds `ageEligibilityStatus == 'SELF_ATTESTED_18_PLUS'`. Unconfirmed accounts may keep unpublished drafts (`published: false`) while onboarding, but publishing a profile or creating social/relationship records is denied on the server.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | `minor_unconfirmed_01` sends `update({ published: true })` or `create` on `events` / `datePlans` / `relationships`. | Request enters Firestore rules evaluation. |
| 2 | Rules invoke `isAdultConfirmed()` (`firestore.rules:79-83`), reading `/users/minor_unconfirmed_01`. | Sees `UNCONFIRMED != 'SELF_ATTESTED_18_PLUS'`. |
| 3 | Emulator assertions execute (`firestore.test.js:1187-1235`). | **Handled Safely (`PERMISSION_DENIED`)** |

#### Conclusion
**Fix Verified** — Accounts without `SELF_ATTESTED_18_PLUS` status cannot publish public profiles or create events, date plans, relationships, or agreements.

---

### 2. Event Co-Host Privilege Escalation & Unverified RSVP Counter Tampering

#### Summary
| Field | Value |
|---|---|
| Issue Type | Privilege escalation and unauthorized state manipulation on `events` |
| Impact | High |
| Affected File | `firestore.rules:410-434` |
| Test Scenario | Co-host `bob_456` attempts to add `charlie_789` to `coHostIds`; unregistered user `charlie_789` tries to increment `registeredCount`; registered user tries setting `status: "FULL"` while `registeredCount (1) < capacity (4)` (`firestore.test.js:1264-1315`). |

#### How It Was Fixed
Separated primary host vs. co-host update permissions in `events` so only `hostId` can alter `coHostIds` / `coHostDisplayNames`, and required participant count updates to hold an existing `eventRegistrations/{eventId}_{uid}` document with matching `OPEN`/`FULL` status logic.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Co-host `bob_456` calls `.update({ coHostIds: [BOB_UID, CHARLIE_UID] })`. | Enters `match /events/{eventId}` update block. |
| 2 | Primary host check `existing().hostId == request.auth.uid` evaluates false; co-host branch (`firestore.rules:419-425`) omits `coHostIds` from `affectedKeys().hasOnly(...)`. | Update rejected by server rule. |
| 3 | Unregistered user `charlie_789` tries `.update({ registeredCount: 1, status: "OPEN" })`; `exists(.../eventRegistrations/ev_audit_charlie_789)` evaluates false. | **Handled Safely (`PERMISSION_DENIED`)** |

#### Conclusion
**Fix Verified** — Co-hosts cannot promote new co-hosts, unregistered users cannot tamper with event headcounts, and event `OPEN`/`FULL` status stays consistent with capacity.

---

### 3. Safe Account Deletion Re-Authentication & Blocked Member Enforcement

#### Summary
| Field | Value |
|---|---|
| Issue Type | Partial deletion risk on stale auth sessions & incomplete block enforcement |
| Impact | High |
| Affected File | `MainActivity.kt:207-245`, `CommonGroundRepository.kt:57-63, 400, 667, 1243-1262` |
| Test Scenario | Stale Google session triggers `onDeleteAccountConfirmed`; blocked peer UID is passed into Discover, `PlanScreen` partner selection, `createDatePlan()`, or `inviteRelationship()`. |

#### How It Was Fixed
Triggered Credential Manager `reauthenticateWithGoogle()` **before** deleting Firestore collections whenever `lastSignInTimestamp` is older than 4 minutes (plus fallback retry on `FirebaseAuthRecentLoginRequiredException`), scrubbed caller `participantInputs` on partner-created active plans, surfaced block actions on Discover cards, and enforced `requireNotBlocked()` in repository write operations.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | User taps Delete Account -> confirmation flow enters `MainActivity.kt:200`. | Checks session age at `MainActivity.kt:208-215`. |
| 2 | Stale session invokes `reauthenticateWithGoogle()` (`AuthComponents.kt:164`) before calling `deleteFirestoreData()`. | Aborts cleanly before deleting any Firestore data if re-auth is cancelled. |
| 3 | Blocked user write enters `createDatePlan` / `inviteRelationship` (`CommonGroundRepository.kt:400, 667`). | `requireNotBlocked()` rejects blocked partner connection before Firestore write. |

#### Conclusion
**Fix Verified** — Account deletion verifies a fresh Google session prior to wiping Firestore records (including active plan `participantInputs`), and blocked members are consistently excluded across Discover, Plans, and Relationships.
