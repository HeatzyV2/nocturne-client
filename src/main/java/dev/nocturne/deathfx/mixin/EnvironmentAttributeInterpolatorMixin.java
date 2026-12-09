package dev.nocturne.deathfx.mixin;

import dev.nocturne.deathfx.render.environment.RubyEnvironmentController;
import dev.nocturne.client.sky.CustomSkyController;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeProbe.class)
public abstract class EnvironmentAttributeInterpolatorMixin {
   @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
   private void moonDeath$applyRubyEnvironment(EnvironmentAttribute<?> attribute, float tickProgress, CallbackInfoReturnable<Object> cir) {
      Object base = cir.getReturnValue();
      Object withSky = CustomSkyController.getInstance().modifyAttribute(attribute, base);
      Object modified = RubyEnvironmentController.getInstance().modifyAttribute(attribute, withSky);
      if (modified != base) {
         cir.setReturnValue(modified);
      }
   }
}
