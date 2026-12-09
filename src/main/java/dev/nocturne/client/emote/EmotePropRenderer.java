package dev.nocturne.client.emote;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class EmotePropRenderer {
   private static final EmotePropRenderer INSTANCE = new EmotePropRenderer();
   private static final Identifier SOLID_WHITE = Identifier.fromNamespaceAndPath("nocturne", "textures/emote/solid_white.png");
   private static final Identifier CASH_BUNDLE = Identifier.fromNamespaceAndPath("nocturne", "textures/emote/cash_bundle.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final float[][] CASH_PILES = new float[][]{
      {0.0F, 0.0F, 0.0F, 0.34F, 0.14F, 0.24F, 4.0F},
      {-0.46F, 0.0F, -0.1F, 0.3F, 0.15F, 0.24F, -11.0F},
      {0.48F, 0.0F, -0.06F, 0.3F, 0.15F, 0.24F, 14.0F},
      {-0.22F, 0.0F, -0.44F, 0.32F, 0.15F, 0.22F, 7.0F},
      {0.26F, 0.0F, -0.42F, 0.32F, 0.15F, 0.22F, -8.0F},
      {-0.56F, 0.0F, -0.44F, 0.28F, 0.14F, 0.22F, 16.0F},
      {0.58F, 0.0F, -0.42F, 0.28F, 0.14F, 0.22F, -15.0F},
      {-0.24F, 0.0F, 0.34F, 0.28F, 0.13F, 0.2F, -9.0F},
      {0.28F, 0.0F, 0.36F, 0.28F, 0.13F, 0.2F, 12.0F},
      {-0.86F, 0.0F, 0.18F, 0.22F, 0.1F, 0.14F, 28.0F},
      {-0.82F, 0.1F, 0.16F, 0.2F, 0.09F, 0.13F, -14.0F},
      {0.88F, 0.0F, 0.22F, 0.22F, 0.11F, 0.14F, -24.0F},
      {0.84F, 0.11F, 0.24F, 0.19F, 0.09F, 0.12F, 19.0F},
      {0.64F, 0.0F, 0.54F, 0.21F, 0.09F, 0.13F, 34.0F},
      {-0.6F, 0.0F, 0.56F, 0.2F, 0.09F, 0.13F, -31.0F},
      {0.02F, 0.0F, 0.62F, 0.2F, 0.08F, 0.12F, 6.0F},
      {-0.26F, 0.14F, -0.06F, 0.3F, 0.16F, 0.24F, -5.0F},
      {0.26F, 0.14F, -0.04F, 0.3F, 0.16F, 0.24F, 8.0F},
      {0.0F, 0.14F, 0.2F, 0.3F, 0.14F, 0.2F, -4.0F},
      {-0.3F, 0.15F, -0.4F, 0.3F, 0.16F, 0.22F, 10.0F},
      {0.3F, 0.15F, -0.38F, 0.3F, 0.16F, 0.22F, -9.0F},
      {-0.18F, 0.3F, -0.04F, 0.28F, 0.15F, 0.22F, 5.0F},
      {0.2F, 0.3F, -0.02F, 0.28F, 0.15F, 0.22F, -6.0F},
      {0.0F, 0.45F, -0.02F, 0.38F, 0.11F, 0.28F, 2.0F},
      {-0.6F, 0.15F, 0.04F, 0.2F, 0.15F, 0.28F, 7.0F},
      {-0.58F, 0.3F, 0.0F, 0.2F, 0.15F, 0.26F, -9.0F},
      {-0.61F, 0.45F, 0.06F, 0.19F, 0.15F, 0.25F, 11.0F},
      {-0.58F, 0.6F, 0.02F, 0.19F, 0.14F, 0.26F, -5.0F},
      {-0.59F, 0.74F, 0.05F, 0.18F, 0.12F, 0.24F, 4.0F},
      {0.6F, 0.15F, 0.06F, 0.2F, 0.15F, 0.28F, -8.0F},
      {0.58F, 0.3F, 0.02F, 0.2F, 0.15F, 0.26F, 10.0F},
      {0.61F, 0.45F, 0.08F, 0.19F, 0.15F, 0.25F, -12.0F},
      {0.58F, 0.6F, 0.04F, 0.19F, 0.14F, 0.26F, 6.0F},
      {0.59F, 0.74F, 0.06F, 0.18F, 0.12F, 0.24F, -5.0F},
      {-0.36F, 0.31F, -0.44F, 0.26F, 0.16F, 0.2F, -7.0F},
      {0.04F, 0.31F, -0.46F, 0.26F, 0.16F, 0.2F, 5.0F},
      {0.4F, 0.31F, -0.42F, 0.26F, 0.16F, 0.2F, 11.0F},
      {-0.34F, 0.47F, -0.42F, 0.26F, 0.16F, 0.19F, 9.0F},
      {0.02F, 0.47F, -0.45F, 0.28F, 0.16F, 0.19F, -6.0F},
      {0.38F, 0.47F, -0.44F, 0.25F, 0.16F, 0.19F, -8.0F},
      {-0.32F, 0.63F, -0.45F, 0.25F, 0.17F, 0.18F, -5.0F},
      {0.06F, 0.63F, -0.43F, 0.26F, 0.17F, 0.18F, 8.0F},
      {0.36F, 0.63F, -0.46F, 0.24F, 0.17F, 0.18F, -9.0F},
      {-0.3F, 0.8F, -0.43F, 0.25F, 0.17F, 0.18F, 7.0F},
      {0.04F, 0.8F, -0.46F, 0.26F, 0.17F, 0.18F, -4.0F},
      {0.34F, 0.8F, -0.44F, 0.24F, 0.17F, 0.18F, 10.0F},
      {-0.26F, 0.97F, -0.45F, 0.24F, 0.17F, 0.17F, -8.0F},
      {0.06F, 0.97F, -0.43F, 0.25F, 0.17F, 0.17F, 6.0F},
      {0.3F, 0.97F, -0.46F, 0.23F, 0.17F, 0.17F, -7.0F},
      {-0.22F, 1.14F, -0.44F, 0.24F, 0.17F, 0.16F, 9.0F},
      {0.14F, 1.14F, -0.45F, 0.24F, 0.17F, 0.16F, -6.0F},
      {-0.16F, 1.31F, -0.45F, 0.22F, 0.16F, 0.16F, -7.0F},
      {0.16F, 1.31F, -0.43F, 0.22F, 0.16F, 0.16F, 8.0F},
      {0.0F, 1.47F, -0.44F, 0.26F, 0.15F, 0.15F, -4.0F},
      {-0.04F, 1.62F, -0.44F, 0.18F, 0.12F, 0.14F, 11.0F}
   };

   private EmotePropRenderer() {
   }

   public static EmotePropRenderer getInstance() {
      return INSTANCE;
   }

   public void renderAll(PoseStack matrices, Vec3 cameraPos, SubmitNodeCollector queue) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null) {
         EmoteManager manager = EmoteManager.getInstance();
         if (!manager.getActiveStates().isEmpty()) {
            float tickProgress = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            long now = System.currentTimeMillis();

            for (AbstractClientPlayer player : mc.level.players()) {
               EmoteManager.PlayerEmoteState st = manager.getStateByEntityId(player.getId());
               if (st == null) {
                  st = manager.getState(player.getUUID());
               }

               if (st != null
                  && st.type != EmoteType.NONE
                  && (player != mc.player || !mc.options.getCameraType().isFirstPerson() || st.type != EmoteType.CASH_THRONE)) {
                  double px = Mth.lerp(tickProgress, player.xOld, player.getX());
                  double py = Mth.lerp(tickProgress, player.yOld, player.getY());
                  double pz = Mth.lerp(tickProgress, player.zOld, player.getZ());
                  float bodyYaw = Mth.rotLerp(tickProgress, player.yBodyRotO, player.yBodyRot);
                  float popT = Mth.clamp((float)(now - st.startedAtMs) / 260.0F, 0.0F, 1.0F);
                  float popScale = easeOutBack(popT);
                  matrices.pushPose();
                  matrices.translate(px - cameraPos.x, py - cameraPos.y, pz - cameraPos.z);
                  matrices.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
                  if (st.type == EmoteType.MOTORCYCLE) {
                     matrices.scale(popScale, popScale, popScale);
                     if (st.wheelieDeg > 0.1F) {
                        matrices.translate(0.0F, 0.42F, -0.1F);
                        matrices.mulPose(Axis.XP.rotationDegrees(-st.wheelieDeg));
                        matrices.translate(0.0F, -0.42F, 0.1F);
                     }

                     renderChopper80s(matrices, queue, st);
                  } else if (st.type == EmoteType.WHEELCHAIR) {
                     matrices.scale(popScale, popScale, popScale);
                     if (st.wheelieDeg > 0.1F) {
                        matrices.translate(0.0F, 0.36F, -0.08F);
                        matrices.mulPose(Axis.XP.rotationDegrees(-st.wheelieDeg * 0.85F));
                        matrices.translate(0.0F, -0.36F, 0.08F);
                     }

                     renderWheelchair(matrices, queue, st);
                  } else if (st.type == EmoteType.ELECTRIC_SCOOTER) {
                     matrices.scale(popScale, popScale, popScale);
                     if (st.wheelieDeg > 0.1F) {
                        matrices.translate(0.0F, 0.16F, -0.04F);
                        matrices.mulPose(Axis.XP.rotationDegrees(-st.wheelieDeg * 0.9F));
                        matrices.translate(0.0F, -0.16F, 0.04F);
                     }

                     renderElectricScooter(matrices, queue, st);
                  } else if (st.type == EmoteType.CASH_THRONE) {
                     matrices.scale(popScale, popScale, popScale);
                     renderCashThrone(matrices, queue);
                  } else if (st.type == EmoteType.RUSSIAN_ROULETTE) {
                     renderRussianRoulette(matrices, queue, st, now);
                  }

                  matrices.popPose();
               }
            }
         }
      }
   }

   public void renderGuiProp(EmoteType type, boolean propOnly, PoseStack matrices, SubmitNodeCollector queue) {
      if (type != null && type != EmoteType.NONE) {
         long now = System.currentTimeMillis();
         EmoteManager.PlayerEmoteState previewState = new EmoteManager.PlayerEmoteState(new UUID(0L, 0L), type, now - 2500L, false, false);
         previewState.wheelAngleRad = (float)(now % 4500L / 4500.0 * Math.PI * 2.0);
         matrices.pushPose();
         if (propOnly) {
            float spinDeg = (float)(now % 7000L / 7000.0 * 360.0);
            matrices.translate(0.0F, 0.35F, 0.0F);
            matrices.mulPose(Axis.XP.rotationDegrees(10.0F));
            matrices.mulPose(Axis.YP.rotationDegrees(spinDeg));
            if (type == EmoteType.MOTORCYCLE) {
               matrices.scale(0.68F, 0.68F, 0.68F);
               renderChopper80s(matrices, queue, previewState);
            } else if (type == EmoteType.WHEELCHAIR) {
               matrices.scale(0.95F, 0.95F, 0.95F);
               renderWheelchair(matrices, queue, previewState);
            } else if (type == EmoteType.ELECTRIC_SCOOTER) {
               matrices.scale(0.92F, 0.92F, 0.92F);
               renderElectricScooter(matrices, queue, previewState);
            } else if (type == EmoteType.CASH_THRONE) {
               matrices.scale(0.74F, 0.74F, 0.74F);
               renderCashThrone(matrices, queue);
            } else if (type == EmoteType.RUSSIAN_ROULETTE) {
               matrices.translate(0.0F, 0.48F, 0.0F);
               matrices.scale(2.8F, 2.8F, 2.8F);
               renderStandaloneRevolverShowcase(matrices, queue, spinDeg * 3.0F);
            }
         } else if (type == EmoteType.MOTORCYCLE) {
            matrices.scale(0.74F, 0.74F, 0.74F);
            renderChopper80s(matrices, queue, previewState);
         } else if (type == EmoteType.WHEELCHAIR) {
            matrices.scale(0.88F, 0.88F, 0.88F);
            renderWheelchair(matrices, queue, previewState);
         } else if (type == EmoteType.ELECTRIC_SCOOTER) {
            matrices.scale(0.9F, 0.9F, 0.9F);
            renderElectricScooter(matrices, queue, previewState);
         } else if (type == EmoteType.CASH_THRONE) {
            matrices.scale(0.76F, 0.76F, 0.76F);
            renderCashThrone(matrices, queue);
         } else if (type == EmoteType.RUSSIAN_ROULETTE) {
            renderRussianRoulette(matrices, queue, previewState, now);
         }

         matrices.popPose();
      }
   }

   private static void renderStandaloneRevolverShowcase(PoseStack matrices, SubmitNodeCollector queue, float cylSpinDeg) {
      RenderType solidLayer = RenderTypes.entitySolid(SOLID_WHITE);
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.028F, -0.02F, -0.08F, 0.028F, 0.06F, 0.1F, -3090716);
         drawBox(entry, vc, -0.022F, 0.015F, 0.1F, 0.022F, 0.058F, 0.36F, -1906960);
         drawBox(entry, vc, -0.012F, -0.004F, 0.1F, 0.012F, 0.015F, 0.28F, -5985092);
         drawBox(entry, vc, -0.006F, 0.058F, 0.32F, 0.006F, 0.076F, 0.355F, -14670804);
         drawBox(entry, vc, -0.01F, 0.05F, -0.095F, 0.01F, 0.088F, -0.065F, -6643022);
         drawBox(entry, vc, -0.012F, -0.065F, -0.02F, 0.012F, -0.055F, 0.07F, -6643022);
         drawBox(entry, vc, -0.026F, -0.14F, -0.11F, 0.026F, -0.01F, -0.03F, -9751522);
         drawBox(entry, vc, -0.028F, -0.16F, -0.13F, 0.028F, -0.08F, -0.04F, -11262187);
      });
      matrices.pushPose();
      matrices.translate(0.0F, 0.022F, 0.02F);
      matrices.mulPose(Axis.ZP.rotationDegrees(cylSpinDeg));
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.042F, -0.042F, -0.055F, 0.042F, 0.042F, 0.055F, -5327160);
         drawBox(entry, vc, -0.045F, -0.012F, -0.045F, 0.045F, 0.012F, 0.045F, -12696494);
         drawBox(entry, vc, -0.012F, -0.045F, -0.045F, 0.012F, 0.045F, 0.045F, -12696494);
         drawBox(entry, vc, 0.014F, 0.014F, -0.062F, 0.034F, 0.034F, -0.042F, -14275);
      });
      matrices.popPose();
   }

   private static void renderChopper80s(PoseStack matrices, SubmitNodeCollector queue, EmoteManager.PlayerEmoteState st) {
      RenderType solidLayer = RenderTypes.entitySolid(SOLID_WHITE);
      float wheelDeg = (float)Math.toDegrees(st.wheelAngleRad);
      float lean = st.leanDeg;
      matrices.pushPose();
      matrices.mulPose(Axis.ZP.rotationDegrees(lean));
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.11F, 0.24F, -0.94F, 0.11F, 0.35F, -0.22F, -15460835);
         drawBox(entry, vc, -0.11F, 0.24F, 0.34F, 0.11F, 0.35F, 0.64F, -15460835);
         drawBox(entry, vc, -0.09F, 0.36F, 0.36F, 0.09F, 0.65F, 0.56F, -15065818);
         drawBox(entry, vc, -0.16F, 0.24F, -0.2F, 0.16F, 0.56F, 0.32F, -14144458);
         drawBox(entry, vc, -0.2F, 0.3F, -0.1F, 0.2F, 0.52F, 0.22F, -3617061);
         drawBox(entry, vc, -0.22F, 0.36F, -0.04F, 0.22F, 0.4F, 0.16F, -15197662);
         drawBox(entry, vc, -0.22F, 0.44F, -0.04F, 0.22F, 0.48F, 0.16F, -15197662);
         drawBox(entry, vc, -0.18F, 0.66F, 0.08F, 0.18F, 0.85F, 0.56F, -4714453);
         drawBox(entry, vc, -0.14F, 0.855F, 0.14F, 0.14F, 0.91F, 0.5F, -2548164);
         drawBox(entry, vc, -0.05F, 0.915F, 0.24F, 0.05F, 0.945F, 0.42F, -2564375);
         drawBox(entry, vc, -0.18F, 0.48F, -0.58F, 0.18F, 0.6F, 0.06F, -15132384);
         drawBox(entry, vc, -0.17F, 0.56F, -0.78F, 0.17F, 0.7F, -0.585F, -15132384);
         drawBox(entry, vc, -0.17F, 0.54F, -1.16F, 0.17F, 0.63F, -0.785F, -4714453);
         drawBox(entry, vc, -0.14F, 0.635F, -0.92F, -0.1F, 1.4F, -0.88F, -2959130);
         drawBox(entry, vc, 0.1F, 0.635F, -0.92F, 0.14F, 1.4F, -0.88F, -2959130);
         drawBox(entry, vc, -0.14F, 1.405F, -0.92F, 0.14F, 1.45F, -0.88F, -2959130);
         drawBox(entry, vc, -0.095F, 0.92F, -0.915F, 0.095F, 1.24F, -0.84F, -15066590);
         drawBox(entry, vc, 0.22F, 0.22F, -1.18F, 0.28F, 0.3F, 0.2F, -3090716);
         drawBox(entry, vc, 0.22F, 0.33F, -1.14F, 0.28F, 0.41F, 0.1F, -4669232);
         drawBox(entry, vc, -0.28F, 0.22F, -1.18F, -0.22F, 0.3F, 0.2F, -3090716);
         drawBox(entry, vc, -0.36F, 0.26F, 0.38F, -0.12F, 0.31F, 0.44F, -4011818);
         drawBox(entry, vc, 0.12F, 0.26F, 0.38F, 0.36F, 0.31F, 0.44F, -4011818);
         drawBox(entry, vc, -0.14F, 0.78F, 0.565F, 0.14F, 0.9F, 0.675F, -2959130);
         drawBox(entry, vc, -0.11F, 0.74F, 0.68F, 0.11F, 0.94F, 0.835F, -3617061);
         drawBox(entry, vc, -0.085F, 0.765F, 0.84F, 0.085F, 0.915F, 0.875F, -2346);
         drawBox(entry, vc, -0.08F, 0.56F, -1.2F, 0.08F, 0.63F, -1.165F, -57280);
         drawBox(entry, vc, -0.12F, 0.905F, 0.57F, -0.08F, 0.955F, 0.61F, -2564375);
         drawBox(entry, vc, 0.08F, 0.905F, 0.57F, 0.12F, 0.955F, 0.61F, -2564375);
         drawBox(entry, vc, -0.325F, 0.96F, 0.52F, 0.325F, 1.005F, 0.57F, -2564375);
         drawBox(entry, vc, -0.38F, 0.96F, 0.44F, -0.33F, 1.255F, 0.5F, -2564375);
         drawBox(entry, vc, 0.33F, 0.96F, 0.44F, 0.38F, 1.255F, 0.5F, -2564375);
         drawBox(entry, vc, -0.52F, 1.26F, 0.42F, -0.325F, 1.33F, 0.49F, -15461350);
         drawBox(entry, vc, 0.325F, 1.26F, 0.42F, 0.52F, 1.33F, 0.49F, -15461350);
         drawBox(entry, vc, -0.4F, 1.335F, 0.44F, -0.37F, 1.46F, 0.47F, -2564375);
         drawBox(entry, vc, 0.37F, 1.335F, 0.44F, 0.4F, 1.46F, 0.47F, -2564375);
         drawBox(entry, vc, -0.48F, 1.465F, 0.44F, -0.32F, 1.56F, 0.485F, -3617061);
         drawBox(entry, vc, -0.46F, 1.48F, 0.42F, -0.34F, 1.545F, 0.438F, -7818024);
         drawBox(entry, vc, 0.32F, 1.465F, 0.44F, 0.48F, 1.56F, 0.485F, -3617061);
         drawBox(entry, vc, 0.34F, 1.48F, 0.42F, 0.46F, 1.545F, 0.438F, -7818024);
      });
      matrices.pushPose();
      matrices.translate(0.0F, 0.58F, 0.9F);
      matrices.mulPose(Axis.XP.rotationDegrees(-40.0F));
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, 0.1F, -0.44F, -0.035F, 0.15F, 0.48F, 0.035F, -2301202);
         drawBox(entry, vc, -0.15F, -0.44F, -0.035F, -0.1F, 0.48F, 0.035F, -2301202);
      });
      matrices.popPose();
      renderWheel(matrices, queue, solidLayer, 0.0F, 0.34F, 1.18F, 0.34F, 0.075F, wheelDeg);
      renderWheel(matrices, queue, solidLayer, 0.0F, 0.31F, -0.96F, 0.31F, 0.16F, wheelDeg);
      matrices.popPose();
   }

   private static void renderWheel(
      PoseStack matrices, SubmitNodeCollector queue, RenderType layer, float cx, float cy, float cz, float radius, float halfW, float spinDeg
   ) {
      matrices.pushPose();
      matrices.translate(cx, cy, cz);
      matrices.mulPose(Axis.XP.rotationDegrees(spinDeg));
      queue.submitCustomGeometry(matrices, layer, (entry, vc) -> {
         float r = radius;
         float r7 = radius * 0.72F;
         drawBox(entry, vc, -halfW, -r, -r7, halfW, r, r7, -15460836);
         drawBox(entry, vc, -halfW, -r7, -r, halfW, r7, r, -15460836);
         float ir = radius * 0.6F;
         float rimW = halfW + 0.008F;
         drawBox(entry, vc, -rimW, -ir, -0.025F, rimW, ir, 0.025F, -2301202);
         drawBox(entry, vc, -rimW, -0.025F, -ir, rimW, 0.025F, ir, -2301202);
         drawBox(entry, vc, -(rimW + 0.01F), -0.07F, -0.07F, rimW + 0.01F, 0.07F, 0.07F, -3007430);
      });
      matrices.popPose();
   }

   private static void renderWheelchair(PoseStack matrices, SubmitNodeCollector queue, EmoteManager.PlayerEmoteState st) {
      RenderType solidLayer = RenderTypes.entitySolid(SOLID_WHITE);
      float rearWheelDeg = (float)Math.toDegrees(st.wheelAngleRad);
      float frontCasterDeg = rearWheelDeg * 2.8F;
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.35F, 0.24F, -0.32F, -0.3F, 0.56F, 0.36F, -3090716);
         drawBox(entry, vc, 0.3F, 0.24F, -0.32F, 0.35F, 0.56F, 0.36F, -3090716);
         drawBox(entry, vc, -0.32F, 0.26F, -0.1F, 0.32F, 0.32F, 0.06F, -6379848);
         drawBox(entry, vc, -0.31F, 0.5F, -0.3F, 0.31F, 0.57F, 0.3F, -15066076);
         drawBox(entry, vc, -0.27F, 0.57F, -0.26F, 0.27F, 0.6F, 0.26F, -7597530);
         drawBox(entry, vc, -0.35F, 0.56F, -0.34F, -0.3F, 1.24F, -0.29F, -3090716);
         drawBox(entry, vc, 0.3F, 0.56F, -0.34F, 0.35F, 1.24F, -0.29F, -3090716);
         drawBox(entry, vc, -0.35F, 1.19F, -0.5F, -0.3F, 1.25F, -0.32F, -15329248);
         drawBox(entry, vc, 0.3F, 1.19F, -0.5F, 0.35F, 1.25F, -0.32F, -15329248);
         drawBox(entry, vc, -0.3F, 0.6F, -0.33F, 0.3F, 1.16F, -0.27F, -15066076);
         drawBox(entry, vc, -0.38F, 0.78F, -0.3F, -0.29F, 0.85F, 0.26F, -14802902);
         drawBox(entry, vc, 0.29F, 0.78F, -0.3F, 0.38F, 0.85F, 0.26F, -14802902);
         drawBox(entry, vc, -0.35F, 0.56F, 0.2F, -0.31F, 0.78F, 0.25F, -3090716);
         drawBox(entry, vc, 0.31F, 0.56F, 0.2F, 0.35F, 0.78F, 0.25F, -3090716);
         drawBox(entry, vc, -0.33F, 0.16F, 0.34F, -0.28F, 0.54F, 0.42F, -3090716);
         drawBox(entry, vc, 0.28F, 0.16F, 0.34F, 0.33F, 0.54F, 0.42F, -3090716);
         drawBox(entry, vc, -0.3F, 0.14F, 0.38F, -0.05F, 0.18F, 0.58F, -14671316);
         drawBox(entry, vc, 0.05F, 0.14F, 0.38F, 0.3F, 0.18F, 0.58F, -14671316);
      });
      renderWheelchairRearWheel(matrices, queue, solidLayer, -0.4F, 0.36F, -0.14F, 0.36F, rearWheelDeg);
      renderWheelchairRearWheel(matrices, queue, solidLayer, 0.4F, 0.36F, -0.14F, 0.36F, rearWheelDeg);
      renderWheel(matrices, queue, solidLayer, -0.31F, 0.11F, 0.4F, 0.11F, 0.03F, frontCasterDeg);
      renderWheel(matrices, queue, solidLayer, 0.31F, 0.11F, 0.4F, 0.11F, 0.03F, frontCasterDeg);
   }

   private static void renderWheelchairRearWheel(
      PoseStack matrices, SubmitNodeCollector queue, RenderType layer, float cx, float cy, float cz, float radius, float spinDeg
   ) {
      matrices.pushPose();
      matrices.translate(cx, cy, cz);
      matrices.mulPose(Axis.XP.rotationDegrees(spinDeg));
      queue.submitCustomGeometry(matrices, layer, (entry, vc) -> {
         float r = radius;
         float r7 = radius * 0.72F;
         float hw = 0.032F;
         drawBox(entry, vc, -hw, -r, -r7, hw, r, r7, -15395042);
         drawBox(entry, vc, -hw, -r7, -r, hw, r7, r, -15395042);
         float ir = radius * 0.8F;
         float rimW = hw + 0.012F;
         drawBox(entry, vc, -rimW, -ir, -0.02F, rimW, ir, 0.02F, -2301202);
         drawBox(entry, vc, -rimW, -0.02F, -ir, rimW, 0.02F, ir, -2301202);
         drawBox(entry, vc, -(rimW + 0.01F), -0.06F, -0.06F, rimW + 0.01F, 0.06F, 0.06F, -3664848);
      });
      matrices.popPose();
   }

   private static void renderElectricScooter(PoseStack matrices, SubmitNodeCollector queue, EmoteManager.PlayerEmoteState st) {
      RenderType solidLayer = RenderTypes.entitySolid(SOLID_WHITE);
      float wheelDeg = -((float)Math.toDegrees(st.wheelAngleRad)) * 2.2F;
      float lean = st.leanDeg * 0.85F;
      matrices.pushPose();
      matrices.mulPose(Axis.ZP.rotationDegrees(lean));
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.15F, 0.11F, -0.44F, 0.15F, 0.18F, 0.44F, -15329248);
         drawBox(entry, vc, -0.13F, 0.18F, -0.4F, 0.13F, 0.195F, 0.38F, -14539472);
         drawBox(entry, vc, -0.16F, 0.125F, -0.36F, -0.145F, 0.16F, 0.34F, -55220);
         drawBox(entry, vc, 0.145F, 0.125F, -0.36F, 0.16F, 0.16F, 0.34F, -55220);
         drawBox(entry, vc, -0.08F, 0.24F, -0.6F, 0.08F, 0.3F, -0.38F, -14802904);
         drawBox(entry, vc, -0.045F, 0.25F, -0.62F, 0.045F, 0.295F, -0.59F, -57280);
         drawBox(entry, vc, -0.07F, 0.15F, 0.36F, 0.07F, 0.3F, 0.5F, -14144458);
      });
      matrices.pushPose();
      matrices.translate(0.0F, 0.24F, 0.44F);
      matrices.mulPose(Axis.XP.rotationDegrees(-12.0F));
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.036F, 0.0F, -0.036F, 0.036F, 0.96F, 0.036F, -14934490);
         drawBox(entry, vc, -0.012F, 0.08F, 0.034F, 0.012F, 0.86F, 0.044F, -55220);
         drawBox(entry, vc, -0.042F, 0.86F, 0.035F, 0.042F, 0.93F, 0.07F, -1816);
         drawBox(entry, vc, -0.055F, 0.95F, -0.045F, 0.055F, 0.995F, 0.045F, -15724008);
         drawBox(entry, vc, -0.042F, 0.992F, -0.032F, 0.042F, 1.002F, 0.032F, -12848897);
         drawBox(entry, vc, -0.34F, 0.94F, -0.025F, 0.34F, 0.99F, 0.025F, -14012872);
         drawBox(entry, vc, -0.38F, 0.935F, -0.032F, -0.22F, 0.995F, 0.032F, -15592422);
         drawBox(entry, vc, 0.22F, 0.935F, -0.032F, 0.38F, 0.995F, 0.032F, -15592422);
         drawBox(entry, vc, -0.24F, 0.94F, 0.028F, -0.14F, 0.965F, 0.055F, -1761212);
      });
      matrices.popPose();
      renderWheel(matrices, queue, solidLayer, 0.0F, 0.14F, 0.5F, 0.14F, 0.048F, wheelDeg);
      renderWheel(matrices, queue, solidLayer, 0.0F, 0.14F, -0.48F, 0.14F, 0.048F, wheelDeg);
      matrices.popPose();
   }

   private static void renderCashThrone(PoseStack matrices, SubmitNodeCollector queue) {
      RenderType cashLayer = RenderTypes.entitySolid(CASH_BUNDLE);
      RenderType solidLayer = RenderTypes.entitySolid(SOLID_WHITE);

      for (float[] b : CASH_PILES) {
         float cx = b[0];
         float y0 = b[1];
         float cz = b[2];
         float hw = b[3];
         float h = b[4];
         float hd = b[5];
         float yaw = b[6];
         matrices.pushPose();
         matrices.translate(cx, y0, cz);
         matrices.mulPose(Axis.YP.rotationDegrees(yaw));
         queue.submitCustomGeometry(matrices, cashLayer, (entry, vc) -> drawBox(entry, vc, -hw, 0.0F, -hd, hw, h, hd, -1));
         matrices.popPose();
      }

      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.38F, 0.55F, -0.24F, 0.38F, 0.64F, 0.28F, -6418136);
         drawBox(entry, vc, -0.34F, 0.64F, -0.3F, 0.34F, 1.24F, -0.22F, -7598558);
      });
   }

   private static void renderRussianRoulette(PoseStack matrices, SubmitNodeCollector queue, EmoteManager.PlayerEmoteState st, long now) {
      RenderType solidLayer = RenderTypes.entitySolid(SOLID_WHITE);
      float sec = (float)(now - st.startedAtMs) / 1000.0F;
      float cylSwing = 0.0F;
      float cylSpinDeg = 0.0F;
      float bulletProgress = -1.0F;
      float gunX;
      float gunY;
      float gunZ;
      float pitchDeg;
      float yawDeg;
      float rollDeg;
      if (sec < 1.3F) {
         gunX = -0.16F;
         gunY = 1.12F;
         gunZ = 0.52F;
         pitchDeg = -8.0F;
         yawDeg = 32.0F;
         rollDeg = -14.0F;
         cylSwing = Mth.clamp(sec / 0.28F, 0.0F, 1.0F);
         if (sec >= 0.32F && sec <= 1.22F) {
            bulletProgress = Mth.clamp((sec - 0.32F) / 0.68F, 0.0F, 1.0F);
         }
      } else if (sec < 2.9F) {
         gunX = -0.18F;
         gunY = 1.16F;
         gunZ = 0.54F;
         pitchDeg = -8.0F;
         yawDeg = 22.0F;
         rollDeg = -10.0F;
         float spinT = Mth.clamp((sec - 1.3F) / 1.22F, 0.0F, 1.0F);
         float easedSpin = 1.0F - (1.0F - spinT) * (1.0F - spinT);
         cylSpinDeg = easedSpin * 1620.0F;
         if (sec < 2.52F) {
            cylSwing = 1.0F;
         } else {
            float closeT = Mth.clamp((sec - 2.52F) / 0.16F, 0.0F, 1.0F);
            cylSwing = 1.0F - closeT;
            rollDeg = -10.0F - (float)Math.sin(closeT * Math.PI) * 28.0F;
         }
      } else if (sec < 4.05F) {
         float raiseT = easeOutCubic(Mth.clamp((sec - 2.9F) / 0.55F, 0.0F, 1.0F));
         gunX = Mth.lerp(raiseT, -0.18F, -0.52F);
         gunY = Mth.lerp(raiseT, 1.16F, 1.54F);
         gunZ = Mth.lerp(raiseT, 0.54F, 0.06F);
         pitchDeg = Mth.lerp(raiseT, -8.0F, 0.0F);
         yawDeg = Mth.lerp(raiseT, 22.0F, 90.0F);
         rollDeg = Mth.lerp(raiseT, -10.0F, 0.0F);
      } else {
         float after = sec - 4.05F;
         if (st.rouletteBang) {
            float recoil = Mth.clamp(after / 0.14F, 0.0F, 1.0F);
            float drop = easeOutCubic(Mth.clamp((after - 0.25F) / 0.5F, 0.0F, 1.0F));
            gunX = Mth.lerp(drop, -0.52F - 0.12F * recoil, -0.36F);
            gunY = Mth.lerp(drop, 1.54F + 0.1F * recoil, 0.9F);
            gunZ = Mth.lerp(drop, 0.06F, 0.16F);
            pitchDeg = Mth.lerp(drop, -24.0F * recoil, 42.0F);
            yawDeg = Mth.lerp(drop, 90.0F, 14.0F);
            rollDeg = 0.0F;
         } else {
            float lower = easeOutCubic(Mth.clamp(after / 0.65F, 0.0F, 1.0F));
            gunX = Mth.lerp(lower, -0.52F, -0.34F);
            gunY = Mth.lerp(lower, 1.54F, 0.94F);
            gunZ = Mth.lerp(lower, 0.06F, 0.22F);
            pitchDeg = Mth.lerp(lower, 0.0F, 34.0F);
            yawDeg = Mth.lerp(lower, 90.0F, 10.0F);
            rollDeg = 0.0F;
         }
      }

      matrices.pushPose();
      matrices.translate(gunX, gunY, gunZ);
      matrices.mulPose(Axis.YP.rotationDegrees(yawDeg));
      matrices.mulPose(Axis.XP.rotationDegrees(pitchDeg));
      matrices.mulPose(Axis.ZP.rotationDegrees(rollDeg));
      matrices.scale(1.32F, 1.32F, 1.32F);
      matrices.translate(0.0F, 0.08F, 0.07F);
      float fCylSwing = cylSwing;
      float fCylSpin = cylSpinDeg;
      float fBulletProg = bulletProgress;
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.028F, -0.02F, -0.08F, 0.028F, 0.06F, 0.1F, -3090716);
         drawBox(entry, vc, -0.022F, 0.015F, 0.1F, 0.022F, 0.058F, 0.36F, -1906960);
         drawBox(entry, vc, -0.012F, -0.004F, 0.1F, 0.012F, 0.015F, 0.28F, -5985092);
         drawBox(entry, vc, -0.006F, 0.058F, 0.32F, 0.006F, 0.076F, 0.355F, -14670804);
         drawBox(entry, vc, -0.01F, 0.05F, -0.095F, 0.01F, 0.088F, -0.065F, -6643022);
         drawBox(entry, vc, -0.012F, -0.065F, -0.02F, 0.012F, -0.055F, 0.07F, -6643022);
         drawBox(entry, vc, -0.026F, -0.14F, -0.11F, 0.026F, -0.01F, -0.03F, -9751522);
         drawBox(entry, vc, -0.028F, -0.16F, -0.13F, 0.028F, -0.08F, -0.04F, -11262187);
      });
      matrices.pushPose();
      matrices.translate(fCylSwing * 0.075F, 0.022F, 0.02F);
      matrices.mulPose(Axis.ZP.rotationDegrees(fCylSpin));
      queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
         drawBox(entry, vc, -0.042F, -0.042F, -0.055F, 0.042F, 0.042F, 0.055F, -5327160);
         drawBox(entry, vc, -0.045F, -0.012F, -0.045F, 0.045F, 0.012F, 0.045F, -12696494);
         drawBox(entry, vc, -0.012F, -0.045F, -0.045F, 0.012F, 0.045F, 0.045F, -12696494);
         if (fBulletProg >= 0.85F || sec >= 1.2F) {
            drawBox(entry, vc, 0.014F, 0.014F, -0.062F, 0.034F, 0.034F, -0.042F, -14275);
         }
      });
      matrices.popPose();
      if (fBulletProg >= 0.0F && fBulletProg < 0.9F) {
         float bZ = Mth.lerp(fBulletProg, -0.24F, -0.04F);
         float bX = Mth.lerp(fBulletProg, 0.14F, fCylSwing * 0.075F + 0.024F);
         queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
            drawBox(entry, vc, bX - 0.012F, 0.03F, bZ - 0.024F, bX + 0.012F, 0.054F, bZ + 0.024F, -14275);
            drawBox(entry, vc, bX - 0.01F, 0.032F, bZ + 0.024F, bX + 0.01F, 0.052F, bZ + 0.044F, -2852038);
         });
      }

      if (st.rouletteBang && sec >= 4.0F && sec <= 4.22F) {
         float flashScale = 1.0F - (sec - 4.0F) / 0.22F;
         float fs = 0.09F * flashScale;
         queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
            drawBox(entry, vc, -fs, 0.035F - fs, 0.36F, fs, 0.035F + fs, 0.36F + fs * 2.2F, -8090);
            drawBox(entry, vc, -fs * 0.6F, 0.035F - fs * 0.6F, 0.36F, fs * 0.6F, 0.035F + fs * 0.6F, 0.36F + fs * 2.8F, -1);
         });
      }

      matrices.popPose();
      if (st.rouletteBang && sec >= 4.1F) {
         float dizzyT = sec - 4.1F;
         float fade = Mth.clamp((6.35F - sec) / 0.55F, 0.0F, 1.0F);
         if (fade > 0.05F) {
            int starCount = 5;

            for (int i = 0; i < starCount; i++) {
               double angle = dizzyT * 4.2 + i * Math.PI * 2.0 / starCount;
               float sx = (float)Math.cos(angle) * 0.42F;
               float sz = (float)Math.sin(angle) * 0.42F;
               float sy = 1.98F + (float)Math.sin(dizzyT * 5.0 + i * 1.4) * 0.05F;
               float ss = 0.048F * fade;
               matrices.pushPose();
               matrices.translate(sx, sy, sz);
               matrices.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(-angle)));
               matrices.mulPose(Axis.ZP.rotationDegrees(dizzyT * 180.0F + i * 45.0F));
               queue.submitCustomGeometry(matrices, solidLayer, (entry, vc) -> {
                  drawBox(entry, vc, -ss, -ss * 0.35F, -ss * 0.35F, ss, ss * 0.35F, ss * 0.35F, -10163);
                  drawBox(entry, vc, -ss * 0.35F, -ss, -ss * 0.35F, ss * 0.35F, ss, ss * 0.35F, -10163);
               });
               matrices.popPose();
            }
         }
      }
   }

   private static void drawBox(Pose entry, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int argb) {
      int a = argb >>> 24 & 0xFF;
      int r = argb >>> 16 & 0xFF;
      int g = argb >>> 8 & 0xFF;
      int b = argb & 0xFF;
      quad(entry, vc, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0.0F, 1.0F, 0.0F, r, g, b, a);
      quad(entry, vc, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0.0F, -1.0F, 0.0F, r * 7 / 10, g * 7 / 10, b * 7 / 10, a);
      quad(entry, vc, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0.0F, 0.0F, -1.0F, r * 9 / 10, g * 9 / 10, b * 9 / 10, a);
      quad(entry, vc, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0.0F, 0.0F, 1.0F, r * 9 / 10, g * 9 / 10, b * 9 / 10, a);
      quad(entry, vc, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1.0F, 0.0F, 0.0F, r * 8 / 10, g * 8 / 10, b * 8 / 10, a);
      quad(entry, vc, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1.0F, 0.0F, 0.0F, r * 8 / 10, g * 8 / 10, b * 8 / 10, a);
   }

   private static void quad(
      Pose entry,
      VertexConsumer vc,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float nx,
      float ny,
      float nz,
      int r,
      int g,
      int b,
      int a
   ) {
      vc.addVertex(entry, x0, y0, z0)
         .setColor(r, g, b, a)
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, nx, ny, nz);
      vc.addVertex(entry, x1, y1, z1)
         .setColor(r, g, b, a)
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, nx, ny, nz);
      vc.addVertex(entry, x2, y2, z2)
         .setColor(r, g, b, a)
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, nx, ny, nz);
      vc.addVertex(entry, x3, y3, z3)
         .setColor(r, g, b, a)
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, nx, ny, nz);
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
      return 1.0F - inv * inv * inv;
   }

   private static float easeOutBack(float t) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float x = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
      return 1.0F + c3 * x * x * x + c1 * x * x;
   }
}
