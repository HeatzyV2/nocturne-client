package dev.nocturne.client.knife;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.config.NocturneClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

public final class CustomKnifeController {
   private static final CustomKnifeController INSTANCE = new CustomKnifeController();
   private static final SoundEvent SFX_DEPLOY = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", "knife.deploy"));
   private static final SoundEvent SFX_SLASH = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", "knife.slash"));
   private static final SoundEvent SFX_INSPECT = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", "knife.inspect"));
   private static final SoundEvent SFX_FLIP = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", "knife.flip"));
   private String currentAnim = "idle";
   private long animStartNanos = System.nanoTime();
   private int lastSelectedSlot = -1;
   private boolean wasSwinging = false;
   private boolean inspectKeyWasDown = false;
   private int slashCycle = 0;

   private CustomKnifeController() {
   }

   public static CustomKnifeController getInstance() {
      return INSTANCE;
   }

   public static boolean isSword(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.is(ItemTags.SWORDS);
   }

   public void triggerInspect(Minecraft mc) {
      this.currentAnim = "inspect";
      this.animStartNanos = System.nanoTime();
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (cfg.isCustomKnifeSfxEnabled() && mc != null && mc.player != null) {
         KnifeType k = cfg.getCustomKnifeType();
         boolean isFlip = k == KnifeType.BUTTERFLY
            || k == KnifeType.BUTTERFLY_EMERALD
            || k == KnifeType.BUTTERFLY_RUBY
            || k == KnifeType.BUTTERFLY_SAPPHIRE
            || k == KnifeType.BUTTERFLY_MARBLE_FADE
            || k == KnifeType.NOCTURNE_VOID_BALISONG
            || k == KnifeType.FLIP;
         mc.player.playSound(isFlip ? SFX_FLIP : SFX_INSPECT, 0.72F, 1.0F);
      }
   }

   public void tick(Minecraft mc) {
      if (mc != null && mc.player != null && mc.level != null) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (!cfg.isCustomKnifeEnabled()) {
            this.inspectKeyWasDown = false;
         } else {
            ItemStack main = mc.player.getMainHandItem();
            boolean holdingSword = isSword(main);
            int slot = mc.player.getInventory().getSelectedSlot();
            if (holdingSword && slot != this.lastSelectedSlot) {
               this.currentAnim = "draw";
               this.animStartNanos = System.nanoTime();
               if (cfg.isCustomKnifeSfxEnabled()) {
                  mc.player.playSound(SFX_DEPLOY, 0.7F, 1.0F);
               }
            }

            this.lastSelectedSlot = slot;
            boolean swinging = holdingSword && mc.player.swinging && mc.player.swingTime <= 1;
            if (swinging && !this.wasSwinging) {
               this.slashCycle = (this.slashCycle + 1) % 2;
               this.currentAnim = this.slashCycle == 0 ? "melee_1" : "melee_2";
               this.animStartNanos = System.nanoTime();
               if (cfg.isCustomKnifeSfxEnabled()) {
                  mc.player.playSound(SFX_SLASH, 0.65F, 0.96F + this.slashCycle * 0.08F);
               }
            }

            this.wasSwinging = swinging;
            if (holdingSword && mc.screen == null) {
               int keyCode = cfg.getCustomKnifeInspectKey();
               boolean down = keyCode > 0 && InputConstants.isKeyDown(mc.getWindow(), keyCode);
               if (down && !this.inspectKeyWasDown) {
                  this.triggerInspect(mc);
               }

               this.inspectKeyWasDown = down;
            } else {
               this.inspectKeyWasDown = false;
            }
         }
      }
   }

   public boolean tryRenderFirstPersonKnife(
      AbstractClientPlayer player, InteractionHand hand, ItemStack item, PoseStack matrices, SubmitNodeCollector queue, int light
   ) {
      if (hand == InteractionHand.MAIN_HAND && isSword(item)) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (!cfg.isCustomKnifeEnabled()) {
            return false;
         }

         KnifeType type = cfg.getCustomKnifeType();
         BedrockKnifeModel model = BedrockKnifeModel.get(type);
         float elapsed = (float)(System.nanoTime() - this.animStartNanos) / 1.0E9F;
         float clipLen = model.getClipLength(this.currentAnim);
         if (!"idle".equals(this.currentAnim) && elapsed >= clipLen) {
            this.currentAnim = "idle";
            this.animStartNanos = System.nanoTime();
            elapsed = 0.0F;
         }

         float finalScale = cfg.isViewmodelEnabled() ? cfg.getViewmodelScale() : 1.0F;
         matrices.pushPose();
         if (cfg.isViewmodelEnabled()) {
            float side = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            matrices.translate(cfg.getViewmodelX() * side, cfg.getViewmodelY(), cfg.getViewmodelZ());
         }

         if (Math.abs(finalScale - 1.0F) > 0.005F) {
            matrices.scale(finalScale, finalScale, finalScale);
         }

         float breathSec = (float)(System.nanoTime() % 60000000000L) / 1.0E9F;
         model.renderFirstPersonRig(player, matrices, queue, light, this.currentAnim, elapsed, breathSec);
         matrices.popPose();
         return true;
      } else {
         return false;
      }
   }
}
