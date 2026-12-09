package com.vlad.myvisualizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Меню как на скриншоте: фиолетовое окно, боковая панель, блоки
 * "Визуал", "Эффекты", "Дополнительно".
 * Клики обрабатываются через опрос GLFW прямо в render(), чтобы не зависеть
 * от сигнатур mouseClicked между версиями.
 */
public class VisualizerScreen extends Screen {
    private static final int W = 420, H = 280;

    // цвета
    private static final int BG = 0xF2140C26;
    private static final int PANEL = 0xCC1E1238;
    private static final int BORDER = 0xFF7C3AED;
    private static final int ACCENT = 0xFF7B4DF0;
    private static final int TEXT = 0xFFEDE6FF;
    private static final int MUTED = 0xFF9B8CC4;

    private static final String[] TABS = {"Главное", "Визуалы", "Настройки", "О программе"};

    private int tab = 0;
    private boolean dropdownOpen = false;
    private boolean prevDown = false;
    private boolean dragging = false;
    private int dragSlider = -1; // 0 = FOV, 1 = прозрачность
    private int wx, wy;

    public VisualizerScreen() {
        super(Component.literal("my visualizer"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Minecraft mc = Minecraft.getInstance();
        wx = (this.width - W) / 2;
        wy = (this.height - H) / 2;

        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean clicked = down && !prevDown;
        boolean released = !down && prevDown;
        prevDown = down;
        if (released) { dragging = false; dragSlider = -1; }

        g.fill(0, 0, this.width, this.height, 0x66000000); // затемнение

        // окно
        g.fill(wx - 1, wy - 1, wx + W + 1, wy + H + 1, BORDER);
        g.fill(wx, wy, wx + W, wy + H, BG);

        // шапка
        drawLogo(g, wx + 14, wy + 12);
        g.drawString(font, "my visualizer", wx + 40, wy + 12, TEXT, true);
        g.drawString(font, "premium edition", wx + 40, wy + 24, MUTED, false);

        // кнопки свернуть / закрыть
        int bx = wx + W - 54, by = wy + 10;
        boolean hMin = in(mx, my, bx, by, 18, 18);
        boolean hClose = in(mx, my, bx + 24, by, 18, 18);
        g.fill(bx, by, bx + 18, by + 18, hMin ? 0xFF3A2670 : PANEL);
        g.fill(bx + 5, by + 9, bx + 13, by + 10, TEXT);
        g.fill(bx + 24, by, bx + 42, by + 18, hClose ? 0xFF7A2B5A : PANEL);
        g.drawString(font, "x", bx + 24 + 6, by + 5, TEXT, false);
        if (clicked && (hMin || hClose)) { onClose(); return; }

        // боковая панель
        int sx = wx + 10, sy = wy + 46, sw = 120;
        g.fill(sx, sy, sx + sw, wy + H - 10, PANEL);
        for (int i = 0; i < TABS.length; i++) {
            int ty = sy + 8 + i * 30;
            boolean sel = tab == i;
            boolean hov = in(mx, my, sx + 6, ty, sw - 12, 24);
            if (sel) g.fill(sx + 6, ty, sx + sw - 6, ty + 24, ACCENT);
            else if (hov) g.fill(sx + 6, ty, sx + sw - 6, ty + 24, 0x553A2670);
            g.drawString(font, TABS[i], sx + 16, ty + 8, sel ? 0xFFFFFFFF : MUTED, false);
            if (clicked && hov) { tab = i; dropdownOpen = false; }
        }

        int cx = sx + sw + 10;          // область контента
        int cw = wx + W - 10 - cx;

        switch (tab) {
            case 0 -> mainTab(g, mx, my, clicked, down, cx, sy, cw);
            case 1 -> visualsTab(g, mx, my, clicked, cx, sy, cw);
            case 2 -> settingsTab(g, cx, sy, cw);
            default -> aboutTab(g, cx, sy, cw);
        }
    }

    // ----- вкладки -----

    private void mainTab(GuiGraphics g, int mx, int my, boolean clicked, boolean down, int cx, int cy, int cw) {
        // блок "Визуал"
        int bh = 104;
        g.fill(cx, cy, cx + cw, cy + bh, PANEL);
        g.drawString(font, "Визуал", cx + 10, cy + 8, TEXT, false);

        // превью
        int px = cx + 10, py = cy + 24, ps = 62;
        g.fill(px, py, px + ps, py + ps, 0xFF0B0716);
        int pcx = px + ps / 2, pcy = py + ps / 2;
        double t = (System.currentTimeMillis() % 100000L) / 1000.0;
        double r = 16 + (Settings.pulse ? Math.sin(t * 3) * 2 : 0);
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI * 2 / 60;
            int x = (int) Math.round(pcx + Math.cos(a) * r);
            int y = (int) Math.round(pcy + Math.sin(a) * r);
            g.fill(x, y, x + 1, y + 1, 0xFFB794FF);
        }

        // выпадающий список
        int dx = px + ps + 10, dy = py, dw = cx + cw - 10 - dx, dh = 20;
        boolean hDrop = in(mx, my, dx, dy, dw, dh);
        g.fill(dx, dy, dx + dw, dy + dh, hDrop ? 0xFF2A1A52 : 0xFF22143F);
        g.drawString(font, Settings.VISUALS[Settings.selectedVisual], dx + 8, dy + 6, TEXT, false);
        g.drawString(font, dropdownOpen ? "^" : "v", dx + dw - 12, dy + 6, MUTED, false);
        if (clicked && hDrop) dropdownOpen = !dropdownOpen;

        g.drawString(font, Settings.VISUAL_DESC[Settings.selectedVisual], dx, dy + 28, MUTED, false);

        // кнопка "Применить"
        int ax = dx + dw - 90, ay = py + ps - 22, aw = 90, ah = 22;
        boolean hApply = in(mx, my, ax, ay, aw, ah);
        boolean applied = Settings.appliedVisual == Settings.selectedVisual;
        g.fill(ax, ay, ax + aw, ay + ah, hApply ? 0xFF8F66FF : ACCENT);
        g.drawString(font, applied ? "Применено" : "Применить", ax + 14, ay + 7, 0xFFFFFFFF, false);
        if (clicked && hApply && !dropdownOpen) {
            Settings.appliedVisual = applied ? -1 : Settings.selectedVisual;
        }

        // блок "Эффекты"
        int ey = cy + bh + 8, eh = H - 46 - bh - 8 - 10;
        int ew = cw / 2 - 4;
        g.fill(cx, ey, cx + ew, ey + eh, PANEL);
        g.drawString(font, "Эффекты", cx + 10, ey + 8, TEXT, false);
        Settings.glints = toggle(g, mx, my, clicked, cx + 10, ey + 28, ew - 20, "Блики", Settings.glints);
        Settings.particles = toggle(g, mx, my, clicked, cx + 10, ey + 50, ew - 20, "Частицы", Settings.particles);
        Settings.pulse = toggle(g, mx, my, clicked, cx + 10, ey + 72, ew - 20, "Пульсация", Settings.pulse);

        // блок "Дополнительно"
        int ax2 = cx + ew + 8, aw2 = cw - ew - 8;
        g.fill(ax2, ey, ax2 + aw2, ey + eh, PANEL);
        g.drawString(font, "Дополнительно", ax2 + 10, ey + 8, TEXT, false);

        int sliderX = ax2 + 10, sliderW = aw2 - 20;
        // FOV
        g.drawString(font, "FOV (обзор)", sliderX, ey + 26, MUTED, false);
        Settings.fov = slider(g, mx, clicked, down, 0, sliderX, ey + 38, sliderW, 30, 110, Settings.fov, "");
        // Прозрачность
        g.drawString(font, "Прозрачность", sliderX, ey + 54, MUTED, false);
        Settings.opacity = slider(g, mx, clicked, down, 1, sliderX, ey + 66, sliderW, 10, 100, Settings.opacity, "%");
        // FPS
        g.drawString(font, "FPS лимит", sliderX, ey + 86, MUTED, false);
        int fx = sliderX + 62, fw = sliderW - 62;
        boolean hFps = in(mx, my, fx, ey + 80, fw, 18);
        g.fill(fx, ey + 80, fx + fw, ey + 98, hFps ? 0xFF2A1A52 : 0xFF22143F);
        g.drawString(font, Settings.FPS_NAMES[Settings.fpsIndex], fx + 5, ey + 85, TEXT, false);
        if (clicked && hFps && !dropdownOpen) {
            Settings.fpsIndex = (Settings.fpsIndex + 1) % Settings.FPS_VALUES.length;
        }

        // применяем FOV и FPS к игре
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.fov().get() != Settings.fov) mc.options.fov().set(Settings.fov);
        int fpsVal = Settings.FPS_VALUES[Settings.fpsIndex];
        if (mc.options.framerateLimit().get() != fpsVal) mc.options.framerateLimit().set(fpsVal);

        // раскрытый список рисуем поверх всего
        if (dropdownOpen) {
            int ly = dy + dh + 2;
            for (int i = 0; i < Settings.VISUALS.length; i++) {
                int iy = ly + i * 20;
                boolean hov = in(mx, my, dx, iy, dw, 20);
                g.fill(dx, iy, dx + dw, iy + 20, hov ? 0xFF3A2670 : 0xFF2A1A52);
                g.drawString(font, Settings.VISUALS[i], dx + 8, iy + 6, TEXT, false);
                if (clicked && hov) { Settings.selectedVisual = i; dropdownOpen = false; }
            }
        }
    }

