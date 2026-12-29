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
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Venom's own main menu. The real buttons are invisible (they only give clicks, hover and keyboard focus);
 * the glass look is drawn here. "Classic menu" returns to the normal menu for this session.
 */
public class VenomTitleScreen extends Screen {
    public static volatile boolean classic = false;
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("venomlink", "textures/gui/logo.png");

    private static final class Slot {
        Button button; String label, sub; boolean accent;
    }

    private final List<Slot> slots = new ArrayList<>();
    private int modCount;

    public VenomTitleScreen() {
        super(Component.literal("Venom Launcher"));
    }

    private void add(String label, String sub, boolean accent, int x, int y, int w, int h, Runnable action) {
        Slot s = new Slot();
        s.label = label; s.sub = sub; s.accent = accent;
        s.button = Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, h).build();
        s.button.setAlpha(0f);
        addRenderableWidget(s.button);
        slots.add(s);
    }

    @Override
    protected void init() {
        slots.clear();
        File[] jars = FabricLoader.getInstance().getGameDir().resolve("mods").toFile().listFiles((d, n) -> n.endsWith(".jar"));
        modCount = jars == null ? 0 : jars.length;
        int w = 220, x = width / 2 - w / 2, y = height / 2 - 40;
        add("Singleplayer", null, false, x, y, w, 24, () -> minecraft.setScreen(new SelectWorldScreen(this)));
        add("Multiplayer", null, false, x, y + 28, w, 24, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        add("Play with friends", "Venom Link  -  cracked friends can join", true, x, y + 56, w, 32, () -> minecraft.setScreen(new LinkScreen(this)));
        add("Mods (" + modCount + ")", null, false, x, y + 92, 108, 24, () -> minecraft.setScreen(new ModsListScreen(this)));
        add("Skins", null, false, x + 112, y + 92, 108, 24, () -> minecraft.setScreen(new SkinsListScreen(this)));
        add("Options", null, false, x, y + 120, 108, 24, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        add("Quit", null, false, x + 112, y + 120, 108, 24, () -> minecraft.stop());
        add("Classic menu", null, false, width - 84, height - 24, 78, 18, () -> {
            classic = true;
            minecraft.setScreen(new TitleScreen());
        });
    }

    /** Filled rectangle with the corners cut, so it looks rounded at pixel scale. */
    static void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    static void disc(GuiGraphics g, int cx, int cy, int r, int rgb, int alpha) {
        for (int dy = -r; dy <= r; dy += 2) {
            int hw = (int) Math.sqrt((double) r * r - (double) dy * dy);
            g.fill(cx - hw, cy + dy, cx + hw, cy + dy + 2, (alpha << 24) | rgb);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF0A0414, 0xFF2A1055);
        long t = System.currentTimeMillis();
        int cx = width / 2, cy = height / 2 - 20;
        for (int i = 0; i < 7; i++) disc(g, cx, cy, 140 - i * 18, 0x7C3AED, 9);
        disc(g, width - 60, height - 40, 70, 0x22D3EE, 10);
        for (int i = 0; i < 46; i++) {
            float sp = 0.012f + (i % 7) * 0.004f;
            float yy = height - ((t * sp + i * 97) % (height + 20));
            float xx = (i * 211 % Math.max(1, width)) + (float) Math.sin((t / 900.0) + i) * 8;
            int size = 1 + (i % 3);
            int alpha = 40 + (i * 13) % 120;
            int col = (i % 5 == 0) ? 0x22D3EE : 0xA78BFA;
            g.fill((int) xx, (int) yy, (int) xx + size, (int) yy + size, (alpha << 24) | col);
        }
        g.fillGradient(0, 0, width, 30, 0x99000000, 0x00000000);
        g.fillGradient(0, height - 30, width, height, 0x00000000, 0x99000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int logoSize = 56;
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, width / 2 - logoSize / 2, height / 2 - 114, 0f, 0f, logoSize, logoSize, 128, 128, 128, 128);
        g.drawCenteredString(font, Component.literal("VENOM LAUNCHER").withStyle(ChatFormatting.BOLD), width / 2, height / 2 - 54, 0xFFC4B5FD);
        for (Slot s : slots) {
            Button b = s.button;
            boolean hot = b.isHoveredOrFocused();
            int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
            boolean small = h < 20;
            if (s.accent) {
                pill(g, x, y, w, h, hot ? 0xFFE9D5FF : 0xFFC4B5FD);
                pill(g, x + 1, y + 1, w - 2, h - 2, hot ? 0xFF8B5CF6 : 0xFF7C3AED);
                g.fillGradient(x + 3, y + 2, x + w - 3, y + h / 2, 0x33FFFFFF, 0x00FFFFFF);
            } else {
                pill(g, x, y, w, h, hot ? 0xFFA78BFA : 0xFF5B3BB0);
                pill(g, x + 1, y + 1, w - 2, h - 2, hot ? 0xFF2D1B5E : 0xFF160C34);
                g.fillGradient(x + 3, y + 2, x + w - 3, y + h / 2, 0x14FFFFFF, 0x00FFFFFF);
            }
            Component label = Component.literal(s.label).withStyle(small ? ChatFormatting.RESET : ChatFormatting.BOLD);
            if (s.sub != null) {
                g.drawCenteredString(font, label, x + w / 2, y + 6, 0xFFFFFFFF);
                g.drawCenteredString(font, s.sub, x + w / 2, y + 18, 0xFFE9D5FF);
            } else {
                g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
            }
        }
        String user = minecraft.getUser().getName();
        int cw = font.width(user) + 34;
        pill(g, width - cw - 8, 8, cw, 22, 0xFF5B3BB0);
        pill(g, width - cw - 7, 9, cw - 2, 20, 0xFF160C34);
        disc(g, width - cw + 8, 19, 6, 0x7C3AED, 255);
        g.drawString(font, user, width - cw + 20, 15, 0xFFFFFFFF);
        g.drawString(font, modCount + " mods in this profile", 6, height - 14, 0xFF9CA3AF);
        g.drawString(font, "Minecraft 1.21.11", 6, 6, 0xFF9CA3AF);
    }
}
