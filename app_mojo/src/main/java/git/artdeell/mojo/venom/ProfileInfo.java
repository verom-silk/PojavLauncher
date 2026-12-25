package git.artdeell.mojo.venom;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Works out the Minecraft version and mod loader from an installed version id. */
public final class ProfileInfo {
    public final String mc;      // may be null if unknown
    public final String loader;  // fabric, quilt, forge, neoforge or null for vanilla

    private ProfileInfo(String mc, String loader) { this.mc = mc; this.loader = loader; }

    public static ProfileInfo parse(String id) {
        if (id == null) return new ProfileInfo(null, null);
        Matcher m = Pattern.compile("^(fabric|quilt)-loader-[\\d.]+(?:-beta\\.\\d+)?-(.+)$").matcher(id);
        if (m.find()) return new ProfileInfo(m.group(2), m.group(1));
        m = Pattern.compile("neoforge-(\\d+)\\.(\\d+)").matcher(id);
        if (m.find()) {
            String minor = m.group(2);
            return new ProfileInfo("1." + m.group(1) + ("0".equals(minor) ? "" : "." + minor), "neoforge");
        }
        String low = id.toLowerCase();
        Matcher v = Pattern.compile("(\\d+\\.\\d+(?:\\.\\d+)?)").matcher(id);
        String mc = v.find() ? v.group(1) : null;
        if (low.contains("forge")) return new ProfileInfo(mc, "forge");
        if (mc != null && id.equals(mc)) return new ProfileInfo(mc, null);
        return new ProfileInfo(mc, null);
    }

    public String label() {
        return (mc == null ? "Latest" : "Minecraft " + mc) + "  -  " + (loader == null ? "Vanilla" : Character.toUpperCase(loader.charAt(0)) + loader.substring(1));
    }
}
