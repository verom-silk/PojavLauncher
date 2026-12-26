package git.artdeell.mojo.fragments;

import android.content.Context;
import android.content.Intent;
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

import git.artdeell.mojo.R;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.venom.ModTools;
import git.artdeell.mojo.venom.Pack;
import git.artdeell.mojo.venom.ProfileInfo;
import git.artdeell.mojo.venom.VenomUi;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Checks every mod of the selected profile against Modrinth and updates the ones that have newer versions. Also shares the mod list as a code. */
public class ModUpdaterFragment extends Fragment {
    public static final String TAG = "ModUpdaterFragment";
    private LinearLayout mRoot;
    private Instance mInst;
    private ProfileInfo mInfo;
    private List<ModTools.Entry> mEntries = new ArrayList<>();
    private volatile boolean mBusy;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        mRoot = new LinearLayout(c);
        mRoot.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        mRoot.setPadding(p, p, p, p);
        sv.addView(mRoot);
        mInst = Instances.loadSelectedInstance();
        if (mInst != null) mInfo = ProfileInfo.parse(mInst.versionId);
        scan();
        return sv;
    }

    private File modsDir() { return new File(mInst.getGameDirectory(), "mods"); }

    private void header(Context c) {
        mRoot.removeAllViews();
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text);
        mRoot.addView(VenomUi.text(c, "Mod Updater", 24, pt, true));
        TextView sub = VenomUi.text(c, mInst == null ? "No profile selected." : "Profile: " + mInst.name + "  (" + mInfo.label() + ")", 13, st, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 8));
        mRoot.addView(sub);
    }

    private void scan() {
        Context c = requireContext();
        header(c);
        if (mInst == null) return;
        TextView st = VenomUi.text(c, "Checking your mods on Modrinth...", 14, getResources().getColor(R.color.secondary_text), false);
        mRoot.addView(st);
        new Thread(() -> {
            String err = null;
            List<ModTools.Entry> res = null;
            try { res = ModTools.scan(modsDir(), mInfo.loader, mInfo.mc); } catch (Exception e) { err = e.getMessage(); }
            final String fe = err;
            final List<ModTools.Entry> fr = res;
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> show(fe, fr));
        }).start();
    }

    private void show(String err, List<ModTools.Entry> res) {
        if (!isAdded()) return;
        Context c = requireContext();
        header(c);
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text);
        if (err != null) {
            mRoot.addView(VenomUi.text(c, "Could not check: " + err + "\nCheck your internet and try again.", 14, 0xFFFF8A8A, false));
            return;
        }
        mEntries = res;
        if (res.isEmpty()) {
            mRoot.addView(VenomUi.text(c, "This profile has no mods yet. Install some from Features > Mods and packs.", 14, st, false));
            return;
        }
        int upd = 0, known = 0;
        for (ModTools.Entry e : res) { if (e.update) upd++; if (e.known) known++; }
        LinearLayout top = VenomUi.card(c);
        top.addView(VenomUi.text(c, res.size() + " mods  |  " + upd + " updates", 17, getResources().getColor(R.color.accent_light), true));
        top.addView(VenomUi.text(c, known + " recognised on Modrinth. Updates keep your loader and Minecraft version.", 12, st, false));
        if (upd > 0) {
            Button all = VenomUi.button(c, "Update all (" + upd + ")", true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = VenomUi.dp(c, 10);
            all.setLayoutParams(lp);
            all.setOnClickListener(v -> updateAll(all));
            top.addView(all);
        }
        Button share = VenomUi.button(c, "Share my mods as a code", false);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = VenomUi.dp(c, 8);
        share.setLayoutParams(lp2);
        share.setOnClickListener(v -> shareCode());
        top.addView(share);
        mRoot.addView(top);
        for (ModTools.Entry e : res) {
            LinearLayout row = VenomUi.card(c);
            row.addView(VenomUi.text(c, e.title, 14, pt, true));
            String line = !e.known ? "Not on Modrinth (cannot check)" : e.update ? "Update: " + e.current + "  ->  " + e.newVersion : "Up to date (" + e.current + ")";
            row.addView(VenomUi.text(c, line, 12, e.update ? 0xFF86EFAC : st, false));
            mRoot.addView(row);
        }
    }

    private void updateAll(Button btn) {
        if (mBusy) return;
        mBusy = true;
        btn.setText("Updating...");
        new Thread(() -> {
            int ok = 0, fail = 0;
            for (ModTools.Entry e : mEntries) {
                if (!e.update) continue;
                try { ModTools.applyUpdate(e); ok++; } catch (Exception ex) { fail++; }
            }
            final int fo = ok, ff = fail;
            mBusy = false;
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), fo + " updated" + (ff > 0 ? ", " + ff + " failed" : ""), Toast.LENGTH_LONG).show();
                scan();
            });
        }).start();
    }

    private void shareCode() {
        try {
            Pack pack = ModTools.toPack(mInst.name == null ? "My mods" : mInst.name, mInfo.mc, mInfo.loader, mEntries);
            if (pack.mods.isEmpty()) { Toast.makeText(requireContext(), "No mods Modrinth recognises here.", Toast.LENGTH_LONG).show(); return; }
            String text = "My Minecraft mods (" + pack.mods.size() + " mods, " + mInfo.label() + ").\n"
                    + "Open Venom Launcher > Features > Pack Studio > Import code and paste this:\n\n" + pack.toShareCode();
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(i, "Share profile"));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Could not create the code: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
