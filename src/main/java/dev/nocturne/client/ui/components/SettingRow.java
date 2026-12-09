package dev.nocturne.client.ui.components;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.module.setting.Setting;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Arrays;
import java.util.List;

/** Label, optional description and the matching control for one setting. */
public final class SettingRow {
	public final Setting<?> setting;
	public final Widget control;
	private final float controlWidth;

	@SuppressWarnings({"unchecked", "rawtypes"})
	public SettingRow(Setting<?> setting) {
		this.setting = setting;
		if (setting instanceof BoolSetting b) {
			control = new Toggle(b::value, b::set);
			controlWidth = Toggle.WIDTH;
		} else if (setting instanceof NumberSetting n && n.max() - n.min() > 1000) {
			control = new NumberField(n, 1);
			controlWidth = 96;
		} else if (setting instanceof NumberSetting n) {
			control = new Slider(n);
			controlWidth = 150;
		} else if (setting instanceof EnumSetting e) {
			List<Enum<?>> values = Arrays.asList((Enum<?>[]) e.values());
			if (values.size() <= 3 && maxLabel(values) <= 40) {
				control = new Segmented<Enum<?>>(values, () -> (Enum<?>) e.get(), v -> e.set((Enum) v), v -> Lang.t(EnumSetting.labelKey(v)));
				controlWidth = 150;
			} else {
				control = new Dropdown<Enum<?>>(() -> values, () -> (Enum<?>) e.get(), v -> e.set((Enum) v), v -> Lang.t(EnumSetting.labelKey(v)));
				controlWidth = 120;
			}
		} else if (setting instanceof ColorSetting c) {
			control = new ColorButton(c);
			controlWidth = c.hasAlpha() ? 100 : 86;
		} else if (setting instanceof KeySetting k) {
			control = new KeybindButton(k);
			controlWidth = 96;
		} else {
			throw new IllegalArgumentException("Unsupported setting " + setting.getClass());
		}
	}

	private static float maxLabel(List<Enum<?>> values) {
		float max = 0;
		for (Enum<?> v : values) max = Math.max(max, Text.width(Lang.t(EnumSetting.labelKey(v)), FontRole.MEDIUM));
		return max;
	}

	/** Specific key first (nocturne.module.zoom.factor), then the shared one (nocturne.setting.factor). */
	public String label() {
		String key = setting.translationKey();
		if (!Lang.has(key) && Lang.has(genericKey())) key = genericKey();
		return Lang.t(key);
	}

	public String description() {
		String key = setting.translationKey() + ".desc";
		if (Lang.has(key)) return Lang.t(key);
		if (!Lang.has(setting.translationKey()) && Lang.has(genericKey() + ".desc")) return Lang.t(genericKey() + ".desc");
		return null;
	}

	private String genericKey() {
		return "nocturne.setting." + setting.id();
	}

	public float height(boolean compact) {
		return description() != null ? (compact ? 30 : 34) : (compact ? 22 : 26);
	}

	/** Height of the stacked layout used by narrow panels. Toggles stay on one line. */
	public float stackedHeight() {
		return control instanceof Toggle ? 20 : 34;
	}

	/** Narrow layout: label on its own line, control across the full width below it. */
	public void renderStacked(GuiGraphics g, float x, float y, float w, double mx, double my) {
		if (control instanceof Toggle) {
			control.bounds(x + w - Toggle.WIDTH, y + 2, Toggle.WIDTH, 16);
			Text.drawMiddle(g, Text.ellipsize(label(), FontRole.BODY, w - Toggle.WIDTH - 8), FontRole.BODY, x, y, 20, Theme.TEXT_SECONDARY);
		} else {
			Text.draw(g, Text.ellipsize(label(), FontRole.BODY, w), FontRole.BODY, x, y + 3, Theme.TEXT_SECONDARY);
			float cw = control instanceof ColorButton ? controlWidth : w;
			control.bounds(x, y + 13, cw, 18);
		}
		control.render(g, mx, my);
	}

	/** Lays out and draws the row at the given position. */
	public void render(GuiGraphics g, float x, float y, float w, boolean compact, double mx, double my) {
		float h = height(compact);
		float cw = controlWidth;
		float controlH = control instanceof Toggle ? Toggle.HEIGHT + 4 : 18;
		control.bounds(x + w - cw, y + (h - controlH) / 2f, cw, controlH);
		float labelW = w - cw - 12;
		String desc = description();
		if (desc == null) {
			Text.drawMiddle(g, Text.ellipsize(label(), FontRole.MEDIUM, labelW), FontRole.MEDIUM, x, y, h, Theme.TEXT_PRIMARY);
		} else {
			float top = y + (h - 6 - Text.capHeight(FontRole.MEDIUM) - Text.capHeight(FontRole.SMALL)) / 2f;
			Text.draw(g, Text.ellipsize(label(), FontRole.MEDIUM, labelW), FontRole.MEDIUM, x, top, Theme.TEXT_PRIMARY);
			Text.draw(g, Text.ellipsize(desc, FontRole.SMALL, labelW), FontRole.SMALL, x, top + Text.capHeight(FontRole.MEDIUM) + 6, Theme.TEXT_SECONDARY);
		}
		control.render(g, mx, my);
	}
}
