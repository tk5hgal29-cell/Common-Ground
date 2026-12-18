package com.example.data

import com.example.model.AgeEligibilityStatus
import com.example.model.BudgetTier
import com.example.model.CompatibilityBreakdown
import com.example.model.PersonalityInsightItem
import com.example.model.RelationshipIntention
import com.example.model.RelationshipStructure
import com.example.model.SampleMatchProfile
import com.example.model.SampleVenue
import com.example.model.UserRelationshipProfile
import com.example.model.VenueCategory

object SampleCommunityData {

    val availableValues = listOf(
        "Emotional Honesty",
        "Curiosity",
        "Kindness",
        "Growth Mindset",
        "Autonomy",
        "Reliability",
        "Community",
        "Playfulness",
        "Calm Presence",
        "Creative Expression"
    )

    val availableBoundaries = listOf(
        "Slow, intentional pacing",
        "Daytime first meetings in public spaces",
        "Clear communication over guessing",
        "Respect for study & rest schedules",
        "Option to bring a friend (Buddy Mode)",
        "No pressure for instant texting replies"
    )

    val communicationStyles = listOf(
        "Warm & Reflective",
        "Direct & Thoughtful",
        "Playful & Curious",
        "Slow-paced & Written",
        "In-person First"
    )

    val availableEmotionalNeeds = listOf(
        "Active listening",
        "Consistent follow-through",
        "Space to recharge",
        "Warm reassurance",
        "Shared humor",
        "Honest check-ins"
    )

    val availableLifestylePrefs = listOf(
        "Morning walks & coffee",
        "Quiet weeknights",
        "Campus clubs & volunteering",
        "Cooking together",
        "Outdoors & parks",
        "Art, books & live acoustic music"
    )

    val preferredMeetingWays = listOf(
        "Quiet coffee or tea chat",
        "Daytime park or botanical walk",
        "Campus or museum exhibit",
        "Small-group community workshop",
        "Buddy Mode (bring a friend)"
    )

    val feelingTones = listOf(
        "Calm & Seen",
        "Curious & Warm",
        "Grounded",
        "Reflective",
        "Unsure — Taking It Slow",
        "Grateful"
    )

    val avatarPresets = listOf(
        "coral_sun" to "Warm Coral",
        "sage_leaf" to "Muted Sage",
        "navy_moon" to "Deep Navy",
        "amber_glow" to "Soft Amber"
    )

    val matchDealbreakerOptions = listOf(
        "Daytime first meetings in public spaces",
        "Slow, intentional pacing",
        "No pressure for instant texting replies",
        "Respect for study & rest schedules",
        "Option to bring a friend (Buddy Mode)"
    )

    val matchFeedbackReasons = listOf(
        "Shared values & pace",
        "Communication style fits well",
        "Communication mismatch",
        "Different lifestyle rhythm",
        "Intention felt unclear"
    )

