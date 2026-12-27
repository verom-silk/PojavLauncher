package venomlink;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.HttpUtil;

public class LinkScreen extends Screen {
    private final Screen parent;
    private EditBox addressBox;
    private String status = "";

    public LinkScreen(Screen parent) {
        super(Component.literal("Venom Link"));
        this.parent = parent;
    }

    private boolean inWorld() { return minecraft != null && minecraft.getSingleplayerServer() != null; }

    @Override
    protected void init() {
        int w = 220, x = width / 2 - w / 2, y = height / 2 - 70;
        if (inWorld()) {
            addRenderableWidget(Button.builder(Component.literal("Open world to friends (cracked allowed)"), b -> host())
                    .bounds(x, y, w, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Copy address"), b -> {
                if (VenomLinkClient.address != null) {
                    minecraft.keyboardHandler.setClipboard(VenomLinkClient.address);
                    status = "Copied " + VenomLinkClient.address;
                } else status = VenomLinkClient.tunnelStatus.isEmpty() ? "Open the world to friends first." : VenomLinkClient.tunnelStatus;
            }).bounds(x, y + 26, w, 20).build());
        } else {
            addressBox = new EditBox(font, x, y + 14, w, 20, Component.literal("Address"));
            addressBox.setMaxLength(200);
            addressBox.setHint(Component.literal("friend address, e.g. abc.a.pinggy.link:12345"));
            addRenderableWidget(addressBox);
            addRenderableWidget(Button.builder(Component.literal("Join"), b -> join())
                    .bounds(x, y + 40, w, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
                .bounds(x, y + 100, w, 20).build());
    }

    private void host() {
        IntegratedServer s = minecraft.getSingleplayerServer();
        if (s == null) { status = "Open a singleplayer world first."; return; }
        if (s.isPublished()) { status = "Already open to friends."; return; }
        s.setUsesAuthentication(false);
        int port = HttpUtil.getAvailablePort();
        boolean ok = s.publishServer(s.getDefaultGameType(), false, port);
        if (ok) {
            // Make sure publishing did not switch Mojang login checks back on, otherwise cracked friends get "Invalid session".
            s.setUsesAuthentication(false);
            PinggyTunnel.start(port);
            status = "Open! Making a public address... Cracked friends: " + (s.usesAuthentication() ? "BLOCKED (login check is on)" : "allowed");
        } else status = "Could not open the world.";
    }

    private void join() {
        String text = addressBox == null ? "" : addressBox.getValue().trim();
        if (text.isEmpty()) { status = "Paste your friend's address first."; return; }
        ServerData data = new ServerData("Venom Link", text, ServerData.Type.OTHER);
        ConnectScreen.startConnecting(new TitleScreen(), minecraft, ServerAddress.parseString(text), data, false, null);
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "Venom Link", width / 2, height / 2 - 95, 0xFFC4B5FD);
        String addr = VenomLinkClient.address;
        if (inWorld() && addr != null) g.drawCenteredString(font, "Address: " + addr, width / 2, height / 2 - 18, 0xFF86EFAC);
        String st = inWorld() && !VenomLinkClient.tunnelStatus.isEmpty() && addr == null ? VenomLinkClient.tunnelStatus : status;
        if (!st.isEmpty()) {
            int y = height / 2 + 70;
            for (net.minecraft.util.FormattedCharSequence line : font.split(Component.literal(st), width - 40)) {
                g.drawCenteredString(font, line, width / 2, y, 0xFFFFFFFF);
                y += 10;
            }
        }
    }
}
