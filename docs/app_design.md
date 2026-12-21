# Food Hunter — ICT602 Mobile Technology
## Master project blueprint, UI design specification and implementation plan

**Version:** 1.0  
**Planning date:** 21 December 2026  
**Team:** Four members  
**Delivery window:** Seven days (confirm the exact submission date with the lecturer)  
**Platform:** Native Android, Java and XML, minimum Android 7.0 / API 24  
**Status:** Approved concept and proposed implementation; no application has been built or tested yet.

> **Working tagline:** Hunt good food. Spend less. Grow a pet.

---

## 1. Executive summary

Food Hunter is a mobile food discovery application for Malaysian students who want affordable meals and local hidden gems, including warung, pasar malam and roadside stalls. It combines existing Google Places listings with food spots submitted by the community. The main target is food costing RM7 or less.

Students can explore a map, search and filter nearby food spots, save favourites, contribute missing stalls, add photos, review food, share spots with friends through QR codes and check in using GPS. Registered users earn Hunter Points, compete on a leaderboard and care for a virtual pet companion.

The distinguishing feature is not simply showing restaurants on a map: it is combining student-budget information, community-discovered stalls and rewarding food exploration in one mobile experience.

### 1.1 Problem statement

Students may struggle to discover affordable meal choices around campus or unfamiliar areas. Existing map listings may not include informal stalls, exact menu prices or community-supplied information relevant to Malaysian students. Food Hunter aims to improve discovery with a focused budget filter, community contributions and mobile location features.

This is the project motivation, not a proven research finding. Validate claims about student needs through literature and actual user feedback before presenting them as findings.

### 1.2 Project objectives

1. Develop a native Android prototype supporting guest discovery and registered user authentication, including email/password, Google sign-in, password reset and logout.
2. Show nearby food spots within a 3 km radius using GPS, Google Maps, Google Places and Firestore community listings.
3. Enable authenticated users to create, search, update and delete their own food spot and review records through an online database.
4. Implement camera photo capture, QR spot sharing and scanning, GPS check-in, accelerometer-based random food discovery, vibration and notifications.
5. Implement a points-based leaderboard and virtual companion that respond to successful user activities.
6. Demonstrate end-to-end features on real Android devices and record the results of functional and usability tests before submission.

### 1.3 Target audience

- Primary: Malaysian university and college students.
- Secondary: budget-conscious diners, food explorers and community contributors.
- Initial testing: a small campus or neighbourhood area, not nationwide coverage.

---

## 2. Requirements and decisions

| Area | Agreed direction |
|---|---|
| Accounts | Normal registered users and guests; no admin app or admin screen |
| Guest mode | Explore map, search, view spots/reviews, filters and directions |
| Registered users | All guest features, plus posting, reviews, favourites, points, check-ins, pet, leaderboard and personal notifications |
| Ownership | Users may edit/delete only their own food spots and reviews |
| Data | Google Places for existing businesses; Firestore for user-submitted spots and app-specific metadata |
| Distance | Nearby discovery within 3 km; proposed GPS check-in threshold 100 m |
| Budget | RM7 and below |
| Halal | Halal and Non-Halal filters; unknown data remains unclassified, not falsely labelled |
| QR | **Food spot sharing only — not check-in or payment** |
| Check-in | **GPS proximity**, +10 points, one reward per user per spot per rolling 24 hours |
| Reviews | Allowed without check-in; qualifying GPS check-in adds an accurately described badge |
| Pet | Automatically created for new accounts; evolves with points; stats decrease over time |
| Notifications | Local notifications plus Firebase Cloud Messaging (FCM); background saved-spot alerts subject to permissions |
| Visual style | Playful, gamified, student-friendly Malaysian food theme |
| Live demo | **Temporary classroom food spot**, created using real GPS |
| Technology | Android Studio Empty Views Activity, Java + XML, Material 3 for Views, Groovy Gradle DSL, API 24 |

### 2.1 Proposed defaults still open to adjustment

- UI language: English for the initial submission; optional Malay localization later.
- Pet evolution names: Baby Nasi, Hunter Nasi, Legend Nasi
- Colour palette, exact pet rewards and detailed point anti-abuse limits below.
- 100 m check-in radius and GPS quality threshold, tested on physical phones.
- Additional filters: RM7.01–RM15, above RM15, any price.
- Google Places/Cloud billing owner and spending controls must be approved by the team before enabling paid services.
- FCM automation and background geofencing depend on available time and backend/device setup. These are not assumed implemented.

### 2.2 Out of scope

Bank QR payments, ordering, delivery, restaurant owner accounts, merchant QR installations, mandatory admin application, friend network, live multiplayer, nationwide data entry and guaranteed proof of food purchases. These are not requirements for the one-week prototype.

---

## 3. Core user journeys

### 3.1 Guest discovery

Splash → Login / Continue as Guest → Map → Search or marker → Spot Detail → Directions.

If a guest selects a registered-only action, show a sign-in dialog and return to the intended action after successful authentication. Viewing the map does not require login.

### 3.2 Add a hidden gem

Login → Add → Enter name, description, meal price → Capture photo → Select Halal information → Current GPS or manual map pin → Validate → Publish → +20 points → Display on nearby map and search.

### 3.3 Share a food spot by QR

Registered or guest user opens a visible spot → Share via QR → Friend opens scanner → Scan code from another phone → Validate payload → Retrieve spot → Spot Detail.

QR generation requires no stall owner, physical QR sign, payment integration or manual nationwide installation. No points are awarded merely for sharing or scanning a QR code.

### 3.4 Check in and review

Logged-in user → Spot Detail → Check In → Retrieve fresh coordinates → Distance and accuracy validation → Verify cooldown → Save event and award +10 → Update pet and streak → Optional review (+5 for first eligible review).

### 3.5 Shake-to-pick

Open Map → Shake phone → Choose a random spot from the currently available nearby results (respect filters) → Vibration → Show result, Details or Try Again → Directions / Spot Detail.

