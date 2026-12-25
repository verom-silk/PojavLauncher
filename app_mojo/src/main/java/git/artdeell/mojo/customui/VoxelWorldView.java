package git.artdeell.mojo.customui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import git.artdeell.mojo.R;

import java.util.Random;

/**
 * Animated blocky "voxel" world: themed night sky with stars, a square moon,
 * drifting block clouds and three parallax layers of block terrain.
 * Everything is drawn in code (original artwork, no game assets).
 */
public class VoxelWorldView extends View {
    private static final int STARS = 90;
    private static final int CLOUDS = 6;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPath = new Path();
    private final float[] sx = new float[STARS], sy = new float[STARS], sp = new float[STARS], ss = new float[STARS];
    private final float[] cx = new float[CLOUDS], cy = new float[CLOUDS], cs = new float[CLOUDS], cw = new float[CLOUDS];
    private LinearGradient mSky;
    private RadialGradient mGlow;
    private float mBlock, mDensity;
    private long mStart;
    private int mAccent, mAccentLight, mSpaceB, mSpaceC;
    private android.graphics.Bitmap mBgImage;
    private boolean mCrown;

    public VoxelWorldView(Context c) { super(c); init(); }
    public VoxelWorldView(Context c, AttributeSet a) { super(c, a); init(); }
    public VoxelWorldView(Context c, AttributeSet a, int d) { super(c, a, d); init(); }

    private void init() {
        mStart = System.currentTimeMillis();
        mDensity = getResources().getDisplayMetrics().density;
        mBlock = 16 * mDensity;
        Random r = new Random(7);
        for (int i = 0; i < STARS; i++) {
            sx[i] = r.nextFloat(); sy[i] = r.nextFloat() * 0.65f;
            sp[i] = r.nextFloat() * 6.28f; ss[i] = 0.6f + r.nextFloat() * 1.4f;
        }
        for (int i = 0; i < CLOUDS; i++) {
            cx[i] = r.nextFloat(); cy[i] = 0.08f + r.nextFloat() * 0.3f;
            cs[i] = 0.004f + r.nextFloat() * 0.006f; cw[i] = 3 + r.nextInt(4);
        }
    }

