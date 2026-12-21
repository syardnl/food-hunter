import { GeoPoint, Timestamp } from 'firebase/firestore';
import { save, seed, setClock, startingProfile } from './helpers.js';

export const MINUTE = 60_000;
export const HOUR = 60 * MINUTE;
export const DAY = 24 * HOUR;
export const PLACE = new GeoPoint(3.0697, 101.5037);

const POINTS = { CHECK_IN: 10, REVIEW: 5, NEW_SPOT: 20 };
const PET = { CHECK_IN: [50, 10, 10], REVIEW: [0, 0, 15], NEW_SPOT: [25, 0, 0], SNACK: [30, 0, 0], TAP: [0, 0, 5] };
const pad = (n) => String(n).padStart(2, '0');
const malaysia = (millis) => new Date(millis + 8 * HOUR);

export const dateKey = (millis) => malaysia(millis).toISOString().slice(0, 10);
export const monthKey = (millis) => `month_${dateKey(millis).slice(0, 7)}`;
export function weekKey(millis) {
  const day = malaysia(millis);
  const thursday = new Date(day.getTime() + (4 - (day.getUTCDay() || 7)) * DAY);
  const week = Math.floor((thursday - Date.UTC(thursday.getUTCFullYear(), 0, 1)) / (7 * DAY)) + 1;
  return `week_${thursday.getUTCFullYear()}-W${pad(week)}`;
}

export async function read(env, path) {
  let data;
  await env.withSecurityRulesDisabled(async (c) => { data = (await c.firestore().doc(path).get()).data(); });
  return data;
}

/** Creates users whose pet was full at this moment. */
export async function seedUsers(env, millis, uids = ['a', 'b']) {
  for (const uid of uids) {
    const { user, publicProfile } = startingProfile(Timestamp.fromMillis(millis));
    await seed(env, { [`users/${uid}`]: user, [`publicProfiles/${uid}`]: publicProfile });
  }
}

export const spot = (ownerId, name, location = PLACE) => ({ ownerId, name, location, status: 'ACTIVE' });

function petAfter(old, action, millis, time) {
  const hours = Math.max(0, Math.floor((millis - old.statsUpdatedAt.toMillis()) / HOUR));
  const [fullness, energy, happiness] = PET[action];
  const stat = (stored, perHour, added) => Math.min(100, Math.max(0, stored - perHour * hours) + added);
  return {
    fullnessAtUpdate: stat(old.fullnessAtUpdate, 5, fullness),
    energyAtUpdate: stat(old.energyAtUpdate, 3, energy),
    happinessAtUpdate: stat(old.happinessAtUpdate, 2, happiness),
    statsUpdatedAt: time,
    lastFedAt: ['CHECK_IN', 'NEW_SPOT', 'SNACK'].includes(action) ? time : old.lastFedAt,
    lastSnackDate: action === 'SNACK' ? dateKey(millis) : old.lastSnackDate,
    lastPetAt: action === 'TAP' ? time : old.lastPetAt,
  };
}

/**
 * The correct writes for one reward, as { set, update }. A cheating test changes them before it
 * commits, so that nothing but the cheat can be the reason for a refusal. `time` is the value for
 * "now" in the documents.
 */
export async function plan(env, action, { uid = 'a', spotKey = 'community_s1', id = 'request-1', millis, time = Timestamp.fromMillis(millis) }) {
  const old = await read(env, `users/${uid}`);
  const pet = petAfter(old.pet, action, millis, time);
  if (action === 'SNACK' || action === 'TAP') {
    return { set: {}, update: { [`users/${uid}`]: { pet, updatedAt: time } } };
  }
  const points = POINTS[action];
  const [week, month, today] = [weekKey(millis), monthKey(millis), dateKey(millis)];
  const checkIn = action === 'CHECK_IN';
  const eventId = { CHECK_IN: `checkin_${uid}_${id}`, REVIEW: `review_${uid}_${spotKey}`, NEW_SPOT: `spot_${spotKey.slice(10)}` }[action];
  const totalPoints = old.totalPoints + points;
  const weeklyPoints = (old.weekKey === week ? old.weeklyPoints : 0) + points;
  const monthlyPoints = (old.monthKey === month ? old.monthlyPoints : 0) + points;
  const last = old.lastActiveLocalDate;
  const streak = last === today ? old.currentStreak : last === dateKey(millis - DAY) ? old.currentStreak + 1 : 1;
  const entry = (value) => ({ displayName: old.displayName, avatarKey: old.avatarKey, points: value, updatedAt: time });
  const writes = {
    update: {
      [`users/${uid}`]: {
        totalPoints, weekKey: week, weeklyPoints, monthKey: month, monthlyPoints, pet, lastEventId: eventId, updatedAt: time,
        lastActiveLocalDate: checkIn ? today : last, currentStreak: checkIn ? streak : old.currentStreak,
      },
      [`publicProfiles/${uid}`]: { totalPoints, rankKey: totalPoints >= 500 ? 'LEGEND' : totalPoints >= 100 ? 'PRO_HUNTER' : 'HUNTER' },
    },
    set: {
      [`leaderboards/all/entries/${uid}`]: entry(totalPoints),
      [`leaderboards/${week}/entries/${uid}`]: entry(weeklyPoints),
      [`leaderboards/${month}/entries/${uid}`]: entry(monthlyPoints),
      [`pointEvents/${eventId}`]: { uid, action, spotKey, points, eventAt: time, weekKey: week, monthKey: month },
    },
  };
  if (checkIn) {
    writes.set[`checkins/${uid}/spots/${spotKey}`] = { lastCheckinAt: time, lastCheckinEventId: eventId };
    writes.set[`users/${uid}/checkinHistory/${eventId}`] =
      { spotKey, spotName: 'Kedai Ali', eventAt: time, method: 'GPS', distanceMetres: 42.5, pointsAwarded: 10 };
  }
  if (action === 'NEW_SPOT') {
    const { name, location } = await read(env, `spots/${spotKey.slice(10)}`) ?? spot(uid, 'Missing');
    const limits = await read(env, `spotRewards/${uid}`) ?? { names: {} };
    writes.set[`spotRewards/${uid}`] = {
      lastEventId: eventId, last1: time,
      names: { ...limits.names, [name.replace(/[^A-Za-z0-9]/g, '').toLowerCase() || name]: location },
      ...Object.fromEntries([2, 3, 4, 5].map((i) => [`last${i}`, limits[`last${i - 1}`] ?? null])),
    };
  }
  return writes;
}

/** Runs one reward at a moment of the test clock. `cheat` may change the writes first. */
export async function reward(env, action, options, cheat = () => {}) {
  await setClock(env, options.millis);
  const writes = await plan(env, action, options);
  cheat(writes);
  const db = options.db ?? env.authenticatedContext(options.uid ?? 'a').firestore();
  return save(db, writes);
}