    // Clearly labeled demo profiles until live peer matching is connected
    val sampleMatches = listOf(
        SampleMatchProfile(
            id = "sample_maya",
            name = "Maya",
            age = 22,
            contextLabel = "Design & Urban Ecology Student",
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP,
            coreValues = listOf("Honesty", "Curiosity", "Kindness", "Growth", "Patience"),
            interests = listOf("Botanical sketching", "Coffee & long walks", "Sunday farmer's markets", "Books & journaling"),
            preferredActivities = listOf("Daytime park or botanical walk", "Quiet coffee or tea chat"),
            communicationStyle = "Warm & Reflective",
            communicationFrequency = "Thoughtful evening catch-ups",
            personalSpaceNeed = "Balanced together & solo recharge",
            emotionalNeeds = listOf("Active listening", "Honest check-ins", "Space to recharge"),
            lifestyleRhythm = "Morning walks & coffee • Quiet weeknights",
            relationshipPace = "Slow & friendship-first",
            futureFocus = "Balanced focus on growth & connection",
            boundaryHighlight = "Prefers daytime public first dates & unhurried conversation",
            boundaries = listOf(
                "Daytime first meetings in public spaces",
                "Slow, intentional pacing",
                "Respect for study & rest schedules"
            ),
            bioSnippet = "Learning how cities can feel gentler. Looking for someone who enjoys honest talks over tea and taking things at a real-life pace.",
            avatarInitials = "M",
            avatarToneIndex = 0,
            structure = RelationshipStructure.MONOGAMOUS,
            structureDisclosedPublicly = true
        ),
        SampleMatchProfile(
            id = "sample_devon",
            name = "Devon",
            age = 24,
            contextLabel = "Community Library Coordinator",
            intention = RelationshipIntention.LONG_TERM_PARTNERSHIP,
            coreValues = listOf("Stability", "Growth", "Honesty", "Respect", "Empathy"),
            interests = listOf("Board games & trivia", "Cooking & baking", "Campus clubs & volunteering", "Hiking & botanical parks"),
            preferredActivities = listOf("Small-group community workshop", "Quiet coffee or tea chat"),
            communicationStyle = "Direct & Thoughtful",
            communicationFrequency = "Steady daily check-ins",
            personalSpaceNeed = "Balanced together & solo recharge",
            emotionalNeeds = listOf("Consistent follow-through", "Honest check-ins", "Shared humor"),
            lifestyleRhythm = "Campus clubs & volunteering • Cooking together",
            relationshipPace = "Steady, intentional steps",
            futureFocus = "Balanced focus on growth & connection",
            boundaryHighlight = "Values clear plans and checking in before escalating commitment",
            boundaries = listOf(
                "Clear communication over guessing",
                "Daytime first meetings in public spaces",
                "Option to bring a friend (Buddy Mode)"
            ),
            bioSnippet = "Big believer that relationships grow through ordinary Tuesday evenings and shared curiosity, not grand gestures.",
            avatarInitials = "D",
            avatarToneIndex = 1,
            structure = RelationshipStructure.MONOGAMOUS,
            structureDisclosedPublicly = true
        ),
        SampleMatchProfile(
            id = "sample_elena",
            name = "Elena",
            age = 23,
            contextLabel = "Environmental Engineering Master's",
            intention = RelationshipIntention.SERIOUS_PARTNERSHIP,
            coreValues = listOf("Honesty", "Kindness", "Adventure", "Family", "Empathy"),
            interests = listOf("Hiking & botanical parks", "Cooking & baking", "Art, museums & photography", "Coffee & long walks"),
            preferredActivities = listOf("Daytime park or botanical walk", "Campus or museum exhibit"),
            communicationStyle = "Warm & Reflective",
            communicationFrequency = "Unhurried every-other-day texts",
            personalSpaceNeed = "High solo recharge time",
            emotionalNeeds = listOf("Warm reassurance", "Space to recharge", "Active listening"),
            lifestyleRhythm = "Early bird mornings • Outdoors & parks",
            relationshipPace = "Steady, intentional steps",
            futureFocus = "Deep focus on study/career right now",
            boundaryHighlight = "Values study blocks on weeknights and unhurried outdoor weekends",
            boundaries = listOf(
                "Respect for study & rest schedules",
                "No pressure for instant texting replies",
                "Daytime first meetings in public spaces"
            ),
            bioSnippet = "Most energized on trail walks or sketching in sunlit libraries. Hoping to meet someone steady, curious, and communicative.",
            avatarInitials = "E",
            avatarToneIndex = 3,
            structure = RelationshipStructure.MONOGAMOUS,
            structureDisclosedPublicly = true
        ),
        SampleMatchProfile(
            id = "sample_noah",
            name = "Noah",
            age = 21,
            contextLabel = "Music Education Major",
            intention = RelationshipIntention.EXPLORING,
            coreValues = listOf("Curiosity", "Independence", "Kindness", "Patience", "Growth"),
            interests = listOf("Acoustic music & concerts", "Art, museums & photography", "Hiking & botanical parks", "Coffee & long walks"),
            preferredActivities = listOf("Buddy Mode (bring a friend)", "Campus or museum exhibit"),
            communicationStyle = "Playful & Curious",
            communicationFrequency = "Mostly in-person + logistics texts",
            personalSpaceNeed = "High solo recharge time",
            emotionalNeeds = listOf("Shared humor", "Space to recharge", "Active listening"),
            lifestyleRhythm = "Art, books & live acoustic music • Outdoors & parks",
            relationshipPace = "Slow & friendship-first",
            futureFocus = "Exploring life paths with open availability",
            boundaryHighlight = "Open to Buddy Mode group hangouts before one-on-one dates",
            boundaries = listOf(
                "Option to bring a friend (Buddy Mode)",
                "No pressure for instant texting replies",
                "Slow, intentional pacing"
            ),
            bioSnippet = "New to intentional dating and figuring out how to balance creative focus with building warm, supportive connections.",
            avatarInitials = "N",
            avatarToneIndex = 2,
            structure = RelationshipStructure.NOT_SURE_YET,
            structureDisclosedPublicly = true
        ),
        SampleMatchProfile(
            id = "sample_sam",
            name = "Sam",
            age = 25,
            contextLabel = "UX Apprentice & Intramural Runner",
            intention = RelationshipIntention.LONG_TERM_PARTNERSHIP,
            coreValues = listOf("Respect", "Honesty", "Growth", "Kindness", "Stability"),
            interests = listOf("Fitness, yoga & running", "Coffee & long walks", "Books & journaling", "Board games & trivia"),
            preferredActivities = listOf("Quiet coffee or tea chat", "Daytime park or botanical walk"),
            communicationStyle = "Direct & Thoughtful",
            communicationFrequency = "Thoughtful evening catch-ups",
            personalSpaceNeed = "Balanced together & solo recharge",
            emotionalNeeds = listOf("Consistent follow-through", "Active listening", "Warm reassurance"),
            lifestyleRhythm = "Balanced study/work & evening rest • Morning walks & coffee",
            relationshipPace = "Clear milestones & regular check-ins",
            futureFocus = "Balanced focus on growth & connection",
            boundaryHighlight = "Prefers daylight coffee chats and open conversations about expectations",
            boundaries = listOf(
                "Daytime first meetings in public spaces",
                "Clear communication over guessing",
                "Respect for study & rest schedules"
            ),
            bioSnippet = "Always down for an early weekend coffee walk or trading book notes. Looking for genuine partnership without games.",
            avatarInitials = "S",
            avatarToneIndex = 0,
            structure = RelationshipStructure.MONOGAMOUS,
            structureDisclosedPublicly = true
        ),
        SampleMatchProfile(
            id = "sample_leila",
            name = "Leila",
            age = 23,
            contextLabel = "Public Health Grad Student",
            intention = RelationshipIntention.CASUAL_DATING,
            coreValues = listOf("Honesty", "Independence", "Respect", "Stability", "Curiosity"),
            interests = listOf("Art, museums & photography", "Coffee & long walks", "Books & journaling"),
            preferredActivities = listOf("Quiet coffee or tea chat", "Small-group community workshop"),
            communicationStyle = "Direct & Thoughtful",
            communicationFrequency = "Steady daily check-ins",
            personalSpaceNeed = "High solo recharge time",
            emotionalNeeds = listOf("Honest check-ins", "Consistent follow-through", "Space to recharge"),
            lifestyleRhythm = "Morning walks & coffee • Quiet weeknights",
            relationshipPace = "Clear milestones & regular check-ins",
            futureFocus = "Deep focus on study/career right now",
            boundaryHighlight = "Practices transparent relationship agreements and upfront boundary conversations",
            boundaries = listOf(
                "Clear communication over guessing",
                "Daytime first meetings in public spaces",
                "No pressure for instant texting replies"
            ),
            bioSnippet = "Values explicit consent, emotional maturity, and building warm, steady agreements where everyone knows where they stand.",
            avatarInitials = "L",
            avatarToneIndex = 3,
            structure = RelationshipStructure.ETHICAL_NON_MONOGAMY,
            structureDisclosedPublicly = true
        )
    )