    private int attr(int id, int fb) {
        TypedValue tv = new TypedValue();
        if (getContext().getTheme().resolveAttribute(id, tv, true)
                && tv.type >= TypedValue.TYPE_FIRST_COLOR_INT && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) return tv.data;
        return fb;
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (w == 0 || h == 0) return;
        mAccent = attr(R.attr.venomAccent, 0xFF7C3AED);
        mAccentLight = attr(R.attr.venomAccentLight, 0xFFC4B5FD);
        mSpaceB = attr(R.attr.venomSpaceB, 0xFF0B0F2A);
        mSpaceC = attr(R.attr.venomSpaceC, 0xFF150B2E);
        mCrown = ThemeManager.isTechnoblade(getContext()) || ThemeManager.isCustom(getContext());
        mBgImage = null;
        if (mCrown) {
            try {
                if (ThemeManager.isCustom(getContext())) {
                    mBgImage = android.graphics.BitmapFactory.decodeFile(ThemeManager.customFile(getContext()).getAbsolutePath());
                } else {
                    mBgImage = android.graphics.BitmapFactory.decodeResource(getResources(), R.drawable.bg_technoblade);
                }
            } catch (Throwable ignored) {}
            if (mBgImage == null) mCrown = false;
        }
        int top = attr(R.attr.venomSpaceA, 0xFF05030F);
        int horizon = ColorUtils.blendARGB(mSpaceC, mAccent, 0.35f);
        mSky = new LinearGradient(0, 0, 0, h * 0.8f, new int[]{top, mSpaceB, horizon},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        mGlow = new RadialGradient(w * 0.78f, h * 0.17f, Math.max(w, h) * 0.38f,
                new int[]{ColorUtils.setAlphaComponent(mAccent, 110), 0}, null, Shader.TileMode.CLAMP);
    }

    private void terrain(Canvas c, int w, int h, float t, float speed, float baseY, float amp,
                         float freq, float seed, int color, int edge) {
        float b = mBlock;
        float off = t * speed;
        int cols = (int) (w / b) + 3;
        int first = (int) Math.floor(off / b);
        float shift = off - first * b;
        for (int i = 0; i < cols; i++) {
            float wx = (first + i) * b * freq;
            float hh = (float) (Math.sin(wx * 0.9 + seed) * 0.6 + Math.sin(wx * 2.3 + seed * 2.1) * 0.4);
            float y = baseY + Math.round(hh * amp / b) * b;
            float x = i * b - shift;
            mPaint.setColor(color);
            c.drawRect(x, y, x + b + 1, h, mPaint);
            mPaint.setColor(edge);
            c.drawRect(x, y, x + b + 1, y + b * 0.28f, mPaint);
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0 || mSky == null) return;
        if (mCrown && mBgImage != null) {
            float sc = Math.max(w / (float) mBgImage.getWidth(), h / (float) mBgImage.getHeight());
            float dw = mBgImage.getWidth() * sc, dh = mBgImage.getHeight() * sc;
            android.graphics.RectF dst = new android.graphics.RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f);
            mPaint.setShader(null);
            mPaint.setAlpha(255);
            c.drawBitmap(mBgImage, null, dst, mPaint);
            mPaint.setColor(0x99000000);
            c.drawRect(0, 0, w, h, mPaint);
            return;
        }
        float t = (System.currentTimeMillis() - mStart) / 1000f;

        mPaint.setShader(mSky);
        c.drawRect(0, 0, w, h, mPaint);
        mPaint.setShader(mGlow);
        c.drawRect(0, 0, w, h, mPaint);
        mPaint.setShader(null);

        for (int i = 0; i < STARS; i++) {
            float a = 0.4f + 0.6f * (float) Math.abs(Math.sin(t * ss[i] + sp[i]));
            mPaint.setColor(0xFFFFFFFF);
            mPaint.setAlpha((int) (230 * a));
            float s = (i % 5 == 0 ? 3 : 2) * mDensity;
            c.drawRect(sx[i] * w, sy[i] * h, sx[i] * w + s, sy[i] * h + s, mPaint);
        }

        // square moon (or a crown for the Technoblade theme)
        float mx = w * 0.78f, my = h * 0.17f, ms = mBlock * 2.4f;
        if (mCrown) {
            drawCrown(c, mx, my + ms * 0.4f, ms * 1.6f);
        } else {
            mPaint.setColor(mAccentLight);
            c.drawRect(mx - ms / 2, my - ms / 2, mx + ms / 2, my + ms / 2, mPaint);
            mPaint.setColor(ColorUtils.setAlphaComponent(mAccent, 90));
            c.drawRect(mx - ms * 0.15f, my - ms * 0.3f, mx + ms * 0.25f, my + ms * 0.1f, mPaint);
        }

        // block clouds
        for (int i = 0; i < CLOUDS; i++) {
            float x = ((cx[i] + t * cs[i]) % 1.25f - 0.12f) * w;
            float y = cy[i] * h;
            mPaint.setColor(ColorUtils.setAlphaComponent(0xFFFFFFFF, 34));
            float bw = mBlock * 0.9f;
            c.drawRect(x, y, x + bw * cw[i], y + bw, mPaint);
            c.drawRect(x + bw, y - bw, x + bw * (cw[i] - 1), y, mPaint);
        }

        // three parallax terrain layers
        int far = ColorUtils.blendARGB(mSpaceC, mAccent, 0.28f);
        int mid = ColorUtils.blendARGB(mSpaceB, mAccent, 0.16f);
        int near = ColorUtils.blendARGB(0xFF07050E, mAccent, 0.07f);
        terrain(c, w, h, t, 5f * mDensity, h * 0.72f, mBlock * 4f, 0.5f, 1f, far,
                ColorUtils.setAlphaComponent(mAccentLight, 70));
        terrain(c, w, h, t, 11f * mDensity, h * 0.80f, mBlock * 3f, 0.7f, 4f, mid,
                ColorUtils.setAlphaComponent(mAccentLight, 95));
        terrain(c, w, h, t, 20f * mDensity, h * 0.90f, mBlock * 2f, 0.9f, 9f, near,
                ColorUtils.setAlphaComponent(mAccent, 190));

        postInvalidateDelayed(33);
    }

    private void drawCrown(Canvas c, float cxp, float cyp, float s) {
        float x = cxp - s / 2, y = cyp - s / 2;
        mPath.reset();
        mPath.moveTo(x, y + s * 0.85f);
        mPath.lineTo(x, y + s * 0.25f);
        mPath.lineTo(x + s * 0.25f, y + s * 0.5f);
        mPath.lineTo(x + s * 0.5f, y);
        mPath.lineTo(x + s * 0.75f, y + s * 0.5f);
        mPath.lineTo(x + s, y + s * 0.25f);
        mPath.lineTo(x + s, y + s * 0.85f);
        mPath.close();
        mPaint.setColor(0xFFFFC83D);
        c.drawPath(mPath, mPaint);
        mPaint.setColor(0xFFE11D2E);
        c.drawRect(x + s * 0.44f, y + s * 0.6f, x + s * 0.56f, y + s * 0.72f, mPaint);
    }
}
