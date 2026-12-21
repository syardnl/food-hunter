package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.SpotSource;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/** Builds and parses the canonical spot keys defined in docs/contracts.md section 3. */
public final class SpotKeys {

    public static final int MAX_KEY_LENGTH = 500;

    private static final String COMMUNITY_PREFIX = "community_";
    private static final String GEOAPIFY_PREFIX = "geoapify_";
    private static final String HEX = "0123456789ABCDEF";

    private SpotKeys() {
    }

    /** A key split back into its source and its original (decoded) ID. */
    public static final class Parsed {

        private final SpotSource source;
        private final String id;

        private Parsed(SpotSource source, String id) {
            this.source = source;
            this.id = id;
        }

        @NonNull
        public SpotSource getSource() {
            return source;
        }

        @NonNull
        public String getId() {
            return id;
        }
    }

    /**
     * @param id the Firestore document ID, or the raw Geoapify place ID
     * @throws IllegalArgumentException if the ID cannot form a valid key
     */
    @NonNull
    public static String build(@NonNull SpotSource source, @NonNull String id) {
        String key = source == SpotSource.COMMUNITY
                ? COMMUNITY_PREFIX + id
                : GEOAPIFY_PREFIX + encode(id);
        Parsed parsed = parse(key);
        if (parsed == null || !parsed.getId().equals(id)) {
            throw new IllegalArgumentException("Not a valid " + source + " spot ID");
        }
        return key;
    }

    /** Returns null if the key is not valid. Safe to call with untrusted text. */
    @Nullable
    public static Parsed parse(@Nullable String key) {
        if (key == null || key.length() > MAX_KEY_LENGTH) {
            return null;
        }
        if (key.startsWith(COMMUNITY_PREFIX)) {
            String id = key.substring(COMMUNITY_PREFIX.length());
            return !id.isEmpty() && encode(id).equals(id)
                    ? new Parsed(SpotSource.COMMUNITY, id)
                    : null;
        }
        if (key.startsWith(GEOAPIFY_PREFIX)) {
            String encoded = key.substring(GEOAPIFY_PREFIX.length());
            String id = decode(encoded);
            // Encoding again must give the same text, so each place ID has only one key.
            return id != null && !id.isEmpty() && encode(id).equals(encoded)
                    ? new Parsed(SpotSource.GEOAPIFY, id)
                    : null;
        }
        return null;
    }

    private static boolean isSafe(int c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
                || c == '_' || c == '-';
    }

    private static String encode(String id) {
        StringBuilder out = new StringBuilder(id.length());
        for (byte b : id.getBytes(StandardCharsets.UTF_8)) {
            int value = b & 0xFF;
            if (isSafe(value)) {
                out.append((char) value);
            } else {
                out.append('%').append(HEX.charAt(value >> 4)).append(HEX.charAt(value & 0xF));
            }
        }
        return out.toString();
    }

    @Nullable
    private static String decode(String encoded) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(encoded.length());
        for (int i = 0; i < encoded.length(); i++) {
            char c = encoded.charAt(i);
            if (isSafe(c)) {
                out.write(c);
            } else if (c == '%' && i + 2 < encoded.length()) {
                int high = HEX.indexOf(encoded.charAt(i + 1));
                int low = HEX.indexOf(encoded.charAt(i + 2));
                if (high < 0 || low < 0) {
                    return null;
                }
                out.write(high << 4 | low);
                i += 2;
            } else {
                return null;
            }
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
