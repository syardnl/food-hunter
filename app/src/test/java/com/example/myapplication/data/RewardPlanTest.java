package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.data.RewardPlan.Action;
import com.example.myapplication.data.RewardPlan.Write;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetState;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.GeoPoint;

import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * Plays one user's rewards from Sunday night to New Year. The exact writes are also stored in
 * firestore-tests/reward-writes.json, where reward-writes.test.js checks them against the rules.
 */
public class RewardPlanTest {

    private static final String KEY_S1 = "community_s1";
    private static final GeoPoint PLACE = new GeoPoint(3.0697, 101.5037);

    private final List<String> story = new ArrayList<>();
    private final HunterProfile user = newUser("2026-12-20T13:50:00+08:00");
    private Map<String, Object> spotRewards;

    @Test
    public void pointsPetStreakAndPeriodsFollowTheRules() throws Exception {
        // 10 hours after the start the pet has 50, 70 and 80.
        long sunday = time("2026-12-20T23:50:00+08:00");
        checkIn("r-sunday-1", KEY_S1, sunday);
        assertPoints(10, "week_2026-W51", 10, "month_2026-12", 10, 1);
        assertPet(100, 80, 90);

        checkIn("r-monday-1", "geoapify_51a1f4%2F", time("2026-12-21T00:10:00+08:00"));
        assertPoints(20, "week_2026-W52", 10, "month_2026-12", 20, 2);
        assertPet(100, 90, 100);

        long review = time("2026-12-21T04:15:00+08:00");
        RewardPlan plan = new RewardPlan(Action.REVIEW, "a", "review_a_" + KEY_S1, KEY_S1, user,
                review);
        plan.addBadge();
        play("review", review, plan.writes);
        assertPoints(25, "week_2026-W52", 15, "month_2026-12", 25, 2);
        assertPet(80, 78, 100);

        long spot = time("2026-12-21T04:20:00+08:00");
        plan = new RewardPlan(Action.NEW_SPOT, "a", "spot_s2", "community_s2", user, spot);
        plan.addSpotLimits(new NewSpotLimits(spotRewards), "Warung Test", PLACE.getLatitude(),
                PLACE.getLongitude());
        play("new spot", spot, plan.writes);
        assertPoints(45, "week_2026-W52", 35, "month_2026-12", 45, 2);
        assertPet(100, 78, 100);

        long snack = time("2026-12-21T12:20:00+08:00");
        play("snack", snack, Collections.singletonList(RewardPlan.snack("a", user, snack)));
        assertPoints(45, "week_2026-W52", 35, "month_2026-12", 45, 2);
        assertPet(90, 54, 84);
        assertEquals("2026-12-21", user.getPet().getLastSnackDate());

        long tap = time("2026-12-21T12:30:00+08:00");
        play("tap", tap, Collections.singletonList(RewardPlan.tap("a", user, tap)));
        assertPet(90, 54, 89);
        assertEquals(snack, RewardPlan.millis(user.getPet().getLastFedAt()));

        // The same spot after 24 hours and one minute. A second check-in today keeps the streak.
        checkIn("r-monday-2", KEY_S1, time("2026-12-21T23:51:00+08:00"));
        assertPoints(55, "week_2026-W52", 45, "month_2026-12", 55, 2);
        assertPet(85, 31, 77);

        // New Year's Day is a Friday, so it belongs to week 53 of the old year.
        checkIn("r-newyear-1", KEY_S1, time("2027-01-01T00:05:00+08:00"));
        assertPoints(65, "week_2026-W53", 10, "month_2027-01", 10, 1);
        assertPet(50, 10, 10);

        compareWithStoredWrites();
    }

    @Test
    public void onlyFiveSpotsIn24HoursAndNoneTwice() {
        long start = time("2026-12-21T10:00:00+08:00");
        Map<String, Object> stored = null;
        for (int i = 0; i < 5; i++) {
            NewSpotLimits limits = new NewSpotLimits(stored);
            assertFalse(limits.isDailyLimitReached(start + i));
            stored = resolve(limits.fieldsAfter("e", "Spot " + i, 3, 101), start + i);
        }
        NewSpotLimits limits = new NewSpotLimits(stored);
        long day = 24 * 3_600_000L;
        assertTrue(limits.isDailyLimitReached(start + 5));
        assertTrue(limits.isDailyLimitReached(start + day - 1));
        assertFalse(limits.isDailyLimitReached(start + day));

        assertTrue(limits.isSameSpot("SPOT  0!", 3.0002, 101)); // 22 m away
        assertFalse(limits.isSameSpot("Spot 0", 3.001, 101)); // 111 m away
        assertFalse(limits.isSameSpot("Spot 9", 3, 101));
    }

    @Test
    public void nameKeyWorksWithoutPlainLetters() {
        assertEquals("warungtest1", NewSpotLimits.key(" Warung  TEST-1"));
        assertEquals("面包店", NewSpotLimits.key("面包店"));
    }

    private void checkIn(String requestId, String spotKey, long now) {
        String eventId = "checkin_a_" + requestId;
        RewardPlan plan = new RewardPlan(Action.CHECK_IN, "a", eventId, spotKey, user, now);
        plan.addCheckIn("Kedai Ali", 42.5);
        play(eventId, now, plan.writes);
    }

