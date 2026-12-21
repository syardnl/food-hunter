import assert from 'node:assert/strict';
import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { GeoPoint, serverTimestamp, Timestamp } from 'firebase/firestore';
import { save, seed, setClock, startClockEnvironment, startEnvironment } from './helpers.js';
import { DAY, HOUR, MINUTE, plan, read, reward, seedUsers, spot, weekKey } from './rewards.js';

let env, a, b, guest;
const NOW = Date.parse('2026-12-21T12:00:00+08:00'); // Monday
const at = (time) => Timestamp.fromMillis(time);

before(async () => {
  env = await startClockEnvironment('rewards');
  a = env.authenticatedContext('a').firestore();
  b = env.authenticatedContext('b').firestore();
  guest = env.unauthenticatedContext().firestore();
});
after(() => env.cleanup());
beforeEach(async () => {
  await env.clearFirestore();
  await setClock(env, NOW);
  await seedUsers(env, NOW - 10 * HOUR);
  await seed(env, {
    'spots/s1': spot('b', 'Kedai Ali'), 'spots/s2': spot('b', 'Kedai Abu'), 'spots/mine': spot('a', 'Warung Test'),
    'spots/gone': { ...spot('a', 'Gone'), status: 'DELETED' },
  });
});

const user = (writes, changes) => Object.assign(writes.update['users/a'], changes);
const find = (writes, part) => Object.keys(writes.set).find((path) => path.includes(part));
const total = async (uid = 'a') => (await read(env, `users/${uid}`)).totalPoints;
const checkIn = (options, cheat) => reward(env, 'CHECK_IN', { millis: NOW, ...options }, cheat);

/** Every cheat must fail, and afterwards the honest reward must still work. */
async function refuseCheats(action, options, cheats) {
  for (const [name, cheat] of Object.entries(cheats)) {
    await assertFails(reward(env, action, { millis: NOW, ...options }, cheat))
      .catch((e) => { throw new Error(`"${name}" was not refused: ${e.message}`); });
  }
  assert.equal(await total(), 0);
  await assertSucceeds(reward(env, action, { millis: NOW, ...options }));
}

test('the unchanged rules accept a check-in with the real server time', async () => {
  const real = await startEnvironment('rewards-real-time');
  try {
    const millis = Date.now();
    await seedUsers(real, millis - 10 * HOUR);
    await seed(real, { 'spots/s1': spot('b', 'Kedai Ali') });
    const db = real.authenticatedContext('a').firestore();
    const writes = await plan(real, 'CHECK_IN', { millis, time: serverTimestamp() });
    await assertSucceeds(save(db, writes));
    await assertFails(save(db, await plan(real, 'CHECK_IN', { millis, id: 'request-2', time: serverTimestamp() })));
    await assertFails(save(db, await plan(real, 'SNACK', { millis, time: at(millis + 5 * MINUTE) })));
  } finally {
    await real.clearFirestore();
    await real.cleanup();
  }
});

test('false points are refused', () => refuseCheats('CHECK_IN', {}, {
  'total too high': (w) => user(w, { totalPoints: 1000 }),
  'weekly too high': (w) => user(w, { weeklyPoints: 1000 }),
  'monthly too high': (w) => user(w, { monthlyPoints: 1000 }),
  'event worth more, everything consistent': (w) => {
    for (const data of Object.values(w.set)) if (data.points) data.points = 1000;
    user(w, { totalPoints: 1000, weeklyPoints: 1000, monthlyPoints: 1000 });
    Object.assign(w.update['publicProfiles/a'], { totalPoints: 1000, rankKey: 'LEGEND' });
  },
  'only the user document': (w) => { w.set = {}; delete w.update['publicProfiles/a']; },
  'no event': (w) => delete w.set[find(w, 'pointEvents')],
  'no cooldown': (w) => delete w.set[find(w, 'checkins/')],
  'no history': (w) => delete w.set[find(w, 'checkinHistory')],
  'event without points for the user': (w) => delete w.update['users/a'],
  'event for another action': (w) => { w.set[find(w, 'pointEvents')].action = 'LOGIN'; },
  'event with an extra field': (w) => { w.set[find(w, 'pointEvents')].extra = 1; },
  'event ID of another kind': (w) => {
    const old = find(w, 'pointEvents');
    w.set['pointEvents/free'] = w.set[old];
    delete w.set[old];
    user(w, { lastEventId: 'free' });
  },
  'streak too high': (w) => user(w, { currentStreak: 50 }),
  'streak date of tomorrow': (w) => user(w, { lastActiveLocalDate: '2026-12-22' }),
  'another field': (w) => user(w, { createdAt: at(NOW) }),
  'old time': (w) => user(w, { updatedAt: at(NOW - 1) }),
}));

