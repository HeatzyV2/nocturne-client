package dev.nocturne.client.mixin;

import dev.nocturne.client.emote.EmoteManager;
import dev.nocturne.client.emote.EmoteType;
import dev.nocturne.client.gui.SkinViewerPoseState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class EmotePlayerModelMixin extends HumanoidModel<AvatarRenderState> {
   protected EmotePlayerModelMixin(ModelPart root) {
      super(root);
   }

   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
   private void nocturne$applyEmotePose(AvatarRenderState state, CallbackInfo ci) {
      if (state != null) {
         if (SkinViewerPoseState.renderingGuiPlayer) {
            EmoteType prev = SkinViewerPoseState.activeGuiEmote;
            if (prev != null && prev != EmoteType.NONE) {
               float t = (float)(System.nanoTime() * 1.0E-9);
               if (prev == EmoteType.MOTORCYCLE) {
                  this.body.xRot = -0.1F;
                  this.rightArm.xRot = -1.68F;
                  this.rightArm.yRot = -0.22F;
                  this.leftArm.xRot = -1.68F;
                  this.leftArm.yRot = 0.22F;
                  this.rightLeg.xRot = -0.82F;
                  this.leftLeg.xRot = -0.82F;
                  return;
               }

               if (prev == EmoteType.WHEELCHAIR) {
                  float push = (float)Math.sin(t * 4.5F) * 0.35F;
                  this.rightArm.xRot = -0.35F + push;
                  this.leftArm.xRot = -0.35F + push;
                  this.rightLeg.xRot = -1.32F;
                  this.leftLeg.xRot = -1.32F;
                  return;
               }

               if (prev == EmoteType.ELECTRIC_SCOOTER) {
                  this.body.xRot = 0.1F;
                  this.rightArm.xRot = -1.16F;
                  this.leftArm.xRot = -1.16F;
                  this.rightLeg.xRot = -0.2F;
                  this.leftLeg.xRot = 0.18F;
                  return;
               }

               if (prev == EmoteType.CASH_THRONE) {
                  this.body.xRot = -0.1F;
                  this.rightArm.xRot = -0.58F;
                  this.rightArm.zRot = 0.26F;
                  this.leftArm.xRot = -0.58F;
                  this.leftArm.zRot = -0.26F;
                  this.rightLeg.xRot = -1.3F;
                  this.leftLeg.xRot = -1.3F;
                  return;
               }

               if (prev == EmoteType.RUSSIAN_ROULETTE) {
                  this.rightArm.xRot = -1.62F;
                  this.rightArm.yRot = -0.52F;
                  this.rightArm.zRot = -0.22F;
                  this.leftArm.xRot = -0.35F;
                  return;
               }
            }

            float bounce = SkinViewerPoseState.clickBounce();
            float idleWave = (float)Math.sin(System.nanoTime() * 2.2E-9) * 0.05F;
            this.leftArm.xRot = SkinViewerPoseState.armPitch - bounce + idleWave;
            this.leftArm.yRot = SkinViewerPoseState.armYaw;
            this.leftArm.zRot = SkinViewerPoseState.armRoll - bounce * 0.35F;
            this.rightArm.xRot = -0.12F - idleWave * 0.6F;
            this.rightArm.zRot = 0.08F;
         } else {
            EmoteManager.PlayerEmoteState st = EmoteManager.getInstance().getStateByEntityId(state.id);
            if (st != null && st.type != EmoteType.NONE) {
               float wheelieRad = (float)Math.toRadians(st.wheelieDeg);
               float leanBackZ = -wheelieRad * 2.4F;
               if (st.type == EmoteType.MOTORCYCLE) {
                  this.body.xRot = -0.1F - wheelieRad * 0.45F;
                  this.body.y = 3.2F;
                  this.body.z = leanBackZ;
                  this.head.y = 3.2F;
                  this.head.z = leanBackZ - wheelieRad * 1.1F;
                  this.head.xRot += wheelieRad * 0.28F;
                  this.rightArm.xRot = -1.68F - wheelieRad * 0.55F;
                  this.rightArm.yRot = -0.22F;
                  this.rightArm.zRot = 0.16F;
                  this.rightArm.y = 4.6F;
                  this.rightArm.z = leanBackZ;
                  this.leftArm.xRot = -1.68F - wheelieRad * 0.55F;
                  this.leftArm.yRot = 0.22F;
                  this.leftArm.zRot = -0.16F;
                  this.leftArm.y = 4.6F;
                  this.leftArm.z = leanBackZ;
                  this.rightLeg.xRot = -0.82F - wheelieRad * 0.55F;
                  this.rightLeg.yRot = 0.26F;
                  this.rightLeg.zRot = 0.08F;
                  this.rightLeg.y = 14.0F;
                  this.rightLeg.z = leanBackZ * 0.55F;
                  this.leftLeg.xRot = -0.82F - wheelieRad * 0.55F;
                  this.leftLeg.yRot = -0.26F;
                  this.leftLeg.zRot = -0.08F;
                  this.leftLeg.y = 14.0F;
                  this.leftLeg.z = leanBackZ * 0.55F;
               } else if (st.type == EmoteType.WHEELCHAIR) {
                  float push = (float)Math.sin(st.wheelAngleRad) * 0.42F;
                  this.body.xRot = 0.04F - wheelieRad * 0.45F;
                  this.body.y = 3.6F;
                  this.body.z = leanBackZ;
                  this.head.y = 3.6F;
                  this.head.z = leanBackZ - wheelieRad * 1.0F;
                  this.head.xRot += wheelieRad * 0.25F;
                  this.rightArm.xRot = -0.35F + push - wheelieRad * 0.25F;
                  this.rightArm.yRot = -0.12F;
                  this.rightArm.zRot = 0.24F;
                  this.rightArm.y = 5.0F;
                  this.rightArm.z = leanBackZ;
                  this.leftArm.xRot = -0.35F + push - wheelieRad * 0.25F;
                  this.leftArm.yRot = 0.12F;
                  this.leftArm.zRot = -0.24F;
                  this.leftArm.y = 5.0F;
                  this.leftArm.z = leanBackZ;
                  this.rightLeg.xRot = -1.32F - wheelieRad * 0.55F;
                  this.rightLeg.yRot = 0.08F;
                  this.rightLeg.y = 14.2F;
                  this.rightLeg.z = leanBackZ * 0.55F;
                  this.leftLeg.xRot = -1.32F - wheelieRad * 0.55F;
                  this.leftLeg.yRot = -0.08F;
                  this.leftLeg.y = 14.2F;
                  this.leftLeg.z = leanBackZ * 0.55F;
               } else if (st.type == EmoteType.ELECTRIC_SCOOTER) {
                  this.body.xRot = 0.1F - wheelieRad * 0.45F;
                  this.body.y = -1.6F;
                  this.body.z = leanBackZ;
                  this.head.y = -1.6F;
                  this.head.z = leanBackZ - wheelieRad * 1.0F;
                  this.head.xRot += wheelieRad * 0.25F;
                  this.rightArm.xRot = -1.16F - wheelieRad * 0.55F;
                  this.rightArm.yRot = -0.14F;
                  this.rightArm.zRot = 0.06F;
                  this.rightArm.y = 0.4F;
                  this.rightArm.z = leanBackZ;
                  this.leftArm.xRot = -1.16F - wheelieRad * 0.55F;
                  this.leftArm.yRot = 0.14F;
                  this.leftArm.zRot = -0.06F;
                  this.leftArm.y = 0.4F;
                  this.leftArm.z = leanBackZ;
                  this.rightLeg.xRot = -0.2F - wheelieRad * 0.35F;
                  this.rightLeg.yRot = 0.06F;
                  this.rightLeg.y = 10.4F;
                  this.rightLeg.z = leanBackZ * 0.45F;
                  this.leftLeg.xRot = 0.18F - wheelieRad * 0.25F;
                  this.leftLeg.yRot = -0.06F;
                  this.leftLeg.y = 10.4F;
                  this.leftLeg.z = leanBackZ * 0.45F;
               } else if (st.type == EmoteType.CASH_THRONE) {
                  this.body.xRot = -0.1F;
                  this.body.y = 3.5F;
                  this.head.y = 3.5F;
                  this.rightArm.xRot = -0.58F;
                  this.rightArm.yRot = -0.18F;
                  this.rightArm.zRot = 0.26F;
                  this.rightArm.y = 5.0F;
                  this.leftArm.xRot = -0.64F;
                  this.leftArm.yRot = 0.18F;
                  this.leftArm.zRot = -0.26F;
                  this.leftArm.y = 5.0F;
                  this.rightLeg.xRot = -1.42F;
                  this.rightLeg.yRot = 0.24F;
                  this.rightLeg.zRot = 0.05F;
                  this.rightLeg.y = 14.2F;
                  this.leftLeg.xRot = -1.28F;
                  this.leftLeg.yRot = -0.18F;
                  this.leftLeg.zRot = -0.04F;
                  this.leftLeg.y = 14.2F;
               } else if (st.type == EmoteType.RUSSIAN_ROULETTE) {
                  float sec = (float)(System.currentTimeMillis() - st.startedAtMs) / 1000.0F;
                  if (sec < 1.3F) {
                     float loadBob = (float)Math.sin(sec * 5.2F) * 0.14F;
                     this.rightArm.xRot = -1.14F;
                     this.rightArm.yRot = 0.34F;
                     this.rightArm.zRot = -0.1F;
                     this.leftArm.xRot = -1.18F + loadBob;
                     this.leftArm.yRot = -0.48F;
                     this.leftArm.zRot = 0.14F;
                     this.head.xRot = 0.28F;
                  } else if (sec < 2.9F) {
                     float spinFlick = sec < 2.5F ? (float)Math.sin(sec * 18.0F) * 0.1F : 0.0F;
                     float snapFlick = sec >= 2.52F && sec < 2.75F ? (float)Math.sin((sec - 2.52F) / 0.23F * Math.PI) * 0.35F : 0.0F;
                     this.rightArm.xRot = -1.12F;
                     this.rightArm.yRot = 0.32F;
                     this.rightArm.zRot = -0.1F - snapFlick;
                     this.leftArm.xRot = -1.14F + spinFlick;
                     this.leftArm.yRot = -0.44F;
                     this.head.xRot = 0.22F;
                  } else if (sec < 4.05F) {
                     float t = Mth.clamp((sec - 2.9F) / 0.55F, 0.0F, 1.0F);
                     this.rightArm.xRot = Mth.lerp(t, -1.12F, -1.58F);
                     this.rightArm.yRot = Mth.lerp(t, 0.32F, -0.42F);
                     this.rightArm.zRot = Mth.lerp(t, -0.1F, -0.58F);
                     this.leftArm.xRot = Mth.lerp(t, -1.14F, -0.15F);
                     this.leftArm.yRot = Mth.lerp(t, -0.44F, 0.0F);
                     this.head.zRot = Mth.lerp(t, 0.0F, -0.1F);
                  } else {
                     float after = sec - 4.05F;
                     if (st.rouletteBang) {
                        float sway = (float)Math.sin(after * 5.2F) * 0.16F;
                        this.head.xRot = 0.24F + (float)Math.sin(after * 3.5F) * 0.08F;
                        this.head.zRot = 0.3F + sway;
                        this.body.zRot = sway * 0.35F;
                        this.leftArm.xRot = -2.18F;
                        this.leftArm.yRot = -0.52F;
                        this.leftArm.zRot = 0.42F;
                        this.rightArm.xRot = -0.25F;
                        this.rightArm.zRot = 0.18F;
                     } else {
                        float lower = Mth.clamp(after / 0.6F, 0.0F, 1.0F);
                        this.rightArm.xRot = Mth.lerp(lower, -1.78F, -0.35F);
                        this.rightArm.yRot = Mth.lerp(lower, 0.22F, 0.0F);
                        this.rightArm.zRot = Mth.lerp(lower, 0.82F, 0.0F);
                        this.head.yRot = (float)Math.sin(after * 6.5F) * 0.22F * (1.0F - Mth.clamp(after / 1.8F, 0.0F, 1.0F));
                     }
                  }
               }
            }
         }
      }
   }
}
