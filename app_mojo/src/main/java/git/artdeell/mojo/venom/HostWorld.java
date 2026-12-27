package git.artdeell.mojo.venom;

import git.artdeell.mojo.Tools;
import git.artdeell.mojo.instances.Instance;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Host World": installs the e4mc mod from Modrinth into the selected profile and finds the public
 * *.e4mc.link address in the game log, so a LAN world can be shared with friends over the internet.
 */
public final class HostWorld {
    public static final String PROJECT = "e4mc";
    private static final Pattern ADDRESS = Pattern.compile("([a-z0-9][a-z0-9.-]*\\.e4mc\\.link)", Pattern.CASE_INSENSITIVE);

    private HostWorld() {}

    /** Returns null when the profile can use e4mc, otherwise a plain-language reason. */
    public static String problem(Instance inst) {
        if (inst == null) return "No profile selected. Create or select a profile on the Home screen first.";
        if (inst.versionId == null || inst.versionId.isEmpty()) return "This profile has no game version yet. Pick a version for it first.";
        ProfileInfo info = ProfileInfo.parse(inst.versionId);
        if (info.loader == null) {
            return "This profile has no mod loader. e4mc needs Fabric, Quilt, Forge or NeoForge. Install one for this profile first.";
        }
        if (info.mc == null) return "Could not tell which Minecraft version this profile uses (" + inst.versionId + ").";
        return null;
    }

    public static File modsDir(Instance inst) {
        return new File(inst.getGameDirectory(), "mods");
    }

    public static boolean isInstalled(Instance inst) {
        File[] files = modsDir(inst).listFiles();
        if (files == null) return false;
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("e4mc") && n.endsWith(".jar")) return true;
        }
        return false;
    }

    public static final String OFFLINE_LAN = "offlinelan";

    public static boolean isOfflineLanInstalled(Instance inst) {
        File[] files = modsDir(inst).listFiles();
        if (files == null) return false;
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("offlinelan") && n.endsWith(".jar")) return true;
        }
        return false;
    }

    /** OfflineLAN (Fabric only) adds an Online Mode switch to "Open to LAN" so cracked friends can join. */
    public static void installOfflineLan(Instance inst) throws Exception {
        String why = problem(inst);
        if (why != null) throw new Exception(why);
        ProfileInfo info = ProfileInfo.parse(inst.versionId);
        if (!"fabric".equals(info.loader)) {
            throw new Exception("The cracked-friends add-on (OfflineLAN) only supports Fabric. This profile uses " + info.loader + ".");
        }
        fetch(inst, OFFLINE_LAN, "OfflineLAN");
    }

    /** Downloads the newest e4mc build for this profile (plus required libraries). Throws a readable message. */
    public static void install(Instance inst) throws Exception {
        String why = problem(inst);
        if (why != null) throw new Exception(why);
        fetch(inst, PROJECT, "e4mc");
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

    /** e4mc's own servers (relay/broker/website) also end in .e4mc.link but are not your world's address. */
    private static boolean isInfrastructure(String host) {
        String first = host.substring(0, host.indexOf('.'));
        return first.equals("broker") || first.equals("www") || first.equals("api") || first.equals("docs")
                || first.equals("e4mc") || first.equals("relay") || first.equals("status") || host.equals("e4mc.link");
    }

    /** Last log line where e4mc reported a failure, shortened, or null. */
    public static String lastProblem() {
        File log = new File(Tools.DIR_GAME_HOME, "latestlog.txt");
        if (!log.exists()) return null;
        try (RandomAccessFile f = new RandomAccessFile(log, "r")) {
            long len = f.length();
            int n = (int) Math.min(len, 512 * 1024);
            byte[] buf = new byte[n];
            f.seek(len - n);
            f.readFully(buf);
            String hit = null;
            for (String line : new String(buf, "UTF-8").split("\\r?\\n")) {
                String l = line.toLowerCase();
                if (l.contains("e4mc") && (l.contains("fail") || l.contains("error") || l.contains("exception")
                        || l.contains("unable") || l.contains("refused") || l.contains("timed out"))) {
                    hit = line.trim();
                }
            }
            if (hit == null) return null;
            return hit.length() > 180 ? hit.substring(0, 180) + "..." : hit;
        } catch (Exception e) {
            return null;
        }
    }

    /** Newest *.e4mc.link address found in the game log, or null if there is none yet. */
    public static String findAddress() {
        File log = new File(Tools.DIR_GAME_HOME, "latestlog.txt");
        if (!log.exists()) return null;
        try (RandomAccessFile f = new RandomAccessFile(log, "r")) {
            long len = f.length();
            int n = (int) Math.min(len, 512 * 1024);
            byte[] buf = new byte[n];
            f.seek(len - n);
            f.readFully(buf);
            Matcher m = ADDRESS.matcher(new String(buf, "UTF-8"));
            String last = null;
            while (m.find()) {
                String a = m.group(1).toLowerCase();
                if (!isInfrastructure(a)) last = a;
            }
            return last;
        } catch (Exception e) {
            return null;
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
}
