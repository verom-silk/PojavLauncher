package git.artdeell.mojo.servers;

import git.artdeell.mojo.Tools;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Hands a "join this server" request from the launcher to the next game launch, and reads the game log. */
public class ServerJoin {
    public static final String JOIN_FILE = "venom_join.txt";
    private static final Pattern CONNECT = Pattern.compile("Connecting to ([^\\s,]+), (\\d+)");

    public static void queueJoin(String server) {
        try {
            java.io.FileWriter w = new java.io.FileWriter(new File(Tools.DIR_GAME_HOME, JOIN_FILE));
            w.write(server);
            w.close();
        } catch (Exception ignored) { }
    }

    public static String takeJoin() {
        File f = new File(Tools.DIR_GAME_HOME, JOIN_FILE);
        if (!f.exists()) return null;
        try {
            String s = new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8").trim();
            return s.isEmpty() ? null : s;
        } catch (Exception e) {
            return null;
        } finally {
            f.delete();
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
}
