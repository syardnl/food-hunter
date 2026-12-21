import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { serverTimestamp, Timestamp } from 'firebase/firestore';
import { seed, startEnvironment, startingProfile } from './helpers.js';

let env, guest, userA, userB;

before(async () => {
  env = await startEnvironment('access');
  guest = env.unauthenticatedContext().firestore();
  userA = env.authenticatedContext('a').firestore();
  userB = env.authenticatedContext('b').firestore();
});
after(() => env.cleanup());

beforeEach(async () => {
  await env.clearFirestore();
  const { user, publicProfile } = startingProfile(Timestamp.now());
  await seed(env, {
    'users/a': user,
    'publicProfiles/a': publicProfile,
    'users/a/favourites/community_1': { spotKey: 'community_1' },
    'users/a/devices/d': { fcmToken: 't' },
    'users/a/notifications/n': { title: 't' },
    'users/a/checkinHistory/e': { spotKey: 'community_1' },
    'checkins/a/spots/community_1': { lastCheckinEventId: 'e' },
    'spotRewards/a': { lastEventId: 'e' },
    'pointEvents/e': { uid: 'a', points: 10 },
    'leaderboards/all/entries/a': { points: 10 },
    'spots/active': { status: 'ACTIVE', name: 'A' },
    'spots/deleted': { status: 'DELETED', name: 'D' },
    'spotMeta/community_1': { ratingSum: 5 },
    'spotMeta/community_1/reviews/a': { status: 'PUBLISHED' },
    'spotMeta/community_1/reviews/b': { status: 'HIDDEN' },
  });
});

test('guest reads public data', async () => {
  await assertSucceeds(guest.doc('spots/active').get());
  await assertSucceeds(guest.collection('spots').where('status', '==', 'ACTIVE').get());
  await assertSucceeds(guest.doc('spotMeta/community_1').get());
  await assertSucceeds(guest.doc('spotMeta/community_1/reviews/a').get());
  await assertSucceeds(guest.collection('spotMeta/community_1/reviews').where('status', '==', 'PUBLISHED').get());
  await assertSucceeds(guest.doc('publicProfiles/a').get());
  await assertSucceeds(guest.collection('leaderboards/all/entries').get());
});

test('guest cannot read a deleted spot or list spots without the status filter', async () => {
  await assertFails(guest.doc('spots/deleted').get());
  await assertFails(guest.collection('spots').get());
});

test('unpublished review is not readable', () =>
  assertFails(guest.doc('spotMeta/community_1/reviews/b').get()));

test('private data is readable by its owner only', async () => {
  const paths = ['users/a', 'users/a/favourites/community_1', 'users/a/devices/d',
    'users/a/notifications/n', 'users/a/checkinHistory/e', 'checkins/a/spots/community_1',
    'spotRewards/a', 'pointEvents/e'];
  for (const path of paths) {
    await assertSucceeds(userA.doc(path).get());
    await assertFails(userB.doc(path).get());
    await assertFails(guest.doc(path).get());
  }
  await assertFails(userA.collection('users').get());
});

test('owner manages favourites, devices and notifications; others cannot', async () => {
  for (const path of ['favourites/x', 'devices/x', 'notifications/x']) {
    await assertFails(userB.doc(`users/a/${path}`).set({ v: 1 }));
    await assertFails(guest.doc(`users/a/${path}`).set({ v: 1 }));
    await assertSucceeds(userA.doc(`users/a/${path}`).set({ v: 1 }));
    await assertSucceeds(userA.doc(`users/a/${path}`).delete());
  }
});

test('owner changes preferences', () => assertSucceeds(userA.doc('users/a').update({
  preferences: { petReminder: true, nearbyFavouriteAlert: false, reviewAlert: false },
  updatedAt: serverTimestamp(),
})));

test('queries of the review alert are allowed', async () => {
  await assertSucceeds(userA.collection('spots').where('ownerId', '==', 'a')
    .where('status', '==', 'ACTIVE').limit(30).get());
  await assertSucceeds(userA.collection('spotMeta')
    .where('__name__', 'in', ['community_1']).get());
  await assertSucceeds(userA.collection('spotMeta/community_1/reviews')
    .where('status', '==', 'PUBLISHED').get());
});

test('one reminder switch can be saved alone', async () => {
  await assertSucceeds(userA.doc('users/a').update({
    'preferences.reviewAlert': true, updatedAt: serverTimestamp(),
  }));
  await assertFails(userB.doc('users/a').update({
    'preferences.reviewAlert': false, updatedAt: serverTimestamp(),
  }));
  await assertFails(userA.doc('users/a').update({
    'preferences.reviewAlert': true, 'pet.fullnessAtUpdate': 50, updatedAt: serverTimestamp(),
  }));
});

test('name changes only when both profiles change together', async () => {
  await assertFails(userA.doc('users/a').update({ displayName: 'New name', updatedAt: serverTimestamp() }));
  await assertFails(userA.doc('publicProfiles/a').update({ displayName: 'New name' }));
  const batch = userA.batch();
  batch.update(userA.doc('users/a'), { displayName: 'New name', updatedAt: serverTimestamp() });
  batch.update(userA.doc('publicProfiles/a'), { displayName: 'New name' });
  await assertSucceeds(batch.commit());
});

test('owner cannot change points, streak or pet', async () => {
  const changes = [{ totalPoints: 1000 }, { weeklyPoints: 5 }, { monthlyPoints: 5 }, { currentStreak: 9 },
    { weekKey: 'week_2026-W52' }, { lastActiveLocalDate: '2026-12-21' },
    { 'pet.fullnessAtUpdate': 50 }, { 'pet.lastFedAt': serverTimestamp() }, { createdAt: serverTimestamp() },
    { extra: 1 }];
  for (const change of changes) {
    await assertFails(userA.doc('users/a').update({ ...change, updatedAt: serverTimestamp() }));
  }
  await assertFails(userA.doc('publicProfiles/a').update({ totalPoints: 1000 }));
  await assertFails(userA.doc('publicProfiles/a').update({ rankKey: 'LEGEND' }));
});

test('nobody writes reward records', async () => {
  for (const path of ['leaderboards/all/entries/a', 'checkins/a/spots/community_1',
    'users/a/checkinHistory/new', 'pointEvents/new', 'spotRewards/a', 'spotMeta/community_1']) {
    await assertFails(userA.doc(path).set({ points: 999 }));
  }
});

test('user B cannot edit or delete the profile of user A', async () => {
  await assertFails(userB.doc('users/a').update({ displayName: 'Hacked', updatedAt: serverTimestamp() }));
  await assertFails(userB.doc('users/a').delete());
  await assertFails(userB.doc('publicProfiles/a').delete());
});
