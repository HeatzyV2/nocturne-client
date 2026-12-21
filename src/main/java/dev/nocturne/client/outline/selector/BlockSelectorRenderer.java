package dev.nocturne.client.outline.selector;

import dev.nocturne.client.module.visual.BlockOutlineModule;
import dev.nocturne.client.ui.theme.Colors;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.HitResult;

/** Animated 3D block selector (ported from 67Client): sculpted corners, orbit rings and a face reticle. */
public final class BlockSelectorRenderer {
   private static final double TAU = (Math.PI * 2D);
   private static final Vec3 X = new Vec3((double)1.0F, (double)0.0F, (double)0.0F);
   private static final Vec3 Y = new Vec3((double)0.0F, (double)1.0F, (double)0.0F);
   private static final Vec3 Z = new Vec3((double)0.0F, (double)0.0F, (double)1.0F);
   private static final double[] FACET_LIGHT = new double[]{0.72, 0.96, (double)1.0F, 0.84, 0.57, 0.43, (double)0.5F, 0.63};
   private static RenderType material;
   private static RenderType bloom;

   private BlockSelectorRenderer() {
   }

   private static void bootstrap() {
      if (material == null) {
         material = type("block_selector_material", false);
         bloom = type("block_selector_light", true);
      }
   }

   private static RenderType type(String name, boolean glow) {
      RenderPipeline pipeline = RenderPipeline.builder(new RenderPipeline.Snippet[]{RenderPipelines.DEBUG_FILLED_SNIPPET}).withLocation("nocturne/pipeline/" + name).withBlend(glow ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false).build();
      RenderSetup.RenderSetupBuilder setup = RenderSetup.builder(RenderPipelines.register(pipeline));
      if (!glow) {
         setup.sortOnUpload();
      }

      return RenderType.create("nocturne:" + name, setup.createRenderSetup());
   }

   public static void render(MultiBufferSource.BufferSource buffers, PoseStack stack, LevelRenderState world, BlockOutlineModule module) {
      Minecraft mc = Minecraft.getInstance();
      if (module != null) {
         if (module.isEnabled() && mc.level != null && mc.player != null && !mc.options.hideGui) {
            BlockHitResult var10000;
            label37: {
               HitResult var8 = mc.hitResult;
               if (var8 instanceof BlockHitResult) {
                  BlockHitResult block = (BlockHitResult)var8;
                  if (block.getType() == HitResult.Type.BLOCK) {
                     var10000 = block;
                     break label37;
                  }
               }

               var10000 = null;
            }

            BlockHitResult hit = var10000;
            module.selector.update(mc.screen == null ? world.blockOutlineRenderState : null, hit, mc.level, System.nanoTime(), module);
            if (module.selector.current() != null || module.selector.outgoing() != null) {
               bootstrap();
               Vec3 camera = world.cameraRenderState.pos;
               drawPass(buffers, stack, camera, module, material, false);
               if (module.glow.value() > (double)0.0F) {
                  drawPass(buffers, stack, camera, module, bloom, true);
               }

            }
         } else {
            module.selector.clear();
         }
      }
   }

   private static void drawPass(MultiBufferSource.BufferSource buffers, PoseStack stack, Vec3 camera, BlockOutlineModule module, RenderType type, boolean glow) {
      VertexConsumer out = buffers.getBuffer(type);
      draw(out, stack, camera, module, module.selector.outgoing(), glow);
      draw(out, stack, camera, module, module.selector.current(), glow);
      buffers.endBatch(type);
   }

   private static void draw(VertexConsumer out, PoseStack stack, Vec3 camera, BlockOutlineModule module, BlockSelectorState.Target target, boolean glow) {
      if (target != null && !(target.visibility() <= 0.001)) {
         double t = module.selector.time();
         double appear = target.easedVisibility();
         double breath = (module.animation.value() == BlockOutlineModule.SelectorAnimation.PULSE) ? Math.sin(t * 2.7) : (double)0.0F;
         double detail = module.scale.value() / (double)100.0F;
         double gap = module.spacing.value() / (double)100.0F + ((double)1.0F - appear) * 0.14 + breath * 0.009;
         float alpha = (float)(appear * module.opacity.value() / (double)100.0F * (0.96 + breath * 0.04));
         if (glow) {
            alpha *= module.glow.floatValue() / 100.0F;
         }

         stack.pushPose();

         try {
            stack.translate((double)target.pos.getX() - camera.x, (double)target.pos.getY() - camera.y, (double)target.pos.getZ() - camera.z);
            Mesh mesh = new Mesh(out, stack.last().pose(), glow, alpha, camera.subtract((double)target.pos.getX(), (double)target.pos.getY(), (double)target.pos.getZ()));
            AABB b = target.bounds();
            double w = module.thickness.value() * 0.0075 * detail;
            int primary = color(module, t, (double)0.0F);
            int accent = color(module, t, (double)1.0F);
            corners(mesh, b, gap, w, detail, appear, t, module.style.value().name(), primary, accent);
            if (module.orbitRings.value() && !(module.style.value() == BlockOutlineModule.SelectorStyle.FOCUS)) {
               orbits(mesh, b, gap, w, detail, t, module, primary, accent);
            }

            if (module.faceMarker.value()) {
               face(mesh, target, gap, w, detail, appear, t, module, primary, accent);
            }
         } finally {
            stack.popPose();
         }

      }
   }