test('leaderboards and public profile always equal the points of the user', async () => {
  await refuseCheats('CHECK_IN', {}, {
    'all-time entry too high': (w) => { w.set['leaderboards/all/entries/a'].points = 999; },
    'week entry too high': (w) => { w.set[find(w, 'week_')].points = 999; },
    'month entry too high': (w) => { w.set[find(w, 'month_')].points = 999; },
    'no all-time entry': (w) => delete w.set['leaderboards/all/entries/a'],
    'no week entry': (w) => delete w.set[find(w, 'week_')],
    'no month entry': (w) => delete w.set[find(w, 'month_')],
    'no public profile': (w) => delete w.update['publicProfiles/a'],
    'false rank': (w) => { w.update['publicProfiles/a'].rankKey = 'LEGEND'; },
    'false name': (w) => { w.set['leaderboards/all/entries/a'].displayName = 'Admin'; },
    'points in an old week': (w) => {
      const week = weekKey(NOW - 7 * DAY);
      w.set[`leaderboards/${week}/entries/a`] = w.set[find(w, 'week_')];
      user(w, { weekKey: week });
      w.set[find(w, 'pointEvents')].weekKey = week;
    },
  });
  const entry = { displayName: 'Hunter A', avatarKey: null, points: 10, updatedAt: at(NOW) };
  await assertSucceeds(a.doc('leaderboards/all/entries/a').set(entry));
  await assertFails(a.doc('leaderboards/all/entries/a').set({ ...entry, points: 11 }));
  await assertFails(a.doc('leaderboards/week_2026-W40/entries/a').set(entry));
  await assertFails(a.doc('leaderboards/all/entries/a').delete());
  await assertFails(a.doc('publicProfiles/a').update({ totalPoints: 11 }));
});

test('false pet stats are refused', () => refuseCheats('CHECK_IN', {}, {
  // After 10 hours the pet has 50, 70 and 80, so a check-in gives 100, 80 and 90.
  'too much energy': (w) => { w.update['users/a'].pet.energyAtUpdate = 100; },
  'too much happiness': (w) => { w.update['users/a'].pet.happinessAtUpdate = 100; },
  'more than 100': (w) => { w.update['users/a'].pet.fullnessAtUpdate = 101; },
  'less than 0': (w) => { w.update['users/a'].pet.energyAtUpdate = -1; },
  'free snack': (w) => { w.update['users/a'].pet.lastSnackDate = '2026-12-20'; },
  'old stats time': (w) => { w.update['users/a'].pet.statsUpdatedAt = at(NOW - HOUR); },
  'extra field': (w) => { w.update['users/a'].pet.level = 9; },
}));

test('false check-ins are refused', async () => {
  await refuseCheats('CHECK_IN', {}, {
    'too far away': (w) => { w.set[find(w, 'checkinHistory')].distanceMetres = 100.5; },
    'by QR': (w) => { w.set[find(w, 'checkinHistory')].method = 'QR'; },
    'another spot in the cooldown': (w) => {
      w.set['checkins/a/spots/community_s2'] = w.set[find(w, 'checkins/')];
      delete w.set['checkins/a/spots/community_s1'];
    },
    'cooldown in the past': (w) => { w.set[find(w, 'checkins/')].lastCheckinAt = at(NOW - DAY); },
    'another spot in the history': (w) => { w.set[find(w, 'checkinHistory')].spotKey = 'community_s2'; },
  });
  for (const spotKey of ['community_gone', 'community_missing', 'geoapify_a%2f', 'other_1']) {
    await assertFails(checkIn({ spotKey, id: 'request-9' }));
  }
});

