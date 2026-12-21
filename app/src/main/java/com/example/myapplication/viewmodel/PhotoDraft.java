package com.example.myapplication.viewmodel;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.myapplication.R;
import com.example.myapplication.data.PhotoChange;
import com.example.myapplication.util.ImageCompressor;
import com.google.android.gms.tasks.Tasks;

import java.io.File;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** The photo of a form that is not saved yet. A view model owns it, so it survives rotation. */
public final class PhotoDraft {

    public static final class State {

        @Nullable
        public final Bitmap preview;
        public final boolean working;
        /** 0 if there is nothing to say. */
        @StringRes
        public final int message;

        private State(@Nullable Bitmap preview, boolean working, @StringRes int message) {
            this.preview = preview;
            this.working = working;
            this.message = message;
        }
    }

    private static final Executor EXECUTOR = Executors.newSingleThreadExecutor();

    /** The photo is below 200 KB, so it fits into the state that Android keeps for a form. */
    private static final String KEY_CHANGE = "photoChange";

    private final SavedStateHandle saved;
    private final MutableLiveData<State> state;
    private PhotoChange change;

    /** @param saved the photo survives there when Android closes the app in the background */
    public PhotoDraft(@NonNull SavedStateHandle saved) {
        this.saved = saved;
        change = PhotoChange.fromSaved(saved.get(KEY_CHANGE));
        byte[] jpeg = saved.get(KEY_CHANGE);
        state = new MutableLiveData<>(new State(jpeg == null || jpeg.length == 0 ? null
                : BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length), false, 0));
    }

    private void setChange(PhotoChange newChange) {
        change = newChange;
        saved.set(KEY_CHANGE, newChange.toSaved());
    }

    @NonNull
    public LiveData<State> getState() {
        return state;
    }

    @NonNull
    public PhotoChange getChange() {
        return change;
    }

    public boolean isWorking() {
        return state.getValue().working;
    }

    /** Shows the photo that is already saved, unless the user has changed it meanwhile. */
    public void showSaved(@NonNull Bitmap photo) {
        if (change == PhotoChange.KEEP && !isWorking()) {
            state.setValue(new State(photo, false, 0));
        }
    }

    /** Compresses the camera's file in the background and then deletes it. */
    public void useCapture(@NonNull File file) {
        Bitmap previous = state.getValue().preview;
        state.setValue(new State(previous, true, R.string.photo_working));
        Tasks.call(EXECUTOR, () -> {
            try {
                return ImageCompressor.compress(file);
            } finally {
                // The app has its own small copy, and the original can contain a location.
                file.delete();
            }
        }).addOnSuccessListener(jpeg -> {
            setChange(PhotoChange.replaceWith(jpeg));
            state.setValue(new State(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length), false,
                    0));
        }).addOnFailureListener(
                e -> state.setValue(new State(previous, false, R.string.photo_failed)));
    }

    public void remove() {
        setChange(PhotoChange.REMOVE);
        state.setValue(new State(null, false, 0));
    }

    public void showMessage(@StringRes int message) {
        state.setValue(new State(state.getValue().preview, false, message));
    }
}
