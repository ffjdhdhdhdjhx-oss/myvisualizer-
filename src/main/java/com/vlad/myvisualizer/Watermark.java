package com.vlad.myvisualizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Watermark {
    private Watermark() {}

    public static void render(GuiGraphics g, Minecraft mc) {
        var font = mc.font;
        String title = "my visualizer";
        String sub = "premium edition";
        int fps = mc.getFps();
        String info = fps + " FPS";

        int w = Math.max(font.width(title), Math.max(font.width(sub), font.width(info))) + 16;
        int x = 6, y = 6, h = 38;

        g.fill(x, y, x + w, y + h, 0xCC120B22);          // фон
        g.fill(x, y, x + 2, y + h, 0xFF8B5CF6);          // фиолетовая полоска
        g.fill(x, y, x + w, y + 1, 0x558B5CF6);          // верхняя линия
        g.fill(x, y + h - 1, x + w, y + h, 0x558B5CF6);  // нижняя линия
        g.drawString(font, title, x + 8, y + 5, 0xFFE9DDFF, true);
        g.drawString(font, sub, x + 8, y + 16, 0xFF9B7BE0, false);
        g.drawString(font, info, x + 8, y + 27, 0xFFB9A3F5, false);
    }
}
