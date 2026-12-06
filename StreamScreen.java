package de.streamstudio;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Menue (K): live gehen oder Video aufnehmen, in Twitch-Farben. */
public class StreamScreen extends Screen {
    private static final int PURPLE = 0xFF9146FF, PURPLE_L = 0xFFA970FF;
    private static final int PURPLE_D = 0xFF772CE8, PURPLE_DL = 0xFF8F4FF0;
    private static final int RED = 0xFFE91916, RED_L = 0xFFFF3B38;
    private static final int GREY = 0xFF464649, GREY_L = 0xFF5A5A5E;
    private static final int PANEL = 0xFF18181B;
    private static final int W = 240, H = 165;

    public StreamScreen() {
        super(Component.literal("STREAM STUDIO"));
    }

    @Override
    protected void init() {
        StreamClient.connect();
    }

    @Override
    public void tick() {
        if (!StreamClient.connected) StreamClient.connect();
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private int px() { return (width - W) / 2; }
    private int py() { return (height - H) / 2; }

    // Button-Rechtecke: {x, y, w, h}
    private int[] liveBtn() { return new int[]{px() + 20, py() + 55, 200, 24}; }
    private int[] recBtn() { return new int[]{px() + 20, py() + 85, 200, 24}; }
    private int[] closeBtn() { return new int[]{px() + 20, py() + 120, 200, 20}; }

    private static boolean hit(int[] r, double mx, double my) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private void button(GuiGraphics g, int[] r, String label, int c, int ch, boolean enabled, int mx, int my) {
        boolean hov = enabled && hit(r, mx, my);
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], !enabled ? 0xFF3A3A3D : (hov ? ch : c));
        g.drawString(font, label, r[0] + (r[2] - font.width(label)) / 2, r[1] + (r[3] - 8) / 2,
            enabled ? 0xFFFFFFFF : 0xFF8B8B90);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.fillGradient(0, 0, width, height, 0xB00E0E10, 0xD01A0F2E);
        int x = px(), y = py();
        g.fill(x, y, x + W, y + H, PANEL);
        g.fill(x, y, x + W, y + 3, PURPLE);

        String title = "S T R E A M   S T U D I O";
        g.drawString(font, title, (width - font.width(title)) / 2, y + 14, PURPLE);

        String state;
        int stateColor;
        if (!StreamClient.connected) {
            state = "Not connected - start the Stream Studio app";
            stateColor = 0xFFFF6B6B;
        } else if (StreamClient.live || StreamClient.recording) {
            state = (StreamClient.live ? "● LIVE  " : "") + (StreamClient.recording ? "● REC" : "");
            stateColor = 0xFFFFFFFF;
        } else {
            state = "Ready";
            stateColor = 0xFFBF94FF;
        }
        g.drawString(font, state, (width - font.width(state)) / 2, y + 32, stateColor);

        boolean on = StreamClient.connected;
        if (StreamClient.live) button(g, liveBtn(), "■ STOP STREAM", RED, RED_L, on, mx, my);
        else button(g, liveBtn(), "● GO LIVE", PURPLE, PURPLE_L, on, mx, my);
        if (StreamClient.recording) button(g, recBtn(), "■ STOP RECORDING", RED, RED_L, on, mx, my);
        else button(g, recBtn(), "● RECORD VIDEO", PURPLE_D, PURPLE_DL, on, mx, my);
        button(g, closeBtn(), "Close", GREY, GREY_L, true, mx, my);

        String msg = StreamClient.message;
        if (msg != null && !msg.isEmpty()) {
            g.drawString(font, msg, (width - font.width(msg)) / 2, y + 148, 0xFFADADB8);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (StreamClient.connected && hit(liveBtn(), mx, my)) {
            StreamClient.send(StreamClient.live ? "stop_stream" : "start_stream");
            return true;
        }
        if (StreamClient.connected && hit(recBtn(), mx, my)) {
            StreamClient.send(StreamClient.recording ? "stop_record" : "start_record");
            return true;
        }
        if (hit(closeBtn(), mx, my)) {
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_K) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
