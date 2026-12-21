# Food Hunter — Implementation Plan for AI Developers

**Source:** Food Hunter master blueprint v1.0 (21 December 2026)
**Platform:** Native Android, Java + XML, Groovy Gradle DSL, minSdk 24, Material 3 for Views
**Team:** Four members (M1 Foundation & Account, M2 Discovery, M3 Community, M4 Gamification & QR)
**Schedule:** Seven days. Day numbers below match blueprint section 11.

---

## How to use this plan

1. Do the steps in order inside each phase. Do not start a step until every step listed under **Depends on** has passed its test.
2. Each step is small enough for one focused work session. If a step grows beyond that, split it and note the split in the team log.
3. Each step ends with a **Test**. A step is only done when that test passes on the stated target (unit test, Firebase Emulator, or a physical phone). Record the result in the test log (step ID, date, device, tester, pass/fail, evidence such as a screenshot or log excerpt).
4. Never mark a test as passed without running it. If a test cannot be run (no billing, no second phone), mark it **Blocked**, say why, and continue with steps that don't depend on it.
5. This plan has no code. Developers write the code. When a step names a class, file, field or value, use exactly that name so that the four modules fit together.

### Ground rules for every step

- Java only for the Android client. XML layouts with ViewBinding. No Kotlin in the app module.
- Every UI string goes in `strings.xml`. Every colour goes in `colors.xml`. Every spacing or size goes in `dimens.xml`.
- Never commit API keys, `google-services.json` from a production project, service-account files, keystores or user data. Use `local.properties` or a git-ignored secrets file, and make sure `.gitignore` covers them.
- Never let the client write points, rank, check-in timestamps, review badges, pet reward stats or leaderboard entries directly. The trusted backend does that (Phase 14).
- Unknown price or Halal status stays **unknown**. Never show a default of "RM7" or "Halal".
- All period and streak dates use the **Asia/Kuala_Lumpur** time zone. Weeks start on Monday. Server timestamps are stored in UTC.
- Prices are stored as whole **sen** (integers). RM7.00 = 700 sen.
- Register sensor listeners and location updates in `onResume` and release them in `onPause`. Clear binding references in `onDestroyView`.
- Request each runtime permission only when the user first triggers the feature that needs it, never all at once on first launch.

### Shared constants (lock these on Day 1, step 2.1)

| Constant | Value |
|---|---|
| Nearby radius | 3,000 m |
| Check-in distance limit | 100 m (adjust only after real-phone testing, step 15.6) |
| Check-in GPS accuracy limit | 50 m |
| Location fix freshness limit | 60 seconds (proposed) |
| Check-in cooldown | Rolling 24 hours, per user per spot |
| Budget limit | 700 sen |
| Price bands | ≤700 sen; 701–1500 sen; >1500 sen; any |
| Points | Check-in +10; first review +5; new spot +20; QR share/scan 0; login/favourite/pet tap 0 |
| Ranks | 0–99 Hunter; 100–499 Pro Hunter; ≥500 Legend |
| Pet stages | Baby Nasi; Hunter Nasi; Legend Nasi (same thresholds as ranks) |
| Pet decay per whole hour | Fullness −5, Energy −3, Happiness −2, clamped 0–100 |
| Pet mood | Happy <8 h since last fed; Hungry 8 to <24 h; Weak ≥24 h |
| Shake debounce | 1.5 seconds (proposed, tune in step 18.3) |
| Pet tap cooldown | 60 minutes |
| QR payload prefix | `foodhunter:spot:v1:` followed by `community:` or `google:` and the ID |
| Canonical spot keys | `community_<documentId>` and `google_<encodedPlaceId>` |

---

## Phase 0 — Pre-flight decisions (Day 1 morning, whole team)

### Step 0.1 — Confirm open decisions
- **Owner:** M1 (records), whole team (decides)
- **Do:** Get written answers for: billing owner for Google Cloud and Firebase Blaze; final package name (replacing `com.example.foodhunter`); exact submission date and time; report format; whether automatic FCM and background geofencing are required; English-only UI for submission. Save the answers in `docs/decisions.md`.
- **Test:** `docs/decisions.md` exists, every item above has an answer or is marked "pending — owner — due time", and all four members have acknowledged it in the team chat.

### Step 0.2 — Decide the billing path
- **Owner:** Billing owner
- **Depends on:** 0.1
- **Do:** Either (a) enable billing on Google Cloud and upgrade Firebase to Blaze, set a budget alert, and set API quotas, or (b) if billing is refused, record a "reduced prototype" decision: no live Places, no Cloud Storage, no Cloud Functions. Tell the lecturer in case (b) and get approval.
- **Test:** For (a): the Cloud console shows billing linked, a budget alert at an agreed amount, and quotas on Places API. For (b): the lecturer's approval message is saved in `docs/decisions.md`. Every later step marked **[Billing]** is either unblocked or marked Blocked in the log.

---

## Phase 1 — Project foundation (Day 1, M1)

### Step 1.1 — Create the repository
- **Owner:** M1
- **Do:** Create one GitHub repository. Add a `.gitignore` for Android Studio that also excludes `local.properties`, keystores, `google-services.json` for any non-dev project, and any `secrets` file. Create branches `main`, `feature/auth`, `feature/discovery`, `feature/community`, `feature/gamification`. Protect `main` so changes arrive only through pull requests.
- **Test:** All four members can clone. A direct push to `main` is rejected. A test commit with a file named `secrets.properties` is ignored by git status.

### Step 1.2 — Create the Android project
- **Owner:** M1
- **Depends on:** 1.1, 0.1 (package name)
- **Do:** In Android Studio create an "Empty Views Activity" project, language Java, minimum SDK API 24, Groovy build scripts, with the agreed package name. Set compile and target SDK to the current stable level that the chosen dependencies support. Enable ViewBinding. Record the Android Gradle Plugin, Gradle and JDK versions in `README.md`.
- **Test:** A clean build (Build → Clean, then Assemble Debug) succeeds on two different members' machines. The app runs on one physical phone and on an API 24 emulator and shows the default empty screen.

### Step 1.3 — Pin dependencies
- **Owner:** M1
- **Depends on:** 1.2
- **Do:** Add, with fixed versions: AndroidX AppCompat, Material Components (Material 3), ConstraintLayout, RecyclerView, Navigation Fragment and UI, Lifecycle ViewModel and LiveData, WorkManager, Firebase BoM with Auth, Firestore, Storage, Messaging and Functions, Play Services Location, Maps SDK, Places SDK, Credential Manager with the Google ID library, and ZXing Android Embedded. Check each library's minimum SDK is 24 or lower.
- **Test:** Gradle sync succeeds with no version conflicts. The app still installs and launches on the API 24 emulator and on the physical phone. No dependency warning says minSdk exceeds 24.

### Step 1.4 — Create the Firebase dev project
- **Owner:** M1
- **Depends on:** 0.2, 1.2
- **Do:** Create a Firebase project named for development (for example "food-hunter-dev"). Register the Android app with the exact package name. Add every member's debug SHA-1 and SHA-256 fingerprints. Download the config file into the app module. Enable Firestore in a region near Malaysia (for example asia-southeast1). Enable Email/Password and Google sign-in providers.
- **Test:** The app builds with the Firebase plugin applied. A temporary log line on launch prints that Firebase initialised. Each member's fingerprints appear in the Firebase console.

### Step 1.5 — Enable Google Maps and Places **[Billing]**
- **Owner:** M2
- **Depends on:** 0.2, 1.4
- **Do:** In Google Cloud, enable Maps SDK for Android and Places API (New). Create one Android API key restricted to the package name, the registered SHA-1 fingerprints, and only those two APIs. Store the key in `local.properties` and inject it into the manifest at build time.
- **Test:** The key does not appear in any committed file (search the repository). In the Cloud console, the key shows the package and API restrictions.

### Step 1.6 — Set up the theme and design tokens
- **Owner:** M1
- **Depends on:** 1.3
- **Do:** In `colors.xml` add Mango #F59E42, Pandan #548B57, Cream #FFF5E4, Golden #F4CF62, Cocoa #493629, Dark green #285D3B, White #FFFFFF, Error #B3261E. In `dimens.xml` add spacing 4, 8, 12, 16, 24 dp, corner radius 12 and 20 dp, minimum touch size 48 dp, text sizes 24/28 sp headings, 16 sp body, 14 sp labels. Create a Material 3 light theme: primary = Dark green with white text, background = Cream, surface = White, on-surface text = Cocoa, error = Error. Use Mango and Golden only as accents with Cocoa text on top.
- **Test:** A temporary screen with a filled button, an outlined button, a card, a text field and a chip shows the right colours. Check contrast of Dark green/White and Cocoa/Cream with a contrast checker: both must be at least 4.5:1. Write down the ratios.

