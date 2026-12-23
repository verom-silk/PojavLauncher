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
    };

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
        Theme t = THEMES[getIndex(activity)];
        activity.getTheme().applyStyle(R.style.VenomTheme_Base, true);
        if (t.style != 0) activity.getTheme().applyStyle(t.style, true);
    }
}
