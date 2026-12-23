package dev.nocturne.client.motionblur;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.GpuBuffer.MappedView;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.nocturne.client.NocturneClientMod;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.mixin.PostEffectPassAccessor;
import dev.nocturne.client.mixin.PostEffectProcessorAccessor;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public final class NaturalMotionBlurController {
   private static final Identifier VELOCITY_POST_ID = Identifier.fromNamespaceAndPath("nocturne_blur", "velocity_post");
   private static final String UBO_KEY = "PostRenderBlurUniforms";
   private static final int UBO_SIZE = 288;
   private static final Matrix4f prevModelView = new Matrix4f();
   private static final Matrix4f prevProjection = new Matrix4f();
   private static final Matrix4f mvInverse = new Matrix4f();
   private static final Matrix4f projInverse = new Matrix4f();
   private static double prevCamX;
   private static double prevCamY;
   private static double prevCamZ;
   private static float frameDx;
   private static float frameDy;
   private static float frameDz;
   private static boolean hasPrevFrame = false;
   private static GraphicsResourceAllocator currentAllocator;
   private static GpuBuffer managedUbo;
   private static PostChain lastProcessor;
   private static boolean loggedError = false;

   private NaturalMotionBlurController() {
   }

   public static void onRenderWorldHead(GraphicsResourceAllocator allocator, Matrix4fc modelView, Matrix4fc projection, double camX, double camY, double camZ) {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (!dev.nocturne.client.core.PerformanceMode.active() && cfg.isMotionBlurEnabled() && !(cfg.getMotionBlurStrength() <= 0.01F)) {
         currentAllocator = allocator;
         modelView.invert(mvInverse);
         projection.invert(projInverse);
         if (!hasPrevFrame) {
            frameDx = 0.0F;
            frameDy = 0.0F;
            frameDz = 0.0F;
            prevModelView.set(modelView);
            prevProjection.set(projection);
         } else {
            frameDx = (float)(camX - prevCamX);
            frameDy = (float)(camY - prevCamY);
            frameDz = (float)(camZ - prevCamZ);
         }
      } else {
         currentAllocator = null;
         rememberFrame(modelView, projection, camX, camY, camZ);
      }
   }

   public static void onRenderWorldTail(Matrix4fc modelView, Matrix4fc projection, double camX, double camY, double camZ) {
      try {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (!cfg.isMotionBlurEnabled() || cfg.getMotionBlurStrength() <= 0.01F || currentAllocator == null) {
            return;
         }

         Minecraft mc = Minecraft.getInstance();
         if (mc == null || mc.getMainRenderTarget() == null || mc.getShaderManager() == null) {
            return;
         }

         PostChain processor = mc.getShaderManager().getPostChain(VELOCITY_POST_ID, LevelTargetBundle.MAIN_TARGETS);
         if (processor == null) {
            return;
         }

         List<PostPass> passes = ((PostEffectProcessorAccessor)processor).nocturne$getPasses();
         if (passes == null || passes.isEmpty()) {
            return;
         }

         Map<String, GpuBuffer> uniforms = ((PostEffectPassAccessor)passes.getFirst()).nocturne$getUniformBuffers();
         if (uniforms.containsKey("PostRenderBlurUniforms")) {
            GpuBuffer ubo = ensureUbo(processor, uniforms);
            float viewW = mc.getMainRenderTarget().width;
            float viewH = mc.getMainRenderTarget().height;
            float strength = Mth.clamp(cfg.getMotionBlurStrength(), 0.05F, 2.0F);
            int samples = Math.max(4, Math.min(32, cfg.getMotionBlurSamples()));

            try (MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(ubo, false, true)) {
               Std140Builder b = Std140Builder.intoBuffer(view.data());
               b.putMat4f(mvInverse);
               b.putMat4f(projInverse);
               b.putMat4f(prevModelView);
               b.putMat4f(prevProjection);
               b.putVec3(frameDx, frameDy, frameDz);
               b.putVec2(viewW, viewH);
               b.putFloat(strength);
               b.putInt(samples);
            }

            processor.process(mc.getMainRenderTarget(), currentAllocator);
            loggedError = false;
            return;
         }
      } catch (Throwable t) {
         resetUbo();
         if (!loggedError) {
            loggedError = true;
            NocturneClientMod.LOGGER.warn("[Nocturne MotionBlur] Post-effect pass skipped: {}", t.getMessage());
         }

         return;
      } finally {
         currentAllocator = null;
         rememberFrame(modelView, projection, camX, camY, camZ);
      }
   }

   private static GpuBuffer ensureUbo(PostChain processor, Map<String, GpuBuffer> uniforms) {
      if (managedUbo == null || managedUbo.isClosed() || lastProcessor != processor) {
         resetUbo();
         managedUbo = RenderSystem.getDevice().createBuffer(() -> "Nocturne MotionBlur UBO", 130, 288L);
         lastProcessor = processor;
      }

      uniforms.put("PostRenderBlurUniforms", managedUbo);
      return managedUbo;
   }

   private static void resetUbo() {
      if (managedUbo != null) {
         try {
            if (!managedUbo.isClosed()) {
               managedUbo.close();
            }
         } catch (Throwable var1) {
         }

         managedUbo = null;
      }

      lastProcessor = null;
   }

   private static void rememberFrame(Matrix4fc modelView, Matrix4fc projection, double camX, double camY, double camZ) {
      prevModelView.set(modelView);
      prevProjection.set(projection);
      prevCamX = camX;
      prevCamY = camY;
      prevCamZ = camZ;
      hasPrevFrame = true;
   }

   public static void reset() {
      hasPrevFrame = false;
      currentAllocator = null;
   }
}
