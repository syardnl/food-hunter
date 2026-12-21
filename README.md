# Food Hunter

Android app (Java, XML) for finding, sharing and checking in at food spots. ICT602 group project.

- Decisions: `docs/decisions.md`
- Shared contracts: `docs/contracts.md`
- Plan: `docs/implementation_Plan.md`
- Tests that were actually run: `docs/test_log.md`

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

The project uses the free Firebase Spark plan, so there is no trusted server. Points, check-ins and pet rewards will be written by the app and limited by `firestore.rules`. Someone with a modified app, or a faked GPS location, could still fake rewards.
