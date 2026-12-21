package net.kdt.pojavlaunch.friends;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tiny HTTP client for the launcher friends server (see friends_server/ in the repo root).
 * All calls run on a background thread and report back on the main thread.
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

    private final String mBaseUrl;
    private final ExecutorService mExecutor = Executors.newSingleThreadExecutor();
    private final Handler mMain = new Handler(Looper.getMainLooper());

    public FriendsClient(String baseUrl) {
        mBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** Tell the server this user is online and fetch their friends in one go. */
    public void refresh(String username, Callback<List<Friend>> callback) {
        run(callback, () -> {
            post("/presence", new JSONObject().put("username", username));
            String body = get("/friends?username=" + URLEncoder.encode(username, "UTF-8"));
            JSONArray array = new JSONArray(body);
            List<Friend> friends = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                friends.add(new Friend(o.getString("name"), o.getBoolean("online")));
            }
            return friends;
        });
    }

    public void addFriend(String username, String friend, Callback<Boolean> callback) {
        run(callback, () -> {
            post("/friends/add", new JSONObject().put("username", username).put("friend", friend));
            return true;
        });
    }

    public void removeFriend(String username, String friend, Callback<Boolean> callback) {
        run(callback, () -> {
            post("/friends/remove", new JSONObject().put("username", username).put("friend", friend));
            return true;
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

    private String get(String path) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(mBaseUrl + path).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(6000);
        return readResponse(c);
    }

    private String post(String path, JSONObject json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(mBaseUrl + path).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(6000);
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
            if (code >= 400) {
                String err = body;
                try { err = new JSONObject(body).optString("error", body); } catch (Exception ignored) {}
                throw new Exception(err);
            }
            return body;
        } finally {
            c.disconnect();
        }
    }
}
