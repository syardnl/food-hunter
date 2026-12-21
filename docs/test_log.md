# Test log

Only tests that were actually run are marked Pass. "Pending" means not run yet.

| Step | Date | Target | Result | Evidence / notes |
|---|---|---|---|---|
| 1.6 build | 2026-12-21 | `gradlew assembleDebug` | Pass | |
| 1.6 contrast | 2026-12-21 | WCAG 2.x formula, computed | Pass | Dark green/White 7.72:1; Cocoa/Cream 10.54:1; Cocoa/Mango 5.35:1; Cocoa/Golden 7.57:1. Pandan/White is only 4.03:1, so do not use it for small text. |
| 1.6 screen colours | | Phone | Pending | Map > "Theme preview" debug button |
| 1.7 build | 2026-12-21 | `gradlew assembleDebug` | Pass | |
| 1.7 tabs, Back, hidden bottom bar | | Phone | Pending | Use the debug buttons on Map |
| 1.8 build | 2026-12-21 | `gradlew assembleDebug` | Pass | |
| 1.8 cold start, rotation during splash | | API 24 emulator + phone | Pending | |
| 2.1 build | 2026-12-21 | `gradlew assembleDebug` | Pass | |
| 2.1 approval by all four members | | Pull request | Pending | Items marked *(proposed)* need a decision |
| 2.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `ModelMappingTest`, 8 tests |
| 2.2 round trip | | Firestore emulator (step 3.1) | Pending | `FirestoreModelRoundTripTest` compiles; not run |
| 2.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `SpotKeysTest`, 8 tests |
| 2.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `DistanceUtilsTest`, 5 tests |
| 2.5 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `QrPayloadCodecTest`, 8 tests |
| 2.6 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `PeriodKeysTest`, 6 tests |
| 2.7 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `RulesTest`, app/build/test-results/testDebugUnitTest/TEST-com.example.myapplication.util.PriceRulesTest.xml:4 tests |
| 2.8 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `PetCalculatorTest`, 7 tests |
| 2.9 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | `StreakCalculatorTest`, 7 tests |
| No-billing change (GEOAPIFY) | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 55 unit tests |
| 3.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest` | Pass | 55 unit tests |
| 3.1 emulator start and default deny | 2026-12-21 | Firestore emulator | Pass | `default-deny.test.js` |
| 3.1 switch on | | Android emulator | Pending | App writes to the emulators |
| 3.1 switch off | | Phone | Pending | App writes to the real project |
| 3.2 rules tests | 2026-12-21 | Firestore emulator | Pass | `access.test.js`, 10 tests |
| 3.3 rules tests | 2026-12-21 | Firestore emulator | Pass | `spots-reviews.test.js`, 10 tests; all 21 rules tests pass |
| 3.4, 3.5 | 2026-12-21 | | Skipped | No billing, see `docs/decisions.md` |
| 4.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | |
| 4.1 largest font, TalkBack | | Phone | Pending | |
| 4.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest` | Pass | 57 unit tests |
| 4.2 AuthRepositoryTest | | Android emulator + Auth emulator | Pending | Compiles; not run |
| 4.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 59 unit tests |
| 4.3 sign in again, wrong password | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 4.3 empty email, Back from Map, double tap | | Phone | Pending | |
| 4.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest` | Pass | 62 unit tests |
| 4.4 rules tests | 2026-12-21 | Firestore emulator | Pass | `profile-create.test.js`, 6 tests; all 27 rules tests pass |
| 4.4 email sign-up, profile created once with the right starting values | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user, with `firestore.rules` published |
| 4.4 mismatched passwords | | Phone | Pending | |
| 4.5 build + unit tests | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest` | Pass | 62 unit tests |
| 4.5 password reset | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 4.5 unregistered email shows the same message | | Phone | Pending | |
| 4.6 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 62 unit tests |
| 4.6 Google sign-in, profile created once with the right starting values | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user, with `firestore.rules` published |
| 4.6 cancel the account picker | | Phone | Pending | |
| 4.7 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 63 unit tests |
| 4.7 guest mode | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 4.7 return to the action after sign-in (T01) | | Phone | Pending | Spot detail actions are debug buttons for now |
| 4.8 build + unit tests | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest` | Pass | 63 unit tests |
| 4.8 logout | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 4.8 Back after logout, second user (T02) | | Phone | Pending | |
| 4.x sign-up flow and rules together | 2026-12-21 | Auth + Firestore emulators, JavaScript client | Pass | Profile created once, kept on second sign-in, changing points denied |
| 3.1–4.8 final check | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` + rules tests | Pass | 63 unit tests, 27 rules tests, lint 0 errors |
| 5.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 63 unit tests |
| 5.1 precise location | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 5.1 approximate, deny, deny twice | | Phone | Pending | |
| 5.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 64 unit tests |
| 5.2 five fixes outdoors, updates stop in background, location off | | Phone | Pending | |
| 5.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 64 unit tests |
| 5.3 3 km circle | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 5.3 map centres on user, recenter, denied banner and test area, pin, credits | | Phone | Pending | |
| 5.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 65 unit tests |
| 5.4 Directions | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 5.4 browser fallback, Back returns | | Phone | Pending | |
| 6.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 71 unit tests |
| 6.1 real eateries appear | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 6.1 known eateries appear near campus | | Phone | Pending | |
| 6.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 76 unit tests |
| 6.2 one Geoapify log line after opening Map five times, one more after refresh | | Phone | Pending | |
| 6.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 77 unit tests |
| 6.3 details of three places match the search | | Phone | Pending | |
| 7.1 rules and query | 2026-12-21 | Firestore emulator, JavaScript client | Pass | `nearby-query.test.js`; all 29 rules tests pass |
| 7.1 Firestore index `spots` (`status`, `location`) | 2026-12-21 | Firebase Console | Enabled | Reported by the user |
| 7.1 SpotRepositoryTest | | Android emulator + Firestore emulator | Pending | Compiles; not run |
| 7.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 79 unit tests |
| 7.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 84 unit tests |
| 7.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 85 unit tests |
| 7.3 Geoapify places on the map, Directions | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 7.3 community markers, legend, clusters, card opens the right spot | | Phone | Pending | |
| 7.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 87 unit tests |
| 7.4 airplane mode | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user; saved places or first-time error was not specified |
| 7.4 Retry after reconnecting, empty state | | Phone | Pending | |
| 8.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 87 unit tests |
| 8.1 normal and largest font, TalkBack reads one sentence per spot | | Phone | Pending | |
| 8.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 88 unit tests |
| 8.2 search for "kfc" | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 8.2 typing nasi, clearing the field | | Phone | Pending | |
| 8.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 90 unit tests |
| 8.3 distance 500 m, 1 km, 3 km | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 8.3 price, Halal and combinations (T05) | | Phone | Pending | |
| 8.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 92 unit tests |
| 8.4 nearest, cheapest, best rated | | Phone | Pending | |
| 8.5 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 92 unit tests |
| 8.5 Map and Search share filters | 2026-12-21 | Xiaomi 17, Android 17 (API 37) | Pass | Tested by the user |
| 5.1–8.5 final check | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` + rules tests | Pass | 92 unit tests, 29 rules tests, lint 0 errors. No map, GPS or Geoapify call was tested inside the app |

## feature/community

| Test | Date | Device or tool | Result | Notes |
|---|---|---|---|---|
| 9.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 92 unit tests |
| 9.1 community and Geoapify spot, largest font | | Phone | Pending | |
| 9.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 94 unit tests |
| 9.2 community, Geoapify, deleted and invalid key | | Phone | Pending | |
| 9.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 95 unit tests |
| 9.3 owner, another user, guest | | Phone | Pending | |
| 10.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 95 unit tests |
| 10.1 normal and largest font, Price unknown disables the price fields | | Phone | Pending | |
| 10.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 99 unit tests |
| 10.2 each inline error, two quick taps on Publish create one spot | | Phone | Pending | |
| 10.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 100 unit tests |
| 10.3 photo upright, Retake, Remove, below 200 KB, camera permission denied | | Phone | Pending | |
| 10.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 100 unit tests |
| 10.4 current location, pick on map, preview, rotation while picking | | Phone | Pending | |
| 10.5 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 104 unit tests |
| 10.5 publish with photo, visible on a second phone, network off then retry (T03) | | Phone | Pending | |
| 10.5 security rules | 2026-12-21 | Firestore emulator, `npm test` | Pass | 35 rules tests |
| 10.6 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 104 unit tests |
| 10.6 edit name, price and photo; points unchanged (T04) | | Phone | Pending | |
| 10.7 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 104 unit tests |
| 10.7 gone from map and Search on both phones, photo document gone, points unchanged | | Phone | Pending | |
| 10.8 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 107 unit tests |
| 10.8 same name 20 m away shows the warning; cancel and publish anyway | | Phone | Pending | |
| 11.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 107 unit tests |
| 11.1 all controls labelled, Submit disabled until a rating is chosen | | Phone | Pending | |
| 11.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 108 unit tests |
| 11.2 second phone sees the review, Write review opens the existing one | | Phone | Pending | |
| 11.2 security rules | 2026-12-21 | Firestore emulator, `npm test` | Pass | 40 rules tests |
| 11.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 109 unit tests |
| 11.3 newest first, average of 3 reviews, badge after a check-in (T12) | | Phone | Pending | |
| 11.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 109 unit tests |
| 11.4 average correct after delete and re-create | | Phone | Pending | |
| 12.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 111 unit tests |
| 12.1 heart on and off, points unchanged, guest signs in and the spot is saved | | Phone | Pending | |
| 12.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 111 unit tests |
| 12.2 three spots including a Geoapify one, deleted spot, second user sees an empty list (T13) | | Phone | Pending | |
| 9.1–12.2 final check | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` + all rules tests | Pass | 111 unit tests, 40 rules tests, lint 0 errors. No screen, camera or real Firestore write was tested on a phone |

