package com.bmarpc.acpsiam.bdictionarydev.helpers;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.Path;
import android.os.Build;
import android.provider.Settings;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import androidx.appcompat.widget.AppCompatImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.OneShotPreDrawListener;
import androidx.lifecycle.ViewModel;

import com.airbnb.lottie.LottieAnimationView;
import com.airbnb.lottie.LottieComposition;

/** Retains only a single outgoing frame across the theme change, never a View or Activity. */
public final class ThemeTransition extends ViewModel {
    private Bitmap previous;
    private LottieComposition composition;
    private boolean fromDark;

    /** A growing cutout reveals the new theme without blending light and dark text. */
    private static final class OutgoingScreen extends AppCompatImageView {
        private final Path mask = new Path();
        private float x, y, maxRadius, progress;

        OutgoingScreen(AppCompatActivity host) {
            super(host);
            setScaleType(ScaleType.FIT_XY);
        }

        void setOrigin(Rect button) {
            x = button.exactCenterX();
            y = button.exactCenterY();
            maxRadius = (float) Math.hypot(Math.max(x, getWidth() - x),
                    Math.max(y, getHeight() - y)) + 1;
        }

        void reveal(float fraction) {
            progress = fraction;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            if (progress == 0f) {
                super.onDraw(canvas);
                return;
            }
            mask.rewind();
            mask.setFillType(Path.FillType.EVEN_ODD);
            mask.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
            mask.addCircle(x, y, maxRadius * progress, Path.Direction.CW);
            int save = canvas.save();
            canvas.clipPath(mask);
            super.onDraw(canvas);
            canvas.restoreToCount(save);
        }
    }

    public static boolean motionEnabled(AppCompatActivity activity) {
        if (Build.VERSION.SDK_INT >= 26) return ValueAnimator.areAnimatorsEnabled();
        return Settings.Global.getFloat(activity.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f;
    }

    public void capture(AppCompatActivity host, LottieAnimationView toggle, boolean dark) {
        ViewGroup root = host.findViewById(android.R.id.content);
        previous = null;
        composition = null;
        if (!motionEnabled(host) || root.getWidth() == 0 || root.getHeight() == 0) return;
        // Bound the temporary bitmap to about 8 MiB even on tablets.
        float scale = Math.min(1f, (float) Math.sqrt(2000000d / root.getWidth() / root.getHeight()));
        try {
            Bitmap frame = Bitmap.createBitmap(Math.max(1, Math.round(root.getWidth() * scale)),
                    Math.max(1, Math.round(root.getHeight() * scale)), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(frame);
            canvas.scale(scale, scale);
            if (toggle != null) {
                composition = toggle.getComposition();
                fromDark = dark;
                toggle.setAlpha(0f);
            }
            root.draw(canvas);
            previous = frame;
        } catch (IllegalArgumentException | IllegalStateException | OutOfMemoryError ignored) {
            // A device with too little graphics memory can still switch themes.
            previous = null;
        } finally {
            if (toggle != null) toggle.setAlpha(1f);
        }
    }

    public ValueAnimator reveal(AppCompatActivity host, LottieAnimationView toggle, boolean dark) {
        Bitmap frame = previous;
        LottieComposition animation = composition;
        previous = null;
        composition = null;
        toggle.setProgress(dark ? 1f : 0f);
        if (frame == null || !motionEnabled(host)) return null;

        ViewGroup root = host.findViewById(android.R.id.content);
        boolean changeMode = animation != null && fromDark != dark;
        toggle.setEnabled(false);
        ValueAnimator fade = ValueAnimator.ofFloat(0f, 1f);
        fade.setDuration(changeMode ? 540 : 260);
        fade.setInterpolator(new LinearInterpolator());
        OneShotPreDrawListener.add(root, () -> {
            OutgoingScreen old = new OutgoingScreen(host);
            old.setImageBitmap(frame);
            old.layout(0, 0, root.getWidth(), root.getHeight());
            root.getOverlay().add(old);
            // Draw the switch above both themes. The old snapshot omits the switch.
            LottieAnimationView moving = new LottieAnimationView(host);
            if (changeMode) {
                Rect bounds = new Rect(0, 0, toggle.getWidth(), toggle.getHeight());
                root.offsetDescendantRectToMyCoords(toggle, bounds);
                old.setOrigin(bounds);
                moving.setComposition(animation);
                moving.setScaleType(AppCompatImageView.ScaleType.FIT_CENTER);
                moving.layout(bounds.left, bounds.top, bounds.right, bounds.bottom);
                moving.setProgress(dark ? 0f : 1f);
                toggle.setAlpha(0f);
                root.getOverlay().add(moving);
            }
            fade.addUpdateListener(a -> {
                float t = a.getAnimatedFraction();
                float eased = t * t * (3f - 2f * t);
                if (changeMode) {
                    old.reveal(eased);
                    moving.setProgress(dark ? t : 1f - t);
                } else {
                    old.setAlpha(1f - eased);
                }
            });
            fade.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animator) {
                    root.getOverlay().remove(old);
                    old.setImageDrawable(null);
                    if (changeMode) root.getOverlay().remove(moving);
                    toggle.setAlpha(1f);
                    toggle.setEnabled(true);
                }
            });
            fade.start();
        });
        return fade;
    }
}
