package dev.nocturne.client.mixin;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** The cubes of a model part: CS Knives reads the arm cube to place the fist on the knife grip. */
@Mixin(ModelPart.class)
public interface ModelPartCubesAccessor {
	@Accessor("cubes")
	List<ModelPart.Cube> nocturne$cubes();
}
