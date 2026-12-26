package dev.nocturne.client.mixin;

import com.google.common.collect.Lists;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.GlyphProvider;
import dev.nocturne.client.core.Nocturne;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/** Nocturne's fonts get their textures and character tables when they are first drawn, not each time resources load. */
@Mixin(FontManager.class)
public abstract class FontManagerMixin {
	@Unique
	private final Map<Identifier, List<GlyphProvider.Conditional>> nocturne$later = new HashMap<>();
	@Shadow
	@Final
	private Map<Identifier, FontSet> fontSets;

	@Shadow
	private FontSet createFontSet(Identifier id, List<GlyphProvider.Conditional> providers, Set<FontOption> options) {
		throw new AssertionError();
	}

	@Shadow
	private static Set<FontOption> getFontOptions(Options options) {
		throw new AssertionError();
	}

	@WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Ljava/util/Map;forEach(Ljava/util/function/BiConsumer;)V"))
	private void nocturne$putOff(Map<Identifier, List<GlyphProvider.Conditional>> fonts, BiConsumer<Identifier, List<GlyphProvider.Conditional>> create, Operation<Void> original) {
		nocturne$later.clear();
		BiConsumer<Identifier, List<GlyphProvider.Conditional>> others = (id, providers) -> {
			if (id.getNamespace().equals(Nocturne.MOD_ID)) nocturne$later.put(id, providers);
			else create.accept(id, providers);
		};
		original.call(fonts, others);
	}

	@Inject(method = "getFontSetRaw", at = @At("HEAD"))
	private void nocturne$now(Identifier id, CallbackInfoReturnable<FontSet> cir) {
		List<GlyphProvider.Conditional> providers = nocturne$later.remove(id);
		if (providers != null) fontSets.put(id, createFontSet(id, Lists.reverse(providers), getFontOptions(Minecraft.getInstance().options)));
	}
}
