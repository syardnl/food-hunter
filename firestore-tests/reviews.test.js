import assert from 'node:assert/strict';
import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { Bytes, deleteField, serverTimestamp } from 'firebase/firestore';
import { save, seed, startEnvironment } from './helpers.js';

let env, guest, a, b;

before(async () => {
  env = await startEnvironment('reviews');
  guest = env.unauthenticatedContext().firestore();
  a = env.authenticatedContext('a').firestore();
  b = env.authenticatedContext('b').firestore();
});
after(() => env.cleanup());
beforeEach(async () => {
  await env.clearFirestore();
  await seed(env, { 'spots/s': { ownerId: 'x', status: 'ACTIVE' }, 'spots/gone': { ownerId: 'x', status: 'DELETED' } });
});

const KEY = 'community_s';
const now = () => serverTimestamp();
const metaPath = (key = KEY) => `spotMeta/${key}`;
const reviewPath = (uid = 'a', key = KEY) => `spotMeta/${key}/reviews/${uid}`;
const photoPath = (uid = 'a', key = KEY) => `${reviewPath(uid, key)}/photos/main`;
const review = (uid = 'a', changes = {}) => ({
  authorId: uid, rating: 5, comment: 'Sedap', hasPhoto: false, createdAt: now(), updatedAt: now(),
  status: 'PUBLISHED', ...changes,
});
const totals = (ratingSum, ratingCount) => ({ ratingSum, ratingCount, updatedAt: now() });
const newMeta = (sum, count, key = KEY) => ({
  ...totals(sum, count),
  ...(key.startsWith('community_') ? { source: 'COMMUNITY', communityId: key.slice(10) }
    : { source: 'GEOAPIFY', geoapifyPlaceId: decodeURIComponent(key.slice(9)) }),
});
const photo = (uid = 'a', size = 1000) => ({ ownerId: uid, data: Bytes.fromUint8Array(new Uint8Array(size).fill(7)), updatedAt: now() });

/** The first review of a spot, with its totals. */
const first = (db = a, uid = 'a', changes = {}, key = KEY) => {
  const data = review(uid, changes);
  return save(db, { set: { [reviewPath(uid, key)]: data, [metaPath(key)]: newMeta(data.rating, 1, key) } });
};

test('create, edit and delete keep the totals correct', async () => {
  await assertSucceeds(a.doc(reviewPath()).get());
  await assertSucceeds(first());
  await assertSucceeds(save(b, { set: { [reviewPath('b')]: review('b', { rating: 2 }) }, update: { [metaPath()]: totals(7, 2) } }));
  await assertSucceeds(save(a, { update: { [reviewPath()]: { rating: 3, updatedAt: now() }, [metaPath()]: totals(5, 2) } }));
  await assertSucceeds(save(a, { update: { [reviewPath()]: { comment: 'Edited', updatedAt: now() }, [metaPath()]: totals(5, 2) } }));
  await assertSucceeds(save(a, { remove: [reviewPath()], update: { [metaPath()]: totals(2, 1) } }));
  await assertSucceeds(save(b, { remove: [reviewPath('b')], update: { [metaPath()]: totals(0, 0) } }));
  await assertSucceeds(save(a, { set: { [reviewPath()]: review() }, update: { [metaPath()]: totals(5, 1) } }));
  const meta = await guest.doc(metaPath()).get();
  assert.equal(meta.data().ratingSum, 5);
});

test('a review without its totals is refused, and totals without a review too', async () => {
  await assertFails(a.doc(reviewPath()).set(review()));
  await assertFails(a.doc(metaPath()).set(newMeta(5, 1)));
  await assertFails(a.doc(metaPath()).set(newMeta(0, 0)));
  await first();
  await assertFails(a.doc(reviewPath()).update({ rating: 1, updatedAt: now() }));
  await assertFails(a.doc(reviewPath()).delete());
  for (const [sum, count] of [[500, 1], [5, 100], [0, 0], [4, 1]]) {
    await assertFails(a.doc(metaPath()).update(totals(sum, count)));
    await assertFails(b.doc(metaPath()).update(totals(sum, count)));
    await assertFails(guest.doc(metaPath()).update(totals(sum, count)));
  }
  await assertFails(a.doc(metaPath()).delete());
});

test('wrong totals are refused for every kind of change', async () => {
  await assertFails(save(a, { set: { [reviewPath()]: review(), [metaPath()]: newMeta(500, 100) } }));
  await assertFails(save(a, { set: { [reviewPath()]: review('a', { rating: 1 }), [metaPath()]: newMeta(5, 1) } }));
  await first();
  await assertFails(save(b, { set: { [reviewPath('b')]: review('b') }, update: { [metaPath()]: totals(5, 1) } }));
  await assertFails(save(b, { set: { [reviewPath('b')]: review('b') }, update: { [metaPath()]: totals(10, 3) } }));
  await assertFails(save(a, { update: { [reviewPath()]: { rating: 1, updatedAt: now() }, [metaPath()]: totals(5, 1) } }));
  await assertFails(save(a, { remove: [reviewPath()], update: { [metaPath()]: totals(5, 1) } }));
});

