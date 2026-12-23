package net.kdt.pojavlaunch.venom;

import net.kdt.pojavlaunch.Tools;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads latestlog.txt after the game exits and turns the most likely cause into a plain-language hint. */
public final class CrashAnalyzer {
    private CrashAnalyzer() {}

    private static String readTail(File f) {
        try (RandomAccessFile raf = new RandomAccessFile(f, "r")) {
            long len = raf.length();
            int n = (int) Math.min(len, 3L * 1024 * 1024);
            byte[] b = new byte[n];
            raf.seek(len - n);
            raf.readFully(b);
            return new String(b, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private static String find(String log, String regex) {
        Matcher m = Pattern.compile(regex).matcher(log);
        return m.find() ? (m.groupCount() > 0 ? m.group(1) : m.group()) : null;
    }

    /** @return a short explanation (never null) of why the game most likely closed. */
    public static String analyze() {
        String log = readTail(new File(Tools.DIR_GAME_HOME, "latestlog.txt"));
        if (log == null || log.isEmpty()) return "Crash ka reason nahi mila (latestlog.txt khaali ya missing hai).";

        String missing = find(log, "Mod '([^']+)' \\([^)]*\\) [^\\n]*requires[^\\n]*which is missing");
        String missingLine = find(log, "(?m)^\\s*- Mod '[^\\n]*which is missing[^\\n]*");
        if (missingLine != null) {
            return "Ek mod ko doosre mod (library) ki zarurat hai jo install nahi hai.\n" + missingLine.trim()
                    + "\n\nFix: wo missing mod/library bhi install karo, ya is mod ko mods folder se hata do.";
        }
        if (log.contains("Some of your mods are incompatible")) {
            String details = find(log, "(?s)More details:\\s*\\n((?:\\s*- [^\\n]*\\n?){1,4})");
            return "Mods aapas mein ya is Minecraft version ke saath match nahi kar rahe.\n"
                    + (details != null ? details.trim() + "\n" : "")
                    + "\nFix: mods folder se naye/extra mods hata ke dekho, ya sahi version ke mods lagao.";
        }
        if (log.contains("Failed to load required shader programs") || log.contains("GLSL") && log.contains("is not supported")
                || log.contains("Couldn't compile") && log.contains("shader")) {
            return "Graphics (shader) load nahi hue. Is phone ka renderer is Minecraft version ko poora support nahi karta.\n"
                    + "\nFix: Settings mein renderer badlo (LTW, phir Zink), ya thoda purana Minecraft version chalao.";
        }
        if (log.contains("OutOfMemoryError") || log.contains("Java heap space")) {
            return "Game ko RAM kam pad gayi.\n\nFix: Settings mein 'Allocated RAM' badhao (ya mods/render distance kam karo).";
        }
        if (log.contains("UnsupportedClassVersionError") || log.contains("Can't find any compatible Java Runtime")
                || log.contains("NoClassDefFoundError: sun/security")) {
            return "Galat Java version se game chal raha hai.\n\nFix: profile mein Java runtime 'Auto' rakho (Minecraft 1.20.5+ ko Java 21 chahiye).";
        }
        if (log.contains("Mixin apply") || log.contains("MixinApplyError") || log.contains("InvalidInjectionException")
                || log.contains("MixinTransformerError")) {
            String mod = find(log, "from mod ([A-Za-z0-9_\\-]+)");
            return "Ek mod game ke code se takra gaya (Mixin error)" + (mod != null ? ": " + mod : "") + ".\n"
                    + "\nFix: haal hi mein jo mod lagaya use hata do, ya uska sahi version lagao.";
        }
        if (log.contains("UnsatisfiedLinkError")) {
            String lib = find(log, "UnsatisfiedLinkError:[^\\n]*?(lib[A-Za-z0-9_.\\-]+\\.so)");
            return "Ek native library load nahi hui" + (lib != null ? " (" + lib + ")" : "") + ".\n"
                    + "\nFix: renderer/mod badal ke dekho. Agar narrator (flite) ka error hai to wo bekaar hai, ignore karo.";
        }
        if (log.contains("Could not find or load main class") || log.contains("ClassNotFoundException")) {
            return "Game ki koi file kharab ya missing hai.\n\nFix: Versions mein ye version dobara download karo.";
        }
        String desc = find(log, "(?m)^Description: ([^\\n]+)");
        String cause = null;
        Matcher m = Pattern.compile("(?m)^Caused by: ([^\\n]{1,200})").matcher(log);
        while (m.find()) cause = m.group(1);
        if (cause == null) cause = find(log, "(?m)^(?:Exception in thread[^\\n]*|java\\.lang\\.[A-Za-z]*(?:Error|Exception)[^\\n]*)");
        if (desc != null || cause != null) {
            return "Game crash hua.\n" + (desc != null ? "Description: " + desc + "\n" : "")
                    + (cause != null ? "Reason: " + cause.trim() + "\n" : "")
                    + "\nYe log 'Share logs' se bhejo, main dekh lunga.";
        }
        return "Crash ka exact reason log mein nahi mila.\n\nPehle mods hata ke vanilla chalao, aur 'Share logs' se log bhejo.";
    }
}
