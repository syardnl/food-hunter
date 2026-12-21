package com.example.myapplication.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;

/** Puts the views of a row below each other when the text is too large to stand side by side. */
public final class StackedRow {

    /** Below this width, counted in units that grow with the text, a row is too narrow. */
    private static final float MIN_WIDTH = 300;

    private StackedRow() {
    }

    /** Use a divider for the gap, because it also works after the change. */
    public static void apply(@NonNull LinearLayout row) {
        if (!needed(row.getContext())) {
            return;
        }
        row.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams) child.getLayoutParams();
            if (params.weight > 0) { // It shared the width, and now it gets all of it.
                params.weight = 0;
                params.width = ViewGroup.LayoutParams.MATCH_PARENT;
                child.setLayoutParams(params);
            }
        }
    }

    /** Whether the text is too large, or the screen too narrow, for two things side by side. */
    public static boolean needed(@NonNull Context context) {
        Configuration screen = context.getResources().getConfiguration();
        return needed(screen.screenWidthDp, screen.fontScale);
    }

    static boolean needed(int screenWidthDp, float fontScale) {
        return screenWidthDp / fontScale < MIN_WIDTH;
    }
}
