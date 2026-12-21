import assert from 'node:assert/strict';
import { after, before, test } from 'node:test';
import { seed, startEnvironment } from './helpers.js';

let env, guest;

before(async () => {
  env = await startEnvironment('leaderboard-query');
  guest = env.unauthenticatedContext().firestore();
  await env.clearFirestore();
  // 60 test users. Users 10 and 11 have equal points, and so have 30 and 31.
  const entries = {};
  for (let i = 1; i <= 60; i++) {
    const points = 1000 - 10 * (i === 11 || i === 31 ? i - 1 : i);
    entries[`leaderboards/week_2026-W52/entries/test${String(i).padStart(2, '0')}`] = { displayName: `Test ${i}`, points };
  }
  entries['leaderboards/week_2026-W51/entries/old'] = { displayName: 'Old', points: 9999 };
  await seed(env, entries);
});
after(() => env.cleanup());

test('top 50 of one period, ties always in the same order', async () => {
  const load = async () => (await guest.collection('leaderboards/week_2026-W52/entries')
    .orderBy('points', 'desc').limit(50).get()).docs;
  const docs = await load();
  assert.equal(docs.length, 50);
  assert.deepEqual(docs.slice(0, 3).map((d) => d.id), ['test01', 'test02', 'test03']);
  assert.deepEqual(docs.slice(9, 11).map((d) => d.id), ['test11', 'test10']);
  assert.deepEqual(docs.slice(29, 31).map((d) => d.id), ['test31', 'test30']);
  assert.deepEqual((await load()).map((d) => d.id), docs.map((d) => d.id));
});
