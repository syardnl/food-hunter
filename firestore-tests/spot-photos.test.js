import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { Bytes, GeoPoint, serverTimestamp } from 'firebase/firestore';
import { startEnvironment } from './helpers.js';

let env, guest, owner, other;

before(async () => {
  env = await startEnvironment('spot-photos');
  guest = env.unauthenticatedContext().firestore();
  owner = env.authenticatedContext('owner').firestore();
  other = env.authenticatedContext('other').firestore();
});
after(() => env.cleanup());
beforeEach(() => env.clearFirestore());

const SPOT = 'spots/s';
const PHOTO = 'spots/s/photos/main';
const bytes = (size) => Bytes.fromUint8Array(new Uint8Array(size).fill(7));
const photo = (changes = {}) => ({ ownerId: 'owner', data: bytes(1000), updatedAt: serverTimestamp(), ...changes });
const spot = (changes = {}) => ({
  ownerId: 'owner', name: 'Warung Test', location: new GeoPoint(3.07, 101.5), halalStatus: 'UNKNOWN',
  hasPhoto: true, createdAt: serverTimestamp(), updatedAt: serverTimestamp(), status: 'ACTIVE', ...changes,
});
const edit = (changes) => ({ updatedAt: serverTimestamp(), ...changes });

/** Writes several documents at once. A value of null deletes the document. */
function save(db, { set = {}, update = {}, remove = [] }) {
  const batch = db.batch();
  for (const [path, data] of Object.entries(set)) batch.set(db.doc(path), data);
  for (const [path, data] of Object.entries(update)) batch.update(db.doc(path), data);
  for (const path of remove) batch.delete(db.doc(path));
  return batch.commit();
}
const publish = (db = owner, spotChanges, photoChanges) =>
  save(db, { set: { [SPOT]: spot(spotChanges), [PHOTO]: photo(photoChanges) } });

test('spot and photo are saved together and everyone can see them', async () => {
  await assertSucceeds(guest.doc(SPOT).get());
  await assertSucceeds(publish());
  await assertSucceeds(guest.doc(PHOTO).get());
  await assertSucceeds(other.doc(PHOTO).get());
});

test('neither half can be saved alone', async () => {
  await assertFails(owner.doc(SPOT).set(spot()));
  await assertFails(owner.doc(PHOTO).set(photo()));
  await assertFails(publish(owner, { hasPhoto: false }));
  await assertSucceeds(owner.doc(SPOT).set(spot({ hasPhoto: false })));
  await assertFails(owner.doc(PHOTO).set(photo()));
  await assertFails(owner.doc(SPOT).update(edit({ hasPhoto: true })));
  await assertSucceeds(save(owner, { set: { [PHOTO]: photo() }, update: { [SPOT]: edit({ hasPhoto: true }) } }));
});

test('photos must be bytes of at most 200,000 bytes, without other fields', async () => {
  await assertSucceeds(publish(owner, {}, { data: bytes(200000) }));
  await env.clearFirestore();
  for (const changes of [{ data: bytes(200001) }, { data: bytes(0) }, { data: 'text' }, { ownerId: 'other' },
    { updatedAt: new Date(0) }, { extra: 1 }]) {
    await assertFails(publish(owner, {}, changes));
  }
});

test('only the owner replaces or removes the photo, together with the spot', async () => {
  await publish();
  const replace = (db, uid) => save(db, { set: { [PHOTO]: photo({ ownerId: uid }) }, update: { [SPOT]: edit({}) } });
  const remove = (db) => save(db, { update: { [SPOT]: edit({ hasPhoto: false }) }, remove: [PHOTO] });
  await assertFails(replace(other, 'other'));
  await assertFails(replace(guest, 'owner'));
  await assertFails(remove(other));
  await assertFails(other.doc(PHOTO).set(photo({ ownerId: 'other' })));
  await assertFails(owner.doc(PHOTO).set(photo()));
  await assertFails(owner.doc(PHOTO).delete());
  await assertFails(owner.doc(SPOT).update(edit({ hasPhoto: false })));
  await assertSucceeds(replace(owner, 'owner'));
  await assertSucceeds(owner.doc(SPOT).update(edit({ name: 'New name' })));
  await assertSucceeds(remove(owner));
});

test('deleting a spot must delete its photo, and then nobody can read it', async () => {
  await publish();
  await assertFails(owner.doc(SPOT).update(edit({ status: 'DELETED' })));
  await assertFails(owner.doc(SPOT).update(edit({ status: 'DELETED', hasPhoto: false })));
  await assertFails(save(other, { update: { [SPOT]: edit({ status: 'DELETED', hasPhoto: false }) }, remove: [PHOTO] }));
  await assertSucceeds(save(owner, { update: { [SPOT]: edit({ status: 'DELETED', hasPhoto: false }) }, remove: [PHOTO] }));
  await assertFails(guest.doc(PHOTO).get());
  await assertFails(owner.doc(SPOT).get());
  await assertFails(save(owner, { set: { [PHOTO]: photo() }, update: { [SPOT]: edit({ hasPhoto: true }) } }));
});

test('photos cannot be listed or stored under another name', async () => {
  await publish();
  await assertFails(guest.collection('spots/s/photos').get());
  await assertFails(owner.doc('spots/s/photos/second').set(photo()));
});
