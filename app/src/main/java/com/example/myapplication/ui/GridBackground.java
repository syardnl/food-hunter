package com.example.myapplication.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;

/** The app's backdrop: a purple sheet of small white squares, like graph paper. */
public final class GridBackground {

    private GridBackground() {
    }

    @NonNull
    public static Drawable create(@NonNull Context context) {
        int cell = context.getResources().getDimensionPixelSize(R.dimen.grid_cell);
        float line = context.getResources().getDimension(R.dimen.grid_line);
        // One cell with a line along its top and left edge; repeating it draws the whole grid.
        Bitmap tile = Bitmap.createBitmap(cell, cell, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(tile);
        canvas.drawColor(ContextCompat.getColor(context, R.color.screen_background));
        Paint paint = new Paint();
        paint.setColor(ContextCompat.getColor(context, R.color.grid_line));
        canvas.drawRect(0, 0, cell, line, paint);
        canvas.drawRect(0, line, line, cell, paint);
        BitmapDrawable drawable = new BitmapDrawable(context.getResources(), tile);
        drawable.setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        return drawable;
    }
}
