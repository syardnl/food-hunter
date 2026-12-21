package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import com.example.myapplication.model.SpotSource;

import org.junit.Test;

public class QrPayloadCodecTest {

    @Test
    public void communityKeyRoundTrips() {
        String key = SpotKeys.build(SpotSource.COMMUNITY, "warung_mak_teh");
        String payload = QrPayloadCodec.encode(key);
        assertEquals("foodhunter:spot:v1:community:warung_mak_teh", payload);
        assertEquals(key, QrPayloadCodec.decode(payload));
    }

    @Test
    public void geoapifyKeyRoundTrips() {
        String key = SpotKeys.build(SpotSource.GEOAPIFY, "ChIJN1t_tDeuEmsRUsoyG83frY4");
        String payload = QrPayloadCodec.encode(key);
        assertEquals("foodhunter:spot:v1:geoapify:ChIJN1t_tDeuEmsRUsoyG83frY4", payload);
        assertEquals(key, QrPayloadCodec.decode(payload));
    }

    @Test
    public void geoapifyIdWithReservedCharactersRoundTrips() {
        String key = SpotKeys.build(SpotSource.GEOAPIFY, "a:b/c");
        String payload = QrPayloadCodec.encode(key);
        assertEquals("foodhunter:spot:v1:geoapify:a%3Ab%2Fc", payload);
        assertEquals(key, QrPayloadCodec.decode(payload));
    }

    @Test
    public void unrelatedCodesAreInvalid() {
        assertNull(QrPayloadCodec.decode(null));
        assertNull(QrPayloadCodec.decode(""));
        assertNull(QrPayloadCodec.decode("https://example.com/spot"));
        assertNull(QrPayloadCodec.decode("00020101021126580014A000000615000101065887340212"));
    }

    @Test
    public void wrongVersionOrSourceIsInvalid() {
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v2:community:x"));
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v1:other:x"));
        assertNull(QrPayloadCodec.decode("FoodHunter:spot:v1:community:x"));
    }

    @Test
    public void emptyIdIsInvalid() {
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v1:community:"));
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v1:geoapify:"));
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v1:community"));
    }

    @Test
    public void extraContentIsInvalid() {
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v1:community:x:extra"));
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v1:geoapify:x:extra"));
        assertNull(QrPayloadCodec.decode("foodhunter:spot:v1:community:x "));
        assertNull(QrPayloadCodec.decode(" foodhunter:spot:v1:community:x"));
    }

    @Test
    public void invalidKeyCannotBeEncoded() {
        assertThrows(IllegalArgumentException.class, () -> QrPayloadCodec.encode("other_x"));
    }
}
