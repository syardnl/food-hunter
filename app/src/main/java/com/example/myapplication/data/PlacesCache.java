package com.example.myapplication.data;

import android.util.AtomicFile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.example.myapplication.model.Place;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Keeps the last nearby answer and opened places in the app's cache folder, for when the network
 * fails.
 */
class PlacesCache {

    private final File folder;
    private final AtomicFile file;

    PlacesCache(@NonNull File folder) {
        this.folder = folder;
        file = new AtomicFile(new File(folder, "geoapify_nearby.json"));
    }

    /** Remembers the details of one place, so that opening it again costs no request. */
    @WorkerThread
    void saveDetails(@NonNull String placeId, @NonNull String answer) {
        write(detailsFile(placeId), answer, System.currentTimeMillis());
    }

    /** Returns null if there is no copy or if it is older than maxAgeMillis. */
    @Nullable
    @WorkerThread
    Place loadDetails(@NonNull String placeId, long maxAgeMillis) {
        try {
            JSONObject json = read(detailsFile(placeId));
            boolean tooOld =
                    System.currentTimeMillis() - json.getLong("fetchedAt") > maxAgeMillis;
            List<Place> places = PlacesParser.parse(json.getString("answer"));
            return tooOld || places.isEmpty() ? null : places.get(0);
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    /** Place IDs are too long for a file name. */
    private AtomicFile detailsFile(String placeId) {
        return new AtomicFile(new File(folder, "geoapify_place_"
                + UUID.nameUUIDFromBytes(placeId.getBytes(StandardCharsets.UTF_8)) + ".json"));
    }

    @WorkerThread
    void save(@NonNull String answer, long fetchedAt) {
        write(file, answer, fetchedAt);
    }

    private static void write(AtomicFile file, String answer, long fetchedAt) {
        FileOutputStream out = null;
        try {
            String json = new JSONObject().put("fetchedAt", fetchedAt).put("answer", answer)
                    .toString();
            out = file.startWrite();
            out.write(json.getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
        } catch (IOException | JSONException e) {
            // Only the offline copy is lost.
            file.failWrite(out);
        }
    }

    /** Returns null if there is no usable copy. */
    @Nullable
    @WorkerThread
    PlacesResult load(@NonNull PlacesException.Reason problem) {
        try {
            JSONObject json = read(file);
            return new PlacesResult(PlacesParser.parse(json.getString("answer")),
                    json.getLong("fetchedAt"), problem);
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    private static JSONObject read(AtomicFile file) throws IOException, JSONException {
        return new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
    }
}