    // Expandable campus & city registry — Sunway University & Bandar Sunway is the active pilot
    val supportedRegions = listOf(
        com.example.model.CommunityRegion(
            regionId = "sunway_bandar_sunway",
            name = "Sunway University & Bandar Sunway",
            cityCountry = "Selangor, Malaysia",
            centerLat = 3.0680,
            centerLng = 101.6037,
            radiusMeters = 2500,
            isActivePilot = true,
            description = "Active Pilot Hub • Small-group (4–6) community gatherings around Sunway campus & Bandar Sunway.",
            emergencyGuidance = "Malaysia Emergency: 999 (Polis / Ambulance / MERS) or 112 • Meet only in well-lit public campus or Bandar Sunway venues."
        ),
        com.example.model.CommunityRegion(
            regionId = "subang_ss15",
            name = "Subang Jaya (SS15)",
            cityCountry = "Selangor, Malaysia",
            centerLat = 3.0762,
            centerLng = 101.5882,
            radiusMeters = 2500,
            isActivePilot = false,
            description = "Upcoming Expansion • Campus & LRT-accessible cafes and parks in SS15.",
            emergencyGuidance = "Malaysia Emergency: 999 • Use public daytime spaces near LRT SS15."
        ),
        com.example.model.CommunityRegion(
            regionId = "kl_university_network",
            name = "Kuala Lumpur Campus Network",
            cityCountry = "Kuala Lumpur, Malaysia",
            centerLat = 3.1209,
            centerLng = 101.6538,
            radiusMeters = 3500,
            isActivePilot = false,
            description = "Upcoming Expansion • Inter-university study circles, parks, and cultural venues.",
            emergencyGuidance = "Malaysia Emergency: 999 • Stick to public campus & transit-hub spaces."
        )
    )

