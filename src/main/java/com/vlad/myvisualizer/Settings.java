package com.vlad.myvisualizer;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Settings {
    public static final String[] VISUALS = {"Ring", "Pulse", "Bars"};
    public static final String[] VISUAL_DESC = {
            "Минимальный визуал с кольцом.",
            "Мягкие расходящиеся круги.",
            "Столбики-эквалайзер внизу экрана."
    };
    public static final int[] FPS_VALUES = {60, 120, 144, 240, 260};
    public static final String[] FPS_NAMES = {"60", "120", "144", "240", "Без ограничений"};
    /** Цвета темы: красный, тёмно-красный, светлый. */
    public static final int[] THEME_RGB = {0xFF3B47, 0xB3122A, 0xE6E6EA};

    public static int selectedVisual = 0;   // выбрано в списке
    public static int appliedVisual = -1;   // применено (-1 = выкл)
    public static boolean glints = true;    // Блики
    public static boolean particles = true; // Частицы
    public static boolean pulse = true;     // Пульсация
    public static boolean glow = true;      // Свечение
    public static int fov = 100;            // 30..110
    public static int opacity = 80;         // 10..100 (%)
    public static int range = 500;          // 50..500 (размер визуала)
    public static int fpsIndex = 4;
    public static int theme = 0;
    public static boolean autoStart = false;
    public static boolean showWatermark = true;
    public static boolean showFps = true;
    public static boolean fullbright = false;
    public static int uiAlpha = 95;         // прозрачность окна меню 30..100
    public static int hudAlpha = 100;       // прозрачность HUD 30..100
    public static int blur = 4;             // размытие фона за меню 0..10
    /** Игроки, Мобы, Предметы, Кристаллы, Трейсеры (только переключатели в меню). */
    public static final boolean[] esp = {true, true, false, false, true};

    private Settings() {}

    public static int themeRgb() {
        return THEME_RGB[Math.max(0, Math.min(THEME_RGB.length - 1, theme))];
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("myvisualizer.properties");
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(f)) { p.load(in); }
            selectedVisual = clamp(geti(p, "selectedVisual", 0), 0, VISUALS.length - 1);
            glints = getb(p, "glints", true);
            particles = getb(p, "particles", true);
            pulse = getb(p, "pulse", true);
            glow = getb(p, "glow", true);
            opacity = clamp(geti(p, "opacity", 80), 10, 100);
            range = clamp(geti(p, "range", 500), 50, 500);
            theme = clamp(geti(p, "theme", 0), 0, THEME_RGB.length - 1);
            autoStart = getb(p, "autoStart", false);
            showWatermark = getb(p, "showWatermark", true);
            showFps = getb(p, "showFps", true);
            fullbright = getb(p, "fullbright", false);
            uiAlpha = clamp(geti(p, "uiAlpha", 95), 30, 100);
            hudAlpha = clamp(geti(p, "hudAlpha", 100), 30, 100);
            blur = clamp(geti(p, "blur", 4), 0, 10);
            for (int i = 0; i < esp.length; i++) esp[i] = getb(p, "esp" + i, esp[i]);
            int applied = clamp(geti(p, "appliedVisual", -1), -1, VISUALS.length - 1);
            appliedVisual = autoStart ? applied : -1;
        } catch (Throwable ignored) {
        }
    }

    public static void save() {
        try {
            Properties p = new Properties();
            p.setProperty("selectedVisual", String.valueOf(selectedVisual));
            p.setProperty("appliedVisual", String.valueOf(appliedVisual));
            p.setProperty("glints", String.valueOf(glints));
            p.setProperty("particles", String.valueOf(particles));
            p.setProperty("pulse", String.valueOf(pulse));
            p.setProperty("glow", String.valueOf(glow));
            p.setProperty("opacity", String.valueOf(opacity));
            p.setProperty("range", String.valueOf(range));
            p.setProperty("theme", String.valueOf(theme));
            p.setProperty("autoStart", String.valueOf(autoStart));
            p.setProperty("showWatermark", String.valueOf(showWatermark));
            p.setProperty("showFps", String.valueOf(showFps));
            p.setProperty("fullbright", String.valueOf(fullbright));
            p.setProperty("uiAlpha", String.valueOf(uiAlpha));
            p.setProperty("hudAlpha", String.valueOf(hudAlpha));
            p.setProperty("blur", String.valueOf(blur));
            for (int i = 0; i < esp.length; i++) p.setProperty("esp" + i, String.valueOf(esp[i]));
            try (OutputStream out = Files.newOutputStream(file())) { p.store(out, "my visualizer"); }
        } catch (Throwable ignored) {
        }
    }

    private static int geti(Properties p, String k, int d) {
        try { return Integer.parseInt(p.getProperty(k, String.valueOf(d)).trim()); } catch (Exception e) { return d; }
    }

    private static boolean getb(Properties p, String k, boolean d) {
        String v = p.getProperty(k);
        return v == null ? d : Boolean.parseBoolean(v.trim());
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
