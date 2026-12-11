package com.vlad.myvisualizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Ватермарка не в стиле Minecraft: стеклянная плашка со скруглением, свечением,
 * логотипом из меню и своим шрифтом для FPS (всё - картинки, не шрифт игры).
 * Рисуется по центру сверху, в мелких единицах для плавных углов.
 */
public final class Watermark {
    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("myvisualizer", "textures/gui/logo.png");
    private static final Identifier DIGITS = Identifier.fromNamespaceAndPath("myvisualizer", "textures/gui/digits.png");
    private static final Identifier FPS = Identifier.fromNamespaceAndPath("myvisualizer", "textures/gui/fpslabel.png");

    private Watermark() {}

    public static void render(GuiGraphics g, Minecraft mc) {
        if (!Settings.showWatermark) return;
        float k = Settings.hudAlpha / 100f;
        int rgb = Settings.themeRgb();
        String ds = String.valueOf(Math.max(0, mc.getFps()));
        boolean showFps = Settings.showFps;

        final int pad = 22, logoW = 320, logoH = 64, digW = 30, digH = 44, lblW = 45, lblH = 24;
        int fpsW = showFps ? ds.length() * digW + 10 + lblW : 0;
        int w = pad + logoW + (showFps ? 28 + 3 + 28 + fpsW : 0) + pad;
        int h = pad * 2 + logoH;
        int white = ((int) (255 * k) << 24) | 0xFFFFFF;

        g.pose().pushMatrix();
        final float unit = 0.2f; // размер ватермарки (1 ед. = 0.2 GUI)
        float gx = (mc.getWindow().getGuiScaledWidth() - w * unit) / 2f; // по центру сверху
        g.pose().translate(gx, 4);
        g.pose().scale(unit, unit);

        // мягкое свечение
        Gfx.rrect(g, -8, -8, w + 16, h + 16, 30, Gfx.alpha(0x14000000 | rgb, k));
        Gfx.rrect(g, -4, -4, w + 8, h + 8, 26, Gfx.alpha(0x2A000000 | rgb, k));
        // рамка и стекло
        Gfx.rrect(g, 0, 0, w, h, 22, Gfx.alpha(0xCC000000 | rgb, k));
        Gfx.rrect(g, 2, 2, w - 4, h - 4, 20, Gfx.alpha(0xD00A0405, k));
        // блик сверху
        Gfx.rrect(g, 6, 5, w - 12, 18, 9, Gfx.alpha(0x14FFFFFF, k));

        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, pad, pad, 0f, 0f, logoW, logoH, 600, 120, 600, 120, white);

        if (showFps) {
            int dx0 = pad + logoW + 28;
            g.fill(dx0, 18, dx0 + 3, h - 18, Gfx.alpha(0x66000000 | rgb, k));
            int x = dx0 + 3 + 28;
            int y = (h - digH) / 2;
            int digColor = ((int) (255 * k) << 24) | 0xF4E9EB;
            for (int i = 0; i < ds.length(); i++) {
                int d = ds.charAt(i) - '0';
                g.blit(RenderPipelines.GUI_TEXTURED, DIGITS, x, y, d * 44f, 0f, digW, digH, 44, 64, 440, 64, digColor);
                x += digW;
            }
            int lblColor = ((int) (255 * k) << 24) | rgb;
            g.blit(RenderPipelines.GUI_TEXTURED, FPS, x + 10, y + digH - lblH - 2, 0f, 0f, lblW, lblH, 120, 64, 120, 64, lblColor);
        }

        g.pose().popMatrix();
    }
}
