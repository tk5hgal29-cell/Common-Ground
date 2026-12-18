const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function ts(offsetMs = -10000) {
  return new Date(Date.now() + offsetMs);
}

async function seedAdultUser(db, uid, displayName, ageStatus = "SELF_ATTESTED_18_PLUS") {
  const created = ts();
  await assertSucceeds(
    db.collection("users").doc(uid).set({
      userId: uid,
      displayName,
      ageEligibilityStatus: ageStatus,
      profilePhoto: "coral_sun",
      bio: "Testing profile.",
      relationshipIntent: "INTENTIONAL_DATING",
      preferredMeetingStyle: ["Quiet coffee or tea chat"],
      onboardingCompleted: true,
      mode: "DATING",
      accountPaused: false,
      expressedInterestIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );
}

test("Unauthenticated users are blocked from all 8 collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("privateProfiles").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("publishedProfiles").where("published", "==", true).get());
  await assertFails(unauthDb.collection("events").where("status", "in", ["OPEN", "FULL"]).get());
  await assertFails(unauthDb.collection("eventRegistrations").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("datePlans").where("participants", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("relationships").where("memberIds", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("reflections").where("userId", "==", ALICE_UID).get());
});

test("users & privateProfiles enforce strict owner-only access, immutability, and no untrusted role fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = ts();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      ageEligibilityStatus: "SELF_ATTESTED_18_PLUS",
      profilePhoto: "coral_sun",
      bio: "Warm walks and quiet cafes.",
      relationshipIntent: "SERIOUS_PARTNERSHIP",
      preferredMeetingStyle: ["Quiet coffee or tea chat"],
      onboardingCompleted: true,
      mode: "DATING",
      accountPaused: false,
      expressedInterestIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject untrusted role field on users
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: ts(-1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("privateProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      personalityResponses: {
        openness: 4,
        conscientiousness: 4,
        extraversion: 2,
        agreeableness: 5,
        stability: 4,
      },
      relationshipPreferences: {
        idealRelationship: "Honest and steady",
        ageRange: "18-25",
        expectationsNote: "Daytime first meetings",
      },
      communicationPreferences: {
        style: "Warm & Reflective",
        emotionalNeeds: ["Active listening"],
      },
      personalValues: ["Emotional Honesty", "Curiosity"],
      futureGoals: "Grad school and community",
      boundaries: ["Slow pacing"],
      privacySettings: {
        showBioPublicly: true,
        sharePersonalitySummary: false,
        notifyDateReminders: true,
        notifyWeeklyCheckIns: true,
        notifyCommunityEvents: false,
      },
      lifestyleInterests: ["Morning walks & coffee"],
      editedInsights: [],
      dismissedInsightIds: [],
      testProgress: {
        currentModule: 2,
        completedModules: ["module_0", "module_1"],
        scenarioAnswers: { openness_1: 4, stability_1: 4 },
      },
      detailedPreferences: {
        communicationFrequency: "Thoughtful evening catch-ups",
        personalSpaceNeed: "Balanced together & solo recharge",
        affectionAndSupport: ["Warm words & reassurance"],
        conflictStyle: "Pause briefly to stay calm, then talk it through",
        relationshipPace: "Steady, intentional steps",
      },
      customValues: ["Mindfulness"],
      lifestyleDetails: {
        dailyRoutine: "Balanced study/work & evening rest",
        sleepActivity: "Early bird mornings",
        hobbies: ["Coffee & long walks", "Books & journaling"],
        indoorOutdoorBalance: "Mix of parks, cafes & cozy indoor nights",
        socialHabits: "Small close-knit circles",
        studyCareerPriority: "Balanced focus on growth & connection",
      },
      evolutionTimeline: [
        {
          id: "init_1",
          category: "INITIAL_PREFERENCES",
          title: "Initial baseline",
          summary: "Prioritized Honesty and Curiosity.",
          dateLabel: "Dec 6, 2026",
        },
      ],
      aiInsights: [
        {
          id: "ai_1",
          title: "Grounded curiosity",
          supportingFacts: ["Top value: Curiosity", "Openness: 4/5"],
          interpretation: "You may feel energized by museum or bookshop dates.",
          accuracyFeedback: "ACCURATE",
          editedInterpretation: "",
          rejected: false,
        },
      ],
      matchingPreferences: {
        intentionStrictness: "FLEXIBLE",
        valuesStrictness: "MANDATORY",
        communicationStrictness: "FLEXIBLE",
        lifestyleStrictness: "FLEXIBLE",
        boundariesStrictness: "MANDATORY",
        dealbreakers: ["Daytime first meetings in public spaces"],
      },
      matchFeedback: [
        {
          candidateId: "sample_maya",
          helpful: true,
          reason: "Shared values & pace",
          dateLabel: "Dec 6, 2026",
        },
      ],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid matchingPreferences strictness enum
  await assertFails(
    aliceDb.collection("privateProfiles").doc(ALICE_UID).update({
      matchingPreferences: {
        intentionStrictness: "UNKNOWN_MODE",
        valuesStrictness: "FLEXIBLE",
        communicationStrictness: "FLEXIBLE",
        lifestyleStrictness: "FLEXIBLE",
        boundariesStrictness: "MANDATORY",
        dealbreakers: [],
      },
      updatedAt: ts(-700),
    })
  );

  // Reject out-of-range testProgress.currentModule (> 4)
  await assertFails(
    aliceDb.collection("privateProfiles").doc(ALICE_UID).update({
      testProgress: {
        currentModule: 9,
        completedModules: [],
        scenarioAnswers: {},
      },
      updatedAt: ts(-600),
    })
  );

  // Cross-user isolation & no list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("privateProfiles").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("privateProfiles").get());

  // Immutable createdAt on privateProfiles
  await assertFails(
    aliceDb.collection("privateProfiles").doc(ALICE_UID).update({
      createdAt: ts(-500),
      updatedAt: ts(-500),
    })
  );
});

test("publishedProfiles exposes only explicitly approved fields when published == true", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = ts();

  await seedAdultUser(aliceDb, ALICE_UID, "Alice");

  // Reject private questionnaire fields inside publishedProfiles
  await assertFails(
    aliceDb.collection("publishedProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      published: true,
      approvedPublicProfileFields: { displayName: "Alice", profilePhoto: "coral_sun", bio: "Hi" },
      interests: ["Coffee"],
      relationshipIntent: "INTENTIONAL_DATING",
      personalityResponses: { openness: 5, conscientiousness: 4, extraversion: 3, agreeableness: 4, stability: 4 },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create unpublished profile first
  await assertSucceeds(
    aliceDb.collection("publishedProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      published: false,
      approvedPublicProfileFields: { displayName: "Alice", profilePhoto: "coral_sun", bio: "" },
      interests: ["Morning walks & coffee"],
      publicPersonalitySummary: "",
      relationshipIntent: "INTENTIONAL_DATING",
      values: ["Emotional Honesty"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner can read unpublished; Bob cannot
  await assertSucceeds(aliceDb.collection("publishedProfiles").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("publishedProfiles").doc(ALICE_UID).get());

  // Publish approved fields
  await assertSucceeds(
    aliceDb.collection("publishedProfiles").doc(ALICE_UID).update({
      published: true,
      approvedPublicProfileFields: { displayName: "Alice", profilePhoto: "coral_sun", bio: "Warm conversations." },
      updatedAt: ts(-1000),
    })
  );

  // Bob can get and filtered-list published profiles, cannot write or unfilter-list
  await assertSucceeds(bobDb.collection("publishedProfiles").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("publishedProfiles").where("published", "==", true).get());
  await assertFails(bobDb.collection("publishedProfiles").get());
  await assertFails(
    bobDb.collection("publishedProfiles").doc(ALICE_UID).update({
      published: false,
      updatedAt: ts(-500),
    })
  );
});

const ADMIN_EMAIL = "tk5.hgal29@gmail.com";
const ADMIN_UID = "admin_sunway_01";

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("events enforce proposal moderation gate, host/co-host roles, check-in/out, and deterministic IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = adminContext().firestore();
  const created = ts();

  await seedAdultUser(aliceDb, ALICE_UID, "Alice");
  await seedAdultUser(bobDb, BOB_UID, "Bob");
  await seedAdultUser(charlieDb, CHARLIE_UID, "Charlie");

  // Spoofed hostId denied
  await assertFails(
    bobDb.collection("events").doc("ev_bad").set({
      title: "Fake Event",
      description: "Spoof",
      location: "Sunway Cafe",
      date: "Sat 2pm",
      capacity: 5,
      hostId: ALICE_UID,
      coHostIds: [CHARLIE_UID],
      status: "PENDING_APPROVAL",
      isPublicVenue: true,
      safetyInformation: "Public space",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Regular user CANNOT publish unrestricted OPEN events directly in MVP
  await assertFails(
    aliceDb.collection("events").doc("ev_unapproved").set({
      title: "Unmoderated Public Gathering",
      description: "Should fail direct OPEN creation",
      location: "Bandar Sunway",
      date: "Sat 3pm",
      capacity: 5,
      hostId: ALICE_UID,
      coHostIds: [BOB_UID],
      status: "OPEN",
      isPublicVenue: true,
      safetyInformation: "Daytime cafe",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Regular user CAN submit a small-group (4-6) PENDING_APPROVAL proposal with a co-host & public venue
  await assertSucceeds(
    aliceDb.collection("events").doc("ev_1").set({
      title: "Sunway Board Games & Tea",
      description: "Co-op games in a public student hub.",
      location: "Sunway University Campus Hub",
      category: "Board Games",
      date: "Sat 3pm",
      capacity: 5,
      hostId: ALICE_UID,
      coHostIds: [BOB_UID],
      status: "PENDING_APPROVAL",
      isPublicVenue: true,
      regionId: "sunway_bandar_sunway",
      venueId: "venue_sunway_uni",
      activityType: "BOARD_GAMES",
      hostDisplayName: "Alice",
      coHostDisplayNames: ["Bob"],
      registeredCount: 0,
      costLabel: "Free (RM 0)",
      budgetTier: "FREE",
      atmosphere: "CASUAL_PLAYFUL",
      dateWindow: "WEEKEND",
      distanceKm: 0.2,
      hostRoleAtCreation: "REGULAR_USER",
      approvedByAdminId: "",
      cancellationReason: "",
      safetyInformation: "Daytime public campus space, Host + Co-Host present",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Regular user Alice CANNOT self-approve PENDING_APPROVAL -> OPEN
  await assertFails(
    aliceDb.collection("events").doc("ev_1").update({
      status: "OPEN",
      updatedAt: ts(-3000),
    })
  );

  // Platform Admin approves proposal -> OPEN
  await assertSucceeds(
    adminDb.collection("events").doc("ev_1").update({
      status: "OPEN",
      approvedByAdminId: ADMIN_UID,
      updatedAt: ts(-2500),
    })
  );

  // Charlie can list OPEN events
  await assertSucceeds(charlieDb.collection("events").where("status", "in", ["OPEN", "FULL"]).get());

  // Co-host Bob can update title, Charlie cannot
  await assertSucceeds(
    bobDb.collection("events").doc("ev_1").update({
      title: "Sunway Co-op Board Games",
      updatedAt: ts(-2000),
    })
  );
  await assertFails(
    charlieDb.collection("events").doc("ev_1").update({
      title: "Hijacked",
      updatedAt: ts(-2000),
    })
  );

  // Admin grants Bob Verified Host role -> Bob CAN publish OPEN directly; Alice still cannot
  await assertFails(
    aliceDb.collection("verifiedHosts").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Self",
      regionId: "sunway_bandar_sunway",
      grantedByAdminId: ALICE_UID,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("verifiedHosts").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Host",
      regionId: "sunway_bandar_sunway",
      grantedByAdminId: ADMIN_UID,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("events").doc("ev_verified_bob").set({
      title: "Sunway Morning Walk",
      description: "Public park loop walk.",
      location: "Demo Public Park — Sunway Green Trail",
      date: "Sun 8:00 AM",
      capacity: 6,
      hostId: BOB_UID,
      coHostIds: [ALICE_UID],
      status: "OPEN",
      isPublicVenue: true,
      safetyInformation: "Daytime park, Host + Co-Host",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Non-deterministic registration ID denied
  await assertFails(
    charlieDb.collection("eventRegistrations").doc("random_id").set({
      eventId: "ev_1",
      userId: CHARLIE_UID,
      hostId: ALICE_UID,
      registrationStatus: "REGISTERED",
      attendanceStatus: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid deterministic registration with coHostIds
  await assertSucceeds(
    charlieDb.collection("eventRegistrations").doc(`ev_1_${CHARLIE_UID}`).set({
      eventId: "ev_1",
      userId: CHARLIE_UID,
      hostId: ALICE_UID,
      coHostIds: [BOB_UID],
      registrationStatus: "REGISTERED",
      attendanceStatus: "PENDING",
      checkInStatus: "NOT_CHECKED_IN",
      checkedInAtLabel: "",
      checkedOutAtLabel: "",
      invitedByCode: "",
      participantLabel: "Charlie",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Participant Charlie can check in & check out, cannot self-mark ATTENDED
  await assertSucceeds(
    charlieDb.collection("eventRegistrations").doc(`ev_1_${CHARLIE_UID}`).update({
      checkInStatus: "CHECKED_IN",
      checkedInAtLabel: "Sat 3:02 PM",
      updatedAt: ts(-1500),
    })
  );
  await assertFails(
    charlieDb.collection("eventRegistrations").doc(`ev_1_${CHARLIE_UID}`).update({
      attendanceStatus: "ATTENDED",
      updatedAt: ts(-1000),
    })
  );

  // Co-host Bob can mark ATTENDED
  await assertSucceeds(
    bobDb.collection("eventRegistrations").doc(`ev_1_${CHARLIE_UID}`).update({
      attendanceStatus: "ATTENDED",
      updatedAt: ts(-1000),
    })
  );

  // Host Alice closes event -> terminal COMPLETED locks further edits
  await assertSucceeds(
    aliceDb.collection("events").doc("ev_1").update({
      status: "COMPLETED",
      updatedAt: ts(-500),
    })
  );
  await assertFails(
    aliceDb.collection("events").doc("ev_1").update({
      status: "OPEN",
      updatedAt: ts(-100),
    })
  );
});

test("Bring a Friend invites, safetyBlocks, safetyReports, opt-in eventFeedback, and venueCommunityStats enforce privacy rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = adminContext().firestore();
  const created = ts();

  // Bring a Friend invite creation + independent redemption by Bob (Alice cannot redeem own invite)
  await assertSucceeds(
    aliceDb.collection("eventFriendInvites").doc("CG_SUNWAY1").set({
      eventId: "ev_1",
      eventTitle: "Sunway Board Games",
      regionId: "sunway_bandar_sunway",
      inviterUid: ALICE_UID,
      inviterDisplayName: "Alice",
      friendLabel: "Bob",
      status: "ACTIVE",
      acceptedByUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("eventFriendInvites").doc("CG_SUNWAY1").update({
      status: "USED",
      acceptedByUid: ALICE_UID,
      updatedAt: ts(-1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("eventFriendInvites").doc("CG_SUNWAY1").update({
      status: "USED",
      acceptedByUid: BOB_UID,
      updatedAt: ts(-1000),
    })
  );

  // Safety blocks are strictly owner-only
  await assertSucceeds(
    aliceDb.collection("safetyBlocks").doc(`${ALICE_UID}_${CHARLIE_UID}`).set({
      blockerId: ALICE_UID,
      blockedUserId: CHARLIE_UID,
      blockedLabel: "Charlie",
      reason: "Personal preference",
      createdAt: created,
    })
  );
  await assertFails(charlieDb.collection("safetyBlocks").doc(`${ALICE_UID}_${CHARLIE_UID}`).get());

  // Safety reports: Charlie submits, Bob cannot read, Admin can read & resolve
  await assertSucceeds(
    charlieDb.collection("safetyReports").doc("rep_1").set({
      reporterId: CHARLIE_UID,
      targetType: "EVENT",
      targetId: "ev_1",
      targetLabel: "Sunway Board Games",
      reason: "No co-host present or unsafe setup",
      details: "Co-host arrived late.",
      status: "SUBMITTED",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("safetyReports").doc("rep_1").get());
  await assertSucceeds(adminDb.collection("safetyReports").doc("rep_1").get());

  // Opt-in eventFeedback: private to author & admin, NEVER readable by host/peers
  await assertSucceeds(
    bobDb.collection("eventFeedback").doc(`ev_1_${BOB_UID}`).set({
      eventId: "ev_1",
      venueId: "venue_sunway_uni",
      regionId: "sunway_bandar_sunway",
      userId: BOB_UID,
      optedIn: true,
      attendanceOutcome: "ATTENDED",
      satisfactionRating: 5,
      interestedInFutureEvents: true,
      wouldMeetAgain: true,
      optionalNote: "Friendly atmosphere.",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(aliceDb.collection("eventFeedback").doc(`ev_1_${BOB_UID}`).get());

  // venueCommunityStats: anonymized aggregates only (minimumThreshold must stay 5)
  await assertSucceeds(
    bobDb.collection("venueCommunityStats").doc("venue_sunway_uni").set({
      venueName: "Sunway University Campus Hub",
      regionId: "sunway_bandar_sunway",
      totalEventsCount: 1,
      totalRegistrations: 4,
      totalAttended: 1,
      totalCancelled: 0,
      feedbackCount: 1,
      satisfactionSum: 5,
      futureInterestCount: 1,
      meetAgainCount: 1,
      minimumThreshold: 5,
      updatedAt: ts(-500),
    })
  );
});

test("datePlans enforces participant scoping, immutable creator/participants, and COMPLETED lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = ts();

  await seedAdultUser(aliceDb, ALICE_UID, "Alice");

  await assertSucceeds(
    aliceDb.collection("datePlans").doc("plan_1").set({
      creatorId: ALICE_UID,
      participants: [ALICE_UID, BOB_UID],
      partnerName: "Bob",
      location: "Cedar Conservatory",
      venueCategory: "Parks",
      proposedActivities: ["Botanical walk & iced matcha"],
      budget: "FREE",
      dateTime: "Sat • 10:30 AM",
      notes: "South greenhouse entrance",
      buddyModeFriendly: true,
      confirmationStatus: "PROPOSED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Charlie cannot read or list Alice & Bob's date plan
  await assertFails(charlieDb.collection("datePlans").doc("plan_1").get());
  await assertFails(charlieDb.collection("datePlans").where("participants", "array-contains", ALICE_UID).get());

  // Participant Bob can read, list his own, and confirm
  await assertSucceeds(bobDb.collection("datePlans").where("participants", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("datePlans").doc("plan_1").update({
      confirmationStatus: "CONFIRMED",
      updatedAt: ts(-2000),
    })
  );

  // Bob cannot delete Alice's plan or mutate participants
  await assertFails(bobDb.collection("datePlans").doc("plan_1").delete());
  await assertFails(
    bobDb.collection("datePlans").doc("plan_1").update({
      participants: [BOB_UID],
      updatedAt: ts(-1500),
    })
  );

  // Transition to COMPLETED locks further updates
  await assertSucceeds(
    aliceDb.collection("datePlans").doc("plan_1").update({
      confirmationStatus: "COMPLETED",
      updatedAt: ts(-1000),
    })
  );
  await assertFails(
    aliceDb.collection("datePlans").doc("plan_1").update({
      confirmationStatus: "DRAFTING",
      updatedAt: ts(-500),
    })
  );
});

test("relationships & reflections enforce mutual consent before sharing and isolate privateAnswers", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = ts();

  await seedAdultUser(aliceDb, ALICE_UID, "Alice");

  // Alice cannot bypass mutual consent to create an already ACTIVE relationship
  await assertFails(
    aliceDb.collection("relationships").doc("rel_bypass").set({
      memberIds: [ALICE_UID, BOB_UID],
      initiatorId: ALICE_UID,
      partnerId: BOB_UID,
      initiatorConsented: true,
      partnerConsented: true,
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice sends PENDING_CONSENT invite
  await assertSucceeds(
    aliceDb.collection("relationships").doc("rel_ab").set({
      memberIds: [ALICE_UID, BOB_UID],
      initiatorId: ALICE_UID,
      partnerId: BOB_UID,
      partnerLabel: "Bob",
      initiatorConsented: true,
      partnerConsented: false,
      status: "PENDING_CONSENT",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Initiator Alice cannot forge Bob's consent; Charlie cannot read or consent
  await assertFails(
    aliceDb.collection("relationships").doc("rel_ab").update({
      partnerConsented: true,
      status: "ACTIVE",
      updatedAt: ts(-3000),
    })
  );
  await assertFails(charlieDb.collection("relationships").doc("rel_ab").get());

  // Sharing reflection while PENDING_CONSENT fails
  await assertFails(
    aliceDb.collection("reflections").doc("ref_early").set({
      userId: ALICE_UID,
      relationshipId: "rel_ab",
      relationshipMemberIds: [ALICE_UID, BOB_UID],
      sharedOnly: true,
      reflectionType: "COUPLE_GOAL",
      title: "Premature Shared Goal",
      feelingTone: "Hopeful",
      privateAnswers: {},
      sharedAnswers: { sharedGoal: "Sunday dinners" },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partner Bob explicitly consents -> ACTIVE
  await assertSucceeds(
    bobDb.collection("relationships").doc("rel_ab").update({
      partnerConsented: true,
      status: "ACTIVE",
      updatedAt: ts(-2000),
    })
  );

  // Alice saves a strictly private reflection (Bob cannot read even if relationshipId is attached)
  await assertSucceeds(
    aliceDb.collection("reflections").doc("ref_priv").set({
      userId: ALICE_UID,
      relationshipId: "rel_ab",
      relationshipMemberIds: [ALICE_UID],
      sharedOnly: false,
      reflectionType: "AFTER_DATE",
      title: "Personal feelings after date",
      feelingTone: "Calm & Seen",
      privateAnswers: { promptResponse: "I felt safe and unhurried." },
      sharedAnswers: {},
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("reflections").doc("ref_priv").get());

  // Attempting sharedOnly == true while still holding privateAnswers MUST FAIL
  await assertFails(
    aliceDb.collection("reflections").doc("ref_leak").set({
      userId: ALICE_UID,
      relationshipId: "rel_ab",
      relationshipMemberIds: [ALICE_UID, BOB_UID],
      sharedOnly: true,
      reflectionType: "WEEKLY_CHECKIN",
      title: "Check-in with private leak",
      feelingTone: "Grounded",
      privateAnswers: { promptResponse: "Secret note" },
      sharedAnswers: { promptResponse: "Shared note" },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid shared reflection inside ACTIVE mutually-consented relationship with empty privateAnswers
  await assertSucceeds(
    aliceDb.collection("reflections").doc("ref_shared").set({
      userId: ALICE_UID,
      relationshipId: "rel_ab",
      relationshipMemberIds: [ALICE_UID, BOB_UID],
      sharedOnly: true,
      reflectionType: "COUPLE_GOAL",
      title: "Cooking Sundays",
      feelingTone: "Grateful",
      privateAnswers: {},
      sharedAnswers: {
        promptResponse: "Loved planning our weekly check-in ritual.",
        appreciationNote: "Thank you for listening yesterday!",
        sharedGoal: "Cook a new recipe every Sunday evening",
      },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partner Bob can read and query shared reflections; Charlie cannot
  await assertSucceeds(bobDb.collection("reflections").doc("ref_shared").get());
  await assertSucceeds(
    bobDb
      .collection("reflections")
      .where("relationshipMemberIds", "array-contains", BOB_UID)
      .where("sharedOnly", "==", true)
      .get()
  );
  await assertFails(charlieDb.collection("reflections").doc("ref_shared").get());

  // Both members of ACTIVE relationship can update shared milestones and cooperative couple quests
  await assertSucceeds(
    bobDb.collection("relationships").doc("rel_ab").update({
      milestones: [
        { id: "ms_first_date", title: "First date", completed: true, skipped: false, isCustom: false, dateLabel: "Dec 7", memoryNote: "Botanical tea" },
      ],
      coupleQuests: [
        { id: "quest_cook_meal", title: "Cook a new meal", prompt: "Recipe night", completed: true, sharedMemoryNote: "Homemade pasta", completedDateLabel: "Dec 7", isCustom: false },
      ],
      updatedAt: ts(-1500),
    })
  );

  // Structured After-Date Reflection: private answers remain isolated, shared highlights doc obeys empty privateAnswers
  await assertSucceeds(
    aliceDb.collection("reflections").doc("ref_after_date_priv").set({
      userId: ALICE_UID,
      relationshipId: "rel_ab",
      relationshipMemberIds: [ALICE_UID],
      sharedOnly: false,
      reflectionType: "AFTER_DATE",
      title: "After Cedar Conservatory walk",
      feelingTone: "Calm & Seen",
      privateAnswers: {
        promptResponse: "Comfort: 5/5 • Respected: Yes, completely",
        comfortRating: "5/5",
        enjoyedMost: "Easy conversation",
        feltRespected: "Yes, completely",
        meetAgain: "Yes, would enjoy meeting again",
        understandBetter: "How they prefer handling busy exam weeks",
      },
      sharedAnswers: {},
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("reflections").doc("ref_after_date_priv").get());

  await assertSucceeds(
    aliceDb.collection("reflections").doc("ref_checkin_shared").set({
      userId: ALICE_UID,
      relationshipId: "rel_ab",
      relationshipMemberIds: [ALICE_UID, BOB_UID],
      sharedOnly: true,
      reflectionType: "WEEKLY_CHECKIN",
      title: "Sunday Weekly Check-In",
      feelingTone: "Grounded",
      privateAnswers: {},
      sharedAnswers: {
        promptResponse: "Appreciation: Thank you for checking in calmly.",
        appreciationNote: "Thank you for checking in calmly.",
        favoriteMoment: "Walking together on Saturday afternoon",
        sharedGoal: "Cook a new meal next Sunday",
      },
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(bobDb.collection("reflections").doc("ref_checkin_shared").get());
});

test("datePlans supports collaborative participantInputs, option voting, and respectful cancellation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = ts();

  await seedAdultUser(aliceDb, ALICE_UID, "Alice");

  await assertSucceeds(
    aliceDb.collection("datePlans").doc("plan_collab").set({
      creatorId: ALICE_UID,
      participants: [ALICE_UID, BOB_UID],
      partnerName: "Bob",
      location: "Sunway Botanical Trail",
      venueCategory: "Parks",
      proposedActivities: ["Nature walks"],
      budget: "LOW",
      dateTime: "Sat • 2:30 PM",
      notes: "Meet by main gate",
      buddyModeFriendly: true,
      confirmationStatus: "PROPOSED",
      participantInputs: {
        [ALICE_UID]: {
          userId: ALICE_UID,
          availableDays: ["Sat", "Sun"],
          budget: "LOW",
          preferredActivities: ["Nature walks", "Cafe visits"],
        },
      },
      proposedOptions: [
        { id: "opt_1", title: "Nature walks", venueHint: "Sunway Botanical Trail", budgetTier: "FREE", suggestedByUid: ALICE_UID, votes: [ALICE_UID] },
      ],
      selectedOptionId: "opt_1",
      cancellationNote: "",
      lastChangeNote: "",
      partnerInterests: ["Nature", "Cooking"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partner Bob submits preferences and votes on activity options
  await assertSucceeds(
    bobDb.collection("datePlans").doc("plan_collab").update({
      participantInputs: {
        [ALICE_UID]: { userId: ALICE_UID, availableDays: ["Sat", "Sun"] },
        [BOB_UID]: { userId: BOB_UID, availableDays: ["Sat"], budget: "LOW" },
      },
      proposedOptions: [
        { id: "opt_1", title: "Nature walks", venueHint: "Sunway Botanical Trail", budgetTier: "FREE", suggestedByUid: ALICE_UID, votes: [ALICE_UID, BOB_UID] },
      ],
      lastChangeNote: "Bob added Saturday availability & voted",
      updatedAt: ts(-1500),
    })
  );

  // Outsider Charlie cannot mutate
  await assertFails(
    charlieDb.collection("datePlans").doc("plan_collab").update({
      lastChangeNote: "Hijack",
      updatedAt: ts(-1200),
    })
  );

  // Respectful cancellation locks further edits
  await assertSucceeds(
    bobDb.collection("datePlans").doc("plan_collab").update({
      confirmationStatus: "CANCELLED",
      cancellationNote: "Sorry, family dinner came up — let's reschedule next weekend!",
      updatedAt: ts(-900),
    })
  );
  await assertFails(
    aliceDb.collection("datePlans").doc("plan_collab").update({
      confirmationStatus: "CONFIRMED",
      updatedAt: ts(-500),
    })
  );
});

test("relationshipAgreements & graduationConfirmedUids enforce multi-partner consent, version resets, adult opt-in, and independent revocation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = ts();

  await seedAdultUser(aliceDb, ALICE_UID, "Alice");

  // Set up an ACTIVE consented relationship between Alice & Bob
  await assertSucceeds(
    aliceDb.collection("relationships").doc("rel_agree").set({
      memberIds: [ALICE_UID, BOB_UID],
      initiatorId: ALICE_UID,
      partnerId: BOB_UID,
      partnerLabel: "Bob",
      initiatorConsented: true,
      partnerConsented: false,
      status: "PENDING_CONSENT",
      graduationConfirmedUids: [],
      graduatedAtLabel: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("relationships").doc("rel_agree").update({
      partnerConsented: true,
      status: "ACTIVE",
      updatedAt: ts(-8000),
    })
  );

  // Alice cannot append Bob's UID to graduationConfirmedUids; each user appends only their own
  await assertFails(
    aliceDb.collection("relationships").doc("rel_agree").update({
      graduationConfirmedUids: [BOB_UID],
      graduatedAtLabel: "Dec 7, 2026",
      updatedAt: ts(-7500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("relationships").doc("rel_agree").update({
      graduationConfirmedUids: [ALICE_UID],
      graduatedAtLabel: "",
      updatedAt: ts(-7000),
    })
  );
  await assertSucceeds(
    bobDb.collection("relationships").doc("rel_agree").update({
      graduationConfirmedUids: [ALICE_UID, BOB_UID],
      graduatedAtLabel: "Dec 7, 2026",
      updatedAt: ts(-6500),
    })
  );

  // SEXUAL_BOUNDARIES without adultBoundaryOptIn == true MUST fail
  await assertFails(
    aliceDb.collection("relationshipAgreements").doc("agr_sex_no_optin").set({
      relationshipId: "rel_agree",
      affectedPartnerIds: [ALICE_UID, BOB_UID],
      category: "SEXUAL_BOUNDARIES",
      title: "Intimacy boundaries",
      terms: "Discussed openly.",
      proposedByUid: ALICE_UID,
      lastEditedByUid: ALICE_UID,
      consentedUids: [ALICE_UID],
      consentDates: { [ALICE_UID]: "Dec 7, 2026" },
      version: 1,
      status: "PROPOSED",
      adultBoundaryOptIn: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cannot approve for everyone on creation
  await assertFails(
    aliceDb.collection("relationshipAgreements").doc("agr_forge").set({
      relationshipId: "rel_agree",
      affectedPartnerIds: [ALICE_UID, BOB_UID],
      category: "COMMUNICATION",
      title: "Check-in cadence",
      terms: "Evening text before 9pm.",
      proposedByUid: ALICE_UID,
      lastEditedByUid: ALICE_UID,
      consentedUids: [ALICE_UID, BOB_UID],
      consentDates: { [ALICE_UID]: "Dec 7, 2026", [BOB_UID]: "Dec 7, 2026" },
      version: 1,
      status: "APPROVED",
      adultBoundaryOptIn: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid proposal by Alice (status PROPOSED, version 1, Alice's consent + date)
  await assertSucceeds(
    aliceDb.collection("relationshipAgreements").doc("agr_1").set({
      relationshipId: "rel_agree",
      affectedPartnerIds: [ALICE_UID, BOB_UID],
      category: "PERSONAL_SPACE",
      title: "Solo study evenings",
      terms: "Tue/Thu evenings reserved for solo study.",
      proposedByUid: ALICE_UID,
      lastEditedByUid: ALICE_UID,
      consentedUids: [ALICE_UID],
      consentDates: { [ALICE_UID]: "Dec 7, 2026" },
      version: 1,
      status: "PROPOSED",
      adultBoundaryOptIn: false,
      revokedByUid: "",
      revokedAtLabel: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Outsider Charlie cannot read or tamper
  await assertFails(charlieDb.collection("relationshipAgreements").doc("agr_1").get());

  // Bob consents -> all affected partners consented -> status becomes APPROVED
  await assertSucceeds(
    bobDb.collection("relationshipAgreements").doc("agr_1").update({
      consentedUids: [ALICE_UID, BOB_UID],
      consentDates: { [ALICE_UID]: "Dec 7, 2026", [BOB_UID]: "Dec 7, 2026" },
      status: "APPROVED",
      updatedAt: ts(-5000),
    })
  );

  // Alice cannot silently edit terms while keeping APPROVED or Bob's consent
  await assertFails(
    aliceDb.collection("relationshipAgreements").doc("agr_1").update({
      terms: "Every evening solo.",
      updatedAt: ts(-4500),
    })
  );

  // Revision increments version to 2 and resets consentedUids to [editor] & status to PROPOSED
  await assertSucceeds(
    aliceDb.collection("relationshipAgreements").doc("agr_1").update({
      category: "PERSONAL_SPACE",
      title: "Solo study evenings",
      terms: "Tuesday evenings reserved for solo study.",
      lastEditedByUid: ALICE_UID,
      consentedUids: [ALICE_UID],
      consentDates: { [ALICE_UID]: "Dec 7, 2026" },
      version: 2,
      status: "PROPOSED",
      adultBoundaryOptIn: false,
      updatedAt: ts(-4000),
    })
  );

  // Either affected partner can independently revoke an agreement, locking further updates
  await assertSucceeds(
    bobDb.collection("relationshipAgreements").doc("agr_1").update({
      status: "REVOKED",
      revokedByUid: BOB_UID,
      revokedAtLabel: "Dec 7, 2026",
      updatedAt: ts(-3000),
    })
  );
  await assertFails(
    aliceDb.collection("relationshipAgreements").doc("agr_1").update({
      status: "PROPOSED",
      updatedAt: ts(-2000),
    })
  );
});

test("Audit: 18+ eligibility gate, co-host escalation lock, RSVP proof, and bounded venue stats", async () => {
  const MINOR_UID = "minor_unconfirmed_01";
  const minorDb = testEnv.authenticatedContext(MINOR_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = adminContext().firestore();
  const created = ts();

  // Seed UNCONFIRMED account and confirmed adults
  await seedAdultUser(minorDb, MINOR_UID, "MinorDraft", "UNCONFIRMED");
  await seedAdultUser(aliceDb, ALICE_UID, "Alice", "SELF_ATTESTED_18_PLUS");
  await seedAdultUser(bobDb, BOB_UID, "Bob", "SELF_ATTESTED_18_PLUS");
  await seedAdultUser(charlieDb, CHARLIE_UID, "Charlie", "SELF_ATTESTED_18_PLUS");

  // 1. UNCONFIRMED user can save unpublished draft, CANNOT publish profile, create event, datePlan, or relationship
  await assertSucceeds(
    minorDb.collection("publishedProfiles").doc(MINOR_UID).set({
      userId: MINOR_UID,
      published: false,
      approvedPublicProfileFields: { displayName: "MinorDraft", profilePhoto: "coral_sun", bio: "" },
      interests: [],
      relationshipIntent: "EXPLORING",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    minorDb.collection("publishedProfiles").doc(MINOR_UID).update({
      published: true,
      updatedAt: ts(-500),
    })
  );
  await assertFails(
    minorDb.collection("events").doc("ev_minor").set({
      title: "Minor Event",
      description: "Blocked",
      location: "Sunway Hub",
      date: "Sat 2pm",
      capacity: 4,
      hostId: MINOR_UID,
      coHostIds: [BOB_UID],
      status: "PENDING_APPROVAL",
      isPublicVenue: true,
      safetyInformation: "Public",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    minorDb.collection("datePlans").doc("plan_minor").set({
      creatorId: MINOR_UID,
      participants: [MINOR_UID],
      partnerName: "Someone",
      location: "Park",
      proposedActivities: ["Walk"],
      budget: "FREE",
      dateTime: "Sat 2pm",
      buddyModeFriendly: true,
      confirmationStatus: "DRAFTING",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    minorDb.collection("relationships").doc("rel_minor").set({
      memberIds: [MINOR_UID, BOB_UID],
      initiatorId: MINOR_UID,
      partnerId: BOB_UID,
      initiatorConsented: true,
      partnerConsented: false,
      status: "PENDING_CONSENT",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 2. Host Alice creates event with Bob as co-host; admin approves to OPEN
  await assertSucceeds(
    aliceDb.collection("events").doc("ev_audit").set({
      title: "Sunway Audit Board Games",
      description: "Quiet co-op board games.",
      location: "Sunway Campus Cafe",
      date: "Sun 3pm",
      capacity: 4,
      hostId: ALICE_UID,
      coHostIds: [BOB_UID],
      coHostDisplayNames: ["Bob"],
      registeredCount: 0,
      status: "PENDING_APPROVAL",
      isPublicVenue: true,
      safetyInformation: "Daytime campus cafe, two hosts",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("events").doc("ev_audit").update({
      status: "OPEN",
      approvedByAdminId: ADMIN_UID,
      updatedAt: ts(-5000),
    })
  );

  // Co-host Bob CANNOT add Charlie to coHostIds (privilege escalation blocked)
  await assertFails(
    bobDb.collection("events").doc("ev_audit").update({
      coHostIds: [BOB_UID, CHARLIE_UID],
      updatedAt: ts(-4000),
    })
  );
  // Primary host Alice CAN update coHostIds
  await assertSucceeds(
    aliceDb.collection("events").doc("ev_audit").update({
      coHostIds: [BOB_UID],
      coHostDisplayNames: ["Bob"],
      updatedAt: ts(-3500),
    })
  );

  // 3. Unregistered Charlie CANNOT directly bump registeredCount
  await assertFails(
    charlieDb.collection("events").doc("ev_audit").update({
      registeredCount: 1,
      status: "OPEN",
      updatedAt: ts(-3000),
    })
  );

  // Once Charlie creates deterministic eventRegistrations/{eventId}_{uid}, status-consistent bump succeeds, mismatched FULL fails
  await assertSucceeds(
    charlieDb.collection("eventRegistrations").doc(`ev_audit_${CHARLIE_UID}`).set({
      eventId: "ev_audit",
      userId: CHARLIE_UID,
      hostId: ALICE_UID,
      coHostIds: [BOB_UID],
      registrationStatus: "REGISTERED",
      attendanceStatus: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    charlieDb.collection("events").doc("ev_audit").update({
      registeredCount: 1,
      status: "FULL", // capacity is 4, so 1 cannot be FULL
      updatedAt: ts(-2500),
    })
  );
  await assertSucceeds(
    charlieDb.collection("events").doc("ev_audit").update({
      registeredCount: 1,
      status: "OPEN",
      updatedAt: ts(-2400),
    })
  );

  // 4. venueCommunityStats rejects metadata tampering and out-of-bounds counter spoofing
  await assertSucceeds(
    charlieDb.collection("venueCommunityStats").doc("venue_audit").set({
      venueName: "Sunway Campus Cafe",
      regionId: "sunway_bandar_sunway",
      totalEventsCount: 1,
      totalRegistrations: 1,
      totalAttended: 0,
      totalCancelled: 0,
      feedbackCount: 0,
      satisfactionSum: 0,
      futureInterestCount: 0,
      meetAgainCount: 0,
      minimumThreshold: 5,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("venueCommunityStats").doc("venue_audit").update({
      venueName: "Hijacked Venue",
      updatedAt: ts(-2000),
    })
  );
  await assertFails(
    aliceDb.collection("venueCommunityStats").doc("venue_audit").update({
      satisfactionSum: 999,
      feedbackCount: 1,
      updatedAt: ts(-1500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("venueCommunityStats").doc("venue_audit").update({
      feedbackCount: 1,
      satisfactionSum: 5,
      totalAttended: 1,
      futureInterestCount: 1,
      meetAgainCount: 1,
      updatedAt: ts(-1000),
    })
  );
});

test("Sunway Pilot: admin-only pilotMetrics reads, bounded +1 live telemetry, SLA moderationResponseHours, and optional demographics", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const minorDb = testEnv.authenticatedContext("minor_pilot_01").firestore();
  const adminDb = adminContext().firestore();
  const created = ts();

  await seedAdultUser(aliceDb, ALICE_UID, "Alice", "SELF_ATTESTED_18_PLUS");
  await seedAdultUser(bobDb, BOB_UID, "Bob", "SELF_ATTESTED_18_PLUS");
  await seedAdultUser(minorDb, "minor_pilot_01", "Unconfirmed", "UNCONFIRMED");

  // 1. Optional non-inferred research demographics inside privateProfiles (never public)
  await assertSucceeds(
    aliceDb.collection("privateProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      personalityResponses: { openness: 4, conscientiousness: 4, extraversion: 3, agreeableness: 5, stability: 4 },
      relationshipPreferences: { idealRelationship: "Partnered", ageRange: "21-26", expectationsNote: "" },
      communicationPreferences: { style: "Reflective", emotionalNeeds: "Presence" },
      personalValues: ["Honesty", "Growth"],
      futureGoals: "Build steady community in Bandar Sunway",
      boundaries: ["No ghosting"],
      privacySettings: {
        showBioPublicly: true,
        sharePersonalitySummary: false,
        notifyDateReminders: true,
        notifyWeeklyCheckIns: true,
        notifyCommunityEvents: true,
      },
      optionalAgeBand: "22–25",
      optionalCampusAffiliation: "Sunway University",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized optional demographics (> 48 chars)
  await assertFails(
    aliceDb.collection("privateProfiles").doc(ALICE_UID).update({
      optionalAgeBand: "x".repeat(60),
      updatedAt: ts(-500),
    })
  );

  // 2. Non-admins CANNOT create, list, or read pilotMetrics
  await assertFails(
    aliceDb.collection("pilotMetrics").doc("sunway_pilot_live").set({
      regionId: "sunway_bandar_sunway",
      communityLabel: "Sunway University & Bandar Sunway",
      weekNumber: 1,
      timeframeLabel: "Live Pilot Telemetry",
      minimumThreshold: 5,
      updatedAt: created,
    })
  );

  // Platform admin seeds live pilot telemetry doc
  await assertSucceeds(
    adminDb.collection("pilotMetrics").doc("sunway_pilot_live").set({
      regionId: "sunway_bandar_sunway",
      communityLabel: "Sunway University & Bandar Sunway",
      weekNumber: 1,
      timeframeLabel: "Live Pilot Telemetry",
      intentionFocus: "ALL",
      isSampleBenchmark: false,
      minimumThreshold: 5,
      registrationsStarted: 1,
      registrationsCompleted: 1,
      profilesViewed: 0,
      optionalAgeBandCounts: { "18–21": 3, "22–25": 6 },
      optionalCampusRoleCounts: { "Sunway University": 7 },
      updatedAt: created,
    })
  );

  await assertSucceeds(adminDb.collection("pilotMetrics").doc("sunway_pilot_live").get());
  await assertSucceeds(adminDb.collection("pilotMetrics").get());
  await assertFails(aliceDb.collection("pilotMetrics").doc("sunway_pilot_live").get());
  await assertFails(bobDb.collection("pilotMetrics").get());

  // 3. Confirmed 18+ member can apply bounded +1 telemetry increments on sunway_pilot_live
  await assertSucceeds(
    aliceDb.collection("pilotMetrics").doc("sunway_pilot_live").update({
      profilesViewed: 1,
      datePlansCreated: 1,
      coupleModeActivations: 1,
      updatedAt: ts(-400),
    })
  );

  // Reject out-of-bounds counter jump (+5), demographic bucket tampering, or non-live doc mutation
  await assertFails(
    bobDb.collection("pilotMetrics").doc("sunway_pilot_live").update({
      profilesViewed: 6,
      updatedAt: ts(-300),
    })
  );
  await assertFails(
    bobDb.collection("pilotMetrics").doc("sunway_pilot_live").update({
      optionalAgeBandCounts: { "18–21": 99 },
      updatedAt: ts(-300),
    })
  );
  await assertFails(
    minorDb.collection("pilotMetrics").doc("sunway_pilot_live").update({
      profilesViewed: 2,
      updatedAt: ts(-200),
    })
  );

  // 4. Safety report SLA moderationResponseHours only updatable by admin
  await assertSucceeds(
    aliceDb.collection("safetyReports").doc("rep_sla_01").set({
      reporterId: ALICE_UID,
      targetType: "EVENT",
      targetId: "ev_1",
      targetLabel: "Sunway Cafe Meetup",
      reason: "Safety guideline check",
      details: "Needs host check",
      status: "SUBMITTED",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("safetyReports").doc("rep_sla_01").update({
      status: "RESOLVED",
      moderationResponseHours: 0.5,
      updatedAt: ts(-100),
    })
  );
  await assertSucceeds(
    adminDb.collection("safetyReports").doc("rep_sla_01").update({
      status: "RESOLVED",
      moderationResponseHours: 1.75,
      updatedAt: ts(-100),
    })
  );
});


