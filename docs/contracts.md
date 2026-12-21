# Food Hunter shared contracts

**Status:** Draft. Needs approval from all four members (step 2.1), including the no-billing changes in `docs/decisions.md`. M3 and M4 must both approve sections 3 and 4.
**Changing this file:** new pull request with all four approvals.
**Android package:** `com.example.myapplication`

Items marked *(proposed)* are not spelled out in the blueprint or the plan. They were filled in while drafting and need a decision.

## 1. Shared constants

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
| QR payload prefix | `foodhunter:spot:v1:` followed by `community:` or `geoapify:` and the ID |
| Canonical spot keys | `community_<documentId>` and `geoapify_<encodedPlaceId>` |

## 2. Firestore schema

Based on blueprint section 7.3, changed for the no-billing decision: Geoapify IDs replace Google place IDs, and photos are stored in Firestore.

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
  spotKey, source, geoapifyPlaceId? , savedAt

users/{uid}/devices/{deviceId}
  fcmToken, updatedAt (private owner/service access)

users/{uid}/notifications/{notificationId}
  type, title, message, spotKey?, createdAt, readAt?

publicProfiles/{uid}
  displayName, avatarKey, totalPoints, rankKey

spots/{communityId}
  ownerId, name, description, location: GeoPoint, geohash?
  priceMinSen, priceMaxSen, halalStatus, halalSource
  hasPhoto: boolean, createdAt, updatedAt
  linkedGeoapifyPlaceId?, status: ACTIVE | DELETED
  demoOnly: boolean (demo environment only)

spots/{communityId}/photos/main
  ownerId, data: bytes, updatedAt

spotMeta/{spotKey}
  source: COMMUNITY | GEOAPIFY
  communityId? , geoapifyPlaceId?
  appPriceMinSen?, appPriceMaxSen?
  halalStatus?, halalSource?, metadataContributorId?
  ratingSum, ratingCount, updatedAt

spotMeta/{spotKey}/reviews/{uid}
  authorId, rating: 1..5, comment, hasPhoto: boolean
  checkinBadge, createdAt, updatedAt, status

spotMeta/{spotKey}/reviews/{uid}/photos/main
  ownerId, data: bytes, updatedAt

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

Model classes live in `model/` and use these field names exactly.

- Prices are nullable integers in sen. `null` means unknown.
- Enum values are stored as their names: `COMMUNITY`, `GEOAPIFY`; `HALAL`, `NON_HALAL`, `UNKNOWN`; `ACTIVE`, `DELETED`.
- Photos are JPEG, resized and compressed by the app to at most 200,000 bytes, long side at most 1,280 px, one per spot or review. They sit in their own document so that maps do not download them. `PhotoRepository` is the only class that reads or writes them.
- A spot or review and its photo are saved in one transaction. The rules refuse a photo without `hasPhoto: true` in its parent, and the other way round. Deleting a spot or review must delete its photo in the same transaction.
- A review and the `ratingSum` and `ratingCount` of its spot also change in one transaction. The rules allow only the difference that the caller's own review makes, and always need a new `updatedAt` in `spotMeta`.
- The app cannot write any other `spotMeta` field, so nobody can add a price or Halal status to a Geoapify place yet.
- `rankKey` is the `HunterRank` name: `HUNTER`, `PRO_HUNTER` or `LEGEND`.
- Starting profile (step 4.4): 0 points in all counters, streak 0, pet stats 100, `statsUpdatedAt` and `lastFedAt` set to the server time, all preferences off, and every other field `null`. The app creates `users/{uid}` and `publicProfiles/{uid}` together in one transaction. The rules accept only these values, accept them only once, and never allow the profile to be deleted.
- Display names are 2–40 characters and must be the same in both profile documents.
- `preferences` is the nested class `HunterProfile.Preferences`; `pet` is `PetState`.
- `CheckIn` models `users/{uid}/checkinHistory/{eventId}`. The two-field cooldown document in `checkins` has no class.
- `halalSource` is a string: `USER_REPORTED` *(proposed)*. On screen only, never in Firestore, it can also be `OPENSTREETMAP` when Geoapify passes on a Halal tag.
- Review `status` is a string: `PUBLISHED` *(proposed)*.
- `PointEvent.action` is a string: `CHECK_IN`, `REVIEW` or `NEW_SPOT` *(proposed)*.
- Clients must not write `checkinBadge`. Save reviews field by field instead of passing a whole `Review` object, because the object always contains that field.

## 3. Canonical spot keys

Implemented by `util/SpotKeys`.

