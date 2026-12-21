import { readFileSync } from 'node:fs';
import { initializeTestEnvironment } from '@firebase/rules-unit-testing';

const rules = readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8');

/** Each test file uses its own project, so files can run at the same time. */
export function startEnvironment(name) {
  return initializeTestEnvironment({
    projectId: `demo-${name}`,
    firestore: { rules, host: '127.0.0.1', port: 8080 },
  });
}

/** Writes documents directly, without checking the rules. */
export function seed(env, documents) {
  return env.withSecurityRulesDisabled(async (context) => {
    for (const [path, data] of Object.entries(documents)) {
      await context.firestore().doc(path).set(data);
    }
  });
}
