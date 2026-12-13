package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.outline.selector.BlockSelectorRenderer;
import dev.nocturne.client.outline.selector.BlockSelectorState;
import dev.nocturne.client.ui.Icons;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Replaces the vanilla outline of the targeted block (hidden by LevelRendererMixin) with an animated 3D selector
 * ported from 67Client: sculpted corners, orbit rings, sparkles and a reticle on the face you look at.
 */
public final class BlockOutlineModule extends Module {
	public enum SelectorStyle { PRISM, ORBIT, FOCUS }

	public enum SelectorAnimation { ORBIT, PULSE, GRADIENT_FLOW, STATIC }

	public final EnumSetting<SelectorStyle> style = settings.choice("style", SelectorStyle.PRISM);
	public final BoolSetting rainbow = settings.bool("rainbow", false);
	public final ColorSetting color = settings.color("color", 0xFFFF3E9C, false);
	public final ColorSetting accentColor = settings.color("accent_color", 0xFF73E8FF, false);
	public final NumberSetting glow = settings.number("glow", 55, 0, 100, 5).unit("%");
	public final NumberSetting thickness = settings.number("thickness", 2.5, 1, 6, 0.5);
	public final NumberSetting scale = settings.number("scale", 100, 60, 150, 5).unit("%");
	public final NumberSetting spacing = settings.number("spacing", 4, 1, 12, 1).unit(" cm");
	public final NumberSetting opacity = settings.number("selector_opacity", 95, 20, 100, 5).unit("%");
	public final EnumSetting<SelectorAnimation> animation = settings.choice("animation", SelectorAnimation.ORBIT);
	public final NumberSetting animationSpeed = settings.number("animation_speed", 1, 0, 3, 0.1).unit("x");
	public final BoolSetting transitions = settings.bool("transitions", true);
	public final BoolSetting faceMarker = settings.bool("face_marker", true);
	public final BoolSetting orbitRings = settings.bool("orbit_rings", true);
	public final BoolSetting sparkles = settings.bool("sparkles", true);
	public final BlockSelectorState selector = new BlockSelectorState();

	public BlockOutlineModule() {
		super("block_outline", ModuleCategory.VISUAL, Icons.LAYOUT_GRID, false);
		color.visibleWhen(() -> !rainbow.value());
		accentColor.visibleWhen(() -> !rainbow.value());
		animationSpeed.visibleWhen(() -> animation.value() != SelectorAnimation.STATIC);
		transitions.visibleWhen(() -> animation.value() != SelectorAnimation.STATIC && animationSpeed.value() > 0);
		orbitRings.visibleWhen(() -> style.value() != SelectorStyle.FOCUS);
		sparkles.visibleWhen(() -> style.value() != SelectorStyle.FOCUS && orbitRings.value());
		// The Nocturne 1.1 animated outline (BlockOutlineMixin) stays off: this selector replaces it.
		dev.nocturne.client.module.ported.PortedSync.bind(this,
				() -> dev.nocturne.client.config.NocturneClientConfig.getInstance().setBlockOutlineEnabled(false));
		WorldRenderEvents.END_MAIN.register(context -> {
			if (context.matrices() == null || !(context.consumers() instanceof MultiBufferSource.BufferSource buffers)) return;
			try {
				BlockSelectorRenderer.render(buffers, context.matrices(), context.worldState(), this);
			} catch (RuntimeException e) {
				selector.clear();
				dev.nocturne.client.core.Nocturne.LOG.error("Block outline could not render", e);
			}
		});
	}

	/** Whether the vanilla outline is hidden. */
	public boolean replacesVanilla() {
		return isEnabled();
	}
}
