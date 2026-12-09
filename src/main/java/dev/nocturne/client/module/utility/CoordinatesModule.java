package dev.nocturne.client.module.utility;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** Player position, facing, and optionally biome and the matching Nether/Overworld coordinates. */
public final class CoordinatesModule extends HudModule {
	public enum Layout { SINGLE_LINE, MULTI_LINE }

	private final EnumSetting<Layout> layout = settings.choice("layout", Layout.MULTI_LINE);
	private final BoolSetting decimals = settings.bool("decimals", false);
	private final BoolSetting facing = settings.bool("facing", true);
	private final BoolSetting biome = settings.bool("biome", false);
	private final BoolSetting dimensionConversion = settings.bool("nether_coords", false);

	private final String[] labels = new String[6];
	private final String[] values = new String[6];
	private int lines;

	public CoordinatesModule() {
		super("coordinates", ModuleCategory.UTILITY, Icons.MAP_PIN, true, HudAnchor.TOP_LEFT, 4, 60);
	}

	private String number(double v) {
		return decimals.value() ? String.format(Locale.ROOT, "%.1f", v) : Integer.toString((int) Math.floor(v));
	}

	@Override
	public void update(Minecraft mc) {
		lines = 0;
		if (mc.player == null || mc.level == null) return;
		double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
		if (layout.value() == Layout.SINGLE_LINE) {
			put("XYZ", number(x) + " " + number(y) + " " + number(z));
		} else {
			put("X", number(x));
			put("Y", number(y));
			put("Z", number(z));
		}
		if (facing.value()) put(Lang.t("nocturne.hud.facing"), Lang.t("nocturne.direction." + mc.player.getDirection().getName()));
		if (biome.value()) {
			BlockPos pos = mc.player.blockPosition();
			String name = mc.level.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath()).orElse("?");
			put(Lang.t("nocturne.hud.biome"), prettify(name));
		}
		if (dimensionConversion.value()) {
			if (mc.level.dimension() == Level.NETHER) put(Lang.t("nocturne.hud.overworld"), number(x * 8) + " " + number(z * 8));
			else if (mc.level.dimension() == Level.OVERWORLD) put(Lang.t("nocturne.hud.nether"), number(x / 8) + " " + number(z / 8));
		}
	}

	@Override
	public void preview() {
		lines = 0;
		put("X", "-128");
		put("Y", "64");
		put("Z", "305");
		if (facing.value()) put(Lang.t("nocturne.hud.facing"), Lang.t("nocturne.direction.north"));
	}

	private static String prettify(String id) {
		StringBuilder sb = new StringBuilder();
		for (String word : id.split("_")) {
			if (word.isEmpty()) continue;
			if (!sb.isEmpty()) sb.append(' ');
			sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return sb.toString();
	}

	private void put(String label, String value) {
		if (lines >= labels.length) return;
		labels[lines] = label;
		values[lines] = value;
		lines++;
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return lines > 0;
	}

	private float labelColumn(HudContext ctx) {
		float w = 0;
		for (int i = 0; i < lines; i++) w = Math.max(w, ctx.width(labels[i]));
		return w;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		float label = labelColumn(ctx);
		float value = 0;
		for (int i = 0; i < lines; i++) value = Math.max(value, ctx.width(values[i]));
		return label + 4 + value;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return lines * ctx.capHeight() + Math.max(0, lines - 1) * 4f;
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		float labelW = labelColumn(ctx);
		float cy = y;
		for (int i = 0; i < lines; i++) {
			ctx.text(labels[i], x, cy, ctx.accentColor());
			ctx.text(values[i], x + labelW + 4, cy, ctx.textColor());
			cy += ctx.capHeight() + 4f;
		}
	}
}
