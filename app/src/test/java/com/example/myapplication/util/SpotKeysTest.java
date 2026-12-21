package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import com.example.myapplication.model.SpotSource;

import org.junit.Test;

public class SpotKeysTest {

    private static final String PLACE_ID = "ChIJN1t_tDeuEmsRUsoyG83frY4";

    @Test
    public void communityIdRoundTrips() {
        assertRoundTrip(SpotSource.COMMUNITY, "warung_mak_teh", "community_warung_mak_teh");
        assertRoundTrip(SpotSource.COMMUNITY, "Xa81bQz0LmN4pRt7UvWy", "community_Xa81bQz0LmN4pRt7UvWy");
    }

    @Test
    public void googlePlaceIdRoundTrips() {
        assertRoundTrip(SpotSource.GOOGLE, PLACE_ID, "google_" + PLACE_ID);
    }

    @Test
    public void unusualGoogleIdIsEncodedReversibly() {
        assertRoundTrip(SpotSource.GOOGLE, "a/b:c%d+é", "google_a%2Fb%3Ac%25d%2B%C3%A9");
    }

    @Test
    public void unknownPrefixIsRejected() {
        assertNull(SpotKeys.parse("other_abc"));
        assertNull(SpotKeys.parse("Community_abc"));
        assertNull(SpotKeys.parse("abc"));
    }

    @Test
    public void emptyValuesAreRejected() {
        assertNull(SpotKeys.parse(null));
        assertNull(SpotKeys.parse(""));
        assertNull(SpotKeys.parse("community_"));
        assertNull(SpotKeys.parse("google_"));
        assertThrows(IllegalArgumentException.class, () -> SpotKeys.build(SpotSource.COMMUNITY, ""));
        assertThrows(IllegalArgumentException.class, () -> SpotKeys.build(SpotSource.GOOGLE, ""));
    }

    @Test
    public void lengthLimitAppliesToTheWholeKey() {
        String longest = repeat('a', SpotKeys.MAX_KEY_LENGTH - "community_".length());
        assertNotNull(SpotKeys.parse(SpotKeys.build(SpotSource.COMMUNITY, longest)));
        assertNull(SpotKeys.parse("community_" + longest + "a"));
        assertThrows(IllegalArgumentException.class,
                () -> SpotKeys.build(SpotSource.COMMUNITY, longest + "a"));
    }

    @Test
    public void unsafeCharactersAreRejected() {
        assertNull(SpotKeys.parse("community_a/b"));
        assertNull(SpotKeys.parse("google_a/b"));
        assertNull(SpotKeys.parse("community_a b"));
        assertNull(SpotKeys.parse("community_a%2Fb"));
        assertThrows(IllegalArgumentException.class,
                () -> SpotKeys.build(SpotSource.COMMUNITY, "a/b"));
    }

    @Test
    public void malformedOrAlternativeEncodingIsRejected() {
        assertNull(SpotKeys.parse("google_a%"));
        assertNull(SpotKeys.parse("google_a%2"));
        assertNull(SpotKeys.parse("google_a%ZZ"));
        assertNull(SpotKeys.parse("google_a%2f"));
        assertNull(SpotKeys.parse("google_%41"));
        assertNull(SpotKeys.parse("google_%FF"));
    }

    private static void assertRoundTrip(SpotSource source, String id, String expectedKey) {
        String key = SpotKeys.build(source, id);
        assertEquals(expectedKey, key);
        SpotKeys.Parsed parsed = SpotKeys.parse(key);
        assertNotNull(parsed);
        assertEquals(source, parsed.getSource());
        assertEquals(id, parsed.getId());
    }

    private static String repeat(char c, int count) {
        return new String(new char[count]).replace('\0', c);
    }
}
