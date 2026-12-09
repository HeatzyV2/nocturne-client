package dev.nocturne.tags.mixin;

import dev.nocturne.tags.config.NocturneTagsConfig;
import dev.nocturne.tags.model.CustomTag;
import dev.nocturne.tags.sync.HierarchySyncManager;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AvatarRenderer.class)
public abstract class PlayerEntityRendererMixin {
   @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true)
   private void onPlayerHasLabel(Avatar player, double squaredDistanceToCamera, CallbackInfoReturnable<Boolean> cir) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && player == client.player) {
         NocturneTagsConfig config = NocturneTagsConfig.getInstance();
         if (config.isEnabled() && config.isForceSelfThirdPersonNameTag()) {
            if (client.options.getCameraType().isFirstPerson()) {
               cir.setReturnValue(false);
            } else if (!player.isVehicle() && !HierarchySyncManager.getInstance().hasCustomServerPlaqueAbove(player)) {
               boolean notInvisible = !player.isInvisibleTo(client.player);
               cir.setReturnValue(notInvisible && squaredDistanceToCamera < 4096.0);
            } else {
               cir.setReturnValue(false);
            }
         }
      }
   }

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL")
   )
   private void attachNocturneTags(Avatar player, AvatarRenderState state, float tickDelta, CallbackInfo ci) {
      Minecraft client = Minecraft.getInstance();
      if (client != null) {
         NocturneTagsConfig config = NocturneTagsConfig.getInstance();
         if (config.isCapesEnabled()) {
            Texture capeAsset = HierarchySyncManager.getInstance().getCapeTextureAsset(player.getUUID(), player.getScoreboardName());
            if (capeAsset != null && state.skin != null) {
               state.skin = new PlayerSkin(state.skin.body(), capeAsset, capeAsset, state.skin.model(), state.skin.secure());
               state.showCape = true;
            }
         }

         if (config.isEnabled()) {
            if (player == client.player) {
               boolean hasCustomPlaque = player.isVehicle() || HierarchySyncManager.getInstance().hasCustomServerPlaqueAbove(player);
               if (!client.options.getCameraType().isFirstPerson() && !hasCustomPlaque) {
                  if (state.nameTag == null) {
                     state.nameTag = player.getDisplayName();
                  }

                  if (state.nameTagAttachment == null) {
                     state.nameTagAttachment = player.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, player.getViewYRot(tickDelta));
                  }
               }

               if (state.nameTag != null) {
                  state.nameTag = config.buildFullPlayerDisplayName(state.nameTag);
               }
            } else {
               UUID uuid = player.getUUID();
               if (uuid != null && state.nameTag != null) {
                  CustomTag factionTag = HierarchySyncManager.getInstance().getFactionTag(uuid, player.getScoreboardName());
                  if (factionTag != null) {
                     state.nameTag = config.buildDisplayNameWithTags(state.nameTag, List.of(factionTag));
                  }
               }
            }
         }
      }
   }
}
