package com.example.myapplication.data;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.example.myapplication.BuildConfig;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * Sends route requests to Geoapify, which plans the in-app directions. Food places come from
 * GooglePlacesClient. Never log a request address or a network exception from here: both
 * can contain the API key.
 */
class GeoapifyClient {

    private static final String ROUTING_HOST = "https://api.geoapify.com/v1/";
    private static final int TIMEOUT_MILLIS = 15_000;

    /** Costs 1 credit. Returns GeoJSON with the path and turn-by-turn steps. */
    @NonNull
    @WorkerThread
    String route(double fromLatitude, double fromLongitude, double toLatitude,
            double toLongitude, @NonNull String mode) throws PlacesException {
        return get(ROUTING_HOST, routePath(fromLatitude, fromLongitude, toLatitude, toLongitude,
                mode));
    }

    @NonNull
    static String routePath(double fromLatitude, double fromLongitude, double toLatitude,
            double toLongitude, @NonNull String mode) {
        // Routing waypoints are written latitude first.
        return String.format(Locale.ROOT, "routing?waypoints=%.6f,%.6f|%.6f,%.6f&mode=%s&lang=en",
                fromLatitude, fromLongitude, toLatitude, toLongitude, mode);
    }

    @NonNull
    static PlacesException.Reason reasonFor(int httpStatus) {
        switch (httpStatus) {
            case 400:
            case 404:
                return PlacesException.Reason.NOT_FOUND;
            case 401:
            case 403:
                return PlacesException.Reason.KEY_REJECTED;
            case 402:
            case 429:
                return PlacesException.Reason.DAILY_LIMIT;
            default:
                return PlacesException.Reason.BAD_ANSWER;
        }
    }

    private static String get(String host, String path) throws PlacesException {
        if (BuildConfig.GEOAPIFY_API_KEY.isEmpty()) {
            throw new PlacesException(PlacesException.Reason.NO_KEY);
        }
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(
                    host + path + "&apiKey=" + BuildConfig.GEOAPIFY_API_KEY).openConnection();
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new PlacesException(reasonFor(status));
            }
            return readAll(connection.getInputStream());
        } catch (IOException e) {
            // Only the kind of problem: the message can contain the address with the key.
            Log.w("GeoapifyClient", "Request failed: " + e.getClass().getSimpleName());
            throw new PlacesException(PlacesException.Reason.NETWORK);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readAll(InputStream input) throws IOException {
        try (InputStream in = input) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) {
                out.write(buffer, 0, count);
            }
            return out.toString("UTF-8");
        }
    }
}
