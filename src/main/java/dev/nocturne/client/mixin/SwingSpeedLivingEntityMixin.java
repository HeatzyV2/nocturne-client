package dev.nocturne.client.mixin;

import dev.nocturne.client.config.NocturneClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class SwingSpeedLivingEntityMixin {
   @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
   private void nocturne$adjustSwingSpeed(CallbackInfoReturnable<Integer> cir) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && (Object)this == mc.player) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (cfg.isSwingSpeedEnabled()) {
            float speed = Mth.clamp(cfg.getSwingSpeedMultiplier(), 0.08F, 2.5F);
            int base = Math.max(1, (Integer)cir.getReturnValue());
            int adjusted = Math.max(1, Math.min(90, Math.round(base / speed)));
            cir.setReturnValue(adjusted);
         }
      }
   }
}
