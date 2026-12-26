package git.artdeell.mojo.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.venom.VenomUi;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the last game log / crash report and explains the likely cause in plain words. */
public class CrashDoctorFragment extends Fragment {
    public static final String TAG = "CrashDoctorFragment";

    private static final class Rule {
        final String regex, title, why, fix; final int action; // 0 none, 1 tuner, 2 settings hub, 3 mods
        Rule(String regex, String title, String why, String fix, int action) {
            this.regex = regex; this.title = title; this.why = why; this.fix = fix; this.action = action;
        }
    }

    private static final Rule[] RULES = {
        new Rule("OutOfMemoryError|Java heap space|GC overhead|Could not reserve enough space|Not enough memory",
            "Game ran out of memory", "Minecraft (or your mods) needed more RAM than it was given.",
            "Open Performance Tuner and apply the recommendation. Remove heavy mods or lower render distance.", 1),
        new Rule("signal 9|SIGKILL|Killed process|exit code 137|Exit code: 137",
            "Android killed the game", "The phone ran out of memory and Android closed the game.",
            "Give the game LESS RAM (not more), close other apps, and use the Venom Lite pack.", 1),
        new Rule("UnsupportedClassVersionError|has been compiled by a more recent version of the Java Runtime",
            "Wrong Java version", "This Minecraft version or mod needs a newer Java than the one selected.",
            "Open Settings > Java Runtime and pick the Java version that matches the game (1.20.5+ needs Java 21).", 2),
        new Rule("MixinApplyError|Mixin apply failed|InvalidInjectionException|MixinTransformerError|Mixin transformation",
            "A mod does not fit this version", "A mod tried to change game code that is different in this Minecraft version.",
            "Remove the mod named in the log or update it to the version you play. Mod Updater / Browse can fetch the right one.", 3),
        new Rule("Incompatible mod set|ModResolutionException|requires .* of fabric|Mod resolution failed|Unmet dependency|depends on|requires version",
            "Mod missing a dependency", "A mod needs another mod (often Fabric API) or a different version of one.",
            "Install Fabric API (Mods > search) and make sure every mod matches your Minecraft version.", 3),
        new Rule("Duplicate mod|duplicate mods|Found duplicate",
            "Same mod installed twice", "Two copies of one mod are in the mods folder.",
            "Delete the older copy from the mods folder.", 3),
        new Rule("NoClassDefFoundError|ClassNotFoundException|NoSuchMethodError|NoSuchFieldError",
            "Mod / loader mismatch", "A mod is built for a different loader or version than your profile.",
            "Check each mod is for your loader (Fabric/Forge) and version. Remove recently added mods.", 3),
        new Rule("UnsatisfiedLinkError|GLFW error|EGL|libGL|Failed to create window|glCompile|OpenGL|GL_INVALID",
            "Graphics / renderer problem", "The selected renderer could not start on this phone.",
            "Open Settings > Video & Graphics and try another renderer. Turn off shaders.", 2),
        new Rule("SIGSEGV|hs_err_pid|A fatal error has been detected|SIGABRT",
            "Native crash", "Java or a graphics driver crashed hard. Usually renderer or a native mod.",
            "Switch renderer in Video & Graphics, and lower RAM a little. Remove shader/render mods.", 2),
        new Rule("Failed to verify username|Invalid session|Authentication servers are down|Bad login",
            "Login problem", "Online servers rejected your account.",
            "Join with an account that owns the game, or join cracked servers / LAN as offline.", 0),
        new Rule("UnknownHostException|Unknown server|Connection timed out|Connection refused|Failed to connect",
            "Cannot reach the server", "The address is wrong, the host is offline, or your network blocks it.",
            "Re-check the address, ask the host to restart their world, or switch Wi-Fi / mobile data.", 0),
        new Rule("Out of space|No space left|ENOSPC",
            "Phone storage is full", "There is no free storage left.", "Delete old backups, worlds or downloads.", 0),
    };