    /** Applies the writes to this user, and adds them to the story for the rules test. */
    private void play(String name, long now, List<Write> writes) {
        StringJoiner stored = new StringJoiner(",\n  ");
        for (Write write : writes) {
            stored.add("{\"path\":" + json(write.path) + ",\"update\":" + write.update
                    + ",\"fields\":" + json(write.fields) + "}");
            Map<String, Object> fields = resolve(write.fields, now);
            if (write.path.equals("users/a")) {
                update(fields);
            } else if (write.path.equals("spotRewards/a")) {
                spotRewards = fields;
            }
        }
        story.add("{\"name\":" + json(name) + ",\"now\":" + now + ",\"writes\":[\n  " + stored
                + "]}");
    }

    @SuppressWarnings("unchecked")
    private void update(Map<String, Object> fields) {
        if (fields.containsKey("totalPoints")) {
            user.setTotalPoints((int) fields.get("totalPoints"));
            user.setWeekKey((String) fields.get("weekKey"));
            user.setWeeklyPoints((int) fields.get("weeklyPoints"));
            user.setMonthKey((String) fields.get("monthKey"));
            user.setMonthlyPoints((int) fields.get("monthlyPoints"));
            user.setLastActiveLocalDate((String) fields.get("lastActiveLocalDate"));
            user.setCurrentStreak((int) fields.get("currentStreak"));
        }
        user.setPet(pet((Map<String, Object>) fields.get("pet")));
    }

    private static PetState pet(Map<String, Object> fields) {
        PetState pet = new PetState();
        pet.setFullnessAtUpdate((int) fields.get("fullnessAtUpdate"));
        pet.setEnergyAtUpdate((int) fields.get("energyAtUpdate"));
        pet.setHappinessAtUpdate((int) fields.get("happinessAtUpdate"));
        pet.setStatsUpdatedAt((Timestamp) fields.get("statsUpdatedAt"));
        pet.setLastFedAt((Timestamp) fields.get("lastFedAt"));
        pet.setLastSnackDate((String) fields.get("lastSnackDate"));
        pet.setLastPetAt((Timestamp) fields.get("lastPetAt"));
        return pet;
    }

    private static HunterProfile newUser(String createdAt) {
        HunterProfile user = new HunterProfile();
        user.setDisplayName("Hunter A");
        user.setPet(pet(resolve(startingPet(), time(createdAt))));
        return user;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> startingPet() {
        return (Map<String, Object>) ProfileRepository.startingUser("Hunter A").get("pet");
    }

    /** Fills in the server's time, as Firestore does. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> resolve(Map<String, Object> fields, long now) {
        Map<String, Object> resolved = new HashMap<>();
        fields.forEach((key, value) -> resolved.put(key,
                value instanceof FieldValue ? new Timestamp(new Date(now))
                        : value instanceof Map ? resolve((Map<String, Object>) value, now)
                                : value));
        return resolved;
    }

    /** Same content, same text: the fields are sorted by name. */
    private static String json(Object value) {
        if (value instanceof FieldValue) {
            assertEquals(FieldValue.serverTimestamp(), value);
            return "{\"$now\":true}";
        }
        if (value instanceof Timestamp) {
            return "{\"$time\":" + RewardPlan.millis((Timestamp) value) + "}";
        }
        if (value instanceof GeoPoint) {
            return "{\"$latitude\":" + ((GeoPoint) value).getLatitude() + ",\"$longitude\":"
                    + ((GeoPoint) value).getLongitude() + "}";
        }
        if (value instanceof Map) {
            StringJoiner fields = new StringJoiner(",", "{", "}");
            new TreeMap<>((Map<?, ?>) value).forEach((key, item) ->
                    fields.add(JSONObject.quote((String) key) + ":" + json(item)));
            return fields.toString();
        }
        return value instanceof String ? JSONObject.quote((String) value) : "" + value;
    }

    private void compareWithStoredWrites() throws Exception {
        String actual = "[\n" + String.join(",\n", story) + "\n]\n";
        File stored = new File("../firestore-tests/reward-writes.json");
        if (stored.exists() && actual.equals(new String(Files.readAllBytes(stored.toPath()),
                StandardCharsets.UTF_8).replace("\r", ""))) {
            return;
        }
        Files.write(new File("build/reward-writes.json").toPath(),
                actual.getBytes(StandardCharsets.UTF_8));
        throw new AssertionError("The writes have changed. Copy app/build/reward-writes.json to "
                + "firestore-tests and run the rules tests.");
    }

    private void assertPoints(int total, String week, int weekly, String month, int monthly,
            int streak) {
        assertEquals(total, user.getTotalPoints());
        assertEquals(week, user.getWeekKey());
        assertEquals(weekly, user.getWeeklyPoints());
        assertEquals(month, user.getMonthKey());
        assertEquals(monthly, user.getMonthlyPoints());
        assertEquals(streak, user.getCurrentStreak());
    }

    private void assertPet(int fullness, int energy, int happiness) {
        assertEquals(fullness, user.getPet().getFullnessAtUpdate());
        assertEquals(energy, user.getPet().getEnergyAtUpdate());
        assertEquals(happiness, user.getPet().getHappinessAtUpdate());
    }

    private static long time(String text) {
        return OffsetDateTime.parse(text).toInstant().toEpochMilli();
    }
}
