package dev.nocturne.client.ui.theme;

import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.module.setting.SettingGroup;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.typography.FontFamily;
import dev.nocturne.client.ui.typography.Text;

/** Global look and feel. The official palette is the default; {@link #resetToDefault()} restores it. */
public final class Appearance extends SettingGroup {
	public enum Density { COMFORTABLE, COMPACT }

	public enum HudFont { GEIST, GEIST_MONO, INTER, MINECRAFT }

	public enum IconStyle { TINTED, MONOCHROME }

	public enum ToggleStyle { MODERN, CLASSIC }

	public enum AmbientMode { THEME, CUSTOM, TWO_COLOR }

	public final EnumSetting<ThemePreset> theme = choice("theme", ThemePreset.NOCTURNE);
	public final ColorSetting accent = color("accent", Theme.PRIMARY, false);
	public final ColorSetting accent2 = color("accent2", Theme.SECONDARY, false);

	// Ambient background glow (SwiftClient-inspired expansion)
	public final BoolSetting ambient = bool("ambient", true);
	public final EnumSetting<AmbientMode> ambientMode = choice("ambient_mode", AmbientMode.THEME);
	public final ColorSetting ambientPrimary = color("ambient_primary", 0xFF4F8CFF, false);
	public final ColorSetting ambientSecondary = color("ambient_secondary", 0xFFC087FF, false);
	public final NumberSetting ambientIntensity = number("ambient_intensity", 1.0, 0.0, 2.0, 0.1);
	public final NumberSetting ambientOpacity = number("ambient_opacity", 0.6, 0.0, 1.0, 0.05);
	public final NumberSetting ambientRadius = number("ambient_radius", 1.0, 0.5, 2.0, 0.05);
	public final BoolSetting ambientAnimation = bool("ambient_animation", true);

	public final NumberSetting glassOpacity = number("glass_opacity", 0.86, 0.6, 1.0, 0.02);
	public final NumberSetting uiScale = number("ui_scale", 1.0, 0.75, 1.5, 0.25);
	public final NumberSetting animationSpeed = number("animation_speed", 1.0, 0.0, 2.0, 0.1);
	public final EnumSetting<Density> density = choice("density", Density.COMFORTABLE);
	public final EnumSetting<ToggleStyle> toggleStyle = choice("toggle_style", ToggleStyle.MODERN);
	public final EnumSetting<FontFamily> uiFont = choice("ui_font", FontFamily.GEIST);
	public final BoolSetting blur = bool("background_blur", true);
	public final BoolSetting seeThrough = bool("see_through", false);
	// Module appearance
	public final BoolSetting showDescriptions = bool("show_descriptions", true);
	public final EnumSetting<IconStyle> iconStyle = choice("icon_style", IconStyle.TINTED);
	// HUD appearance (defaults inherited by every HUD element)
	public final EnumSetting<HudFont> hudFont = choice("hud_font", HudFont.GEIST);
	public final ColorSetting hudText = color("hud_text", Theme.TEXT_PRIMARY, false);
	public final ColorSetting hudBackground = color("hud_background", 0x8C09090F, true);
	public final NumberSetting hudRadius = number("hud_radius", 3, 0, 8, 0.5);
	public final BoolSetting hudShadow = bool("hud_shadow", false);

	public Appearance() {
		super("nocturne.appearance");
		theme.onChange(v -> applyTheme());
		accent.onChange(v -> applyTheme());
		accent2.onChange(v -> applyTheme());
		accent.visibleWhen(() -> theme.value() == ThemePreset.CUSTOM);
		accent2.visibleWhen(() -> theme.value() == ThemePreset.CUSTOM);
		ambientMode.visibleWhen(ambient::value);
		ambientIntensity.visibleWhen(ambient::value);
		ambientOpacity.visibleWhen(ambient::value);
		ambientRadius.visibleWhen(ambient::value);
		ambientAnimation.visibleWhen(ambient::value);
		ambientPrimary.visibleWhen(() -> ambient.value() && ambientMode.value() != AmbientMode.THEME);
		ambientSecondary.visibleWhen(() -> ambient.value() && ambientMode.value() == AmbientMode.TWO_COLOR);
		glassOpacity.visibleWhen(seeThrough::value);
		animationSpeed.onChange(v -> Anim.setSpeed(v.floatValue()));
		uiFont.onChange(Text::setFamily);
	}

	/** Pushes every value into the services that cache them. */
	public void applyAll() {
		applyTheme();
		Anim.setSpeed(animationSpeed.floatValue());
		Text.setFamily(uiFont.value());
	}

	public void resetToDefault() {
		resetAll();
		applyAll();
	}

	private void applyTheme() {
		Theme.apply(theme.value(), accent.argb(), accent2.argb());
	}

	/** Alpha of the main panels: lightly frosted, or the chosen opacity when the see-through window is on. */
	public float panelAlpha() {
		return seeThrough.value() ? glassOpacity.floatValue() : 0.96f;
	}

	public boolean classicToggles() {
		return toggleStyle.value() == ToggleStyle.CLASSIC;
	}

	public boolean compact() {
		return density.value() == Density.COMPACT;
	}
}