---

## 4. Information architecture and screen inventory

Use one MainActivity with a bottom navigation container. Authentication and secondary screens are destinations managed within the activity (e.g. AndroidX Navigation with Java-compatible fragments). Keep the five primary tabs visible where useful; hide bottom navigation on authentication, camera/scanner and full-screen detail flows. The app can use the Android system splash screen without a second launcher activity.

| # | Screen / destination | Primary contents and actions |
|---:|---|---|
| 1 | Splash | Original logo; route to Login, guest session or Map |
| 2 | Login | Email, password, Google sign-in, forgot password, Continue as Guest |
| 3 | Sign up | Name, email, password, confirmation; create profile/pet once |
| 4 | Reset password | Email, send reset link, status |
| 5 | Map (tab) | Current GPS, labelled pins, 3 km radius, filters, QR scanner, notifications, recenter |
| 6 | Search (tab) | Search input, nearby results, budget, Halal, distance, sort |
| 7 | Spot detail | Photo, name, source, location, price, Halal provenance, reviews, directions, favourites, check-in, QR share, owner actions |
| 8 | QR scanner | Camera preview, scan frame, validation, close; share QR as a dialog on detail |
| 9 | Shake to pick | Result card, shake again, details, directions |
| 10 | Add/Edit spot (tab or detail destination) | Form, photo capture, price, Halal, GPS/pin, save |
| 11 | Write/Edit review | Rating, comments, optional camera photo, submit/delete own review |
| 12 | Favourites (tab) | Saved spots, remove, open details |
| 13 | Profile (tab) | Name, points, rank, streak, pet preview, leaderboard, history, logout |
| 14 | Si Nasi | Evolved mascot, mood, fullness, energy, happiness, daily snack and pet interaction |
| 15 | Leaderboard | Week / Month / All-time, top-three podium, own row highlight |
| 16 | Notifications | Notification history and preferences |

Dialogs / subflows rather than separate tabs: location selection, QR display, check-in confirmation, delete confirmation, photo permission, check-in history, settings and sign-in prompt. The physical camera may open through a system activity.

```mermaid
flowchart TD
  S[Splash] --> A[Authentication or guest]
  A --> M[MainActivity: bottom navigation]
  M --> Map[Map]
  M --> Search[Search]
  M --> Add[Add]
  M --> Fav[Favourites]
  M --> Profile[Profile]
  Map --> Detail[Spot detail]
  Search --> Detail
  Fav --> Detail
  Map --> QR[QR scanner]
  QR --> Detail
  Map --> Shake[Shake result]
  Shake --> Detail
  Detail --> Review[Review]
  Detail --> Share[Share QR dialog]
  Detail --> Check[GPS check-in]
  Profile --> Pet[Si Nasi]
  Profile --> Leader[Leaderboard]
  Map --> Notif[Notifications]
```

---

## 5. Visual design specification

### 5.1 Brand and design tokens (proposed)

Create an original logo: a location pin containing a rice-ball silhouette or a smiling rice ball wrapped in banana leaf. Avoid copying TikTok's pet, proprietary logos or other mascot artwork. Use consistent original illustrations for Si Nasi.

| Token | Hex / value | Use |
|---|---|---|
| Mango | #F59E42 | Brand accent, rewards, highlights |
| Pandan | #548B57 | Food discovery and positive states |
| Cream | #FFF5E4 | Light screen background |
| Golden | #F4CF62 | Streaks and rank highlights |
| Cocoa | #493629 | Primary text on light backgrounds |
| Dark green | #285D3B | Primary action background with light text |
| White | #FFFFFF | Cards and form surfaces |
| Error | #B3261E | Error states with appropriate contrast |
| Spacing | 4 / 8 / 12 / 16 / 24 dp | Consistent layout |
| Corner radius | 12–20 dp | Cards and buttons |
| Type | Roboto / Android system | 24–28sp headings, 16sp body, 14sp labels |
| Touch area | At least 48dp | Tap targets |

Use Material 3 Views themes, MaterialButton, MaterialCardView, TextInputLayout, ChipGroup, BottomNavigationView, RecyclerView, Snackbar and progress indicators. Check contrast; orange/yellow accents should generally use dark text rather than white small text. Use semantic icons with accessible labels. Support larger font sizes and scrolling.

### 5.2 Wireframes (not final artwork)

**Map / discovery**

```text
┌────────────────────────────────┐
│ Food Hunter             [Bell] │
│ [ Search affordable food    ]  │
│ [Within 3 km] [≤ RM7] [Halal] │
│ ┌────────────────────────────┐ │
│ │      ● Warung A            │ │
│ │           ◎ You            │ │
│ │  ● Stall B          [GPS]  │ │
│ │                     [QR]   │ │
│ └────────────────────────────┘ │
│ [Si Nasi] Shake to discover    │
│ Map   Search   Add   Fav   Me  │
└────────────────────────────────┘
```

Map markers: labelled stall names where legible; cluster or reveal labels on tap at low zoom. Community and Google-source listings have distinct markers and accessible source labels.

**Spot details**

```text
┌────────────────────────────────┐
│ [Back]                [Share] │
│        Food photo              │
│ Warung Mak Teh        [Heart] │
│ RM3–RM7 · 450 m                │
│ Halal · User-reported          │
│ [Directions] [Check In +10]   │
│ [Share via QR]                 │
│ Reviews (rating + comments)    │
│ [Write review]                │
│ Owner only: [Edit] [Delete]   │
└────────────────────────────────┘
```

**Si Nasi and leaderboard**

```text
┌────────────────────────────────┐
│ Si Nasi            3-day streak│
│       (original mascot)        │
│          Happy                 │
│ Fullness  ███████░░░  70%       │
│ Energy    ████████░░  80%       │
│ Happiness █████████░  90%       │
│ [Daily snack]    [Pet Si Nasi] │
│ Discover food to earn points   │
└────────────────────────────────┘

┌────────────────────────────────┐
│ Leaderboard                     │
│ [Week] [Month] [All-time]       │
│       #2        #1       #3     │
│        ▄       ███       ▂     │
│ 4. Hunter A          200 pts   │
│ 5. You               180 pts   │
│ ...                            │
└────────────────────────────────┘
```

