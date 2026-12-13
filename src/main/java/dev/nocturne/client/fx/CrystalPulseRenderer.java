package dev.nocturne.client.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.nocturne.client.module.visual.CrystalPulseModule;
import net.minecraft.client.renderer.MultiBufferSource;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws CrystalPulseModule halos and impact waves (ported from 67Client). */
public final class CrystalPulseRenderer {
   private static final double TAU = (Math.PI * 2D);
   private static final Vec3 X = new Vec3((double)1.0F, (double)0.0F, (double)0.0F);
   private static final Vec3 Z = new Vec3((double)0.0F, (double)0.0F, (double)1.0F);
   private static final int[][] PALETTES = new int[][]{{7798752, 10923519}, {12355839, 15839487}, {7588607, 14352383}, {16747711, 16765925}, {16756325, 16740747}};
   private static RenderType rings;
   private static RenderType glints;

   private CrystalPulseRenderer() {
   }

   public static void bootstrap() {
      if (rings == null) {
         rings = material("crystal_pulse", false);
         glints = material("crystal_glints", true);
      }
   }

   private static RenderType material(String name, boolean shards) {
      Identifier shader = Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_crystal_pulse");
      RenderPipeline.Builder pipeline = RenderPipeline.builder(new RenderPipeline.Snippet[]{RenderPipelines.MATRICES_PROJECTION_SNIPPET}).withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/" + name)).withVertexShader(shader).withFragmentShader(shader).withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS).withBlend(BlendFunction.ADDITIVE).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false);
      if (shards) {
         pipeline.withShaderDefine("SHARD");
      }

      return RenderType.create("nocturne:" + name, RenderSetup.builder(RenderPipelines.register(pipeline.build())).createRenderSetup());
   }