   private static int color(BlockOutlineModule module, double time, double phase) {
      if (module.rainbow.value()) {
         return Colors.fromHsv((float)((time * (double)30.0F + phase * (double)120.0F) % (double)360.0F) / 360.0F, 0.62F, 1.0F, 255);
      } else {
         float mix = (float)phase;
         if ((module.animation.value() == BlockOutlineModule.SelectorAnimation.GRADIENT_FLOW)) {
            mix = (float)((double)0.5F + (double)0.5F * Math.sin(time * 1.4 + phase * Math.PI));
         }

         return Colors.mix(module.color.argb() | -16777216, module.accentColor.argb() | -16777216, mix);
      }
   }

   private static void corners(Mesh m, AABB b, double gap, double w, double scale, double appear, double t, String style, int primary, int accent) {
      double factor = style.equals("FOCUS") ? 0.17 : 0.24;
      double lx = Math.min(b.getXsize() * 0.32, factor * scale) * (0.55 + appear * 0.45);
      double ly = Math.min(b.getYsize() * 0.32, factor * scale) * (0.55 + appear * 0.45);
      double lz = Math.min(b.getZsize() * 0.32, factor * scale) * (0.55 + appear * 0.45);
      w = Math.min(w, (Math.min(b.getXsize(), Math.min(b.getYsize(), b.getZsize())) + gap * (double)2.0F) * 0.17);

      for(int x = 0; x < 2; ++x) {
         for(int y = 0; y < 2; ++y) {
            for(int z = 0; z < 2; ++z) {
               int sx = x == 0 ? 1 : -1;
               int sy = y == 0 ? 1 : -1;
               int sz = z == 0 ? 1 : -1;
               Vec3 p = new Vec3(x == 0 ? b.minX - gap : b.maxX + gap, y == 0 ? b.minY - gap : b.maxY + gap, z == 0 ? b.minZ - gap : b.maxZ + gap);
               int tint = Colors.mix(primary, accent, (float)(x + y + z) / 4.0F);
               if (style.equals("ORBIT")) {
                  m.crystal(p, Y, X, Z, w * (double)2.5F, w * 4.8, t * 0.65 + (double)x + (double)z, tint);
               } else {
                  Vec3[] ends = new Vec3[]{p.add((double)sx * lx, (double)0.0F, (double)0.0F), p.add((double)0.0F, (double)sy * ly, (double)0.0F), p.add((double)0.0F, (double)0.0F, (double)sz * lz)};

                  for(Vec3 end : ends) {
                     m.beam(p, end, w, tint, false);
                     Vec3 lift = (new Vec3((double)(-sx), (double)(-sy), (double)(-sz))).normalize().scale(w * 0.9);
                     m.beam(p.lerp(end, 0.18).add(lift), p.lerp(end, 0.86).add(lift), w * 0.22, accent, true);
                     m.beam(p.lerp(end, 0.88), end, w * 1.12, lighten(accent, 0.3F), true);
                  }

                  if (!style.equals("FOCUS")) {
                     m.crystal(p, Y, X, Z, w * 1.9, w * 3.4, (Math.PI / 4D), accent);
                  }
               }
            }
         }
      }

   }

