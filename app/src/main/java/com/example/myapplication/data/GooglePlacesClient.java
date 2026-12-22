package com.example.myapplication.data;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.example.myapplication.BuildConfig;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * Sends requests to Google Places API (New). Never log a request or a network exception from
 * here: both can contain the API key.
 */
class GooglePlacesClient {

    /** Google's limit for one nearby search. */
    static final int MAX_RESULTS = 20;
    static final String[] FOOD_TYPES =
            {"restaurant", "fast_food_restaurant", "cafe", "food_court", "bakery"};

    private static final String HOST = "https://places.googleapis.com/v1/";
    /**
     * Only fields of the Pro tier, so a search does not cost the Enterprise price. The types
     * give the food type filter; prices and ratings would cost the Enterprise price.
     */
    private static final String PLACE_FIELDS = "id,displayName,location,formattedAddress,"
            + "photos,businessStatus,primaryType,types";
    private static final int TIMEOUT_MILLIS = 15_000;
    /** The widest circle Google accepts. */
    private static final long MAX_GOOGLE_RADIUS_METRES = 50_000;
    /** Sharp enough for the large photo on a phone screen. */
    private static final int PHOTO_PIXELS = 800;

    /** Lets Google check the app if the key is limited to it. Set by FoodHunterApp. */
    @Nullable
    private static String packageName;
    @Nullable
    private static String certificateSha1;

    /** Call once at start, so that a key limited to this Android app is accepted. */
    static void useApp(@NonNull Context context) {
        packageName = context.getPackageName();
        certificateSha1 = signatureSha1(context);
    }

    /** Food places within the circle, closest first, at most 20. */
    @NonNull
    @WorkerThread
    String nearby(double latitude, double longitude, double radiusMetres)
            throws PlacesException {
        GoogleBudget.spend(GoogleBudget.Kind.NEARBY);
        return request("places:searchNearby", prefixed(PLACE_FIELDS),
                nearbyBody(latitude, longitude, radiusMetres));
    }

    /**
     * Places whose name or kind matches the words, near the given point first. Google may also
     * return places further away or that are not food; the caller filters them.
     */
    @NonNull
    @WorkerThread
    String searchText(@NonNull String words, double latitude, double longitude,
            double radiusMetres) throws PlacesException {
        GoogleBudget.spend(GoogleBudget.Kind.TEXT);
        return request("places:searchText", prefixed(PLACE_FIELDS),
                textBody(words, latitude, longitude, radiusMetres));
    }

    /** One place by its Google place ID. */
    @NonNull
    @WorkerThread
    String details(@NonNull String placeId) throws PlacesException {
        GoogleBudget.spend(GoogleBudget.Kind.DETAILS);
        try {
            return request("places/" + URLEncoder.encode(placeId, "UTF-8") + "?languageCode=en",
                    PLACE_FIELDS, null);
        } catch (IOException e) {
            throw new PlacesException(PlacesException.Reason.NOT_FOUND);
        }
    }

