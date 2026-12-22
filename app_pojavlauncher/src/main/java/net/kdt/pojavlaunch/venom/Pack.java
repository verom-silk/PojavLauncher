package net.kdt.pojavlaunch.venom;

import android.content.Context;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** A user-made modpack: just a name, a Minecraft version, a loader and a list of Modrinth projects. */
public class Pack {
    public static final String PREFIX = "VENOM1-";

    public static class Mod {
        public String id, title, icon;
        public Mod(String id, String title, String icon) {
            this.id = id; this.title = title; this.icon = icon == null ? "" : icon;
        }
    }

    public String name, mc, loader;
    public final List<Mod> mods = new ArrayList<>();

    public Pack(String name, String mc, String loader) {
        this.name = name; this.mc = mc; this.loader = loader;
    }

    public boolean has(String projectId) {
        for (Mod m : mods) if (m.id.equals(projectId)) return true;
        return false;
    }

    public void remove(String projectId) {
        for (int i = 0; i < mods.size(); i++) if (mods.get(i).id.equals(projectId)) { mods.remove(i); return; }
    }

    /** Versions named like 26.1 (year based) need Java 25, which this launcher does not bundle (Java 8, 17, 21 only). */
    public static boolean isRunnable(String versionId) {
        return versionId != null && !versionId.matches("^(2[5-9]|[3-9]\\d)\\.\\d+.*");
    }

    public static String safeName(String n) {
        String s = n.trim().replaceAll("[^A-Za-z0-9 _-]", "_");
        return s.isEmpty() ? "pack" : s;
    }

    public JSONObject toJson(boolean withIcons) throws Exception {
        JSONObject o = new JSONObject();
        o.put("n", name); o.put("m", mc); o.put("l", loader);
        JSONArray a = new JSONArray();
        for (Mod m : mods) {
            JSONObject j = new JSONObject();
            j.put("i", m.id); j.put("t", m.title);
            if (withIcons) j.put("c", m.icon);
            a.put(j);
        }
        o.put("mods", a);
        return o;
    }

    public static Pack fromJson(JSONObject o) throws Exception {
        Pack p = new Pack(o.getString("n"), o.getString("m"), o.getString("l"));
        JSONArray a = o.getJSONArray("mods");
        for (int i = 0; i < a.length(); i++) {
            JSONObject j = a.getJSONObject(i);
            p.mods.add(new Mod(j.getString("i"), j.optString("t"), j.optString("c", "")));
        }
        return p;
    }

    // ---------------------------------------------------------------- share code

    public String toShareCode() throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bo)) {
            gz.write(toJson(false).toString().getBytes("UTF-8"));
        }
        return PREFIX + Base64.encodeToString(bo.toByteArray(), Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
    }

    public static Pack fromShareCode(String code) throws Exception {
        code = code.trim();
        int i = code.indexOf(PREFIX);
        if (i < 0) throw new Exception("Not a Venom pack code");
        String b64 = code.substring(i + PREFIX.length()).replaceAll("\\s+", "");
        byte[] raw = Base64.decode(b64, Base64.URL_SAFE | Base64.NO_WRAP);
        try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(raw))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return fromJson(new JSONObject(out.toString("UTF-8")));
        }
    }

    // ---------------------------------------------------------------- storage

    private static File dir(Context c) {
        File d = new File(c.getFilesDir(), "venom_packs");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public void save(Context c) throws Exception {
        try (FileOutputStream f = new FileOutputStream(new File(dir(c), safeName(name) + ".json"))) {
            f.write(toJson(true).toString().getBytes("UTF-8"));
        }
    }

    public void delete(Context c) {
        new File(dir(c), safeName(name) + ".json").delete();
    }

    public static boolean exists(Context c, String name) {
        return new File(dir(c), safeName(name) + ".json").exists();
    }

    public static Pack load(Context c, String name) {
        try {
            File f = new File(dir(c), safeName(name) + ".json");
            byte[] b = new byte[(int) f.length()];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int off = 0;
                while (off < b.length) { int n = in.read(b, off, b.length - off); if (n < 0) break; off += n; }
            }
            return fromJson(new JSONObject(new String(b, "UTF-8")));
        } catch (Exception e) {
            return null;
        }
    }

    public static List<Pack> loadAll(Context c) {
        List<Pack> list = new ArrayList<>();
        File[] files = dir(c).listFiles((d, n) -> n.endsWith(".json"));
        if (files == null) return list;
        java.util.Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File f : files) {
            Pack p = load(c, f.getName().substring(0, f.getName().length() - 5));
            if (p != null) list.add(p);
        }
        return list;
    }
}
