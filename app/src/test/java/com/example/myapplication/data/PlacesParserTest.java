package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;

import org.json.JSONException;
import org.junit.Test;

import java.util.List;

public class PlacesParserTest {

    private static final String KEDAI = "{'id':'ChIJab','displayName':{'text':' Kedai A '},"
            + "'location':{'latitude':3.07,'longitude':101.5},"
            + "'formattedAddress':'Jalan 1, Shah Alam','businessStatus':'OPERATIONAL',"
            + "'photos':[{'name':'places/ChIJab/photos/P1','authorAttributions':"
            + "[{'displayName':'Ali','uri':'https://maps.google.com/maps/contrib/1'}]},"
            + "{'name':'places/ChIJab/photos/P2'}]}";

    @Test
    public void readsTheFieldsTheAppUses() throws Exception {
        Place place = parse("{'places':[" + KEDAI + "]}").get(0);
        assertEquals("ChIJab", place.id);
        assertEquals("Kedai A", place.name);
        assertEquals(3.07, place.latitude, 0);
        assertEquals(101.5, place.longitude, 0);
        assertEquals("Jalan 1, Shah Alam", place.address);
        assertEquals("places/ChIJab/photos/P1", place.photoName);
        assertEquals("Ali", place.photoAuthor);
        assertEquals("https://maps.google.com/maps/contrib/1", place.photoAuthorUri);
        // Google does not state these.
        assertEquals(HalalStatus.UNKNOWN, place.halalStatus);
        assertNull(place.openingHours);
    }

    @Test
    public void detailsAnswerIsOnePlace() throws Exception {
        List<Place> places = parse(KEDAI);
        assertEquals(1, places.size());
        assertEquals("ChIJab", places.get(0).id);
    }

    @Test
    public void placeWithoutPhotoHasNone() throws Exception {
        Place place = parse("{'places':[{'id':'a','displayName':{'text':'A'},"
                + "'location':{'latitude':3,'longitude':101}}]}").get(0);
        assertNull(place.photoName);
        assertNull(place.photoAuthor);
        assertNull(place.address);
    }

    @Test
    public void unusablePlacesAreSkipped() throws Exception {
        assertTrue(parse("{'places':[{'id':'a','location':{'latitude':3,'longitude':101}}]}")
                .isEmpty());
        assertTrue(parse("{'places':[{'displayName':{'text':'A'},"
                + "'location':{'latitude':3,'longitude':101}}]}").isEmpty());
        assertTrue(parse("{'places':[{'id':'a','displayName':{'text':'A'}}]}").isEmpty());
        assertTrue(parse("{'places':[{'id':'a','displayName':{'text':'A'},"
                + "'location':{'latitude':3,'longitude':101},"
                + "'businessStatus':'CLOSED_PERMANENTLY'}]}").isEmpty());
        assertTrue(PlacesParser.parse("{}").isEmpty()); // A search without results.
        assertThrows(JSONException.class, () -> PlacesParser.parse("<html>"));
    }

    @Test
    public void nameSearchKeepsOnlyFoodPlaces() throws Exception {
        List<Place> places = PlacesParser.parseFood(("{'places':["
                + "{'id':'a','displayName':{'text':'Kedai Teh O Beng 50 Sen'},"
                + "'location':{'latitude':3,'longitude':101},"
                + "'types':['restaurant','food','point_of_interest']},"
                + "{'id':'b','displayName':{'text':'Beng Hardware'},"
                + "'location':{'latitude':3,'longitude':101},'types':['hardware_store']},"
                + "{'id':'c','displayName':{'text':'No types'},"
                + "'location':{'latitude':3,'longitude':101}}]}").replace('\'', '"'));
        assertEquals(1, places.size());
        assertEquals("Kedai Teh O Beng 50 Sen", places.get(0).name);
    }

    private static List<Place> parse(String json) throws JSONException {
        return PlacesParser.parse(json.replace('\'', '"'));
    }
}
