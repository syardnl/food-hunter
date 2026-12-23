# Food Hunter – Developer notes

Android app (Java, XML) for finding, sharing and checking in at food spots. ICT602 group project. For an overview of the app, see the [README](../README.md).

- Decisions: [decisions.md](decisions.md)
- Shared contracts: [contracts.md](contracts.md)
- Plan: [implementation_Plan.md](implementation_Plan.md)
- Tests that were actually run: [test_log.md](test_log.md)

## Build

| Tool | Version |
|---|---|
| Android Gradle Plugin | 8.10.1 |
| Gradle | 8.11.1 (wrapper) |
| JDK | the one bundled with Android Studio |
| compileSdk / targetSdk / minSdk | 36 / 35 / 24 |

```text
gradlew.bat assembleDebug testDebugUnitTest
```

`local.properties` holds secrets such as `GEOAPIFY_API_KEY`. Git ignores it. Never commit the key.

## Firebase emulators

They run on your computer, are free and never touch the real project. You need Node.js 20 or newer and Java 21 or newer.

```text
npx firebase-tools@16.0.1 emulators:start
```

The Emulator UI is at http://127.0.0.1:4000. `.firebaserc` points to `demo-food-hunter`, a name that cannot reach a real project.

To make the app use the emulators, add this line to `local.properties` and rebuild:

```text
useFirebaseEmulator=true
```

It only works in a debug build on the Android emulator. A physical phone always uses the real project. Remove the line to go back.

## Food places

Put your Geoapify key in `local.properties` as `GEOAPIFY_API_KEY=...` and rebuild. Without it the map still works, but only shows spots shared by users.

## Firestore index

The map needs one composite index: collection `spots`, `status` ascending, `location` ascending (`firestore.indexes.json`).

## Security rules tests

```text
cd firestore-tests
npm ci
npm test
```

## Limitations

The project uses the free Firebase Spark plan, so there is no trusted server (no Cloud Functions). The app itself writes points, check-ins and pet rewards, each in one Firestore transaction, and `firestore.rules` checks them.

**What the rules guarantee**

- Points rise only by the exact amount: check-in +10, new spot +20, first review of a spot +5. The snack, petting Si Nasi and QR codes give 0.
- Every reward has a permanent record in `pointEvents` that nobody can change or delete, so it cannot be claimed twice. Deleting a review or spot and adding it again gives nothing.
- The 24-hour cooldown, weeks, months and streak days use the server's clock.
- The leaderboards and the public profile always equal the user's own points. Nobody can write the rewards of another user.

**What they cannot prevent**

- **False locations.** The phone measures the distance, GPS accuracy and age of the position. Someone with a fake GPS app or a modified app can check in without being there. "Checked in nearby" is not proof of a visit.
- **Invented Geoapify places.** The rules can check how a place ID is written, but not whether the place exists. A modified app could check in at, and review, invented places without a daily limit.
- **Low-quality content.** A user can add up to 5 rewarded spots in 24 hours. The rules cannot tell whether a spot or review is honest, and a renamed copy of a spot counts as a new one.
- **Pet stats.** They may be up to one hour of decay too high, which allows for phone clocks that are slightly behind. This never affects points.
- **Several accounts.** One person can create more than one.

**Notifications**

- **New reviews are only noticed while the app is open.** Sending a push message to another user's closed app needs a trusted server. Instead, the app watches the user's own spots (up to 30) while it is on the screen, and also reports reviews that arrived while it was closed the next time it is opened. There is no automatic FCM message.
- **FCM is only the transport.** The app saves its token and can receive messages, but nothing sends them automatically. The only sender is a person using the Firebase console. The app contains no server key.
- **The Si Nasi reminder is not exact.** Android may deliver it later to save battery, and not at all after a force-stop.
- **No alert near saved spots.** Step 19.7 was not built, so the app has no switch or channel for it and never asks for background location.

A phone with a wrong date or time cannot earn rewards until its clock is corrected. Preventing false locations and invented places needs a trusted server, such as Cloud Functions with App Check, which needs billing.
