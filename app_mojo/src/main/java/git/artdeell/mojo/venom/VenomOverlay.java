package git.artdeell.mojo.venom;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Debug;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Small in-game info strip (RAM, battery, clock). Off by default; toggled from Features. Shows no FPS: there is no honest source for it here. */
public final class VenomOverlay {
    public static final String PREF = "venom_overlay";
    private VenomOverlay() { }

    public static boolean enabled(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c).getBoolean(PREF, false);
    }

    public static void set(Context c, boolean on) {
        PreferenceManager.getDefaultSharedPreferences(c).edit().putBoolean(PREF, on).apply();
    }

    public static void attach(Activity a) {
        if (!enabled(a)) return;
        final TextView tv = new TextView(a);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(11);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setPadding(VenomUi.dp(a, 8), VenomUi.dp(a, 3), VenomUi.dp(a, 8), VenomUi.dp(a, 3));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x99000000);
        bg.setCornerRadius(VenomUi.dp(a, 8));
        tv.setBackground(bg);
        tv.setClickable(false);
        tv.setFocusable(false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        lp.setMargins(0, 0, VenomUi.dp(a, 8), VenomUi.dp(a, 8));
        ((ViewGroup) a.getWindow().getDecorView()).addView(tv, lp);
        final Handler h = new Handler(Looper.getMainLooper());
        final SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
        h.post(new Runnable() {
            @Override public void run() {
                if (a.isFinishing() || a.isDestroyed()) return;
                try {
                    Debug.MemoryInfo mi = new Debug.MemoryInfo();
                    Debug.getMemoryInfo(mi);
                    long usedMb = mi.getTotalPss() / 1024;
                    Intent b = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                    int lvl = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = b == null ? 100 : b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    int pct = lvl < 0 ? -1 : lvl * 100 / scale;
                    tv.setText("RAM " + usedMb + " MB  BAT " + (pct < 0 ? "?" : pct + "%") + "  " + fmt.format(new Date()));
                } catch (Throwable ignored) { }
                h.postDelayed(this, 2000);
            }
        });
    }
}
