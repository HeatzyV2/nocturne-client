package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import java.util.SequencedMap;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BufferSource.class)
public interface VertexConsumerProviderImmediateAccessor {
   @Accessor("fixedBuffers")
   SequencedMap<RenderType, ByteBufferBuilder> nocturne$getLayerBuffers();
}
