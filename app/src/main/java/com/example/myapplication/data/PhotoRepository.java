package com.example.myapplication.data;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.example.myapplication.util.ImageCompressor;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.Blob;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Small photos kept in their own Firestore documents, because the project has no Cloud Storage,
 * and photos of Google places. Lists load them only for the rows that are visible.
 */
public class PhotoRepository {

    private static final String TAG = "PhotoRepository";
    private static final Executor EXECUTOR = Executors.newFixedThreadPool(2);
    /** Shared by all screens. Sizes are in KB. */
    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount() / 1024;
                }
            };

    /**
     * Downloaded Google photos, in memory only: Google's terms do not allow saving them, and each
     * download uses the small free monthly amount. Sizes are in KB.
     */
    private static final LruCache<String, byte[]> GOOGLE_BYTES =
            new LruCache<String, byte[]>(16 * 1024) {
                @Override
                protected int sizeOf(String key, byte[] value) {
                    return Math.max(1, value.length / 1024);
                }
            };

    private final FirebaseFirestore firestore;

    public PhotoRepository() {
        firestore = FirebaseFirestore.getInstance();
    }

    /** @param longSidePixels how large it will be shown; the bitmap can be up to twice as large */
    @NonNull
    public Task<Bitmap> load(@NonNull Photo photo, int longSidePixels) {
        String cacheKey = photo + "/" + longSidePixels;
        Bitmap cached = CACHE.get(cacheKey);
        if (cached != null) {
            return Tasks.forResult(cached);
        }
        if (photo.fromGoogle) {
            // Kept in memory only, because Google's terms do not allow saving its photos.
            return Tasks.call(EXECUTOR, () -> {
                try {
                    Bitmap bitmap = decode(googlePhoto(photo.path), longSidePixels);
                    if (bitmap == null) {
                        throw new IOException("No usable photo");
                    }
                    CACHE.put(cacheKey, bitmap);
                    return bitmap;
                } catch (PlacesException e) {
                    // Only the reason: the request itself carries the API key.
                    Log.w(TAG, "Google photo failed: " + e.reason);
                    throw e;
                } catch (IOException | RuntimeException e) {
                    Log.w(TAG, "Google photo could not be read: " + e.getClass().getSimpleName());
                    throw e;
                }
            });
        }
        return firestore.document(photo.path).get().continueWith(EXECUTOR, task -> {
            Blob data = task.getResult().getBlob("data");
            Bitmap bitmap = data == null ? null : decode(data.toBytes(), longSidePixels);
            if (bitmap == null) {
                throw new IOException("No usable photo");
            }
            CACHE.put(cacheKey, bitmap);
            return bitmap;
        });
    }

    /** The photo's bytes, from memory if it was already downloaded in this session. */
    @WorkerThread
    private static byte[] googlePhoto(String name) throws PlacesException {
        synchronized (GOOGLE_BYTES) {
            byte[] saved = GOOGLE_BYTES.get(name);
            if (saved != null) {
                return saved;
            }
        }
        byte[] downloaded = GooglePlacesClient.photo(name);
        synchronized (GOOGLE_BYTES) {
            GOOGLE_BYTES.put(name, downloaded);
        }
        return downloaded;
    }

    private static Bitmap decode(byte[] jpeg, int longSidePixels) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, options);
        options.inJustDecodeBounds = false;
        options.inSampleSize = ImageCompressor.sampleSize(
                Math.max(options.outWidth, options.outHeight), Math.max(1, longSidePixels));
        return BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, options);
    }

    /**
     * Changes a photo in the same transaction as its spot or review, so neither is ever saved
     * without the other. The rules check that hasPhoto in the parent document matches.
     */
    static void apply(@NonNull Transaction transaction, @NonNull DocumentReference photo,
            @NonNull String ownerId, @NonNull PhotoChange change, boolean hadPhoto) {
        if (change.jpeg != null) {
            Map<String, Object> document = new HashMap<>();
            document.put("ownerId", ownerId);
            document.put("data", Blob.fromBytes(change.jpeg));
            document.put("updatedAt", FieldValue.serverTimestamp());
            transaction.set(photo, document);
        } else if (hadPhoto && !change.hasPhotoAfter(true)) {
            transaction.delete(photo);
        }
    }
}
