# Food Hunter decisions

Where this file and the blueprint or the implementation plan disagree, this file wins.

## Decided on 21 December 2026

| Topic | Decision |
|---|---|
| Billing (step 0.2) | **No billing.** Firebase stays on the free Spark plan and no Google Cloud billing account is linked. This is path (b), the reduced prototype. |
| Not used | Cloud Functions, Cloud Storage, Google Maps SDK, Google Places |
| Map | MapLibre with OpenFreeMap tiles |
| Existing food places | Geoapify Places. The source name is `GEOAPIFY` and the key prefix is `geoapify_`. |
| Photos | Small compressed images stored in Firestore (`docs/contracts.md` section 2) |
| Points and rewards | Step 14.8: client-side Firestore transactions limited by security rules. A modified app could fake rewards, and the README and report must say so. |
| First profile (step 4.4) | The app creates `users/{uid}` and `publicProfiles/{uid}` once, in one transaction. The rules accept only 0 points, streak 0 and pet stats of 100. |
| Package name | `com.example.myapplication` |
| Pet stage names | Baby Nasi, Hunter Nasi, Legend Nasi |

## Effect on the plan

| Step | Change |
|---|---|
| 1.5, 6.1–6.3 | Geoapify instead of Google: restaurants, fast food, cafes and food courts, 3 km, closest 50 (3 of the 3,000 free daily credits per search). A search runs only when the map is first opened, on refresh, or after moving more than 500 m. If it fails, the app shows the last saved answer and says so. |
| 3.4 Storage rules | Skipped: no Cloud Storage. Rules for photo documents were written with steps 10.5 and 11.2. |
| 3.5 Functions project | Skipped: no Cloud Functions. |
| 5.3, 7.3 | MapLibre with OpenFreeMap. Without a location the map shows a labelled test area, UiTM Shah Alam *(proposed; change `SearchCentre.CAMPUS`)*. |
| 6.1 Halal | Geoapify sometimes passes on a Halal tag from OpenStreetMap. It is shown as "from OpenStreetMap". Without a tag the status stays unknown. |
| 7.1 | The community spots query needs the index in `firestore.indexes.json`. Create it once in the Firebase Console. |
| 6.3 | A saved place that is not in the last nearby search costs 1 Geoapify credit when it is opened. The answer is then kept on the phone for 7 days. |
| 10.3 | Photos are at most 200,000 bytes instead of 500 KB. |
| 10.5–10.7 | One Firestore transaction instead of an upload followed by a write, so there is nothing to clean up after a failure. |
| 11.2, 14.5 | The app updates the rating totals in the same transaction as the review, and the rules check the result. |
| 14.1–14.7 | Replaced by 14.8, which follows the same reward rules. Limits: README, section Limitations. |
| 15.3 | The check-in vibration uses the helper from step 18.1. |
| 16.2 | The history stores the spot's name, so old entries cost no Geoapify credit and still work after a spot is deleted. |
| 16.3 | Ties are ordered by UID in descending order. That needs no extra Firestore index. |
| 18.2 | The shake threshold is 11 m/s². It is a starting value that three people still have to tune on phones. |
| 19.1 | Only two channels and two switches: Si Nasi and reviews. The one for nearby saved spots is missing, because step 19.7 was skipped. The field `nearbyFavouriteAlert` stays in the data and is always `false`. |
| 19.1 | The permission is asked only when a reminder is turned on, not after the first check-in. |
| 19.3 | The 2-minute delay is a switch in `src/debug` on the Notifications screen. The release build does not contain it. |
| 19.6 Automatic review push | Not possible, because it needs a trusted server. `ReviewWatcher` looks for new reviews while the app is open. |
| 19.7 Nearby saved spot alert | Skipped (stretch step). |
| 20.1 | The theme preview, the placeholder screen and the hidden debug menu on Map are deleted, because every screen is reachable now. |

## Rules to keep

- `GEOAPIFY_API_KEY` lives only in `local.properties`, which Git ignores. Never print it, log it or commit it. Any key shipped inside an APK can be extracted, so check the limits offered in the Geoapify dashboard.
- Show the attribution that OpenStreetMap, OpenFreeMap and Geoapify require on the map and on place details.

## Still pending

| Item | Owner | Due |
|---|---|---|
| Lecturer's approval of the reduced prototype (step 0.2b); save the message here | Team | Not set |
| Submission date and time | Team | Not set |
| Report format | Team | Not set |
| Whether background geofencing is required | Team | Not set |
| English-only UI for submission (the blueprint proposes yes) | Team | Not set |
| Approval of `docs/contracts.md` by all four members | Team | Not set |