All screens need useful empty/loading/error states. Show unknown prices honestly; if location permission is denied, support manual area/pin selection or a predefined test area with an explicit label. An offline or invalid QR must not silently award points.

---

## 6. Technology and setup

| Layer | Technology / responsibilities |
|---|---|
| Development | Android Studio, Empty Views Activity, Java, XML, Gradle Groovy |
| Android | minSdk 24; compileSdk/targetSdk compatible with the selected current stable dependencies and lecturer requirements |
| UI | AndroidX, Material Components / Material 3 Views, Navigation, RecyclerView, ViewBinding |
| Account | Firebase Authentication: email/password, Google through Credential Manager, password reset |
| Database | Cloud Firestore; user profiles, metadata, reviews, favourites, check-ins and points |
| Images | Firebase Cloud Storage; camera intent or CameraX, content URI / FileProvider, compression |
| Map | Google Maps SDK for Android, Fused Location Provider |
| External listings | Places SDK for Android Nearby Search (New), Place Details, requested fields only |
| QR | ZXing Android Embedded or compatible ZXing integration; ZXing encoder for shareable QR |
| Sensors | SensorManager, SensorEventListener, TYPE_ACCELEROMETER |
| Haptics | Vibrator / VibrationEffect API guard; VIBRATE permission where needed |
| Local reminders | WorkManager or appropriate inexact scheduling, NotificationManager |
| Remote messages | Firebase Cloud Messaging; trusted backend for automatic triggers |
| Authoritative rewards | Firebase callable Cloud Functions / trusted backend, with transactions and validation |
| Collaboration | One GitHub repository, feature branches, shared Firebase dev project, pull requests |

Do not assume latest dependency versions will all support API 24. Pin compatible tested versions, use Firebase BoM for Firebase dependencies, note Android Gradle Plugin/JDK requirements in README and make a clean build on Day 1. For Google auth, register debug SHA fingerprints and configure the provider and OAuth client correctly. Use Google ID token exchange in Firebase, not custom password storage.

### 6.1 Billing and access dependency — confirm on Day 1

- Google Places requires an API key and billing enabled. Enable Maps and Places APIs, restrict Android keys to package name/signing SHA fingerprint and relevant APIs, configure quotas and budget alerts. Fetch nearby results on meaningful refresh, not every location event; requesting additional fields can cost more.
- Firebase Cloud Storage requires the Blaze billing plan under current requirements. Cloud Functions deployment also generally requires Blaze. Budget alerts are not hard spending caps.
- Obtain team authorization and a responsible billing owner before enabling paid services. Do not publish private server credentials, unrestricted keys, service account JSON, secrets or user data to GitHub.
- If billing cannot be approved, retain the fixed project goal but immediately discuss a lecturer-approved reduced prototype: Firestore-owned sample/community records and non-billed features. Do not falsely claim live Places, Storage or automated FCM work. Map/Places billing availability may affect map display.
- Storage uploads should be compressed, validated, quota-limited and deleted/cleaned up responsibly.
- Test Google Sign-In with registered fingerprints for each build used in the demo, not just one developer's machine.

### 6.2 Permissions and device handling

| Feature | Android handling |
|---|---|
| GPS | ACCESS_COARSE_LOCATION / ACCESS_FINE_LOCATION; rationale and graceful approximate/denied handling |
| Camera / QR | CAMERA runtime request when scanning or when direct capture requires it; use supported activity result APIs |
| Photo storage | App-specific files and FileProvider; avoid broad storage permission |
| Vibration | VIBRATE; API 26+ VibrationEffect, legacy fallback, check hardware |
| Network | INTERNET; handle offline/error state |
| Notifications | Create channels on API 26+; POST_NOTIFICATIONS on API 33+ |
| Background geofences | Ask separately and only for opt-in saved-spot alerts; background location permission on API 29+ as applicable |
| Accelerometer | Register only while relevant screen is active, unregister in lifecycle |

Background geofence and push delivery can be delayed or restricted by OS/device settings. Do not promise delivery after force-stop or exact timing. Do not request all permissions on first launch.

---

## 7. Data architecture and integration

### 7.1 Two sources, one UI model

```mermaid
flowchart LR
  G[Google Places live results] --> R[Spot repository: normalize and deduplicate]
  F[Firestore community spots] --> R
  O[Firestore app-owned metadata and review records] --> R
  R --> M[Map, search and detail]
  M --> C[Check-in and rewards service]
  C --> F
```

- Google Maps supplies the basemap, not a complete food-stall database. Nearby Search supplies existing businesses around a point.
- Firestore stores crowdsourced spots, exact contributor-reported meal prices, Halal information, reviews and ratings, favourites and activity.
- A Google listing has a stable Google Place ID; use this to fetch fresh details. Do not indefinitely replicate Google Maps Content in Firestore. Preserve Google attribution, comply with permitted storage/caching terms and fetch data as needed.
- Use a canonical spot key: `community_<documentId>` for community listings and `google_<encodedPlaceId>` for Google listings. Normalize/encode IDs consistently and validate length/format. Store the original place ID for resolution.
- Google listings cannot be edited/deleted by app users. Users can add app-specific reviews/metadata on a Google-linked key, subject to validation. Only community spots have editable owner-controlled core records.
- Prefer one combined UI result per matched identity. Link a community spot to an existing Place ID if applicable; avoid creating duplicates. If no matching ID exists, display community entry independently.
- Fetch the user's position, query Google Places within a 3,000 m circle and community spots within geographic bounds, calculate exact distance, merge and filter by <= 3,000 m. For campus-scale demo, a small bounded Firestore query and client-side exact distance is enough; use geohash/geospatial querying for larger deployment.
- Google Places may not supply all listings or exact food prices/Halal status. Do not label a business RM7 or Halal without app-specific evidence. Unknown stays unknown, and is excluded from explicit price/Halal filters.

