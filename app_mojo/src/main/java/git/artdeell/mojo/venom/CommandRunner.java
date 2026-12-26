package git.artdeell.mojo.venom;

import static git.artdeell.mojo.game.platform.Platform.PLATFORM;

import git.artdeell.mojo.CallbackBridge;
import git.artdeell.mojo.LwjglGlfwKeycode;

/**
 * Runs a command script from a control button by typing into Minecraft chat.
 * One command per line. "delay:500" waits 500 ms. Lines starting with / open chat with a slash.
 */
public final class CommandRunner {
    private static volatile boolean sRunning;

    private CommandRunner() { }

    public static void run(String script) {
        if (script == null || script.trim().isEmpty() || sRunning) return;
        final String[] lines = script.split("\\r?\\n");
        sRunning = true;
        new Thread(() -> {
            try {
                for (String raw : lines) {
                    String line = raw.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String low = line.toLowerCase();
                    if (low.startsWith("delay:") || low.startsWith("wait:")) {
                        try { Thread.sleep(Math.min(10000, Long.parseLong(line.substring(line.indexOf(':') + 1).trim()))); }
                        catch (NumberFormatException ignored) { }
                        continue;
                    }
                    String rest = line;
                    if (line.startsWith("/")) {
                        CallbackBridge.sendKeyPress(LwjglGlfwKeycode.GLFW_KEY_SLASH);
                        rest = line.substring(1);
                    } else {
                        CallbackBridge.sendKeyPress(LwjglGlfwKeycode.GLFW_KEY_T);
                    }
                    Thread.sleep(180);
                    if (!rest.isEmpty()) PLATFORM.sendBulkUnicodeEvent(rest, 0);
                    Thread.sleep(120);
                    CallbackBridge.sendKeyPress(LwjglGlfwKeycode.GLFW_KEY_ENTER);
                    Thread.sleep(200);
                }
            } catch (Exception ignored) {
            } finally {
                sRunning = false;
            }
        }, "venom-command").start();
    }
}
