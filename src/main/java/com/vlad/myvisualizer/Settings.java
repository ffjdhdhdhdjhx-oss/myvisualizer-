package com.vlad.myvisualizer;

public final class Settings {
    public static final String[] VISUALS = {"Ring", "Pulse", "Bars"};
    public static final String[] VISUAL_DESC = {
            "Минимальный визуал с кольцом.",
            "Мягкие расходящиеся круги.",
            "Столбики-эквалайзер внизу экрана."
    };
    public static final int[] FPS_VALUES = {60, 120, 144, 240, 260};
    public static final String[] FPS_NAMES = {"60", "120", "144", "240", "Без ограничений"};

    public static int selectedVisual = 0;   // выбрано в списке
    public static int appliedVisual = -1;   // применено (-1 = выкл)
    public static boolean glints = true;    // Блики
    public static boolean particles = true; // Частицы
    public static boolean pulse = true;     // Пульсация
    public static int fov = 110;            // 30..110
    public static int opacity = 85;         // 10..100 (%)
    public static int fpsIndex = 4;

    private Settings() {}
}
