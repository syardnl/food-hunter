// Replays what the app's own RewardPlan.java writes (see RewardPlanTest) against the rules.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { after, before, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { GeoPoint, Timestamp } from 'firebase/firestore';
import { save, seed, setClock, startClockEnvironment } from './helpers.js';
import { read, seedUsers, spot } from './rewards.js';

const story = JSON.parse(readFileSync(new URL('./reward-writes.json', import.meta.url), 'utf8'));
let env, a;

before(async () => {
  env = await startClockEnvironment('reward-writes');
  a = env.authenticatedContext('a').firestore();
  await env.clearFirestore();
  await seedUsers(env, Date.parse('2026-12-20T13:50:00+08:00'));
  await seed(env, {
    'spots/s1': spot('b', 'Kedai Ali'), 'spots/s2': spot('a', 'Warung Test'),
    'spotMeta/community_s1/reviews/a': { authorId: 'a', rating: 5, status: 'PUBLISHED' },
  });
});
after(() => env.cleanup());

function decode(value, now) {
  if (value === null || typeof value !== 'object') return value;
  if (value.$now) return now;
  if ('$time' in value) return Timestamp.fromMillis(value.$time);
  if ('$latitude' in value) return new GeoPoint(value.$latitude, value.$longitude);
  return Object.fromEntries(Object.entries(value).map(([k, v]) => [k, decode(v, now)]));
}

test('every reward that the app writes is accepted once and refused the second time', async () => {
  for (const { name, now, writes } of story) {
    const play = async (millis) => {
      await setClock(env, millis);
      const batch = { set: {}, update: {} };
      for (const { path, update, fields } of writes) {
        batch[update ? 'update' : 'set'][path] = decode(fields, Timestamp.fromMillis(millis));
      }
      return save(a, batch);
    };
    await assertSucceeds(play(now)).catch((e) => { throw new Error(`${name}: ${e.message}`); });
    await assertFails(play(now + 1000)).catch((e) => { throw new Error(`${name} again: ${e.message}`); });
  }
});

test('Sunday 23:50 and Monday 00:10 are different weeks of the same month', async () => {
  const points = async (period) => (await read(env, `leaderboards/${period}/entries/a`))?.points;
  assert.equal(await points('week_2026-W51'), 10);
  assert.equal(await points('week_2026-W52'), 45);
  assert.equal(await points('week_2026-W53'), 10);
  assert.equal(await points('month_2026-12'), 55);
  assert.equal(await points('month_2027-01'), 10);
  assert.equal(await points('all'), 65);
  assert.equal((await read(env, 'publicProfiles/a')).totalPoints, 65);
  assert.equal((await read(env, 'spotMeta/community_s1/reviews/a')).checkinBadge, true);
});
