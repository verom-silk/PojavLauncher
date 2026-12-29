package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.venom.ProfileInfo;
import git.artdeell.mojo.venom.VenomUi;

import org.json.JSONObject;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Lists every mod inside the selected profile, with an on/off switch and delete. */
public class InstalledModsFragment extends Fragment {
    public static final String TAG = "InstalledModsFragment";
    private LinearLayout mRoot;
    private Instance mInst;
    private String mQuery = "";
    private List<Item> mItems = new ArrayList<>();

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
        load();
        return sv;
    }

    private static class Item { File file; String name, version; boolean enabled; }

    private void load() {
        Context c = requireContext();
        mRoot.removeAllViews();
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text);
        mRoot.addView(VenomUi.text(c, "Installed mods", 24, pt, true));
        if (mInst == null) { mRoot.addView(VenomUi.text(c, "No profile selected.", 14, st, false)); return; }
        mRoot.addView(VenomUi.text(c, "Profile: " + mInst.name + "  (" + ProfileInfo.parse(mInst.versionId).label() + ")", 13, st, false));
        mRoot.addView(VenomUi.text(c, "Reading mods...", 13, st, false));
        new Thread(() -> {
            List<Item> items = scan();
            mItems = items;
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> show(items));
        }).start();
    }

    private List<Item> scan() {
        List<Item> out = new ArrayList<>();
        File[] files = new File(mInst.getGameDirectory(), "mods").listFiles((d, n) -> n.endsWith(".jar") || n.endsWith(".jar.disabled"));
        if (files == null) return out;
        Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        for (File f : files) {
            Item it = new Item();
            it.file = f;
            it.enabled = f.getName().endsWith(".jar");
            it.name = f.getName().replace(".jar.disabled", "").replace(".jar", "");
            try (ZipFile z = new ZipFile(f)) {
                ZipEntry e = z.getEntry("fabric.mod.json");
                if (e != null) {
                    try (InputStream in = z.getInputStream(e)) {
                        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                        byte[] buf = new byte[4096]; int n;
                        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                        JSONObject j = new JSONObject(bo.toString("UTF-8"));
                        String nm = j.optString("name", "");
                        if (!nm.isEmpty() && !nm.startsWith("${")) it.name = nm;
                        String v = j.optString("version", "");
                        if (!v.isEmpty() && !v.startsWith("${")) it.version = v;
                    }
                }
            } catch (Exception ignored) { }
            out.add(it);
        }
        return out;
    }

    private void show(List<Item> items) {
        if (!isAdded()) return;
        Context c = requireContext();
        mRoot.removeAllViews();
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text);
        mRoot.addView(VenomUi.text(c, "Installed mods", 24, pt, true));
        mRoot.addView(VenomUi.text(c, "Profile: " + mInst.name + "  (" + ProfileInfo.parse(mInst.versionId).label() + ")", 13, st, false));
        int on = 0;
        for (Item i : items) if (i.enabled) on++;
        LinearLayout top = VenomUi.card(c);
        top.addView(VenomUi.text(c, items.size() + " mods  |  " + on + " on  |  " + (items.size() - on) + " off", 17, getResources().getColor(R.color.accent_light), true));
        top.addView(VenomUi.text(c, items.isEmpty() ? "No mods here yet. Install some from Features > Mods and packs." : "Switch a mod off to keep it but not load it. Changes apply next launch.", 12, st, false));
        mRoot.addView(top);
        if (items.size() > 6) {
            android.widget.EditText q = new android.widget.EditText(c);
            q.setHint("Search mods");
            q.setSingleLine(true);
            q.setText(mQuery);
            q.setOnEditorActionListener((v, a, e) -> { mQuery = v.getText().toString().trim(); show(mItems); return true; });
            mRoot.addView(q);
        }
        for (Item it : items) {
            if (!mQuery.isEmpty() && !it.name.toLowerCase().contains(mQuery.toLowerCase())
                    && !it.file.getName().toLowerCase().contains(mQuery.toLowerCase())) continue;
            LinearLayout row = VenomUi.card(c);
            LinearLayout line = new LinearLayout(c);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout txt = new LinearLayout(c);
            txt.setOrientation(LinearLayout.VERTICAL);
            txt.addView(VenomUi.text(c, it.name, 14, it.enabled ? pt : st, true));
            txt.addView(VenomUi.text(c, (it.version != null ? "v" + it.version + "  |  " : "") + it.file.getName(), 11, st, false));
            line.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Switch sw = new Switch(c);
            sw.setChecked(it.enabled);
            sw.setOnCheckedChangeListener((v, checked) -> toggle(it, checked));
            line.addView(sw);
            TextView del = VenomUi.text(c, "  Delete", 12, 0xFFFF8A8A, true);
            del.setOnClickListener(v -> new AlertDialog.Builder(c).setTitle("Delete " + it.name + "?")
                    .setMessage("The file is removed from this profile.")
                    .setPositiveButton("Delete", (d, w) -> { it.file.delete(); load(); })
                    .setNegativeButton("Cancel", null).show());
            line.addView(del);
            row.addView(line);
            mRoot.addView(row);
        }
    }

    private void toggle(Item it, boolean on) {
        File f = it.file;
        File target = on ? new File(f.getParentFile(), f.getName().replace(".jar.disabled", ".jar"))
                : new File(f.getParentFile(), f.getName() + ".disabled");
        if (f.renameTo(target)) { it.file = target; it.enabled = on; }
    }
}
