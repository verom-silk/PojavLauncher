package git.artdeell.mojo.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.venom.VenomUi;

/** Looks at the phone and suggests (and applies) RAM / resolution settings for smooth play. */
public class PerformanceTunerFragment extends Fragment {
    public static final String TAG = "PerformanceTunerFragment";

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text);

        final int total = Tools.getTotalDeviceMemory(c);
        final boolean is64 = Build.SUPPORTED_64_BIT_ABIS.length > 0;
        final int cores = Runtime.getRuntime().availableProcessors();
        final String tier = total < 2800 ? "Low" : total < 5500 ? "Mid" : "High";
        final int ram, res; final String pack, renderTip, dist;
        if (total < 2800) { ram = Math.max(296, Math.min(768, total / 4)); res = 60; pack = "Venom Lite";
            renderTip = "Keep the default renderer. Do not use shaders."; dist = "4-6 chunks"; }
        else if (total < 5500) { ram = Math.min(is64 ? 2048 : 1024, total / 3); res = 80; pack = "Venom FPS Boost";
            renderTip = "Default renderer is best. Light shaders only on newer chips."; dist = "6-8 chunks"; }
        else { ram = Math.min(is64 ? 3072 : 1024, total / 2); res = 100; pack = "Venom PvP + FPS or Venom Creator";
            renderTip = "You can try a better renderer or light shaders."; dist = "10-12 chunks"; }

        root.addView(VenomUi.text(c, "Performance Tuner", 24, pt, true));
        TextView sub = VenomUi.text(c, "Checks your phone and picks settings that run smoothly.", 13, st, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 6));
        root.addView(sub);

        LinearLayout dev = VenomUi.card(c);
        dev.addView(VenomUi.text(c, "Your phone: " + tier + " tier", 17, getResources().getColor(R.color.accent_light), true));
        dev.addView(VenomUi.text(c, "RAM " + total + " MB  |  " + cores + " cores  |  " + (is64 ? "64-bit" : "32-bit")
                + "\n" + Build.MANUFACTURER + " " + Build.MODEL, 13, st, false));
        root.addView(dev);

        LinearLayout rec = VenomUi.card(c);
        rec.addView(VenomUi.text(c, "Recommended", 16, pt, true));
        rec.addView(VenomUi.text(c, "Game RAM: " + ram + " MB\nResolution: " + res + "%\nRender distance: " + dist
                + "\nBest pack: " + pack + "\n" + renderTip, 13, st, false));
        Button apply = VenomUi.button(c, "Apply recommended", true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = VenomUi.dp(c, 10);
        apply.setLayoutParams(lp);
        apply.setOnClickListener(v -> {
            set(c, ram, res);
            Toast.makeText(c, "Applied: " + ram + " MB, " + res + "%", Toast.LENGTH_LONG).show();
        });
        rec.addView(apply);
        Button packs = VenomUi.button(c, "Open Pack Studio", false);
        packs.setLayoutParams(lp);
        packs.setOnClickListener(v -> Tools.swapFragment(requireActivity(), PacksFragment.class, PacksFragment.TAG, null));
        rec.addView(packs);
        root.addView(rec);

        LinearLayout pre = VenomUi.card(c);
        pre.addView(VenomUi.text(c, "Quick presets", 16, pt, true));
        String[] names = {"Battery saver", "Balanced (auto)", "Max quality"};
        for (int i = 0; i < 3; i++) {
            final int which = i;
            Button bt = VenomUi.button(c, names[i], false);
            bt.setLayoutParams(lp);
            bt.setOnClickListener(v -> {
                if (which == 1) {
                    PreferenceManager.getDefaultSharedPreferences(c).edit().remove("allocation").remove("resolutionRatio").apply();
                } else if (which == 0) {
                    set(c, Math.max(296, Math.min(1024, total / 4)), 50);
                } else {
                    set(c, Math.max(296, Math.min(is64 ? 3072 : 1024, total / 2)), 100);
                }
                Toast.makeText(c, names[which] + " applied", Toast.LENGTH_SHORT).show();
            });
            pre.addView(bt);
        }
        root.addView(pre);
        return sv;
    }

    private static void set(Context c, int ram, int res) {
        SharedPreferences.Editor ed = PreferenceManager.getDefaultSharedPreferences(c).edit();
        ed.putInt("allocation", ram).putInt("resolutionRatio", res).apply();
    }
}
