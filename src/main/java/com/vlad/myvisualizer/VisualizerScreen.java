package com.vlad.myvisualizer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * ClickGUI как на референсе: красное окно с боковой панелью и карточками.
 * Фон окна (рамка, баннер с артом, заголовки карточек) - картинка, вырезанная из скриншота;
 * переключатели, ползунки и списки рисуются кодом поверх неё.
 * Все координаты внутри окна - в пикселях картинки (900x610), окно масштабируется целиком.
 * Клики обрабатываются опросом GLFW, как раньше.
 */
public class VisualizerScreen extends Screen {
    private static final int PW = 900, PH = 610;
    private static final float BASE_W = 300f; // ширина окна в единицах GUI (чуть меньше оригинала)

    private static final Identifier HOME = Identifier.fromNamespaceAndPath("myvisualizer", "textures/gui/plate_home.png");
    private static final Identifier SHELL = Identifier.fromNamespaceAndPath("myvisualizer", "textures/gui/plate_shell.png");
    private static final Identifier ICONS = Identifier.fromNamespaceAndPath("myvisualizer", "textures/gui/icons.png");

    private static final String[] TABS = {"Главное", "Визуалы", "Настройки", "HUD", "О программе"};
    private static final int[] TAB_Y = {152, 215, 272, 329, 385}; // центры пунктов (px оригинала)
    private static final String[] MODES = {"Выкл", "Ring", "Pulse", "Bars"};

    private static final int TEXT = 0xFFE9DEE0;
    private static final int MUTED = 0xFFB8AEB0;
    private static final int RED = 0xFFFF4F58;

    private int tab = 0;
    private boolean dropdownOpen = false;
    private boolean prevDown = false;
    private boolean clicked = false;
    private boolean down = false;
    private int dragSlider = -1;
    private int lx, ly; // курсор в координатах картинки
    private int origBlur = -1;

    public VisualizerScreen() {
        super(Component.literal("my visualizer"));
        Minecraft mc = Minecraft.getInstance();
        Settings.fov = mc.options.fov().get();
        int lim = mc.options.framerateLimit().get();
        int best = 0;
        for (int i = 0; i < Settings.FPS_VALUES.length; i++) {
            if (Math.abs(Settings.FPS_VALUES[i] - lim) < Math.abs(Settings.FPS_VALUES[best] - lim)) best = i;
        }
        Settings.fpsIndex = best;
        origBlur = mc.options.menuBackgroundBlurriness().get();
        mc.options.menuBackgroundBlurriness().set(Settings.blur);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Settings.save();
        super.onClose();
    }

    @Override
    public void removed() {
        if (origBlur >= 0) {
            Minecraft.getInstance().options.menuBackgroundBlurriness().set(origBlur);
            origBlur = -1;
        }
        super.removed();
    }

    // ----- перевод координат оригинального скриншота в координаты картинки -----

    private static int hx(double px) { return (int) Math.round((px - 12) * 0.9815); }
    private static int hy(double py) { return (int) Math.round((py - 11) * 0.9807); }

    private boolean in(int x, int y, int w, int h) {
        return lx >= x && lx < x + w && ly >= y && ly < y + h;
    }

    // ----- главный рендер -----

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Minecraft mc = Minecraft.getInstance();

        float sc = Math.min(1f, Math.min((this.width - 8) / BASE_W, (this.height - 8) / (BASE_W * PH / PW)));
        float s = BASE_W / PW * sc;
        float ox = (this.width - PW * s) / 2f;
        float oy = (this.height - PH * s) / 2f;

        double gs = mc.getWindow().getGuiScale();
        double fmx = mc.mouseHandler.xpos() / gs;
        double fmy = mc.mouseHandler.ypos() / gs;
        lx = (int) Math.floor((fmx - ox) / s);
        ly = (int) Math.floor((fmy - oy) / s);

