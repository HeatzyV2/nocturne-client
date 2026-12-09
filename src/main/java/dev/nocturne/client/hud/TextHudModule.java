package dev.nocturne.client.hud;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.EnumSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * A single-line "label value" HUD element (FPS, ping, CPS...). The value string is recomputed only on ticks and
 * only re-allocated when it actually changes.
 */
public abstract class TextHudModule extends HudModule {
	public enum LabelMode { LABEL_FIRST, VALUE_FIRST, VALUE_ONLY }

	protected final EnumSetting<LabelMode> labelMode;
	private String value = "";

	protected TextHudModule(String id, ModuleCategory category, char icon, boolean defaultEnabled,
							HudAnchor anchor, double x, double y) {
		super(id, category, icon, defaultEnabled, anchor, x, y);
		labelMode = settings.choice("label_mode", LabelMode.LABEL_FIRST);
	}

	/** Compute the current value. Called on ticks only. */
	protected abstract String computeValue(Minecraft mc);

	/** Value shown in the HUD editor when there is no real data. */
	protected abstract String previewValue();

	protected String label() {
		return Lang.t("nocturne.hud.label." + id());
	}

	@Override
	public void update(Minecraft mc) {
		String next = computeValue(mc);
		if (!next.equals(value)) value = next;
	}

	@Override
	public void preview() {
		value = previewValue();
	}

	protected final String value() {
		return value;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return switch (labelMode.value()) {
			case VALUE_ONLY -> ctx.width(value);
			default -> ctx.width(label()) + gap(ctx) + ctx.width(value);
		};
	}

	private static float gap(HudContext ctx) {
		return ctx.minecraftFont() ? 4 : 3.5f;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return ctx.capHeight();
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		float lineW = contentWidth(ctx);
		float cx = hud.alignX(x, width, lineW);
		switch (labelMode.value()) {
			case VALUE_ONLY -> ctx.text(value, cx, y, ctx.textColor());
			case LABEL_FIRST -> {
				String label = label();
				ctx.text(label, cx, y, ctx.accentColor());
				ctx.text(value, cx + ctx.width(label) + gap(ctx), y, ctx.textColor());
			}
			case VALUE_FIRST -> {
				ctx.text(value, cx, y, ctx.textColor());
				ctx.text(label(), cx + ctx.width(value) + gap(ctx), y, ctx.accentColor());
			}
		}
	}
}
