package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetState;
import com.example.myapplication.util.PeriodKeys;
import com.example.myapplication.util.PetCalculator;
import com.example.myapplication.util.RankRules;
import com.example.myapplication.util.StreakCalculator;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FieldValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Works out every document that one reward writes, without touching Firestore. firestore.rules
 * accepts exactly these changes and only all of them together, so change both at the same time.
 */
final class RewardPlan {

    enum Action {
        CHECK_IN(10, 50, 10, 10, true),
        REVIEW(5, 0, 0, 15, false),
        NEW_SPOT(20, 25, 0, 0, true);

        final int points;
        private final int fullness;
        private final int energy;
        private final int happiness;
        private final boolean feeds;

        Action(int points, int fullness, int energy, int happiness, boolean feeds) {
            this.points = points;
            this.fullness = fullness;
            this.energy = energy;
            this.happiness = happiness;
            this.feeds = feeds;
        }
    }

    /** One document to change. */
    static final class Write {

        @NonNull
        final String path;
        /** True if the other fields of the document stay. */
        final boolean update;
        @NonNull
        final Map<String, Object> fields;

        private Write(String path, boolean update, Map<String, Object> fields) {
            this.path = path;
            this.update = update;
            this.fields = fields;
        }
    }

    static final int SNACK_FULLNESS = 30;
    static final int TAP_HAPPINESS = 5;

    final List<Write> writes = new ArrayList<>();
    final int totalPoints;
    final int streak;

    private final String uid;
    private final String eventId;
    private final String spotKey;

    /** @param now the phone's clock. The rules compare the result with the server's clock. */
    RewardPlan(@NonNull Action action, @NonNull String uid, @NonNull String eventId,
            @NonNull String spotKey, @NonNull HunterProfile before, long now) {
        this.uid = uid;
        this.eventId = eventId;
        this.spotKey = spotKey;
        String week = PeriodKeys.weekKey(now);
        String month = PeriodKeys.monthKey(now);
        String today = PeriodKeys.localDate(now);
        int weekly = (week.equals(before.getWeekKey()) ? before.getWeeklyPoints() : 0)
                + action.points;
        int monthly = (month.equals(before.getMonthKey()) ? before.getMonthlyPoints() : 0)
                + action.points;
        boolean checkIn = action == Action.CHECK_IN;
        totalPoints = before.getTotalPoints() + action.points;
        streak = checkIn ? StreakCalculator.nextStreak(before.getLastActiveLocalDate(),
                before.getCurrentStreak(), today) : before.getCurrentStreak();

        Map<String, Object> user = new HashMap<>();
        user.put("totalPoints", totalPoints);
        user.put("weekKey", week);
        user.put("weeklyPoints", weekly);
        user.put("monthKey", month);
        user.put("monthlyPoints", monthly);
        user.put("lastActiveLocalDate", checkIn ? today : before.getLastActiveLocalDate());
        user.put("currentStreak", streak);
        user.put("pet", pet(before.getPet(), action.fullness, action.energy, action.happiness,
                action.feeds, now));
        user.put("lastEventId", eventId);
        user.put("updatedAt", FieldValue.serverTimestamp());
        writes.add(new Write("users/" + uid, true, user));

        Map<String, Object> publicProfile = new HashMap<>();
        publicProfile.put("totalPoints", totalPoints);
        publicProfile.put("rankKey", RankRules.rankFor(totalPoints).name());
        writes.add(new Write("publicProfiles/" + uid, true, publicProfile));

        addLeaderboard(PeriodKeys.ALL_TIME, before, totalPoints);
        addLeaderboard(week, before, weekly);
        addLeaderboard(month, before, monthly);

        Map<String, Object> event = new HashMap<>();
        event.put("uid", uid);
        event.put("action", action.name());
        event.put("spotKey", spotKey);
        event.put("points", action.points);
        event.put("eventAt", FieldValue.serverTimestamp());
        event.put("weekKey", week);
        event.put("monthKey", month);
        writes.add(new Write("pointEvents/" + eventId, false, event));
    }

    private void addLeaderboard(String period, HunterProfile before, int points) {
        Map<String, Object> entry = new HashMap<>();
        entry.put("displayName", before.getDisplayName());
        entry.put("avatarKey", before.getAvatarKey());
        entry.put("points", points);
        entry.put("updatedAt", FieldValue.serverTimestamp());
        writes.add(new Write("leaderboards/" + period + "/entries/" + uid, false, entry));
    }

