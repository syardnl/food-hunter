import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { serverTimestamp, Timestamp } from 'firebase/firestore';
import { seed, startEnvironment, startingProfile } from './helpers.js';

let env, userA, userB, guest;

before(async () => {
  env = await startEnvironment('profile-create');
  userA = env.authenticatedContext('a').firestore();
  userB = env.authenticatedContext('b').firestore();
  guest = env.unauthenticatedContext().firestore();
});
after(() => env.cleanup());
beforeEach(() => env.clearFirestore());

/** Creates the profile of user "a" as the app does, with optional changes. */
function create({ db = userA, user = {}, pet = {}, preferences = {}, publicProfile = {}, name } = {}) {
  const start = startingProfile(serverTimestamp(), name);
  return db.runTransaction(async (transaction) => {
    transaction.set(db.doc('users/a'), {
      ...start.user, ...user,
      pet: { ...start.user.pet, ...pet },
      preferences: { ...start.user.preferences, ...preferences },
    });
    transaction.set(db.doc('publicProfiles/a'), { ...start.publicProfile, ...publicProfile });
  });
}

test('new user creates both documents with the starting values', () => assertSucceeds(create()));

test('app transaction works: read first, then create', () => assertSucceeds(
  userA.runTransaction(async (transaction) => {
    const start = startingProfile(serverTimestamp());
    if (!(await transaction.get(userA.doc('users/a'))).exists) {
      transaction.set(userA.doc('users/a'), start.user);
      transaction.set(userA.doc('publicProfiles/a'), start.publicProfile);
    }
  })));

test('any other starting value is denied', async () => {
  const invalid = [
    { user: { totalPoints: 1 } }, { user: { weeklyPoints: 1 } }, { user: { monthlyPoints: 1 } },
    { user: { currentStreak: 1 } }, { user: { weekKey: 'week_2026-W52' } },
    { user: { lastActiveLocalDate: '2026-12-21' } }, { user: { extra: 1 } },
    { user: { createdAt: Timestamp.fromMillis(0) } },
    { pet: { fullnessAtUpdate: 101 } }, { pet: { energyAtUpdate: 99 } }, { pet: { happinessAtUpdate: 0 } },
    { pet: { lastFedAt: Timestamp.fromMillis(4102444800000) } }, { pet: { extra: 1 } },
    { preferences: { petReminder: true } },
    { publicProfile: { totalPoints: 500 } }, { publicProfile: { rankKey: 'LEGEND' } },
    { publicProfile: { displayName: 'Other name' } }, { publicProfile: { extra: 1 } },
    { name: 'a' }, { name: 'a'.repeat(41) }, { name: '   ' }, { name: 5 },
  ];
  for (const change of invalid) {
    await assertFails(create(change)).catch((e) => {
      throw new Error(JSON.stringify(change), { cause: e });
    });
  }
});

test('one document without the other is denied', async () => {
  const start = startingProfile(serverTimestamp());
  await assertFails(userA.doc('users/a').set(start.user));
  await assertFails(userA.doc('publicProfiles/a').set(start.publicProfile));
});

test('nobody creates a profile for somebody else', async () => {
  await assertFails(create({ db: userB }));
  await assertFails(create({ db: guest }));
});

test('an existing profile cannot be created again, reset or deleted', async () => {
  const start = startingProfile(Timestamp.now());
  await seed(env, {
    'users/a': { ...start.user, totalPoints: 120 },
    'publicProfiles/a': { ...start.publicProfile, totalPoints: 120 },
  });
  await assertFails(create());
  await assertFails(userA.doc('users/a').delete());
  await assertFails(userA.doc('publicProfiles/a').delete());
});
