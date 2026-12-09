package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.glint.CustomGlintColor;
import dev.nocturne.client.glint.CustomGlintController;
import dev.nocturne.client.glint.CustomGlintStyle;
import dev.nocturne.client.glint.GlintTargetMode;
import net.minecraft.client.Minecraft;

/** Custom enchantment glint textures, tint and bloom (ported from Nocturne 1.1). */
public final class EnchantGlintModule extends Module {
	private final EnumSetting<GlintTargetMode> target = settings.choice("target", GlintTargetMode.BOTH);
	private final EnumSetting<CustomGlintStyle> itemStyle = settings.choice("item_style", CustomGlintStyle.COSMIC_VIOLET);
	private final EnumSetting<CustomGlintStyle> armorStyle = settings.choice("armor_style", CustomGlintStyle.COSMIC_VIOLET);
	private final BoolSetting tint = settings.bool("tint", false);
	private final EnumSetting<CustomGlintColor> tintColor = settings.choice("tint_color", CustomGlintColor.CYAN);
	private final NumberSetting intensity = settings.number("intensity", 1.35, 0.25, 2.5, 0.05);
	private final BoolSetting bloom = settings.bool("bloom", true);

	public EnchantGlintModule() {
		super("enchant_glint", ModuleCategory.VISUAL, Icons.SPARKLES, false);
		itemStyle.visibleWhen(() -> target.value() != GlintTargetMode.ARMOR);
		armorStyle.visibleWhen(() -> target.value() != GlintTargetMode.ITEMS);
		tintColor.visibleWhen(tint::value);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setCustomGlintTargetMode(target.value());
			c.setCustomGlintItemStyle(itemStyle.value());
			c.setCustomGlintArmorStyle(armorStyle.value());
			c.setCustomGlintTintEnabled(tint.value());
			c.setCustomGlintColor(tintColor.value());
			c.setCustomGlintIntensity(intensity.floatValue());
			c.setCustomGlintBloomEnabled(bloom.value());
			c.setCustomGlintEnabled(isEnabled());
			CustomGlintController.markDirty();
			Minecraft mc = Minecraft.getInstance();
			if (mc != null) CustomGlintController.applyNow(mc);
		});
	}
}
