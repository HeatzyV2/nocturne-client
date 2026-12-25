package dev.nocturne.client.aura;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.cosmetic.Look;
import dev.nocturne.client.cosmetic.Looks;
import dev.nocturne.client.outline.BlockOutlineParticleRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class AuraRenderer {
   private static final Identifier TEX_ORB = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_orb.png");
   private static final Identifier TEX_GALAXY = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_galaxy_disc.png");
   private static final Identifier TEX_STAR = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_star.png");
   private static final Identifier TEX_NEBULA = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_nebula.png");
   private static final Identifier TEX_HOLO_WING = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_holo_wing.png");
   private static final Identifier TEX_PETAL = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_petal.png");
   private static final Identifier TEX_SPARK = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_spark.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final double MAX_RENDER_DIST_SQ = 4096.0;
   private static boolean registered = false;
   /** Colour of the aura being drawn: yours, or the one another Nocturne player chose. Render thread only. */
   private static AuraColor drawnColor = AuraColor.CRIMSON;

   private AuraRenderer() {
   }

   public static void register() {
      if (!registered) {
         registered = true;
         WorldRenderEvents.AFTER_ENTITIES.register(AuraRenderer::render);
      }
   }

   private static void render(WorldRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (!dev.nocturne.client.core.PerformanceMode.active() && mc != null && mc.level != null && mc.player != null) {
         PoseStack matrices = ctx.matrices();
         MultiBufferSource consumers = ctx.consumers();
         if (matrices != null && consumers != null) {
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 camPos = camera.position();
            float yawRad = (float)Math.toRadians(camera.yRot());
            float pitchRad = (float)Math.toRadians(camera.xRot());
            Vector3f right = new Vector3f((float)(-Math.cos(yawRad)), 0.0F, (float)(-Math.sin(yawRad)));
            Vector3f up = new Vector3f(
               (float)(-Math.sin(yawRad) * Math.sin(pitchRad)), (float)Math.cos(pitchRad), (float)(Math.cos(yawRad) * Math.sin(pitchRad))
            );
            Matrix4f mat = matrices.last().pose();
            double timeSec = System.nanoTime() * 1.0E-9;
            BlockOutlineParticleRenderer.render(consumers, mat, camPos, right, up, timeSec);
            NocturneClientConfig cfg = NocturneClientConfig.getInstance();
            {
               boolean firstPerson = mc.options.getCameraType().isFirstPerson();
               float tickProgress = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
               AuraTargetMode targetMode = cfg.getAuraTargetMode();

               for (AbstractClientPlayer player : mc.level.players()) {
                  if (player != null && player.isAlive() && !player.isSpectator() && !player.isInvisible()) {
                     boolean isSelf = player == mc.player;
                     Look look = isSelf ? null : Looks.of(player);
                     boolean theirs = look != null && look.aura() != null;
                     AuraStyle style = theirs ? AuraStyle.fromId(look.aura()) : cfg.getAuraStyle();
                     drawnColor = theirs ? AuraColor.fromId(look.auraColor()) : cfg.getAuraColor();
                     if ((theirs || cfg.isAuraEnabled() && (isSelf ? targetMode.includesSelf() : targetMode.includesOthers()))
                        && (!isSelf || !firstPerson || cfg.isAuraShowInFirstPerson())) {
                        double px = Mth.lerp(tickProgress, player.xOld, player.getX());
                        double py = Mth.lerp(tickProgress, player.yOld, player.getY());
                        double pz = Mth.lerp(tickProgress, player.zOld, player.getZ());
                        float bodyYawDeg = Mth.rotLerp(tickProgress, player.yBodyRotO, player.yBodyRot);
                        double dx = px - camPos.x;
                        double dy = py + 1.0 - camPos.y;
                        double dz = pz - camPos.z;
                        double distSq = dx * dx + dy * dy + dz * dz;
                        if (!(distSq > 4096.0)) {
                           float distFade = 1.0F;
                           if (distSq > 2304.0) {
                              float d = (float)Math.sqrt(distSq);
                              distFade = Mth.clamp(1.0F - (d - 48.0F) / 16.0F, 0.0F, 1.0F);
                           }

                           if (!(distFade <= 0.02F)) {
                              boolean selfFp = isSelf && firstPerson;
                              double seed = player.getId() * 0.73;
                              switch (style) {
                                 case GLOWING_ORBS:
                                    renderGlowingOrbs(consumers, mat, camPos, right, up, px, py, pz, player.getBbHeight(), seed, timeSec, distFade, selfFp, cfg);
                                    break;
                                 case GALAXY_VORTEX:
                                    renderGalaxyVortex(
                                       consumers, mat, camPos, right, up, px, py, pz, player.getBbHeight(), seed, timeSec, distFade, selfFp, cfg
                                    );
                                    break;
                                 case HOLO_WINGS:
                                    renderHoloWings(
                                       consumers, mat, camPos, right, up, px, py, pz, player.getBbHeight(), bodyYawDeg, seed, timeSec, distFade, selfFp, cfg
                                    );
                                    break;
                                 case LUMINOUS_HALO:
                                    renderLuminousHalo(
                                       consumers, mat, camPos, right, up, px, py, pz, player.getBbHeight(), seed, timeSec, distFade, selfFp, cfg
                                    );
                                    break;
                                 case CELESTIAL_RIBBON:
                                    renderCelestialRibbon(
                                       consumers, mat, camPos, right, up, px, py, pz, player.getBbHeight(), seed, timeSec, distFade, selfFp, cfg
                                    );
                                    break;
                                 case SAKURA_SLASH:
                                    renderSakuraSlash(consumers, mat, camPos, right, up, px, py, pz, player.getBbHeight(), seed, timeSec, distFade, selfFp, cfg);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void renderGlowingOrbs(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double px,
      double py,
      double pz,
      float playerHeight,
      double seed,
      double timeSec,
      float distFade,
      boolean selfFp,
      NocturneClientConfig cfg
   ) {
      VertexConsumer vc = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));
      int count = cfg.getAuraOrbCount();
      double baseRadius = cfg.getAuraOrbitRadius();
      double speed = cfg.getAuraOrbitSpeed();
      float sizeMul = cfg.getAuraOrbSize();
      AuraColor auraColor = drawnColor;
      double bodyCenterY = py + playerHeight * 0.5;
      double halfBodyH = playerHeight * 0.48;

      for (int i = 0; i < count; i++) {
         float fraction = (float)i / count;
         double tiltAngle = 0.42 + i % 4 * 0.24;
         double axisAzimuth = fraction * Math.PI * 2.0 + timeSec * (0.28 * speed) * (i % 2 == 0 ? 1.0 : -1.0);
         double orbSpeed = speed * (1.35 + i % 3 * 0.22) * (i % 2 == 0 ? 1.0 : -1.0);
         double phase = fraction * Math.PI * 2.0 + seed * (1.0 + i * 0.37);
         double verticalSpan = halfBodyH * (0.68 + 0.32 * Math.sin(i * 1.9 + 0.6));
         double r = baseRadius * (0.82 + 0.26 * Math.sin(timeSec * 1.2 + i * 1.5));
         int rgb = auraColor.resolveRgb(cfg, timeSec, fraction);
         int cr = rgb >> 16 & 0xFF;
         int cg = rgb >> 8 & 0xFF;
         int cb = rgb & 0xFF;
         float pulse = 0.86F + 0.14F * (float)Math.sin(timeSec * 3.8 + i * 1.3);
         float coreSize = 0.105F * sizeMul * pulse;
         float haloSize = 0.24F * sizeMul * pulse;
         double theta = timeSec * orbSpeed + phase;
         double[] pos = evalMultiAxisOrbit(px, bodyCenterY, pz, r, verticalSpan, tiltAngle, axisAzimuth, theta);
         emitBillboard(vc, mat, camPos, right, up, pos[0], pos[1], pos[2], haloSize, haloSize, 0.0F, cr, cg, cb, Math.round(130.0F * distFade * pulse), selfFp);
         emitBillboard(
            vc, mat, camPos, right, up, pos[0], pos[1], pos[2], coreSize * 1.35F, coreSize * 1.35F, 0.0F, cr, cg, cb, Math.round(235.0F * distFade), selfFp
         );
         emitBillboard(
            vc,
            mat,
            camPos,
            right,
            up,
            pos[0],
            pos[1],
            pos[2],
            coreSize * 0.68F,
            coreSize * 0.68F,
            0.0F,
            Math.min(255, (cr + 510) / 3),
            Math.min(255, (cg + 510) / 3),
            Math.min(255, (cb + 510) / 3),
            Math.round(252.0F * distFade),
            selfFp
         );
         int trailSteps = 8;

         for (int t = 1; t <= trailSteps; t++) {
            double lag = t * 0.085 * Math.signum(orbSpeed);
            double[] tPos = evalMultiAxisOrbit(px, bodyCenterY, pz, r, verticalSpan, tiltAngle, axisAzimuth, theta - lag);
            float f = 1.0F - (float)t / (trailSteps + 1);
            float tSize = coreSize * (0.9F * f);
            emitBillboard(vc, mat, camPos, right, up, tPos[0], tPos[1], tPos[2], tSize, tSize, 0.0F, cr, cg, cb, Math.round(175.0F * f * f * distFade), selfFp);
         }
      }
   }

   private static void renderGalaxyVortex(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double px,
      double py,
      double pz,
      float playerHeight,
      double seed,
      double timeSec,
      float distFade,
      boolean selfFp,
      NocturneClientConfig cfg
   ) {
      double baseRadius = cfg.getAuraOrbitRadius();
      double speed = cfg.getAuraOrbitSpeed();
      float sizeMul = cfg.getAuraOrbSize();
      AuraColor auraColor = drawnColor;
      int baseRgb = auraColor.resolveRgb(cfg, timeSec, 0.0F);
      int br = baseRgb >> 16 & 0xFF;
      int bg = baseRgb >> 8 & 0xFF;
      int bb = baseRgb & 0xFF;
      VertexConsumer vcGalaxy = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_GALAXY));
      double discR = baseRadius * 1.48;
      emitHorizontalDisc(vcGalaxy, mat, camPos, px, py + 0.05, pz, discR, timeSec * speed * 0.85 + seed, br, bg, bb, Math.round(215.0F * distFade));
      emitHorizontalDisc(
         vcGalaxy,
         mat,
         camPos,
         px,
         py + 0.075,
         pz,
         discR * 0.68,
         -timeSec * speed * 1.35 + seed,
         Math.min(255, (br + 170) / 2),
         Math.min(255, (bg + 110) / 2),
         255,
         Math.round(175.0F * distFade)
      );
      VertexConsumer vcNebula = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_NEBULA));
      int clouds = 10;

      for (int i = 0; i < clouds; i++) {
         float frac = (float)i / clouds;
         double cyc = (timeSec * speed * 0.22 + frac) % 1.0;
         double r = baseRadius * (0.72 + 0.4 * Math.sin(cyc * Math.PI));
         double ang = timeSec * speed * 0.7 + frac * Math.PI * 2.0 + cyc * 2.2 + seed;
         double nx = px + Math.cos(ang) * r;
         double ny = py + 0.12 + cyc * (playerHeight + 0.25);
         double nz = pz + Math.sin(ang) * r;
         float env = (float)Math.sin(cyc * Math.PI);
         int rgb = auraColor.resolveRgb(cfg, timeSec, frac * 0.7F);
         float sz = (0.28F + 0.14F * (i % 3)) * sizeMul * env;
         emitBillboard(
            vcNebula,
            mat,
            camPos,
            right,
            up,
            nx,
            ny,
            nz,
            sz,
            sz,
            (float)(timeSec * 0.5 + i),
            rgb >> 16 & 0xFF,
            rgb >> 8 & 0xFF,
            rgb & 0xFF,
            Math.round(92.0F * env * distFade),
            selfFp
         );
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));
      int starCount = 22;

      for (int i = 0; i < starCount; i++) {
         float frac = (float)i / starCount;
         double cyc = (timeSec * speed * 0.3 + frac * 1.37) % 1.0;
         double r = baseRadius * (1.08 - 0.32 * Math.sin(cyc * Math.PI));
         double ang = -timeSec * speed * 1.15 + frac * Math.PI * 6.0 + cyc * 3.8 + seed;
         double sx = px + Math.cos(ang) * r;
         double sy = py + 0.1 + cyc * (playerHeight + 0.52);
         double sz = pz + Math.sin(ang) * r;
         float env = (float)Math.sin(cyc * Math.PI);
         float twinkle = 0.55F + 0.45F * (float)Math.sin(timeSec * 6.5 + i * 2.4);
         int rgb = auraColor.resolveRgb(cfg, timeSec, frac);
         float starSz = (0.095F + i % 3 * 0.045F) * sizeMul * twinkle * env;
         emitBillboard(
            vcStar,
            mat,
            camPos,
            right,
            up,
            sx,
            sy,
            sz,
            starSz,
            starSz,
            (float)(timeSec * 0.8 + i),
            rgb >> 16 & 0xFF,
            rgb >> 8 & 0xFF,
            rgb & 0xFF,
            Math.round(235.0F * env * distFade),
            selfFp
         );
         emitBillboard(
            vcStar,
            mat,
            camPos,
            right,
            up,
            sx,
            sy,
            sz,
            starSz * 0.52F,
            starSz * 0.52F,
            (float)(timeSec * 0.8 + i),
            255,
            255,
            255,
            Math.round(245.0F * env * twinkle * distFade),
            selfFp
         );
      }
   }

   private static void renderHoloWings(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double px,
      double py,
      double pz,
      float playerHeight,
      float bodyYawDeg,
      double seed,
      double timeSec,
      float distFade,
      boolean selfFp,
      NocturneClientConfig cfg
   ) {
      double speed = cfg.getAuraOrbitSpeed();
      float sizeMul = cfg.getAuraOrbSize();
      double wingScale = cfg.getAuraOrbitRadius() / 0.95 * sizeMul;
      AuraColor auraColor = drawnColor;
      int rgb = auraColor.resolveRgb(cfg, timeSec, 0.0F);
      int cr = rgb >> 16 & 0xFF;
      int cg = rgb >> 8 & 0xFF;
      int cb = rgb & 0xFF;
      double yawRad = Math.toRadians(bodyYawDeg);
      double backX = Math.sin(yawRad);
      double backZ = -Math.cos(yawRad);
      double sideX = Math.cos(yawRad);
      double sideZ = Math.sin(yawRad);
      double shoulderY = py + playerHeight * 0.66;
      double rootX = px + backX * 0.22;
      double rootZ = pz + backZ * 0.22;
      double flapRad = 0.28 + Math.sin(timeSec * speed * 2.4 + seed) * 0.26;
      float holoFlicker = 0.88F + 0.12F * (float)Math.sin(timeSec * 14.0 + seed);
      VertexConsumer vcWing = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_HOLO_WING));
      double wingW = 1.45 * wingScale;
      double wingH = 1.45 * wingScale;

      for (int side = -1; side <= 1; side += 2) {
         double outX = sideX * side * Math.cos(flapRad) + backX * Math.sin(flapRad);
         double outZ = sideZ * side * Math.cos(flapRad) + backZ * Math.sin(flapRad);
         double bx0 = rootX + sideX * (side * 0.08);
         double bz0 = rootZ + sideZ * (side * 0.08);
         double byTop = shoulderY + wingH * 0.58;
         double byBot = shoulderY - wingH * 0.42;
         double tx1 = bx0 + outX * wingW;
         double tz1 = bz0 + outZ * wingW;
         emitDoubleSidedQuad(
            vcWing, mat, camPos, bx0, byBot, bz0, tx1, byBot, tz1, tx1, byTop, tz1, bx0, byTop, bz0, cr, cg, cb, Math.round(215.0F * distFade * holoFlicker)
         );
         double echoOff = 0.04;
         emitDoubleSidedQuad(
            vcWing,
            mat,
            camPos,
            bx0 + backX * echoOff,
            byBot,
            bz0 + backZ * echoOff,
            tx1 + backX * echoOff,
            byBot + 0.04,
            tz1 + backZ * echoOff,
            tx1 + backX * echoOff,
            byTop + 0.04,
            tz1 + backZ * echoOff,
            bx0 + backX * echoOff,
            byTop,
            bz0 + backZ * echoOff,
            Math.min(255, (cr + 320) / 3),
            Math.min(255, (cg + 320) / 3),
            Math.min(255, (cb + 320) / 3),
            Math.round(105.0F * distFade)
         );
      }

      VertexConsumer vcSpark = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));

      for (int i = 0; i < 10; i++) {
         float frac = i / 10.0F;
         double cyc = (timeSec * speed * 0.45 + frac) % 1.0;
         int side = i % 2 == 0 ? 1 : -1;
         double distOut = (0.35 + i % 5 * 0.2) * wingScale;
         double sx = rootX + sideX * (side * distOut) + backX * (0.28 + cyc * 0.45);
         double sy = shoulderY + 0.35 - cyc * 0.95 + Math.sin(timeSec * 3.0 + i) * 0.08;
         double sz = rootZ + sideZ * (side * distOut) + backZ * (0.28 + cyc * 0.45);
         float env = (float)Math.sin(cyc * Math.PI);
         int sRgb = auraColor.resolveRgb(cfg, timeSec, frac);
         emitBillboard(
            vcSpark,
            mat,
            camPos,
            right,
            up,
            sx,
            sy,
            sz,
            0.075F * sizeMul * env,
            0.075F * sizeMul * env,
            (float)(timeSec * 1.5 + i),
            sRgb >> 16 & 0xFF,
            sRgb >> 8 & 0xFF,
            sRgb & 0xFF,
            Math.round(215.0F * env * distFade),
            selfFp
         );
      }
   }

   private static void renderLuminousHalo(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double px,
      double py,
      double pz,
      float playerHeight,
      double seed,
      double timeSec,
      float distFade,
      boolean selfFp,
      NocturneClientConfig cfg
   ) {
      double speed = cfg.getAuraOrbitSpeed();
      float sizeMul = cfg.getAuraOrbSize();
      double haloR = 0.46 * (cfg.getAuraOrbitRadius() / 0.95);
      AuraColor auraColor = drawnColor;
      double haloY = py + playerHeight + 0.26 + Math.sin(timeSec * 2.2 + seed) * 0.04;
      double headTheta = timeSec * speed * 3.1 + seed;
      double tiltX = Math.sin(timeSec * 1.1 + seed) * 0.1;
      double tiltZ = Math.cos(timeSec * 0.9 + seed) * 0.1;
      VertexConsumer vcRibbon = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_SPARK));
      int segs = 34;
      double arcLen = 5.9061941887488105;
      double prevX = 0.0;
      double prevY = 0.0;
      double prevZ = 0.0;

      for (int s = 0; s <= segs; s++) {
         float u = (float)s / segs;
         double th = headTheta - u * arcLen;
         double lx = Math.cos(th) * haloR;
         double lz = Math.sin(th) * haloR;
         double ly = lx * tiltX + lz * tiltZ;
         double hx = px + lx;
         double hy = haloY + ly;
         double hz = pz + lz;
         if (s > 0) {
            float fade = 1.0F - u;
            float widthEnv = 0.35F + 0.65F * fade;
            int rgb = auraColor.resolveRgb(cfg, timeSec, u * 0.6F);
            int cr = rgb >> 16 & 0xFF;
            int cg = rgb >> 8 & 0xFF;
            int cb = rgb & 0xFF;
            emitRibbonSegment(
               vcRibbon, mat, camPos, prevX, prevY, prevZ, hx, hy, hz, 0.052F * sizeMul * widthEnv, cr, cg, cb, Math.round(180.0F * fade * distFade)
            );
            emitRibbonSegment(
               vcRibbon,
               mat,
               camPos,
               prevX,
               prevY,
               prevZ,
               hx,
               hy,
               hz,
               0.022F * sizeMul * widthEnv,
               Math.min(255, (cr + 510) / 3),
               Math.min(255, (cg + 510) / 3),
               Math.min(255, (cb + 510) / 3),
               Math.round(245.0F * fade * distFade)
            );
         }

         prevX = hx;
         prevY = hy;
         prevZ = hz;
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));
      double tipLx = Math.cos(headTheta) * haloR;
      double tipLz = Math.sin(headTheta) * haloR;
      double tipLy = tipLx * tiltX + tipLz * tiltZ;
      int tipRgb = auraColor.resolveRgb(cfg, timeSec, 0.0F);
      emitBillboard(
         vcStar,
         mat,
         camPos,
         right,
         up,
         px + tipLx,
         haloY + tipLy,
         pz + tipLz,
         0.12F * sizeMul,
         0.12F * sizeMul,
         (float)(timeSec * 4.0),
         tipRgb >> 16 & 0xFF,
         tipRgb >> 8 & 0xFF,
         tipRgb & 0xFF,
         Math.round(240.0F * distFade),
         selfFp
      );
      emitBillboard(
         vcStar,
         mat,
         camPos,
         right,
         up,
         px + tipLx,
         haloY + tipLy,
         pz + tipLz,
         0.065F * sizeMul,
         0.065F * sizeMul,
         (float)(timeSec * 4.0),
         255,
         255,
         255,
         Math.round(255.0F * distFade),
         selfFp
      );

      for (int i = 0; i < 8; i++) {
         float frac = i / 8.0F;
         double cyc = (timeSec * speed * 0.55 + frac) % 1.0;
         double ang = headTheta - frac * Math.PI * 2.0;
         double sx = px + Math.cos(ang) * (haloR * (0.95 + cyc * 0.35));
         double sy = haloY + cyc * 0.38;
         double sz = pz + Math.sin(ang) * (haloR * (0.95 + cyc * 0.35));
         float env = (float)Math.sin(cyc * Math.PI);
         int sRgb = auraColor.resolveRgb(cfg, timeSec, frac);
         emitBillboard(
            vcStar,
            mat,
            camPos,
            right,
            up,
            sx,
            sy,
            sz,
            0.055F * sizeMul * env,
            0.055F * sizeMul * env,
            (float)(timeSec * 2.0 + i),
            sRgb >> 16 & 0xFF,
            sRgb >> 8 & 0xFF,
            sRgb & 0xFF,
            Math.round(210.0F * env * distFade),
            selfFp
         );
      }
   }

   private static void renderCelestialRibbon(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double px,
      double py,
      double pz,
      float playerHeight,
      double seed,
      double timeSec,
      float distFade,
      boolean selfFp,
      NocturneClientConfig cfg
   ) {
      double baseRadius = cfg.getAuraOrbitRadius();
      double speed = cfg.getAuraOrbitSpeed();
      float sizeMul = cfg.getAuraOrbSize();
      AuraColor auraColor = drawnColor;
      VertexConsumer vcRibbon = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_SPARK));
      int strands = 2;
      int segs = 28;
      double[][] headPos = new double[strands][3];

      for (int st = 0; st < strands; st++) {
         double strandPhase = st * Math.PI + seed;
         double headT = timeSec * speed * 1.9 + strandPhase;
         double prevX = 0.0;
         double prevY = 0.0;
         double prevZ = 0.0;

         for (int s = 0; s <= segs; s++) {
            float u = (float)s / segs;
            double t = headT - u * 3.4;
            double r = baseRadius * (0.74 + 0.24 * Math.sin(t * 1.4));
            double rx = px + Math.cos(t) * r;
            double rz = pz + Math.sin(t) * r;
            double ry = py + playerHeight * (0.5 + 0.44 * Math.sin(t * 0.72 + st * 1.2));
            if (s > 0) {
               float fade = (float)Math.sin(u * Math.PI);
               int rgb = auraColor.resolveRgb(cfg, timeSec, u * 0.5F + st * 0.5F);
               int cr = rgb >> 16 & 0xFF;
               int cg = rgb >> 8 & 0xFF;
               int cb = rgb & 0xFF;
               emitRibbonSegment(
                  vcRibbon, mat, camPos, prevX, prevY, prevZ, rx, ry, rz, 0.062F * sizeMul * fade, cr, cg, cb, Math.round(185.0F * fade * distFade)
               );
               emitRibbonSegment(
                  vcRibbon, mat, camPos, prevX, prevY, prevZ, rx, ry, rz, 0.024F * sizeMul * fade, 255, 255, 255, Math.round(230.0F * fade * distFade)
               );
            }

            if (s == 1) {
               headPos[st][0] = rx;
               headPos[st][1] = ry;
               headPos[st][2] = rz;
            }

            prevX = rx;
            prevY = ry;
            prevZ = rz;
         }
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));

      for (int st = 0; st < strands; st++) {
         int rgb = auraColor.resolveRgb(cfg, timeSec, st * 0.5F);
         emitBillboard(
            vcStar,
            mat,
            camPos,
            right,
            up,
            headPos[st][0],
            headPos[st][1],
            headPos[st][2],
            0.11F * sizeMul,
            0.11F * sizeMul,
            (float)(timeSec * 3.0),
            rgb >> 16 & 0xFF,
            rgb >> 8 & 0xFF,
            rgb & 0xFF,
            Math.round(240.0F * distFade),
            selfFp
         );
      }
   }

   private static void renderSakuraSlash(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double px,
      double py,
      double pz,
      float playerHeight,
      double seed,
      double timeSec,
      float distFade,
      boolean selfFp,
      NocturneClientConfig cfg
   ) {
      double baseRadius = cfg.getAuraOrbitRadius();
      double speed = cfg.getAuraOrbitSpeed();
      float sizeMul = cfg.getAuraOrbSize();
      AuraColor auraColor = drawnColor;
      VertexConsumer vcSlash = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_SPARK));
      double cy = py + playerHeight * 0.52;

      for (int sIdx = 0; sIdx < 3; sIdx++) {
         double tilt = 0.45 + sIdx * 0.32;
         double az = sIdx * 2.09 + timeSec * speed * 0.45 + seed;
         double headTheta = timeSec * speed * (2.2 + sIdx * 0.35) * (sIdx == 1 ? -1.0 : 1.0) + sIdx * 1.9;
         double arcR = baseRadius * (0.96 + sIdx * 0.1);
         int rgb = auraColor.resolveRgb(cfg, timeSec, sIdx * 0.33F);
         int cr = rgb >> 16 & 0xFF;
         int cg = rgb >> 8 & 0xFF;
         int cb = rgb & 0xFF;
         int arcSegs = 12;
         double[] prev = null;

         for (int k = 0; k <= arcSegs; k++) {
            float u = (float)k / arcSegs;
            double th = headTheta - u * 1.75 * (sIdx == 1 ? -1.0 : 1.0);
            double[] cur = evalMultiAxisOrbit(px, cy, pz, arcR, playerHeight * 0.42, tilt, az, th);
            if (prev != null) {
               float taper = (float)Math.sin(u * Math.PI);
               emitRibbonSegment(
                  vcSlash,
                  mat,
                  camPos,
                  prev[0],
                  prev[1],
                  prev[2],
                  cur[0],
                  cur[1],
                  cur[2],
                  0.065F * sizeMul * taper,
                  cr,
                  cg,
                  cb,
                  Math.round(185.0F * taper * distFade)
               );
               emitRibbonSegment(
                  vcSlash,
                  mat,
                  camPos,
                  prev[0],
                  prev[1],
                  prev[2],
                  cur[0],
                  cur[1],
                  cur[2],
                  0.024F * sizeMul * taper,
                  255,
                  255,
                  255,
                  Math.round(230.0F * taper * distFade)
               );
            }

            prev = cur;
         }
      }

      VertexConsumer vcPetal = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_PETAL));
      int petals = 18;

      for (int i = 0; i < petals; i++) {
         float frac = (float)i / petals;
         double cyc = (timeSec * speed * 0.28 + frac * 1.43) % 1.0;
         double r = baseRadius * (0.72 + 0.45 * Math.sin(cyc * Math.PI + i));
         double ang = timeSec * speed * 1.05 + frac * Math.PI * 4.0 + cyc * 3.0 + seed;
         double sx = px + Math.cos(ang) * r;
         double sy = py + playerHeight + 0.35 - cyc * (playerHeight + 0.35);
         double sz = pz + Math.sin(ang) * r;
         float env = (float)Math.sin(cyc * Math.PI);
         int rgb = auraColor.resolveRgb(cfg, timeSec, frac);
         float pSz = (0.075F + i % 3 * 0.022F) * sizeMul * env;
         float spin = (float)(timeSec * 3.2 + i * 1.7);
         emitBillboard(
            vcPetal,
            mat,
            camPos,
            right,
            up,
            sx,
            sy,
            sz,
            pSz,
            pSz,
            spin,
            rgb >> 16 & 0xFF,
            rgb >> 8 & 0xFF,
            rgb & 0xFF,
            Math.round(225.0F * env * distFade),
            selfFp
         );
      }
   }

   private static double[] evalMultiAxisOrbit(
      double cx, double cy, double cz, double radiusXZ, double verticalSpan, double tiltAngle, double axisAzimuth, double theta
   ) {
      double lx = Math.cos(theta) * radiusXZ;
      double lz = Math.sin(theta) * radiusXZ;
      double ly = Math.sin(theta) * Math.sin(tiltAngle) * verticalSpan;
      double lzTilted = lz * Math.cos(tiltAngle);
      double cosA = Math.cos(axisAzimuth);
      double sinA = Math.sin(axisAzimuth);
      return new double[]{cx + (lx * cosA - lzTilted * sinA), cy + ly, cz + (lx * sinA + lzTilted * cosA)};
   }

   private static void emitHorizontalDisc(
      VertexConsumer vc, Matrix4f mat, Vec3 camPos, double cx, double cy, double cz, double radius, double rotRad, int r, int g, int b, int a
   ) {
      if (a > 3) {
         double cos = Math.cos(rotRad) * radius;
         double sin = Math.sin(rotRad) * radius;
         double x0 = cx - cos + sin;
         double z0 = cz - sin - cos;
         double x1 = cx + cos + sin;
         double z1 = cz + sin - cos;
         double x2 = cx + cos - sin;
         double z2 = cz + sin + cos;
         double x3 = cx - cos - sin;
         double z3 = cz - sin + cos;
         emitDoubleSidedQuad(vc, mat, camPos, x0, cy, z0, x1, cy, z1, x2, cy, z2, x3, cy, z3, r, g, b, a);
      }
   }

   private static void emitDoubleSidedQuad(
      VertexConsumer vc,
      Matrix4f mat,
      Vec3 camPos,
      double x0,
      double y0,
      double z0,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      int r,
      int g,
      int b,
      int a
   ) {
      float fx0 = (float)(x0 - camPos.x);
      float fy0 = (float)(y0 - camPos.y);
      float fz0 = (float)(z0 - camPos.z);
      float fx1 = (float)(x1 - camPos.x);
      float fy1 = (float)(y1 - camPos.y);
      float fz1 = (float)(z1 - camPos.z);
      float fx2 = (float)(x2 - camPos.x);
      float fy2 = (float)(y2 - camPos.y);
      float fz2 = (float)(z2 - camPos.z);
      float fx3 = (float)(x3 - camPos.x);
      float fy3 = (float)(y3 - camPos.y);
      float fz3 = (float)(z3 - camPos.z);
      vc.addVertex(mat, fx0, fy0, fz0)
         .setColor(r, g, b, a)
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, fx1, fy1, fz1)
         .setColor(r, g, b, a)
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, fx2, fy2, fz2)
         .setColor(r, g, b, a)
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, fx3, fy3, fz3)
         .setColor(r, g, b, a)
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, fx3, fy3, fz3)
         .setColor(r, g, b, a)
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, -1.0F, 0.0F);
      vc.addVertex(mat, fx2, fy2, fz2)
         .setColor(r, g, b, a)
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, -1.0F, 0.0F);
      vc.addVertex(mat, fx1, fy1, fz1)
         .setColor(r, g, b, a)
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, -1.0F, 0.0F);
      vc.addVertex(mat, fx0, fy0, fz0)
         .setColor(r, g, b, a)
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, -1.0F, 0.0F);
   }

   private static void emitRibbonSegment(
      VertexConsumer vc,
      Matrix4f mat,
      Vec3 camPos,
      double ax,
      double ay,
      double az,
      double bx,
      double by,
      double bz,
      float halfWidth,
      int r,
      int g,
      int b,
      int a
   ) {
      if (a > 3 && !(halfWidth <= 0.001F)) {
         double mx = (ax + bx) * 0.5 - camPos.x;
         double my = (ay + by) * 0.5 - camPos.y;
         double mz = (az + bz) * 0.5 - camPos.z;
         double dx = bx - ax;
         double dy = by - ay;
         double dz = bz - az;
         double sx = dy * mz - dz * my;
         double sy = dz * mx - dx * mz;
         double sz = dx * my - dy * mx;
         double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (!(len < 1.0E-5)) {
            double inv = halfWidth / len;
            sx *= inv;
            sy *= inv;
            sz *= inv;
            emitDoubleSidedQuad(
               vc, mat, camPos, ax - sx, ay - sy, az - sz, ax + sx, ay + sy, az + sz, bx + sx, by + sy, bz + sz, bx - sx, by - sy, bz - sz, r, g, b, a
            );
         }
      }
   }

   public static void emitBillboard(
      VertexConsumer vc,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double wx,
      double wy,
      double wz,
      float halfW,
      float halfH,
      float spinRad,
      int r,
      int g,
      int b,
      int a,
      boolean selfFp
   ) {
      if (a > 3 && !(halfW <= 0.002F) && !(halfH <= 0.002F)) {
         float rx = (float)(wx - camPos.x);
         float ry = (float)(wy - camPos.y);
         float rz = (float)(wz - camPos.z);
         if (selfFp) {
            float camDistSq = rx * rx + ry * ry + rz * rz;
            if (camDistSq < 0.28F) {
               return;
            }

            if (camDistSq < 0.64F) {
               float nearFade = Mth.clamp(((float)Math.sqrt(camDistSq) - 0.53F) / 0.27F, 0.0F, 1.0F);
               a = Math.round(a * nearFade);
               if (a <= 3) {
                  return;
               }
            }
         }

         float cos = spinRad == 0.0F ? 1.0F : (float)Math.cos(spinRad);
         float sin = spinRad == 0.0F ? 0.0F : (float)Math.sin(spinRad);
         float rX = (right.x * cos + up.x * sin) * halfW;
         float rY = (right.y * cos + up.y * sin) * halfW;
         float rZ = (right.z * cos + up.z * sin) * halfW;
         float uX = (-right.x * sin + up.x * cos) * halfH;
         float uY = (-right.y * sin + up.y * cos) * halfH;
         float uZ = (-right.z * sin + up.z * cos) * halfH;
         vc.addVertex(mat, rx - rX - uX, ry - rY - uY, rz - rZ - uZ)
            .setColor(r, g, b, a)
            .setUv(0.0F, 1.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(mat, rx + rX - uX, ry + rY - uY, rz + rZ - uZ)
            .setColor(r, g, b, a)
            .setUv(1.0F, 1.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(mat, rx + rX + uX, ry + rY + uY, rz + rZ + uZ)
            .setColor(r, g, b, a)
            .setUv(1.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
         vc.addVertex(mat, rx - rX + uX, ry - rY + uY, rz - rZ + uZ)
            .setColor(r, g, b, a)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 1.0F, 0.0F);
      }
   }
}