   public static void render(MultiBufferSource.BufferSource buffers, PoseStack pose, LevelRenderState world, CrystalPulseModule module) {
      Minecraft mc = Minecraft.getInstance();
      bootstrap();
      if (module.isEnabled() && mc.player != null && mc.level != null) {
         if (module.inWorld(mc.level) && !mc.player.isSpectator()) {
            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            List<CrystalPulseModule.Halo> halos = module.halos(partial);
            List<CrystalPulseModule.Pulse> pulses = module.impacts.value() ? module.pulses() : List.of();
            if (!halos.isEmpty() || !pulses.isEmpty()) {
               Vec3 camera = world.cameraRenderState.pos;
               Quaternionf rotation = mc.gameRenderer.getMainCamera().rotation();
               Vec3 right = new Vec3((new Vector3f(1.0F, 0.0F, 0.0F)).rotate(rotation));
               Vec3 up = new Vec3((new Vector3f(0.0F, 1.0F, 0.0F)).rotate(rotation));
               int[] palette = PALETTES[module.palette.value().ordinal()];
               double time = module.animationTime(partial);
               double clock = module.effectTime(partial);
               double size = module.size.value() / 100.0;
               float intensity = module.intensity.floatValue() / 100.0F;
               int focused = module.focus.value() && mc.hitResult instanceof EntityHitResult hit ? hit.getEntity().getId() : -1;
               Batch light = new Batch(4096);
               Batch sparks = new Batch(512);

               for(CrystalPulseModule.Halo halo : halos) {
                  float alpha = intensity * (float)halo.arrival() * visibility(halo.position(), camera, module.range.value());
                  if (!(alpha < 0.005F)) {
                     boolean target = halo.id() == focused;
                     alpha *= target ? 1.0F : 0.9F;
                     Vec3 base = halo.position().add((double)0.0F, 0.045, (double)0.0F).subtract(camera);
                     double phase = time * 0.38 + (double)Math.floorMod(halo.id(), 37) * 0.17;
                     double radius = 0.78 * size;
                     ring(light, base, X, Z, radius, 0.085 * size, (double)0.0F, (Math.PI * 2D), palette, phase, alpha, false);
                     if (!(module.style.value() == CrystalPulseModule.CrystalStyle.MINIMAL)) {
                        for(int i = 0; i < 4; ++i) {
                           double start = phase * (double)0.5F + (double)i * (Math.PI * 2D) / (double)4.0F;
                           ring(light, base.add((double)0.0F, 0.012, (double)0.0F), X, Z, radius * 1.24, 0.052 * size, start, start + 0.72, palette, phase + 0.7, alpha * 0.62F, true);
                        }

                        if (target) {
                           for(int i = 0; i < 4; ++i) {
                              double angle = (Math.PI / 4D) + (double)i * (Math.PI * 2D) / (double)4.0F;
                              shard(sparks, base.add(Math.cos(angle) * radius * (double)1.25F, 0.065, Math.sin(angle) * radius * (double)1.25F), right, up, 0.085 * size, tint(palette, angle, alpha * 0.85F));
                           }
                        }

                        if ((module.style.value() == CrystalPulseModule.CrystalStyle.ORBIT)) {
                           Vec3 center = base.add((double)0.0F, 1.05, (double)0.0F);
                           Vec3 tilt = new Vec3((double)0.0F, 0.52, 0.854166);
                           double start = -time * 0.65 + phase;
                           ring(light, center, X, tilt, 0.99 * size, 0.055 * size, start, start + 5.340707511102648, palette, phase, alpha * 0.55F, true);
                           Vec3 pearl = center.add(X.scale(Math.cos(start + 5.340707511102648) * 0.99 * size)).add(tilt.scale(Math.sin(start + 5.340707511102648) * 0.99 * size));
                           shard(sparks, pearl, right, up, 0.1 * size, tint(palette, phase, alpha));
                        }
                     }
                  }
               }

               for(CrystalPulseModule.Pulse pulse : pulses) {
                  double age = Math.clamp((clock - pulse.born()) / pulse.duration(), (double)0.0F, (double)1.0F);
                  if (!(age >= (double)1.0F)) {
                     float alpha = intensity * visibility(pulse.position(), camera, module.range.value());
                     Vec3 center = pulse.position().subtract(camera);
                     double expand = (double)1.0F - Math.pow((double)1.0F - age, (double)3.0F);
                     float fade = (float)Math.pow((double)1.0F - age, 1.7) * alpha;
                     double radius = 0.45 + expand * module.spread.value();
                     ring(light, center, X, Z, radius, 0.13, (double)0.0F, (Math.PI * 2D), palette, (double)pulse.seed() * 0.1, fade, false);
                     ring(light, center.add((double)0.0F, 0.028, (double)0.0F), X, Z, radius * 0.77, 0.055, (double)0.0F, (Math.PI * 2D), palette, (double)pulse.seed() * 0.1 + 1.8, fade * 0.6F, false);
                     if (module.shards.value()) {
                        for(int i = 0; i < 8; ++i) {
                           double angle = (double)i * (Math.PI * 2D) / (double)8.0F + (double)pulse.seed() * 0.71;
                           double distance = 0.3 + expand * module.spread.value() * (0.52 + (double)(i % 3) * 0.12);
                           double height = 0.16 + Math.sin(age * Math.PI) * (0.38 + (double)(i % 3) * 0.16);
                           Vec3 p = center.add(Math.cos(angle) * distance, height, Math.sin(angle) * distance);
                           shard(sparks, p, right, up, (0.075 + (double)(i % 2) * 0.025) * ((double)1.0F - age * 0.6), tint(palette, angle, fade * 0.8F));
                        }
                     }
                  }
               }

               if (light.size > 0) {
                  light.emit(pose.last(), buffers.getBuffer(rings));
                  buffers.endBatch(rings);
               }

               if (sparks.size > 0) {
                  sparks.emit(pose.last(), buffers.getBuffer(glints));
                  buffers.endBatch(glints);
               }

            }
         }
      }
   }

