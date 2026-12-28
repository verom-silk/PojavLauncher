package git.artdeell.mojo.venom;

import static git.artdeell.mojo.game.platform.Platform.PLATFORM;

import git.artdeell.mojo.CallbackBridge;

/**
 * Runs a command script from a control button by typing into Minecraft chat.
 * One command per line. "delay:500" waits 500 ms. Lines starting with / open chat with a slash.
 */
public final class CommandRunner {
    private static volatile boolean sRunning;

    private CommandRunner() { }

    /** The platform layer takes Android key codes (not GLFW ones). Holds the key for a moment, like a finger would; an instant press and release can be missed by the game. */
    private static void tap(int key) throws InterruptedException {
        PLATFORM.sendKeyEvent(key, true, CallbackBridge.getCurrentMods());
        Thread.sleep(90);
        PLATFORM.sendKeyEvent(key, false, CallbackBridge.getCurrentMods());
    }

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
                    // T opens chat if it is closed and does nothing if chat is already open;
                    // the whole line (with its leading slash) is then typed as text.
                    tap(android.view.KeyEvent.KEYCODE_T);
                    Thread.sleep(400);
                    PLATFORM.sendBulkUnicodeEvent(line, 0);
                    Thread.sleep(200);
                    tap(android.view.KeyEvent.KEYCODE_ENTER);
                    Thread.sleep(200);
                }
            } catch (Exception ignored) {
            } finally {
                sRunning = false;
            }
        }, "venom-command").start();
    }
}
