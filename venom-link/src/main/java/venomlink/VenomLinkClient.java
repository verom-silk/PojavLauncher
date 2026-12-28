package venomlink;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;


/** Venom Link: a button on the pause and title screens that opens a small host / join screen. */
public class VenomLinkClient implements ClientModInitializer {
    public static volatile String address = null;
    public static volatile String tunnelStatus = "";

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof PauseScreen || screen instanceof TitleScreen) {
                Button b = Button.builder(Component.literal("Venom Link"), btn -> client.setScreen(new LinkScreen(screen)))
                        .bounds(width - 108, 6, 102, 20).build();
                Screens.getButtons(screen).add(b);
            }
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!VenomTitleScreen.classic && client.screen != null && client.screen.getClass() == TitleScreen.class) {
                client.setScreen(new VenomTitleScreen());
            }
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PinggyTunnel.stop());
    }

    public static Minecraft mc() { return Minecraft.getInstance(); }
}
