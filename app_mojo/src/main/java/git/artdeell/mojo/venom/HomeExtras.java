package git.artdeell.mojo.venom;

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.customui.Motion;
import git.artdeell.mojo.fragments.CrashDoctorFragment;
import git.artdeell.mojo.fragments.CursorFragment;
import git.artdeell.mojo.fragments.HostWorldFragment;
import git.artdeell.mojo.fragments.PerformanceTunerFragment;
import git.artdeell.mojo.fragments.PlayStatsFragment;
import git.artdeell.mojo.fragments.WorldsFragment;

import org.json.JSONObject;

/** Fills the empty lower part of the Home screen: quick actions, stat cards and a tip. */
public final class HomeExtras {
    private HomeExtras() { }

    private static final String[] TIPS = {
            "Venom Lite pack gives the best FPS on weak phones. Find it in Pack Studio.",
            "Host World lets friends join your world from anywhere. Open it from Quick actions.",
            "Auto Backup saves your worlds when you quit. Turn it on in Features.",
            "Game crashed? Crash Doctor reads the log and tells you the fix.",
            "Long-press Features on Home to show the extra tools strip.",
            "Lower resolution in Performance Tuner gives a big FPS boost on low-end phones.",
    };

    public static void attach(Fragment f, ConstraintLayout root, View below) {
        Context c = f.requireContext();
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        ConstraintLayout.LayoutParams lp = new ConstraintLayout.LayoutParams(0, 0);
        lp.topToBottom = below.getId();
        lp.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
        lp.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        sv.setLayoutParams(lp);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        int side = VenomUi.dp(c, 16);
        col.setPadding(side, VenomUi.dp(c, 6), side, VenomUi.dp(c, 16));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int secondary = c.getResources().getColor(R.color.secondary_text);
        TextView h = VenomUi.text(c, "QUICK ACTIONS", 11, c.getResources().getColor(R.color.accent_light), true);
        h.setLetterSpacing(0.14f);
        h.setPadding(VenomUi.dp(c, 2), VenomUi.dp(c, 10), 0, VenomUi.dp(c, 6));
        col.addView(h);

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(c);
        hs.addView(chips);
        chip(c, chips, R.drawable.ic_px_home, "Host World", () -> go(f, HostWorldFragment.class, HostWorldFragment.TAG));
        chip(c, chips, R.drawable.ic_px_folder, "Worlds", () -> go(f, WorldsFragment.class, WorldsFragment.TAG));
        chip(c, chips, R.drawable.ic_px_speed, "Tuner", () -> go(f, PerformanceTunerFragment.class, PerformanceTunerFragment.TAG));
        chip(c, chips, R.drawable.ic_px_memory_warning, "Crash Doctor", () -> go(f, CrashDoctorFragment.class, CrashDoctorFragment.TAG));
        chip(c, chips, R.drawable.ic_px_mouse, "Cursor", () -> go(f, CursorFragment.class, CursorFragment.TAG));
        chip(c, chips, R.drawable.ic_px_gamepad, "Controls", () -> f.startActivity(new Intent(c, CustomControlsActivity.class)));
        col.addView(hs);

        LinearLayout stats = new LinearLayout(c);
        stats.setPadding(0, VenomUi.dp(c, 12), 0, 0);
        JSONObject o = VenomStats.read();
        long total = o.optLong("total");
        String t1 = total == 0 ? "0 min" : VenomStats.hours(total);
        String s1 = o.optInt("sessions") + " sessions";
        int ram = Tools.getTotalDeviceMemory(c);
        String tier = ram < 2800 ? "Low-end" : ram < 5500 ? "Mid-range" : "High-end";
        View a = statCard(c, "PLAY TIME", t1, s1, () -> go(f, PlayStatsFragment.class, PlayStatsFragment.TAG));
        View b = statCard(c, "YOUR PHONE", tier, ram + " MB RAM", () -> go(f, PerformanceTunerFragment.class, PerformanceTunerFragment.TAG));
        stats.addView(a, VenomUi.weight(c, 0));
        stats.addView(b, VenomUi.weight(c, 10));
        col.addView(stats);

        LinearLayout tip = new LinearLayout(c);
        tip.setBackgroundResource(R.drawable.bg_tile);
        tip.setGravity(Gravity.CENTER_VERTICAL);
        int tp = VenomUi.dp(c, 12);
        tip.setPadding(tp, tp, tp, tp);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = VenomUi.dp(c, 12);
        TextView bulb = VenomUi.text(c, "TIP", 11, 0xFFFFFFFF, true);
        bulb.setBackgroundResource(R.drawable.bg_icon_chip);
        bulb.setGravity(Gravity.CENTER);
        bulb.setPadding(VenomUi.dp(c, 8), VenomUi.dp(c, 4), VenomUi.dp(c, 8), VenomUi.dp(c, 4));
        tip.addView(bulb);
        TextView tt = VenomUi.text(c, TIPS[(int) ((System.currentTimeMillis() / 3600000L) % TIPS.length)], 12, secondary, false);
        tt.setPadding(VenomUi.dp(c, 10), 0, 0, 0);
        tip.addView(tt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(tip, tlp);

        root.addView(sv);
        Motion.entrance(hs, stats, tip);
    }

    private static void go(Fragment f, Class<? extends Fragment> k, String tag) {
        Tools.swapFragment(f.requireActivity(), k, tag, null);
    }

    private static void chip(Context c, LinearLayout row, int icon, String label, Runnable r) {
        LinearLayout ch = new LinearLayout(c);
        ch.setGravity(Gravity.CENTER_VERTICAL);
        ch.setBackgroundResource(R.drawable.bg_tile);
        ch.setPadding(VenomUi.dp(c, 12), VenomUi.dp(c, 9), VenomUi.dp(c, 14), VenomUi.dp(c, 9));
        ch.setClickable(true);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setColorFilter(0xFFC4B5FD);
        ch.addView(iv, new LinearLayout.LayoutParams(VenomUi.dp(c, 20), VenomUi.dp(c, 20)));
        TextView t = VenomUi.text(c, label, 13, 0xFFFFFFFF, true);
        t.setPadding(VenomUi.dp(c, 8), 0, 0, 0);
        ch.addView(t);
        Motion.pressable(ch);
        ch.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(VenomUi.dp(c, 8));
        row.addView(ch, lp);
    }

    private static View statCard(Context c, String label, String big, String small, Runnable r) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_panel);
        int p = VenomUi.dp(c, 14);
        card.setPadding(p, p, p, p);
        TextView l = VenomUi.text(c, label, 10, c.getResources().getColor(R.color.secondary_text), true);
        l.setLetterSpacing(0.14f);
        card.addView(l);
        TextView b = VenomUi.text(c, big, 20, c.getResources().getColor(R.color.accent_light), true);
        b.setPadding(0, VenomUi.dp(c, 4), 0, 0);
        card.addView(b);
        card.addView(VenomUi.text(c, small, 12, c.getResources().getColor(R.color.secondary_text), false));
        Motion.pressable(card);
        card.setOnClickListener(v -> r.run());
        return card;
    }
}
