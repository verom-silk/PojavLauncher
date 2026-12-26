package git.artdeell.mojo.venom;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.provider.Settings;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.core.content.pm.PackageInfoCompat;
import androidx.preference.PreferenceManager;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Checks the project's release page for a newer build, downloads it and starts the system installer. */
public final class UpdateChecker {
    private static final String BASE = "https://github.com/verom-silk/PojavLauncher/releases/download/venom-v2/";
    private static final String PREF_LAST = "venom_update_last";
    private static final long EVERY_MS = 6L * 3600 * 1000;

    private UpdateChecker() { }

    public static String versionName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return "?"; }
    }

    /** manual = true when the person tapped "Check for updates" (always answer, ignore the 6 h limit). */
    public static void check(Activity act, boolean manual) {
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(act);
        long now = System.currentTimeMillis();
        if (!manual && now - sp.getLong(PREF_LAST, 0) < EVERY_MS) return;
        new Thread(() -> {
            try {
                String json = fetch(BASE + "version.json");
                JSONObject o = new JSONObject(json);
                long remote = o.getLong("versionCode");
                PackageInfo pi = act.getPackageManager().getPackageInfo(act.getPackageName(), 0);
                long local = PackageInfoCompat.getLongVersionCode(pi);
                sp.edit().putLong(PREF_LAST, now).apply();
                String name = o.optString("versionName", "?");
                String notes = o.optString("notes", "").replace("|", "\n");
                if (remote > local) act.runOnUiThread(() -> offer(act, name, notes));
                else if (manual) act.runOnUiThread(() -> Toast.makeText(act, "You are up to date (" + versionName(act) + ").", Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                if (manual) act.runOnUiThread(() -> Toast.makeText(act, "Could not check for updates. Check your internet.", Toast.LENGTH_LONG).show());
            }
        }, "venom-update-check").start();
    }

    private static void offer(Activity act, String name, String notes) {
        if (act.isFinishing()) return;
        new AlertDialog.Builder(act).setTitle("Update available: " + name)
                .setMessage(notes.isEmpty() ? "A new version of Venom Launcher is ready." : "What is new:\n" + notes)
                .setPositiveButton("Update now", (d, w) -> download(act))
                .setNegativeButton("Later", null).show();
    }

    private static void download(Activity act) {
        ProgressBar bar = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setPadding(48, 32, 48, 8);
        AlertDialog dlg = new AlertDialog.Builder(act).setTitle("Downloading update").setView(bar).setCancelable(false).create();
        dlg.show();
        new Thread(() -> {
            File dir = new File(act.getCacheDir(), "venom_share");
            dir.mkdirs();
            File out = new File(dir, "VenomLauncher.apk");
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(BASE + "VenomLauncher.apk").openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                long len = c.getContentLengthLong();
                try (InputStream in = c.getInputStream(); FileOutputStream fo = new FileOutputStream(out)) {
                    byte[] buf = new byte[32768];
                    long got = 0;
                    int n, lastPct = -1;
                    while ((n = in.read(buf)) > 0) {
                        fo.write(buf, 0, n);
                        got += n;
                        int pct = len > 0 ? (int) (got * 100 / len) : 0;
                        if (pct != lastPct) { lastPct = pct; act.runOnUiThread(() -> bar.setProgress(pct)); }
                    }
                }
                act.runOnUiThread(() -> { dlg.dismiss(); install(act, out); });
            } catch (Exception e) {
                out.delete();
                act.runOnUiThread(() -> { dlg.dismiss(); Toast.makeText(act, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show(); });
            }
        }, "venom-update-download").start();
    }

    private static void install(Activity act, File apk) {
        if (android.os.Build.VERSION.SDK_INT >= 26 && !act.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(act, "Allow \"Install unknown apps\" for Venom Launcher, then tap Update again.", Toast.LENGTH_LONG).show();
            act.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + act.getPackageName())));
            return;
        }
        Uri uri = FileProvider.getUriForFile(act, act.getPackageName() + ".venomfiles", apk);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        act.startActivity(i);
    }

    private static String fetch(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(10000);
        try (InputStream in = c.getInputStream()) {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
            return b.toString("UTF-8");
        }
    }
}
