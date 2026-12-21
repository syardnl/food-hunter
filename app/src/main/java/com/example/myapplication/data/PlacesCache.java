package com.example.myapplication.data;

import android.util.AtomicFile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Keeps the last nearby answer in the app's cache folder, for when the network fails. */
class PlacesCache {

    private final AtomicFile file;

    PlacesCache(@NonNull File folder) {
        file = new AtomicFile(new File(folder, "geoapify_nearby.json"));
    }

    @WorkerThread
    void save(@NonNull String answer, long fetchedAt) {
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
            JSONObject json =
                    new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
            return new PlacesResult(PlacesParser.parse(json.getString("answer")),
                    json.getLong("fetchedAt"), problem);
        } catch (IOException | JSONException e) {
            return null;
        }
    }
}