    /** Starts the cooldown of this spot and adds a line to the check-in history. */
    void addCheckIn(@NonNull String spotName, double distanceMetres) {
        Map<String, Object> cooldown = new HashMap<>();
        cooldown.put("lastCheckinAt", FieldValue.serverTimestamp());
        cooldown.put("lastCheckinEventId", eventId);
        writes.add(new Write(checkInPath(uid, spotKey), false, cooldown));

        Map<String, Object> history = new HashMap<>();
        history.put("spotKey", spotKey);
        history.put("spotName", spotName);
        history.put("eventAt", FieldValue.serverTimestamp());
        history.put("method", "GPS");
        history.put("distanceMetres", distanceMetres);
        history.put("pointsAwarded", Action.CHECK_IN.points);
        writes.add(new Write("users/" + uid + "/checkinHistory/" + eventId, false, history));
    }

    /** Remembers the rewarded spot, so that deleting and adding it again gives nothing. */
    void addSpotLimits(@NonNull NewSpotLimits limits, @NonNull String spotName,
            double latitude, double longitude) {
        writes.add(new Write("spotRewards/" + uid, false,
                limits.fieldsAfter(eventId, spotName, latitude, longitude)));
    }

    void addBadge() {
        writes.add(badge(spotKey, uid));
    }

    @NonNull
    static Write badge(@NonNull String spotKey, @NonNull String uid) {
        Map<String, Object> badge = new HashMap<>();
        badge.put("checkinBadge", true);
        return new Write("spotMeta/" + spotKey + "/reviews/" + uid, true, badge);
    }

    /** The free daily snack: no points. */
    @NonNull
    static Write snack(@NonNull String uid, @NonNull HunterProfile before, long now) {
        Map<String, Object> pet = pet(before.getPet(), SNACK_FULLNESS, 0, 0, true, now);
        pet.put("lastSnackDate", PeriodKeys.localDate(now));
        return petOnly(uid, pet);
    }

    /** Petting Si Nasi: no points. */
    @NonNull
    static Write tap(@NonNull String uid, @NonNull HunterProfile before, long now) {
        Map<String, Object> pet = pet(before.getPet(), 0, 0, TAP_HAPPINESS, false, now);
        pet.put("lastPetAt", FieldValue.serverTimestamp());
        return petOnly(uid, pet);
    }

    @NonNull
    static String checkInPath(@NonNull String uid, @NonNull String spotKey) {
        return "checkins/" + uid + "/spots/" + spotKey;
    }

    private static Write petOnly(String uid, Map<String, Object> pet) {
        Map<String, Object> user = new HashMap<>();
        user.put("pet", pet);
        user.put("updatedAt", FieldValue.serverTimestamp());
        return new Write("users/" + uid, true, user);
    }

    /** First the decay since the last change, then the reward, then the limit of 100. */
    private static Map<String, Object> pet(PetState before, int fullness, int energy,
            int happiness, boolean fed, long now) {
        PetCalculator.Result current = PetCalculator.calculate(before.getFullnessAtUpdate(),
                before.getEnergyAtUpdate(), before.getHappinessAtUpdate(),
                millis(before.getStatsUpdatedAt()), millis(before.getLastFedAt()), now);
        Map<String, Object> pet = new HashMap<>();
        pet.put("fullnessAtUpdate", limited(current.getFullness() + fullness));
        pet.put("energyAtUpdate", limited(current.getEnergy() + energy));
        pet.put("happinessAtUpdate", limited(current.getHappiness() + happiness));
        pet.put("statsUpdatedAt", FieldValue.serverTimestamp());
        pet.put("lastFedAt", fed ? FieldValue.serverTimestamp() : before.getLastFedAt());
        pet.put("lastSnackDate", before.getLastSnackDate());
        pet.put("lastPetAt", before.getLastPetAt());
        return pet;
    }

    private static int limited(int stat) {
        return Math.min(PetCalculator.MAX_STAT, stat);
    }

    static long millis(@Nullable Timestamp time) {
        return time == null ? 0 : time.toDate().getTime();
    }
}
