package com.example.myapplication.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.UiSettings;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.MapStyleOptions;

/** Settings shared by every Google map in the app. */
public final class MapStyles {

    private static final float DOT_RADIUS_DP = 8;
    private static final float DOT_STROKE_DP = 3;

    private MapStyles() {
    }

    /**
     * A calm purple style without Google's own shop icons, so the app's markers stand out.
     * Google's logo stays visible, as its terms require.
     */
    public static void setUp(@NonNull Context context, @NonNull GoogleMap map) {
        map.setMapStyle(MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style));
        map.setIndoorEnabled(false);
        map.setBuildingsEnabled(false);
        UiSettings settings = map.getUiSettings();
        settings.setRotateGesturesEnabled(false);
        settings.setTiltGesturesEnabled(false);
        settings.setCompassEnabled(false);
        settings.setMapToolbarEnabled(false); // It would open the Google Maps app.
        settings.setMyLocationButtonEnabled(false);
        settings.setZoomControlsEnabled(false);
        settings.setIndoorLevelPickerEnabled(false);
    }

    /** A purple dot with a white edge, used for the user and the search centre. */
    @NonNull
    public static Bitmap dot(@NonNull Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        float radius = DOT_RADIUS_DP * density;
        float stroke = DOT_STROKE_DP * density;
        int size = (int) Math.ceil(2 * (radius + stroke));
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(ContextCompat.getColor(context, R.color.white));
        canvas.drawCircle(size / 2f, size / 2f, radius + stroke, paint);
        paint.setColor(ContextCompat.getColor(context, R.color.purple));
        canvas.drawCircle(size / 2f, size / 2f, radius, paint);
        return bitmap;
    }

    /** A marker image from a vector drawable. */
    @NonNull
    public static BitmapDescriptor icon(@NonNull Context context, @DrawableRes int drawable) {
        return BitmapDescriptorFactory.fromBitmap(bitmap(context, drawable));
    }

    @NonNull
    public static Bitmap bitmap(@NonNull Context context, @DrawableRes int drawable) {
        Drawable image = AppCompatResources.getDrawable(context, drawable);
        if (image == null) {
            throw new IllegalArgumentException("No drawable");
        }
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, image.getIntrinsicWidth()),
                Math.max(1, image.getIntrinsicHeight()), Bitmap.Config.ARGB_8888);
        image.setBounds(0, 0, bitmap.getWidth(), bitmap.getHeight());
        image.draw(new Canvas(bitmap));
        return bitmap;
    }
}