### 7.2 Navigation to food spots

Use an intent to open a map/directions application using the destination coordinates or resolved Place ID. If no maps application is available, open a web directions URL. This is simpler than building in-app routing and avoids a separate routing API requirement. Check for a handler and keep the source detail page available.

### 7.3 Firestore schema (proposed contract)

Timestamps are Firestore Timestamp values written by trusted server logic/serverTimestamp; IDs are strings. Prices are integer sen to avoid money rounding issues. Only public-safe profile data should appear on rankings.

```text
users/{uid}
  displayName, avatarKey, createdAt, updatedAt
  totalPoints: int
  weekKey: string, weeklyPoints: int
  monthKey: string, monthlyPoints: int
  lastActiveLocalDate: string, currentStreak: int
  pet: { fullnessAtUpdate, energyAtUpdate, happinessAtUpdate,
         statsUpdatedAt, lastFedAt, lastSnackDate, lastPetAt }
  preferences: { petReminder, nearbyFavouriteAlert, reviewAlert }

users/{uid}/favourites/{spotKey}
  spotKey, source, googlePlaceId? , savedAt

users/{uid}/devices/{deviceId}
  fcmToken, updatedAt (private owner/service access)

users/{uid}/notifications/{notificationId}
  type, title, message, spotKey?, createdAt, readAt?

publicProfiles/{uid}
  displayName, avatarKey, totalPoints, rankKey

spots/{communityId}
  ownerId, name, description, location: GeoPoint, geohash?
  priceMinSen, priceMaxSen, halalStatus, halalSource
  photoStoragePath, createdAt, updatedAt
  linkedGooglePlaceId?, status: ACTIVE | DELETED
  demoOnly: boolean (demo environment only)

spotMeta/{spotKey}
  source: COMMUNITY | GOOGLE
  communityId? , googlePlaceId?
  appPriceMinSen?, appPriceMaxSen?
  halalStatus?, halalSource?, metadataContributorId?
  ratingSum, ratingCount, updatedAt

spotMeta/{spotKey}/reviews/{uid}
  authorId, rating: 1..5, comment, photoStoragePath?
  checkinBadge, createdAt, updatedAt, status

checkins/{uid}/spots/{spotKey}
  lastCheckinAt, lastCheckinEventId

users/{uid}/checkinHistory/{eventId}
  spotKey, eventAt, method: GPS, distanceMetres, pointsAwarded

pointEvents/{eventId}
  uid, action, spotKey, points, eventAt, weekKey, monthKey

leaderboards/{periodKey}/entries/{uid}
  displayName, avatarKey, points, updatedAt
  (periodKey = all | week_YYYY-Www | month_YYYY-MM)
```

The private user document may cache current counters; period leaderboard documents are the source for historical period scores and should be written in the same reward transaction. Derive rank from totalPoints rather than letting a client assign it. Malaysia time zone Asia/Kuala_Lumpur defines Monday-start weeks, months and streak dates. Store server timestamps in UTC. For a deleted community spot, remove it from discovery, make old QR codes return unavailable, retain audit/reward history, and clean up dependent content/storage according to the deletion policy. Firestore does not automatically delete subcollections.

### 7.4 Security and consistency

- Guest reads: active public spot records, published reviews, approved public metadata and public profile fields only. Private account data is not public.
- Registered creates: validate name, price, location, photo type/size, rating, allowed fields and document ownership. Only owners can edit/delete their own community spots/reviews; Google core data is read-only.
- Favourites, device tokens, notification history and user settings are owner-only. Logout clears sensitive UI and device notification registration where appropriate.
- Protect authoritative points, check-in timestamps, review badge, pet reward stats, public ranks and aggregates from arbitrary client writes. Prefer callable backend functions and server timestamps. Clients should never directly set their score.
- Use deterministic idempotency keys, server-side transaction checks and one review per user per spot. Review updates do not award new points; deletion and recreation do not reset the reward eligibility. Apply a reasonable proposed rate limit for qualifying new spots and suspicious duplicates.
- Check-ins record minimal location-derived data, not continuous location trails. Backend verifies known spot coordinates and client-reported location/distance and freshness; this is still not fraud-proof because device location can be manipulated.
- Upload images in scoped paths such as `spots/{ownerUid}/{spotId}/...` and `reviews/{uid}/{spotKey}/...`. Enforce authenticated ownership, file limits and safe content types with Storage Rules. Do not expose private media or banking QR payloads.
- Test Firestore/Storage Rules with other users and unauthenticated requests, ideally using Firebase Emulator Suite for rules testing in addition to the real-device demonstration.
- If authoritative functions cannot be deployed, a client transaction plus strict rules may be used only as a clearly documented reduced classroom prototype after security review; do not claim it prevents client spoofing. Prioritize integrity over an unrestricted points field.

---

## 8. Feature specifications and acceptance criteria

### 8.1 GPS check-in (chosen method)

1. Require an authenticated account and an active spot.
2. Request a fresh location; if permission denied, stale or insufficiently accurate, explain and offer retry.
3. Compute straight-line distance in metres (e.g. Android Location.distanceBetween or Haversine). Proposed threshold: <= 100 m; use a recent fix and a proposed accuracy limit of <= 50 m, adjusted and disclosed after actual testing. Do not silently bypass location checks.
4. Send spot ID, coordinates, reported accuracy and request ID to the backend. Resolve spot's validated coordinates; for Google spots obtain an appropriately permitted fresh result rather than trusting arbitrary client destination data.
5. In one transaction, ensure rolling 24 hours since last check-in for this UID and spot, record event, update counters/pet, save cooldown timestamp and update applicable leaderboard records.
6. Commit before displaying success. Show +10 points, new total, Si Nasi fed and haptic feedback; repeated attempts show time until eligible. Different spots have independent cooldowns.
7. For a review, badge means **GPS Check-In** (or "Checked in nearby"), not verified purchase/physical proof. Non-check-in reviews remain allowed.