    private void visualsTab(GuiGraphics g, int mx, int my, boolean clicked, int cx, int cy, int cw) {
        g.fill(cx, cy, cx + cw, cy + 120, PANEL);
        g.drawString(font, "Доступные визуалы", cx + 10, cy + 8, TEXT, false);
        for (int i = 0; i < Settings.VISUALS.length; i++) {
            int iy = cy + 28 + i * 28;
            boolean sel = Settings.appliedVisual == i;
            boolean hov = in(mx, my, cx + 10, iy, cw - 20, 22);
            g.fill(cx + 10, iy, cx + cw - 10, iy + 22, sel ? ACCENT : (hov ? 0xFF2A1A52 : 0xFF22143F));
            g.drawString(font, Settings.VISUALS[i] + (sel ? "  (активен)" : ""), cx + 18, iy + 7, TEXT, false);
            if (clicked && hov) {
                Settings.selectedVisual = i;
                Settings.appliedVisual = sel ? -1 : i;
            }
        }
    }

    private void settingsTab(GuiGraphics g, int cx, int cy, int cw) {
        g.fill(cx, cy, cx + cw, cy + 80, PANEL);
        g.drawString(font, "Настройки", cx + 10, cy + 8, TEXT, false);
        g.drawString(font, "Клавиша меню: Right Shift", cx + 10, cy + 28, MUTED, false);
        g.drawString(font, "FOV, прозрачность и FPS - на вкладке «Главное».", cx + 10, cy + 42, MUTED, false);
    }

