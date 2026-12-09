package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

/**
 * Restyles the outline of the targeted block (see LevelRendererMixin): colour, thickness and an optional
 * translucent fill. The high-contrast accessibility outline is left untouched.
 */
public final class BlockOutlineModule extends Module {
	public enum ColorSource { THEME, CUSTOM }

	private final EnumSetting<ColorSource> source = settings.choice("color_source", ColorSource.THEME);
	private final ColorSetting color = settings.color("color", 0xFFFFFFFF, false);
	private final NumberSetting opacity = settings.number("opacity", 0.8, 0.1, 1.0, 0.05);
	private final NumberSetting thickness = settings.number("thickness", 2.5, 1.0, 6.0, 0.5);
	private final BoolSetting fill = settings.bool("fill", false);
	private final NumberSetting fillOpacity = settings.number("fill_opacity", 0.15, 0.05, 0.6, 0.05);
	// Animated outline styles ported from Nocturne 1.1 (drawn by BlockOutlineMixin instead of the line above).
	private final BoolSetting effect = settings.bool("effect", false);
	private final EnumSetting<dev.nocturne.client.outline.BlockOutlineStyle> effectStyle =
			settings.choice("effect_style", dev.nocturne.client.outline.BlockOutlineStyle.LUMINOUS_SPARK);
	private final EnumSetting<dev.nocturne.client.outline.BlockOutlineColor> effectColor =
			settings.choice("effect_color", dev.nocturne.client.outline.BlockOutlineColor.NEON_CYAN);
	private final NumberSetting effectGlow = settings.number("effect_glow", 1.0, 0.0, 2.0, 0.05);

	public BlockOutlineModule() {
		super("block_outline", ModuleCategory.VISUAL, Icons.LAYOUT_GRID, false);
		color.visibleWhen(() -> !effect.value() && source.value() == ColorSource.CUSTOM);
		fillOpacity.visibleWhen(() -> !effect.value() && fill.value());
		source.visibleWhen(() -> !effect.value());
		opacity.visibleWhen(() -> !effect.value());
		fill.visibleWhen(() -> !effect.value());
		effectStyle.visibleWhen(effect::value);
		effectColor.visibleWhen(effect::value);
		effectGlow.visibleWhen(effect::value);
		dev.nocturne.client.module.ported.PortedSync.bind(this, () -> {
			dev.nocturne.client.config.NocturneClientConfig c = dev.nocturne.client.config.NocturneClientConfig.getInstance();
			c.setBlockOutlineStyle(effectStyle.value());
			c.setBlockOutlineColor(effectColor.value());
			c.setBlockOutlineWidth(thickness.floatValue());
			c.setBlockOutlineGlowIntensity(effectGlow.floatValue());
			c.setBlockOutlineEnabled(isEnabled() && effect.value());
		});
	}

	private int baseColor() {
		return source.value() == ColorSource.THEME ? Theme.accent() : color.argb();
	}

	/** Outline colour, or the vanilla one when disabled. */
	public int lineColor(int vanilla) {
		return active() ? Colors.withAlpha(baseColor(), opacity.floatValue()) : vanilla;
	}

	/** Line width, or the vanilla one when disabled. */
	public float lineWidth(float vanilla) {
		return active() ? thickness.floatValue() : vanilla;
	}

	public boolean fills() {
		return active() && fill.value();
	}

	/** Enabled, and the ported Nocturne 1.1 block outline is not drawing instead. */
	private boolean active() {
		return isEnabled() && !dev.nocturne.client.core.PortBridge.blockOutline();
	}

	/** Translucent faces over every box of the outline shape (QUADS, POSITION_COLOR). */
	public void renderFill(PoseStack poseStack, VertexConsumer consumer, VoxelShape shape, BlockPos pos, double camX, double camY, double camZ) {
		int argb = Colors.withAlpha(baseColor(), fillOpacity.floatValue());
		Matrix4f m = poseStack.last().pose();
		float ox = (float) (pos.getX() - camX), oy = (float) (pos.getY() - camY), oz = (float) (pos.getZ() - camZ);
		final float e = 0.002f;
		shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> {
			float ax = ox + (float) x0 - e, ay = oy + (float) y0 - e, az = oz + (float) z0 - e;
			float bx = ox + (float) x1 + e, by = oy + (float) y1 + e, bz = oz + (float) z1 + e;
			quad(consumer, m, argb, ax, ay, az, bx, ay, az, bx, ay, bz, ax, ay, bz); // bottom
			quad(consumer, m, argb, ax, by, az, ax, by, bz, bx, by, bz, bx, by, az); // top
			quad(consumer, m, argb, ax, ay, az, ax, by, az, bx, by, az, bx, ay, az); // north
			quad(consumer, m, argb, ax, ay, bz, bx, ay, bz, bx, by, bz, ax, by, bz); // south
			quad(consumer, m, argb, ax, ay, az, ax, ay, bz, ax, by, bz, ax, by, az); // west
			quad(consumer, m, argb, bx, ay, az, bx, by, az, bx, by, bz, bx, ay, bz); // east
		});
	}

	private static void quad(VertexConsumer c, Matrix4f m, int argb,
			float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
		c.addVertex(m, x0, y0, z0).setColor(argb);
		c.addVertex(m, x1, y1, z1).setColor(argb);
		c.addVertex(m, x2, y2, z2).setColor(argb);
		c.addVertex(m, x3, y3, z3).setColor(argb);
	}
}