   private static float visibility(Vec3 position, Vec3 camera, double range) {
      double distance = position.distanceTo(camera);
      return (float)(Math.clamp((range - distance) / (double)3.0F, (double)0.0F, (double)1.0F) * Math.clamp((distance - 0.35) / 1.4, (double)0.0F, (double)1.0F));
   }

   private static void ring(Batch batch, Vec3 center, Vec3 axisX, Vec3 axisY, double radius, double width, double start, double end, int[] palette, double phase, float alpha, boolean taper) {
      int segments = Math.max(8, (int)Math.ceil((end - start) / (Math.PI * 2D) * (double)80.0F));
      Vec3 previousInner = null;
      Vec3 previousOuter = null;
      int previousColor = 0;

      for(int i = 0; i <= segments; ++i) {
         double u = (double)i / (double)segments;
         double angle = start + (end - start) * u;
         Vec3 radial = axisX.scale(Math.cos(angle)).add(axisY.scale(Math.sin(angle)));
         Vec3 inner = center.add(radial.scale(radius - width));
         Vec3 outer = center.add(radial.scale(radius + width));
         float fade = taper ? (float)Math.pow(Math.sin(u * Math.PI), 0.45) : 1.0F;
         int color = tint(palette, angle + phase, alpha * fade);
         if (i > 0) {
            batch.quad(previousInner, previousOuter, outer, inner, previousColor, color);
         }

         previousInner = inner;
         previousOuter = outer;
         previousColor = color;
      }

   }

   private static int tint(int[] palette, double phase, float alpha) {
      double mix = (double)0.5F + (double)0.5F * Math.sin(phase);
      int a = palette[0];
      int b = palette[1];
      int r = (int)((double)(a >> 16 & 255) * ((double)1.0F - mix) + (double)(b >> 16 & 255) * mix);
      int g = (int)((double)(a >> 8 & 255) * ((double)1.0F - mix) + (double)(b >> 8 & 255) * mix);
      int bl = (int)((double)(a & 255) * ((double)1.0F - mix) + (double)(b & 255) * mix);
      return Math.clamp((long)Math.round(alpha * 255.0F), 0, 255) << 24 | r << 16 | g << 8 | bl;
   }

   private static void shard(Batch batch, Vec3 center, Vec3 right, Vec3 up, double size, int color) {
      Vec3 x = right.scale(size);
      Vec3 y = up.scale(size * 1.35);
      batch.quad(center.subtract(x).subtract(y), center.subtract(x).add(y), center.add(x).add(y), center.add(x).subtract(y), color, color);
   }

   private static final class Batch {
      private float[] vertices;
      private int[] colors;
      private int size;

      Batch(int capacity) {
         this.vertices = new float[capacity * 5];
         this.colors = new int[capacity];
      }

      void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color0, int color1) {
         this.vertex(a, 0.0F, 0.0F, color0);
         this.vertex(b, 0.0F, 1.0F, color0);
         this.vertex(c, 1.0F, 1.0F, color1);
         this.vertex(d, 1.0F, 0.0F, color1);
      }

      private void vertex(Vec3 p, float u, float v, int color) {
         if (this.size == this.colors.length) {
            this.colors = Arrays.copyOf(this.colors, this.colors.length * 2);
            this.vertices = Arrays.copyOf(this.vertices, this.vertices.length * 2);
         }

         int offset = this.size * 5;
         this.vertices[offset] = (float)p.x;
         this.vertices[offset + 1] = (float)p.y;
         this.vertices[offset + 2] = (float)p.z;
         this.vertices[offset + 3] = u;
         this.vertices[offset + 4] = v;
         this.colors[this.size++] = color;
      }

      void emit(PoseStack.Pose pose, VertexConsumer out) {
         for(int i = 0; i < this.size; ++i) {
            int offset = i * 5;
            out.addVertex(pose, this.vertices[offset], this.vertices[offset + 1], this.vertices[offset + 2]).setUv(this.vertices[offset + 3], this.vertices[offset + 4]).setColor(this.colors[i]);
         }

      }
   }
}