test('the same spot counts again after 24 hours, other spots at once', async () => {
  await assertSucceeds(checkIn());
  await assertFails(checkIn()); // The same request again.
  await assertFails(checkIn({ id: 'request-2' }));
  await assertFails(checkIn({ id: 'request-2', millis: NOW + HOUR }));
  await assertSucceeds(checkIn({ id: 'request-3', spotKey: 'community_s2', millis: NOW + HOUR }));
  await assertSucceeds(checkIn({ id: 'request-4', spotKey: 'geoapify_51a1f4', millis: NOW + HOUR }));
  await assertFails(checkIn({ id: 'request-5', millis: NOW + DAY - 1000 }));
  await assertFails(checkIn({ millis: NOW + DAY + MINUTE })); // The old ID stays used.
  await assertSucceeds(checkIn({ id: 'request-5', millis: NOW + DAY + MINUTE }));
  assert.equal(await total(), 40);
  assert.equal((await read(env, 'users/a')).currentStreak, 2);
  await assertSucceeds(checkIn({ uid: 'b' })); // Every user has their own cooldown.
});

test('of two check-ins at the same moment only one counts', async () => {
  const [one, two] = [await plan(env, 'CHECK_IN', { millis: NOW }), await plan(env, 'CHECK_IN', { millis: NOW, id: 'request-2' })];
  const results = await Promise.allSettled([save(a, one), save(a, two)]);
  assert.deepEqual(results.map((r) => r.status).sort(), ['fulfilled', 'rejected']);
  assert.equal(await total(), 10);
});

test('two rewards cannot share one transaction', async () => {
  await assertFails(checkIn({}, (w) => {
    w.set['pointEvents/checkin_a_request-2'] = { ...w.set[find(w, 'pointEvents')], spotKey: 'community_s2' };
    w.set['checkins/a/spots/community_s2'] = { lastCheckinAt: at(NOW), lastCheckinEventId: 'checkin_a_request-2' };
    w.set['users/a/checkinHistory/checkin_a_request-2'] = { ...w.set[find(w, 'checkinHistory')], spotKey: 'community_s2' };
  }));
});

test('nobody can reset or change a reward', async () => {
  await checkIn();
  const event = 'pointEvents/checkin_a_request-1';
  for (const path of [event, 'checkins/a/spots/community_s1', 'users/a/checkinHistory/checkin_a_request-1']) {
    await assertFails(a.doc(path).delete());
    await assertFails(b.doc(path).delete());
  }
  await assertFails(a.doc(event).update({ points: 20 }));
  await assertFails(a.doc('checkins/a/spots/community_s1').update({ lastCheckinAt: at(NOW - 2 * DAY) }));
  await assertFails(a.doc('users/a').update({ totalPoints: 0, updatedAt: at(NOW) }));
  await assertFails(a.doc('users/a').delete());
});

test('nobody writes or reads the rewards of another user', async () => {
  await assertFails(checkIn({ db: b }));
  await assertFails(checkIn({ db: guest }));
  await assertFails(reward(env, 'SNACK', { millis: NOW, db: b }));
  await assertFails(reward(env, 'TAP', { millis: NOW, db: b }));
  // B's own check-in cannot be used to pay A, or the other way round.
  await assertFails(checkIn({}, (w) => { w.set[find(w, 'pointEvents')].uid = 'b'; }));
  await checkIn();
  await reward(env, 'NEW_SPOT', { millis: NOW, spotKey: 'community_mine' });
  for (const path of ['pointEvents/checkin_a_request-1', 'spotRewards/a', 'checkins/a/spots/community_s1',
    'users/a/checkinHistory/checkin_a_request-1']) {
    await assertSucceeds(a.doc(path).get());
    await assertFails(b.doc(path).get());
    await assertFails(guest.doc(path).get());
  }
  await assertFails(a.collection('pointEvents').get());
  await assertSucceeds(a.doc('pointEvents/not-there').get());
  assert.equal(await total('b'), 0);
});

