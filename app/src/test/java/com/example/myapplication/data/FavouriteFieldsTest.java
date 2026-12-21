package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.util.Map;

public class FavouriteFieldsTest {

    @Test
    public void onlyTheKeyAndSourceAreStored() {
        Map<String, Object> community = FavouriteRepository.fields("community_abc");
        assertEquals("COMMUNITY", community.get("source"));
        assertFalse(community.containsKey("geoapifyPlaceId"));
        Map<String, Object> place = FavouriteRepository.fields("geoapify_51a%2F");
        assertEquals("GEOAPIFY", place.get("source"));
        assertEquals("51a/", place.get("geoapifyPlaceId"));
        assertEquals(4, place.size());
    }

    @Test
    public void invalidKeysAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> FavouriteRepository.fields("x"));
    }
}