### Step 1.7 — Create MainActivity, navigation graph and bottom navigation
- **Owner:** M1
- **Depends on:** 1.6
- **Do:** Create one MainActivity holding a NavHostFragment and a BottomNavigationView. Create `nav_graph.xml` with empty placeholder fragments for every destination in blueprint section 4 (Splash, Login, Sign up, Reset password, Map, Search, Spot detail, QR scanner, Shake result, Add/Edit spot, Location picker, Review, Favourites, Profile, Pet, Leaderboard, Notifications). Create `bottom_navigation.xml` with five items: Map, Search, Add, Favourites, Me. Each item has an icon and a content description. Hide the bottom bar on Splash, Login, Sign up, Reset password, QR scanner and Location picker.
- **Test:** On a phone, tap each of the five tabs; the right placeholder title shows each time. Back from a tab returns to Map. Navigate to each hidden-bar screen from a temporary debug button; the bottom bar is hidden there and returns when you go back.

### Step 1.8 — Add the system splash screen
- **Owner:** M1
- **Depends on:** 1.7
- **Do:** Use the AndroidX SplashScreen library with an original logo (pin shape with a rice-ball silhouette). Keep only one launcher activity. After the splash, route to Login if there is no session and no guest flag, otherwise to Map.
- **Test:** Cold start on API 24 emulator and on the physical phone: logo shows, then Login screen. Rotate the device during the splash: no crash.

### Step 1.9 — Day 1 integration build
- **Owner:** M1
- **Depends on:** 1.1–1.8
- **Do:** Merge the foundation into `main`. Each member pulls `main` into their feature branch.
- **Test:** Every member builds `main` from a fresh clone and installs it on their own phone. Record the four device models and Android versions.

---

## Phase 2 — Shared contracts (Day 1 afternoon, all members review)

### Step 2.1 — Write the contracts document
- **Owner:** M1 drafts, all approve
- **Depends on:** 0.1
- **Do:** Create `docs/contracts.md` containing: the shared constants table above; the Firestore schema from blueprint section 7.3 (copy field names exactly); the canonical spot key rules; the QR payload format; the list of backend callable function names and their inputs and outputs (see Phase 14); the method names each repository exposes. Members 3 and 4 must both approve the canonical key and QR rules.
- **Test:** All four members approve the pull request. Any later change to this file needs a new pull request with all four approvals.

### Step 2.2 — Create model classes
- **Owner:** M1
- **Depends on:** 2.1
- **Do:** Create plain Java model classes in `model/`: Spot, SpotMeta, Review, HunterProfile, CheckIn, PetState, PointEvent. Each has a public no-argument constructor, getters and setters using the schema field names, and an enum for source (COMMUNITY, GOOGLE), Halal status (HALAL, NON_HALAL, UNKNOWN) and spot status (ACTIVE, DELETED). Prices are Integer (nullable) in sen. Add a UI-only class `SpotItem` that merges a spot from either source with its metadata and a computed distance in metres.
- **Test:** Write a unit test that builds each model, writes it to a Firestore emulator document, reads it back, and checks every field matches. Run it against the Firestore emulator (step 3.1).

### Step 2.3 — Create SpotKeys utility
- **Owner:** M3
- **Depends on:** 2.1
- **Do:** In `util/`, create a utility that builds a canonical key from a source and an ID, parses a key back into source and ID, and rejects keys that are empty, too long (agree a maximum, for example 200 characters), contain characters outside the agreed safe set, or have an unknown prefix. Google place IDs are encoded with a URL-safe, reversible encoding.
- **Test:** Unit tests: building then parsing returns the same source and ID for a community ID and for a real-looking Google place ID; an unknown prefix, empty ID, over-long ID and a key with a slash are each rejected.

### Step 2.4 — Create DistanceUtils
- **Owner:** M2
- **Depends on:** 2.1
- **Do:** Create a method that returns the straight-line distance in metres between two latitude/longitude pairs (Haversine) and a method that says whether a point is within a given radius.
- **Test:** Unit tests with fixed coordinate pairs: identical points give 0 m; two points about 100 m apart give a value within ±1 m of a reference value calculated with an online Haversine calculator; a point 2,999 m away is inside 3,000 m and one 3,001 m away is outside.

### Step 2.5 — Create QrPayloadCodec
- **Owner:** M4
- **Depends on:** 2.3
- **Do:** Create a method that turns a canonical spot key into a QR payload string in the agreed format, and a method that parses a scanned string back into a canonical key or returns "invalid". Parsing accepts only the exact prefix, version `v1`, and a source of `community` or `google`. The payload must never include names, coordinates, user data or payment data.
- **Test:** Unit tests: encode then decode returns the same key for both sources; the following all return invalid: an empty string, a website URL, a DuitNow-style or EMVCo payment string (any string starting with "000201"), `foodhunter:spot:v2:community:x`, `foodhunter:spot:v1:other:x`, a valid prefix with an empty ID, and a payload with extra trailing sections.

### Step 2.6 — Create PeriodKeys
- **Owner:** M4
- **Depends on:** 2.1
- **Do:** Create methods that, for a given UTC instant, return: the Malaysia local date string (yyyy-MM-dd); the ISO week key `week_YYYY-Www` with Monday-start weeks; the month key `month_YYYY-MM`; and the all-time key `all`. All calculations use the Asia/Kuala_Lumpur zone.
- **Test:** Unit tests: Sunday 15:59 UTC (Sunday 23:59 MYT) and Sunday 16:00 UTC (Monday 00:00 MYT) give different week keys; 31 December 16:00 UTC gives the next month key; a date in the ISO week that crosses a year end (for example 1 January 2027) gives the correct ISO week-year.

### Step 2.7 — Create RankRules and PriceRules
- **Owner:** M4 (rank), M2 (price)
- **Depends on:** 2.1
- **Do:** Create a method that maps total points to rank and pet stage, and a method that maps a price range in sen to a price band (or "unknown" if no price). A spot is in the "RM7 and below" band only if its known minimum price is 700 sen or less.
- **Test:** Unit tests for points 0, 99, 100, 499, 500, 10,000 and for price ranges: (300, 700) is ≤RM7; (701, 900) is RM7.01–RM15; (1600, null) is >RM15; (null, null) is unknown; a negative or inverted range is rejected as invalid.

### Step 2.8 — Create PetCalculator
- **Owner:** M4
- **Depends on:** 2.1
- **Do:** Create a pure method that takes stored baseline stats, the time they were stored, the last fed time and the current time, and returns current fullness, energy, happiness (decayed by whole elapsed hours and clamped 0–100) and mood (Happy, Hungry, Weak).
- **Test:** Unit tests: 0 h elapsed returns the baseline; 3 h 59 min uses 3 whole hours; 25 hours from 100/100/100 gives fullness 0 (clamped), energy 25, happiness 50; last fed 7 h 59 min ago is Happy, 8 h is Hungry, 24 h is Weak; stats never go below 0 or above 100.

### Step 2.9 — Create StreakCalculator
- **Owner:** M4
- **Depends on:** 2.6
- **Do:** Create a pure method that, given the previous active Malaysia date, the current streak and the date of a new qualifying check-in, returns the new streak. Also create a display method that returns 0 if the last active date is older than yesterday.
- **Test:** Unit tests: first check-in ever gives 1; second check-in the same day keeps the same value; check-in the next day adds 1; a gap of two days resets to 1; display shows 0 when last active was three days ago.

---

## Phase 3 — Firebase backend foundation (Day 1–2, M1 with M4)

### Step 3.1 — Set up the Firebase Emulator Suite
- **Owner:** M1
- **Depends on:** 1.4
- **Do:** Add `firebase.json`, `firestore.rules`, `firestore.indexes.json` and `storage.rules` at the repository root. Configure the Auth, Firestore, Storage and Functions emulators. Add a debug-only switch in the app that points Firebase to the emulators when running on the emulator. Write the setup steps in `README.md`.
- **Test:** Start the emulators. Run the app on the Android emulator with the switch on, create a test document from a debug button, and see it in the Emulator UI. Turn the switch off on a physical phone and confirm it writes to the real dev project instead.

### Step 3.2 — Write the starting Firestore rules (deny by default)
- **Owner:** M1
- **Depends on:** 3.1, 2.1
- **Do:** Start with "deny everything". Then allow only: public read of `spots` documents whose status is ACTIVE; public read of `spotMeta` and their published reviews; public read of `publicProfiles` and `leaderboards`; owner-only read and write of `users/{uid}` private fields that the client is allowed to change (displayName, avatarKey, preferences); owner-only access to `favourites`, `devices` and `notifications` subcollections. Deny client writes to totalPoints, weeklyPoints, monthlyPoints, currentStreak, pet reward fields, `checkins`, `checkinHistory`, `pointEvents`, `leaderboards` and `publicProfiles.totalPoints`.
- **Test:** Write rules unit tests (Firebase rules testing library, run against the emulator) for: guest can read an active spot; guest cannot read a deleted spot; guest cannot read another user's `users` document; user A cannot read user B's favourites; user A cannot set their own totalPoints; user A cannot write to `leaderboards`. All must pass.

