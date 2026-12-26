package git.artdeell.mojo.venom;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/** Looks up a profile's installed mods on Modrinth by file hash: what they are, and whether newer versions exist. */
public final class ModTools {
    private ModTools() { }

    public static final class Entry {
        public File file;
        public String sha1, projectId, title, current;
        public String newVersion, newUrl, newName;
        public boolean known, update;
    }

    public static String sha1(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static String post(String url, String body) throws Exception {
        HttpURLConnection c = ModrinthUtil.open(url);
        try {
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json");
            try (OutputStream o = c.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
            if (c.getResponseCode() != 200) throw new Exception("Modrinth answered HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                return b.toString("UTF-8");
            }
        } finally {
            c.disconnect();
        }
    }

    public static List<Entry> scan(File modsDir, String loader, String mc) throws Exception {
        List<Entry> out = new ArrayList<>();
        File[] jars = modsDir.listFiles((d, n) -> n.toLowerCase().endsWith(".jar"));
        if (jars == null || jars.length == 0) return out;
        JSONArray hashes = new JSONArray();
        for (File f : jars) {
            Entry e = new Entry();
            e.file = f;
            e.sha1 = sha1(f);
            e.title = f.getName();
            out.add(e);
            hashes.put(e.sha1);
        }
        JSONObject known = new JSONObject(post(ModrinthUtil.API + "/version_files",
                new JSONObject().put("hashes", hashes).put("algorithm", "sha1").toString()));
        JSONObject body = new JSONObject().put("hashes", hashes).put("algorithm", "sha1");
        if (loader != null) body.put("loaders", new JSONArray().put(loader));
        if (mc != null) body.put("game_versions", new JSONArray().put(mc));
        JSONObject latest = new JSONObject(post(ModrinthUtil.API + "/version_files/update", body.toString()));
        for (Entry e : out) {
            JSONObject k = known.optJSONObject(e.sha1);
            if (k == null) continue;
            e.known = true;
            e.projectId = k.optString("project_id");
            e.current = k.optString("version_number");
            e.title = k.optString("name", e.title);
            JSONObject l = latest.optJSONObject(e.sha1);
            if (l == null) continue;
            JSONArray files = l.optJSONArray("files");
            if (files == null || files.length() == 0) continue;
            JSONObject pick = files.getJSONObject(0);
            for (int i = 0; i < files.length(); i++) if (files.getJSONObject(i).optBoolean("primary")) pick = files.getJSONObject(i);
            String newSha = pick.optJSONObject("hashes") == null ? "" : pick.getJSONObject("hashes").optString("sha1");
            if (!newSha.isEmpty() && !newSha.equals(e.sha1)) {
                e.update = true;
                e.newVersion = l.optString("version_number");
                e.newUrl = pick.optString("url");
                e.newName = pick.optString("filename");
            }
        }
        return out;
    }

    public static void applyUpdate(Entry e) throws Exception {
        File dir = e.file.getParentFile();
        File tmp = new File(dir, e.newName + ".part");
        ModrinthUtil.download(e.newUrl, tmp);
        if (!tmp.renameTo(new File(dir, e.newName))) { tmp.delete(); throw new Exception("could not save " + e.newName); }
        if (!e.newName.equals(e.file.getName())) e.file.delete();
    }

    /** Builds a Pack Studio pack from the mods Modrinth recognises in this folder. */
    public static Pack toPack(String name, String mc, String loader, List<Entry> entries) {
        Pack p = new Pack(name, mc, loader);
        for (Entry e : entries) if (e.known && e.projectId != null && !p.has(e.projectId)) p.mods.add(new Pack.Mod(e.projectId, e.title, null));
        return p;
    }
}