    // Clearly labeled demo locations & social gatherings (never inventing real business details)
    val sampleVenues = listOf(
        SampleVenue(
            id = "venue_sunway_uni",
            name = "Sunway University Campus Hub (Demo Pin)",
            category = VenueCategory.UNIVERSITY,
            neighborhood = "Sunway Campus • Bandar Sunway",
            distanceLabel = "0.1 km",
            atmosphereTag = "Daytime public campus courtyard & library study tables (Demo)",
            upcomingEvent = "Study & Interest Circle • Thu 4:30 PM",
            suggestedActivity = "Campus study circle & warm drink in a public courtyard",
            budgetTier = BudgetTier.FREE,
            buddyModeWelcomed = true,
            mapX = 0.48f,
            mapY = 0.46f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 0.1,
            atmosphere = com.example.model.SocialAtmosphere.STUDY_FRIENDLY,
            activityTypes = listOf(
                com.example.model.CommunityActivityType.STUDY_INTEREST,
                com.example.model.CommunityActivityType.LANGUAGE_EXCHANGE
            ),
            typicalGroupSize = 5,
            dateWindow = com.example.model.EventDateWindow.THIS_WEEK,
            latitude = 3.0680,
            longitude = 101.6037
        ),
        SampleVenue(
            id = "venue_sunway_cafe",
            name = "Demo Cafe — Bandar Sunway Walk",
            category = VenueCategory.CAFE,
            neighborhood = "Bandar Sunway (Mock Location)",
            distanceLabel = "0.3 km",
            atmosphereTag = "Quiet & cozy sample cafe spot for 4–6 person chats (Mock)",
            upcomingEvent = "Language & Coffee Meetup • Sat 10:30 AM",
            suggestedActivity = "Daytime kopi or tea chat & language exchange",
            budgetTier = BudgetTier.LOW,
            buddyModeWelcomed = true,
            mapX = 0.30f,
            mapY = 0.34f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 0.3,
            atmosphere = com.example.model.SocialAtmosphere.QUIET_COZY,
            activityTypes = listOf(
                com.example.model.CommunityActivityType.CAFE_MEETUP,
                com.example.model.CommunityActivityType.LANGUAGE_EXCHANGE
            ),
            typicalGroupSize = 4,
            dateWindow = com.example.model.EventDateWindow.WEEKEND,
            latitude = 3.0695,
            longitude = 101.6019
        ),
        SampleVenue(
            id = "venue_sunway_restaurant",
            name = "Demo Eatery — Sunway Commons Row",
            category = VenueCategory.RESTAURANT,
            neighborhood = "Bandar Sunway (Mock Location)",
            distanceLabel = "0.4 km",
            atmosphereTag = "Casual communal table & shared cooking demo space (Mock)",
            upcomingEvent = "Small-Group Dumpling & Tea Night • Fri 6:30 PM",
            suggestedActivity = "Casual group dinner or beginner cooking session",
            budgetTier = BudgetTier.MODERATE,
            buddyModeWelcomed = true,
            mapX = 0.68f,
            mapY = 0.64f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 0.4,
            atmosphere = com.example.model.SocialAtmosphere.CASUAL_PLAYFUL,
            activityTypes = listOf(com.example.model.CommunityActivityType.COOKING),
            typicalGroupSize = 6,
            dateWindow = com.example.model.EventDateWindow.WEEKDAY_EVENING,
            latitude = 3.0668,
            longitude = 101.6062
        ),
        SampleVenue(
            id = "venue_sunway_park",
            name = "Demo Public Park — Sunway Green Trail",
            category = VenueCategory.PARK,
            neighborhood = "Bandar Sunway (Mock Location)",
            distanceLabel = "0.7 km",
            atmosphereTag = "Shaded lakeside & morning walking loop (Mock)",
            upcomingEvent = "Morning Walking & Hiking Prep Group • Sun 8:00 AM",
            suggestedActivity = "Unhurried morning park walk & stretching",
            budgetTier = BudgetTier.FREE,
            buddyModeWelcomed = true,
            mapX = 0.74f,
            mapY = 0.25f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 0.7,
            atmosphere = com.example.model.SocialAtmosphere.ACTIVE_OUTDOORS,
            activityTypes = listOf(com.example.model.CommunityActivityType.HIKING),
            typicalGroupSize = 6,
            dateWindow = com.example.model.EventDateWindow.WEEKEND,
            latitude = 3.0715,
            longitude = 101.6075
        ),
        SampleVenue(
            id = "venue_sunway_bookstore",
            name = "Demo Bookstore — Student Reading Nook",
            category = VenueCategory.BOOKSTORE,
            neighborhood = "Bandar Sunway (Mock Location)",
            distanceLabel = "0.5 km",
            atmosphereTag = "Calm browsing tables & book-swap corner (Mock)",
            upcomingEvent = "Quiet Book Swap & Interest Circle • Wed 5:30 PM",
            suggestedActivity = "Browse books together and swap one favorite chapter",
            budgetTier = BudgetTier.FREE,
            buddyModeWelcomed = true,
            mapX = 0.22f,
            mapY = 0.56f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 0.5,
            atmosphere = com.example.model.SocialAtmosphere.STUDY_FRIENDLY,
            activityTypes = listOf(
                com.example.model.CommunityActivityType.STUDY_INTEREST,
                com.example.model.CommunityActivityType.CAFE_MEETUP
            ),
            typicalGroupSize = 4,
            dateWindow = com.example.model.EventDateWindow.WEEKDAY_EVENING,
            latitude = 3.0660,
            longitude = 101.6001
        ),
        SampleVenue(
            id = "venue_sunway_sports",
            name = "Demo Sports Court — Bandar Sunway Rec",
            category = VenueCategory.SPORTS,
            neighborhood = "Bandar Sunway (Mock Location)",
            distanceLabel = "1.1 km",
            atmosphereTag = "Public badminton & social sports courts (Mock)",
            upcomingEvent = "Beginner Badminton Social (6 spots) • Tue 6:00 PM",
            suggestedActivity = "Friendly doubles badminton or evening jog",
            budgetTier = BudgetTier.LOW,
            buddyModeWelcomed = true,
            mapX = 0.80f,
            mapY = 0.46f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 1.1,
            atmosphere = com.example.model.SocialAtmosphere.ACTIVE_OUTDOORS,
            activityTypes = listOf(com.example.model.CommunityActivityType.SPORTS),
            typicalGroupSize = 6,
            dateWindow = com.example.model.EventDateWindow.THIS_WEEK,
            latitude = 3.0685,
            longitude = 101.6115
        ),
        SampleVenue(
            id = "venue_sunway_social",
            name = "Demo Social Lounge — Board Game Loft",
            category = VenueCategory.SOCIAL_VENUE,
            neighborhood = "Bandar Sunway (Mock Location)",
            distanceLabel = "0.6 km",
            atmosphereTag = "Phone-free table games & beginner-friendly hosts (Mock)",
            upcomingEvent = "Cozy Co-op Board Games (5 seats) • Sat 3:00 PM",
            suggestedActivity = "Small-group cooperative board games & snacks",
            budgetTier = BudgetTier.LOW,
            buddyModeWelcomed = true,
            mapX = 0.34f,
            mapY = 0.76f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 0.6,
            atmosphere = com.example.model.SocialAtmosphere.CASUAL_PLAYFUL,
            activityTypes = listOf(com.example.model.CommunityActivityType.BOARD_GAMES),
            typicalGroupSize = 5,
            dateWindow = com.example.model.EventDateWindow.WEEKEND,
            latitude = 3.0642,
            longitude = 101.6020
        ),
        SampleVenue(
            id = "venue_sunway_event_hub",
            name = "Demo Community Space — Sunway Canopy",
            category = VenueCategory.EVENT,
            neighborhood = "Bandar Sunway (Mock Location)",
            distanceLabel = "0.4 km",
            atmosphereTag = "Hosted small-group workshops & multilingual tables (Mock)",
            upcomingEvent = "Multilingual Exchange & Tea • Sun 2:30 PM",
            suggestedActivity = "Guided 4–6 person language exchange & cultural snacks",
            budgetTier = BudgetTier.FREE,
            buddyModeWelcomed = true,
            mapX = 0.56f,
            mapY = 0.30f,
            regionId = "sunway_bandar_sunway",
            distanceKm = 0.4,
            atmosphere = com.example.model.SocialAtmosphere.CASUAL_PLAYFUL,
            activityTypes = listOf(
                com.example.model.CommunityActivityType.LANGUAGE_EXCHANGE,
                com.example.model.CommunityActivityType.COOKING
            ),
            typicalGroupSize = 6,
            dateWindow = com.example.model.EventDateWindow.WEEKEND,
            latitude = 3.0702,
            longitude = 101.6048
        ),
        SampleVenue(
            id = "venue_ss15_preview",
            name = "Demo SS15 Cafe Corner (Expansion Preview)",
            category = VenueCategory.CAFE,
            neighborhood = "SS15 Subang Jaya (Mock Preview)",
            distanceLabel = "2.1 km",
            atmosphereTag = "Preview hub showing expandable multi-campus support (Mock)",
            upcomingEvent = null,
            suggestedActivity = "Low-key coffee & study check-in near LRT SS15",
            budgetTier = BudgetTier.LOW,
            buddyModeWelcomed = true,
            mapX = 0.46f,
            mapY = 0.48f,
            regionId = "subang_ss15",
            distanceKm = 2.1,
            atmosphere = com.example.model.SocialAtmosphere.QUIET_COZY,
            activityTypes = listOf(com.example.model.CommunityActivityType.CAFE_MEETUP),
            typicalGroupSize = 4,
            dateWindow = com.example.model.EventDateWindow.THIS_WEEK,
            latitude = 3.0762,
            longitude = 101.5882
        ),
        SampleVenue(
            id = "venue_kl_preview",
            name = "Demo KL Campus Garden (Expansion Preview)",
            category = VenueCategory.PARK,
            neighborhood = "Kuala Lumpur (Mock Preview)",
            distanceLabel = "1.4 km",
            atmosphereTag = "Preview hub for Kuala Lumpur university network (Mock)",
            upcomingEvent = null,
            suggestedActivity = "Daytime park stroll & campus book exchange",
            budgetTier = BudgetTier.FREE,
            buddyModeWelcomed = true,
            mapX = 0.52f,
            mapY = 0.44f,
            regionId = "kl_university_network",
            distanceKm = 1.4,
            atmosphere = com.example.model.SocialAtmosphere.ACTIVE_OUTDOORS,
            activityTypes = listOf(com.example.model.CommunityActivityType.HIKING),
            typicalGroupSize = 6,
            dateWindow = com.example.model.EventDateWindow.WEEKEND,
            latitude = 3.1209,
            longitude = 101.6538
        )
    )