   private static void orbits(Mesh m, AABB b, double gap, double w, double scale, double t, BlockOutlineModule module, int primary, int accent) {
      boolean orbit = (module.style.value() == BlockOutlineModule.SelectorStyle.ORBIT);
      double rx = (b.getXsize() * (double)0.5F + gap) * Math.sqrt((double)2.0F);
      double rz = (b.getZsize() * (double)0.5F + gap) * Math.sqrt((double)2.0F);
      Vec3 c = b.getCenter();
      double rotation = (module.animation.value() == BlockOutlineModule.SelectorAnimation.PULSE) ? (double)0.0F : t * 0.55;
      int count = orbit ? 2 : 1;

      for(int ring = 0; ring < count; ++ring) {
         double sign = ring == 0 ? (double)1.0F : (double)-1.0F;
         Vec3 center = c.add((double)0.0F, (ring == 0 ? 0.21 : -0.21) * b.getYsize(), (double)0.0F);
         Vec3 u = (new Vec3((double)1.0F, orbit ? 0.2 * sign : 0.07, (double)0.0F)).normalize();
         Vec3 v = u.cross(Y).normalize();
         double angle = rotation * sign + (double)ring * 1.7;
         int tint = ring == 0 ? primary : accent;

         for(int segment = 0; segment < 4; ++segment) {
            double start = angle + (double)segment * (Math.PI * 2D) / (double)4.0F;
            m.arc(center, u, v, rx, rz, w * 0.7, w * 0.48, start, 1.1938052083641213, tint);
            m.arc(center, u, v, rx, rz, w * 0.23, w * 0.68, start, 0.2827433388230814, lighten(accent, 0.25F));
         }

         if (module.sparkles.value()) {
            for(int i = 0; i < (orbit ? 3 : 2); ++i) {
               double angle2 = angle + (double)i * (Math.PI * 2D) / (double)(orbit ? 3 : 2);
               Vec3 p = ellipse(center, u, v, rx, rz, angle2);
               m.crystal(p, Y, X, Z, 0.023 * scale, 0.056 * scale, -t + (double)i, accent);
            }
         }
      }

   }

   private static void face(Mesh m, BlockSelectorState.Target target, double gap, double w, double scale, double appear, double t, BlockOutlineModule module, int primary, int accent) {
      AABB b = target.faceBox();
      Direction face = target.face();
      Vec3 n = new Vec3((double)face.getStepX(), (double)face.getStepY(), (double)face.getStepZ());
      Vec3 u = face.getAxis() == Direction.Axis.Y ? X : n.cross(Y).normalize();
      Vec3 v = n.cross(u).normalize();
      double halfNormal = extent(b, n) * (double)0.5F;
      double width = extent(b, u);
      double height = extent(b, v);
      Vec3 center = b.getCenter().add(n.scale(halfNormal + 0.012 + gap * 0.18));
      double radius = Math.min(Math.min(width, height) * 0.32, 0.235 * scale) * (1.12 - 0.12 * appear);
      double band = Math.min(w * 0.52, radius * 0.13);
      double rotation = (module.animation.value() == BlockOutlineModule.SelectorAnimation.PULSE) ? (double)0.0F : t * 0.72;

      for(int i = 0; i < 3; ++i) {
         m.arc(center, u, v, radius, radius, band, band * 0.72, rotation + (double)i * (Math.PI * 2D) / (double)3.0F, 1.5079644737231006, primary);
         m.arc(center.add(n.scale(0.012)), u, v, radius * 0.74, radius * 0.74, band * 0.55, band * 0.45, -rotation * 1.3 + (double)i * (Math.PI * 2D) / (double)3.0F, 1.0681415022205298, accent);
      }

      for(int i = 0; i < 12; ++i) {
         double a = (double)i * (Math.PI * 2D) / (double)12.0F;
         Vec3 ray = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
         double outer = radius * (i % 3 == 0 ? 1.24 : 1.14);
         m.beam(center.add(ray.scale(radius * 1.05)), center.add(ray.scale(outer)), band * 0.27, i % 3 == 0 ? accent : darken(primary, 0.2F), true);
      }

      double diamond = radius * 0.14;
      m.crystal(center.add(n.scale(0.014)), n, u, v, diamond, diamond * 0.65, (Math.PI / 4D), lighten(accent, 0.25F));
   }

   private static int lighten(int color, float t) {
      return Colors.mix(color, color | 0xFFFFFF, t);
   }

   private static int darken(int color, float t) {
      return Colors.mix(color, color & 0xFF000000, t);
   }

   private static double extent(AABB b, Vec3 axis) {
      return Math.abs(axis.x) * b.getXsize() + Math.abs(axis.y) * b.getYsize() + Math.abs(axis.z) * b.getZsize();
   }

   private static Vec3 ellipse(Vec3 center, Vec3 u, Vec3 v, double rx, double ry, double angle) {
      return center.add(u.scale(Math.cos(angle) * rx)).add(v.scale(Math.sin(angle) * ry));
   }

