import { after, before, test } from 'node:test';
import { assertFails } from '@firebase/rules-unit-testing';
import { startEnvironment } from './helpers.js';

let env;
before(async () => { env = await startEnvironment('default-deny'); });
after(() => env.cleanup());

test('collections without a rule are closed to everyone', async () => {
  for (const db of [env.unauthenticatedContext().firestore(), env.authenticatedContext('a').firestore()]) {
    await assertFails(db.doc('somethingElse/x').get());
    await assertFails(db.doc('somethingElse/x').set({ a: 1 }));
  }
});
