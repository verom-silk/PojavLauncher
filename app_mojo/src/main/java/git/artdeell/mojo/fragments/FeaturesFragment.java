package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.JVersionList;
import git.artdeell.mojo.LauncherActivity;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.customui.Motion;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.prefs.LauncherPreferences;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceFragment;
import git.artdeell.mojo.venom.VenomUi;

import java.util.ArrayList;
import java.util.List;

/** One screen listing every feature of the launcher; tap a card to open it. */
public class FeaturesFragment extends Fragment {
    public static final String TAG = "FeaturesFragment";

    public FeaturesFragment() { super(); }

    private interface Action { void run(); }

    private void open(Class<? extends Fragment> f, String tag) {
        Tools.swapFragment(requireActivity(), f, tag, null);
    }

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
        root.addView(VenomUi.text(c, "Features", 24, getResources().getColor(R.color.primary_text), true));
        TextView sub = VenomUi.text(c, "Everything Venom Launcher can do. Tap a card to open it.", 13,
                getResources().getColor(R.color.secondary_text), false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 8));
        root.addView(sub);

        List<View> cards = new ArrayList<>();
        LinearLayout row = null;
        Object[][] items = {
                {R.drawable.ic_tile_versions, "Versions", "Pick a version on Home", (Action) () -> { Tools.backToMainMenu(requireActivity()); }},
                {R.drawable.ic_tile_mods, "Mods", "Mods, resource packs and shaders from Modrinth", (Action) () -> open(BrowseFragment.class, BrowseFragment.TAG)},
                {R.drawable.ic_modpack, "Modpacks", "Ready-made packs to download", (Action) () -> open(SearchModFragment.class, SearchModFragment.TAG)},
                {R.drawable.ic_tile_mods, "Pack Studio", "Build and share your own pack", (Action) () -> open(PacksFragment.class, PacksFragment.TAG)},
                {R.drawable.ic_tile_skin, "Skins", "Library, copy any player's skin", (Action) () -> open(SkinsFragment.class, SkinsFragment.TAG)},
                {R.drawable.ic_venom_servers, "Host World", "Share your world with friends over the internet", (Action) () -> open(HostWorldFragment.class, HostWorldFragment.TAG)},
                {R.drawable.ic_tile_versions, "Worlds", "Back up, import, share and manage worlds", (Action) () -> open(WorldsFragment.class, WorldsFragment.TAG)},
                {R.drawable.ic_tile_theme, "Themes", "Purple, Blue, Galaxy, Technoblade...", (Action) () -> open(ThemesFragment.class, ThemesFragment.TAG)},
                {R.drawable.ic_tile_versions, "New installation", "Create a fresh profile", (Action) this::newInstallation},
                {R.drawable.ic_tile_settings, "Performance", "Battery, balanced or max quality", (Action) this::performance},
                {R.drawable.ic_tile_settings, "Controls", "Edit on-screen controls", (Action) () -> startActivity(new Intent(requireContext(), CustomControlsActivity.class))},
                {R.drawable.ic_tile_settings, "Settings", "Renderer, RAM, Java, video", (Action) () -> open(SettingsHubFragment.class, LauncherActivity.SETTING_FRAGMENT_TAG)},
                {R.drawable.ic_tile_more, "More tools", "Install .jar, logs, game folder", (Action) () -> { MainMenuFragment.sShowMoreStrip = true; Tools.backToMainMenu(requireActivity()); }},
                {R.drawable.ic_tile_more, "About", "Venom Launcher", (Action) this::about},
        };
        for (int i = 0; i < items.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(c);
                row.setPadding(0, VenomUi.dp(c, 10), 0, 0);
                root.addView(row);
            }
            View card = featureCard(c, (Integer) items[i][0], (String) items[i][1], (String) items[i][2], (Action) items[i][3]);
            row.addView(card, VenomUi.weight(c, i % 2 == 0 ? 0 : 10));
            cards.add(card);
        }
        View[] first = new View[Math.min(8, cards.size())];
        for (int i = 0; i < first.length; i++) first[i] = cards.get(i);
        Motion.entrance(first);
        return sv;
    }

    private View featureCard(Context c, int icon, String title, String desc, Action a) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_tile);
        card.setClickable(true);
        card.setFocusable(true);
        int p = VenomUi.dp(c, 12);
        card.setPadding(p, p, p, p);
        card.setMinimumHeight(VenomUi.dp(c, 116));
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setLayoutParams(new LinearLayout.LayoutParams(VenomUi.dp(c, 28), VenomUi.dp(c, 28)));
        card.addView(iv);
        TextView t = VenomUi.text(c, title, 15, getResources().getColor(R.color.primary_text), true);
        t.setPadding(0, VenomUi.dp(c, 8), 0, 0);
        card.addView(t);
        card.addView(VenomUi.text(c, desc, 11, getResources().getColor(R.color.secondary_text), false));
        Motion.pressable(card);
        card.setOnClickListener(v -> a.run());
        return card;
    }

    // ------------------------------------------------------------------ new installation

    private void newInstallation() {
        Context c = requireContext();
        List<String> ids = new ArrayList<>();
        JVersionList t = (JVersionList) ExtraCore.getValue(ExtraConstants.RELEASE_TABLE);
        if (t != null && t.versions != null) {
            for (JVersionList.Version v : t.versions) {
                if (v != null && v.id != null && ("release".equals(v.type) || "snapshot".equals(v.type))) ids.add(v.id);
            }
        }
        if (ids.isEmpty()) {
            Toast.makeText(c, "The version list is still loading. Try again in a moment.", Toast.LENGTH_LONG).show();
            return;
        }
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        l.setPadding(p, p / 2, p, 0);
        EditText name = new EditText(c);
        name.setHint("Installation name");
        name.setSingleLine(true);
        l.addView(name);
        Spinner ver = new Spinner(c);
        ver.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, ids));
        l.addView(ver);
        new AlertDialog.Builder(c).setTitle("New installation").setView(l)
                .setPositiveButton("Create", (d, w) -> {
                    String id = (String) ver.getSelectedItem();
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) n = id;
                    try {
                        final String vid = id, nm = n;
                        git.artdeell.mojo.instances.Instance inst = git.artdeell.mojo.instances.Instances.createInstance(i -> {
                            i.name = nm;
                            i.versionId = vid;
                            i.sharedData = false;
                        }, null);
                        git.artdeell.mojo.instances.Instances.setSelectedInstance(inst);
                        ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, null);
                    } catch (Exception e) {
                        Tools.showError(c, e);
                        return;
                    }
                    Toast.makeText(c, "Created and selected \"" + n + "\"", Toast.LENGTH_SHORT).show();
                    Tools.backToMainMenu(requireActivity());
                })
                .setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ performance presets

    private void performance() {
        Context c = requireContext();
        String[] opts = {
                "Battery saver  (low resolution, less RAM)",
                "Balanced  (automatic, recommended)",
                "Max quality  (full resolution, more RAM)"};
        new AlertDialog.Builder(c).setTitle("Performance preset")
                .setItems(opts, (d, which) -> {
                    SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(c);
                    SharedPreferences.Editor ed = pref.edit();
                    int total = Tools.getTotalDeviceMemory(c);
                    boolean is64 = android.os.Build.SUPPORTED_64_BIT_ABIS.length > 0;
                    if (which == 1) {
                        ed.remove("allocation").remove("resolutionRatio");
                    } else if (which == 0) {
                        ed.putInt("allocation", Math.max(296, Math.min(1024, total / 4)));
                        ed.putInt("resolutionRatio", 50);
                    } else {
                        int ram = Math.min(is64 ? 3072 : 1024, total / 2);
                        ed.putInt("allocation", Math.max(296, ram));
                        ed.putInt("resolutionRatio", 100);
                    }
                    ed.apply();
                    LauncherPreferences.loadPreferences(c);
                    Toast.makeText(c, "Applied: " + opts[which].split("  ")[0], Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void about() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Venom Launcher")
                .setMessage("Made by VenomSilk.\n\nInspired by MojoLauncher. Licensed under LGPL-3.0; original copyright and license notices are kept.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