        down = GLFW.glfwGetMouseButton(mc.getWindow().handle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        clicked = down && !prevDown;
        boolean released = !down && prevDown;
        prevDown = down;
        if (released) dragSlider = -1;

        if (Settings.blur > 0) this.renderBlurredBackground(g);
        g.fill(0, 0, this.width, this.height, 0x55000000); // затемнение мира

        boolean closeRequested = false;

        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(s, s);

        int plateColor = ((Settings.uiAlpha * 255 / 100) << 24) | 0xFFFFFF;
        g.blit(RenderPipelines.GUI_TEXTURED, tab == 0 ? HOME : SHELL, 0, 0, 0f, 0f, PW, PH, PW, PH, PW, PH, plateColor);

        // кнопки свернуть / закрыть
        int b1x = hx(817), b1w = hx(861) - hx(817), b2x = hx(872), b2w = hx(915) - hx(872);
        int bby = hy(36), bbh = hy(72) - hy(36);
        boolean hMin = in(b1x, bby, b1w, bbh), hClose = in(b2x, bby, b2w, bbh);
        if (hMin) g.fill(b1x, bby, b1x + b1w, bby + bbh, 0x44FF2030);
        if (hClose) g.fill(b2x, bby, b2x + b2w, bby + bbh, 0x44FF2030);
        if (clicked && (hMin || hClose)) closeRequested = true;

        // открытый список перехватывает клик
        if (dropdownOpen && clicked) {
            int hit = -1;
            for (int i = 0; i < MODES.length; i++) {
                if (in(listX(), listY() + i * 32, listW(), 32)) hit = i;
            }
            if (hit >= 0) {
                Settings.appliedVisual = hit - 1;
                if (hit > 0) Settings.selectedVisual = hit - 1;
            }
            dropdownOpen = false;
            clicked = false;
        }

        sidebar(g);

        switch (tab) {
            case 0 -> homeTab(g);
            case 1 -> visualsTab(g);
            case 2 -> settingsTab(g);
            case 3 -> hudTab(g);
            default -> aboutTab(g);
        }

        if (dropdownOpen && tab == 0) drawModeList(g);

        g.pose().popMatrix();

        if (closeRequested) onClose();
    }

    // ----- боковая панель -----

    private void sidebar(GuiGraphics g) {
        for (int i = 0; i < TABS.length; i++) {
            int cy = hy(TAB_Y[i]);
            int ix = hx(42), iw = hx(234) - hx(42), ih = 52, iy = cy - 26;
            boolean sel = tab == i;
            boolean hov = in(ix, iy, iw, ih);
            if (sel) {
                rrect(g, ix, iy, iw, ih, 10, 0xFFC81F2D);
                rrect(g, ix + 2, iy + 2, iw - 4, ih - 4, 9, 0xFF3A0A10);
                rrect(g, ix + 2, iy + 2, iw / 2, ih - 4, 9, 0xFF4A0D14);
                g.fill(ix + 2, iy + ih - 6, ix + iw - 2, iy + ih - 3, 0x33FF3040);
            } else if (hov) {
                rrect(g, ix, iy, iw, ih, 10, 0x66301015);
            }
            int color = sel ? 0xFFFF4A55 : (hov ? 0xFFE0D0D2 : 0xFFB4A7AA);
            g.blit(RenderPipelines.GUI_TEXTURED, ICONS, hx(54), cy - 19, 0f, i * 76f, 37, 37, 76, 76, 76, 380, color);
            text(g, TABS[i], hx(115), cy, 1.8f, sel ? 0xFFF6EAEC : (hov ? 0xFFE0D6D8 : MUTED));
            if (clicked && hov) {
                tab = i;
                dropdownOpen = false;
                clicked = false;
            }
        }
    }

    // ----- вкладка "Главное" -----

    private void homeTab(GuiGraphics g) {
        // ESP
        int[] espY = {263, 297, 331, 365, 399};
        for (int i = 0; i < espY.length; i++) {
            Settings.esp[i] = tglP(g, 487, espY[i], Settings.esp[i]);
        }

        // Настройки отображения
        String mode = Settings.appliedVisual < 0 ? MODES[0] : Settings.VISUALS[Settings.appliedVisual];
        int dx = hx(717), dw = hx(895) - hx(717), dy = hy(266) - 17;
        if (dropdown(g, dx, dy, dw, mode, dropdownOpen) && clicked) {
            dropdownOpen = !dropdownOpen;
            clicked = false;
        }
        Settings.range = slider(g, 0, 311, 50, 500, Settings.range, "");
        Settings.opacity = slider(g, 1, 348, 10, 100, Settings.opacity, "%");
        themeDots(g, hx(757), hx(806), hx(856), hy(389), true);

        // Эффекты
        Settings.glints = tglP(g, 489, 501, Settings.glints);
        Settings.particles = tglP(g, 489, 534, Settings.particles);
        Settings.pulse = tglP(g, 489, 565, Settings.pulse);
        Settings.glow = tglP(g, 489, 598, Settings.glow);

        // Дополнительно
        int oldFov = Settings.fov;
        Settings.fov = slider(g, 2, 499, 30, 110, Settings.fov, "");
        if (Settings.fov != oldFov) Minecraft.getInstance().options.fov().set(Settings.fov);

        String fps = Settings.FPS_NAMES[Settings.fpsIndex];
        int fy = hy(538) - 17;
        if (dropdown(g, dx, fy, dw, fps, false) && clicked) {
            Settings.fpsIndex = (Settings.fpsIndex + 1) % Settings.FPS_VALUES.length;
            Minecraft.getInstance().options.framerateLimit().set(Settings.FPS_VALUES[Settings.fpsIndex]);
            clicked = false;
        }
        Settings.autoStart = tglP(g, 847, 578, Settings.autoStart);
    }

