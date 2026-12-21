package com.example.myapplication.ui.qr;

import android.app.Dialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.example.myapplication.R;
import com.example.myapplication.databinding.DialogQrShareBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Shows the QR code of a spot. Guests can use it too, and it never gives points. */
public class QrShareDialog extends DialogFragment {

    private static final String ARG_SPOT_KEY = "spotKey";
    private static final String ARG_NAME = "name";
    private static final int IMAGE_PIXELS = 1024;

    public static void show(@NonNull FragmentManager manager, @NonNull String spotKey,
            @NonNull String name) {
        if (manager.findFragmentByTag(ARG_SPOT_KEY) != null) {
            return; // Two quick taps.
        }
        Bundle arguments = new Bundle();
        arguments.putString(ARG_SPOT_KEY, spotKey);
        arguments.putString(ARG_NAME, name);
        QrShareDialog dialog = new QrShareDialog();
        dialog.setArguments(arguments);
        dialog.showNow(manager, ARG_SPOT_KEY);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        String name = requireArguments().getString(ARG_NAME);
        Bitmap qr = QrImage.bitmap(requireArguments().getString(ARG_SPOT_KEY), IMAGE_PIXELS);
        DialogQrShareBinding binding = DialogQrShareBinding.inflate(getLayoutInflater());
        binding.qrImage.setImageBitmap(qr);
        binding.qrImage.setContentDescription(getString(R.string.qr_image, name));
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.qr_dialog_title, name))
                .setView(binding.getRoot())
                .setPositiveButton(R.string.qr_share_image, (dialog, which) -> share(qr, name))
                .setNegativeButton(R.string.action_close, null)
                .create();
    }

    private void share(Bitmap qr, String name) {
        File file = new File(requireContext().getCacheDir(), "qr/food_hunter_qr.png");
        File folder = file.getParentFile();
        if (folder != null) {
            folder.mkdirs();
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            qr.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            Toast.makeText(requireContext(), R.string.qr_share_failed, Toast.LENGTH_LONG).show();
            return;
        }
        Uri uri = FileProvider.getUriForFile(requireContext(),
                requireContext().getPackageName() + ".files", file);
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_TEXT, getString(R.string.qr_share_text, name))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri(null, uri)); // Lets the share sheet show a preview.
        startActivity(Intent.createChooser(send, getString(R.string.qr_share_image)));
    }
}
