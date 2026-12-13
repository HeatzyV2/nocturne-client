package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/**
 * First-person swing shape and timing (ported from 67Client; see HandAnimationsMixin). Swing speed and hand position
 * stay in the Swing Speed and Viewmodel modules.
 */
public final class AnimationsModule extends Module {
	public enum SwingStyle { VANILLA, SMOOTH, SNAPPY, HEAVY }

	public enum SwingMotion { VANILLA, COMPACT, ROTATE, STATIC }

	private final EnumSetting<SwingMotion> swingMotion = settings.choice("swing_motion", SwingMotion.VANILLA);
	private final EnumSetting<SwingStyle> swingStyle = settings.choice("swing_style", SwingStyle.VANILLA);
	private final NumberSetting swingForce = settings.number("swing_force", 1, 0, 3, 0.1).unit("x");
	private final NumberSetting swingArc = settings.number("swing_arc", 100, 0, 100, 5).unit("%");
	private final NumberSetting pitchMovement = settings.number("pitch_movement", 35, -90, 90, 5).unit("°");
	private final BoolSetting noReequip = settings.bool("no_reequip", true);

	public AnimationsModule() {
		super("animations", ModuleCategory.VISUAL, Icons.ZAP, false);
		swingStyle.visibleWhen(() -> motion() == SwingMotion.COMPACT || motion() == SwingMotion.ROTATE);
		swingForce.visibleWhen(() -> motion() == SwingMotion.COMPACT || motion() == SwingMotion.ROTATE);
		swingArc.visibleWhen(() -> motion() == SwingMotion.COMPACT || motion() == SwingMotion.ROTATE);
		pitchMovement.visibleWhen(this::isRotateMotion);
	}

	public SwingMotion motion() {
		return swingMotion.value();
	}

	public boolean isRotateMotion() {
		return motion() == SwingMotion.ROTATE;
	}

	public float remapSwingProgress(float progress) {
		return Math.min(1.0F, styleCurve(swingStyle.value(), Math.clamp(progress, 0.0F, 1.0F)) * swingForce.floatValue());
	}

	public float pitchSwingOffset(float progress) {
		float p = styleCurve(swingStyle.value(), Math.clamp(progress, 0.0F, 1.0F));
		return pitchMovement.floatValue() * swingArcScale() * swingForce.floatValue() * (float) Math.sin(Math.PI * p);
	}

	public float swingArcScale() {
		return swingArc.floatValue() / 100.0F;
	}

	public boolean keepsItemRaised() {
		return isRotateMotion() || noReequip.value();
	}

	static float styleCurve(SwingStyle style, float progress) {
		return switch (style) {
			case SMOOTH -> 0.5F - 0.5F * (float) Math.cos(Math.PI * progress);
			case SNAPPY -> 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
			case HEAVY -> progress * progress;
			case VANILLA -> progress;
		};
	}
}
