package com.example.myapplication.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;

import java.util.Random;

/** A short burst of confetti for rewards. Draws nothing when animations are turned off. */
public class ConfettiView extends View {

    private static final int PIECES = 70;
    private static final long DURATION_MILLIS = 2400;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF piece = new RectF();
    private final Random random = new Random();
    private final int[] colours;
    private float[] x;
    private float[] y;
    private float[] speedX;
    private float[] speedY;
    private float[] spin;
    private float[] size;
    private int[] colour;
    private float progress;
    @Nullable
    private ValueAnimator animator;

    public ConfettiView(@NonNull Context context) {
        this(context, null);
    }

    public ConfettiView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        colours = new int[] {
                ContextCompat.getColor(context, R.color.purple),
                ContextCompat.getColor(context, R.color.gold),
                ContextCompat.getColor(context, R.color.flame),
                ContextCompat.getColor(context, R.color.mint),
                ContextCompat.getColor(context, R.color.purple_soft),
        };
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Starts a burst from the top middle once the view has a size. */
    public void burst() {
        if (!Motion.enabled(getContext())) {
            return;
        }
        if (getWidth() == 0) {
            post(this::burst);
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        x = new float[PIECES];
        y = new float[PIECES];
        speedX = new float[PIECES];
        speedY = new float[PIECES];
        spin = new float[PIECES];
        size = new float[PIECES];
        colour = new int[PIECES];
        for (int i = 0; i < PIECES; i++) {
            x[i] = getWidth() / 2f;
            y[i] = getHeight() * 0.2f;
            double angle = Math.toRadians(-90 + (random.nextFloat() - 0.5f) * 140);
            float speed = (0.6f + random.nextFloat()) * getWidth() * 0.9f;
            speedX[i] = (float) Math.cos(angle) * speed;
            speedY[i] = (float) Math.sin(angle) * speed;
            spin[i] = (random.nextFloat() - 0.5f) * 1440;
            size[i] = (4 + random.nextFloat() * 5) * density;
            colour[i] = colours[random.nextInt(colours.length)];
        }
        if (animator != null) {
            animator.cancel();
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(DURATION_MILLIS);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                x = null;
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (x == null) {
            return;
        }
        float seconds = progress * DURATION_MILLIS / 1000f;
        float gravity = getHeight() * 1.6f;
        // Fade out over the last third.
        int alpha = (int) (255 * Math.min(1f, (1f - progress) * 3f));
        for (int i = 0; i < PIECES; i++) {
            float drag = 1f / (1f + seconds * 1.5f);
            float px = x[i] + speedX[i] * seconds * drag;
            float py = y[i] + speedY[i] * seconds * drag + gravity * seconds * seconds / 2f;
            paint.setColor(colour[i]);
            paint.setAlpha(alpha);
            canvas.save();
            canvas.rotate(spin[i] * seconds, px, py);
            piece.set(px - size[i], py - size[i] / 2f, px + size[i], py + size[i] / 2f);
            canvas.drawRoundRect(piece, size[i] / 4f, size[i] / 4f, paint);
            canvas.restore();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }
}
