package com.vlad.myvisualizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class VisualRenderer {
    private VisualRenderer() {}

    private static int alpha(int base) {
        return Math.max(0, Math.min(255, base * Settings.opacity / 100));
    }

    private static int argb(int a, int r, int gr, int b) {
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }

    /** Цвет темы с заданной прозрачностью. */
    private static int col(int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | Settings.themeRgb();
    }

    /** Светлее цвет темы (для искр/частиц). */
    private static int light(int a) {
        int rgb = Settings.themeRgb();
        int r = Math.min(255, ((rgb >> 16) & 255) + 70);
        int g = Math.min(255, ((rgb >> 8) & 255) + 70);
        int b = Math.min(255, (rgb & 255) + 70);
        return (Math.max(0, Math.min(255, a)) << 24) | (r << 16) | (g << 8) | b;
    }

    private static double sizeScale() {
        return 0.5 + 0.5 * Settings.range / 500.0;
    }

    public static void render(GuiGraphics g, Minecraft mc) {
        if (Settings.appliedVisual < 0) return;
        int w = g.guiWidth();
        int h = g.guiHeight();
        double t = (System.currentTimeMillis() % 100000L) / 1000.0;

        switch (Settings.appliedVisual) {
            case 0 -> ring(g, w / 2, h / 2, t);
            case 1 -> pulseCircles(g, w / 2, h / 2, t);
            case 2 -> bars(g, w, h, t);
        }
        if (Settings.particles) particles(g, w, h, t);
    }

    /** Кольцо вокруг центра экрана. */
    private static void ring(GuiGraphics g, int cx, int cy, double t) {
        double r = (38 + (Settings.pulse ? Math.sin(t * 3.0) * 4.0 : 0)) * sizeScale();
        int steps = 120;
        for (int i = 0; i < steps; i++) {
            double a = i * Math.PI * 2 / steps;
            int x = (int) Math.round(cx + Math.cos(a) * r);
            int y = (int) Math.round(cy + Math.sin(a) * r);
            g.fill(x - 1, y - 1, x + 1, y + 1, col(alpha(230)));
            // мягкое свечение
            if (Settings.glow) g.fill(x - 2, y - 2, x + 2, y + 2, col(alpha(40)));
        }
        if (Settings.glints) {
            double a = t * 1.6;
            int x = (int) Math.round(cx + Math.cos(a) * r);
            int y = (int) Math.round(cy + Math.sin(a) * r);
            g.fill(x - 3, y - 3, x + 3, y + 3, argb(alpha(255), 255, 255, 255));
            g.fill(x - 1, y - 6, x + 1, y + 6, light(alpha(160)));
            g.fill(x - 6, y - 1, x + 6, y + 1, light(alpha(160)));
        }
    }

    /** Расходящиеся круги. */
    private static void pulseCircles(GuiGraphics g, int cx, int cy, double t) {
        for (int k = 0; k < 3; k++) {
            double phase = (t * 0.6 + k / 3.0) % 1.0;
            double r = (10 + phase * 70) * sizeScale();
            int a = alpha((int) (200 * (1.0 - phase)));
            int steps = 90;
            for (int i = 0; i < steps; i++) {
                double ang = i * Math.PI * 2 / steps;
                int x = (int) Math.round(cx + Math.cos(ang) * r);
                int y = (int) Math.round(cy + Math.sin(ang) * r);
                g.fill(x, y, x + 2, y + 2, col(a));
            }
        }
    }

    /** Столбики внизу экрана. */
    private static void bars(GuiGraphics g, int w, int h, double t) {
        int n = 48;
        int bw = Math.max(2, w / (n * 2));
        int total = n * bw * 2;
        int x0 = (w - total) / 2;
        for (int i = 0; i < n; i++) {
            double v = 0.5 + 0.5 * Math.sin(t * 4.0 + i * 0.45) * Math.sin(t * 1.7 + i * 0.17);
            if (!Settings.pulse) v = 0.5;
            int bh = (int) ((8 + v * 40) * sizeScale());
            int x = x0 + i * bw * 2;
            g.fill(x, h - 60 - bh, x + bw, h - 60, col(alpha(220)));
        }
    }

    /** Лёгкие частицы. */
    private static void particles(GuiGraphics g, int w, int h, double t) {
        for (int i = 0; i < 24; i++) {
            double sx = (Math.sin(i * 12.9898) * 43758.5453) % 1.0;
            if (sx < 0) sx += 1.0;
            double speed = 0.04 + (i % 5) * 0.012;
            double py = 1.0 - ((t * speed + i * 0.137) % 1.0);
            int x = (int) (sx * w);
            int y = (int) (py * h);
            g.fill(x, y, x + 2, y + 2, light(alpha(150)));
        }
    }
}