test('only the first review of a spot gives points', async () => {
  const review = 'spotMeta/community_s1/reviews/a';
  const claim = (options, cheat) => reward(env, 'REVIEW', { millis: NOW, ...options }, cheat);
  await assertFails(claim()); // There is no review.
  await seed(env, { [review]: { authorId: 'a', rating: 5, status: 'PUBLISHED' } });
  await assertFails(claim({}, (w) => user(w, { currentStreak: 1 })));
  await assertFails(claim({}, (w) => {
    w.set['pointEvents/review_a_again'] = w.set[find(w, 'pointEvents')];
    delete w.set['pointEvents/review_a_community_s1'];
    user(w, { lastEventId: 'review_a_again' });
  }));
  await assertSucceeds(claim());
  await assertFails(claim());
  // Deleted and written again.
  await env.withSecurityRulesDisabled((c) => c.firestore().doc(review).delete());
  await assertFails(claim({ millis: NOW + 2 * DAY }));
  await seed(env, { [review]: { authorId: 'a', rating: 1, status: 'PUBLISHED' } });
  await assertFails(claim({ millis: NOW + 2 * DAY }));
  assert.equal(await total(), 5);
});

test('the badge needs an own check-in at the same spot', async () => {
  for (const uid of ['a', 'b']) {
    await seed(env, { [`spotMeta/community_s1/reviews/${uid}`]: { authorId: uid, rating: 5, status: 'PUBLISHED' },
      [`spotMeta/community_s2/reviews/${uid}`]: { authorId: uid, rating: 5, status: 'PUBLISHED' } });
  }
  const badge = (db, uid, key, changes = {}) => db.doc(`spotMeta/${key}/reviews/${uid}`).update({ checkinBadge: true, ...changes });
  await assertFails(badge(a, 'a', 'community_s1'));
  await checkIn();
  await assertFails(badge(a, 'a', 'community_s2'));
  await assertFails(badge(b, 'b', 'community_s1'));
  await assertFails(badge(a, 'b', 'community_s1'));
  await assertFails(badge(a, 'a', 'community_s1', { rating: 1 }));
  await assertSucceeds(badge(a, 'a', 'community_s1'));
  await assertFails(a.doc('spotMeta/community_s1/reviews/a').update({ checkinBadge: false }));
});

const claimSpot = (id, options, cheat) => reward(env, 'NEW_SPOT', { millis: NOW, spotKey: `community_${id}`, ...options }, cheat);

test('a new spot gives points once, to its owner', async () => {
  await assertFails(claimSpot('s1')); // Owned by B.
  await assertFails(claimSpot('gone'));
  await assertFails(claimSpot('missing'));
  await assertFails(claimSpot('mine', {}, (w) => { w.set['spotRewards/a'].names = {}; }));
  await assertFails(claimSpot('mine', {}, (w) => { w.set['spotRewards/a'].names = { other: spot('a', 'x').location }; }));
  await assertFails(claimSpot('mine', {}, (w) => { w.set['spotRewards/a'].last1 = at(NOW - DAY); }));
  await assertFails(claimSpot('mine', {}, (w) => delete w.set['spotRewards/a']));
  await assertSucceeds(claimSpot('mine'));
  await assertFails(claimSpot('mine'));
  await assertFails(claimSpot('mine', { millis: NOW + 2 * DAY }));
  await assertFails(a.doc('spotRewards/a').delete());
  await assertFails(a.doc('spotRewards/a').update({ names: {} }));
  assert.equal(await total(), 20);
});

