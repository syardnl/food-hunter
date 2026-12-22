package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.FoodKind;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads Google Places answers: a nearby search ("places" list) or one place's details. */
final class PlacesParser {

    private static final String CLOSED_FOR_GOOD = "CLOSED_PERMANENTLY";
    /** Google's place types that mean a place sells food or drinks. */
    private static final Set<String> FOOD_TYPES = new HashSet<>(Arrays.asList("food",
            "restaurant", "cafe", "coffee_shop", "fast_food_restaurant", "food_court", "bakery",
            "meal_takeaway", "meal_delivery", "tea_house", "juice_shop", "dessert_shop"));

    private PlacesParser() {
    }

    /** Places without a name, and places that closed for good, are left out. */
    @NonNull
    static List<Place> parse(@NonNull String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        List<Place> places = new ArrayList<>();
        JSONArray list = root.optJSONArray("places");
        if (list != null) {
            for (int i = 0; i < list.length(); i++) {
                Place place = parsePlace(list.getJSONObject(i));
                if (place != null) {
                    places.add(place);
                }
            }
        } else if (root.has("id")) {
            Place place = parsePlace(root);
            if (place != null) {
                places.add(place);
            }
        }
        // A search without results is an empty object.
        return places;
    }

    /** Like parse(), but only places whose types say they sell food or drinks. */
    @NonNull
    static List<Place> parseFood(@NonNull String json) throws JSONException {
        JSONArray list = new JSONObject(json).optJSONArray("places");
        List<Place> places = new ArrayList<>();
        for (int i = 0; list != null && i < list.length(); i++) {
            JSONObject item = list.getJSONObject(i);
            Place place = isFood(item) ? parsePlace(item) : null;
            if (place != null) {
                places.add(place);
            }
        }
        return places;
    }

    private static boolean isFood(JSONObject json) {
        JSONArray types = json.optJSONArray("types");
        for (int i = 0; types != null && i < types.length(); i++) {
            if (FOOD_TYPES.contains(types.optString(i))) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static Place parsePlace(JSONObject json) {
        String id = text(json, "id");
        JSONObject displayName = json.optJSONObject("displayName");
        String name = displayName == null ? null : text(displayName, "text");
        JSONObject location = json.optJSONObject("location");
        double latitude = location == null ? Double.NaN : location.optDouble("latitude");
        double longitude = location == null ? Double.NaN : location.optDouble("longitude");
        if (id == null || name == null || Double.isNaN(latitude) || Double.isNaN(longitude)
                || CLOSED_FOR_GOOD.equals(json.optString("businessStatus"))) {
            return null;
        }
        String photoName = null;
        String author = null;
        String authorUri = null;
        JSONArray photos = json.optJSONArray("photos");
        JSONObject photo = photos == null ? null : photos.optJSONObject(0);
        if (photo != null) {
            photoName = text(photo, "name");
            JSONArray authors = photo.optJSONArray("authorAttributions");
            JSONObject first = authors == null ? null : authors.optJSONObject(0);
            if (first != null) {
                author = text(first, "displayName");
                authorUri = text(first, "uri");
            }
        }
        List<String> types = new ArrayList<>();
        JSONArray typeList = json.optJSONArray("types");
        for (int i = 0; typeList != null && i < typeList.length(); i++) {
            types.add(typeList.optString(i));
        }
        return new Place(id, name, latitude, longitude, text(json, "formattedAddress"), null,
                HalalStatus.UNKNOWN, photoName, author, authorUri,
                FoodKind.fromGoogle(text(json, "primaryType"), types));
    }

    @Nullable
    private static String text(JSONObject object, String key) {
        String value = object.isNull(key) ? "" : object.optString(key).trim();
        return value.isEmpty() ? null : value;
    }
}
