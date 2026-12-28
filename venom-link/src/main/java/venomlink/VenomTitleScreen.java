package venomlink;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

import java.io.File;

/** Venom's own main menu. "Classic menu" returns to the normal one for this session. */
public class VenomTitleScreen extends Screen {
    public static volatile boolean classic = false;
    private int modCount;

    public VenomTitleScreen() {
        super(Component.literal("Venom Launcher"));
    }

    @Override
    protected void init() {
        File[] jars = FabricLoader.getInstance().getGameDir().resolve("mods").toFile().listFiles((d, n) -> n.endsWith(".jar"));
        modCount = jars == null ? 0 : jars.length;
        int w = 200, x = width / 2 - w / 2, y = height / 2 - 40, step = 24;
        addRenderableWidget(Button.builder(Component.literal("Singleplayer"), b -> minecraft.setScreen(new SelectWorldScreen(this)))
                .bounds(x, y, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Multiplayer"), b -> minecraft.setScreen(new JoinMultiplayerScreen(this)))
                .bounds(x, y + step, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Venom Link (play with friends)"), b -> minecraft.setScreen(new LinkScreen(this)))
                .bounds(x, y + step * 2, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Options"), b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)))
                .bounds(x, y + step * 3, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Quit"), b -> minecraft.stop())
                .bounds(x + 102, y + step * 3, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Classic menu"), b -> {
            classic = true;
            minecraft.setScreen(new TitleScreen());
        }).bounds(width - 86, height - 26, 80, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF0D0618, 0xFF2A1055);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, Component.literal("VENOM").withStyle(ChatFormatting.BOLD), width / 2, height / 2 - 100, 0xFFA78BFA);
        g.drawCenteredString(font, Component.literal("L A U N C H E R").withStyle(ChatFormatting.BOLD), width / 2, height / 2 - 86, 0xFFFFFFFF);
        g.drawCenteredString(font, "Minecraft 1.21.11", width / 2, height / 2 - 68, 0xFF9CA3AF);
        g.drawString(font, modCount + " mods in this profile", 6, height - 14, 0xFF9CA3AF);
    }
}
