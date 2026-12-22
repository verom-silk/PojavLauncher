package net.kdt.pojavlaunch.fragments;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import net.kdt.pojavlaunch.JMinecraftVersionList;
import net.kdt.pojavlaunch.PojavApplication;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.customui.Motion;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;
import net.kdt.pojavlaunch.venom.FeaturedPacks;
import net.kdt.pojavlaunch.venom.ModrinthUtil;
import net.kdt.pojavlaunch.venom.Pack;
import net.kdt.pojavlaunch.venom.VenomUi;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Pack Studio: build your own modpack, share it as a code, install packs made by friends. */
public class PacksFragment extends Fragment {
    public static final String TAG = "PacksFragment";
    private static final String[] LOADERS = {"fabric", "quilt", "forge"};

    private LinearLayout mList;

    public PacksFragment() { super(); }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);

        root.addView(VenomUi.text(c, "Pack Studio", 24, getResources().getColor(R.color.primary_text), true));
        TextView sub = VenomUi.text(c, "Build your own modpack, share it with one code, and let friends install it in a tap.",
                13, getResources().getColor(R.color.secondary_text), false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 12));
        root.addView(sub);

        LinearLayout row = new LinearLayout(c);
        Button create = VenomUi.button(c, "+ Create pack", true);
        Button imp = VenomUi.button(c, "Import code", false);
        row.addView(create, VenomUi.weight(c, 0));
        row.addView(imp, VenomUi.weight(c, 10));
        root.addView(row);
        create.setOnClickListener(v -> showCreateDialog());
        imp.setOnClickListener(v -> showImportDialog());

        root.addView(VenomUi.spacer(c, 14));
        root.addView(VenomUi.text(c, "Featured by Venom", 16, getResources().getColor(R.color.primary_text), true));
        for (FeaturedPacks.Def def : FeaturedPacks.ALL) root.addView(featuredCard(def));
        root.addView(VenomUi.spacer(c, 14));
        root.addView(VenomUi.text(c, "My packs", 16, getResources().getColor(R.color.primary_text), true));

        mList = new LinearLayout(c);
        mList.setOrientation(LinearLayout.VERTICAL);
        root.addView(mList);
        return sv;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        Context c = requireContext();
        mList.removeAllViews();
        List<Pack> packs = Pack.loadAll(c);
        if (packs.isEmpty()) {
            TextView t = VenomUi.text(c, "No packs yet. Tap \"Create pack\" to start, or \"Import code\" if a friend sent you one.",
                    14, getResources().getColor(R.color.secondary_text), false);
            t.setPadding(0, VenomUi.dp(c, 30), 0, 0);
            mList.addView(t);
            return;
        }
        for (Pack pack : packs) mList.addView(packCard(pack));
        Motion.entrance(childrenOf(mList));
    }

    private View featuredCard(FeaturedPacks.Def def) {
        Context c = requireContext();
        LinearLayout card = VenomUi.card(c);
        card.addView(VenomUi.text(c, def.name, 18, getResources().getColor(R.color.primary_text), true));
        card.addView(VenomUi.text(c, def.tagline, 12, getResources().getColor(R.color.accent_light), false));
        TextView d = VenomUi.text(c, def.desc, 13, getResources().getColor(R.color.secondary_text), false);
        d.setPadding(0, VenomUi.dp(c, 6), 0, VenomUi.dp(c, 8));
        card.addView(d);
        Button get = VenomUi.button(c, "Get this pack", true);
        card.addView(get);
        get.setOnClickListener(v -> getFeatured(def));
        return card;
    }

    private void getFeatured(FeaturedPacks.Def def) {
        Context c = requireContext();
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        l.setPadding(p, p / 2, p, 0);
        l.addView(VenomUi.text(c, "Pick the Minecraft version and loader. Mods that have no build for that version are skipped.",
                13, 0xFF888888, false));
        Spinner mc = new Spinner(c);
        List<String> rel = releases();
        mc.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, rel));
        if (rel.indexOf("1.21.1") >= 0) mc.setSelection(rel.indexOf("1.21.1"));
        l.addView(mc);
        Spinner loader = new Spinner(c);
        loader.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Fabric (most mods)", "Forge"}));
        l.addView(loader);
        new AlertDialog.Builder(c).setTitle(def.name).setView(l)
                .setPositiveButton("Install", (dd, w) -> {
                    String ver = (String) mc.getSelectedItem();
                    String ld = loader.getSelectedItemPosition() == 0 ? "fabric" : "forge";
                    String name = def.name + " " + ver + " " + cap(ld);
                    Pack pack = Pack.load(c, name);
                    if (pack == null) {
                        pack = new Pack(name, ver, ld);
                        for (String[] m : def.mods(ld)) pack.mods.add(new Pack.Mod(m[0], m[1], ""));
                        try { pack.save(c); } catch (Exception e) {
                            Toast.makeText(c, "Could not save pack", Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    refresh();
                    installPack(pack);
                })
                .setNegativeButton("Cancel", null).show();
    }

    private static View[] childrenOf(LinearLayout l) {
        View[] v = new View[Math.min(l.getChildCount(), 6)];
        for (int i = 0; i < v.length; i++) v[i] = l.getChildAt(i);
        return v;
    }

    private View packCard(Pack pack) {
        Context c = requireContext();
        LinearLayout card = VenomUi.card(c);
        card.addView(VenomUi.text(c, pack.name, 18, getResources().getColor(R.color.primary_text), true));
        card.addView(VenomUi.text(c, "Minecraft " + pack.mc + "  -  " + cap(pack.loader) + "  -  " + pack.mods.size() + " mods",
                12, getResources().getColor(R.color.accent_light), false));

        LinearLayout r1 = new LinearLayout(c);
        r1.setPadding(0, VenomUi.dp(c, 10), 0, 0);
        Button add = VenomUi.button(c, "Add mods", false);
        Button install = VenomUi.button(c, "Install", true);
        r1.addView(add, VenomUi.weight(c, 0));
        r1.addView(install, VenomUi.weight(c, 8));
        card.addView(r1);

        LinearLayout r2 = new LinearLayout(c);
        r2.setPadding(0, VenomUi.dp(c, 8), 0, 0);
        Button share = VenomUi.button(c, "Share", false);
        Button del = VenomUi.button(c, "Delete", false);
        r2.addView(share, VenomUi.weight(c, 0));
        r2.addView(del, VenomUi.weight(c, 8));
        card.addView(r2);

        add.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("name", pack.name);
            Tools.swapFragment(requireActivity(), PackEditorFragment.class, PackEditorFragment.TAG, args);
        });
        install.setOnClickListener(v -> installPack(pack));
        share.setOnClickListener(v -> sharePack(pack));
        del.setOnClickListener(v -> new AlertDialog.Builder(c)
                .setTitle("Delete " + pack.name + "?")
                .setMessage("This removes the pack list. Mods already downloaded stay in the pack folder.")
                .setPositiveButton("Delete", (d, w) -> { pack.delete(c); refresh(); })
                .setNegativeButton("Cancel", null).show());
        return card;
    }

    private static String cap(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ------------------------------------------------------------------ create / import

    private List<String> releases() {
        List<String> out = new ArrayList<>();
        JMinecraftVersionList t = (JMinecraftVersionList) ExtraCore.getValue(ExtraConstants.RELEASE_TABLE);
        if (t != null && t.versions != null) {
            for (JMinecraftVersionList.Version v : t.versions) {
                if (v != null && v.id != null && "release".equals(v.type) && Pack.isRunnable(v.id)) out.add(v.id);
            }
        }
        if (out.isEmpty()) {
            for (String s : new String[]{"1.21.1", "1.20.4", "1.20.1", "1.19.4", "1.18.2", "1.16.5", "1.12.2"}) out.add(s);
        }
        return out;
    }

    private void showCreateDialog() {
        Context c = requireContext();
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        l.setPadding(p, p / 2, p, 0);
        EditText name = new EditText(c);
        name.setHint("Pack name");
        name.setSingleLine(true);
        l.addView(name);
        Spinner mc = new Spinner(c);
        List<String> rel = releases();
        mc.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, rel));
        if (rel.indexOf("1.21.1") >= 0) mc.setSelection(rel.indexOf("1.21.1"));
        l.addView(mc);
        Spinner loader = new Spinner(c);
        loader.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Fabric", "Quilt", "Forge"}));
        l.addView(loader);
        new AlertDialog.Builder(c).setTitle("Create pack").setView(l)
                .setPositiveButton("Create", (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) { Toast.makeText(c, "Give your pack a name", Toast.LENGTH_SHORT).show(); return; }
                    if (Pack.exists(c, n)) { Toast.makeText(c, "A pack with that name exists", Toast.LENGTH_SHORT).show(); return; }
                    Pack pack = new Pack(n, (String) mc.getSelectedItem(), LOADERS[loader.getSelectedItemPosition()]);
                    try { pack.save(c); } catch (Exception e) { Toast.makeText(c, "Could not save pack", Toast.LENGTH_LONG).show(); return; }
                    Bundle args = new Bundle();
                    args.putString("name", pack.name);
                    Tools.swapFragment(requireActivity(), PackEditorFragment.class, PackEditorFragment.TAG, args);
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void showImportDialog() {
        Context c = requireContext();
        EditText code = new EditText(c);
        code.setHint("Paste the pack code here");
        code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        code.setMinLines(3);
        try {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).getText();
                if (t != null && t.toString().contains(Pack.PREFIX)) code.setText(t);
            }
        } catch (Exception ignored) { }
        new AlertDialog.Builder(c).setTitle("Import pack").setView(code)
                .setPositiveButton("Import", (d, w) -> {
                    try {
                        Pack pack = Pack.fromShareCode(code.getText().toString());
                        String base = pack.name;
                        int i = 2;
                        while (Pack.exists(c, pack.name)) pack.name = base + " (" + i++ + ")";
                        pack.save(c);
                        Toast.makeText(c, "Imported " + pack.name, Toast.LENGTH_SHORT).show();
                        refresh();
                    } catch (Exception e) {
                        Toast.makeText(c, "That code is not valid", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void sharePack(Pack pack) {
        try {
            String msg = "Try my Venom Launcher modpack \"" + pack.name + "\" (Minecraft " + pack.mc + ", "
                    + cap(pack.loader) + ", " + pack.mods.size() + " mods).\n"
                    + "Open Venom Launcher > Pack Studio > Import code and paste this:\n\n" + pack.toShareCode();
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, msg);
            startActivity(Intent.createChooser(i, "Share pack"));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Could not create share code", Toast.LENGTH_LONG).show();
        }
    }

    // ------------------------------------------------------------------ install

    private String findLoaderVersion(String loader, String mc) {
        File[] dirs = new File(Tools.DIR_HOME_VERSION).listFiles();
        if (dirs == null) return null;
        for (File d : dirs) {
            String n = d.getName();
            String lower = n.toLowerCase();
            if (!new File(d, n + ".json").exists()) continue;
            switch (loader) {
                case "fabric": if (lower.startsWith("fabric-loader-") && n.endsWith("-" + mc)) return n; break;
                case "quilt": if (lower.startsWith("quilt-loader-") && n.endsWith("-" + mc)) return n; break;
                default: if (lower.contains("forge") && !lower.contains("neoforge") && n.startsWith(mc + "-")) return n;
            }
        }
        return null;
    }

    private void installPack(Pack pack) {
        if (!Pack.isRunnable(pack.mc)) {
            Toast.makeText(requireContext(), "Minecraft " + pack.mc + " needs Java 25, which this launcher does not include. "
                    + "Delete this pack and create it again with 1.21.x or older.", Toast.LENGTH_LONG).show();
            return;
        }
        if (pack.mods.isEmpty()) {
            Toast.makeText(requireContext(), "Add some mods first", Toast.LENGTH_SHORT).show();
            return;
        }
        Context c = requireContext();
        AlertDialog dlg = new AlertDialog.Builder(c).setTitle("Installing " + pack.name)
                .setMessage("Starting...").setCancelable(false).show();
        PojavApplication.sExecutorService.execute(() -> {
            File dir = new File(Tools.DIR_GAME_HOME, "packs/" + Pack.safeName(pack.name));
            File mods = new File(dir, "mods");
            mods.mkdirs();
            List<String> failed = new ArrayList<>();
            HashSet<String> seen = new HashSet<>();
            int i = 0;
            for (Pack.Mod m : pack.mods) {
                i++;
                final String msg = "Downloading " + i + "/" + pack.mods.size() + "\n" + m.title;
                ui(() -> dlg.setMessage(msg));
                try {
                    ModrinthUtil.installProject(m.id, pack.loader, pack.mc, mods, 0, seen);
                } catch (Exception e) {
                    failed.add(m.title);
                }
            }
            final String loaderId = findLoaderVersion(pack.loader, pack.mc);
            if (loaderId != null) {
                try {
                    if (LauncherProfiles.mainProfileJson == null) LauncherProfiles.load();
                    String key = null;
                    String profName = "Pack: " + pack.name;
                    for (Map.Entry<String, MinecraftProfile> e : LauncherProfiles.mainProfileJson.profiles.entrySet()) {
                        if (e.getValue() != null && profName.equals(e.getValue().name)) { key = e.getKey(); break; }
                    }
                    MinecraftProfile prof = key == null ? MinecraftProfile.createTemplate()
                            : LauncherProfiles.mainProfileJson.profiles.get(key);
                    prof.name = profName;
                    prof.lastVersionId = loaderId;
                    prof.gameDir = "./packs/" + Pack.safeName(pack.name);
                    if (key == null) {
                        key = LauncherProfiles.getFreeProfileKey();
                        LauncherProfiles.mainProfileJson.profiles.put(key, prof);
                    }
                    LauncherProfiles.write();
                    ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, key);
                } catch (Exception e) {
                    failed.add("(profile: " + e.getMessage() + ")");
                }
            }
            ui(() -> {
                dlg.dismiss();
                String summary = failed.isEmpty() ? "All mods downloaded."
                        : "Could not get: " + android.text.TextUtils.join(", ", failed);
                if (loaderId == null) {
                    new AlertDialog.Builder(c).setTitle("One more step")
                            .setMessage(summary + "\n\n" + cap(pack.loader) + " for Minecraft " + pack.mc
                                    + " is not installed yet. Install it, then tap Install on this pack again to finish.")
                            .setPositiveButton("Install " + cap(pack.loader), (d, w) -> {
                                Class<? extends Fragment> f = "fabric".equals(pack.loader) ? FabricInstallFragment.class
                                        : "quilt".equals(pack.loader) ? QuiltInstallFragment.class : ForgeInstallFragment.class;
                                String tag = "fabric".equals(pack.loader) ? FabricInstallFragment.TAG
                                        : "quilt".equals(pack.loader) ? QuiltInstallFragment.TAG : ForgeInstallFragment.TAG;
                                Tools.swapFragment(requireActivity(), f, tag, null);
                            })
                            .setNegativeButton("Later", null).show();
                } else {
                    new AlertDialog.Builder(c).setTitle("Pack ready")
                            .setMessage(summary + "\n\nThe profile \"Pack: " + pack.name + "\" is selected. Go Home and press Play.")
                            .setPositiveButton("Go Home", (d, w) -> Tools.backToMainMenu(requireActivity()))
                            .setNegativeButton("Stay", null).show();
                }
            });
        });
    }

    private void ui(Runnable r) {
        if (getActivity() != null) getActivity().runOnUiThread(r);
    }
}
