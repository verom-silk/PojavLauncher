package git.artdeell.mojo.customui;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import git.artdeell.mojo.R;

/** Launcher colour themes. Applied as a theme overlay in each activity's onCreate. */
public final class ThemeManager {
    public static final String PREF_KEY = "venom_theme";

    public static final class Theme {
        public final String name;
        public final int style;
        public final int colorA, colorB;
        Theme(String name, int style, int colorA, int colorB) {
            this.name = name;
            this.style = style;
            this.colorA = colorA;
            this.colorB = colorB;
        }
    }

    public static final Theme[] THEMES = {
            new Theme("Purple Dark", 0, 0xFF7C3AED, 0xFFA855F7),
            new Theme("Red Inferno", R.style.VenomTheme_RedInferno, 0xFFDC2626, 0xFFF97316),
            new Theme("Blue Neon", R.style.VenomTheme_BlueNeon, 0xFF0EA5E9, 0xFF22D3EE),
            new Theme("Galaxy", R.style.VenomTheme_Galaxy, 0xFF6366F1, 0xFFEC4899),
            new Theme("Cyberpunk", R.style.VenomTheme_Cyberpunk, 0xFFEC4899, 0xFF22D3EE),
            new Theme("Technoblade", R.style.VenomTheme_Technoblade, 0xFFE11D2E, 0xFFFFC83D),
            new Theme("My Image", 0, 0xFF2A2548, 0xFF6D5BD0),
    };

    public static final int CUSTOM_INDEX = 6;
    public static final String PREF_CUSTOM_BASE = "venom_custom_base";

    public static boolean isCustom(Context c) {
        return getIndex(c) == CUSTOM_INDEX && customFile(c).exists();
    }

    public static java.io.File customFile(Context c) {
        return new java.io.File(c.getFilesDir(), "venom_custom_bg.jpg");
    }

    /** Saves the picked picture as the launcher background and picks the closest built-in colour set. */
    public static void saveCustomImage(Context c, android.graphics.Bitmap src) throws java.io.IOException {
        float sc = Math.min(1f, 1600f / Math.max(src.getWidth(), src.getHeight()));
        android.graphics.Bitmap b = sc < 1f ? android.graphics.Bitmap.createScaledBitmap(src,
                Math.max(1, (int) (src.getWidth() * sc)), Math.max(1, (int) (src.getHeight() * sc)), true) : src;
        try (java.io.FileOutputStream o = new java.io.FileOutputStream(customFile(c))) {
            b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, o);
        }
        android.graphics.Bitmap tiny = android.graphics.Bitmap.createScaledBitmap(b, 32, 32, true);
        float[] hsv = new float[3];
        double x = 0, y = 0, sat = 0, wsum = 0;
        for (int i = 0; i < 32; i++) for (int j = 0; j < 32; j++) {
            android.graphics.Color.colorToHSV(tiny.getPixel(i, j), hsv);
            double w = hsv[1] * hsv[2];
            x += Math.cos(Math.toRadians(hsv[0])) * w;
            y += Math.sin(Math.toRadians(hsv[0])) * w;
            sat += hsv[1];
            wsum += w;
        }
        int base = 0;
        if (wsum > 1 && sat / 1024.0 > 0.15) {
            double hue = (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
            if (hue < 25 || hue >= 335) base = 1;          // Red Inferno
            else if (hue < 70) base = 5;                   // Technoblade (red / gold)
            else if (hue < 250) base = 2;                  // Blue Neon
            else if (hue < 295) base = 3;                  // Galaxy
            else base = 4;                                 // Cyberpunk
        }
        prefs(c).edit().putInt(PREF_CUSTOM_BASE, base).putInt(PREF_KEY, CUSTOM_INDEX).apply();
    }

    public static final int TECHNOBLADE_INDEX = 5;

    public static boolean isTechnoblade(Context c) {
        return getIndex(c) == TECHNOBLADE_INDEX;
    }

    private ThemeManager() {}

    private static SharedPreferences prefs(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c);
    }

    public static int getIndex(Context c) {
        int i = prefs(c).getInt(PREF_KEY, 0);
        return i >= 0 && i < THEMES.length ? i : 0;
    }

    public static void setIndex(Context c, int index) {
        prefs(c).edit().putInt(PREF_KEY, index).apply();
    }

    /** Call in onCreate before setContentView. */
    public static void apply(Activity activity) {
        int idx = getIndex(activity);
        if (idx == CUSTOM_INDEX) {
            int base = prefs(activity).getInt(PREF_CUSTOM_BASE, 0);
            idx = base >= 0 && base < CUSTOM_INDEX ? base : 0;
        }
        Theme t = THEMES[idx];
        activity.getTheme().applyStyle(R.style.VenomTheme_Base, true);
        if (t.style != 0) activity.getTheme().applyStyle(t.style, true);
    }
}
