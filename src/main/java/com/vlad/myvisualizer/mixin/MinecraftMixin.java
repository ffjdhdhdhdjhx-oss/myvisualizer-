package com.vlad.myvisualizer.mixin;

import com.vlad.myvisualizer.Esp;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Включает стандартную обводку-свечение для сущностей, выбранных в ESP. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true, require = 0)
    private void leby$glow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Esp.wants(entity)) cir.setReturnValue(true);
    }
}
