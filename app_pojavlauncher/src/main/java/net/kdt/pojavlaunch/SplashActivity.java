package net.kdt.pojavlaunch;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;

/** Branded splash: animates a progress bar, then hands over to the normal start-up flow. */
public class SplashActivity extends AppCompatActivity {
    private ValueAnimator mAnimator;
    private boolean mStarted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        net.kdt.pojavlaunch.customui.ThemeManager.apply(this);
        setContentView(R.layout.activity_splash);
        ProgressBar bar = findViewById(R.id.splash_progress);
        mAnimator = ValueAnimator.ofInt(0, 100).setDuration(1400);
        mAnimator.addUpdateListener(a -> bar.setProgress((Integer) a.getAnimatedValue()));
        mAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                launchMain();
            }
        });
        mAnimator.start();
    }

    private void launchMain() {
        if (mStarted || isFinishing()) return;
        mStarted = true;
        startActivity(new Intent(this, TestStorageActivity.class));
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mAnimator != null) mAnimator.cancel();
    }
}