    /**
     * The JPEG or PNG bytes of a place photo. Always one size, so a thumbnail and the large
     * photo of the same place cost one request together.
     */
    @NonNull
    @WorkerThread
    static byte[] photo(@NonNull String photoName) throws PlacesException {
        GoogleBudget.spend(GoogleBudget.Kind.PHOTO);
        int size = PHOTO_PIXELS;
        HttpURLConnection connection = open(HOST + photoName + "/media?maxWidthPx=" + size
                + "&maxHeightPx=" + size);
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new PlacesException(GeoapifyClient.reasonFor(status));
            }
            return readAll(connection.getInputStream());
        } catch (IOException e) {
            throw new PlacesException(PlacesException.Reason.NETWORK);
        } finally {
            connection.disconnect();
        }
    }

    @NonNull
    static String nearbyBody(double latitude, double longitude, double radiusMetres) {
        try {
            JSONObject centre = new JSONObject().put("latitude", latitude)
                    .put("longitude", longitude);
            return new JSONObject()
                    .put("includedTypes", new JSONArray(FOOD_TYPES))
                    .put("maxResultCount", MAX_RESULTS)
                    .put("rankPreference", "DISTANCE")
                    .put("languageCode", "en")
                    .put("locationRestriction", new JSONObject().put("circle",
                            new JSONObject().put("center", centre)
                                    .put("radius", Math.min(MAX_GOOGLE_RADIUS_METRES,
                                            Math.round(radiusMetres)))))
                    .toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e); // Only numbers and fixed texts are used.
        }
    }

    @NonNull
    static String textBody(@NonNull String words, double latitude, double longitude,
            double radiusMetres) {
        try {
            JSONObject centre = new JSONObject().put("latitude", latitude)
                    .put("longitude", longitude);
            JSONObject body = new JSONObject()
                    .put("textQuery", words)
                    .put("pageSize", MAX_RESULTS)
                    .put("languageCode", "en");
            // Wider than Google allows means "anywhere": the words alone decide, such as
            // "nasi lemak Penang". Otherwise Google allows only a rectangle as a hard limit, so
            // the distance filter of the app removes what is too far.
            if (radiusMetres <= MAX_GOOGLE_RADIUS_METRES) {
                body.put("locationBias", new JSONObject().put("circle",
                        new JSONObject().put("center", centre)
                                .put("radius", Math.round(radiusMetres))));
            }
            return body.toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String prefixed(String fields) {
        StringBuilder out = new StringBuilder();
        for (String field : fields.split(",")) {
            out.append(out.length() == 0 ? "" : ",").append("places.").append(field);
        }
        return out.toString();
    }

    /** @param body null for a GET request */
    private static String request(String path, String fieldMask, @Nullable String body)
            throws PlacesException {
        HttpURLConnection connection = open(HOST + path);
        try {
            connection.setRequestProperty("X-Goog-FieldMask", fieldMask);
            if (body != null) {
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new PlacesException(GeoapifyClient.reasonFor(status));
            }
            return new String(readAll(connection.getInputStream()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PlacesException(PlacesException.Reason.NETWORK);
        } finally {
            connection.disconnect();
        }
    }

    private static HttpURLConnection open(String address) throws PlacesException {
        if (BuildConfig.GOOGLE_MAPS_API_KEY.isEmpty()) {
            throw new PlacesException(PlacesException.Reason.NO_KEY);
        }
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            // In a header, so the key never appears in an address.
            connection.setRequestProperty("X-Goog-Api-Key", BuildConfig.GOOGLE_MAPS_API_KEY);
            if (packageName != null && certificateSha1 != null) {
                connection.setRequestProperty("X-Android-Package", packageName);
                connection.setRequestProperty("X-Android-Cert", certificateSha1);
            }
            return connection;
        } catch (IOException e) {
            throw new PlacesException(PlacesException.Reason.NETWORK);
        }
    }

    private static byte[] readAll(InputStream input) throws IOException {
        try (InputStream in = input) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) {
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        }
    }

    /** The SHA-1 of the certificate that signed this app, in upper-case hex without colons. */
    @Nullable
    @SuppressWarnings("deprecation") // GET_SIGNATURES is the only way before Android 9.
    private static String signatureSha1(Context context) {
        try {
            PackageManager manager = context.getPackageManager();
            Signature[] signatures;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo info = manager.getPackageInfo(context.getPackageName(),
                        PackageManager.GET_SIGNING_CERTIFICATES);
                signatures = info.signingInfo == null ? null
                        : info.signingInfo.getApkContentsSigners();
            } else {
                signatures = manager.getPackageInfo(context.getPackageName(),
                        PackageManager.GET_SIGNATURES).signatures;
            }
            if (signatures == null || signatures.length == 0) {
                return null;
            }
            byte[] digest = MessageDigest.getInstance("SHA-1")
                    .digest(signatures[0].toByteArray());
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format(Locale.ROOT, "%02X", b));
            }
            return hex.toString();
        } catch (PackageManager.NameNotFoundException | NoSuchAlgorithmException e) {
            return null;
        }
    }
}
