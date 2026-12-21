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
| 1.5, 6.1–6.3 | Use Geoapify instead of Google. Not built yet. |
| 3.4 Storage rules | Skipped: no Cloud Storage. Rules for photo documents are written with step 10.5. |
| 3.5 Functions project | Skipped: no Cloud Functions. |
| 5.3, 7.3 | Use MapLibre. Not built yet. |
| 14.1–14.7 | Replaced by 14.8. |
| 19.6 Automatic review push | Not possible as planned, because it needs a trusted server. |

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
