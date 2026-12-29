package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.venom.VenomUi;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Worlds of the selected profile: back up, restore, import, export/share, duplicate, rename, delete. */
public class WorldsFragment extends Fragment {
    public static final String TAG = "WorldsFragment";

    private LinearLayout mRoot;
    private File mSaves, mBackups;
    private String mProfile = "";
    private final androidx.activity.result.ActivityResultLauncher<String> mPick =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPicked);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        mRoot = new LinearLayout(c);
        mRoot.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        mRoot.setPadding(p, p, p, p);
        sv.addView(mRoot);
        return sv;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void toast(String s) {
        if (isAdded()) Toast.makeText(requireContext(), s, Toast.LENGTH_LONG).show();
    }

    private void ui(Runnable r) {
        if (isAdded()) requireActivity().runOnUiThread(r);
    }

    private void refresh() {
        new Thread(() -> {
            Instance inst = Instances.loadSelectedInstance();
            if (inst == null) { ui(() -> build(null, new ArrayList<>(), new ArrayList<>())); return; }
            File dir = inst.getGameDirectory();
            mSaves = new File(dir, "saves");
            mBackups = new File(dir, "venom_backups");
            mProfile = inst.name == null ? "" : inst.name;
            File[] w = mSaves.listFiles(File::isDirectory);
            List<File> worlds = w == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(w));
            worlds.sort((a, b2) -> Long.compare(b2.lastModified(), a.lastModified()));
            File[] bk = mBackups.listFiles((d, n) -> n.endsWith(".zip"));
            List<File> backups = bk == null ? new ArrayList<>() : new ArrayList<>(Arrays.asList(bk));
            backups.sort((a, b2) -> Long.compare(b2.lastModified(), a.lastModified()));
            long[] sizes = new long[worlds.size()];
            for (int i = 0; i < sizes.length; i++) sizes[i] = size(worlds.get(i));
            ui(() -> build(inst, worlds, backups, sizes));
            Bundle args = getArguments();
            String iu = args == null ? null : args.getString("import_uri");
            if (iu != null) { args.remove("import_uri"); ui(() -> onPicked(Uri.parse(iu))); }
        }).start();
    }

    private void build(Instance inst, List<File> worlds, List<File> backups) { build(inst, worlds, backups, new long[worlds.size()]); }

    private void build(Instance inst, List<File> worlds, List<File> backups, long[] sizes) {
        if (!isAdded()) return;
        Context c = requireContext();
        mRoot.removeAllViews();
        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);
        mRoot.addView(VenomUi.text(c, "Worlds", 24, primary, true));
        TextView sub = VenomUi.text(c, inst == null ? "Create a profile first." : "Profile: " + mProfile + ". Back up before you try anything risky.", 13, secondary, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 10));
        mRoot.addView(sub);
        if (inst == null) return;

        LinearLayout actions = new LinearLayout(c);
        TextView imp = VenomUi.button(c, "Import world (.zip)", true);
        TextView all = VenomUi.button(c, "Back up all", false);
        actions.addView(imp, VenomUi.weight(c, 0));
        actions.addView(all, VenomUi.weight(c, 10));
        mRoot.addView(actions);
        TextView link = VenomUi.button(c, "Import from link", false);
        LinearLayout.LayoutParams lkp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lkp.topMargin = VenomUi.dp(c, 8);
        mRoot.addView(link, lkp);
        link.setOnClickListener(v -> importFromLink());
        imp.setOnClickListener(v -> mPick.launch("application/zip"));
        all.setOnClickListener(v -> {
            if (worlds.isEmpty()) { toast("No worlds to back up."); return; }
            toast("Backing up " + worlds.size() + " worlds...");
            new Thread(() -> {
                int ok = 0;
                for (File w : worlds) { try { backup(w); ok++; } catch (Exception ignored) {} }
                int n = ok;
                ui(() -> { toast("Backed up " + n + " of " + worlds.size() + " worlds."); refresh(); });
            }).start();
        });

        section("YOUR WORLDS (" + worlds.size() + ")");
        if (worlds.isEmpty()) hint("No worlds yet. Play once, or import a .zip world.");
        DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        for (int i = 0; i < worlds.size(); i++) {
            File w = worlds.get(i);
            LinearLayout card = VenomUi.card(c);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) card.getLayoutParams();
            lp.topMargin = VenomUi.dp(c, 8);
            card.addView(VenomUi.text(c, w.getName(), 16, primary, true));
            TextView meta = VenomUi.text(c, fmt(sizes[i]) + "   -   played " + df.format(new Date(lastPlayed(w))), 12, secondary, false);
            meta.setPadding(0, VenomUi.dp(c, 2), 0, 0);
            card.addView(meta);
            card.setOnClickListener(v -> worldMenu(w));
            mRoot.addView(card);
        }

        section("BACKUPS (" + backups.size() + ")");
        if (backups.isEmpty()) hint("Backups you make show up here.");
        for (File f : backups) {
            LinearLayout card = VenomUi.card(c);
            ((LinearLayout.LayoutParams) card.getLayoutParams()).topMargin = VenomUi.dp(c, 8);
            card.addView(VenomUi.text(c, f.getName().replace(".zip", ""), 14, primary, true));
            TextView meta = VenomUi.text(c, fmt(f.length()) + "   -   " + df.format(new Date(f.lastModified())), 12, secondary, false);
            card.addView(meta);
            card.setOnClickListener(v -> backupMenu(f));
            mRoot.addView(card);
        }
    }

    private void section(String s) {
        Context c = requireContext();
        TextView t = VenomUi.text(c, s, 12, getResources().getColor(R.color.secondary_text), true);
        t.setLetterSpacing(0.12f);
        t.setPadding(VenomUi.dp(c, 2), VenomUi.dp(c, 20), 0, VenomUi.dp(c, 2));
        mRoot.addView(t);
    }

    private void hint(String s) {
        Context c = requireContext();
        TextView t = VenomUi.text(c, s, 13, getResources().getColor(R.color.secondary_text), false);
        t.setPadding(VenomUi.dp(c, 2), VenomUi.dp(c, 4), 0, 0);
        mRoot.addView(t);
    }

    // ---------------------------------------------------------------- menus

    private void worldMenu(File w) {
        new AlertDialog.Builder(requireContext()).setTitle(w.getName())
                .setItems(new String[]{"Back up", "Share / export (.zip)", "Duplicate", "Rename", "Delete"}, (d, which) -> {
                    switch (which) {
                        case 0: run("Backing up...", () -> { backup(w); return "Backup saved in venom_backups."; }); break;
                        case 1: share(w); break;
                        case 2: run("Duplicating...", () -> { duplicate(w); return "World duplicated."; }); break;
                        case 3: rename(w); break;
                        default: confirmDelete(w, false);
                    }
                }).show();
    }

    private void backupMenu(File f) {
        new AlertDialog.Builder(requireContext()).setTitle(f.getName())
                .setItems(new String[]{"Restore as a new world", "Share (.zip)", "Delete backup"}, (d, which) -> {
                    if (which == 0) run("Restoring...", () -> { restore(f); return "Restored as a new world."; });
                    else if (which == 1) sendZip(f);
                    else confirmDelete(f, true);
                }).show();
    }

    /** Downloads a world .zip from a direct link the person pastes, then imports it. */
    private void importFromLink() {
        Context c = requireContext();
        EditText et = new EditText(c);
        et.setHint("https://... direct link to a world .zip");
        et.setSingleLine(true);
        new AlertDialog.Builder(c).setTitle("Import from link").setView(et)
                .setPositiveButton("Download", (d, w) -> {
                    String url = et.getText().toString().trim();
                    if (!url.startsWith("http")) { toast("Paste a full link starting with https://"); return; }
                    run("Downloading...", () -> {
                        File tmp = new File(requireContext().getCacheDir(), "venom_map.zip");
                        git.artdeell.mojo.venom.ModrinthUtil.download(url, tmp);
                        try (InputStream in = new FileInputStream(tmp)) { unzipWorld(in, "Downloaded world"); }
                        finally { tmp.delete(); }
                        return "World imported.";
                    });
                })
                .setNegativeButton("Cancel", null).show();
    }

    private interface Job { String go() throws Exception; }

    private void run(String start, Job job) {
        toast(start);
        new Thread(() -> {
            String msg;
            try { msg = job.go(); } catch (Exception e) { msg = "Failed: " + e.getMessage(); }
            String m = msg;
            ui(() -> { toast(m); refresh(); });
        }).start();
    }

    private void rename(File w) {
        EditText e = new EditText(requireContext());
        e.setText(w.getName());
        new AlertDialog.Builder(requireContext()).setTitle("Rename world").setView(e)
                .setPositiveButton("Rename", (d, x) -> {
                    String n = e.getText().toString().trim().replaceAll("[\\\\/:*?\"<>|]", "_");
                    if (n.isEmpty()) return;
                    File to = new File(mSaves, n);
                    if (to.exists()) { toast("A world with that name already exists."); return; }
                    toast(w.renameTo(to) ? "Renamed." : "Could not rename.");
                    refresh();
                }).setNegativeButton("Cancel", null).show();
    }

    private void confirmDelete(File f, boolean isBackup) {
        new AlertDialog.Builder(requireContext()).setTitle("Delete " + f.getName() + "?")
                .setMessage(isBackup ? "This backup will be removed." : "The world will be removed from this profile. Back it up first if you might want it.")
                .setPositiveButton("Delete", (d, x) -> run("Deleting...", () -> { deleteRec(f); return "Deleted."; }))
                .setNegativeButton("Cancel", null).show();
    }

    // ---------------------------------------------------------------- actions

    private File backup(File world) throws Exception {
        mBackups.mkdirs();
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date());
        File out = new File(mBackups, world.getName() + "_" + stamp + ".zip");
        zip(world, out);
        return out;
    }

    private void share(File w) {
        toast("Preparing zip...");
        new Thread(() -> {
            try {
                File dir = new File(requireContext().getCacheDir(), "venom_share");
                dir.mkdirs();
                File out = new File(dir, w.getName() + ".zip");
                zip(w, out);
                ui(() -> sendZip(out));
            } catch (Exception e) {
                ui(() -> toast("Failed: " + e.getMessage()));
            }
        }).start();
    }

    private void sendZip(File f) {
        try {
            Context c = requireContext();
            Uri u = FileProvider.getUriForFile(c, c.getPackageName() + ".venomfiles", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/zip");
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Share world"));
        } catch (Exception e) {
            toast("Could not share: " + e.getMessage());
        }
    }

    private void duplicate(File w) throws Exception {
        File to = new File(mSaves, w.getName() + " copy");
        int n = 2;
        while (to.exists()) to = new File(mSaves, w.getName() + " copy " + n++);
        copyRec(w, to);
    }

    private void restore(File zip) throws Exception {
        String base = zip.getName().replace(".zip", "").replaceAll("_\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2}$", "");
        try (InputStream in = new FileInputStream(zip)) { unzipWorld(in, base + " restored"); }
    }

    private void onPicked(@Nullable Uri uri) {
        if (uri == null || mSaves == null) return;
        String name = "Imported world";
        try (android.database.Cursor q = requireContext().getContentResolver().query(uri, null, null, null, null)) {
            if (q != null && q.moveToFirst()) {
                int i = q.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (i >= 0) name = q.getString(i).replaceAll("(?i)\\.zip$", "");
            }
        } catch (Exception ignored) {}
        String n = name;
        run("Importing...", () -> {
            try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) { unzipWorld(in, n); }
            return "World imported.";
        });
    }

    /** Extracts a zip that holds one world (level.dat at the root or inside a single folder). */
    private void unzipWorld(InputStream raw, String fallbackName) throws Exception {
        File tmp = new File(requireContext().getCacheDir(), "venom_import_" + System.nanoTime());
        tmp.mkdirs();
        try {
            try (ZipInputStream zin = new ZipInputStream(raw)) {
                ZipEntry e;
                byte[] buf = new byte[16384];
                while ((e = zin.getNextEntry()) != null) {
                    File f = new File(tmp, e.getName());
                    if (!f.getCanonicalPath().startsWith(tmp.getCanonicalPath() + File.separator)) continue; // zip-slip guard
                    if (e.isDirectory()) { f.mkdirs(); continue; }
                    f.getParentFile().mkdirs();
                    try (FileOutputStream o = new FileOutputStream(f)) {
                        int n;
                        while ((n = zin.read(buf)) > 0) o.write(buf, 0, n);
                    }
                }
            }
            File root = findWorldRoot(tmp, 0);
            if (root == null) throw new Exception("No level.dat found - this does not look like a world.");
            String name = root.equals(tmp) ? fallbackName : root.getName();
            name = name.replaceAll("[\\\\/:*?\"<>|]", "_");
            File to = new File(mSaves, name);
            int n = 2;
            while (to.exists()) to = new File(mSaves, name + " " + n++);
            mSaves.mkdirs();
            copyRec(root, to);
        } finally {
            deleteRec(tmp);
        }
    }

    private static File findWorldRoot(File dir, int depth) {
        if (new File(dir, "level.dat").exists()) return dir;
        if (depth > 2) return null;
        File[] kids = dir.listFiles(File::isDirectory);
        if (kids == null) return null;
        for (File k : kids) { File r = findWorldRoot(k, depth + 1); if (r != null) return r; }
        return null;
    }

    // ---------------------------------------------------------------- file helpers

    public static void zip(File src, File out) throws Exception {
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(out))) {
            addZip(z, src, src.getName());
        }
    }

    private static void addZip(ZipOutputStream z, File f, String path) throws Exception {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) addZip(z, k, path + "/" + k.getName());
            return;
        }
        if (f.getName().equals("session.lock")) return;
        z.putNextEntry(new ZipEntry(path));
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) z.write(buf, 0, n);
        }
        z.closeEntry();
    }

    private static void copyRec(File from, File to) throws Exception {
        if (from.isDirectory()) {
            to.mkdirs();
            File[] kids = from.listFiles();
            if (kids != null) for (File k : kids) copyRec(k, new File(to, k.getName()));
            return;
        }
        try (FileInputStream in = new FileInputStream(from); FileOutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private static void deleteRec(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRec(k);
        f.delete();
    }

    private static long size(File f) {
        if (f.isFile()) return f.length();
        long s = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) s += size(k);
        return s;
    }

    private static long lastPlayed(File w) {
        File lvl = new File(w, "level.dat");
        return lvl.exists() ? lvl.lastModified() : w.lastModified();
    }

    private static String fmt(long b) {
        if (b < 1024 * 1024) return Math.max(1, b / 1024) + " KB";
        if (b < 1024L * 1024 * 1024) return String.format(Locale.US, "%.1f MB", b / 1048576.0);
        return String.format(Locale.US, "%.2f GB", b / 1073741824.0);
    }
}
