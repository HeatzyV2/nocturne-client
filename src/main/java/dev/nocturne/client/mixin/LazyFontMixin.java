package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.GlyphProvider;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.ui.typography.LazyFont;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Nocturne's own fonts are opened when they are first drawn, not each time resources load. */
@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class LazyFontMixin {
	@Shadow
	@Final
	private Identifier location;

	@WrapMethod(method = "load")
	private GlyphProvider nocturne$later(ResourceManager resources, Operation<GlyphProvider> open) {
		return location.getNamespace().equals(Nocturne.MOD_ID) ? new LazyFont(() -> open.call(resources)) : open.call(resources);
	}
}