    val safetyReportReasons = listOf(
        "Uncomfortable or boundary-crossing behavior",
        "Event was not in a public venue",
        "No co-host present or unsafe setup",
        "Misleading description or cost",
        "Spam or solicitation"
    )

    val guestPreviewEvents = listOf(
        com.example.model.CommunityEvent(
            eventId = "guest_ev_boardgames",
            title = "Cozy Co-op Board Games (Demo Gathering)",
            description = "Phone-free cooperative tabletop games for 5 curious Sunway students. Bring a friendly spirit!",
            location = "Demo Social Lounge — Board Game Loft, Bandar Sunway",
            regionId = "sunway_bandar_sunway",
            venueId = "venue_sunway_social",
            activityType = com.example.model.CommunityActivityType.BOARD_GAMES.name,
            hostId = "sample_host_1",
            hostDisplayName = "Devon (Verified Host)",
            coHostIds = listOf("sample_host_2"),
            coHostDisplayNames = listOf("Maya"),
            date = "Sat • 3:00 PM",
            dateWindow = com.example.model.EventDateWindow.WEEKEND.name,
            capacity = 5,
            registeredCount = 3,
            costLabel = "RM 10 (table share)",
            budgetTier = BudgetTier.LOW.name,
            atmosphere = com.example.model.SocialAtmosphere.CASUAL_PLAYFUL.name,
            distanceKm = 0.6,
            status = com.example.model.EventStatus.OPEN.name,
            safetyInformation = "Public board game loft, Host + Co-host present, Buddy Mode welcomed."
        ),
        com.example.model.CommunityEvent(
            eventId = "guest_ev_walk",
            title = "Morning Lakeside Walk & Coffee (Demo Gathering)",
            description = "Unhurried morning loop around Sunway's shaded green path followed by iced kopi at a public courtyard.",
            location = "Demo Public Park — Sunway Green Trail",
            regionId = "sunway_bandar_sunway",
            venueId = "venue_sunway_park",
            activityType = com.example.model.CommunityActivityType.HIKING.name,
            hostId = "sample_host_3",
            hostDisplayName = "Elena (Verified Host)",
            coHostIds = listOf("sample_host_4"),
            coHostDisplayNames = listOf("Sam"),
            date = "Sun • 8:00 AM",
            dateWindow = com.example.model.EventDateWindow.WEEKEND.name,
            capacity = 6,
            registeredCount = 4,
            costLabel = "Free",
            budgetTier = BudgetTier.FREE.name,
            atmosphere = com.example.model.SocialAtmosphere.ACTIVE_OUTDOORS.name,
            distanceKm = 0.7,
            status = com.example.model.EventStatus.OPEN.name,
            safetyInformation = "Daytime public trail walk, mandatory check-in/out with Co-host."
        ),
        com.example.model.CommunityEvent(
            eventId = "guest_ev_language",
            title = "Multilingual Tea & Book Swap (Demo Gathering)",
            description = "Practice English, Bahasa Melayu, Mandarin, or Japanese over warm tea and swap a favorite book.",
            location = "Demo Bookstore — Student Reading Nook, Bandar Sunway",
            regionId = "sunway_bandar_sunway",
            venueId = "venue_sunway_bookstore",
            activityType = com.example.model.CommunityActivityType.LANGUAGE_EXCHANGE.name,
            hostId = "sample_host_2",
            hostDisplayName = "Maya (Verified Host)",
            coHostIds = listOf("sample_host_5"),
            coHostDisplayNames = listOf("Noah"),
            date = "Wed • 5:30 PM",
            dateWindow = com.example.model.EventDateWindow.WEEKDAY_EVENING.name,
            capacity = 4,
            registeredCount = 2,
            costLabel = "Free / Optional tea",
            budgetTier = BudgetTier.FREE.name,
            atmosphere = com.example.model.SocialAtmosphere.STUDY_FRIENDLY.name,
            distanceKm = 0.5,
            status = com.example.model.EventStatus.OPEN.name,
            safetyInformation = "Well-lit public campus-side bookstore, 4-person table limit."
        )
    )

