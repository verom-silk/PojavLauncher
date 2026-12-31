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

    private final androidx.activity.result.ActivityResultLauncher<String> mImportControls = registerForActivityResult(
        new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
            if (uri == null) return;
            Intent i = new Intent(requireContext(), git.artdeell.mojo.ImportControlActivity.class);
            i.setData(uri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        });
    private LinearLayout mList;
    private final List<Object[]> mAll = new ArrayList<>();

    private void add(String cat, int icon, String title, String desc, String keys, Action a) {
        mAll.add(new Object[]{cat, icon, title, desc, (title + " " + desc + " " + keys + " " + cat).toLowerCase(), a});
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
        TextView sub = VenomUi.text(c, "Everything Venom Launcher can do. Search or tap a card.", 13,
                getResources().getColor(R.color.secondary_text), false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 8));
        root.addView(sub);
        EditText search = new EditText(c);
        search.setHint("Search: mouse, backup, crash, skin...");
        search.setSingleLine(true);
        search.setTextColor(getResources().getColor(R.color.primary_text));
        search.setHintTextColor(getResources().getColor(R.color.secondary_text));
        search.setBackgroundResource(R.drawable.bg_tile);
        search.setPadding(VenomUi.dp(c, 14), VenomUi.dp(c, 10), VenomUi.dp(c, 14), VenomUi.dp(c, 10));
        root.addView(search, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        mList = new LinearLayout(c);
        mList.setOrientation(LinearLayout.VERTICAL);
        root.addView(mList);

        mAll.clear();
        String PLAY = "PLAY", GET = "GET CONTENT", WORLD = "WORLDS AND FRIENDS", FIX = "FIX AND SPEED UP", SET = "CONTROLS AND SETTINGS";
        add(PLAY, R.drawable.ic_px_book, "Tutorial", "Step-by-step guide: play, mods, FPS, friends", "help guide how learn fps boost start", () -> open(TutorialFragment.class, TutorialFragment.TAG));
        add(PLAY, R.drawable.ic_tile_versions, "Versions", "Pick a version on Home", "profile version", () -> Tools.backToMainMenu(requireActivity()));
        add(PLAY, R.drawable.ic_px_zap, "New installation", "Create a fresh profile", "profile create", this::newInstallation);
        add(PLAY, R.drawable.ic_venom_servers, "Join Room", "Paste a friend's code or address and join", "friend join code ip server", this::joinRoom);
        add(PLAY, R.drawable.ic_px_home, "Host World", "Invite friends into your world over the internet", "lan online invite friends venom link host", () -> open(HostWorldFragment.class, HostWorldFragment.TAG));
        add(GET, R.drawable.ic_tile_mods, "Mods and packs", "Mods, resource packs and shaders from Modrinth", "browse download shader texture", () -> open(BrowseFragment.class, BrowseFragment.TAG));
        add(GET, R.drawable.ic_modpack, "Modpacks", "Ready-made packs to download", "modpack", () -> open(SearchModFragment.class, SearchModFragment.TAG));
        add(GET, R.drawable.ic_modpack, "Installed mods", "See, switch off or delete the mods of a profile", "mods list installed count enable disable remove", () -> open(InstalledModsFragment.class, InstalledModsFragment.TAG));
        add(GET, R.drawable.ic_modpack, "Mod Updater", "Update your mods and share your mod list", "mods update upgrade share profile code", () -> open(ModUpdaterFragment.class, ModUpdaterFragment.TAG));
        add(GET, R.drawable.ic_px_book, "Skin Studio", "Paint your own skin", "skin paint draw editor pixel", () -> open(SkinStudioFragment.class, SkinStudioFragment.TAG));
        add(GET, R.drawable.ic_px_book, "Pack Studio", "Build and share your own pack", "venom lite fps pvp creator", () -> open(PacksFragment.class, PacksFragment.TAG));
        add(GET, R.drawable.ic_tile_skin, "Skins", "Library, copy any player's skin", "skin cosmetic offline", () -> open(SkinsFragment.class, SkinsFragment.TAG));
        add(GET, R.drawable.ic_tile_theme, "Themes", "Purple, Blue, Galaxy, Technoblade, your own image", "background wallpaper colour", () -> open(ThemesFragment.class, ThemesFragment.TAG));
        add(WORLD, R.drawable.ic_px_folder, "Worlds", "Back up, import, share and manage worlds", "save map restore zip", () -> open(WorldsFragment.class, WorldsFragment.TAG));
        add(WORLD, R.drawable.ic_px_data_import, "Auto Backup", "Back up worlds automatically when you quit", "safe protect save", this::autoBackup);
        add(FIX, R.drawable.ic_px_speed, "Performance Tuner", "Checks your phone and sets RAM and resolution", "fps lag ram speed boost low end", () -> open(PerformanceTunerFragment.class, PerformanceTunerFragment.TAG));
        add(FIX, R.drawable.ic_px_memory_warning, "Crash Doctor", "Explains why the game crashed and how to fix it", "error log fix closed", () -> open(CrashDoctorFragment.class, CrashDoctorFragment.TAG));
        add(FIX, R.drawable.ic_px_sliders, "Play Stats", "Hours played and sessions", "time hours statistics", () -> open(PlayStatsFragment.class, PlayStatsFragment.TAG));
        add(SET, R.drawable.ic_px_mouse, "Cursor and Mouse", "Cursor style, colour and size", "pointer mouse crosshair", () -> open(CursorFragment.class, "CursorFragment"));
        add(SET, R.drawable.ic_px_data_import, "Import controls", "Bring a controls layout file (.json) from your phone", "controls layout import copy json other launcher", () -> mImportControls.launch("*/*"));
        add(SET, R.drawable.ic_px_gamepad, "Controls", "Edit on-screen buttons", "touch buttons layout gamepad", () -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        add(SET, R.drawable.ic_tile_settings, "Settings", "Renderer, RAM, Java, video, controls", "graphics renderer java experimental", () -> open(SettingsHubFragment.class, LauncherActivity.SETTING_FRAGMENT_TAG));
        add(SET, R.drawable.ic_tile_more, "More tools", "Install .jar, logs, game folder", "log folder jar", () -> { MainMenuFragment.sShowMoreStrip = true; Tools.backToMainMenu(requireActivity()); });
        add(SET, R.drawable.ic_px_file_dl, "Check for updates", "Get the newest Venom Launcher (v" + git.artdeell.mojo.venom.UpdateChecker.versionName(c) + ")", "update upgrade new version", () -> git.artdeell.mojo.venom.UpdateChecker.check(requireActivity(), true));
        add(SET, R.drawable.ic_tile_info, "About", "Venom Launcher", "credits license", this::about);

        render(c, "");
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b2, int c2) { }
            @Override public void onTextChanged(CharSequence s, int a, int b2, int c2) { }
            @Override public void afterTextChanged(android.text.Editable e) { render(c, e.toString().trim().toLowerCase()); }
        });
        return sv;
    }

    private void render(Context c, String q) {
        mList.removeAllViews();
        String lastCat = null;
        LinearLayout row = null;
        int col = 0;
        List<View> first = new ArrayList<>();
        for (Object[] it : mAll) {
            if (!q.isEmpty() && !((String) it[4]).contains(q)) continue;
            String cat = (String) it[0];
            if (!cat.equals(lastCat)) {
                TextView h = VenomUi.text(c, cat, 12, getResources().getColor(R.color.accent_light), true);
                h.setLetterSpacing(0.12f);
                h.setPadding(VenomUi.dp(c, 2), VenomUi.dp(c, 22), 0, VenomUi.dp(c, 6));
                mList.addView(h);
                View rule = new View(c);
                rule.setBackgroundColor(0x33C084FC);
                mList.addView(rule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 2));
                lastCat = cat;
                col = 0;
            }
            if (col % 2 == 0) {
                row = new LinearLayout(c);
                row.setPadding(0, VenomUi.dp(c, 10), 0, 0);
                row.setBaselineAligned(false);
                mList.addView(row);
            }
            View card = featureCard(c, (Integer) it[1], (String) it[2], (String) it[3], (Action) it[5]);
            row.addView(card, VenomUi.weight(c, col % 2 == 0 ? 0 : 10));
            if (first.size() < 8) first.add(card);
            col++;
            if (col % 2 == 1 && false) { }
        }
        if (col % 2 == 1 && row != null) row.addView(new View(c), VenomUi.weight(c, 10));
        if (mList.getChildCount() == 0) {
            TextView t = VenomUi.text(c, "Nothing matches \"" + q + "\".", 14, getResources().getColor(R.color.secondary_text), false);
            t.setPadding(0, VenomUi.dp(c, 20), 0, 0);
            mList.addView(t);
        } else if (q.isEmpty()) {
            Motion.entrance(first.toArray(new View[0]));
        }
    }

    // ------------------------------------------------------------------ join room / auto backup

    private void joinRoom() {
        Context c = requireContext();
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        l.setPadding(p, p / 2, p, 0);
        TextView info = VenomUi.text(c, "Paste the room code or address your friend sent (Host World gives it to them).", 13,
                getResources().getColor(R.color.secondary_text), false);
        l.addView(info);
        EditText code = new EditText(c);
        code.setHint("abc.a.pinggy.link:12345");
        code.setSingleLine(true);
        l.addView(code);
        new AlertDialog.Builder(c).setTitle("Join Room").setView(l)
                .setPositiveButton("Join", (d, w) -> doJoin(code.getText().toString().trim()))
                .setNegativeButton("Cancel", null).show();
    }

    private void doJoin(String raw) {
        Context c = requireContext();
        String s = raw;
        if (s.startsWith("VENOM:")) s = s.substring(6);
        String ver = null;
        int bar = s.indexOf('|');
        if (bar >= 0) { ver = s.substring(bar + 1).trim(); s = s.substring(0, bar); }
        s = s.trim().replace("\n", " ");
        int sp = s.lastIndexOf(' ');
        if (sp >= 0) s = s.substring(sp + 1);
        if (s.isEmpty() || s.contains("/")) {
            Toast.makeText(c, "That does not look like an address.", Toast.LENGTH_LONG).show();
            return;
        }
        final String addr = s;
        git.artdeell.mojo.instances.Instance inst = git.artdeell.mojo.instances.Instances.loadSelectedInstance();
        String mine = inst == null ? null : git.artdeell.mojo.venom.ProfileInfo.parse(inst.versionId).mc;
        if (ver != null && mine != null && !ver.equals(mine)) {
            final String v2 = ver;
            new AlertDialog.Builder(c).setTitle("Different version")
                    .setMessage("Your friend plays " + v2 + " but your selected profile is " + mine + ". You may not be able to join. Join anyway?")
                    .setPositiveButton("Join anyway", (d, w) -> startJoin(addr))
                    .setNegativeButton("Cancel", null).show();
        } else startJoin(addr);
    }

    private void startJoin(String addr) {
        git.artdeell.mojo.servers.ServerJoin.queueJoin(addr);
        Toast.makeText(requireContext(), "Joining " + addr + "...", Toast.LENGTH_SHORT).show();
        ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
    }

    private void autoBackup() {
        Context c = requireContext();
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(c);
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        l.setPadding(p, p / 2, p, 0);
        android.widget.CheckBox on = new android.widget.CheckBox(c);
        on.setText("Back up worlds when I quit the game");
        on.setChecked(sp.getBoolean(git.artdeell.mojo.venom.VenomStats.PREF_AUTOBACKUP, true));
        l.addView(on);
        l.addView(VenomUi.text(c, "Keep this many backups per world:", 13, getResources().getColor(R.color.secondary_text), false));
        Spinner keep = new Spinner(c);
        String[] opts = {"1", "2", "3", "5", "10"};
        keep.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, opts));
        int cur = sp.getInt(git.artdeell.mojo.venom.VenomStats.PREF_KEEP, 3);
        for (int i = 0; i < opts.length; i++) if (Integer.parseInt(opts[i]) == cur) keep.setSelection(i);
        l.addView(keep);
        l.addView(VenomUi.text(c, "Only worlds you played are backed up. Backups appear in Worlds.", 12, getResources().getColor(R.color.secondary_text), false));
        new AlertDialog.Builder(c).setTitle("Auto Backup").setView(l)
                .setPositiveButton("Save", (d, w) -> sp.edit()
                        .putBoolean(git.artdeell.mojo.venom.VenomStats.PREF_AUTOBACKUP, on.isChecked())
                        .putInt(git.artdeell.mojo.venom.VenomStats.PREF_KEEP, Integer.parseInt(opts[keep.getSelectedItemPosition()])).apply())
                .setNegativeButton("Cancel", null).show();
    }

    private View featureCard(Context c, int icon, String title, String desc, Action a) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_tile);
        card.setClickable(true);
        card.setFocusable(true);
        int p = VenomUi.dp(c, 12);
        card.setPadding(p, p, p, p);
        card.setMinimumHeight(VenomUi.dp(c, 128));
        LinearLayout chip = new LinearLayout(c);
        chip.setBackgroundResource(R.drawable.bg_icon_chip);
        chip.setGravity(Gravity.CENTER);
        ImageView iv = new ImageView(c);
        iv.setImageResource(icon);
        iv.setLayoutParams(new LinearLayout.LayoutParams(VenomUi.dp(c, 24), VenomUi.dp(c, 24)));
        chip.addView(iv);
        card.addView(chip, new LinearLayout.LayoutParams(VenomUi.dp(c, 42), VenomUi.dp(c, 42)));
        TextView t = VenomUi.text(c, title, 15, getResources().getColor(R.color.primary_text), true);
        t.setPadding(0, VenomUi.dp(c, 10), 0, VenomUi.dp(c, 2));
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(t);
        TextView d = VenomUi.text(c, desc, 11, getResources().getColor(R.color.secondary_text), false);
        d.setMaxLines(3);
        d.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(d);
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

    private void about() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Venom Launcher")
                .setMessage("Made by VenomSilk.\n\nInspired by MojoLauncher. Licensed under LGPL-3.0; original copyright and license notices are kept.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