- Community: `community_<documentId>`
- Geoapify: `geoapify_<encodedPlaceId>`
- The part after the first `_` must not be empty. The whole key is at most 500 characters *(proposed, was 200)*. Geoapify IDs are long because they contain the place name in hexadecimal.
- Community document IDs may contain only `A-Z a-z 0-9 _ -`. Firestore auto IDs already do.
- Geoapify place IDs are percent-encoded *(proposed)*: every UTF-8 byte outside `A-Z a-z 0-9 _ -` becomes `%XX` with uppercase hex. Normal place IDs are hexadecimal and come out unchanged.
- Each place ID has exactly one valid key. Any other spelling, such as `%41` for `A` or lowercase hex, is rejected.
- Keys never contain `/` or `:`.

## 4. QR payload

Implemented by `util/QrPayloadCodec`.

```text
foodhunter:spot:v1:community:<documentId>
foodhunter:spot:v1:geoapify:<encodedPlaceId>
```

- The last section is the part of the canonical key after `community_` or `geoapify_`, unchanged.
- Matching is exact and case-sensitive. Extra sections, spaces, other versions and other sources are invalid.
- The payload has no separate name field. A Geoapify ID does carry the public place's name and coordinates in hexadecimal, which cannot be avoided.
- The payload never contains user data or payment data.
- Scanning never awards points or checks in.

## 5. Rewards without Cloud Functions

There is no trusted backend. Rewards follow step 14.8: `RewardRepository` runs each one as a Firestore transaction in the app, and `firestore.rules` limits what that transaction may write. A modified app could still fake a reward, for example by sending a false location. The README and the report must say so.

| Method | Input | Result | Step |
|---|---|---|---|
| `checkIn` | `spotKey`, `latitude`, `longitude`, `accuracy`, `fixTime`, `requestId` | `totalPoints`, `pointsAwarded`, `streak`, `petMood`; on cooldown `remainingMs` | 14.2 |
| `rewardNewSpot` | `spotId` | `pointsAwarded`, `totalPoints`, `reason` when nothing is awarded | 14.4 |
| `processReview` *(proposed name)* | `spotKey` | `pointsAwarded`, `totalPoints`, `checkinBadge` | 14.5 |
| `dailySnack` | none | `pet`; when refused `nextAvailableAt` | 14.6 |
| `petTap` | none | `pet`; when refused `nextAvailableAt` | 14.6 |

- `RewardRepository.rewardNewSpot` and `processReview` exist and the forms call them after every successful save, but they award nothing until step 14.8. Screens show points only from their result. `processReview` does not need to update the rating totals: `ReviewRepository` already does.
- The step 10.8 limits for +20 (at most 5 rewarded spots in 24 hours, no similar own spot within 50 m) belong to `rewardNewSpot`. The app already warns about similar names within 50 m.
- Until step 14.8 is built, the rules deny every write to points, streak, pet stats, `checkins`, `checkinHistory`, `pointEvents` and `leaderboards`.
- The owner may read `checkins/{uid}/spots/{spotKey}` to show the cooldown (step 14.3).
- Profile creation is not a reward. `ProfileRepository.ensureProfile` does it (step 4.4).

Idempotency keys for `pointEvents/{eventId}`:

| Action | Event ID |
|---|---|
| New spot | `spot_<spotId>` |
| First review | `review_<uid>_<spotKey>` |
| Check-in | `checkin_<uid>_<requestId>` *(proposed)* |

## 6. Repository methods

Names are *(proposed)* unless the class already exists. Every asynchronous method reports success or a readable error.

| Class | Methods |
|---|---|
| `AuthRepository` | `isSignedIn`, `isGuest`, `setGuest`, `signInWithEmail`, `register`, `sendPasswordReset`, `signInWithGoogle`, `signOut`, `getCurrentUser` |
| `ProfileRepository` | `ensureProfile` |
| `PlacesRepository` | `searchNearby`, `fetchDetails` |
| `SpotRepository` | `loadNearby`, `loadByKey`, `newSpotId`, `saveSpot` (create and edit), `findSimilarSpot`, `deleteSpot` |
| `PhotoRepository` | `load` |
| `ReviewRepository` | `loadReviews`, `loadOwnReview`, `saveReview`, `deleteReview` |
| `FavouriteRepository` | `observeFavourites`, `observeIsFavourite`, `addFavourite`, `removeFavourite` |
| `RewardRepository` | `checkIn`, `rewardNewSpot`, `processReview`, `dailySnack`, `petTap` |
| `NotificationRepository` | `observeNotifications`, `markRead`, `savePreferences`, `registerDevice`, `unregisterDevice` |

## 7. Resolved questions

- Pet stage names are Baby Nasi, Hunter Nasi and Legend Nasi (decided 21 December 2026).
