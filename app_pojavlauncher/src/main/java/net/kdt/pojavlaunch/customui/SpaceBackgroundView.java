package net.kdt.pojavlaunch.customui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.TypedValue;
import net.kdt.pojavlaunch.R;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * Animated space background: dark gradient, soft nebula glows and twinkling stars.
 * Drawn fully in code so no image assets are needed.
 */
public class SpaceBackgroundView extends View {
    private static final int STAR_COUNT = 140;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random mRandom = new Random(42);

    private float[] mStarX, mStarY, mStarSize, mStarPhase, mStarSpeed;
    private LinearGradient mSkyGradient;
    private RadialGradient mNebulaA, mNebulaB;
    private float mNebulaAX, mNebulaAY, mNebulaBX, mNebulaBY;
    private long mStartTime;

    public SpaceBackgroundView(Context context) { super(context); init(); }
    public SpaceBackgroundView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public SpaceBackgroundView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        mStartTime = System.currentTimeMillis();
        mStarX = new float[STAR_COUNT];
        mStarY = new float[STAR_COUNT];
        mStarSize = new float[STAR_COUNT];
        mStarPhase = new float[STAR_COUNT];
        mStarSpeed = new float[STAR_COUNT];
        for (int i = 0; i < STAR_COUNT; i++) {
            mStarX[i] = mRandom.nextFloat();
            mStarY[i] = mRandom.nextFloat();
            mStarSize[i] = 0.5f + mRandom.nextFloat() * 1.8f;
            mStarPhase[i] = mRandom.nextFloat() * 6.2831f;
            mStarSpeed[i] = 0.4f + mRandom.nextFloat() * 1.4f;
        }
    }

    private int attr(int attrId, int fallback) {
        TypedValue tv = new TypedValue();
        if (getContext().getTheme().resolveAttribute(attrId, tv, true)
                && tv.type >= TypedValue.TYPE_FIRST_COLOR_INT && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return tv.data;
        }
        return fallback;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w == 0 || h == 0) return;
        mSkyGradient = new LinearGradient(0, 0, w, h,
                new int[]{attr(R.attr.venomSpaceA, 0xFF05030F), attr(R.attr.venomSpaceB, 0xFF0B0F2A), attr(R.attr.venomSpaceC, 0xFF150B2E)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);

        float radiusA = Math.max(w, h) * 0.45f;
        mNebulaAX = w * 0.75f; mNebulaAY = h * 0.3f;
        mNebulaA = new RadialGradient(mNebulaAX, mNebulaAY, radiusA,
                new int[]{attr(R.attr.venomNebulaA, 0x553A1C71), 0x00000000}, null, Shader.TileMode.CLAMP);

        float radiusB = Math.max(w, h) * 0.4f;
        mNebulaBX = w * 0.2f; mNebulaBY = h * 0.85f;
        mNebulaB = new RadialGradient(mNebulaBX, mNebulaBY, radiusB,
                new int[]{attr(R.attr.venomNebulaB, 0x44134E8A), 0x00000000}, null, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0 || mSkyGradient == null) return;

        mPaint.setShader(mSkyGradient);
        canvas.drawRect(0, 0, w, h, mPaint);
        mPaint.setShader(mNebulaA);
        canvas.drawRect(0, 0, w, h, mPaint);
        mPaint.setShader(mNebulaB);
        canvas.drawRect(0, 0, w, h, mPaint);
        mPaint.setShader(null);

        float t = (System.currentTimeMillis() - mStartTime) / 1000f;
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < STAR_COUNT; i++) {
            float twinkle = 0.55f + 0.45f * (float) Math.sin(t * mStarSpeed[i] + mStarPhase[i]);
            mPaint.setColor(0xFFFFFFFF);
            mPaint.setAlpha((int) (255 * twinkle));
            canvas.drawCircle(mStarX[i] * w, mStarY[i] * h, mStarSize[i] * density, mPaint);
        }
        mPaint.setAlpha(255);

        // Keep animating while visible
        postInvalidateOnAnimation();
    }
}
