package com.vlad.myvisualizer;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * ESP как 2D-оверлей: позиции сущностей проецируются на экран вручную,
 * поэтому рамки видны сквозь стены. Рисуется в физических пикселях экрана.
 * Индексы Settings.esp: 0 игроки, 1 мобы, 2 предметы, 3 кристаллы, 4 трейсеры.
 */
public final class Esp {
    private Esp() {}

    private static final int[][] PALETTE = {
            {0xFF2A3A, 0xFF8A3A, 0xFF3A9A},   // красная тема: красный -> оранжевый -> розовый
            {0xB3122A, 0xFF2A3A, 0x9A2AC8},   // тёмно-красная: бордовый -> красный -> фиолетовый
            {0xFFFFFF, 0x9AD0FF, 0xC8A0FF}    // светлая: белый -> голубой -> сиреневый
    };

    /** Цвет градиента (RGB) по фазе; фаза зациклена. */
    public static int gradient(double phase) {
        int[] p = PALETTE[Math.max(0, Math.min(PALETTE.length - 1, Settings.theme))];
        phase = phase - Math.floor(phase);
        double x = phase * 3.0;
        int i = (int) x;
        double f = x - i;
        int c0 = p[i % 3], c1 = p[(i + 1) % 3];
        int r = (int) (((c0 >> 16) & 255) * (1 - f) + ((c1 >> 16) & 255) * f);
        int g = (int) (((c0 >> 8) & 255) * (1 - f) + ((c1 >> 8) & 255) * f);
        int b = (int) ((c0 & 255) * (1 - f) + (c1 & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static double time() {
        return (System.currentTimeMillis() % 1_000_000L) / 1000.0;
    }

    /** Нужна ли этой сущности обводка ESP (вызывается из миксинов). */
    public static boolean wants(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || e == mc.player) return false;
        if (classify(e, mc) < 0) return false;
        double r = Settings.range;
        return e.distanceToSqr(mc.player) <= r * r;
    }

    /** Цвет обводки: плавно переливается, у каждой сущности свой сдвиг фазы. */
    public static int outlineColor(Entity e) {
        return 0xFF000000 | gradient(time() * 0.45 + e.getId() * 0.071);
    }

    private static int classify(Entity e, Minecraft mc) {
        if (e == mc.player) return -1;
        if (e instanceof Player) return Settings.esp[0] ? 0 : -1;
        if (e instanceof Mob) return Settings.esp[1] ? 1 : -1;
        if (e instanceof ItemEntity) return Settings.esp[2] ? 2 : -1;
        if (e instanceof EndCrystal) return Settings.esp[3] ? 3 : -1;
        return -1;
    }

    private static int rgbFor(int type) {
        return switch (type) {
            case 0 -> Settings.themeRgb();
            case 1 -> 0xFFAA33;
            case 2 -> 0xFFE24A;
            default -> 0xE548FF;
        };
    }

    private static String labelFor(Entity e, int type) {
        return switch (type) {
            case 0 -> e.getName().getString();
            case 1 -> e.getType().getDescription().getString();
            case 2 -> {
                ItemEntity ie = (ItemEntity) e;
                int n = ie.getItem().getCount();
                yield ie.getItem().getHoverName().getString() + (n > 1 ? " x" + n : "");
            }
            default -> "Crystal";
        };
    }

    public static void render(GuiGraphics g, Minecraft mc, DeltaTracker dt) {
        boolean any = false;
        for (boolean b : Settings.esp) any |= b;
        if (!any || mc.level == null || mc.player == null) return;
        if (!mc.options.getCameraType().isFirstPerson()) return;

        float pt = dt.getGameTimeDeltaPartialTick(false);
        Vec3 eye = mc.player.getEyePosition(pt);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt));
        double pitch = Math.toRadians(mc.player.getViewXRot(pt));
        double cy = Math.cos(yaw), sy = Math.sin(yaw), cp = Math.cos(pitch), sp = Math.sin(pitch);
        // базис камеры: вперёд, вправо, вверх
        double fx = -sy * cp, fy = -sp, fz = cy * cp;
        double rx = -cy, rz = -sy;
        double ux = -sy * sp, uy = cp, uz = cy * sp;

        int W = mc.getWindow().getWidth();
        int H = mc.getWindow().getHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double focal = (H / 2.0) / tanHalf;

        float gs = (float) mc.getWindow().getGuiScale();
        int a = Math.max(30, Math.min(255, Settings.opacity * 255 / 100));
        int th = Math.max(1, Math.round(gs / 2f));
        float ts = Math.max(1f, gs * 0.55f);
        double max = Settings.range;
        boolean tracers = Settings.esp[4];

        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);

