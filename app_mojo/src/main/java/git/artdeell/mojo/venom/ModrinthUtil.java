package git.artdeell.mojo.venom;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Set;

/** Minimal Modrinth + HTTP helpers shared by Pack Studio and Skins. */
public final class ModrinthUtil {
    public static final String API = "https://api.modrinth.com/v2";
    public static final String UA = "VenomLauncher/1.0 (github.com/verom-silk/PojavLauncher)";

    private ModrinthUtil() {}

    public static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(25000);
        c.setRequestProperty("User-Agent", UA);
        return c;
    }

    public static byte[] getBytes(String url) throws Exception {
        HttpURLConnection c = open(url);
        try {
            if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                return out.toByteArray();
            }
        } finally {
            c.disconnect();
        }
    }

    public static String getString(String url) throws Exception {
        return new String(getBytes(url), "UTF-8");
    }

    public static Bitmap getBitmap(String url) {
        try {
            byte[] b = getBytes(url);
            return BitmapFactory.decodeByteArray(b, 0, b.length);
        } catch (Exception e) {
            return null;
        }
    }

    public static void download(String url, File target) throws Exception {
        HttpURLConnection c = open(url);
        try {
            if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(target)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
        } finally {
            c.disconnect();
        }
    }

    /** Downloads the newest compatible version of a project (and its required dependencies) into dir. */
    public static void installProject(String projectId, String loader, String mc, File dir,
                                      int depth, Set<String> seen) throws Exception {
        if (!seen.add(projectId) || depth > 3) return;
        StringBuilder url = new StringBuilder(API + "/project/" + projectId + "/version?include_changelog=false");
        if (loader != null) url.append("&loaders=").append(URLEncoder.encode("[\"" + loader + "\"]", "UTF-8"));
        if (mc != null) url.append("&game_versions=").append(URLEncoder.encode("[\"" + mc + "\"]", "UTF-8"));
        JSONArray versions = new JSONArray(getString(url.toString()));
        if (versions.length() == 0) throw new Exception("No build of this for " + (loader == null ? "" : loader + " ") + (mc == null ? "your version" : mc));
        JSONObject version = versions.getJSONObject(0);
        JSONArray files = version.getJSONArray("files");
        JSONObject file = files.getJSONObject(0);
        for (int i = 0; i < files.length(); i++) {
            if (files.getJSONObject(i).optBoolean("primary")) { file = files.getJSONObject(i); break; }
        }
        File out = new File(dir, file.getString("filename"));
        if (!out.exists()) {
            File tmp = new File(dir, out.getName() + ".part");
            download(file.getString("url"), tmp);
            if (!tmp.renameTo(out)) throw new Exception("Could not save " + out.getName());
        }
        JSONArray deps = version.optJSONArray("dependencies");
        if (deps != null) {
            for (int i = 0; i < deps.length(); i++) {
                JSONObject d = deps.getJSONObject(i);
                if ("required".equals(d.optString("dependency_type")) && !d.isNull("project_id")) {
                    installProject(d.getString("project_id"), loader, mc, dir, depth + 1, seen);
                }
            }
        }
    }
}
