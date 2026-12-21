import assert from 'node:assert/strict';
import { after, before, test } from 'node:test';
import { GeoPoint } from 'firebase/firestore';
import { seed, startEnvironment } from './helpers.js';

const LAT = 3.0698;
const north = (metres) => new GeoPoint(LAT + metres / 111194.9, 101.5037);

let env;
before(async () => {
  env = await startEnvironment('nearby-query');
  await seed(env, {
    'spots/near': { status: 'ACTIVE', location: north(500) },
    'spots/inside': { status: 'ACTIVE', location: north(-2900) },
    'spots/outside': { status: 'ACTIVE', location: north(3100) },
    'spots/deleted': { status: 'DELETED', location: north(200) },
    'spots/otherCountry': { status: 'ACTIVE', location: new GeoPoint(LAT, 10) },
  });
});
after(() => env.cleanup());

test('a guest may run the query the map uses, and it limits status and latitude', async () => {
  const margin = (3000 / 111194.9) * 1.001;
  const result = await env.unauthenticatedContext().firestore().collection('spots')
    .where('status', '==', 'ACTIVE')
    .where('location', '>=', new GeoPoint(LAT - margin, -180))
    .where('location', '<=', new GeoPoint(LAT + margin, 180))
    .get();
  // The app removes otherCountry itself by measuring the distance.
  assert.deepEqual(result.docs.map((d) => d.id).sort(), ['inside', 'near', 'otherCountry']);
});

test('a guest may load ratings for a list of spot keys, including keys without ratings', async () => {
  await seed(env, { 'spotMeta/geoapify_51ab': { ratingSum: 5, ratingCount: 1 } });
  const result = await env.unauthenticatedContext().firestore().collection('spotMeta')
    .where('__name__', 'in', ['geoapify_51ab', 'community_missing']).get();
  assert.deepEqual(result.docs.map((d) => d.id), ['geoapify_51ab']);
});
