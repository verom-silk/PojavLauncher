package net.kdt.pojavlaunch.friends;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import net.kdt.pojavlaunch.R;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Friends = a list kept on this phone. The (tiny, stateless) presence server only answers one question:
 * "which of these usernames has a launcher open right now?". See friends_server/ in the repo root.
 */
public class FriendsClient {
    public static class Friend {
        public final String name;
        public final boolean online;
        public Friend(String name, boolean online) {
            this.name = name;
            this.online = online;
        }
    }

    public interface Callback<T> {
        void onResult(T result);
        void onError(String message);
    }

    private static final String PREFS = "venom_friends";

    private final Context mContext;
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
    private final Handler mMain = new Handler(Looper.getMainLooper());

    public FriendsClient(Context context) {
        mContext = context.getApplicationContext();
    }

    // ------------------------------------------------------------ server address

    public static String serverUrl(Context c) {
        String saved = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("server", "");
        String url = saved.isEmpty() ? c.getString(R.string.friends_server_url) : saved;
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static void setServerUrl(Context c, String url) {
        url = url.trim();
        if (!url.isEmpty() && !url.startsWith("http")) url = "https://" + url;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("server", url).apply();
    }

    public static boolean isConfigured(Context c) {
        return !serverUrl(c).contains("example.com");
    }

    // ------------------------------------------------------------ local friend list

    private SharedPreferences prefs() {
        return mContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(String username) {
        return "f_" + username.toLowerCase(Locale.ROOT);
    }

    public List<String> localFriends(String username) {
        List<String> list = new ArrayList<>(prefs().getStringSet(key(username), new HashSet<>()));
        Collections.sort(list, String::compareToIgnoreCase);
        return list;
    }

    public void addFriend(String username, String friend, Callback<Boolean> callback) {
        if (!friend.matches("[A-Za-z0-9_.]{1,32}")) { callback.onError("That is not a valid Minecraft username"); return; }
        if (friend.equalsIgnoreCase(username)) { callback.onError("You can't add yourself"); return; }
        Set<String> set = new HashSet<>(prefs().getStringSet(key(username), new HashSet<>()));
        for (String s : set) if (s.equalsIgnoreCase(friend)) { callback.onError(friend + " is already your friend"); return; }
        set.add(friend);
        prefs().edit().putStringSet(key(username), set).apply();
        callback.onResult(true);
    }

    public void removeFriend(String username, String friend, Callback<Boolean> callback) {
        Set<String> set = new HashSet<>(prefs().getStringSet(key(username), new HashSet<>()));
        set.remove(friend);
        prefs().edit().putStringSet(key(username), set).apply();
        callback.onResult(true);
    }

    // ------------------------------------------------------------ presence

    /** Announce that this user is online and report which friends are online. */
    public void refresh(String username, Callback<List<Friend>> callback) {
        final List<String> names = localFriends(username);
        if (!isConfigured(mContext)) {
            List<Friend> offline = new ArrayList<>();
            for (String n : names) offline.add(new Friend(n, false));
            callback.onResult(offline);
            return;
        }
        run(callback, () -> {
            String base = serverUrl(mContext);
            post(base + "/presence", new JSONObject().put("username", username));
            Set<String> online = new HashSet<>();
            if (!names.isEmpty()) {
                String body = get(base + "/online?names=" + URLEncoder.encode(String.join(",", names), "UTF-8"));
                org.json.JSONArray arr = new org.json.JSONArray(body);
                for (int i = 0; i < arr.length(); i++) online.add(arr.getString(i).toLowerCase(Locale.ROOT));
            }
            List<Friend> out = new ArrayList<>();
            for (String n : names) out.add(new Friend(n, online.contains(n.toLowerCase(Locale.ROOT))));
            Collections.sort(out, (a, b) -> a.online == b.online ? a.name.compareToIgnoreCase(b.name) : (a.online ? -1 : 1));
            return out;
        });
    }

    /** Fire-and-forget heartbeat, used by the launcher while any screen is open. */
    public void ping(String username) {
        if (username == null || !username.matches("[A-Za-z0-9_.]{1,32}") || !isConfigured(mContext)) return;
        mExecutor.execute(() -> {
            try { post(serverUrl(mContext) + "/presence", new JSONObject().put("username", username)); }
            catch (Exception ignored) { }
        });
    }

    public void shutdown() {
        mExecutor.shutdownNow();
    }

    private interface Task<T> { T call() throws Exception; }

    private <T> void run(Callback<T> callback, Task<T> task) {
        mExecutor.execute(() -> {
            try {
                T result = task.call();
                mMain.post(() -> callback.onResult(result));
            } catch (Exception e) {
                String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                mMain.post(() -> callback.onError(msg));
            }
        });
    }

    private String get(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        return readResponse(c);
    }

    private String post(String url, JSONObject json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/json");
        try (OutputStream os = c.getOutputStream()) {
            os.write(json.toString().getBytes(StandardCharsets.UTF_8));
        }
        return readResponse(c);
    }

    private String readResponse(HttpURLConnection c) throws Exception {
        try {
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (in != null) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close();
            }
            String body = out.toString("UTF-8");
            if (code >= 400) throw new Exception("Server error " + code);
            return body;
        } finally {
            c.disconnect();
        }
    }
}