```mermaid
flowchart TD
  A[Tap Check In] --> B{Signed in?}
  B -- No --> C[Sign in prompt]
  B -- Yes --> D[Fresh GPS fix]
  D --> E{Accurate and within 100 m?}
  E -- No --> F[Retry or move closer]
  E -- Yes --> G{24 h cooldown passed?}
  G -- No --> H[Remaining cooldown]
  G -- Yes --> I[Validated reward transaction]
  I --> J[+10, feed pet, update leaderboard]
```

### 8.2 QR spot sharing (chosen QR feature)

Use ZXing to generate a QR bitmap for a canonical spot identifier. Example payloads:

```text
foodhunter:spot:v1:community:warung_mak_teh
foodhunter:spot:v1:google:<encoded-place-id>
```

Encode identifiers safely; do not include names, location, account details, payment information or credentials in the QR. For sharing, display QR in a detail dialog, optionally support sharing the generated image. For scanning, use camera permission and a scan frame, parse only the exact supported prefix/version/source, reject unrelated QR codes (including payment codes), resolve Firestore or Places, handle missing/deleted listings and open Spot Detail. No automatic check-in or points from scan. A friend can scan a screen directly; no printing or physical installation is required.

### 8.3 CRUD, camera and reviews

- Add/edit form: name (required), price range or unknown, user-reported Halal choice or skip, description, food photo, current GPS/manual pin. Reject invalid/negative prices and inverted ranges; prevent accidental double submission.
- Capture actual photo, preview and retake; upload compressed image via Storage, then publish document. Handle upload failure and orphan cleanup. No photo permission should block discovering food.
- Owner edit/delete only: confirmation on delete, refresh map/search/favourites; show deleted listing as unavailable.
- Reviews: 1–5 stars, comments, optional camera image, one review document per user/spot. Permit review with no check-in; add check-in badge if criteria met. Aggregate Food Hunter ratings separately from Google ratings.
- Favourites: save/remove by canonical spotKey; display in tab; re-resolve external listing as needed.

### 8.4 Search and filters

Search by name and description for community records plus fetched Google result names; support optional Places Text Search if time and billing allow. Start with local filtering of already fetched nearby results. Filters: RM7 and below (known affordable priced item/range, proposed minimum <=700 sen with price range always visible), RM7.01–RM15, above RM15, any price; Halal, Non-Halal, all; distance and sort. No certification assurance based merely on community claims. Label user reports explicitly, allow unspecified as internal state, and link to official Halal Malaysia verification if useful. Do not treat unknown as Non-Halal.

### 8.5 Shake sensor

Use accelerometer, remove/normalize gravity, tune threshold empirically, debounce (proposed 1–2 seconds), register on map resume/unregister on pause. Pick from filtered nearby available result list, vibrate briefly and navigate to result card. Handle no results, unavailable sensor and permissions/device settings; provide manual "Surprise me" fallback. Never repeatedly trigger pages without user intent.

### 8.6 Notifications

| Event | Delivery plan | Priority |
|---|---|---|
| Si Nasi hungry | Local scheduled reminder; recalculate current mood and cancel stale reminders | Core |
| New review on your spot | Firestore review trigger in trusted backend sends FCM to owner (exclude own review) | Target |
| Nearby saved spot | Opt-in geofence around selected favourites; local notification; throttle repeated alerts | Target |
| Daily snack | Optional local reminder | Stretch |

Use channels for pet, nearby spots and reviews; preferences and channels respect user choices. FCM token stored privately and refreshed; never embed server credentials in Android code. Show notification history for actual events if implemented; tapping opens target destination. Test foreground, background and denied permission; FCM console test notification verifies transport only, not automatic review logic. Use background geofence only if permission granted; otherwise foreground proximity alert and document the difference.

---

## 9. Gamification rules

| Activity | Reward | Eligibility |
|---|---:|---|
| Successful GPS check-in | +10 | One per spot per user per rolling 24 h |
| New review | +5 | First qualifying review per user/spot; edits/recreates not rewarded |
| Add food spot | +20 | New, valid, non-duplicate community listing; proposed abuse limits |
| Share or scan QR | 0 | Sharing is discovery, not check-in |
| Login/favourite/pet tap | 0 | No Hunter Points from these actions |

### 9.1 Rank and pet evolution

| Total points | Hunter rank | Proposed pet stage |
|---:|---|---|
| 0–99 | Hunter | Baby Nasi |
| 100–499 | Pro Hunter | Hunter Nasi |
| >=500 | Legend | Legend Nasi |

Leaderboard: top three podium with clearly ordered ranks; list sorted by points descending with a stable tie-break (UID or earliest achieved), own row highlighted even outside top results. Tabs Week / Month / All-time read corresponding period entries. Fetch top 50 for first prototype; show own rank when available through a count/query or clearly label own points if exact rank is not implemented.

### 9.2 Si Nasi stats (proposed balance)

Use original coherent artwork for Happy, Hungry, Weak and evolution stages. Every new user begins with a pet and 100% stats. Persist last update and baseline values. Compute elapsed whole hours when the pet screen opens or a reward is processed (no continuously running background timer). Clamp all stats to 0–100.

- Fullness decays 5 per hour; energy 3; happiness 2.
- Mood: Happy less than 8 h since last feeding; Hungry from 8 to less than 24 h; Weak from 24 h onward. This uses the user's newer eight-hour suggestion, replacing the initial twelve-hour threshold.
- Pet becomes weak but never dies; virtual stats are unrelated to the student's real eating behaviour. No purchases required.
- Successful check-in: +50 fullness, +10 energy, +10 happiness; update lastFedAt.
- New qualifying spot: +25 fullness; update lastFedAt.
- Review: +15 happiness.
- Daily free snack (once per Malaysia calendar day): +30 fullness, update lastFedAt.
- Pet tap: +5 happiness with proposed 60-minute cooldown; no Hunter Points.
- Optional discovery reward (+20 energy) only for meaningful unique discovery if implemented, not every tap; omit if difficult to validate.
- Streak: proposed one successful check-in on consecutive Malaysia calendar days; first day sets 1; additional same-day visits don't increment; gap resets to 1 on next qualifying day. In UI show 0 when previous active date is older than yesterday.