    private int listX() { return hx(717); }
    private int listW() { return hx(895) - hx(717); }
    private int listY() { return hy(266) - 17 + 34 + 4; }

    private void drawModeList(GuiGraphics g) {
        int x = listX(), y = listY(), w = listW();
        int h = MODES.length * 32;
        rrect(g, x - 2, y - 2, w + 4, h + 4, 8, 0xFFB5182A);
        rrect(g, x, y, w, h, 7, 0xFF120708);
        int cur = Settings.appliedVisual + 1;
        for (int i = 0; i < MODES.length; i++) {
            int iy = y + i * 32;
            boolean hov = in(x, iy, w, 32);
            if (hov) g.fill(x + 3, iy + 1, x + w - 3, iy + 31, 0xFF3A0F15);
            text(g, MODES[i], x + 14, iy + 16, 1.8f, i == cur ? RED : TEXT);
        }
    }

    // ----- вкладка "Визуалы" -----

    private void visualsTab(GuiGraphics g) {
        int x = hx(258), y = hy(100), w = hx(912) - x;
        int rowH = 84;
        card(g, x, y, w, 70 + Settings.VISUALS.length * rowH + 10, "Доступные визуалы");
        for (int i = 0; i < Settings.VISUALS.length; i++) {
            int ry = y + 66 + i * rowH;
            int rx = x + 16, rw = w - 32, rh = rowH - 10;
            boolean on = Settings.appliedVisual == i;
            boolean hov = in(rx, ry, rw, rh);
            rrect(g, rx, ry, rw, rh, 10, on ? 0xFFC81F2D : (hov ? 0xFF4A141A : 0xFF2A0C10));
            rrect(g, rx + 2, ry + 2, rw - 4, rh - 4, 9, on ? 0xFF2A0910 : 0xFF110708);
            text(g, Settings.VISUALS[i], rx + 22, ry + 26, 2.2f, TEXT);
            text(g, Settings.VISUAL_DESC[i], rx + 22, ry + 52, 1.6f, MUTED);
            int bw = 150, bh = 36, bx = rx + rw - bw - 18, by = ry + (rh - bh) / 2;
            rrect(g, bx, by, bw, bh, 12, on ? 0xFFE2303F : 0xFF5A1018);
            rrect(g, bx + 2, by + 2, bw - 4, bh - 4, 10, on ? 0xFFB5182A : 0xFF1A0709);
            String label = on ? "Выключить" : "Включить";
            int lw = Math.round(font.width(label) * 1.7f);
            text(g, label, bx + (bw - lw) / 2, by + bh / 2, 1.7f, 0xFFF6EAEC);
            if (clicked && hov) {
                Settings.selectedVisual = i;
                Settings.appliedVisual = on ? -1 : i;
                clicked = false;
            }
        }

        int wy2 = y + 70 + Settings.VISUALS.length * rowH + 26;
        card(g, x, wy2, w, 130, "Мир");
        text(g, "Fullbright (максимальная яркость)", x + 28, wy2 + 92, 1.9f, MUTED);
        Settings.fullbright = tgl(g, x + w - 28 - 43, wy2 + 92 - 11, Settings.fullbright);
    }

    // ----- вкладка "Настройки" -----

