package git.artdeell.mojo.venom;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Toast;

import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;

import java.io.File;
import java.util.HashSet;

/** Offline skins only show in game through the CustomSkinLoader mod, so install it for the selected profile on request. */
public final class SkinMod {
    private SkinMod() { }

    public static boolean hasMod(Instance inst) {
        File[] f = new File(inst.getGameDirectory(), "mods").listFiles((d, n) -> n.toLowerCase().contains("customskinloader") && n.endsWith(".jar"));
        return f != null && f.length > 0;
    }

    public static void offerInstall(Activity a) {
        Instance inst = Instances.loadSelectedInstance();
        if (inst == null || hasMod(inst)) return;
        ProfileInfo info = ProfileInfo.parse(inst.versionId);
        if (info.loader == null) {
            new AlertDialog.Builder(a).setTitle("Skin needs a modded profile")
                    .setMessage("Offline skins show in game only on a Fabric, Forge or NeoForge profile (with the CustomSkinLoader mod). Plain vanilla can't show them. Create a Fabric profile and apply the skin there.")
                    .setPositiveButton("OK", null).show();
            return;
        }
        new AlertDialog.Builder(a).setTitle("Show skin in game")
                .setMessage("Your skin is saved, but the game shows Steve until the CustomSkinLoader mod is installed in profile \"" + inst.name + "\". Install it now?")
                .setPositiveButton("Install", (d, w) -> {
                    Toast.makeText(a, "Installing CustomSkinLoader...", Toast.LENGTH_SHORT).show();
                    new Thread(() -> {
                        String msg;
                        try {
                            File mods = new File(inst.getGameDirectory(), "mods");
                            mods.mkdirs();
                            ModrinthUtil.installProject("customskinloader", info.loader, info.mc, mods, 0, new HashSet<>());
                            msg = hasMod(inst) ? "Installed. Launch the game and your skin will show." : "No CustomSkinLoader build exists for " + info.label() + ".";
                        } catch (Exception e) {
                            msg = "Install failed: " + e.getMessage();
                        }
                        final String m = msg;
                        a.runOnUiThread(() -> Toast.makeText(a, m, Toast.LENGTH_LONG).show());
                    }).start();
                })
                .setNegativeButton("Later", null).show();
    }

    private static File library(android.content.Context c) {
        File d = new File(c.getFilesDir(), "venom_skin_library");
        d.mkdirs();
        return d;
    }

    /** Keeps a copy of every skin the person applies, so the in-game Skins screen can offer them again. */
    public static void addToLibrary(android.content.Context c, File skin) {
        try {
            File dst = new File(library(c), "skin_" + new java.text.SimpleDateFormat("MMdd_HHmmss", java.util.Locale.US).format(new java.util.Date()) + ".png");
            try (java.io.InputStream in = new java.io.FileInputStream(skin); java.io.FileOutputStream out = new java.io.FileOutputStream(dst)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            File[] all = library(c).listFiles();
            if (all != null && all.length > 20) {
                java.util.Arrays.sort(all, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
                for (int k = 0; k < all.length - 20; k++) all[k].delete();
            }
        } catch (Exception ignored) { }
    }

    /** Copies the library into the profile's folder where the in-game Skins screen reads it. */
    public static void syncLibrary(android.content.Context c, Instance inst) {
        try {
            File[] all = library(c).listFiles();
            if (all == null) return;
            File dst = new File(inst.getGameDirectory(), "CustomSkinLoader/LocalSkin/venom_library");
            dst.mkdirs();
            for (File f : all) {
                File t = new File(dst, f.getName());
                if (t.exists() && t.length() == f.length()) continue;
                try (java.io.InputStream in = new java.io.FileInputStream(f); java.io.FileOutputStream out = new java.io.FileOutputStream(t)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
            }
        } catch (Exception ignored) { }
    }
}
