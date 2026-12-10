package com.vlad.myvisualizer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class MyVisualizerClient implements ClientModInitializer {
    private static boolean rshiftWasDown = false;

    @Override
    public void onInitializeClient() {
        Settings.load();

        // HUD: watermark + активный визуал
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.fromNamespaceAndPath("myvisualizer", "hud"),
                (graphics, tickCounter) -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.options.hideGui) return;
                    Esp.render(graphics, mc, tickCounter);
                    VisualRenderer.render(graphics, mc);
                    Watermark.render(graphics, mc);
                });

        // Right Shift открывает меню
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Fullbright.tick(mc);
            if (mc.getWindow() == null) return;
            boolean down = GLFW.glfwGetKey(mc.getWindow().handle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (down && !rshiftWasDown && mc.screen == null && mc.level != null) {
                mc.setScreen(new VisualizerScreen());
            }
            rshiftWasDown = down;
        });
    }
}
