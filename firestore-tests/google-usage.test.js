import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { seed, startEnvironment } from './helpers.js';

let env;
before(async () => { env = await startEnvironment('google-usage'); });
beforeEach(() => env.clearFirestore());
after(() => env.cleanup());

const guest = () => env.unauthenticatedContext().firestore();

test('guests and users can read and take small blocks', async () => {
  await assertSucceeds(guest().doc('googleUsage/2026-12').set({ nearby: 10 }));
  await assertSucceeds(guest().doc('googleUsage/2026-12').update({ nearby: 20, photo: 10 }));
  await assertSucceeds(env.authenticatedContext('a').firestore().doc('googleUsage/2026-12').get());
});

test('a count can never pass its monthly limit', async () => {
  await seed(env, { 'googleUsage/2026-12': { nearby: 4495, photo: 895 } });
  await assertSucceeds(guest().doc('googleUsage/2026-12').update({ nearby: 4500 }));
  await assertFails(guest().doc('googleUsage/2026-12').update({ nearby: 4501 }));
  await assertFails(guest().doc('googleUsage/2026-12').update({ photo: 901 }));
});

test('counts cannot go down, jump, change type or gain other fields', async () => {
  await seed(env, { 'googleUsage/2026-12': { text: 50 } });
  await assertFails(guest().doc('googleUsage/2026-12').update({ text: 0 }));
  await assertFails(guest().doc('googleUsage/2026-12').update({ text: 61 }));
  await assertFails(guest().doc('googleUsage/2026-12').update({ text: '60' }));
  await assertFails(guest().doc('googleUsage/2026-12').update({ other: 1 }));
  await assertFails(guest().doc('googleUsage/2026-12').delete());
});

test('only month documents exist', async () => {
  await assertFails(guest().doc('googleUsage/all').set({ nearby: 1 }));
  await assertFails(guest().doc('googleUsage/2026-13').set({ nearby: 1 }));
});
