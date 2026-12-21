import { readFileSync } from 'node:fs';
import { initializeTestEnvironment } from '@firebase/rules-unit-testing';

const rules = readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8');

/** Each test file uses its own project, so files can run at the same time. */
export function startEnvironment(name) {
  return initializeTestEnvironment({
    projectId: `demo-${name}`,
    firestore: { rules, host: '127.0.0.1', port: 8080 },
  });
}

/** Writes documents directly, without checking the rules. */
export function seed(env, documents) {
  return env.withSecurityRulesDisabled(async (context) => {
    for (const [path, data] of Object.entries(documents)) {
      await context.firestore().doc(path).set(data);
    }
  });
}

/** Writes several documents at once, like the app's transactions do. */
export function save(db, { set = {}, update = {}, remove = [] }) {
  const batch = db.batch();
  for (const [path, data] of Object.entries(set)) batch.set(db.doc(path), data);
  for (const [path, data] of Object.entries(update)) batch.update(db.doc(path), data);
  for (const path of remove) batch.delete(db.doc(path));
  return batch.commit();
}

/** The two documents a new user starts with (docs/contracts.md section 2). */
export function startingProfile(time, displayName = 'Hunter A') {
  return {
    user: {
      displayName, avatarKey: null, createdAt: time, updatedAt: time,
      totalPoints: 0, weekKey: null, weeklyPoints: 0, monthKey: null, monthlyPoints: 0,
      lastActiveLocalDate: null, currentStreak: 0,
      pet: {
        fullnessAtUpdate: 100, energyAtUpdate: 100, happinessAtUpdate: 100,
        statsUpdatedAt: time, lastFedAt: time, lastSnackDate: null, lastPetAt: null,
      },
      preferences: { petReminder: false, nearbyFavouriteAlert: false, reviewAlert: false },
    },
    publicProfile: { displayName, avatarKey: null, totalPoints: 0, rankKey: 'HUNTER' },
  };
}
