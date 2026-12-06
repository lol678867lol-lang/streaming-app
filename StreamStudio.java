package de.streamstudio;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class StreamStudio implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("streamstudio", "main"));
        KeyMapping openGui = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.streamstudio.gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openGui.consumeClick()) {
                if (mc.screen == null && mc.player != null) mc.setScreen(new StreamScreen());
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath("streamstudio", "overlay"),
            (graphics, deltaTracker) -> hud(graphics, Minecraft.getInstance()));

        StreamClient.connect();
    }

    private static void hud(GuiGraphics g, Minecraft mc) {
        if (!StreamClient.live && !StreamClient.recording) return;
        int x = 6, y = 6;
        if (StreamClient.live) {
            g.fill(x, y, x + 50, y + 14, 0xFFE91916);
            g.drawString(mc.font, "● LIVE", x + 5, y + 3, 0xFFFFFFFF);
            x += 56;
        }
        if (StreamClient.recording) {
            g.fill(x, y, x + 46, y + 14, 0xFF772CE8);
            g.drawString(mc.font, "● REC", x + 5, y + 3, 0xFFFFFFFF);
        }
    }
}
