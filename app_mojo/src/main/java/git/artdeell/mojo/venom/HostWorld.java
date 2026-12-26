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

    // ---- Local Multiplayer (third-party Fabric mod, 1.21.11): Session-ID invites over e4mc.
    // We do not ship its jar (the repo has no license). The launcher downloads it from the author's page on request.
    private static final String LM_DIR_API = "https://api.github.com/repos/saimafzal1500-droid/local-multiplayer/contents/download";
    private static final String LM_FALLBACK = "https://github.com/saimafzal1500-droid/local-multiplayer/raw/main/download/local-multiplayer-fabric-1.21.11-1.1.1.jar";

    public static boolean isSessionModInstalled(Instance inst) {
        File[] files = modsDir(inst).listFiles();
        if (files == null) return false;
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("local-multiplayer") && n.endsWith(".jar")) return true;
        }
        return false;
    }

    /** Names of separately installed e4mc / Fabric API jars (the mod already bundles both). */
    public static java.util.List<File> sessionModDuplicates(Instance inst) {
        java.util.List<File> out = new java.util.ArrayList<>();
        File[] files = modsDir(inst).listFiles();
        if (files == null) return out;
        for (File f : files) {
            String n = f.getName().toLowerCase();
            if (n.endsWith(".jar") && (n.startsWith("e4mc") || n.startsWith("fabric-api"))) out.add(f);
        }
        return out;
    }

    public static void installSessionMod(Instance inst) throws Exception {
        ProfileInfo info = ProfileInfo.parse(inst.versionId);
        if (!"fabric".equals(info.loader) || !"1.21.11".equals(info.mc)) {
            throw new Exception("Session ID mode needs a Fabric 1.21.11 profile. This profile is " + info.label() + ".");
        }
        File dir = modsDir(inst);
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Could not create the mods folder.");
        String url = LM_FALLBACK, name = "local-multiplayer-fabric-1.21.11-1.1.1.jar";
        try {
            org.json.JSONArray arr = new org.json.JSONArray(ModrinthUtil.getString(LM_DIR_API));
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.getJSONObject(i);
                String n = o.optString("name");
                if (n.endsWith(".jar") && n.contains("1.21.11") && n.compareTo(name) >= 0 && o.optString("download_url").startsWith("https://")) {
                    name = n;
                    url = o.getString("download_url");
                }
            }
        } catch (Exception ignored) { }
        File[] old = dir.listFiles();
        File tmp = new File(dir, name + ".part");
        try {
            ModrinthUtil.download(url, tmp);
        } catch (Exception e) {
            tmp.delete();
            throw new Exception("Could not download the mod (" + e.getMessage() + "). Check your internet and try again.");
        }
        if (old != null) for (File f : old) {
            String n = f.getName().toLowerCase();
            if (n.startsWith("local-multiplayer") && n.endsWith(".jar")) f.delete();
        }
        if (!tmp.renameTo(new File(dir, name))) throw new Exception("Could not save the mod file.");
    }

    /** Fabric ignores *.jar.disabled, so this is reversible. */
    public static void disableFiles(java.util.List<File> files) {
        for (File f : files) f.renameTo(new File(f.getParentFile(), f.getName() + ".disabled"));
    }
}
