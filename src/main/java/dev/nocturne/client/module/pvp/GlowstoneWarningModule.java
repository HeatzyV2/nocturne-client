package dev.nocturne.client.module.pvp;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Your Glowstone count, with a notice when it drops to the threshold while you carry anchors. */
public final class GlowstoneWarningModule extends TextHudModule {
	private final NumberSetting threshold = settings.number("threshold", 8, 1, 64, 1);
	private final BoolSetting onlyWhenLow = settings.bool("only_when_low", true);
	private boolean low;

	public GlowstoneWarningModule() {
		super("glowstone_warning", ModuleCategory.ANCHOR_PVP, Icons.ALERT, false, HudAnchor.TOP_LEFT, 4, 132);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		int count = CarriedCount.of(mc, Items.GLOWSTONE);
		boolean now = CarriedCount.of(mc, Items.RESPAWN_ANCHOR) > 0 && count <= threshold.intValue();
		if (now && !low) {
			Nocturne.get().notifications().push(Lang.t(nameKey()), Lang.t("nocturne.glowstone_warning.low", count), Icons.ALERT, Theme.WARNING);
		}
		low = now;
		return Integer.toString(count);
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return !onlyWhenLow.value() || low;
	}

	@Override
	protected String previewValue() {
		return "4";
	}
}