test('deleting a spot and adding it again gives nothing', async () => {
  await claimSpot('mine');
  await seed(env, {
    'spots/mine': { ...spot('a', 'Warung Test'), status: 'DELETED' },
    'spots/again': spot('a', 'warung  test!', new GeoPoint(3.0699, 101.5037)), // 22 m away
    'spots/branch': spot('a', 'Warung Test', new GeoPoint(3.0797, 101.5037)), // 1.1 km away
  });
  await assertFails(claimSpot('again'));
  await assertFails(claimSpot('again', { millis: NOW + 2 * DAY }));
  await assertSucceeds(claimSpot('branch'));
});

test('renaming a rewarded spot gives nothing', async () => {
  await claimSpot('mine');
  await seed(env, { 'spots/mine': spot('a', 'Another name') });
  await assertFails(claimSpot('mine'));
});

test('at most five new spots in 24 hours give points', async () => {
  for (let i = 1; i <= 7; i++) await seed(env, { [`spots/n${i}`]: spot('a', i === 7 ? '面包店' : `Spot ${i}`) });
  for (let i = 1; i <= 5; i++) await assertSucceeds(claimSpot(`n${i}`, { millis: NOW + i * MINUTE }));
  await assertFails(claimSpot('n6', { millis: NOW + 6 * MINUTE }));
  await assertFails(claimSpot('n6', { millis: NOW + 6 * MINUTE }, (w) => { w.set['spotRewards/a'].last5 = null; }));
  await assertFails(claimSpot('n6', { millis: NOW + DAY }));
  await assertSucceeds(claimSpot('n6', { millis: NOW + DAY + MINUTE }));
  await assertFails(claimSpot('n7', { millis: NOW + DAY + MINUTE }));
  await assertSucceeds(claimSpot('n7', { millis: NOW + DAY + 2 * MINUTE }));
  assert.equal(await total(), 140);
  assert.equal((await read(env, 'publicProfiles/a')).rankKey, 'PRO_HUNTER');
});

test('one snack per Malaysian day, without points', async () => {
  const snack = (time, cheat) => reward(env, 'SNACK', { millis: Date.parse(time) }, cheat);
  await assertFails(snack('2026-12-21T23:59:00+08:00', (w) => user(w, { totalPoints: 10 })));
  await assertFails(snack('2026-12-21T23:59:00+08:00', (w) => { w.update['users/a'].pet.energyAtUpdate = 100; }));
  await assertSucceeds(snack('2026-12-21T23:59:00+08:00'));
  await assertFails(snack('2026-12-21T23:59:30+08:00'));
  await assertFails(snack('2026-12-21T23:59:30+08:00', (w) => { w.update['users/a'].pet.lastSnackDate = '2026-12-22'; }));
  await assertSucceeds(snack('2026-12-22T00:01:00+08:00'));
  assert.equal(await total(), 0);
});

test('petting works once per 60 minutes, without points', async () => {
  const tap = (minutes, cheat) => reward(env, 'TAP', { millis: NOW + minutes * MINUTE }, cheat);
  await assertFails(tap(0, (w) => user(w, { totalPoints: 5 })));
  await assertFails(tap(0, (w) => { w.update['users/a'].pet.lastFedAt = at(NOW); }));
  await assertSucceeds(tap(0));
  await assertFails(tap(10));
  await assertFails(tap(59));
  await assertSucceeds(tap(60));
  assert.equal(await total(), 0);
});

test('rank follows the total', async () => {
  await env.withSecurityRulesDisabled((c) => c.firestore().doc('users/a').update({ totalPoints: 95 }));
  await assertFails(checkIn({}, (w) => { w.update['publicProfiles/a'].rankKey = 'HUNTER'; }));
  await assertSucceeds(checkIn());
  await env.withSecurityRulesDisabled((c) => c.firestore().doc('users/a').update({ totalPoints: 495 }));
  await assertSucceeds(checkIn({ spotKey: 'community_s2', id: 'request-2' }));
  assert.equal((await read(env, 'publicProfiles/a')).rankKey, 'LEGEND');
});
