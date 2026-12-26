package venomlink;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Venom Link: a button on the pause and title screens that opens a small host / join screen. */
public class VenomLinkClient implements ClientModInitializer {
    private static final Pattern E4MC = Pattern.compile("([a-z0-9][a-z0-9.-]*\\.e4mc\\.link)");
    public static volatile String address = null;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof PauseScreen || screen instanceof TitleScreen) {
                Button b = Button.builder(Component.literal("Venom Link"), btn -> client.setScreen(new LinkScreen(screen)))
                        .bounds(width - 108, 6, 102, 20).build();
                Screens.getButtons(screen).add(b);
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Matcher m = E4MC.matcher(message.getString());
            while (m.find()) {
                String host = m.group(1);
                if (host.startsWith("broker.") || host.startsWith("www.") || host.startsWith("api.")) continue;
                address = host;
            }
        });
    }

    public static Minecraft mc() { return Minecraft.getInstance(); }
}