    private void settingsTab(GuiGraphics g) {
        int x = hx(258), y = hy(100), w = hx(912) - x;
        card(g, x, y, w, 470, "Интерфейс");
        int rx = x + 28, rr = x + w - 28;
        int sx = x + w / 2 - 30, sw = rr - 70 - sx;

        text(g, "Цвет темы", rx, y + 90, 1.9f, MUTED);
        int cxEnd = rr - 60;
        themeDots(g, cxEnd - 96, cxEnd - 48, cxEnd, y + 90, false);

        text(g, "Запускать при старте", rx, y + 150, 1.9f, MUTED);
        Settings.autoStart = tgl(g, rr - 43, y + 150 - 11, Settings.autoStart);

        text(g, "Прозрачность окна", rx, y + 210, 1.9f, MUTED);
        Settings.uiAlpha = sliderAt(g, 3, sx, sw, y + 210, rr, 30, 100, Settings.uiAlpha, "%");

        text(g, "Размытие фона", rx, y + 270, 1.9f, MUTED);
        int oldBlur = Settings.blur;
        Settings.blur = sliderAt(g, 4, sx, sw, y + 270, rr, 0, 10, Settings.blur, "");
        if (Settings.blur != oldBlur) Minecraft.getInstance().options.menuBackgroundBlurriness().set(Settings.blur);

        text(g, "Прозрачность HUD", rx, y + 330, 1.9f, MUTED);
        Settings.hudAlpha = sliderAt(g, 5, sx, sw, y + 330, rr, 30, 100, Settings.hudAlpha, "%");

        text(g, "Клавиша меню: Right Shift", rx, y + 400, 1.7f, MUTED);
        text(g, "Настройки сохраняются в config/myvisualizer.properties", rx, y + 430, 1.5f, 0xFF8C8183);
    }

    // ----- вкладка "HUD" -----

    private void hudTab(GuiGraphics g) {
        int x = hx(258), y = hy(100), w = hx(912) - x;
        card(g, x, y, w, 250, "HUD");
        int rx = x + 28, rr = x + w - 28;
        text(g, "Ватермарка", rx, y + 90, 1.9f, MUTED);
        Settings.showWatermark = tgl(g, rr - 43, y + 90 - 11, Settings.showWatermark);
        text(g, "FPS счётчик", rx, y + 150, 1.9f, MUTED);
        Settings.showFps = tgl(g, rr - 43, y + 150 - 11, Settings.showFps);
    }

    // ----- вкладка "О программе" -----

    private void aboutTab(GuiGraphics g) {
        int x = hx(258), y = hy(100), w = hx(912) - x;
        card(g, x, y, w, 300, "О программе");
        int rx = x + 28;
        text(g, "my visualizer", rx, y + 90, 2.4f, TEXT);
        text(g, "premium edition", rx, y + 122, 1.8f, RED);
        text(g, "v2.5.0  by myteam", rx, y + 170, 1.8f, MUTED);
        text(g, "Меню: Right Shift", rx, y + 205, 1.7f, MUTED);
    }

    // ----- виджеты -----

    private void card(GuiGraphics g, int x, int y, int w, int h, String title) {
        rrect(g, x, y, w, h, 14, 0xFF3A0E14);
        rrect(g, x + 2, y + 2, w - 4, h - 4, 13, 0xFF0A0506);
        g.fill(x + 18, y + 22, x + 22, y + 52, 0xFFE0303F);
        text(g, title, x + 34, y + 37, 2.1f, 0xFFF2E6E8);
    }

    /** Переключатель по координатам оригинального скриншота. */
    private boolean tglP(GuiGraphics g, int px, int pyc, boolean val) {
        return tgl(g, hx(px), hy(pyc) - 11, val);
    }

    private boolean tgl(GuiGraphics g, int x, int y, boolean val) {
        int w = 43, h = 22;
        boolean hov = in(x - 4, y - 4, w + 8, h + 8);
        if (val) {
            pill(g, x, y, w, h, 0xFFB5182A);
            pill(g, x + 2, y + 2, w - 4, h - 4, hov ? 0xFFF0404E : 0xFFE2303F);
            circle(g, x + w - 11, y + 11, 11, 0x44FF6070);
            circle(g, x + w - 11, y + 11, 8, 0xFFFFD6D9);
        } else {
            pill(g, x, y, w, h, hov ? 0xFF7A1822 : 0xFF5A1018);
            pill(g, x + 2, y + 2, w - 4, h - 4, 0xFF1A0709);
            circle(g, x + 11, y + 11, 8, 0xFF8A2A33);
        }
        if (clicked && hov) {
            clicked = false;
            return !val;
        }
        return val;
    }

    private int slider(GuiGraphics g, int id, int pyc, int min, int max, int val, String suffix) {
        int x = hx(718);
        return sliderAt(g, id, x, hx(848) - x, hy(pyc), hx(893), min, max, val, suffix);
    }

