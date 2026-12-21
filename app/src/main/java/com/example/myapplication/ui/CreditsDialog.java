package com.example.myapplication.ui;

import android.content.Context;
import android.text.method.LinkMovementMethod;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.text.HtmlCompat;

import com.example.myapplication.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Links to the providers named in every credits line. */
public final class CreditsDialog {

    private CreditsDialog() {
    }

    public static void showOnClick(@NonNull TextView creditsLine) {
        creditsLine.setOnClickListener(v -> show(v.getContext()));
    }

    private static void show(Context context) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.map_credits_title)
                .setMessage(HtmlCompat.fromHtml(context.getString(R.string.map_credits_links),
                        HtmlCompat.FROM_HTML_MODE_LEGACY))
                .setPositiveButton(R.string.action_close, null)
                .show();
        TextView message = dialog.findViewById(android.R.id.message);
        if (message != null) {
            message.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }
}
