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

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.io.File;

/** Venom's own main menu. "Classic menu" returns to the normal one for this session. */
public class VenomTitleScreen extends Screen {
    public static volatile boolean classic = false;
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("venomlink", "textures/gui/logo.png");
    private int modCount;

    public VenomTitleScreen() {
        super(Component.literal("Venom Launcher"));
    }

    @Override
    protected void init() {
        File[] jars = FabricLoader.getInstance().getGameDir().resolve("mods").toFile().listFiles((d, n) -> n.endsWith(".jar"));
        modCount = jars == null ? 0 : jars.length;
        int w = 200, x = width / 2 - w / 2, y = height / 2 - 30, step = 24;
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
        g.fillGradient(0, 0, width, height, 0xFF0A0414, 0xFF2A1055);
        long t = System.currentTimeMillis();
        // soft glow blocks behind the menu
        int cx = width / 2, cy = height / 2;
        for (int i = 8; i >= 1; i--) {
            int a = 10 + (8 - i) * 3;
            g.fill(cx - 40 - i * 14, cy - 70 - i * 10, cx + 40 + i * 14, cy + 70 + i * 10, (a << 24) | 0x7C3AED);
        }
        // drifting pixel embers
        for (int i = 0; i < 46; i++) {
            float sp = 0.012f + (i % 7) * 0.004f;
            float yy = height - ((t * sp + i * 97) % (height + 20));
            float xx = (i * 211 % Math.max(1, width)) + (float) Math.sin((t / 900.0) + i) * 8;
            int size = 1 + (i % 3);
            int alpha = 40 + (i * 13) % 120;
            int col = (i % 5 == 0) ? 0x22D3EE : 0xA78BFA;
            g.fill((int) xx, (int) yy, (int) xx + size, (int) yy + size, (alpha << 24) | col);
        }
        // vignette
        g.fillGradient(0, 0, width, 30, 0x99000000, 0x00000000);
        g.fillGradient(0, height - 30, width, height, 0x00000000, 0x99000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int logoSize = 64;
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, width / 2 - logoSize / 2, height / 2 - 118, 0f, 0f, logoSize, logoSize, 128, 128, 128, 128);
        g.drawCenteredString(font, Component.literal("VENOM LAUNCHER").withStyle(ChatFormatting.BOLD), width / 2, height / 2 - 50, 0xFFC4B5FD);
        g.drawString(font, modCount + " mods in this profile", 6, height - 14, 0xFF9CA3AF);
        g.drawString(font, "Minecraft 1.21.11", width - 6 - font.width("Minecraft 1.21.11"), 6, 0xFF9CA3AF);
    }
}
