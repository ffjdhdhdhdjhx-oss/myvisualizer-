package com.vlad.myvisualizer;

import net.minecraft.client.gui.GuiGraphics;

/** Мелкие помощники для рисования сглаженных фигур. */
final class Gfx {
    private Gfx() {}

    static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            double d = i < r ? r - i - 0.5 : (i >= h - r ? i - (h - r) + 0.5 : 0);
            int inset = d > 0 ? (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d))) : 0;
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
        }
    }

    static int alpha(int argb, float k) {
        int a = (int) (((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, k)));
        return (a << 24) | (argb & 0xFFFFFF);
    }
}
