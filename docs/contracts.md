# Food Hunter shared contracts

**Status:** Draft. Needs approval from all four members (step 2.1). M3 and M4 must both approve sections 3 and 4.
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
| QR payload prefix | `foodhunter:spot:v1:` followed by `community:` or `google:` and the ID |
| Canonical spot keys | `community_<documentId>` and `google_<encodedPlaceId>` |

## 2. Firestore schema

Copied from blueprint section 7.3.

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

Model classes live in `model/` and use these field names exactly.

- Prices are nullable integers in sen. `null` means unknown.
- Enum values are stored as their names: `COMMUNITY`, `GOOGLE`; `HALAL`, `NON_HALAL`, `UNKNOWN`; `ACTIVE`, `DELETED`.
- `preferences` is the nested class `HunterProfile.Preferences`; `pet` is `PetState`.
- `CheckIn` models `users/{uid}/checkinHistory/{eventId}`. The two-field cooldown document in `checkins` has no class.
- `halalSource` is a string: `USER_REPORTED` *(proposed)*.
- Review `status` is a string: `PUBLISHED` *(proposed)*.
- `PointEvent.action` is a string: `CHECK_IN`, `REVIEW` or `NEW_SPOT` *(proposed)*.
- Clients must not write `checkinBadge`. Save reviews field by field instead of passing a whole `Review` object, because the object always contains that field.

## 3. Canonical spot keys

Implemented by `util/SpotKeys`.

- Community: `community_<documentId>`
- Google: `google_<encodedPlaceId>`
- The part after the first `_` must not be empty. The whole key is at most 200 characters.
- Community document IDs may contain only `A-Z a-z 0-9 _ -`. Firestore auto IDs already do.
- Google place IDs are percent-encoded *(proposed)*: every UTF-8 byte outside `A-Z a-z 0-9 _ -` becomes `%XX` with uppercase hex. Normal place IDs come out unchanged. JavaScript's `decodeURIComponent` can decode this, but `encodeURIComponent` leaves `. ! ~ * ' ( )` alone, so the backend must encode those too.
- Each place ID has exactly one valid key. Any other spelling, such as `%41` for `A` or lowercase hex, is rejected.
- Keys never contain `/` or `:`.

## 4. QR payload

Implemented by `util/QrPayloadCodec`.

```text
foodhunter:spot:v1:community:<documentId>
foodhunter:spot:v1:google:<encodedPlaceId>
```

- The last section is the part of the canonical key after `community_` or `google_`, unchanged.
- Matching is exact and case-sensitive. Extra sections, spaces, other versions and other sources are invalid.
- The payload never contains names, coordinates, user data or payment data.
- Scanning never awards points or checks in.

## 5. Backend callables

All need a signed-in caller and return `unauthenticated` otherwise. Times are epoch milliseconds in UTC *(proposed)*. Output field names are *(proposed)*.

| Function | Input | Output | Step |
|---|---|---|---|
| `initProfile` | none | `created` | 4.4 |
| `checkIn` | `spotKey`, `latitude`, `longitude`, `accuracy`, `fixTime`, `requestId` | `totalPoints`, `pointsAwarded`, `streak`, `petMood`; on cooldown `remainingMs` | 14.2 |
| `rewardNewSpot` | `spotId` | `pointsAwarded`, `totalPoints`, `reason` when nothing is awarded | 14.4 |
| `processReview` *(proposed name)* | `spotKey` | `pointsAwarded`, `totalPoints`, `checkinBadge` | 14.5 |
| `dailySnack` | none | `pet`; when refused `nextAvailableAt` | 14.6 |
| `petTap` | none | `pet`; when refused `nextAvailableAt` | 14.6 |

- Cooldown display (step 14.3): the owner may read `checkins/{uid}/spots/{spotKey}`, so no extra callable is needed *(proposed)*.
- `initProfile` changes to an Auth trigger if step 4.4 uses one.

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
| `AuthRepository` | exists: `isSignedIn`, `isGuest`, `setGuest`; step 4.2: `signInWithEmail`, `register`, `sendPasswordReset`, `signInWithGoogle`, `signOut`, `getCurrentUser` |
| `PlacesRepository` | `searchNearby`, `fetchDetails` |
| `SpotRepository` | `loadNearbyCommunity`, `loadNearby`, `loadByKey`, `createSpot`, `updateSpot`, `deleteSpot` |
| `ReviewRepository` | `loadReviews`, `loadOwnReview`, `saveReview`, `deleteReview` |
| `FavouriteRepository` | `observeFavourites`, `isFavourite`, `addFavourite`, `removeFavourite` |
| `RewardRepository` | one per callable: `initProfile`, `checkIn`, `rewardNewSpot`, `processReview`, `dailySnack`, `petTap` |
| `NotificationRepository` | `observeNotifications`, `markRead`, `savePreferences`, `registerDevice`, `unregisterDevice` |

## 7. Open question

Pet stage names differ between the two documents. Blueprint section 2.1 lists "Hang lapar, Hang Kenyang, Hang Legend"; blueprint section 9.1 and the plan use "Baby Nasi, Hunter Nasi, Legend Nasi". The code follows the plan.
