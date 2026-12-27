package venomlink;

import com.jcraft.jsch.ChannelShell;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Public address for the hosted world through the free Pinggy TCP tunnel (plain SSH remote forwarding, no account).
 * Equivalent to: ssh -p 443 -R0:localhost:PORT tcp@a.pinggy.io
 */
public final class PinggyTunnel {
    private static final String HOST = "a.pinggy.io";
    private static final int PORT = 443;
    private static final Pattern URL = Pattern.compile("tcp://([A-Za-z0-9.\\-]+):(\\d+)");
    private static volatile Session session;
    private static volatile boolean running;
    private static String step = "starting";

    private PinggyTunnel() { }

    public static synchronized void start(int localPort) {
        stop();
        running = true;
        VenomLinkClient.tunnelStatus = "Connecting to Pinggy...";
        VenomLinkClient.address = null;
        Thread t = new Thread(() -> run(localPort), "venom-link-pinggy");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized void stop() {
        running = false;
        Session s = session;
        session = null;
        if (s != null) try { s.disconnect(); } catch (Exception ignored) { }
        BoreTunnel.stop();
    }

    private static void run(int localPort) {
        try {
            step = "looking up " + HOST;
            String ip = BoreTunnel.resolve(HOST).getHostAddress();
            step = "connecting to " + HOST + ":" + PORT;
            JSch jsch = new JSch();
            Session s = jsch.getSession("tcp", ip, PORT);
            s.setConfig("StrictHostKeyChecking", "no");
            s.setPassword("x");
            s.setServerAliveInterval(20000);
            s.connect(15000);
            session = s;
            step = "opening the forward";
            s.setPortForwardingR("0.0.0.0", 0, "127.0.0.1", localPort);
            step = "waiting for the public address";
            VenomLinkClient.tunnelStatus = "Waiting for Pinggy address...";
            ChannelShell ch = (ChannelShell) s.openChannel("shell");
            ch.setPty(true);
            ch.setPtyType("dumb");
            InputStream in = ch.getInputStream();
            ch.connect(10000);
            StringBuilder buf = new StringBuilder();
            byte[] b = new byte[2048];
            long end = System.currentTimeMillis() + 30000;
            boolean found = false;
            while (running && s.isConnected()) {
                if (in.available() > 0) {
                    int n = in.read(b);
                    if (n < 0) break;
                    buf.append(new String(b, 0, n, "UTF-8"));
                    String text = buf.toString().replaceAll("\\u001B\\[[0-9;?]*[A-Za-z]", "");
                    Matcher m = URL.matcher(text);
                    if (!found && m.find()) {
                        found = true;
                        VenomLinkClient.address = m.group(1) + ":" + m.group(2);
                        VenomLinkClient.tunnelStatus = "Open! Address: " + VenomLinkClient.address + " (free tunnel lasts about 1 hour)";
                    }
                    if (buf.length() > 20000) buf.delete(0, 10000);
                } else {
                    if (!found && System.currentTimeMillis() > end) {
                        String t = buf.toString().replaceAll("\\s+", " ").trim();
                        throw new Exception("no address received. Server said: " + (t.length() > 120 ? t.substring(0, 120) : t));
                    }
                    Thread.sleep(200);
                }
            }
            if (running && found) {
                VenomLinkClient.address = null;
                VenomLinkClient.tunnelStatus = "Tunnel closed (free Pinggy tunnels last about 1 hour). Open the world again for a new address.";
            }
        } catch (Exception e) {
            if (running) {
                String m = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " " + e.getMessage());
                VenomLinkClient.tunnelStatus = "Tunnel failed while " + step + ": " + m;
                System.out.println("[VenomLink] " + VenomLinkClient.tunnelStatus);
                VenomLinkClient.address = null;
            }
        }
    }
}
