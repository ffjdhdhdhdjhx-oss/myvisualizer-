package com.vlad.myvisualizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Watermark {
    private Watermark() {}

    public static void render(GuiGraphics g, Minecraft mc) {
        if (!Settings.showWatermark) return;
        var font = mc.font;
        String title = "my visualizer";
        String sub = "premium edition";
        String info = mc.getFps() + " FPS";
        boolean fps = Settings.showFps;

        int w = Math.max(font.width(title), Math.max(font.width(sub), fps ? font.width(info) : 0)) + 16;
        int x = 6, y = 6, h = fps ? 38 : 27;
        int theme = 0xFF000000 | Settings.themeRgb();
        int soft = (0x55 << 24) | Settings.themeRgb();

        g.fill(x, y, x + w, y + h, 0xD00A0405);          // фон
        g.fill(x, y, x + 2, y + h, theme);               // цветная полоска
        g.fill(x, y, x + w, y + 1, soft);                // верхняя линия
        g.fill(x, y + h - 1, x + w, y + h, soft);        // нижняя линия
        g.drawString(font, title, x + 8, y + 5, 0xFFF5E8EA, true);
        g.drawString(font, sub, x + 8, y + 16, theme, false);
        if (fps) g.drawString(font, info, x + 8, y + 27, 0xFFC9A9AD, false);
    }
}
