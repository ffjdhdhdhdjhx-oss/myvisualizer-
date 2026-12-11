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

    private static final double NEAR = 0.1;
    private static final int[][] FACES = {{0, 2, 6, 4}, {1, 3, 7, 5}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 1, 3, 2}, {4, 5, 7, 6}};

    /** 3D-ESP: настоящие боксы в мировых координатах, спроецированные с перспективой. */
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
        double fx = -sy * cp, fy = -sp, fz = cy * cp;      // вперёд
        double rx = -cy, rz = -sy;                         // вправо
        double ux = -sy * sp, uy = cp, uz = cy * sp;       // вверх

        int W = mc.getWindow().getWidth();
        int H = mc.getWindow().getHeight();
        double focal = (H / 2.0) / Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);

        float gs = (float) mc.getWindow().getGuiScale();
        int a = Math.max(40, Math.min(255, Settings.opacity * 255 / 100));
        int th = Math.max(1, Math.round(gs * 0.7f));
        float ts = Math.max(1f, gs * 0.55f);
        double max = Settings.range;
        boolean tracers = Settings.esp[4];
        double t = time();
        int filled = 0;

        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);

        double[] cxs = new double[8], cys = new double[8], czs = new double[8];
        double[] px = new double[8], py = new double[8];
        boolean[] front = new boolean[8];

        for (Entity e : mc.level.entitiesForRendering()) {
            int type = classify(e, mc);
            if (type < 0) continue;
            Vec3 p = e.getPosition(pt);
            double dist = eye.distanceTo(p);
            if (dist > max || dist < 0.5) continue;

            double hw = Math.max(0.15, e.getBbWidth() / 2.0), hh = Math.max(0.2, e.getBbHeight());
            if (type == 2) { hw = Math.max(hw, 0.2); hh = Math.max(hh, 0.3); }
            double mnX = p.x - hw, mxX = p.x + hw, mnY = p.y, mxY = p.y + hh, mnZ = p.z - hw, mxZ = p.z + hw;

            boolean anyFront = false;
            for (int i = 0; i < 8; i++) {
                double wx = (i & 1) == 0 ? mnX : mxX, wy = (i & 2) == 0 ? mnY : mxY, wz = (i & 4) == 0 ? mnZ : mxZ;
                double dx = wx - eye.x, dy = wy - eye.y, dz = wz - eye.z;
                czs[i] = dx * fx + dy * fy + dz * fz;
                cxs[i] = dx * rx + dz * rz;
                cys[i] = dx * ux + dy * uy + dz * uz;
                front[i] = czs[i] > NEAR;
                if (front[i]) {
                    px[i] = W / 2.0 + cxs[i] / czs[i] * focal;
                    py[i] = H / 2.0 - cys[i] / czs[i] * focal;
                    anyFront = true;
                }
            }
            if (!anyFront) continue;

            // экранные границы (по спроецированным вершинам спереди) для подписи и полоски здоровья
            double bx0 = 1e9, by0 = 1e9, bx1 = -1e9, by1 = -1e9;
            for (int i = 0; i < 8; i++) {
                if (!front[i]) continue;
                bx0 = Math.min(bx0, px[i]); bx1 = Math.max(bx1, px[i]);
                by0 = Math.min(by0, py[i]); by1 = Math.max(by1, py[i]);
            }
            if (bx1 < -200 || bx0 > W + 200 || by1 < -200 || by0 > H + 200) continue;
            double top = by0, hgt = Math.max(8, by1 - by0);
            double phase = t * 0.35 + e.getId() * 0.05;

            // грани, повёрнутые к камере: полупрозрачный переливающийся градиент
            if (Settings.glow && filled < 14 && dist <= 70) {
                boolean[] vis = {eye.x < mnX, eye.x > mxX, eye.y < mnY, eye.y > mxY, eye.z < mnZ, eye.z > mxZ};
                int ga = Math.max(12, a * 60 / 255);
                boolean did = false;
                for (int f = 0; f < 6; f++) {
                    if (!vis[f]) continue;
                    int[] fc = FACES[f];
                    if (!(front[fc[0]] && front[fc[1]] && front[fc[2]] && front[fc[3]])) continue;
                    double[] qx = {px[fc[0]], px[fc[1]], px[fc[2]], px[fc[3]]};
                    double[] qy = {py[fc[0]], py[fc[1]], py[fc[2]], py[fc[3]]};
                    fillQuad(g, qx, qy, top, hgt, phase, ga, H);
                    did = true;
                }
                if (did) filled++;
            }

            // 12 рёбер куба (с отсечением по ближней плоскости), цвет переливается по высоте
            for (int i = 0; i < 8; i++) {
                for (int bit = 1; bit <= 4; bit <<= 1) {
                    if ((i & bit) != 0) continue;
                    int j = i | bit;
                    double x1 = cxs[i], y1 = cys[i], z1 = czs[i], x2 = cxs[j], y2 = cys[j], z2 = czs[j];
                    if (z1 < NEAR && z2 < NEAR) continue;
                    if (z1 < NEAR) {
                        double k = (NEAR - z1) / (z2 - z1);
                        x1 += (x2 - x1) * k; y1 += (y2 - y1) * k; z1 = NEAR;
                    } else if (z2 < NEAR) {
                        double k = (NEAR - z2) / (z1 - z2);
                        x2 += (x1 - x2) * k; y2 += (y1 - y2) * k; z2 = NEAR;
                    }
                    edge(g, W / 2.0 + x1 / z1 * focal, H / 2.0 - y1 / z1 * focal,
                            W / 2.0 + x2 / z2 * focal, H / 2.0 - y2 / z2 * focal, th, a, top, hgt, phase);
                }
            }

            int ix0 = (int) bx0, iy0 = (int) by0, iy1 = (int) by1;
            int icx = (int) ((bx0 + bx1) / 2);

            // полоска здоровья
            if (e instanceof LivingEntity le && type <= 1) {
                float frac = Math.max(0f, Math.min(1f, le.getHealth() / Math.max(1f, le.getMaxHealth())));
                int bx = ix0 - th * 4 - 2, bw = th + 1;
                g.fill(bx - 1, iy0 - 1, bx + bw + 1, iy1 + 1, 0xAA000000);
                int topB = iy1 - Math.round((iy1 - iy0) * frac);
                int hc = 0xFF000000 | ((int) ((1f - frac) * 255) << 16) | ((int) (frac * 255) << 8) | 0x20;
                g.fill(bx, topB, bx + bw, iy1, hc);
            }

            // подпись над боксом
            String label = labelFor(e, type) + " " + Math.round(dist) + "м";
            int tw = Math.round(mc.font.width(label) * ts);
            g.pose().pushMatrix();
            g.pose().translate(icx - tw / 2f, iy0 - 10 * ts);
            g.pose().scale(ts, ts);
            g.drawString(mc.font, label, 0, 0, (Math.max(170, a) << 24) | 0xFFFFFF, true);
            g.pose().popMatrix();

            // трейсер от низа экрана к ногам
            if (tracers) {
                int steps = 1;
                double tx = icx, tyy = iy1;
                double dx = tx - W / 2.0, dy = tyy - H;
                double len = Math.hypot(dx, dy);
                steps = (int) Math.max(1, Math.min(2500, len / th));
                for (int i = 0; i <= steps; i++) {
                    int x = (int) (W / 2.0 + dx * i / steps), y = (int) (H + dy * i / steps);
                    g.fill(x, y, x + th, y + th, ((a * 7 / 10) << 24) | gradient(phase + (double) i / steps * 0.6));
                }
            }
        }

        g.pose().popMatrix();
    }

    private static void edge(GuiGraphics g, double x0, double y0, double x1, double y1, int th, int a,
                             double top, double hgt, double phase) {
        double dx = x1 - x0, dy = y1 - y0;
        double len = Math.hypot(dx, dy);
        if (len > 20000 || Double.isNaN(len)) return;
        int n = (int) Math.max(1, Math.min(1800, len / th));
        int size = (int) Math.max(th, Math.ceil(len / n));
        for (int i = 0; i <= n; i++) {
            double x = x0 + dx * i / n, y = y0 + dy * i / n;
            if (x < -50 || y < -50) continue;
            int c = (a << 24) | gradient(phase + (y - top) / hgt * 0.8);
            g.fill((int) x, (int) y, (int) x + size, (int) y + size, c);
        }
    }

    /** Заливка выпуклого четырёхугольника строками по 2 пикселя; цвет переливается по высоте. */
    private static void fillQuad(GuiGraphics g, double[] x, double[] y, double top, double hgt,
                                 double phase, int alpha, int screenH) {
        double minY = Math.min(Math.min(y[0], y[1]), Math.min(y[2], y[3]));
        double maxY = Math.max(Math.max(y[0], y[1]), Math.max(y[2], y[3]));
        int ys = Math.max(0, (int) Math.floor(minY)), ye = Math.min(screenH, (int) Math.ceil(maxY));
        for (int yy = ys; yy < ye; yy += 2) {
            double yc = yy + 1;
            double lo = 1e9, hi = -1e9;
            for (int k = 0; k < 4; k++) {
                int k2 = (k + 1) & 3;
                double ya = y[k], yb = y[k2];
                if ((ya <= yc && yb > yc) || (yb <= yc && ya > yc)) {
                    double tt = (yc - ya) / (yb - ya);
                    double xi = x[k] + (x[k2] - x[k]) * tt;
                    lo = Math.min(lo, xi);
                    hi = Math.max(hi, xi);
                }
            }
            if (hi > lo) g.fill((int) lo, yy, (int) hi, yy + 2, (alpha << 24) | gradient(phase + (yc - top) / hgt * 0.8));
        }
    }
}