    fun defaultGuestProfile(): UserRelationshipProfile = UserRelationshipProfile(
        userId = "guest_local",
        displayName = "Guest Explorer",
        bio = "Trying Common Ground around Sunway in local Guest Preview mode.",
        ageConfirmed18Plus = true,
        ageEligibilityStatus = AgeEligibilityStatus.SELF_ATTESTED_18_PLUS.name,
        onboardingCompleted = true,
        intention = RelationshipIntention.SERIOUS_PARTNERSHIP.name,
        relationshipStructure = RelationshipStructure.MONOGAMOUS.name,
        shareRelationshipStructurePublicly = true,
        idealRelationship = "Kind, honest conversations that start calmly in real life.",
        futureGoals = "Grow personally while meeting thoughtful people nearby.",
        values = listOf("Emotional Honesty", "Curiosity", "Kindness", "Growth Mindset", "Calm Presence"),
        boundaries = listOf(
            "Daytime first meetings in public spaces",
            "Slow, intentional pacing",
            "Respect for study & rest schedules"
        ),
        emotionalNeeds = listOf("Active listening", "Honest check-ins", "Space to recharge"),
        lifestylePreferences = listOf(
            "Morning walks & coffee",
            "Outdoors & parks",
            "Art, books & live acoustic music"
        ),
        preferredMeetingWays = listOf("Daytime park or botanical walk"),
        communicationStyle = "Warm & Reflective",
        communicationFrequency = "Thoughtful evening catch-ups",
        personalSpaceNeed = "Balanced together & solo recharge",
        relationshipPace = "Slow & friendship-first",
        avatarPresetId = "coral_sun"
    )
}
