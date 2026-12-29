package venomlink;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** A simple paged list in Venom's style: invisible buttons give the clicks, the look is drawn here. */
public abstract class PagedScreen extends Screen {
    public static final class Row {
        public final String title, sub; public final Runnable action;
        public Row(String title, String sub, Runnable action) { this.title = title; this.sub = sub; this.action = action; }
    }

    private static final int PER_PAGE = 6;
    protected final Screen parent;
    private int page = 0;
    private final List<Button> rowButtons = new ArrayList<>();
    private List<Row> rows = new ArrayList<>();
    protected String message = "";

    protected PagedScreen(String title, Screen parent) {
        super(Component.literal(title));
        this.parent = parent;
    }

    protected abstract List<Row> rows();

    protected void refreshRows() {
        rows = rows();
        int max = Math.max(0, (rows.size() - 1) / PER_PAGE);
        if (page > max) page = max;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        if (rows.isEmpty()) rows = rows();
        rowButtons.clear();
        int w = 260, x = width / 2 - w / 2, y = 44;
        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < rows.size(); i++) {
            final Row r = rows.get(start + i);
            Button b = Button.builder(Component.literal(r.title), bt -> { if (r.action != null) r.action.run(); })
                    .bounds(x, y + i * 28, w, 24).build();
            b.setAlpha(0f);
            b.active = r.action != null;
            addRenderableWidget(b);
            rowButtons.add(b);
        }
        int by = height - 30;
        addRenderableWidget(Button.builder(Component.literal("< Prev"), b -> { if (page > 0) { page--; rebuildWidgets(); } })
                .bounds(width / 2 - 130, by, 60, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.setScreen(parent))
                .bounds(width / 2 - 30, by, 60, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next >"), b -> {
            if ((page + 1) * PER_PAGE < rows.size()) { page++; rebuildWidgets(); }
        }).bounds(width / 2 + 70, by, 60, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF0A0414, 0xFF2A1055);
        VenomTitleScreen.disc(g, width / 2, height / 2, 130, 0x7C3AED, 8);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, Component.literal(title.getString()).withStyle(ChatFormatting.BOLD), width / 2, 14, 0xFFC4B5FD);
        g.drawCenteredString(font, (rows.size() == 0 ? "Nothing here yet" : rows.size() + " total  |  page " + (page + 1) + " of " + Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE)), width / 2, 28, 0xFF9CA3AF);
        for (int i = 0; i < rowButtons.size(); i++) {
            Button b = rowButtons.get(i);
            Row r = rows.get(page * PER_PAGE + i);
            boolean hot = b.isHoveredOrFocused() && r.action != null;
            int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
            VenomTitleScreen.pill(g, x, y, w, h, hot ? 0xFFA78BFA : 0xFF5B3BB0);
            VenomTitleScreen.pill(g, x + 1, y + 1, w - 2, h - 2, hot ? 0xFF2D1B5E : 0xFF160C34);
            g.drawString(font, r.title, x + 8, y + 3, 0xFFFFFFFF);
            if (r.sub != null) g.drawString(font, r.sub, x + 8, y + 13, 0xFF9CA3AF);
        }
        if (!message.isEmpty()) g.drawCenteredString(font, message, width / 2, height - 44, 0xFF86EFAC);
    }
}