No real-world food consumption is tracked or required. Use server-timed changes for authoritative reward events and validate snack/tap limits.

---

## 10. Java / XML architecture

Suggested package (finalize before creating Firebase Android app): `com.example.foodhunter`. Replace example namespace with agreed group namespace.

```text
app/src/main/java/com/example/foodhunter/
  MainActivity.java
  ui/auth/ SplashFragment, LoginFragment, SignUpFragment, ResetPasswordFragment
  ui/map/ MapFragment, SpotMapController, ShakeResultFragment
  ui/search/ SearchFragment, SpotAdapter
  ui/add/ AddSpotFragment, LocationPickerFragment
  ui/details/ SpotDetailFragment, ReviewFragment, ReviewAdapter, QrShareDialog
  ui/qr/ QrScannerFragment
  ui/favourites/ FavouritesFragment
  ui/profile/ ProfileFragment, PetFragment, LeaderboardFragment
  ui/notifications/ NotificationsFragment
  model/ Spot, SpotMeta, Review, HunterProfile, CheckIn, PetState, PointEvent
  data/ AuthRepository, SpotRepository, ReviewRepository, FavouriteRepository
  data/ PlacesRepository, RewardRepository, NotificationRepository
  viewmodel/ MapViewModel, SpotDetailViewModel, ProfileViewModel
  service/ LocationProvider, ShakeDetector, FoodHunterMessagingService
  service/ PetReminderWorker, GeofenceReceiver
  util/ DistanceUtils, QrPayloadCodec, PeriodKeys, PermissionHelper, PhotoUtils
app/src/main/res/
  layout/ activity_main.xml, fragment_login.xml, fragment_map.xml, fragment_search.xml,
          fragment_add_spot.xml, fragment_spot_detail.xml, fragment_qr_scanner.xml,
          fragment_review.xml, fragment_favourites.xml, fragment_profile.xml,
          fragment_pet.xml, fragment_leaderboard.xml, fragment_notifications.xml,
          plus other screen/dialog/item layouts
  navigation/ nav_graph.xml
  menu/ bottom_navigation.xml
  values/ colors.xml, themes.xml, strings.xml, dimens.xml
  drawable/ original app logo, pet stages and mood assets, icons
backend/ or functions/
  callable reward/check-in functions, review trigger, validations (optional separate trusted backend)
firestore.rules
firestore.indexes.json
storage.rules
README.md
```

Keep UI classes responsible for rendering and user interactions; repositories own data access, utility functions own pure calculations, and backend functions own rewards. Use lifecycle-aware listeners and release references in onDestroyView. Define shared model fields and method signatures before four members begin implementing. Java Android client and Groovy Gradle are fixed; if Firebase Cloud Functions are used, the separate cloud backend may use supported server languages (not Android app Kotlin).

---

## 11. Day-by-day implementation and teamwork

| Member | Lead module | Concrete deliverables |
|---|---|---|
| 1 | Foundation & account | Android project, navigation, Material theme, Auth, profile, shared model contracts, integration |
| 2 | Discovery | Google APIs, GPS, nearby search/map markers, filters, directions, shake sensor, geofence if time |
| 3 | Community | Firestore spot CRUD, camera, Storage, reviews/favourites and QR spot linking |
| 4 | Gamification & QR | QR generation/scanning, GPS reward service, leaderboard, Si Nasi, local and remote notifications |

Member 2 provides shared location contract to Member 4. Member 3 and 4 agree canonical keys before implementing QR/rewards. All four write tests, screenshots, report sections and prepare demo explanations. Member 1 coordinates merges; no one owns all integration alone.

| Day | Deliver by end of day |
|---:|---|
| 1 | Confirm billing/requirements and package; create GitHub, Firebase, Gradle build, one physical phone test; lock schema/navigation/API contracts; start report |
| 2 | Login/guest/sign-up/reset, map and nearby results, Firestore CRUD skeleton; simple shared theme |
| 3 | Add/edit/delete, photo upload, map/search, detail, favourites, reviews; merge and test two users |
| 4 | QR sharing/scanning and GPS check-in/cooldown; points, rank, leaderboard, pet baseline |
| 5 | Shake, vibration, local notifications, FCM transport and automatic trigger if available; geofencing if permissions and schedule allow; integrate |
| 6 | Real-device systematic testing, security checks, fix failures, collect actual evidence, finish report and slides |
| 7 | Classroom rehearsal, clean build/tag, prepare backup device/video/screenshots and submit |

Git branches: main (verified demo build), feature/auth, feature/discovery, feature/community, feature/gamification. Pull latest regularly, use PRs, coordinate changes to shared Gradle and resource files and record meaningful contributions. Avoid parallel duplicate MainActivity or model implementations.

### Priority gates

- P0 (must complete): authentication/guest, navigation, Firestore CRUD/search, basic map/GPS, camera photo, QR share/scan, GPS check-in, points, leaderboard/pet core, real-device demo.
- P1 (important): Google auth, directions, filters, shake/haptic, local reminders, polished UI, secure reward functions, FCM transport/automatic review event where deployable.
- P2 (stretch if blocked): always-background nearby notifications, comprehensive moderation, advanced animation, exact own rank beyond first page, expanded search, localization.

This schedule is ambitious. Do not leave all integration until Day 6. A functioning, tested application earns stronger evidence than a long list of unimplemented claims; explicitly report incomplete features.

---

## 12. Assessment mapping and verification

