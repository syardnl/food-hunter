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

    @Test
    public void readsTheFieldsTheAppUses() throws Exception {
        Place place = parse("{'place_id':'51ab','name':' Kedai A ','lat':3.07,'lon':101.5,"
                + "'formatted':'Jalan 1, Shah Alam','opening_hours':'Mo-Fr 08:00-17:00'}").get(0);
        assertEquals("51ab", place.id);
        assertEquals("Kedai A", place.name);
        assertEquals(3.07, place.latitude, 0);
        assertEquals(101.5, place.longitude, 0);
        assertEquals("Jalan 1, Shah Alam", place.address);
        assertEquals("Mo-Fr 08:00-17:00", place.openingHours);
    }

    @Test
    public void missingDataStaysUnknown() throws Exception {
        Place place = parse(withCatering("{'cuisine':'burger'}")).get(0);
        assertEquals(HalalStatus.UNKNOWN, place.halalStatus);
        assertNull(place.address);
        assertNull(place.openingHours);
        assertEquals(HalalStatus.UNKNOWN,
                parse(withCatering("{'diet':{'vegetarian':false}}")).get(0).halalStatus);
        assertEquals(HalalStatus.UNKNOWN,
                parse(withCatering("{'diet':{'halal':'maybe'}}")).get(0).halalStatus);
    }

    @Test
    public void statedHalalValueIsUsed() throws Exception {
        assertEquals(HalalStatus.HALAL,
                parse(withCatering("{'diet':{'halal':true}}")).get(0).halalStatus);
        assertEquals(HalalStatus.NON_HALAL,
                parse(withCatering("{'diet':{'halal':false}}")).get(0).halalStatus);
    }

    @Test
    public void placesWithoutNameIdOrPositionAreSkipped() throws Exception {
        assertTrue(parse("{'place_id':'a','lat':3,'lon':101}").isEmpty());
        assertTrue(parse("{'place_id':'a','name':null,'lat':3,'lon':101}").isEmpty());
        assertTrue(parse("{'name':'A','lat':3,'lon':101}").isEmpty());
        assertTrue(parse("{'place_id':'a','name':'A'}").isEmpty());
        assertTrue(PlacesParser.parse("{\"features\":[]}").isEmpty());
        assertThrows(JSONException.class, () -> PlacesParser.parse("<html>"));
    }

    private static String withCatering(String catering) {
        return "{'place_id':'a','name':'A','lat':3,'lon':101,'catering':" + catering + "}";
    }

    private static List<Place> parse(String properties) throws JSONException {
        return PlacesParser.parse(("{'type':'FeatureCollection','features':[{'type':'Feature',"
                + "'properties':" + properties + "}]}").replace('\'', '"'));
    }
}
