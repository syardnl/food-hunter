package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Reads the GeoJSON that Geoapify returns for both nearby places and place details. */
final class PlacesParser {

    private PlacesParser() {
    }

    /** Places without a name are left out: users could not tell them apart. */
    @NonNull
    static List<Place> parse(@NonNull String json) throws JSONException {
        JSONArray features = new JSONObject(json).getJSONArray("features");
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < features.length(); i++) {
            Place place = parsePlace(features.getJSONObject(i).getJSONObject("properties"));
            if (place != null) {
                places.add(place);
            }
        }
        return places;
    }

    @Nullable
    private static Place parsePlace(JSONObject properties) {
        String id = text(properties, "place_id");
        String name = text(properties, "name");
        double latitude = properties.optDouble("lat");
        double longitude = properties.optDouble("lon");
        if (id == null || name == null || Double.isNaN(latitude) || Double.isNaN(longitude)) {
            return null;
        }
        return new Place(id, name, latitude, longitude, text(properties, "formatted"),
                text(properties, "opening_hours"), halalStatus(properties));
    }

    /** Only an explicit true or false counts. Everything else stays unknown. */
    private static HalalStatus halalStatus(JSONObject properties) {
        JSONObject catering = properties.optJSONObject("catering");
        JSONObject diet = catering == null ? null : catering.optJSONObject("diet");
        Object halal = diet == null ? null : diet.opt("halal");
        if (Boolean.TRUE.equals(halal)) {
            return HalalStatus.HALAL;
        }
        return Boolean.FALSE.equals(halal) ? HalalStatus.NON_HALAL : HalalStatus.UNKNOWN;
    }

    @Nullable
    private static String text(JSONObject object, String key) {
        String value = object.isNull(key) ? "" : object.optString(key).trim();
        return value.isEmpty() ? null : value;
    }
}