    private void aboutTab(GuiGraphics g, int cx, int cy, int cw) {
        g.fill(cx, cy, cx + cw, cy + 80, PANEL);
        g.drawString(font, "my visualizer", cx + 10, cy + 8, TEXT, false);
        g.drawString(font, "premium edition", cx + 10, cy + 22, MUTED, false);
        g.drawString(font, "by Влад Легенда", cx + 10, cy + 40, MUTED, false);
    }

    // ----- виджеты -----

    private boolean toggle(GuiGraphics g, int mx, int my, boolean clicked, int x, int y, int w, String label, boolean val) {
        g.drawString(font, label, x, y + 5, TEXT, false);
        int tx = x + w - 30, tw = 30, th = 16;
        boolean hov = in(mx, my, tx, y, tw, th);
        g.fill(tx, y, tx + tw, y + th, val ? ACCENT : 0xFF3A3050);
        int kx = val ? tx + tw - th + 2 : tx + 2;
        g.fill(kx, y + 2, kx + th - 4, y + th - 2, 0xFFFFFFFF);
        if (clicked && hov && !dropdownOpen) return !val;
        return val;
    }

    private int slider(GuiGraphics g, int mx, boolean clicked, boolean down, int id,
                       int x, int y, int w, int min, int max, int val, String suffix) {
        int trackW = w - 34;
        int sy = y;
        g.fill(x, sy + 3, x + trackW, sy + 6, 0xFF3A3050);
        int fillW = (int) ((val - min) / (double) (max - min) * trackW);
        g.fill(x, sy + 3, x + fillW, sy + 6, ACCENT);
        g.fill(x + fillW - 3, sy, x + fillW + 3, sy + 9, 0xFFB794FF);
        g.drawString(font, val + suffix, x + trackW + 6, sy, TEXT, false);

        Minecraft mc = Minecraft.getInstance();
        double my = mc.mouseHandler.ypos() / mc.getWindow().getGuiScale();
        if (clicked && in(mx, (int) my, x - 4, sy - 3, trackW + 8, 15) && !dropdownOpen) {
            dragging = true;
            dragSlider = id;
        }
        if (dragging && dragSlider == id && down) {
            double p = Math.max(0, Math.min(1, (mx - x) / (double) trackW));
            return (int) Math.round(min + p * (max - min));
        }
        return val;
    }

    private void drawLogo(GuiGraphics g, int x, int y) {
        int[] hs = {6, 12, 20, 10, 16, 8};
        for (int i = 0; i < hs.length; i++) {
            g.fill(x + i * 4, y + 10 - hs[i] / 2, x + i * 4 + 2, y + 10 + hs[i] / 2, 0xFFA78BFA);
        }
    }
}
