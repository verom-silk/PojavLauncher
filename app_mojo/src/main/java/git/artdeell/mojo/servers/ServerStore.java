package git.artdeell.mojo.servers;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import git.artdeell.mojo.Tools;
import git.artdeell.mojo.friends.FriendsSync;

/** Saved favourites and recently played multiplayer servers (all local). */
public class ServerStore {
    public static class Entry {
        public final String name, ip;
        public final long ts;
        public Entry(String name, String ip, long ts) { this.name = name; this.ip = ip; this.ts = ts; }
    }

    private final SharedPreferences mPrefs;

    public ServerStore(Context c) {
        mPrefs = c.getSharedPreferences("venom_servers", Context.MODE_PRIVATE);
    }

    private List<Entry> read(String key) {
        List<Entry> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(mPrefs.getString(key, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                out.add(new Entry(o.optString("name", o.getString("ip")), o.getString("ip"), o.optLong("ts")));
            }
        } catch (Exception ignored) { }
        return out;
    }

    private void write(String key, List<Entry> l) {
        JSONArray a = new JSONArray();
        try {
            for (Entry e : l) a.put(new JSONObject().put("name", e.name).put("ip", e.ip).put("ts", e.ts));
        } catch (Exception ignored) { }
        mPrefs.edit().putString(key, a.toString()).apply();
    }

    public List<Entry> favorites() { return read("fav"); }
    public List<Entry> recents() { return read("recent"); }

    public boolean isFavorite(String ip) {
        for (Entry e : favorites()) if (e.ip.equalsIgnoreCase(ip)) return true;
        return false;
    }

    public void addFavorite(String name, String ip) {
        List<Entry> l = favorites();
        for (Entry e : l) if (e.ip.equalsIgnoreCase(ip)) return;
        l.add(new Entry(name == null || name.isEmpty() ? ip : name, ip, System.currentTimeMillis()));
        write("fav", l);
    }

    public void removeFavorite(String ip) {
        List<Entry> l = favorites();
        l.removeIf(e -> e.ip.equalsIgnoreCase(ip));
        write("fav", l);
    }

    public void removeRecent(String ip) {
        List<Entry> l = recents();
        l.removeIf(e -> e.ip.equalsIgnoreCase(ip));
        write("recent", l);
    }

    public void recordPlayed(String ip, long ts) {
        if (ip == null || ip.isEmpty()) return;
        List<Entry> l = recents();
        l.removeIf(e -> e.ip.equalsIgnoreCase(ip));
        l.add(0, new Entry(ip, ip, ts));
        while (l.size() > 8) l.remove(l.size() - 1);
        write("recent", l);
    }

    /** Picks up the last server the game connected to (from the previous game session's log). */
    public void recordFromLog() {
        try {
            File log = new File(Tools.DIR_GAME_HOME, "latestlog.txt");
            if (!log.exists()) return;
            long ts = log.lastModified();
            if (ts <= mPrefs.getLong("log_ts", 0)) return;
            String ip = FriendsSync.lastServerFromLog();
            mPrefs.edit().putLong("log_ts", ts).apply();
            if (!ip.isEmpty()) recordPlayed(ip, ts);
        } catch (Exception ignored) { }
    }
}