   private static final double[] COS = new double[9];
   private static final double[] SIN = new double[9];

   static {
      for (int i = 0; i <= 8; i++) {
         COS[i] = Math.cos(i * TAU / 8.0);
         SIN[i] = Math.sin(i * TAU / 8.0);
      }
   }

   /** Written with plain numbers instead of vectors: thousands of vertices every frame, so no object per vertex. */
   private static record Mesh(VertexConsumer out, Matrix4f m, boolean glow, float alpha, Vec3 eye) {
      private void vertex(double x, double y, double z, int argb) {
         float a = (float)x, b = (float)y, c = (float)z;
         this.out.addVertex(this.m.m00() * a + this.m.m10() * b + this.m.m20() * c + this.m.m30(),
            this.m.m01() * a + this.m.m11() * b + this.m.m21() * c + this.m.m31(),
            this.m.m02() * a + this.m.m12() * b + this.m.m22() * c + this.m.m32()).setColor(argb);
      }

      private void vertex(Vec3 p, int argb) {
         this.vertex(p.x, p.y, p.z, argb);
      }

      private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float opacity) {
         this.gradient(a, b, c, d, color, opacity, opacity);
      }

      private void gradient(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float inner, float outer) {
         int in = Colors.withAlpha(color, inner * this.alpha), out = Colors.withAlpha(color, outer * this.alpha);
         this.vertex(a, in);
         this.vertex(b, out);
         this.vertex(c, out);
         this.vertex(d, in);
      }

      private void beam(Vec3 a, Vec3 b, double radius, int color, boolean luminous) {
         if (!this.glow || luminous) {
            Vec3 direction = b.subtract(a);
            if (!(direction.lengthSqr() < 1.0E-10) && !(radius < 1.0E-4)) {
               direction = direction.normalize();
               Vec3 u = direction.cross(Math.abs(direction.y) > 0.9 ? BlockSelectorRenderer.X : BlockSelectorRenderer.Y).normalize();
               Vec3 v = direction.cross(u).normalize();
               if (this.glow) {
                  Vec3 side = direction.cross(this.eye.subtract(a.lerp(b, (double)0.5F)));
                  side = (side.lengthSqr() < 1.0E-9 ? u : side.normalize()).scale(radius * (double)4.0F + 0.005);
                  this.gradient(a, a.add(side), b.add(side), b, color, 0.22F, 0.0F);
                  this.gradient(b, b.subtract(side), a.subtract(side), a, color, 0.22F, 0.0F);
               } else {
                  this.beamSurface(a, b, u, v, radius, color, 1.0F, !luminous);
               }

            }
         }
      }

      private void beamSurface(Vec3 a, Vec3 b, Vec3 u, Vec3 v, double radius, int color, float opacity, boolean shade) {
         for(int i = 0; i < 8; ++i) {
            double cp = COS[i] * radius, sp = SIN[i] * radius, cq = COS[i + 1] * radius, sq = SIN[i + 1] * radius;
            double px = u.x * cp + v.x * sp, py = u.y * cp + v.y * sp, pz = u.z * cp + v.z * sp;
            double qx = u.x * cq + v.x * sq, qy = u.y * cq + v.y * sq, qz = u.z * cq + v.z * sq;
            int tint = shade ? darken(color, (float)((double)1.0F - BlockSelectorRenderer.FACET_LIGHT[i])) : color;
            int argb = Colors.withAlpha(tint, opacity * this.alpha);
            this.vertex(a.x + px, a.y + py, a.z + pz, argb);
            this.vertex(a.x + qx, a.y + qy, a.z + qz, argb);
            this.vertex(b.x + qx, b.y + qy, b.z + qz, argb);
            this.vertex(b.x + px, b.y + py, b.z + pz, argb);
            this.vertex(a, argb);
            this.vertex(a, argb);
            this.vertex(a.x + qx, a.y + qy, a.z + qz, argb);
            this.vertex(a.x + px, a.y + py, a.z + pz, argb);
            this.vertex(b, argb);
            this.vertex(b, argb);
            this.vertex(b.x + px, b.y + py, b.z + pz, argb);
            this.vertex(b.x + qx, b.y + qy, b.z + qz, argb);
         }

      }

