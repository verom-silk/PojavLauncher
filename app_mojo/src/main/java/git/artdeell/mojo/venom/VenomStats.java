package git.artdeell.mojo.venom;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.PreferenceManager;

import git.artdeell.mojo.Tools;
import git.artdeell.mojo.fragments.WorldsFragment;

import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/**
 * Play time + automatic world backups. The game runs in its own process, so it only writes a small
 * session file (start, last heartbeat, game dir, profile); the launcher reads it when it comes back.
 */
public final class VenomStats {
    private static final String SESSION = "venom_session.txt";
    private static final String STATS = "venom_stats.json";
    public static final String PREF_AUTOBACKUP = "venom_autobackup";
    public static final String PREF_KEEP = "venom_backup_keep";

    private VenomStats() { }

    // ------------------------------------------------------------ game process side

    public static void begin(String profile, File gameDir) {
        final long start = System.currentTimeMillis();
        final String data = profile.replace('\n', ' ') + "\n" + gameDir.getAbsolutePath() + "\n" + start + "\n";
        final Handler h = new Handler(Looper.getMainLooper());
        h.post(new Runnable() {
            @Override public void run() {
                try (java.io.FileWriter w = new java.io.FileWriter(new File(Tools.DIR_GAME_HOME, SESSION))) {
                    w.write(data + System.currentTimeMillis());
                } catch (Exception ignored) { }
                h.postDelayed(this, 20000);
            }
        });
    }

    // ------------------------------------------------------------ launcher side

    /** Called from LauncherActivity.onResume: books the last session and backs up touched worlds. */
    public static void finishPending(Context ctx) {
        final File f = new File(Tools.DIR_GAME_HOME, SESSION);
        if (!f.exists()) return;
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                String[] p = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8").split("\n");
                f.delete();
                if (p.length < 4) return;
                String profile = p[0];
                File gameDir = new File(p[1]);
                long start = Long.parseLong(p[2].trim());
                long end = Long.parseLong(p[3].trim());
                long ms = Math.max(0, end - start);
                if (ms >= 15000) record(profile, ms, end);
                SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(app);
                if (sp.getBoolean(PREF_AUTOBACKUP, true)) autoBackup(gameDir, start, sp.getInt(PREF_KEEP, 3));
            } catch (Exception ignored) { }
        }).start();
    }

    private static synchronized void record(String profile, long ms, long end) throws Exception {
        File sf = new File(Tools.DIR_GAME_HOME, STATS);
        JSONObject o = sf.exists() ? new JSONObject(new String(java.nio.file.Files.readAllBytes(sf.toPath()), "UTF-8")) : new JSONObject();
        o.put("total", o.optLong("total") + ms);
        o.put("sessions", o.optInt("sessions") + 1);
        o.put("last", end);
        o.put("longest", Math.max(o.optLong("longest"), ms));
        JSONObject per = o.optJSONObject("profiles");
        if (per == null) per = new JSONObject();
        JSONObject pr = per.optJSONObject(profile);
        if (pr == null) pr = new JSONObject();
        pr.put("ms", pr.optLong("ms") + ms);
        pr.put("n", pr.optInt("n") + 1);
        per.put(profile, pr);
        o.put("profiles", per);
        try (java.io.FileWriter w = new java.io.FileWriter(sf)) { w.write(o.toString()); }
    }

    public static synchronized JSONObject read() {
        try {
            File sf = new File(Tools.DIR_GAME_HOME, STATS);
            if (sf.exists()) return new JSONObject(new String(java.nio.file.Files.readAllBytes(sf.toPath()), "UTF-8"));
        } catch (Exception ignored) { }
        return new JSONObject();
    }

    public static String hours(long ms) {
        long min = ms / 60000;
        return min < 60 ? min + " min" : String.format(Locale.US, "%dh %02dm", min / 60, min % 60);
    }

    private static void autoBackup(File gameDir, long since, int keep) {
        File saves = new File(gameDir, "saves");
        File[] worlds = saves.listFiles(File::isDirectory);
        if (worlds == null) return;
        File bk = new File(gameDir, "venom_backups");
        for (File w : worlds) {
            if (lastTouched(w) < since) continue;
            try {
                bk.mkdirs();
                String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date());
                WorldsFragment.zip(w, new File(bk, w.getName() + "_auto_" + stamp + ".zip"));
                File[] mine = bk.listFiles((d, n) -> n.startsWith(w.getName() + "_auto_") && n.endsWith(".zip"));
                if (mine != null && mine.length > keep) {
                    Arrays.sort(mine, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
                    for (int i = 0; i < mine.length - keep; i++) mine[i].delete();
                }
            } catch (Exception ignored) { }
        }
    }

    private static long lastTouched(File w) {
        long t = new File(w, "level.dat").lastModified();
        File[] r = new File(w, "region").listFiles();
        if (r != null) for (File x : r) t = Math.max(t, x.lastModified());
        return t;
    }
}
