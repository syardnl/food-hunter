package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Route;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Reads the GeoJSON answer of Geoapify's routing API. */
final class RouteParser {

    private RouteParser() {
    }

    @NonNull
    static Route parse(@NonNull String json) throws JSONException {
        JSONArray features = new JSONObject(json).getJSONArray("features");
        if (features.length() == 0) {
            throw new JSONException("No route");
        }
        JSONObject feature = features.getJSONObject(0);
        JSONObject properties = feature.getJSONObject("properties");
        // A MultiLineString with one line per leg; two waypoints give one leg.
        JSONArray lines = feature.getJSONObject("geometry").getJSONArray("coordinates");
        List<double[]> points = new ArrayList<>();
        for (int line = 0; line < lines.length(); line++) {
            JSONArray coordinates = lines.getJSONArray(line);
            for (int i = 0; i < coordinates.length(); i++) {
                JSONArray point = coordinates.getJSONArray(i);
                points.add(new double[]{point.getDouble(1), point.getDouble(0)});
            }
        }
        double[] latitudes = new double[points.size()];
        double[] longitudes = new double[points.size()];
        for (int i = 0; i < points.size(); i++) {
            latitudes[i] = points.get(i)[0];
            longitudes[i] = points.get(i)[1];
        }
        List<Route.Step> steps = new ArrayList<>();
        JSONArray legs = properties.optJSONArray("legs");
        if (legs != null && legs.length() > 0) {
            JSONArray rawSteps = legs.getJSONObject(0).optJSONArray("steps");
            for (int i = 0; rawSteps != null && i < rawSteps.length(); i++) {
                JSONObject step = rawSteps.getJSONObject(i);
                JSONObject instruction = step.optJSONObject("instruction");
                String text = instruction == null ? "" : instruction.optString("text", "");
                if (!text.isEmpty()) {
                    steps.add(new Route.Step(text, Math.min(step.optInt("from_index", 0),
                            points.size() - 1)));
                }
            }
        }
        try {
            return new Route(latitudes, longitudes, properties.optDouble("distance", 0),
                    properties.optDouble("time", 0), steps);
        } catch (IllegalArgumentException e) {
            throw new JSONException("Route too short");
        }
    }
}
