package dev.nocturne.client.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the dance rigs split arms and legs into upper and lower halves. */
@Mixin(ModelPart.class)
public interface EmoteModelPartAccessor {
	@Accessor("cubes")
	List<ModelPart.Cube> nocturne$emoteCubes();

	@Accessor("children")
	Map<String, ModelPart> nocturne$emoteChildren();

	@Mutable
	@Accessor("children")
	void nocturne$emoteChildren(Map<String, ModelPart> children);
}