The supplied ICT602 project rubric (p. 1) weights sum to 25; highest score 4 gives 100 possible marks.

| Assessment criterion | Max marks | Planned evidence |
|---|---:|---|
| Depth of knowledge | 4 | Explain data sources, backend ownership, GPS, QR and lifecycle |
| Organization | 4 | Structured slides and timed demo |
| Variety of presentation materials | 4 | Real phones, slides, actual screenshots/video backup |
| Delivery | 4 | Rehearsal, each member explains module |
| Teamwork | 4 | Git history, responsibility matrix, integration |
| Content | 8 | Student-budget theme and original mascot |
| Information processing | 12 | Online CRUD/search, reviews, favourites |
| Authentication | 8 | Register, email login, Google login, reset, logout, guest |
| User interface | 12 | Material 3, consistent components, accessibility, screen states |
| User interaction | 8 | Validation, permission handling, toast/snackbar, haptic, alerts |
| Ease of navigation | 8 | Five bottom tabs, clear detail/back flow |
| Mobile features | 16 | GPS/maps, camera, code scanner, sensor, notifications, connectivity |
| Miscellaneous | 8 | Logo/splash, Google API/auth, leaderboard/pet |
| **Total** | **100** | Marks depend on lecturer scoring; no guarantee |

Mobile features + information processing + UI constitute 40 possible marks. Prioritize functioning examples. The PDF warns that emulator demonstrations score very low; use real phones.

### 12.1 Test matrix (blank results until execution)

| ID | Test | Expected |
|---|---|---|
| T01 | Guest explore / restricted action | Browse allowed; sign-in prompt for write |
| T02 | Email account, reset, Google sign-in, logout | Valid session and clear errors; no duplicate pet |
| T03 | Add spot with real camera + photo | DB commit, correct map pin, image visible to other device |
| T04 | Owner edit/delete; other account tries same | Owner permitted; other account rejected by rules |
| T05 | Search and budget/Halal/distance filters | Correct known values; unknown not misclassified |
| T06 | QR share from two physical phones | Correct spot opened, no point reward |
| T07 | Invalid/payment/deleted spot QR | Clear rejection or unavailable; no crash/reward |
| T08 | GPS check-in inside threshold | +10 once, pet and leaderboard update |
| T09 | Outside radius / stale fix / permission denied | No reward; clear feedback |
| T10 | Repeat within 24 h, simultaneous retries | No duplicate; transaction/idempotency |
| T11 | Two different spots, expiry boundary | Independent cooldowns; eligible after 24h |
| T12 | Review with and without check-in | Correct badge, +5 one time only |
| T13 | Save/remove favourite | Correct private account data |
| T14 | Shake/vibration and no nearby result | One random result; no crash; fallback |
| T15 | Pet decay, snack, rank thresholds | Bounds, cooldown, consistent evolution |
| T16 | Weekly/monthly boundaries and own rank | Correct Malaysia period and points |
| T17 | Local notification in background | Works if permitted; stale reminder cancelled |
| T18 | FCM review notification | Actual owner receives message if backend deployed |
| T19 | Geofence while backgrounded | Opt-in; actual behaviour documented |
| T20 | Offline / denied permissions / storage failure | Clear state, safe retry, no false success |
| T21 | API 24-compatible device/emulator plus modern physical phone | Build compatibility, version guards; demo on real phone |
| T22 | Rules: score tampering, other UID data, unauthorized upload | Denied; no unauthorized points/media access |

Add columns for actual result, pass/fail, test device, date, evidence and tester in the report or test log. Never invent passing results, usability scores or measured performance.

---

## 13. Classroom demonstration (selected approach)

### 13.1 Preparation

- Use two signed-in physical phones plus backup device if possible.
- Test GPS accuracy and Wi-Fi/mobile data in actual classroom before presentation. Charge devices; install tested release/debug APKs; verify Google keys/sign-in and notification permissions.
- Prepare an actual packet of nasi lemak or sample food photo. Use the Food Hunter camera to capture it live if possible.
- Use a separate demo Firebase environment or conspicuously named temporary listing: "Food Hunter Demo Stall — Classroom (TEST)". Do not mislead real users; remove it afterwards. Do not use fake coordinates or bypass the cooldown in the live GPS demo.
- Prepare two accounts and existing sample points/spot history for visual leaderboard/pet. Clearly label test data and do not confuse seeded scores with real user achievement.
- If classroom GPS is weak, try near a window or safe outdoor/campus location; show a clearly labelled prerecorded real-device backup if the lecturer allows. Do not silently simulate GPS. Prepare backups for internet failure, upload latency and expired sessions.

### 13.2 Seven-minute proposed run

| Time | Presenter / action | Evidence |
|---|---|---|
| 0:00–0:35 | Member 1: introduce problem and app; guest → login | Authentication, navigation |
| 0:35–1:20 | Member 2: map, 3 km results, budget/Halal, directions | Maps, Places, GPS |
| 1:20–2:35 | Member 3 (Phone A): add classroom demo stall, take photo, current GPS, publish; edit name/price | Camera, CRUD, Firebase, +20 points |
| 2:35–3:25 | Member 4 (Phone B): scan the QR shown on Phone A; opens the same listing | Camera/QR sharing, cross-device database |
| 3:25–4:15 | Phone B: press GPS check-in, get +10; retry to show cooldown | GPS, reward integrity, haptic |
| 4:15–5:05 | Phone B: write review (+5), badge, save favourite | Review, favourites, online data, FCM if working |
| 5:05–5:45 | Member 4: show Si Nasi, points, rankings | Gamification, pet evolution |
| 5:45–6:25 | Member 2: shake to pick; show real reminder/notification if ready | Sensor, vibration, notifications |
| 6:25–7:00 | Member 3: delete temporary test spot; recap and handoff | Delete, limitations, teamwork |

