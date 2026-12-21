package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.util.DistanceUtils;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.GeoPoint;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Limits of the +20 reward, stored in {@code spotRewards/{uid}}: the times of the last five
 * rewarded spots, and the name and place of every rewarded spot, also of deleted ones.
 */
final class NewSpotLimits {

    static final int MAX_PER_DAY = 5;
    private static final long DAY_MILLIS = TimeUnit.HOURS.toMillis(24);
    private static final double SAME_PLACE_METRES = 50;

    private final Map<String, Object> before;

    /** @param before the stored document, or null if no spot was rewarded yet */
    NewSpotLimits(@Nullable Map<String, Object> before) {
        this.before = before == null ? Collections.emptyMap() : before;
    }

    boolean isDailyLimitReached(long now) {
        Object fifth = before.get("last" + MAX_PER_DAY);
        return fifth instanceof Timestamp
                && now < RewardPlan.millis((Timestamp) fifth) + DAY_MILLIS;
    }

    boolean isSameSpot(@NonNull String name, double latitude, double longitude) {
        Object place = names().get(key(name));
        return place instanceof GeoPoint && DistanceUtils.isWithinRadius(latitude, longitude,
                ((GeoPoint) place).getLatitude(), ((GeoPoint) place).getLongitude(),
                SAME_PLACE_METRES);
    }

    @NonNull
    Map<String, Object> fieldsAfter(@NonNull String eventId, @NonNull String name,
            double latitude, double longitude) {
        Map<String, Object> names = new HashMap<>(names());
        names.put(key(name), new GeoPoint(latitude, longitude));
        Map<String, Object> fields = new HashMap<>();
        fields.put("lastEventId", eventId);
        fields.put("names", names);
        fields.put("last1", FieldValue.serverTimestamp());
        for (int i = 2; i <= MAX_PER_DAY; i++) {
            fields.put("last" + i, before.get("last" + (i - 1)));
        }
        return fields;
    }

    /** Must match spotNameKey() in firestore.rules, so only plain letters and digits count. */
    @NonNull
    static String key(@NonNull String name) {
        String plain = name.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
        return plain.isEmpty() ? name : plain;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> names() {
        Object names = before.get("names");
        return names instanceof Map ? (Map<String, Object>) names : Collections.emptyMap();
    }
}