test('nobody changes the review of another user', async () => {
  await first();
  await assertFails(save(b, { update: { [reviewPath()]: { rating: 1, updatedAt: now() }, [metaPath()]: totals(1, 1) } }));
  await assertFails(save(b, { remove: [reviewPath()], update: { [metaPath()]: totals(0, 0) } }));
  await assertFails(save(b, { set: { [reviewPath('c')]: review('c') }, update: { [metaPath()]: totals(10, 2) } }));
  await assertFails(first(guest, 'a'));
});

test('invalid reviews are refused', async () => {
  for (const changes of [{ rating: 6 }, { rating: 0 }, { rating: 4.5 }, { comment: 'a'.repeat(501) },
    { checkinBadge: true }, { checkinBadge: false }, { authorId: 'b' }, { status: 'HIDDEN' }, { hasPhoto: true }]) {
    await assertFails(first(a, 'a', changes));
  }
  await assertSucceeds(first(a, 'a', { comment: 'a'.repeat(500) }));
});

test('only existing community spots and well-formed Geoapify keys can be reviewed', async () => {
  await assertSucceeds(first(a, 'a', {}, 'geoapify_51a1f4%2F'));
  await assertSucceeds(first(a, 'a', {}, 'geoapify_51a1f4'));
  for (const key of ['community_gone', 'community_missing', 'geoapify_', 'geoapify_a%2f', 'community_a b']) {
    await assertFails(save(a, { set: { [reviewPath('a', key)]: review(), [metaPath(key)]:
      { ...totals(5, 1), source: key.startsWith('c') ? 'COMMUNITY' : 'GEOAPIFY',
        ...(key.startsWith('c') ? { communityId: key.slice(10) } : { geoapifyPlaceId: key.slice(9) }) } } }));
  }
});

test('nobody adds prices, Halal status or other data to a Geoapify place', async () => {
  const key = 'geoapify_51a1f4';
  for (const extra of [{ appPriceMinSen: 100 }, { halalStatus: 'HALAL' }, { source: 'COMMUNITY' }, { geoapifyPlaceId: 'other' }]) {
    await assertFails(save(a, { set: { [reviewPath('a', key)]: review(), [metaPath(key)]: { ...newMeta(5, 1, key), ...extra } } }));
  }
  await first(a, 'a', {}, key);
  await assertFails(a.doc(metaPath(key)).update({ appPriceMinSen: 100, updatedAt: now() }));
  await assertFails(a.doc(metaPath(key)).update({ halalStatus: 'HALAL', updatedAt: now() }));
  await assertFails(a.doc(metaPath(key)).delete());
});

test('badge set by the system survives an edit but the user cannot change it', async () => {
  await first();
  await env.withSecurityRulesDisabled((c) => c.firestore().doc(reviewPath()).update({ checkinBadge: true }));
  const edit = (changes) => save(a, { update: { [reviewPath()]: { updatedAt: now(), ...changes }, [metaPath()]: totals(5, 1) } });
  await assertSucceeds(edit({ comment: 'Edited' }));
  await assertFails(edit({ checkinBadge: deleteField() }));
  await assertFails(edit({ checkinBadge: false }));
});

test('review photo is saved, replaced and deleted only with its review', async () => {
  const withPhoto = (uid, size) => save(a, { set: { [reviewPath()]: review('a', { hasPhoto: true }),
    [metaPath()]: newMeta(5, 1), [photoPath()]: photo(uid, size) } });
  await assertFails(withPhoto('a', 200001));
  await assertFails(withPhoto('b', 1000));
  await assertSucceeds(withPhoto('a', 200000));
  await assertSucceeds(guest.doc(photoPath()).get());

  await assertFails(a.doc(photoPath()).set(photo()));
  await assertFails(a.doc(photoPath()).delete());
  await assertFails(b.doc(photoPath()).set(photo('b')));
  await assertFails(b.doc(photoPath()).delete());
  const edit = (changes) => ({ [reviewPath()]: { updatedAt: now(), ...changes }, [metaPath()]: totals(5, 1) });
  await assertFails(save(a, { update: edit({ hasPhoto: false }) }));
  await assertSucceeds(save(a, { update: edit({}), set: { [photoPath()]: photo() } }));
  await assertFails(save(a, { remove: [reviewPath()], update: { [metaPath()]: totals(0, 0) } }));
  await assertSucceeds(save(a, { update: edit({ hasPhoto: false }), remove: [photoPath()] }));
  await assertSucceeds(save(a, { update: edit({ hasPhoto: true }), set: { [photoPath()]: photo() } }));
  await assertSucceeds(save(a, { remove: [reviewPath(), photoPath()], update: { [metaPath()]: totals(0, 0) } }));
});
