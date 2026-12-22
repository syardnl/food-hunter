package com.example.myapplication.ui;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.provider.Settings;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.myapplication.R;

/** The few small animations of the game layer. Each one is skipped when animations are off. */
public final class Motion {

    /** Turns a number into the text to show while it counts. */
    public interface NumberText {
        @NonNull
        String of(int value);
    }

    private Motion() {
    }

    /** False when the user turned animations off in the developer or accessibility settings. */
    public static boolean enabled(@NonNull Context context) {
        return Settings.Global.getFloat(context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
    }

    /** Counts a number up from {@code from} to {@code to}. */
    public static void countUp(@NonNull TextView view, int from, int to,
            @NonNull NumberText text) {
        Object running = view.getTag(R.id.motion_count);
        if (running instanceof ValueAnimator) {
            ((ValueAnimator) running).cancel();
        }
        if (from == to || !enabled(view.getContext())) {
            view.setText(text.of(to));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt(from, to);
        animator.setDuration(Math.min(1200, 400 + Math.abs(to - from) * 4L));
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> view.setText(text.of((int) a.getAnimatedValue())));
        view.setTag(R.id.motion_count, animator);
        animator.start();
    }

    /**
     * The pet's idle wobble: it breathes from the bottom up and sways a little, like a game
     * character waiting for the next round. Stops when the view goes.
     */
    public static void stance(@NonNull View view) {
        if (!enabled(view.getContext()) || view.getTag(R.id.motion_bob) != null) {
            return;
        }
        // Grow and sway from the feet, not from the middle.
        view.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight,
                oldBottom) -> {
            v.setPivotX((right - left) / 2f);
            v.setPivotY(bottom - top);
        });
        float lift = view.getResources().getDimension(R.dimen.pet_bob);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                loop(ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 1.03f), 700),
                loop(ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 0.985f), 700),
                loop(ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, 0f, -lift / 2), 700),
                loop(ObjectAnimator.ofFloat(view, View.ROTATION, -1.5f, 1.5f), 1400));
        view.setTag(R.id.motion_bob, set);
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View v) {
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View v) {
                set.cancel();
                v.setTag(R.id.motion_bob, null);
                v.removeOnAttachStateChangeListener(this);
            }
        });
        set.start();
    }

    private static ObjectAnimator loop(@NonNull ObjectAnimator animator, long millis) {
        animator.setDuration(millis);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        return animator;
    }

    /**
     * A playful pounce: the pet lunges forward and snaps back, and a burst pops in front of it.
     * With animations off, nothing moves.
     */
    public static void pounce(@NonNull View pet, @NonNull View burst) {
        if (!enabled(pet.getContext())) {
            return;
        }
        float reach = -pet.getWidth() * 0.08f;
        pet.animate().cancel();
        pet.animate().translationX(reach).rotation(-4f).setDuration(90)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> pet.animate().translationX(0f).rotation(0f)
                        .setDuration(260).setInterpolator(new OvershootInterpolator(1.6f)))
                .start();
        burst.animate().cancel();
        burst.setVisibility(View.VISIBLE);
        burst.setAlpha(1f);
        burst.setScaleX(0.2f);
        burst.setScaleY(0.2f);
        burst.setRotation(0f);
        burst.animate().scaleX(1.25f).scaleY(1.25f).rotation(25f).setStartDelay(70)
                .setDuration(180).setInterpolator(new OvershootInterpolator(2f))
                .withEndAction(() -> burst.animate().alpha(0f).setStartDelay(60).setDuration(220)
                        .withEndAction(() -> burst.setVisibility(View.INVISIBLE)))
                .start();
    }

    /** Grows in from small with a little bounce. */
    public static void pop(@NonNull View view, long delayMillis) {
        if (!enabled(view.getContext())) {
            return;
        }
        view.setScaleX(0.4f);
        view.setScaleY(0.4f);
        view.setAlpha(0f);
        view.animate().scaleX(1f).scaleY(1f).alpha(1f)
                .setStartDelay(delayMillis)
                .setDuration(450)
                .setInterpolator(new OvershootInterpolator(2.2f))
                .start();
    }
}
