import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds } from '@firebase/rules-unit-testing';
import { GeoPoint, serverTimestamp } from 'firebase/firestore';
import { startEnvironment } from './helpers.js';

let env, guest, owner, other;

before(async () => {
  env = await startEnvironment('spots');
  guest = env.unauthenticatedContext().firestore();
  owner = env.authenticatedContext('owner').firestore();
  other = env.authenticatedContext('other').firestore();
});
after(() => env.cleanup());
beforeEach(() => env.clearFirestore());

// Every field the Spot class writes, including nulls.
const spot = (changes = {}) => ({
  ownerId: 'owner', name: 'Warung Test', description: 'Nasi lemak', location: new GeoPoint(3.07, 101.5),
  geohash: null, priceMinSen: 300, priceMaxSen: 700, halalStatus: 'HALAL', halalSource: 'USER_REPORTED',
  hasPhoto: false, createdAt: serverTimestamp(), updatedAt: serverTimestamp(), linkedGeoapifyPlaceId: null,
  status: 'ACTIVE', demoOnly: false, ...changes,
});
const createSpot = (changes, db = owner) => db.doc('spots/s').set(spot(changes));
const editSpot = (changes, db = owner) => db.doc('spots/s').update({ updatedAt: serverTimestamp(), ...changes });

test('owner creates a valid spot', () => assertSucceeds(createSpot()));

test('unknown prices, open-ended prices and boundary prices are valid', async () => {
  for (const [priceMinSen, priceMaxSen] of [[null, null], [1600, null], [null, 700], [0, 100000], [500, 500]]) {
    await assertSucceeds(owner.collection('spots').add(spot({ priceMinSen, priceMaxSen })));
  }
});

test('invalid new spots are denied', async () => {
  const invalid = {
    'someone else as owner': { ownerId: 'other' },
    'negative price': { priceMinSen: -1 },
    'minimum above maximum': { priceMinSen: 800, priceMaxSen: 700 },
    'price too high': { priceMaxSen: 100001 },
    'price not whole': { priceMinSen: 3.5 },
    'price as text': { priceMinSen: '300' },
    'unknown field': { points: 5 },
    'empty name': { name: '' },
    'blank name': { name: '   ' },
    'long name': { name: 'a'.repeat(81) },
    'long description': { description: 'a'.repeat(501) },
    'unknown halal value': { halalStatus: 'MAYBE' },
    'location not a GeoPoint': { location: { latitude: 3, longitude: 101 } },
    'already deleted': { status: 'DELETED' },
    'chosen creation time': { createdAt: new Date(0) },
  };
  for (const [reason, changes] of Object.entries(invalid)) {
    await assertFails(createSpot(changes)).catch((e) => { throw new Error(reason, { cause: e }); });
  }
  await assertFails(createSpot({}, guest));
});

test('longest name and description are accepted', () =>
  assertSucceeds(createSpot({ name: 'a'.repeat(80), description: 'a'.repeat(500) })));

test('only the owner edits, and ownership and creation time never change', async () => {
  await createSpot();
  await assertSucceeds(editSpot({ name: 'New name' }));
  await assertFails(editSpot({ name: 'Hacked' }, other));
  await assertFails(editSpot({ name: 'Hacked' }, guest));
  await assertFails(editSpot({ ownerId: 'other' }));
  await assertFails(editSpot({ createdAt: serverTimestamp() }));
  await assertFails(editSpot({ priceMinSen: -5 }));
  await assertFails(editSpot({ points: 5 }));
});

test('delete is a status change by the owner and cannot be undone', async () => {
  await createSpot();
  await assertFails(owner.doc('spots/s').delete());
  await assertFails(editSpot({ status: 'DELETED' }, other));
  await assertSucceeds(editSpot({ status: 'DELETED' }));
  await assertFails(guest.doc('spots/s').get());
  await assertFails(editSpot({ status: 'ACTIVE' }));
});
