package net.kdt.pojavlaunch.customui;

import android.animation.Animator;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/** Small helpers that make the launcher feel alive: press feedback, entrances, pulses. */
public final class Motion {
    private Motion() {}

    /** Squishes the view while it is pressed and springs back when released. */
    public static void pressable(View v) {
        if (v == null) return;
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.93f).scaleY(0.93f).setDuration(90)
                            .setInterpolator(new DecelerateInterpolator()).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(320)
                            .setInterpolator(new OvershootInterpolator(3.2f)).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    /** Fades and slides views in one after another. */
    public static void entrance(View... views) {
        float dy = 36f * views[0].getResources().getDisplayMetrics().density;
        int i = 0;
        for (View v : views) {
            if (v == null) continue;
            v.setAlpha(0f);
            v.setTranslationY(dy);
            v.animate().alpha(1f).translationY(0f).setStartDelay(60L + i * 70L).setDuration(460)
                    .setInterpolator(new DecelerateInterpolator(2f)).start();
            i++;
        }
    }

    /** Gentle endless "breathing" scale. Cancel the returned animator when the view goes away. */
    public static Animator breathe(View v, float amount) {
        ValueAnimator a = ValueAnimator.ofFloat(1f, 1f + amount);
        a.setDuration(1300);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.addUpdateListener(an -> {
            float f = (float) an.getAnimatedValue();
            v.setScaleX(f);
            v.setScaleY(f);
        });
        a.start();
        return a;
    }
}
