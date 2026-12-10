package com.vlad.myvisualizer;

import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Fullbright: держим на клиенте эффект ночного зрения (без иконки и частиц). */
public final class Fullbright {
    private static boolean applied = false;

    private Fullbright() {}

    public static void tick(Minecraft mc) {
        if (mc.player == null) {
            applied = false;
            return;
        }
        if (Settings.fullbright) {
            MobEffectInstance cur = mc.player.getEffect(MobEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 600) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0, false, false, false));
            }
            applied = true;
        } else if (applied) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            applied = false;
        }
    }
}