### Step 3.3 — Write rules for spots and reviews
- **Owner:** M3
- **Depends on:** 3.2
- **Do:** Allow a signed-in user to create a `spots` document only if ownerId equals their UID, name is 1–80 characters, description is at most 500 characters, prices are null or whole numbers from 0 to 100,000 with min ≤ max, halalStatus is one of the three allowed values, location is a GeoPoint, status is ACTIVE and only allowed fields are present. Allow update and soft-delete (status to DELETED) only by the owner, and never allow ownerId to change. For reviews at `spotMeta/{spotKey}/reviews/{uid}`, allow create and update only when the document ID equals the author's UID, rating is a whole number 1–5, comment is at most 500 characters, and checkinBadge is not set by the client.
- **Test:** Rules unit tests: owner creates a valid spot (allowed); create with someone else's ownerId (denied); negative price (denied); min > max (denied); extra unknown field (denied); non-owner edit (denied); owner changes ownerId (denied); review with rating 6 (denied); review with checkinBadge true written by client (denied); review at another user's UID path (denied).

### Step 3.4 — Write Storage rules **[Billing]**
- **Owner:** M3
- **Depends on:** 3.1
- **Do:** Allow upload only to `spots/{ownerUid}/{spotId}/...` and `reviews/{uid}/{spotKey}/...` where the path UID equals the signed-in UID, content type is JPEG or PNG or WebP, and size is under 2 MB. Allow public read only for these two folders. Deny everything else.
- **Test:** Storage rules tests: own path with a 500 KB JPEG (allowed); another user's path (denied); 3 MB file (denied); a text file renamed to .jpg with type text/plain (denied); guest upload (denied).

### Step 3.5 — Set up Cloud Functions project **[Billing]**
- **Owner:** M4
- **Depends on:** 0.2, 3.1
- **Do:** Create a `functions/` folder using a supported server language (JavaScript or TypeScript, Node runtime). Set the region to match Firestore. Add a placeholder callable function that returns the caller's UID or rejects unauthenticated callers.
- **Test:** In the emulator, calling the placeholder from the app while signed out returns an "unauthenticated" error; signed in, it returns the right UID. Deploy to the dev project and repeat from a physical phone.

---

## Phase 4 — Authentication and guest mode (Day 2, M1)

### Step 4.1 — Build the Login screen layout
- **Owner:** M1
- **Depends on:** 1.7
- **Do:** In `fragment_login.xml`: logo, email field and password field (TextInputLayout with error text), Sign in button, "Sign in with Google" button, "Forgot password?" text button, "Create account" text button, "Continue as Guest" button. All tap targets at least 48 dp. Wrap the content in a scroll view so it works with large font sizes.
- **Test:** Set the phone's font size to the largest setting: everything is reachable by scrolling and nothing overlaps. TalkBack reads each button's label.

### Step 4.2 — Create AuthRepository
- **Owner:** M1
- **Depends on:** 1.4
- **Do:** Create `data/AuthRepository` with methods to: sign in with email and password; register with name, email and password; send a password reset email; sign in with a Google ID token; sign out; get the current user; and set or clear a guest flag stored locally. All methods report success or a readable error message through a callback or LiveData.
- **Test:** Instrumented test against the Auth emulator: register a new user, sign out, sign in again, wrong password returns an error, reset email call succeeds for an existing account.

### Step 4.3 — Email sign-in
- **Owner:** M1
- **Depends on:** 4.1, 4.2
- **Do:** Validate that email looks like an email and password is not empty before calling the repository. Show a progress indicator and disable the button while waiting. On success, go to Map and clear Login from the back stack. On failure, show the error under the relevant field or in a Snackbar.
- **Test:** On a phone: empty email shows an inline error with no network call; wrong password shows a clear error; correct details open Map; pressing Back from Map does not return to Login. Double-tapping Sign in quickly sends only one request (check the Auth emulator log or the console).

### Step 4.4 — Sign-up screen and first-time profile creation
- **Owner:** M1
- **Depends on:** 4.2, 3.5
- **Do:** Build `fragment_sign_up.xml` with name, email, password and confirm password. Validate: name 2–40 characters, valid email, password at least 8 characters, passwords match. After the account is created, create the user's `users/{uid}` and `publicProfiles/{uid}` documents **once**, with totalPoints 0, streak 0, and pet stats all 100 with server timestamps. Do this in a backend function triggered on user creation (or an idempotent callable "initProfile" if triggers are not available), so it is created only if it does not already exist.
- **Test:** Create a new account on a phone: both documents exist in Firestore with the correct starting values. Call the initialisation a second time (sign out, sign in): values are not reset and no duplicate pet is created. Mismatched passwords show an error with no account created.

### Step 4.5 — Reset password
- **Owner:** M1
- **Depends on:** 4.2
- **Do:** Build `fragment_reset_password.xml` with an email field, a Send button and a status message. Always show the same neutral message ("If an account exists, a reset link has been sent") so the screen does not reveal which emails are registered.
- **Test:** Send a reset to a real test inbox: the email arrives and the link lets you set a new password; signing in with the new password works. Sending to an unregistered email shows the same neutral message.

### Step 4.6 — Google sign-in
- **Owner:** M1
- **Depends on:** 4.2, 1.4
- **Do:** Use Credential Manager to get a Google ID token, exchange it with Firebase Auth, then run the same profile initialisation as step 4.4. Handle user cancel, no Google account on the device, and network errors with clear messages.
- **Test:** On each member's debug build and on the demo phone, sign in with Google: the app opens Map and a profile exists. Cancelling the account picker returns to Login with no error dialog. Signing in with Google a second time does not reset points or pet. Record which builds and fingerprints were tested (blueprint 6.1).

### Step 4.7 — Guest mode
- **Owner:** M1
- **Depends on:** 4.2, 1.7
- **Do:** "Continue as Guest" sets the guest flag and opens Map without creating an account. Guests can use Map, Search, Spot detail, filters and Directions. The Add, Favourites and Me tabs, and the Check In, Write review, Favourite and Edit actions, show a sign-in dialog instead. Save the intended action, and after a successful sign-in return the user to it.
- **Test:** As a guest: browse the map and open a spot detail (allowed). Tap Favourite: a sign-in dialog appears. Sign in from the dialog: you return to the same spot detail and the favourite action continues. Tap the Add tab as a guest: the dialog appears and no form opens. (Test matrix T01.)

### Step 4.8 — Logout
- **Owner:** M1
- **Depends on:** 4.2
- **Do:** Put Logout on the Profile screen with a confirmation dialog. On logout: sign out of Firebase, clear the Credential Manager state, delete this device's FCM token document (once step 19.5 exists), cancel local reminders, clear cached private data in view models, and go to Login with an empty back stack.
- **Test:** Sign in, open Favourites, log out, press Back: you cannot return to any signed-in screen. Sign in as a different user: the first user's favourites and points are not visible anywhere. (Test matrix T02.)

---

## Phase 5 — Location and map (Day 2, M2)

### Step 5.1 — Location permission helper
- **Owner:** M2
- **Depends on:** 1.7
- **Do:** Create `util/PermissionHelper` using the Activity Result API. When the Map first needs location, show a short explanation, then request fine and coarse location together. Handle the three outcomes: precise granted, only approximate granted, denied (including "don't ask again").
- **Test:** On an Android 12+ phone, test each choice in the system dialog: precise, approximate, deny. Each leads to the right app state (5.3). After "deny" twice, the app shows a button that opens the app's system settings.

### Step 5.2 — LocationProvider
- **Owner:** M2
- **Depends on:** 5.1
- **Do:** Create `service/LocationProvider` using the Fused Location Provider. Provide two operations: "get a fresh fix" (high accuracy, with a timeout, returns latitude, longitude, accuracy in metres and fix time) and "observe location while visible" (balanced power, started in onResume, stopped in onPause). Reject a fix older than the freshness limit.
- **Test:** On a physical phone outdoors, log 5 fresh fixes and their reported accuracy. Put the app in the background: the log shows updates stop. Turn off device location: the provider returns a clear "location off" error instead of hanging.

### Step 5.3 — Map screen with current location
- **Owner:** M2
- **Depends on:** 5.2, 1.5
- **Do:** Build `fragment_map.xml` following the wireframe: title with notification bell, search bar (tapping it opens Search), filter chips (Within 3 km, ≤ RM7, Halal), the map, a recenter button, a QR scanner button, and a "Shake to discover" hint card with a Si Nasi icon. Show the user's position and a 3,000 m circle. If location is denied, show a banner saying so and use a clearly labelled predefined test area (the campus) with an option to drop a manual pin.
- **Test:** On a phone with location on: the map centres on you within a few seconds and the circle is drawn. Press recenter after panning away: the map returns to you. With location denied: the banner appears, the map shows the labelled test area, and no crash occurs.

### Step 5.4 — Directions intent
- **Owner:** M2
- **Depends on:** 2.1
- **Do:** Create a helper that opens directions to a spot using its coordinates (and the place ID for Google spots) in an installed maps app. If no app can handle it, open a web directions URL in the browser. The Food Hunter detail screen stays in the back stack.
- **Test:** On a phone with Google Maps: tapping Directions opens turn-by-turn directions to the right place. Disable Google Maps (or test on an emulator without it): the browser opens a directions page. Pressing Back returns to the spot detail.

