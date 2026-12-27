package venomlink;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Minimal TCP tunnel client for the open "bore" protocol (null-delimited JSON frames on port 7835).
 * Gives the hosted world a public host:port without any native library or port forwarding.
 * Written from the public protocol description; no third-party code is included.
 */
public final class BoreTunnel {
    public static final String SERVER = "bore.pub";
    private static final int CONTROL_PORT = 7835;
    private static volatile Socket control;
    private static volatile boolean running;

    private BoreTunnel() { }

    public static synchronized void start(int localPort) {
        stop();
        running = true;
        VenomLinkClient.tunnelStatus = "Connecting to " + SERVER + "...";
        VenomLinkClient.address = null;
        Thread t = new Thread(() -> run(localPort), "venom-link-tunnel");
        t.setDaemon(true);
        t.start();
    }

    public static synchronized void stop() {
        running = false;
        Socket s = control;
        control = null;
        if (s != null) try { s.close(); } catch (IOException ignored) { }
    }


    private static volatile java.net.InetAddress cachedIp;

    /** Resolves the server with the phone's DNS first; if that fails, asks a public DNS-over-HTTPS service by IP. */
    private static java.net.InetAddress serverIp() throws IOException {
        if (cachedIp != null) return cachedIp;
        cachedIp = resolve(SERVER);
        return cachedIp;
    }

    static java.net.InetAddress resolve(String host) throws IOException {
        try {
            return java.net.InetAddress.getByName(host);
        } catch (java.net.UnknownHostException first) {
            String[] urls = {"https://1.1.1.1/dns-query?name=" + host + "&type=A", "https://8.8.8.8/resolve?name=" + host + "&type=A"};
            for (String u : urls) {
                try {
                    java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
                    h.setConnectTimeout(5000);
                    h.setReadTimeout(5000);
                    h.setRequestProperty("Accept", "application/dns-json");
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    try (InputStream in = h.getInputStream()) {
                        byte[] buf = new byte[2048];
                        int n;
                        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                    }
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"data\"\\s*:\\s*\"(\\d+\\.\\d+\\.\\d+\\.\\d+)\"").matcher(b.toString("UTF-8"));
                    if (m.find()) return java.net.InetAddress.getByName(m.group(1));
                } catch (Exception ignored) { }
            }
            throw first;
        }
    }

    private static String step = "starting";

    private static void run(int localPort) {
        try (Socket c = new Socket()) {
            step = "connecting to " + SERVER + ":" + CONTROL_PORT;
            c.connect(new InetSocketAddress(serverIp(), CONTROL_PORT), 8000);
            c.setTcpNoDelay(true);
            control = c;
            OutputStream out = c.getOutputStream();
            InputStream in = c.getInputStream();
            step = "asking for a public port";
            send(out, "{\"Hello\":0}");
            c.setSoTimeout(8000);
            String hello = readFrame(in);
            if (hello.contains("Challenge")) throw new IOException("the tunnel server needs a password");
            if (hello.contains("Error")) throw new IOException(hello);
            int port = Integer.parseInt(hello.replaceAll("[^0-9]", ""));
            VenomLinkClient.address = SERVER + ":" + port;
            VenomLinkClient.tunnelStatus = "Tunnel ready.";
            c.setSoTimeout(0);
            while (running) {
                String f = readFrame(in);
                int i = f.indexOf("\"Connection\"");
                if (i >= 0) {
                    String[] parts = f.split("\"");
                    String id = parts.length >= 4 ? parts[3] : null;
                    if (id != null) accept(id, localPort);
                } else if (f.contains("Error")) {
                    throw new IOException(f);
                }
            }
        } catch (Exception e) {
            if (running) {
                String m = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " " + e.getMessage());
                VenomLinkClient.tunnelStatus = "Tunnel failed while " + step + ": " + m;
                System.out.println("[VenomLink] " + VenomLinkClient.tunnelStatus);
                VenomLinkClient.address = null;
            }
        } finally {
            control = null;
        }
    }

    private static void accept(String id, int localPort) {
        Thread t = new Thread(() -> {
            try {
                Socket remote = new Socket();
                remote.connect(new InetSocketAddress(serverIp(), CONTROL_PORT), 8000);
                remote.setTcpNoDelay(true);
                send(remote.getOutputStream(), "{\"Accept\":\"" + id + "\"}");
                Socket local = new Socket("127.0.0.1", localPort);
                local.setTcpNoDelay(true);
                pump(remote, local);
                pump(local, remote);
            } catch (Exception ignored) { }
        }, "venom-link-proxy");
        t.setDaemon(true);
        t.start();
    }

    private static void pump(Socket from, Socket to) {
        Thread t = new Thread(() -> {
            byte[] buf = new byte[16384];
            try {
                InputStream in = from.getInputStream();
                OutputStream out = to.getOutputStream();
                int n;
                while ((n = in.read(buf)) >= 0) { out.write(buf, 0, n); out.flush(); }
            } catch (IOException ignored) {
            } finally {
                try { from.close(); } catch (IOException ignored) { }
                try { to.close(); } catch (IOException ignored) { }
            }
        }, "venom-link-pump");
        t.setDaemon(true);
        t.start();
    }

    private static void send(OutputStream out, String json) throws IOException {
        out.write(json.getBytes(StandardCharsets.UTF_8));
        out.write(0);
        out.flush();
    }

    private static String readFrame(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) >= 0) {
            if (c == 0) return b.toString(StandardCharsets.UTF_8);
            if (b.size() > 4096) throw new IOException("bad reply");
            b.write(c);
        }
        throw new EOFException("tunnel server closed the connection");
    }
}