## feature/gamification

| Test | Date | Device or tool | Result | Notes |
|---|---|---|---|---|
| 13.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 113 unit tests |
| 13.1 a normal QR app reads the expected text, share sheet sends the image, points unchanged | | Phone | Pending | |
| 13.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 113 unit tests |
| 13.2 preview shows, permission denied is explained, camera and light stop when leaving | | Phone | Pending | |
| 13.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 113 unit tests |
| 13.3 two phones: same spot opens; payment, website and v2 codes rejected; deleted spot unavailable; points unchanged (T06, T07) | | Phone | Pending | |
| 14.8 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 116 unit tests |
| 14.8 after publishing the rules: a new spot gives +20 and a first review +5 on the real project | | Phone | Pending | |
| 14.8 security rules | 2026-12-21 | Firestore emulator, `npm test` | Pass | 61 rules tests |
| 15.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 117 unit tests |
| 15.1 guest is asked to sign in, eligible user sees +10, after a check-in the time left counts down | | Phone | Pending | |
| 15.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 120 unit tests |
| 15.2 300 m away shows the distance without saving, location off or denied explains and offers Retry (T09) | | Phone | Pending | |
| 15.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 120 unit tests |
| 15.3 at a real spot: +10, total, streak, vibration, Firestore has event, cooldown, history and 3 leaderboard entries (T08) | | Phone | Pending | |
| 15.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 120 unit tests |
| 15.4 two quick taps give one +10, two phones at the same moment give one +10 (T10) | | Phone | Pending | |
| 15.5 independent cooldowns | 2026-12-21 | Firestore emulator, `rewards.test.js` | Pass | Same spot refused within 24 h, accepted after 24 h; other spots and other users accepted at once. No code needed |
| 15.5 two real spots one after the other (T11) | | Phone | Pending | |
| 16.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 120 unit tests |
| 16.1 values update within seconds after a check-in; 99, 100 and 500 points show Hunter, Pro Hunter and Legend | | Phone | Pending | |
| 16.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 121 unit tests |
| 16.2 two check-ins show with correct Malaysian times | | Phone | Pending | |
| 16.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 121 unit tests |
| 16.3 podium 1 to 3, own row highlighted or pinned, tabs differ (T16) | | Phone | Pending | |
| 16.3 security rules | 2026-12-21 | Firestore emulator, `npm test` | Pass | 62 rules tests |
| 16.4 period boundaries | 2026-12-21 | `RewardPlanTest` + Firestore emulator, `reward-writes.test.js` | Pass | Sunday 23:50 and Monday 00:10 MYT: week 51 and week 52, both December. 1 January 2027 00:05 MYT: week 53 of 2026 and month 2027-01. The emulator clock cannot be set, so the test reads the time from a document |
| 17.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 122 unit tests |
| 17.1 all nine pictures look right and like one character | | Phone | Pending | |
| 17.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 122 unit tests |
| 17.2 stats fall over hours, hungry after 8 h, weak after 24 h, never below 0 | | Phone | Pending | |
| 17.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 122 unit tests |
| 17.3 snack +30 once a day, second shows time to midnight, second tap within an hour refused, points unchanged (T15) | | Phone | Pending | |
| 17.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 123 unit tests |
| 17.4 a reward from 95 to 105 points shows the message once and changes the picture | | Phone | Pending | |
| 13.1–17.4 final check | 2026-12-21 | `gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug` + all rules tests | Pass | 123 unit tests, 62 rules tests, lint 0 errors. No screen, camera, GPS or real Firestore reward was tested on a phone |
| 18.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 123 unit tests |
| 18.1 one pulse and two pulses are felt; no crash on API 24 | | Phone | Pending | |
| 18.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 130 unit tests |
| 18.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 133 unit tests |
| 18.3 shake on Map opens one result with a vibration; nothing on other tabs; empty message; Surprise me works; threshold tuned with 3 people (T14) | | Phone | Pending | |
| 19.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 133 unit tests |
| 19.1 no permission question at first start; Settings lists the channels Si Nasi and Reviews on your spots | | Phone | Pending | |
| 19.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 133 unit tests |
| 19.2 permission is asked when a switch is turned on; refusing turns it off again; choices stay after a restart and match Firestore | | Phone | Pending | |
| 19.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 137 unit tests |
| 19.3 with the 2-minute debug switch: one notification about 2 minutes after a snack, tapping opens Si Nasi, a new meal cancels the old one, no crash when notifications are blocked (T17) | | Phone | Pending | |
| 19.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 138 unit tests |
| 19.4 history shows the pet reminder; tapping opens Si Nasi and the badge on the bell drops by one | | Phone | Pending | |
| 19.5 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 138 unit tests |
| 19.5 device document appears after sign-in, a Firebase console message arrives in the background and in the open app, the document is gone after logout; this only proves the transport | | Phone | Pending | |
| 19.6 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 140 unit tests |
| 19.6 phone B reviews a spot of phone A: A is told while the app is open, or at the next opening; own reviews and the switched-off alert stay silent (T18, without a server) | | Phone | Pending | |
| 20.1 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 140 unit tests |
| 20.1 every screen looks consistent side by side | | Phone | Pending | |
| 20.2 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 141 unit tests |
| 20.2 airplane mode: History, Leaderboard, Favourites, Notifications, Profile and Si Nasi say that there is no internet instead of being empty, and Retry works | | Phone | Pending | |
| 20.3 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 142 unit tests |
| 20.3 Accessibility Scanner on every screen, largest font, and Map to detail to review with TalkBack only | | Phone | Pending | |
| 20.4 build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 144 unit tests |
| 20.4 half a form and its photo stay after turning the phone, and with Don't keep activities; no crash | | Phone | Pending | |
| 18.1–20.4 final check | 2026-12-21 | `gradlew assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lintDebug` + all rules tests | Pass | 144 unit tests, 64 rules tests, lint 0 errors. The release APK is unsigned. No sensor, vibration, notification, push message, rotation or TalkBack was tested on a phone |
| Check-in timer crash fix, build + unit tests + lint | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest lintDebug` | Pass | 145 unit tests, lint 0 errors. `DelayedCallbackTest` fails on the old code. It checks the source, not the running app |
| Check in, leave Spot detail, wait more than 15 s: no crash | | Phone | Pending | Not yet tested after the fix. Before it, the app crashed about 15 s after a check-in |
| Open a spot during its cooldown, go back, wait more than 15 s: no crash | | Phone | Pending | Not yet tested |
| Press Back while the QR scanner is reading a code: no crash | | Phone | Pending | Not yet tested |
| UI redesign on `feature/ui`, build + unit tests + lint | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest lintDebug` | Pass | 149 unit tests, lint 0 errors |
| Check in button contrast | 2026-12-21 | Robolectric, computed from the inflated button | Pass | White on purple 5.6:1 when enabled; dark on pale grey 10.6:1 during the cooldown |
| `feature/ui` merged into `main`, build + unit tests | 2026-12-21 | `gradlew assembleDebug testDebugUnitTest` | Pass | 149 unit tests |
| Filters sheet in the new design | | Phone | Pending | |
| Tapped map marker in the new design | | Phone | Pending | |
| Spot owner menu in the new design | | Phone | Pending | |
| Leaderboard in the new design | | Phone | Pending | |
| Notifications in the new design | | Phone | Pending | |