      private void crystal(Vec3 center, Vec3 axis, Vec3 u, Vec3 v, double radius, double length, double angle, int color) {
         if (this.glow) {
            for(int i = 0; i < 16; ++i) {
               Vec3 p = BlockSelectorRenderer.ellipse(center, u, v, radius * (double)3.0F, radius * (double)3.0F, (double)i * (Math.PI * 2D) / (double)16.0F);
               Vec3 q = BlockSelectorRenderer.ellipse(center, u, v, radius * (double)3.0F, radius * (double)3.0F, (double)(i + 1) * (Math.PI * 2D) / (double)16.0F);
               this.gradient(center, p, q, center, color, 0.26F, 0.0F);
            }

         } else {
            Vec3 tip = center.add(axis.scale(length));
            Vec3 bottom = center.subtract(axis.scale(length));

            for(int i = 0; i < 4; ++i) {
               Vec3 p = BlockSelectorRenderer.ellipse(center, u, v, radius, radius, angle + (double)i * (Math.PI * 2D) / (double)4.0F);
               Vec3 q = BlockSelectorRenderer.ellipse(center, u, v, radius, radius, angle + (double)(i + 1) * (Math.PI * 2D) / (double)4.0F);
               this.quad(tip, tip, p, q, lighten(darken(color, (float)i * 0.12F), 0.12F), 1.0F);
               this.quad(bottom, bottom, q, p, darken(color, 0.2F + (float)i * 0.1F), 1.0F);
            }

         }
      }

      private void arc(Vec3 center, Vec3 u, Vec3 v, double rx, double ry, double width, double depth, double start, double sweep, int color) {
         Vec3 normal = u.cross(v).normalize();
         // 40 per turn: the arcs span a few dozen pixels; 96 cost a sixth of the frame for no visible gain.
         int segments = Math.max(3, (int)Math.ceil(Math.abs(sweep) / (Math.PI * 2D) * (double)40.0F));

         Vec3 p = BlockSelectorRenderer.ellipse(center, u, v, rx, ry, start);
         Vec3 ra = u.scale(Math.cos(start)).add(v.scale(Math.sin(start)));

         for(int i = 0; i < segments; ++i) {
            double b = start + sweep * (double)(i + 1) / (double)segments;
            Vec3 q = BlockSelectorRenderer.ellipse(center, u, v, rx, ry, b);
            Vec3 rb = u.scale(Math.cos(b)).add(v.scale(Math.sin(b)));
            if (this.glow) {
               double outer = width * (double)5.0F + 0.008;
               this.gradient(p, p.add(ra.scale(outer)), q.add(rb.scale(outer)), q, color, 0.2F, 0.0F);
               this.gradient(q, q.subtract(rb.scale(outer)), p.subtract(ra.scale(outer)), p, color, 0.2F, 0.0F);
            } else {
               for(int side = 0; side < 8; ++side) {
                  double w0 = COS[side] * width, d0 = SIN[side] * depth, w1 = COS[side + 1] * width, d1 = SIN[side + 1] * depth;
                  double p0x = p.x + ra.x * w0 + normal.x * d0, p0y = p.y + ra.y * w0 + normal.y * d0, p0z = p.z + ra.z * w0 + normal.z * d0;
                  double p1x = p.x + ra.x * w1 + normal.x * d1, p1y = p.y + ra.y * w1 + normal.y * d1, p1z = p.z + ra.z * w1 + normal.z * d1;
                  double q0x = q.x + rb.x * w0 + normal.x * d0, q0y = q.y + rb.y * w0 + normal.y * d0, q0z = q.z + rb.z * w0 + normal.z * d0;
                  double q1x = q.x + rb.x * w1 + normal.x * d1, q1y = q.y + rb.y * w1 + normal.y * d1, q1z = q.z + rb.z * w1 + normal.z * d1;
                  int argb = Colors.withAlpha(darken(color, (float)((double)1.0F - BlockSelectorRenderer.FACET_LIGHT[side])), this.alpha);
                  this.vertex(p0x, p0y, p0z, argb);
                  this.vertex(p1x, p1y, p1z, argb);
                  this.vertex(q1x, q1y, q1z, argb);
                  this.vertex(q0x, q0y, q0z, argb);
                  if (i == 0) {
                     this.vertex(p, argb);
                     this.vertex(p, argb);
                     this.vertex(p1x, p1y, p1z, argb);
                     this.vertex(p0x, p0y, p0z, argb);
                  }

                  if (i == segments - 1) {
                     this.vertex(q, argb);
                     this.vertex(q, argb);
                     this.vertex(q0x, q0y, q0z, argb);
                     this.vertex(q1x, q1y, q1z, argb);
                  }
               }
            }
            p = q;
            ra = rb;
         }

      }
   }
}