    private int sliderAt(GuiGraphics g, int id, int x, int w, int cy, int valueRight,
                         int min, int max, int val, String suffix) {
        g.fill(x, cy - 2, x + w, cy + 3, 0xFF3A1217);
        int fw = (int) ((val - min) / (double) (max - min) * w);
        g.fill(x, cy - 2, x + fw, cy + 3, 0xFFE0303F);
        circle(g, x + fw, cy, 10, 0x44FF4050);
        circle(g, x + fw, cy, 7, 0xFFFF5663);
        circle(g, x + fw, cy, 3, 0xFFFFD0D4);
        textRight(g, val + suffix, valueRight, cy, 2.0f, RED);

        if (clicked && in(x - 8, cy - 14, w + 16, 28)) {
            dragSlider = id;
            clicked = false;
        }
        if (dragSlider == id && down) {
            double p = Math.max(0, Math.min(1, (lx - x) / (double) w));
            return (int) Math.round(min + p * (max - min));
        }
        return val;
    }

    /** Рисует поле списка; возвращает true, если курсор над ним. */
    private boolean dropdown(GuiGraphics g, int x, int y, int w, String text, boolean open) {
        int h = 34;
        boolean hov = in(x, y, w, h);
        rrect(g, x, y, w, h, 9, hov || open ? 0xFF7A1822 : 0xFF4A141A);
        rrect(g, x + 2, y + 2, w - 4, h - 4, 8, 0xFF130708);
        textFit(g, text, x + 14, y + h / 2, w - 52, 2.0f, TEXT);
        chevron(g, x + w - 20, y + h / 2, open, RED);
        return hov;
    }

    private void chevron(GuiGraphics g, int cx, int cy, boolean up, int color) {
        for (int i = 0; i < 5; i++) {
            int yy = up ? cy + 2 - i : cy - 3 + i;
            g.fill(cx - 6 + i * 2, yy, cx - 4 + i * 2, yy + 2, color);
            g.fill(cx + 4 - i * 2, yy, cx + 6 - i * 2, yy + 2, color);
        }
    }

    /** Три кружка выбора цвета темы. home = true: рисуем с контейнером как на референсе. */
    private void themeDots(GuiGraphics g, int x1, int x2, int x3, int cy, boolean home) {
        if (home) {
            int cx0 = hx(717), cw = hx(897) - hx(717), ch = hy(408) - hy(370);
            int cyy = hy(370);
            rrect(g, cx0, cyy, cw, ch, 12, 0xFF2A0C10);
            rrect(g, cx0 + 2, cyy + 2, cw - 4, ch - 4, 11, 0xFF0C0507);
        }
        int[] xs = {x1, x2, x3};
        int[] fill = {0xFFE83040, 0xFF8A1424, 0xFF0A0A0C};
        for (int i = 0; i < 3; i++) {
            boolean sel = Settings.theme == i;
            boolean hov = in(xs[i] - 15, cy - 15, 30, 30);
            if (sel) circle(g, xs[i], cy, 16, 0xFFF2E6E8);
            else if (hov) circle(g, xs[i], cy, 15, 0xFF7A1822);
            if (i == 2) circle(g, xs[i], cy, 13, 0xFFB8AEB0);
            circle(g, xs[i], cy, i == 2 ? 11 : 13, fill[i]);
            if (clicked && hov) {
                Settings.theme = i;
                clicked = false;
            }
        }
    }

    // ----- примитивы -----

    private void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            double d = i < r ? r - i - 0.5 : (i >= h - r ? i - (h - r) + 0.5 : 0);
            int inset = d > 0 ? (int) Math.round(r - Math.sqrt(Math.max(0, r * r - d * d))) : 0;
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
        }
    }

    private void pill(GuiGraphics g, int x, int y, int w, int h, int color) {
        rrect(g, x, y, w, h, h / 2, color);
    }

    private void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy < r; dy++) {
            double yy = dy + 0.5;
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
            g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, color);
        }
    }

    private void text(GuiGraphics g, String s, int x, int cy, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, cy - 4.5f * scale);
        g.pose().scale(scale, scale);
        g.drawString(font, s, 0, 0, color, false);
        g.pose().popMatrix();
    }

    private void textRight(GuiGraphics g, String s, int rightX, int cy, float scale, int color) {
        text(g, s, rightX - Math.round(font.width(s) * scale), cy, scale, color);
    }

    private void textFit(GuiGraphics g, String s, int x, int cy, int maxW, float maxScale, int color) {
        float scale = Math.min(maxScale, maxW / (float) Math.max(1, font.width(s)));
        text(g, s, x, cy, scale, color);
    }
}
