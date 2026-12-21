package com.example.myapplication.ui;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ViewPhotoFieldBinding;
import com.example.myapplication.util.PermissionHelper;
import com.example.myapplication.viewmodel.PhotoDraft;
import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.util.function.Supplier;

/** Runs view_photo_field.xml. Create it as a field of the fragment, before the fragment starts. */
public final class PhotoField {

    private final Fragment fragment;
    private final Supplier<PhotoDraft> draft;
    private final ActivityResultLauncher<Uri> camera;
    private final ActivityResultLauncher<String> permission;

    /** @param draft asked for later, because view models do not exist yet at this moment */
    public PhotoField(@NonNull Fragment fragment, @NonNull Supplier<PhotoDraft> draft) {
        this.fragment = fragment;
        this.draft = draft;
        camera = fragment.registerForActivityResult(new ActivityResultContracts.TakePicture(),
                taken -> {
                    if (taken) {
                        draft.get().useCapture(file());
                    }
                });
        permission = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), this::onPermission);
    }

    /** Call from onViewCreated. */
    public void bind(@NonNull ViewPhotoFieldBinding views) {
        views.takePhotoButton.setOnClickListener(v -> takePhoto());
        views.removePhotoButton.setOnClickListener(v -> draft.get().remove());
        draft.get().getState().observe(fragment.getViewLifecycleOwner(), state -> {
            boolean hasPhoto = state.preview != null;
            views.photoPreview.setImageBitmap(state.preview);
            views.photoPreview.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
            views.takePhotoButton.setText(hasPhoto ? R.string.photo_retake : R.string.photo_take);
            views.takePhotoButton.setEnabled(!state.working);
            views.removePhotoButton.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
            views.removePhotoButton.setEnabled(!state.working);
            views.photoStatus.setVisibility(state.message == 0 ? View.GONE : View.VISIBLE);
            if (state.message != 0) {
                views.photoStatus.setText(state.message);
            }
        });
    }

    private void takePhoto() {
        Context context = fragment.requireContext();
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.CAMERA);
            return;
        }
        File file = file();
        File folder = file.getParentFile();
        if (folder != null) {
            folder.mkdirs();
        }
        try {
            camera.launch(FileProvider.getUriForFile(context, context.getPackageName() + ".files",
                    file));
        } catch (ActivityNotFoundException e) {
            draft.get().showMessage(R.string.photo_no_camera);
        }
    }

    private void onPermission(boolean granted) {
        if (granted) {
            takePhoto();
            return;
        }
        draft.get().showMessage(R.string.photo_permission_denied);
        if (!fragment.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            // Android will not ask again, so only the settings can change this.
            Snackbar.make(fragment.requireView(), R.string.photo_permission_denied,
                            Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_open_settings, v ->
                            PermissionHelper.openAppSettings(fragment.requireContext()))
                    .show();
        }
    }

    /** Always the same file, so the photo is found even if Android restarted the app meanwhile. */
    private File file() {
        return new File(fragment.requireContext().getCacheDir(), "camera/photo.jpg");
    }
}
