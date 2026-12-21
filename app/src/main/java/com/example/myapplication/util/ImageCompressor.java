package com.example.myapplication.util;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;
import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

/** Makes camera photos small enough for one Firestore document. */
public final class ImageCompressor {

    /** Below 200 KB. firestore.rules refuses anything larger. */
    public static final int MAX_BYTES = 200_000;
    static final int MAX_SIDE = 1280;

    private static final int[] QUALITIES = {85, 75, 65, 55};
    private static final float SHRINK_STEP = 0.75f;

    private ImageCompressor() {
    }

    /**
     * Returns an upright JPEG. The original's metadata, such as where it was taken, is not copied.
     *
     * @throws IOException if the file is not a usable image
     */
    @NonNull
    @WorkerThread
    public static byte[] compress(@NonNull File photo) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(photo.getPath(), options);
        int longSide = Math.max(options.outWidth, options.outHeight);
        if (longSide <= 0) {
            throw new IOException("Not an image");
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = sampleSize(longSide, MAX_SIDE);
        Bitmap decoded = BitmapFactory.decodeFile(photo.getPath(), options);
        if (decoded == null) {
            throw new IOException("Not an image");
        }
        ExifInterface exif = new ExifInterface(photo);
        Bitmap image = transform(decoded, scale(decoded, MAX_SIDE), exif.getRotationDegrees(),
                exif.isFlipped());
        while (true) {
            for (int quality : QUALITIES) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                image.compress(Bitmap.CompressFormat.JPEG, quality, out);
                if (out.size() <= MAX_BYTES) {
                    return out.toByteArray();
                }
            }
            image = transform(image, SHRINK_STEP, 0, false);
        }
    }

    /** The largest power of two that still leaves at least the target size. */
    public static int sampleSize(int longSide, int target) {
        int sample = 1;
        while (longSide / (sample * 2) >= target) {
            sample *= 2;
        }
        return sample;
    }

    private static float scale(Bitmap image, int maxSide) {
        return Math.min(1f, (float) maxSide / Math.max(image.getWidth(), image.getHeight()));
    }

    private static Bitmap transform(Bitmap image, float scale, int degrees, boolean flipped) {
        Matrix matrix = new Matrix();
        matrix.postScale(flipped ? -scale : scale, scale);
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), matrix,
                true);
    }
}
