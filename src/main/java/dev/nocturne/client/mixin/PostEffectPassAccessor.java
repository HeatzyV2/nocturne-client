package dev.nocturne.client.mixin;

import com.mojang.blaze3d.buffers.GpuBuffer;
import java.util.Map;
import net.minecraft.client.renderer.PostPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PostPass.class)
public interface PostEffectPassAccessor {
   @Accessor("customUniforms")
   Map<String, GpuBuffer> nocturne$getUniformBuffers();
}