Do not rely on background alerts firing at the exact instant; demonstrate an actual pre-tested recent notification plus its real trigger if timing allows. If QR scanning or network fails, use a fresh real scan or clearly identified backup evidence. Keep lecturer informed of any limitations.

---

## 14. Presentation and report plan

### 14.1 Thirteen-slide outline

1. Title, team, Food Hunter logo.
2. Problem background / student-budget motivation.
3. Objectives and scope.
4. Existing-app comparison (research-backed, not assumed).
5. Proposed features and user journey.
6. Mobile hardware and API integration.
7. Application architecture and Firestore data design.
8. UI design and five-tab navigation.
9. GPS check-in and QR sharing (separate flows).
10. Hunter Points, leaderboard and Si Nasi.
11. Implementation and testing evidence.
12. Limitations, future work and team contribution.
13. Conclusion and live demo / questions transition.

Use supplied template if lecturer provides one. Keep slides visual, large text and actual screenshots from the built app. Present real findings, not fabricated metrics.

### 14.2 Report (target 20–30 pages, A4, Times New Roman 11pt)

Proposed 25-page allocation; confirm whether title/contents/references count towards limit.

| Section | Approx. pages | Contents |
|---|---:|---|
| Front matter + abstract | 2 | Title, contents, motivation, methods, actual findings, future work |
| Chapter 1: Introduction | 3 | Problem, objectives, scope, significance |
| Chapter 2: Literature review | 4 | Similar apps, feature comparison, relevant sources, gap |
| Chapter 3: Methodology | 5 | Development approach, architecture, schema, UI design, tech, timeline |
| Chapter 4: Implementation/results/testing | 8 | Actual screens, fulfilment evidence, test results and analysis |
| Chapter 5: Conclusion/recommendations | 2 | Achievements, limitations, future work |
| References | 1 | Consistent reference style, credible sources |
| **Total** | **25** | Adjust after lecturer guidance |

The attached PDF also contains report/poster/booth forms labelled ICT650/CSP650. Confirm which apply to ICT602. For the report, the provided form emphasizes prototype/results/testing (largest weight), methodology, comparison of existing applications and well-supported claims. Include labelled figures and tables, not fabricated conclusions.

### 14.3 GitHub submission checklist

- [ ] Clean reproducible Gradle build and README installation steps.
- [ ] App architecture, Firebase setup, permission requirements and version details.
- [ ] No private credentials or personal data committed.
- [ ] Firestore and Storage rules, indexes and backend notes/functions included as applicable.
- [ ] Real screenshots, test cases/results, known limitations and group contributions.
- [ ] Tagged demonstration version / final commit, APK if permitted by lecturer.
- [ ] Source code, slide deck and report meet lecturer's actual submission requirements.

---

## 15. Risks and next decisions

| Risk | Mitigation |
|---|---|
| Only one week, no implementation yet | Shared interfaces on day one; daily integrated build; trim stretch features before core |
| Billing unavailable / unexpected costs | Team consent, API quotas, restrict requests, budget alerts, reduced scope only with approval |
| GPS poor indoors | Fresh fixes, accuracy checks, classroom rehearsal, backup real demonstration |
| Google pricing / Halal gaps | User-contributed metadata with provenance; no unknown classification |
| Points tampering / fake posts | Trusted reward code, rules, idempotency, cooldown, rate limit, document limitations |
| Push/geofence restrictions | Opt-in, foreground fallback, verify actual device behaviour, avoid exact-time promises |
| Missing data / duplicate listings | Small labelled demo dataset, canonical IDs, deduplication and unavailable states |
| QR abuse | Validate payload format, resolve permitted spot, no payments or automatic rewards |
| Merge conflicts | One repository, four bounded modules, shared models before coding |

**Before coding:** confirm billing owner, package name, group names, exact deadline, required report format, whether automatic FCM and background geofencing are mandatory, and approved English/Malay language choice. Suggested defaults above allow the team to start the core setup while those decisions are made.

**Success criterion:** a tested real-phone flow that demonstrates guest→sign-in, live map discovery, camera/CRUD, QR shared between devices, GPS check-in with 24-hour protection, points, pet and leaderboard, plus the implemented sensor/notification features. Report actual results and known gaps.

---

## 16. Reference material

Primary assignment source: *ICT602 project rubric*, supplied PDF, p. 1 (presentation evaluation criteria; supplementary report forms pp. 4–6). User-approved scope is based on our Food Hunter planning discussion; technical and UI defaults are proposed, not completed implementation.

Official documentation (consulted for planning on 21 December 2026; check dependency versions and policies during setup):

- Google Places Android Nearby Search: https://developers.google.com/maps/documentation/places/android-sdk/nearby-search
- Google Places Android policies: https://developers.google.com/maps/documentation/places/android-sdk/policies
- Places usage/billing: https://developers.google.com/maps/documentation/places/android-sdk/usage-and-billing
- Firebase Storage billing / FAQ: https://firebase.google.com/docs/storage/faq-and-troubleshooting
- Firebase Google authentication: https://firebase.google.com/docs/auth/android/google-signin
- Firestore Rules conditions: https://firebase.google.com/docs/firestore/security/rules-conditions
- Firebase FCM server environment: https://firebase.google.com/docs/cloud-messaging/server-environment
- Firebase Android message reception: https://firebase.google.com/docs/cloud-messaging/android/receive-messages
- Android location permissions: https://developer.android.com/develop/sensors-and-location/location/permissions
- Malaysian Halal status verification: https://www.halal.gov.my/?lang=en

Additional implementation references to consult during coding: Android Developers documentation for notifications, geofencing, sensors, Activity Result APIs and Material Components; ZXing and ZXing Android Embedded repositories. Record actual versions and scholarly sources in the final report.

---

**Final direction:** Food Hunter uses QR codes for sharing food spots, GPS for check-in, Firebase for community and personal data, and Si Nasi to reward exploration. The classroom demonstration uses a temporary test food spot at the real presentation location. No payment QR integration, nationwide merchant installation or separate admin interface is required.