    private LinearLayout mRoot;
    private String mTail = "";

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        mRoot = new LinearLayout(c);
        mRoot.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        mRoot.setPadding(p, p, p, p);
        sv.addView(mRoot);
        mRoot.addView(VenomUi.text(c, "Crash Doctor", 24, getResources().getColor(R.color.primary_text), true));
        TextView sub = VenomUi.text(c, "Reads your last game log and tells you what went wrong and how to fix it.", 13,
                getResources().getColor(R.color.secondary_text), false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 6));
        mRoot.addView(sub);
        new Thread(this::scan).start();
        return sv;
    }

    private static String tail(File f, int max) {
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            long len = r.length();
            int n = (int) Math.min(len, max);
            byte[] buf = new byte[n];
            r.seek(len - n);
            r.readFully(buf);
            return new String(buf, "UTF-8");
        } catch (Exception e) { return ""; }
    }

    private void scan() {
        StringBuilder all = new StringBuilder();
        all.append(tail(new File(Tools.DIR_GAME_HOME, "latestlog.txt"), 400 * 1024));
        try {
            Instance inst = Instances.loadSelectedInstance();
            if (inst != null) {
                File[] cr = new File(inst.getGameDirectory(), "crash-reports").listFiles();
                File newest = null;
                if (cr != null) for (File f : cr) if (newest == null || f.lastModified() > newest.lastModified()) newest = f;
                if (newest != null) all.append("\n").append(tail(newest, 120 * 1024));
            }
        } catch (Throwable ignored) { }
        mTail = all.toString();
        List<Rule> hits = new ArrayList<>();
        for (Rule r : RULES) if (Pattern.compile(r.regex).matcher(mTail).find()) hits.add(r);
        String modHint = null;
        Matcher m = Pattern.compile("(?:mods[/\\\\]|Mod ID: '|mod ')([A-Za-z0-9_.\\-]{3,60})(?:\\.jar|')").matcher(mTail);
        String last = null;
        while (m.find()) last = m.group(1);
        modHint = last;
        final String mh = modHint;
        if (getActivity() == null) return;
        requireActivity().runOnUiThread(() -> show(hits, mh));
    }

    private void show(List<Rule> hits, String modHint) {
        if (!isAdded()) return;
        Context c = requireContext();
        if (mTail.trim().isEmpty()) {
            mRoot.addView(VenomUi.text(c, "No game log yet. Play once, and if it crashes come back here.", 14,
                    getResources().getColor(R.color.secondary_text), false));
            return;
        }
        if (hits.isEmpty()) {
            LinearLayout card = VenomUi.card(c);
            card.addView(VenomUi.text(c, "No known problem found", 16, getResources().getColor(R.color.primary_text), true));
            card.addView(VenomUi.text(c, "The log has no crash pattern I recognise. If the game closed by itself, "
                    + "try the Performance Tuner (RAM) first.", 13, getResources().getColor(R.color.secondary_text), false));
            mRoot.addView(card);
        }
        for (Rule r : hits) {
            LinearLayout card = VenomUi.card(c);
            card.addView(VenomUi.text(c, r.title, 17, 0xFFFFB4C8, true));
            card.addView(VenomUi.text(c, r.why, 13, getResources().getColor(R.color.primary_text), false));
            TextView fix = VenomUi.text(c, "Fix: " + r.fix, 13, getResources().getColor(R.color.accent_light), false);
            fix.setPadding(0, VenomUi.dp(c, 6), 0, 0);
            card.addView(fix);
            if (r.action != 0) {
                android.widget.Button go = VenomUi.button(c, r.action == 1 ? "Open Performance Tuner" : r.action == 2 ? "Open Settings" : "Open Mods", true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = VenomUi.dp(c, 10);
                go.setLayoutParams(lp);
                go.setOnClickListener(v -> {
                    if (r.action == 1) Tools.swapFragment(requireActivity(), PerformanceTunerFragment.class, PerformanceTunerFragment.TAG, null);
                    else if (r.action == 2) Tools.swapFragment(requireActivity(), SettingsHubFragment.class, git.artdeell.mojo.LauncherActivity.SETTING_FRAGMENT_TAG, null);
                    else Tools.swapFragment(requireActivity(), BrowseFragment.class, BrowseFragment.TAG, null);
                });
                card.addView(go);
            }
            mRoot.addView(card);
        }
        if (modHint != null && (hasHit(hits, "Mixin") || hasHit(hits, "NoClass") || hasHit(hits, "dependency"))) {
            LinearLayout card = VenomUi.card(c);
            card.addView(VenomUi.text(c, "Suspect mod", 15, getResources().getColor(R.color.primary_text), true));
            card.addView(VenomUi.text(c, "The log mentions \"" + modHint + "\" last. Try removing it first.", 13,
                    getResources().getColor(R.color.secondary_text), false));
            mRoot.addView(card);
        }
        android.widget.Button copy = VenomUi.button(c, "Copy last 80 log lines", false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = VenomUi.dp(c, 14);
        copy.setLayoutParams(lp);
        copy.setOnClickListener(v -> {
            String[] lines = mTail.split("\n");
            StringBuilder sb = new StringBuilder();
            for (int i = Math.max(0, lines.length - 80); i < lines.length; i++) sb.append(lines[i]).append('\n');
            ((ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("log", sb.toString()));
            Toast.makeText(c, "Copied", Toast.LENGTH_SHORT).show();
        });
        mRoot.addView(copy);
    }

    private boolean hasHit(List<Rule> hits, String key) {
        for (Rule r : hits) if (r.regex.contains(key) || r.title.contains(key)) return true;
        return false;
    }
}