---

## Phase 6 — Google Places integration (Day 2, M2) **[Billing]**

### Step 6.1 — PlacesRepository nearby search
- **Owner:** M2
- **Depends on:** 1.5, 2.2
- **Do:** Create `data/PlacesRepository` using Places SDK Nearby Search (New) with a 3,000 m circle around the user, restaurant and food-related types, and only these fields: place ID, name, location, and (if needed) rating and address. Map each result to a SpotItem with source GOOGLE, price unknown and Halal unknown. Keep Google attribution visible where results are shown.
- **Test:** On a phone at campus, log the results: at least some known nearby eateries appear, each with a place ID and location. In the Cloud console, confirm one request is billed per refresh, and the request includes only the listed fields.

### Step 6.2 — Limit how often Places is called
- **Owner:** M2
- **Depends on:** 6.1
- **Do:** Call Nearby Search only when: the Map opens for the first time in a session, the user pulls to refresh, or the user has moved more than 500 m since the last search. Cache the last results in memory for the session.
- **Test:** Open and close the Map tab 5 times without moving: the log shows one Places request. Pull to refresh: one more request. Count requests in the Cloud console metrics for a 10-minute session and record the number.

### Step 6.3 — Place details for a Google spot
- **Owner:** M2
- **Depends on:** 6.1
- **Do:** Add a method that fetches fresh details (name, location, address, opening status if used, photo reference if used) for a given place ID. Used by Spot detail, QR scan and Favourites. Do not save these Google fields in Firestore.
- **Test:** Fetch details for three place IDs from step 6.1: each returns the same name and location. Search Firestore: no Google name or address has been stored.

---

## Phase 7 — Spot repository and map markers (Day 2–3, M3 with M2)

### Step 7.1 — Community spots query
- **Owner:** M3
- **Depends on:** 2.2, 3.3
- **Do:** In `data/SpotRepository`, add a method that loads ACTIVE community spots inside a latitude/longitude bounding box around the user (about 3 km each way), then computes exact distance with DistanceUtils and keeps only those within 3,000 m.
- **Test:** In the emulator, add 4 spots: 500 m away, 2,900 m away, 3,100 m away, and a DELETED one 200 m away. The method returns only the first two, sorted by distance.

### Step 7.2 — Merge and deduplicate both sources
- **Owner:** M3
- **Depends on:** 7.1, 6.1
- **Do:** Combine community results and Google results into one list of SpotItem. If a community spot has a linkedGooglePlaceId that matches a Google result, show one merged item (community price and Halal data, Google listing details). Attach `spotMeta` (app ratings, app prices) to each item by canonical key.
- **Test:** Unit test with fake data: one community spot linked to Google place X, Google results containing X and Y, and one unlinked community spot. Output has exactly 3 items, and the merged item uses community price data.

### Step 7.3 — Map markers
- **Owner:** M2
- **Depends on:** 7.2, 5.3
- **Do:** Draw one marker per SpotItem. Community and Google spots use different marker colours or icons, plus a source label in the marker's info window and content description. Show the stall name as the marker title. At low zoom, cluster markers or show names only on tap. Tapping a marker's info window opens Spot detail.
- **Test:** On a phone at campus, the map shows both marker types and a legend explains them. Zoom out: labels don't overlap into an unreadable mess. Tap a marker then its info window: the correct Spot detail opens.

### Step 7.4 — Loading, empty and error states
- **Owner:** M2
- **Depends on:** 7.3
- **Do:** Show a progress indicator while loading. If no spots are found, show "No food spots found within 3 km" with an "Add a hidden gem" button (asks guests to sign in). If the network fails, show an error with a Retry button. Never show stale data as if it were fresh without saying so.
- **Test:** Turn on airplane mode and open Map: the error state appears with Retry; turn the network back on and tap Retry: results load. Use the emulator with an empty database and no Places: the empty state appears.

---

## Phase 8 — Search and filters (Day 3, M2)

### Step 8.1 — Search screen layout
- **Owner:** M2
- **Depends on:** 1.7
- **Do:** Build `fragment_search.xml` with a search field, chip groups for price band (≤RM7, RM7.01–RM15, >RM15, Any), Halal (Halal, Non-Halal, All), distance (500 m, 1 km, 3 km), a sort selector (nearest, cheapest, best rated), and a RecyclerView. Create `item_spot.xml`: photo thumbnail, name, price range or "Price unknown", distance, Halal label with source ("User-reported"), source label, and app rating.
- **Test:** Screenshot at normal and largest font: layout readable and scrolls. TalkBack reads each result as one sentence including name, price, distance and Halal status.

### Step 8.2 — Text search
- **Owner:** M2
- **Depends on:** 8.1, 7.2
- **Do:** Filter the already-loaded nearby SpotItems by name and description (case-insensitive, ignore extra spaces) as the user types, with a short delay (about 300 ms) after typing stops.
- **Test:** With known test data, typing "nasi" returns only spots whose name or description contains "nasi" in any letter case. Clearing the field shows all nearby results.

### Step 8.3 — Price, Halal and distance filters
- **Owner:** M2
- **Depends on:** 8.2, 2.7
- **Do:** Apply filters with AND logic. Spots with unknown price are excluded from any explicit price band and included under "Any". Spots with unknown Halal status are excluded from both "Halal" and "Non-Halal" and included under "All". Never treat unknown as Non-Halal.
- **Test:** Test data: A (300–600 sen, Halal), B (800–1200, Non-Halal), C (unknown price, unknown Halal), D (2000, Halal). ≤RM7 + Halal → A only. RM7.01–RM15 → B only. Halal → A and D. Non-Halal → B only. Any + All → all four. (Test matrix T05.)

### Step 8.4 — Sorting
- **Owner:** M2
- **Depends on:** 8.3
- **Do:** Sort by nearest (distance), cheapest (known minimum price, unknown last), or best rated (app rating average, unrated last). Ties break by name.
- **Test:** With the step 8.3 data, each sort gives the expected order, with C last for cheapest and best rated.

### Step 8.5 — Make map chips use the same filters
- **Owner:** M2
- **Depends on:** 8.3, 7.3
- **Do:** Keep filter state in a shared MapViewModel so that Map chips and Search filters are the same selection.
- **Test:** Select "≤ RM7" on Map, open Search: the same chip is selected and the list is filtered. Change it in Search, return to Map: markers update.

---

## Phase 9 — Spot detail (Day 3, M3)

### Step 9.1 — Spot detail layout
- **Owner:** M3
- **Depends on:** 1.7
- **Do:** Build `fragment_spot_detail.xml` following the wireframe: back and share buttons, food photo (placeholder if none), name with favourite heart, price range and distance, Halal status with source label, Directions button, "Check In +10" button, "Share via QR" button, reviews list, "Write review" button, and owner-only Edit and Delete buttons. Show a Google attribution line for Google-sourced data.
- **Test:** Open a community spot and a Google spot on a phone: all fields show; the Google spot shows attribution and no Edit/Delete. Large font: content scrolls and nothing is cut off.

### Step 9.2 — SpotDetailViewModel loading by canonical key
- **Owner:** M3
- **Depends on:** 9.1, 2.3, 6.3
- **Do:** The detail screen receives only a canonical spot key. The view model resolves it: community keys load `spots/{id}`; Google keys fetch Place Details. Both load `spotMeta/{spotKey}` and its reviews. A DELETED or missing spot shows an "This spot is no longer available" state.
- **Test:** Open detail with a community key, a Google key, a deleted community key and a random invalid key. The first two load; the third and fourth show the unavailable state without crashing.

### Step 9.3 — Owner controls
- **Owner:** M3
- **Depends on:** 9.2
- **Do:** Show Edit and Delete only when the signed-in UID equals the community spot's ownerId. Never show them for Google spots or guests.
- **Test:** Owner sees both buttons; a different signed-in user sees neither; a guest sees neither. (Rules enforcement is tested separately in 10.6.)

---

## Phase 10 — Add, edit and delete spots with camera (Day 3, M3)

