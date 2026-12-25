package git.artdeell.mojo.servers;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Minecraft Server List Ping: player count, version and latency. */
public class ServerPing {
    public static class Result {
        public int online, max, pingMs;
        public String version = "", motd = "", favicon = "", error = "";
    }

    private static void writeVarInt(DataOutputStream out, int v) throws Exception {
        while ((v & ~0x7F) != 0) { out.writeByte((v & 0x7F) | 0x80); v >>>= 7; }
        out.writeByte(v);
    }

    private static int readVarInt(DataInputStream in) throws Exception {
        int n = 0, shift = 0, b;
        do {
            b = in.readUnsignedByte();
            n |= (b & 0x7F) << shift;
            shift += 7;
            if (shift > 35) throw new Exception("VarInt too big");
        } while ((b & 0x80) != 0);
        return n;
    }

    public static String[] split(String ip) {
        String host = ip, port = "25565";
        int i = ip.lastIndexOf(':');
        if (i > 0 && ip.indexOf(':') == i) { host = ip.substring(0, i); port = ip.substring(i + 1); }
        return new String[]{host, port};
    }

    /** Minecraft SRV lookup (_minecraft._tcp) through DNS-over-HTTPS. Returns {host, port} or null. */
    private static String[] srv(String host) {
        try {
            if (host.matches("[0-9.]+") || host.contains(":")) return null;
            java.net.URL u = new java.net.URL("https://cloudflare-dns.com/dns-query?type=SRV&name=_minecraft._tcp." + host);
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) u.openConnection();
            c.setRequestProperty("accept", "application/dns-json");
            c.setConnectTimeout(3000);
            c.setReadTimeout(3000);
            if (c.getResponseCode() != 200) return null;
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            try (java.io.InputStream in = c.getInputStream()) {
                byte[] b = new byte[2048];
                int n;
                while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            }
            org.json.JSONArray ans = new JSONObject(bo.toString("UTF-8")).optJSONArray("Answer");
            if (ans == null) return null;
            for (int i = 0; i < ans.length(); i++) {
                JSONObject a = ans.getJSONObject(i);
                if (a.optInt("type") != 33) continue;
                String[] p = a.getString("data").trim().split("\\s+");
                if (p.length >= 4) return new String[]{p[3].replaceAll("\\.$", ""), p[2]};
            }
        } catch (Exception ignored) { }
        return null;
    }

    private static Result fail(String why) {
        Result r = new Result();
        r.error = why;
        return r;
    }

    
    public static Result ping(String ip) {
        String[] hp = split(ip);
        try (Socket s = new Socket()) {
            int port = Integer.parseInt(hp[1]);
            String connectHost = hp[0];
            int connectPort = port;
            if (ip.indexOf(':') < 0) {
                String[] sr = srv(hp[0]);
                if (sr != null) { connectHost = sr[0]; connectPort = Integer.parseInt(sr[1]); }
            }
            s.connect(new InetSocketAddress(connectHost, connectPort), 5000);
            s.setSoTimeout(6000);
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            DataInputStream in = new DataInputStream(s.getInputStream());

            ByteArrayOutputStream hb = new ByteArrayOutputStream();
            DataOutputStream h = new DataOutputStream(hb);
            writeVarInt(h, 0);
            writeVarInt(h, 765);
            byte[] hostBytes = hp[0].getBytes("UTF-8");
            writeVarInt(h, hostBytes.length);
            h.write(hostBytes);
            h.writeShort(port);
            writeVarInt(h, 1);
            writeVarInt(out, hb.size());
            out.write(hb.toByteArray());
            writeVarInt(out, 1);
            out.writeByte(0);
            out.flush();

            long t0 = System.currentTimeMillis();
            readVarInt(in);
            readVarInt(in);
            int len = readVarInt(in);
            byte[] data = new byte[len];
            in.readFully(data);
            Result r = new Result();
            r.pingMs = (int) (System.currentTimeMillis() - t0);
            JSONObject o = new JSONObject(new String(data, "UTF-8"));
            JSONObject p = o.optJSONObject("players");
            if (p != null) { r.online = p.optInt("online"); r.max = p.optInt("max"); }
            JSONObject v = o.optJSONObject("version");
            if (v != null) r.version = v.optString("name");
            r.favicon = o.optString("favicon", "");
            Object d = o.opt("description");
            if (d instanceof JSONObject) r.motd = ((JSONObject) d).optString("text");
            else if (d != null) r.motd = d.toString();
            r.motd = r.motd.replaceAll("§.", "").replace('\n', ' ').trim();
            return r;
        } catch (java.net.UnknownHostException e) {
            return fail("address not found");
        } catch (java.net.SocketTimeoutException e) {
            return fail("timed out");
        } catch (java.net.ConnectException e) {
            return fail("connection refused");
        } catch (java.io.EOFException e) {
            return fail("server closed the ping");
        } catch (Exception e) {
            return fail(String.valueOf(e.getClass().getSimpleName()));
        }
    }
}
