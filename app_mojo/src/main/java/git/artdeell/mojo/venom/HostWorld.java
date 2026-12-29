package git.artdeell.mojo.venom;

import git.artdeell.mojo.instances.Instance;

import java.io.File;
import java.util.HashSet;

/** Hosting a world for friends: installs and maintains the bundled Venom Link mod in the selected profile. */
public final class HostWorld {
    private HostWorld() {}

    public static File modsDir(Instance inst) {
        return new File(inst.getGameDirectory(), "mods");
    }

    private static void fetch(Instance inst, String project, String label) throws Exception {
        ProfileInfo info = ProfileInfo.parse(inst.versionId);
        File dir = modsDir(inst);
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Could not create the mods folder.");
        try {
            ModrinthUtil.installProject(project, info.loader, info.mc, dir, 0, new HashSet<>());
        } catch (java.net.UnknownHostException | java.net.SocketTimeoutException | java.net.ConnectException e) {
            throw new Exception("No internet connection. Check your network and try again.");
        } catch (Exception e) {
            String m = e.getMessage() == null ? "" : e.getMessage();
            if (m.startsWith("No build")) {
                throw new Exception(label + " has no " + info.loader + " build for Minecraft " + info.mc
                        + " yet. Try another game version or loader for hosting.");
            }
            throw new Exception("Could not install " + label + ": " + (m.isEmpty() ? e.getClass().getSimpleName() : m));
        }
    }

    // ---- Venom Link: our own in-game mod (bundled in the app), Fabric 1.21.11.
    public static boolean isVenomLinkInstalled(Instance inst) {
        File[] files = modsDir(inst).listFiles();
        if (files == null) return false;
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("venom-link") && n.endsWith(".jar")) return true;
        }
        return false;
    }

    public static void installVenomLink(android.content.Context ctx, Instance inst) throws Exception {
        ProfileInfo info = ProfileInfo.parse(inst.versionId);
        if (!"fabric".equals(info.loader) || !"1.21.11".equals(info.mc)) {
            throw new Exception("Venom Link needs a Fabric 1.21.11 profile. This profile is " + info.label() + ".");
        }
        File dir = modsDir(inst);
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Could not create the mods folder.");
        // The mod needs Fabric API; e4mc gives the public address.
        fetch(inst, "fabric-api", "Fabric API");
        // e4mc does not work on Android (its QUIC native library fails), so switch it off; Venom Link has its own tunnel.
        File[] all = dir.listFiles();
        if (all != null) for (File f : all) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("e4mc") && n.endsWith(".jar")) f.renameTo(new File(f.getParentFile(), f.getName() + ".disabled"));
        }
        try (java.io.InputStream in = ctx.getAssets().open("venom/venom-link.jar");
             java.io.FileOutputStream out = new java.io.FileOutputStream(new File(dir, "venom-link.jar"))) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } catch (java.io.IOException e) {
            throw new Exception("This build of the launcher does not include the Venom Link mod. Update the launcher.");
        }
    }

    /** Keeps an already-installed Venom Link in step with the launcher: replaces an old jar and switches e4mc off. */
    public static void refreshVenomLink(android.content.Context ctx, Instance inst) {
        try {
            if (!isVenomLinkInstalled(inst)) return;
            File dir = modsDir(inst);
            File[] all = dir.listFiles();
            if (all != null) for (File f : all) {
                String n = f.getName().toLowerCase();
                if (n.startsWith("e4mc") && n.endsWith(".jar")) f.renameTo(new File(f.getParentFile(), f.getName() + ".disabled"));
            }
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            try (java.io.InputStream in = ctx.getAssets().open("venom/venom-link.jar")) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bytes.write(buf, 0, n);
            }
            File target = new File(dir, "venom-link.jar");
            if (all != null) for (File f : all) {
                String n = f.getName().toLowerCase();
                if (n.startsWith("venom-link") && n.endsWith(".jar") && !f.equals(target)) f.delete();
            }
            if (!target.exists() || target.length() != bytes.size()) {
                try (java.io.FileOutputStream out = new java.io.FileOutputStream(target)) { bytes.writeTo(out); }
            }
        } catch (Throwable ignored) { }
    }

    /** Fabric ignores *.jar.disabled, so this is reversible. */
    public static void disableFiles(java.util.List<File> files) {
        for (File f : files) f.renameTo(new File(f.getParentFile(), f.getName() + ".disabled"));
    }

    private static final java.util.concurrent.atomic.AtomicBoolean AUTO_BUSY = new java.util.concurrent.atomic.AtomicBoolean(false);

    /** Installs Venom Link (and Fabric API) by itself in the selected Fabric 1.21.11 profile, so Venom's menu just appears. */
    public static void autoInstall(final android.app.Activity act) {
        try {
            if (!androidx.preference.PreferenceManager.getDefaultSharedPreferences(act).getBoolean("venom_auto_link", true)) return;
            final Instance inst = git.artdeell.mojo.instances.Instances.loadSelectedInstance();
            if (inst == null || inst.versionId == null) return;
            ProfileInfo info = ProfileInfo.parse(inst.versionId);
            if (!"fabric".equals(info.loader) || !"1.21.11".equals(info.mc)) return;
            if (isVenomLinkInstalled(inst)) return;
            if (!AUTO_BUSY.compareAndSet(false, true)) return;
            android.widget.Toast.makeText(act, "Setting up the Venom menu for this profile...", android.widget.Toast.LENGTH_SHORT).show();
            final android.content.Context app = act.getApplicationContext();
            new Thread(() -> {
                String msg;
                try { installVenomLink(app, inst); msg = "Venom menu ready. It shows next time you play."; }
                catch (Exception e) { msg = "Could not set up the Venom menu (needs internet): " + e.getMessage(); }
                final String m = msg;
                AUTO_BUSY.set(false);
                act.runOnUiThread(() -> android.widget.Toast.makeText(act, m, android.widget.Toast.LENGTH_LONG).show());
            }).start();
        } catch (Throwable ignored) { }
    }
}