### Step 10.1 — Add spot form layout
- **Owner:** M3
- **Depends on:** 1.7
- **Do:** Build `fragment_add_spot.xml`: name (required), description, price minimum and maximum in RM with a "Price unknown" checkbox, Halal selector (Halal, Non-Halal, Don't know) with a note that it is user-reported, a photo area with Take photo and Retake, a location section showing "Use my current location" and "Pick on map", and a Publish button.
- **Test:** Screenshot on a phone at normal and largest font: all controls reachable. Selecting "Price unknown" disables the price fields.

### Step 10.2 — Form validation
- **Owner:** M3
- **Depends on:** 10.1
- **Do:** Before publishing, check: name is 1–80 characters after trimming; description at most 500; prices are non-negative numbers with at most 2 decimal places, converted to whole sen; min ≤ max; a location is set. Show errors inline on the right field. Disable Publish while a submission is running.
- **Test:** Try each invalid case (empty name, −1 price, min 10 and max 5, 3 decimal places, no location): each shows the correct inline error and nothing is written. A valid form enables Publish. Tapping Publish twice quickly creates only one document.

### Step 10.3 — Camera capture
- **Owner:** M3
- **Depends on:** 10.1
- **Do:** Use the Activity Result "take picture" contract with a FileProvider URI in app-specific storage. Request camera permission only when Take photo is tapped, if needed. Show a preview with Retake. Compress the image to a maximum of about 1280 px on the long side and under 500 KB JPEG, and fix the rotation using EXIF data.
- **Test:** On a physical phone: take a photo, see the preview the right way up, retake and see the new photo. Check the compressed file size is under 500 KB. Deny camera permission: a message explains and the rest of the form still works.

### Step 10.4 — Location for a new spot
- **Owner:** M3 with M2
- **Depends on:** 5.2, 10.1
- **Do:** "Use my current location" takes a fresh fix and shows its accuracy. "Pick on map" opens `LocationPickerFragment` with a draggable centre pin and a Confirm button. Show the chosen coordinates as a small map preview on the form.
- **Test:** On a phone, use current location: the preview pin is at your position. Pick a spot 200 m away on the map: the form shows that position. Rotate the phone during picking: the chosen position is kept.

### Step 10.5 — Publish a new spot **[Billing for photo]**
- **Owner:** M3
- **Depends on:** 10.2–10.4, 3.3, 3.4
- **Do:** In order: create the Firestore document ID; upload the photo to `spots/{uid}/{spotId}/photo.jpg`; then write the `spots` document with the photo path; then call the backend reward function for a new spot (Phase 14, step 14.4). If the photo upload fails, write nothing and let the user retry. If the document write fails after upload, delete the uploaded photo.
- **Test:** On phone A, publish a spot with a photo: the document appears in Firestore, the photo in Storage, and the pin on the map within the next refresh. On phone B (different user), the spot and its photo are visible. Turn off the network mid-upload: an error appears, no document is created, and retry works. (Test matrix T03.)

### Step 10.6 — Edit own spot
- **Owner:** M3
- **Depends on:** 10.5, 9.3
- **Do:** Edit opens the same form filled with current values. Save updates the document (and replaces the photo if a new one was taken, deleting the old file). Editing never awards points.
- **Test:** Owner edits name and price: detail, map and search show new values. In the rules test suite, a non-owner update request is denied. Points total is unchanged after the edit. (Test matrix T04.)

### Step 10.7 — Delete own spot
- **Owner:** M3
- **Depends on:** 10.6
- **Do:** Delete shows a confirmation dialog naming the spot. On confirm, set status to DELETED (soft delete) and remove the photo from Storage. Remove it from map, search and favourites lists. Keep point and check-in history. Old QR codes for this spot now open the "no longer available" state.
- **Test:** Delete a test spot: it disappears from map and search on both phones; opening it from Favourites or its old QR shows "no longer available"; the user's points are unchanged; the photo is gone from Storage.

### Step 10.8 — Duplicate and rate guard
- **Owner:** M3 with M4
- **Depends on:** 10.5, 14.4
- **Do:** Before publishing, warn if an ACTIVE spot with a very similar name exists within 50 m, and let the user cancel. On the backend, award the +20 for a new spot only if the user has had fewer than 5 rewarded new spots in the last 24 hours and no active spot of theirs is within 50 m with the same normalised name.
- **Test:** Create "Warung Test" then try "warung  test" 20 m away: the warning appears; if published anyway, no +20 is awarded. Create 6 valid distinct spots in one day: the 6th gets no points and the user sees why.

---

## Phase 11 — Reviews (Day 3, M3)

### Step 11.1 — Review screen
- **Owner:** M3
- **Depends on:** 9.1
- **Do:** Build `fragment_review.xml`: 1–5 star rating, comment field (max 500 characters with a counter), optional Take photo, Submit, and Delete (only when editing your own review).
- **Test:** Screenshot: all controls labelled; Submit is disabled until a rating is chosen.

### Step 11.2 — Create and edit a review
- **Owner:** M3
- **Depends on:** 11.1, 3.3
- **Do:** Save to `spotMeta/{spotKey}/reviews/{uid}` so each user has at most one review per spot. If one exists, open it for editing. Upload an optional photo to `reviews/{uid}/{spotKey}/`. After saving, call the backend review function (step 14.5) to update the rating aggregate, set the badge and award points if eligible.
- **Test:** Write a review on phone B: it appears on phone A's detail screen. Open Write review again: it opens your existing review, not a blank one. Edit it: still only one review from you.

### Step 11.3 — Review list and badge display
- **Owner:** M3
- **Depends on:** 11.2
- **Do:** Show reviews newest first with author display name, stars, comment, photo thumbnail, date, and a "Checked in nearby" badge when checkinBadge is true. Show the Food Hunter average and count separately from any Google rating, with clear labels.
- **Test:** A review written after a qualifying check-in shows the badge; one without a check-in does not. The average matches a manual calculation for 3 test reviews. (Test matrix T12, badge part.)

### Step 11.4 — Delete own review
- **Owner:** M3
- **Depends on:** 11.2
- **Do:** Delete with confirmation. The backend updates the rating aggregate. Deleting does not remove points already earned and re-creating does not earn them again.
- **Test:** Delete then re-create a review: the average updates correctly and the points total does not change on re-create.

---

## Phase 12 — Favourites (Day 3, M3)

### Step 12.1 — Save and remove favourites
- **Owner:** M3
- **Depends on:** 9.1, 3.2
- **Do:** The heart on Spot detail saves or removes `users/{uid}/favourites/{spotKey}` with source, googlePlaceId if any, and savedAt. The heart shows the current state. No points.
- **Test:** Tap the heart: the document appears; tap again: it is removed. Points total stays the same.

### Step 12.2 — Favourites tab
- **Owner:** M3
- **Depends on:** 12.1, 9.2
- **Do:** Build `fragment_favourites.xml` listing saved spots using `item_spot.xml`, re-resolving each key (Google details fetched as needed). Swipe or button to remove. Deleted spots show as "No longer available" with a Remove action. Empty state: "No saved spots yet".
- **Test:** Save 3 spots including a Google one, open the tab: all 3 show correct names. Delete one of the community spots from the owner's account: it shows as unavailable. Sign in as another user: the list is empty. (Test matrix T13.)

---

## Phase 13 — QR share and scan (Day 4, M4)

### Step 13.1 — Generate a QR code
- **Owner:** M4
- **Depends on:** 2.5, 9.1
- **Do:** "Share via QR" opens `QrShareDialog` showing the spot name, a large QR bitmap (ZXing encoder) of the payload, and a "Share image" button that sends the QR image through the Android share sheet. Works for guests and signed-in users. No points.
- **Test:** Open the dialog for a community spot and a Google spot. Scan each QR with a generic QR app: the text equals the expected payload and contains no name, coordinates or user data. Points stay the same.

### Step 13.2 — Scanner screen
- **Owner:** M4
- **Depends on:** 1.7
- **Do:** Build `fragment_qr_scanner.xml` with ZXing camera preview, a visible scan frame, a hint ("Scan a Food Hunter QR"), a close button and a torch toggle. Ask for camera permission when the screen opens; if denied, show an explanation and a settings button. Stop the camera in onPause.
- **Test:** Open the scanner from the Map QR button: the preview shows. Deny permission: explanation appears, no crash. Leave the screen: the camera light (if any) turns off.

### Step 13.3 — Validate and open scanned spots
- **Owner:** M4
- **Depends on:** 13.2, 2.5, 9.2
- **Do:** On a scan, parse with QrPayloadCodec. Invalid → show "This isn't a Food Hunter spot code" and keep scanning. Valid → open Spot detail with the key (which handles deleted or missing spots). Process only one result per scan to avoid opening the same page several times. Never award points or check in from a scan.
- **Test:** Using two physical phones: phone A shows a spot's QR, phone B scans it and opens the same spot. Scan a payment QR, a website QR and a `v2` payload: each shows the rejection message. Scan the QR of a deleted spot: the unavailable state shows. Points stay the same on both phones. (Test matrix T06, T07.)

---

## Phase 14 — Trusted reward backend (Day 4, M4) **[Billing]**

> If Functions cannot be deployed (decision 0.2b), follow step 14.8 instead and document the reduced security.

### Step 14.1 — Shared reward transaction helper
- **Owner:** M4
- **Depends on:** 3.5, 2.6, 2.7, 2.8, 2.9
- **Do:** In `functions/`, write one internal routine used by all reward functions. Inside a single Firestore transaction it: checks an idempotency key (a `pointEvents/{eventId}` document must not already exist); adds points to `users/{uid}` totalPoints and to the current week and month counters (resetting them if weekKey or monthKey has changed); updates `publicProfiles/{uid}` totalPoints and rank; updates `leaderboards/all/entries/{uid}`, `leaderboards/week_…/entries/{uid}` and `leaderboards/month_…/entries/{uid}`; applies pet stat changes (decay first, then reward, then clamp); writes the `pointEvents` record with server time. Port the PeriodKeys, rank and pet rules from Phase 2 exactly.
- **Test:** Functions emulator tests: one call adds the right points to all four places; calling twice with the same idempotency key adds points only once; a call on Monday 00:00 MYT after Sunday activity starts new weekly counts.

### Step 14.2 — Check-in function
- **Owner:** M4
- **Depends on:** 14.1
- **Do:** Callable `checkIn` takes spotKey, latitude, longitude, accuracy, fix time and a client request ID. It rejects: unauthenticated callers; invalid keys; deleted spots; accuracy over 50 m; fixes older than the freshness limit. It gets the spot's coordinates from trusted data (Firestore for community; a fresh Place Details call on the server for Google). It rejects if distance is over 100 m. In the transaction it checks `checkins/{uid}/spots/{spotKey}` and rejects if the last check-in was less than 24 hours ago, returning the time remaining. Otherwise it records the check-in, writes `checkinHistory`, awards +10, applies pet +50 fullness, +10 energy, +10 happiness, sets lastFedAt, and updates the streak. It returns new total, points awarded, streak and pet mood.
- **Test:** Functions emulator tests: inside 100 m with 20 m accuracy → +10; 150 m → rejected "too far"; accuracy 80 m → rejected; second call 1 hour later → rejected with ~23 h remaining; call at 24 h 1 min → accepted; two calls at the same moment with different request IDs → only one succeeds; a different spot within the cooldown of the first → accepted. (Test matrix T08–T11, backend part.)

### Step 14.3 — Cooldown query function
- **Owner:** M4
- **Depends on:** 14.2
- **Do:** Either expose the user's own `checkins/{uid}/spots/{spotKey}` as owner-readable in rules, or add a callable that returns time until the next eligible check-in for a spot.
- **Test:** After a check-in, the client reads a remaining time within one minute of 24 hours.

### Step 14.4 — New spot reward function
- **Owner:** M4 with M3
- **Depends on:** 14.1, 10.5
- **Do:** Callable `rewardNewSpot` takes the community spot ID. It checks the caller is the owner, the spot is ACTIVE and valid, it was not already rewarded (idempotency key `spot_{spotId}`), and the duplicate and daily limits from step 10.8. Then +20 points and +25 fullness with lastFedAt.
- **Test:** Emulator tests: owner first call → +20; repeat → no change; non-owner call → rejected; duplicate nearby spot → no points with a clear reason.

### Step 14.5 — Review function
- **Owner:** M4 with M3
- **Depends on:** 14.1, 11.2
- **Do:** Callable (or Firestore trigger) runs after a review write. It recalculates `spotMeta` ratingSum and ratingCount. It sets checkinBadge true if the reviewer has a successful check-in at this spot (any time), else false. It awards +5 and +15 happiness only for the first ever review by this user on this spot (idempotency key `review_{uid}_{spotKey}` that survives deletion).
- **Test:** Emulator: first review → +5 and badge reflects check-in history; edit → no points; delete and re-create → no points; rating aggregate correct after create, edit and delete. (Test matrix T12.)

### Step 14.6 — Daily snack and pet tap functions
- **Owner:** M4
- **Depends on:** 14.1
- **Do:** Callable `dailySnack`: once per Malaysia calendar day, +30 fullness and set lastFedAt; no points. Callable `petTap`: +5 happiness, once per 60 minutes; no points. Both return the new pet state and, if refused, when it is next available.
- **Test:** Emulator: two snacks the same MYT day → second refused; one at 23:59 MYT and one at 00:01 MYT → both allowed. Two taps 10 minutes apart → second refused. Points unchanged in all cases. (Test matrix T15, snack part.)

### Step 14.7 — Deploy and connect RewardRepository
- **Owner:** M4
- **Depends on:** 14.2–14.6
- **Do:** Deploy functions to the dev project. Create `data/RewardRepository` in the app with one method per callable, each returning a result object or a readable error.
- **Test:** From a physical phone, call each function once with valid input and once with invalid input: correct responses both times. Check Cloud Functions logs for errors.

### Step 14.8 — Fallback without Functions (only if 0.2b)
- **Owner:** M4
- **Depends on:** 0.2
- **Do:** Implement rewards as client-side Firestore transactions with the tightest rules possible (points may only increase by the exact allowed amounts, cooldown documents checked by rules). Add a "Limitations" section in README and report stating clearly that a modified client could fake rewards.
- **Test:** The rules test suite shows a client cannot add more than the allowed amount in one write. The limitation text exists in README.

---

## Phase 15 — GPS check-in on the client (Day 4, M4)

### Step 15.1 — Check In button states
- **Owner:** M4
- **Depends on:** 9.1, 14.3
- **Do:** On Spot detail, the Check In button shows: "Check In +10" when eligible; "Check in again in 5 h 12 min" when on cooldown (disabled); a sign-in prompt for guests; hidden for deleted spots.
- **Test:** As a guest, as a user on cooldown, and as an eligible user, each shows the right label.

### Step 15.2 — Check-in flow
- **Owner:** M4
- **Depends on:** 15.1, 5.2, 14.7
- **Do:** On tap: show progress; request a fresh fix; if location is off, denied or the fix is too old or too inaccurate, show the reason and a Retry button. Compute the distance on the device first and, if it's over 100 m, say how far away the user is and don't call the server. Otherwise call `checkIn` and wait for the server result before showing success.
- **Test:** On a phone 300 m from a spot: message "You're about 300 m away. Move within 100 m." with no server call. With location off: clear message and Retry. (Test matrix T09.)

### Step 15.3 — Success feedback
- **Owner:** M4
- **Depends on:** 15.2
- **Do:** On success, show a dialog with "+10 Hunter Points", the new total, "Si Nasi has been fed!" with the pet image, and the streak. Vibrate briefly (step 18.4 helper). Refresh the profile and button state.
- **Test:** At a real spot on a physical phone: check in, see the dialog with correct numbers, feel the vibration; Firestore shows the check-in event, new total, pet fullness raised and leaderboard entries updated. (Test matrix T08.)

### Step 15.4 — Repeat and parallel attempts
- **Owner:** M4
- **Depends on:** 15.3
- **Do:** Disable the button while a request is running. On a cooldown error from the server, show the remaining time.
- **Test:** Tap Check In twice quickly: only one +10. Try again right after: cooldown message. On two phones signed in as the same user, tap at the same moment: only one +10. (Test matrix T10.)

### Step 15.5 — Independent cooldowns
- **Owner:** M4
- **Depends on:** 15.4
- **Do:** No extra code expected; confirm the behaviour.
- **Test:** Create two test spots near each other but more than 100 m apart (or create them in the emulator). Check in at one, then the other: both succeed. (Test matrix T11.)

### Step 15.6 — Tune thresholds on real phones
- **Owner:** M4 with M2
- **Depends on:** 15.3
- **Do:** In the classroom and two outdoor places, record 10 fixes each (reported accuracy and distance from a known point). If indoor accuracy regularly exceeds 50 m, decide with the team whether to change the limits, update `docs/contracts.md` and backend constants together, and record the reason.
- **Test:** A table of 30 real readings exists in the test log with the final chosen limits and the reason.

---

## Phase 16 — Points, rank, streak and leaderboard (Day 4, M4)

### Step 16.1 — Profile screen
- **Owner:** M4 with M1
- **Depends on:** 1.7, 2.7, 2.9
- **Do:** Build `fragment_profile.xml`: display name and avatar, total points, rank name, streak (using the display rule), small Si Nasi preview with mood, buttons for Si Nasi, Leaderboard, Check-in history and Notifications, and Logout. Read values live from `users/{uid}`.
- **Test:** After a check-in on the same phone, the profile updates within a few seconds without restarting. Set totalPoints in the emulator to 99, 100 and 500: rank shows Hunter, Pro Hunter and Legend.

### Step 16.2 — Check-in history
- **Owner:** M4
- **Depends on:** 16.1, 14.2
- **Do:** A dialog or sub-screen listing the user's `checkinHistory` newest first: spot name, date and time in Malaysia time, distance, points.
- **Test:** After 2 check-ins, both appear with correct local times.

### Step 16.3 — Leaderboard screen
- **Owner:** M4
- **Depends on:** 14.1
- **Do:** Build `fragment_leaderboard.xml` with Week, Month and All-time tabs. Each tab reads the top 50 entries of the right period key, ordered by points descending then by UID. Show the top three as a podium (2, 1, 3 visually, with rank numbers so the order is clear) and the rest as a list. Highlight the user's own row. If the user is outside the top 50, show their points in a pinned row labelled "Your points" (exact rank is a stretch goal). Add the required Firestore indexes.
- **Test:** Seed 60 clearly labelled test entries in the emulator with two ties: order is correct, ties break consistently, the podium matches positions 1–3, and the user's row is highlighted or pinned. Switch tabs: Week shows only this week's points. (Test matrix T16.)

### Step 16.4 — Period boundaries on the real backend
- **Owner:** M4
- **Depends on:** 16.3
- **Do:** No new code; confirm behaviour with a controlled server time in the emulator.
- **Test:** Simulate a check-in at Sunday 23:50 MYT and another at Monday 00:10 MYT: they go into different week entries and the same month entry (unless the month changes too). Record results.

---

## Phase 17 — Si Nasi pet (Day 4–5, M4)

### Step 17.1 — Pet artwork
- **Owner:** M4
- **Depends on:** —
- **Do:** Create original vector drawables for three stages (Baby Nasi, Hunter Nasi, Legend Nasi) and three moods (Happy, Hungry, Weak) in a consistent style. No copied mascots. Add content descriptions such as "Si Nasi, Hunter stage, looking hungry".
- **Test:** All 9 combinations display correctly on a test screen; a teammate confirms they look like one character.

### Step 17.2 — Pet screen
- **Owner:** M4
- **Depends on:** 17.1, 2.8
- **Do:** Build `fragment_pet.xml` following the wireframe: title with streak, pet image for the current stage and mood, mood text, three labelled progress bars with percentages for Fullness, Energy and Happiness, "Daily snack" and "Pet Si Nasi" buttons, and the hint "Discover food to earn points". On open, calculate current stats from stored values with PetCalculator (no background timer).
- **Test:** Set stored stats in the emulator to 100/100/100 with statsUpdatedAt 10 hours ago and lastFedAt 10 hours ago: the screen shows 50/70/80 and mood Hungry. Set lastFedAt 30 hours ago: Weak. The pet never shows below 0.

### Step 17.3 — Snack and pet buttons
- **Owner:** M4
- **Depends on:** 17.2, 14.6
- **Do:** Connect buttons to `dailySnack` and `petTap`. Disable while waiting. When refused, show when it's next available. Animate the pet briefly on success (simple scale or bounce; respect the system "remove animations" setting).
- **Test:** Snack once: fullness rises by 30 (to max 100) and mood becomes Happy. Snack again: refusal with time until midnight MYT. Pet twice within an hour: second refused. Points unchanged. (Test matrix T15.)

### Step 17.4 — Evolution
- **Owner:** M4
- **Depends on:** 17.2, 16.1
- **Do:** Choose the stage from total points with the shared rule. When a reward pushes the user over 100 or 500, show a one-time "Si Nasi evolved!" message.
- **Test:** In the emulator, set points to 95, then make a real check-in: the stage changes to Hunter Nasi and the message shows once only.

---

## Phase 18 — Shake to pick and haptics (Day 5, M2)

### Step 18.1 — Vibration helper
- **Owner:** M2
- **Depends on:** 1.3
- **Do:** Create a helper that checks the device has a vibrator, uses VibrationEffect on API 26+ and the older method on API 24–25, and offers "short" (about 50 ms) and "success" (two short pulses) patterns. Add the VIBRATE permission to the manifest.
- **Test:** On a physical phone: both patterns are felt. On the API 24 emulator: no crash.

### Step 18.2 — ShakeDetector
- **Owner:** M2
- **Depends on:** 1.3
- **Do:** Create `service/ShakeDetector` using TYPE_ACCELEROMETER. Remove gravity with a simple filter, compare the resulting force with a threshold, require the threshold to be passed at least twice within about half a second, and ignore new shakes for the debounce period. It reports "shake detected" to one listener. If no accelerometer exists, report "unavailable".
- **Test:** Unit test with recorded sample values: a single bump does not trigger; a real shake pattern triggers once; a second shake within 1.5 s does not trigger again.

### Step 18.3 — Connect shake to Map
- **Owner:** M2
- **Depends on:** 18.1, 18.2, 8.5
- **Do:** Register the detector in Map's onResume and unregister in onPause. On shake, pick a random item from the currently filtered nearby list, vibrate, and open `ShakeResultFragment` with name, photo, price, distance, and buttons for Details, Directions and Try again. If the list is empty, show "Nothing nearby matches your filters" with a button to clear filters. Add a "Surprise me" button on the Map hint card for phones without a sensor or for accessibility.
- **Test:** On a phone: shake while on Map → one result opens with a vibration. Shake while on another tab → nothing happens. With filters that match nothing → the empty message. "Surprise me" works without shaking. Tune the threshold with 3 team members and record the value. (Test matrix T14.)

---

## Phase 19 — Notifications (Day 5, M4 with M2)

### Step 19.1 — Notification channels and permission
- **Owner:** M4
- **Depends on:** 1.3
- **Do:** On API 26+, create three channels at app start: "Si Nasi" (pet), "Nearby saved spots", "Reviews on your spots". On API 33+, request POST_NOTIFICATIONS only when the user first turns on a reminder or after their first successful check-in, with a short explanation first.
- **Test:** On an Android 13+ phone: the permission is not asked on first launch; it is asked when the pet reminder is first enabled. Settings → App → Notifications lists the three channels.

### Step 19.2 — Notification preferences
- **Owner:** M4
- **Depends on:** 19.1
- **Do:** In the Notifications screen, add switches for petReminder, nearbyFavouriteAlert and reviewAlert, saved to `users/{uid}.preferences`. Default all to off until the user opts in, except petReminder which may default on after permission is granted.
- **Test:** Toggle each switch, restart the app: the state is kept and matches Firestore.

### Step 19.3 — Si Nasi hungry reminder (local)
- **Owner:** M4
- **Depends on:** 19.2, 2.8
- **Do:** Create `service/PetReminderWorker` (WorkManager, one-time work with a unique name). After any feeding, cancel the existing reminder and schedule a new one for when the pet becomes Hungry (8 hours after lastFedAt). When it runs, recalculate the mood; only notify if still Hungry or Weak and the preference is on. Tapping the notification opens the Pet screen.
- **Test:** In a debug build, temporarily set the delay to 2 minutes (debug-only setting, never in release). Feed the pet, put the app in the background: notification arrives after about 2 minutes and opens the Pet screen. Feed again before it fires: the old reminder is cancelled and only one notification arrives later. With notifications denied: no crash. (Test matrix T17.)

### Step 19.4 — Notification history
- **Owner:** M4
- **Depends on:** 19.2
- **Do:** Write a `users/{uid}/notifications` document for each real notification event (by the backend for FCM; by the worker for local reminders). Build `fragment_notifications.xml` listing them newest first; tapping one marks it read and opens the target (spot or pet). The bell on Map shows an unread badge.
- **Test:** After the step 19.3 test, the history shows one pet entry; tapping opens Pet and the badge count drops by one.

### Step 19.5 — FCM token registration
- **Owner:** M4
- **Depends on:** 1.4, 4.2
- **Do:** Create `service/FoodHunterMessagingService`. On sign-in and on token refresh, save the token to `users/{uid}/devices/{deviceId}` (owner-only in rules). On logout, delete that document. No server key in the app.
- **Test:** Sign in on a phone: the device document exists. Send a test message from the Firebase console to that token: it arrives in background and foreground (foreground shows an in-app notification you build). Log out: the device document is gone. Record that this only proves transport.

### Step 19.6 — New review notification (automatic FCM) **[Billing]**
- **Owner:** M4
- **Depends on:** 19.5, 14.5
- **Do:** In the backend, when a new review is created on a community spot, look up the owner. If the reviewer is not the owner and reviewAlert is on, send an FCM message to the owner's tokens with the spot key, write a notification history document, and remove tokens that the FCM server reports invalid.
- **Test:** Phone B reviews phone A's spot: phone A gets a notification within about a minute and tapping it opens that spot. Phone A reviews its own spot: no notification. Turn reviewAlert off: no notification. (Test matrix T18.)

### Step 19.7 — Nearby saved spot alert (stretch)
- **Owner:** M2
- **Depends on:** 12.1, 19.2
- **Do:** Only if time allows. When the user turns on nearbyFavouriteAlert, explain and request background location (API 29+) separately. Register geofences (about 150 m) for up to 20 favourites. `GeofenceReceiver` shows a local notification at most once per spot per 6 hours. If background permission is refused, use a foreground-only check while the Map is open and say so in the settings text.
- **Test:** Walk into a favourite's geofence with the app in the background: record whether and when the notification arrived. Re-enter within 6 hours: no second alert. Document the real delay and any device restrictions. (Test matrix T19.)

---

## Phase 20 — UI polish and accessibility (Day 5–6, M1 leads, all fix their screens)

### Step 20.1 — Consistent components
- **Owner:** M1
- **Do:** Review every screen: Material 3 buttons, cards and text fields from the theme; spacing from `dimens.xml`; no hard-coded colours or text.
- **Test:** Lint shows zero hard-coded string and colour warnings in layouts. Screenshot every screen and place them side by side; the team agrees they look consistent.

### Step 20.2 — Screen states checklist
- **Owner:** Each screen's owner
- **Do:** Every screen that loads data has loading, empty, error and success states. Feedback uses Snackbar for actions (saved, deleted, copied) and inline errors for forms.
- **Test:** For each screen, show all four states (using airplane mode and an empty emulator database) and attach screenshots to the test log.

### Step 20.3 — Accessibility pass
- **Owner:** M1
- **Do:** Every icon button has a content description; tap targets are at least 48 dp; text is in sp; screens scroll at the largest font size; colour is never the only way information is shown (for example the source of a marker also has a label).
- **Test:** Run Android's Accessibility Scanner on every screen and fix all reported issues or note why one is accepted. Complete one full journey (Map → detail → review) using TalkBack only.

### Step 20.4 — Rotation and process death
- **Owner:** All
- **Do:** Keep form input and screen state through rotation and when the system kills the app in the background (use ViewModel and saved state).
- **Test:** Fill half the Add Spot form, rotate: data kept. Enable "Don't keep activities" in developer options, switch away and back: data kept or safely restored, no crash.

---

## Phase 21 — Security verification (Day 6, M1 with M3 and M4)

### Step 21.1 — Full rules test run
- **Owner:** M1
- **Depends on:** 3.2–3.4
- **Do:** Run the whole rules test suite against the emulator.
- **Test:** All tests pass. Save the output to the test log.

### Step 21.2 — Tampering attempts on the live dev project
- **Owner:** M4
- **Do:** Using a signed-in test account and a small debug-only screen or the REST API, try to: set own totalPoints to 9999; write a leaderboard entry; write a `checkins` document; set checkinBadge true on own review; read another user's favourites; upload to another user's Storage folder; edit another user's spot.
- **Test:** Every attempt is denied and values are unchanged. Remove the debug screen from release builds afterwards. (Test matrix T22.)

### Step 21.3 — Secrets scan
- **Owner:** M1
- **Do:** Search the full git history for API keys, service-account files and passwords.
- **Test:** The search finds nothing. If something is found, rotate the key immediately, remove it from history and repeat.

---

## Phase 22 — Integration and real-device testing (Day 6, all)

### Step 22.1 — Merge all features
- **Owner:** M1
- **Do:** Merge `feature/discovery`, `feature/community` and `feature/gamification` into `main` through pull requests, one at a time, building and running after each merge.
- **Test:** After each merge, a clean build succeeds and the five tabs open on a phone. After the last merge, tag the build `v0.9-test`.

### Step 22.2 — Run the test matrix
- **Owner:** All (each runs the tests for their module, a different member re-runs one per module)
- **Do:** Run T01–T22 from blueprint section 12.1 on the tagged build using two physical phones (and the API 24 emulator for T21). Fill in actual result, pass/fail, device, date, evidence and tester.
- **Test:** Every row is filled in honestly. Every failure has a linked issue with an owner.

### Step 22.3 — Fix and re-test
- **Owner:** Issue owners
- **Do:** Fix P0 failures first, then P1. Re-run the failed test after each fix. Cut P2 features that are not working and document them as not implemented.
- **Test:** All P0 rows pass. Any remaining failure is listed under "Known limitations" in README and the report.

### Step 22.4 — Usability check
- **Owner:** M1
- **Do:** Ask 3–5 students outside the team to complete three tasks (find a spot under RM7, save it, check in at the demo stall) while you watch without helping. Record completion, time and comments.
- **Test:** The notes exist with real participant results (no invented numbers). At least one improvement based on the feedback is made or recorded as future work.

---

## Phase 23 — Demo preparation (Day 6–7, all)

### Step 23.1 — Demo accounts and labelled test data
- **Owner:** M4
- **Do:** Create two demo accounts and a few sample spots and leaderboard entries, each clearly labelled as test data (for example names ending in "(TEST)", demoOnly true).
- **Test:** Leaderboard and pet screens show meaningful content on both phones, and every seeded item is visibly labelled as test.

### Step 23.2 — Classroom GPS rehearsal
- **Owner:** M2
- **Do:** In the actual classroom, check GPS accuracy at the presenter's position and near the window, and check Wi-Fi and mobile data.
- **Test:** Create "Food Hunter Demo Stall — Classroom (TEST)" with real GPS and check in successfully from the second phone at the planned spot. Record accuracy values. If it fails, choose and test the fallback location.

### Step 23.3 — Full timed rehearsal
- **Owner:** All
- **Do:** Run the 7-minute script from blueprint section 13.2 with each member presenting their part.
- **Test:** Two rehearsals finish within 7 minutes with every step working. Note any step that failed and its fix.

### Step 23.4 — Backup evidence
- **Owner:** M3
- **Do:** Record a screen video of the full flow on real phones and capture screenshots of each key screen. Label them clearly as recorded backups.
- **Test:** The video plays on the presentation laptop without internet. Screenshots are in the slides folder.

### Step 23.5 — Device checklist
- **Owner:** M1
- **Do:** Charge all phones; install the final build; confirm Google sign-in works with that build's fingerprint; grant location, camera and notification permissions; confirm both demo accounts are signed in; clear any leftover demo stall from earlier tests.
- **Test:** A tick list signed by two members on presentation day.

### Step 23.6 — Post-demo cleanup
- **Owner:** M3
- **Do:** Delete the classroom demo stall in the demo (script step 6:25) and remove any remaining test listings from the dev project afterwards.
- **Test:** No "(TEST)" spots remain visible on the map after cleanup.

---

## Phase 24 — Submission (Day 7, M1 coordinates)

### Step 24.1 — README
- **Owner:** M1
- **Do:** README includes: project summary; setup steps (Android Studio, JDK and Gradle versions, how to add the Firebase config and Maps key locally); emulator setup; permissions used and why; architecture overview; how to run tests; known limitations; team contributions.
- **Test:** A member who did not write it follows the README on a clean machine and gets a running build.

### Step 24.2 — Final tag and build
- **Owner:** M1
- **Do:** Tag the final commit (for example `v1.0-submission`). Build the APK if the lecturer allows it.
- **Test:** A fresh clone of the tag builds and installs on a phone and passes a 5-minute smoke test (login, map, detail, QR scan, check-in cooldown message).

### Step 24.3 — Report and slides evidence
- **Owner:** All
- **Do:** Insert actual screenshots and the real test log into the report (Chapter 4) and slides 8–11. Write limitations honestly, including anything cut.
- **Test:** Every screenshot comes from the built app; every test result matches the log; no figures are invented.

### Step 24.4 — Submission checklist
- **Owner:** M1
- **Do:** Go through blueprint section 14.3 checklist.
- **Test:** Every box is ticked or has a written reason, and the submission is uploaded before the confirmed deadline.

---

## Appendix A — Step-to-day schedule

| Day | Phases / steps |
|---:|---|
| 1 | 0.1–0.2, 1.1–1.9, 2.1–2.9, 3.1–3.2 |
| 2 | 3.3–3.5, 4.1–4.8, 5.1–5.4, 6.1–6.3, 7.1 |
| 3 | 7.2–7.4, 8.1–8.5, 9.1–9.3, 10.1–10.8, 11.1–11.4, 12.1–12.2 |
| 4 | 13.1–13.3, 14.1–14.8, 15.1–15.6, 16.1–16.4, 17.1–17.2 |
| 5 | 17.3–17.4, 18.1–18.3, 19.1–19.7, 20.1 |
| 6 | 20.2–20.4, 21.1–21.3, 22.1–22.4, 23.1–23.2 |
| 7 | 23.3–23.6, 24.1–24.4 |

## Appendix B — Priority of steps if time runs short

- **P0 (must finish):** 0.x, 1.x, 2.x, 3.1–3.3, 4.1–4.5, 4.7–4.8, 5.1–5.3, 7.1, 7.3–7.4, 8.1–8.3, 9.x, 10.1–10.7, 11.1–11.3, 12.x, 13.x, 14.1–14.4 (or 14.8), 15.1–15.5, 16.1, 16.3, 17.1–17.2, 21.1–21.2, 22.x, 23.x, 24.x.
- **P1 (important):** 1.5, 4.6, 5.4, 6.x, 7.2, 8.4–8.5, 10.8, 11.4, 14.5–14.7, 15.6, 16.2, 16.4, 17.3–17.4, 18.x, 19.1–19.6, 20.x.
- **P2 (stretch):** 19.7, exact own rank beyond the top 50, Places Text Search, Malay localisation, advanced animation.

## Appendix C — Test matrix cross-reference

| Matrix ID | Covered by steps |
|---|---|
| T01 | 4.7 |
| T02 | 4.3–4.6, 4.8 |
| T03 | 10.5 |
| T04 | 10.6, 3.3 |
| T05 | 8.3 |
| T06 | 13.3 |
| T07 | 13.3, 10.7 |
| T08 | 14.2, 15.3 |
| T09 | 14.2, 15.2 |
| T10 | 14.2, 15.4 |
| T11 | 14.2, 15.5 |
| T12 | 11.3, 14.5 |
| T13 | 12.2 |
| T14 | 18.3 |
| T15 | 2.8, 14.6, 17.2–17.3 |
| T16 | 2.6, 16.3–16.4 |
| T17 | 19.3 |
| T18 | 19.6 |
| T19 | 19.7 |
| T20 | 7.4, 10.5, 20.2 |
| T21 | 1.2–1.3, 18.1 |
| T22 | 3.2–3.4, 21.2 |