        for (Entity e : mc.level.entitiesForRendering()) {
            int type = classify(e, mc);
            if (type < 0) continue;
            Vec3 p = e.getPosition(pt);
            double dist = eye.distanceTo(p);
            if (dist > max || dist < 0.5) continue;

            double hw = Math.max(0.15, e.getBbWidth() / 2.0), hh = Math.max(0.2, e.getBbHeight());
            double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
            boolean ok = true;
            for (int i = 0; i < 8; i++) {
                double px = p.x + ((i & 1) == 0 ? -hw : hw);
                double py = p.y + ((i & 2) == 0 ? 0 : hh);
                double pz = p.z + ((i & 4) == 0 ? -hw : hw);
                double dx = px - eye.x, dy = py - eye.y, dz = pz - eye.z;
                double zc = dx * fx + dy * fy + dz * fz;
                if (zc < 0.1) { ok = false; break; }
                double xc = dx * rx + dz * rz;
                double yc = dx * ux + dy * uy + dz * uz;
                double sx = W / 2.0 + xc / zc * focal;
                double sY = H / 2.0 - yc / zc * focal;
                minX = Math.min(minX, sx); maxX = Math.max(maxX, sx);
                minY = Math.min(minY, sY); maxY = Math.max(maxY, sY);
            }
            if (!ok) continue;
            if (maxX < -50 || minX > W + 50 || maxY < -50 || minY > H + 50) continue;

            int x0 = (int) minX, y0 = (int) minY, x1 = (int) maxX, y1 = (int) maxY;
            if (x1 - x0 < 6) { int c = (x0 + x1) / 2; x0 = c - 3; x1 = c + 3; }
            if (y1 - y0 < 6) { int c = (y0 + y1) / 2; y0 = c - 3; y1 = c + 3; }
            int rgb = rgbFor(type);
            int col = (a << 24) | rgb;

            // градиентная заливка внутри (переливается), если включено "Свечение"
            if (Settings.glow && type <= 1) {
                int fx0 = x0 + (x1 - x0) / 8, fx1 = x1 - (x1 - x0) / 8;
                int rows = Math.max(1, Math.min(28, (y1 - y0) / 3));
                double t = time();
                for (int r = 0; r < rows; r++) {
                    int ry0 = y0 + (y1 - y0) * r / rows, ry1 = y0 + (y1 - y0) * (r + 1) / rows;
                    int gc = gradient(t * 0.35 + r * 0.9 / rows + e.getId() * 0.05);
                    int ga = Math.max(10, a * 70 / 255);
                    g.fill(fx0, ry0, fx1, ry1, (ga << 24) | gc);
                }
            }

            // полоска здоровья
            if (e instanceof LivingEntity le && type <= 1) {
                float frac = Math.max(0f, Math.min(1f, le.getHealth() / Math.max(1f, le.getMaxHealth())));
                int bx = x0 - th * 3 - 1, bw = th + 1;
                g.fill(bx - 1, y0 - 1, bx + bw + 1, y1 + 1, 0xAA000000);
                int top = y1 - Math.round((y1 - y0) * frac);
                int hc = 0xFF000000 | ((int) ((1f - frac) * 255) << 16) | ((int) (frac * 255) << 8) | 0x20;
                g.fill(bx, top, bx + bw, y1, hc);
            }

            // подпись
            String label = labelFor(e, type) + " " + Math.round(dist) + "м";
            int tw = Math.round(mc.font.width(label) * ts);
            g.pose().pushMatrix();
            g.pose().translate((x0 + x1) / 2f - tw / 2f, y0 - 10 * ts);
            g.pose().scale(ts, ts);
            g.drawString(mc.font, label, 0, 0, (Math.max(160, a) << 24) | 0xFFFFFF, true);
            g.pose().popMatrix();

            // трейсер
            if (tracers) {
                line(g, W / 2.0, H, (x0 + x1) / 2.0, y1, th, ((a * 7 / 10) << 24) | rgb);
            }
        }

        g.pose().popMatrix();
    }

    private static void line(GuiGraphics g, double x0, double y0, double x1, double y1, int th, int color) {
        double dx = x1 - x0, dy = y1 - y0;
        double len = Math.hypot(dx, dy);
        int n = (int) Math.max(1, Math.min(2500, len / th));
        for (int i = 0; i <= n; i++) {
            int x = (int) (x0 + dx * i / n), y = (int) (y0 + dy * i / n);
            g.fill(x, y, x + th, y + th, color);
        }
    }
}
