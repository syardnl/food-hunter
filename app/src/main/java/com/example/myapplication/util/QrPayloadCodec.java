package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.SpotSource;

/** Converts between canonical spot keys and QR text. See docs/contracts.md section 4. */
public final class QrPayloadCodec {

    private static final String COMMUNITY_PREFIX = "foodhunter:spot:v1:community:";
    private static final String GEOAPIFY_PREFIX = "foodhunter:spot:v1:geoapify:";

    private QrPayloadCodec() {
    }

    /** @throws IllegalArgumentException if spotKey is not a valid canonical key */
    @NonNull
    public static String encode(@NonNull String spotKey) {
        SpotKeys.Parsed parsed = SpotKeys.parse(spotKey);
        if (parsed == null) {
            throw new IllegalArgumentException("Not a valid spot key");
        }
        String prefix = parsed.getSource() == SpotSource.COMMUNITY
                ? COMMUNITY_PREFIX
                : GEOAPIFY_PREFIX;
        // The key's own ID part is already encoded, so it is copied unchanged.
        return prefix + spotKey.substring(spotKey.indexOf('_') + 1);
    }

    /** Returns the canonical spot key, or null if the text is not a Food Hunter spot code. */
    @Nullable
    public static String decode(@Nullable String payload) {
        if (payload == null) {
            return null;
        }
        String spotKey;
        if (payload.startsWith(COMMUNITY_PREFIX)) {
            spotKey = "community_" + payload.substring(COMMUNITY_PREFIX.length());
        } else if (payload.startsWith(GEOAPIFY_PREFIX)) {
            spotKey = "geoapify_" + payload.substring(GEOAPIFY_PREFIX.length());
        } else {
            return null;
        }
        // Extra sections fail here because ':' is not allowed in a key.
        return SpotKeys.parse(spotKey) != null ? spotKey : null;
    }
}
