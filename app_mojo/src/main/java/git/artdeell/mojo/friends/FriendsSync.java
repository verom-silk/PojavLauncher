package git.artdeell.mojo.friends;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import git.artdeell.mojo.LauncherActivity;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.venom.VenomUi;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One heartbeat: tells the friends server we are online (and which multiplayer server the game is on),
 * then turns any pending invites into notifications. Works from both the launcher and the game process.
 */
public class FriendsSync {
    public static final String EXTRA_INVITE_FROM = "venom_invite_from";
    public static final String EXTRA_INVITE_SERVER = "venom_invite_server";
    public static final String JOIN_FILE = "venom_join.txt";
    private static final String CHANNEL = "venom_invites";

    private static final Pattern CONNECT = Pattern.compile("Connecting to ([^\\s,]+), (\\d+)");
    private static final Pattern ENDED = Pattern.compile("(?i)disconnected|Stopping worker threads|Stopping!|Starting integrated minecraft server|Saving worlds");

    /** Call from a background thread. */
    public static void tick(Context ctx, boolean gameRunning) {
        Account acc = VenomUi.currentAccount();
        if (acc == null) return;
        String server = gameRunning ? currentServerFromLog() : "";
        List<String[]> invites = FriendsClient.syncBlocking(ctx, acc.username, server);
        for (String[] inv : invites) notifyInvite(ctx, inv[0], inv[1]);
    }

    /** Reads the tail of latestlog.txt and finds the multiplayer server the game is connected to, if any. */
    public static String currentServerFromLog() {
        try (RandomAccessFile f = new RandomAccessFile(new File(Tools.DIR_GAME_HOME, "latestlog.txt"), "r")) {
            long len = f.length();
            int n = (int) Math.min(len, 96 * 1024);
            byte[] buf = new byte[n];
            f.seek(len - n);
            f.readFully(buf);
            String tail = new String(buf, "UTF-8");
            Matcher m = CONNECT.matcher(tail);
            String host = null, port = null;
            int end = -1;
            while (m.find()) { host = m.group(1); port = m.group(2); end = m.end(); }
            if (host == null) return "";
            if (ENDED.matcher(tail.substring(end)).find()) return "";
            return "25565".equals(port) ? host : host + ":" + port;
        } catch (Exception e) {
            return "";
        }
    }

    /** Last server the game connected to, even if it has since disconnected. */
    public static String lastServerFromLog() {
        try (RandomAccessFile f = new RandomAccessFile(new File(Tools.DIR_GAME_HOME, "latestlog.txt"), "r")) {
            long len = f.length();
            int n = (int) Math.min(len, 256 * 1024);
            byte[] buf = new byte[n];
            f.seek(len - n);
            f.readFully(buf);
            Matcher m = CONNECT.matcher(new String(buf, "UTF-8"));
            String host = null, port = null;
            while (m.find()) { host = m.group(1); port = m.group(2); }
            if (host == null) return "";
            return "25565".equals(port) ? host : host + ":" + port;
        } catch (Exception e) {
            return "";
        }
    }

    private static void notifyInvite(Context c, String from, String server) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Server invites", NotificationManager.IMPORTANCE_HIGH));
            }
            Intent i = new Intent(c, LauncherActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(EXTRA_INVITE_FROM, from)
                    .putExtra(EXTRA_INVITE_SERVER, server);
            int id = (from + server).hashCode();
            PendingIntent pi = PendingIntent.getActivity(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
            b.setSmallIcon(R.drawable.notif_icon)
                    .setContentTitle(from + " invited you to play")
                    .setContentText("Server: " + server + "  (tap to join)")
                    .setStyle(new Notification.BigTextStyle().bigText(from + " invited you to the server\n" + server + "\nTap to join."))
                    .setContentIntent(pi)
                    .setAutoCancel(true);
            nm.notify(id, b.build());
        } catch (Throwable ignored) { }
    }

    /** Tells the next game launch to connect straight to this server. */
    public static void queueJoin(String server) {
        try {
            java.io.FileWriter w = new java.io.FileWriter(new File(Tools.DIR_GAME_HOME, JOIN_FILE));
            w.write(server);
            w.close();
        } catch (Exception ignored) { }
    }

    /** Reads and deletes the queued join target. */
    public static String takeJoin() {
        File f = new File(Tools.DIR_GAME_HOME, JOIN_FILE);
        if (!f.exists()) return null;
        try {
            byte[] b = java.nio.file.Files.readAllBytes(f.toPath());
            String s = new String(b, "UTF-8").trim();
            return s.isEmpty() ? null : s;
        } catch (Exception e) {
            return null;
        } finally {
            f.delete();
        }
    }
}
