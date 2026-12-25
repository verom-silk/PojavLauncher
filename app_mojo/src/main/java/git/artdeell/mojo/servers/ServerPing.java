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
        public String version = "", motd = "", favicon = "";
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

    /** Blocking, 4 second timeout. Returns null if the server can't be reached. */
    public static Result ping(String ip) {
        String[] hp = split(ip);
        try (Socket s = new Socket()) {
            int port = Integer.parseInt(hp[1]);
            s.connect(new InetSocketAddress(hp[0], port), 4000);
            s.setSoTimeout(4000);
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
        } catch (Exception e) {
            return null;
        }
    }
}
