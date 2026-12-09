package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;

import java.util.Comparator;

/**
 * Local restyling of the sidebar scoreboard. The server's data (title, lines, formatting) is displayed as received;
 * only presentation changes: scale, background, numbers, position. Uses the Minecraft font because servers rely on
 * its glyphs and formatting codes.
 */
public final class ScoreboardModule extends Module {
	private static final Comparator<PlayerScoreEntry> ORDER = Comparator.comparing(PlayerScoreEntry::value).reversed()
			.thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);

	private final BoolSetting hideNumbers = settings.bool("hide_numbers", true);
	private final NumberSetting scale = settings.number("scale", 1.0, 0.5, 1.5, 0.05);
	private final NumberSetting background = settings.number("background_opacity", 0.35, 0, 1, 0.05);
	private final BoolSetting titleBackground = settings.bool("title_background", true);
	private final BoolSetting shadow = settings.bool("text_shadow", false);
	private final NumberSetting offsetY = settings.number("offset_y", 0, -200, 200, 1);
	private final NumberSetting radius = settings.number("radius", 3, 0, 8, 0.5);

	private record Row(Component name, Component score, int scoreWidth) {
	}

	public ScoreboardModule() {
		super("scoreboard", ModuleCategory.VISUAL, Icons.SCROLL_TEXT, false);
	}

	/** Same objective selection as vanilla (team colour slot first, then the sidebar slot). */
	private static Objective objective(Minecraft mc) {
		Scoreboard scoreboard = mc.level.getScoreboard();
		PlayerTeam team = scoreboard.getPlayersTeam(mc.player.getScoreboardName());
		if (team != null) {
			DisplaySlot slot = DisplaySlot.teamColorToSlot(team.getColor());
			if (slot != null) {
				Objective objective = scoreboard.getDisplayObjective(slot);
				if (objective != null) return objective;
			}
		}
		return scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
	}

	public void render(GuiGraphics g, Minecraft mc) {
		if (mc.level == null || mc.player == null) return;
		Objective objective = objective(mc);
		if (objective == null) return;
		Scoreboard scoreboard = objective.getScoreboard();
		NumberFormat format = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
		Font font = mc.font;
		Row[] rows = scoreboard.listPlayerScores(objective).stream()
				.filter(entry -> !entry.isHidden())
				.sorted(ORDER)
				.limit(15L)
				.map(entry -> {
					PlayerTeam team = scoreboard.getPlayersTeam(entry.owner());
					Component name = PlayerTeam.formatNameForTeam(team, entry.ownerName());
					Component score = entry.formatValue(format);
					return new Row(name, score, hideNumbers.value() ? 0 : font.width(score));
				})
				.toArray(Row[]::new);

		Component title = objective.getDisplayName();
		int titleWidth = font.width(title);
		int width = titleWidth;
		int sep = font.width(": ");
		for (Row row : rows) width = Math.max(width, font.width(row.name()) + (row.scoreWidth() > 0 ? sep + row.scoreWidth() : 0));

		float s = scale.floatValue();
		int pad = 3;
		int boxW = width + pad * 2;
		int boxH = (rows.length + 1) * 9 + pad * 2;
		float left = g.guiWidth() - boxW * s - 2;
		float top = g.guiHeight() / 2f - boxH * s / 3f + offsetY.floatValue();
		top = Math.max(2, Math.min(g.guiHeight() - boxH * s - 2, top));

		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(left, top);
		pose.scale(s, s);
		float alpha = background.floatValue();
		Render2D.roundRect(g, 0, 0, boxW, boxH, radius.floatValue(), Colors.withAlpha(0xFF09090F, alpha));
		if (titleBackground.value()) Render2D.roundRect(g, 0, 0, boxW, 9 + pad + 1, radius.floatValue(), Colors.withAlpha(0xFF09090F, Math.min(1, alpha + 0.12f)));
		g.drawString(font, title, pad + width / 2 - titleWidth / 2, pad + 1, -1, shadow.value());
		for (int i = 0; i < rows.length; i++) {
			int y = pad + 2 + (i + 1) * 9;
			g.drawString(font, rows[i].name(), pad, y, -1, shadow.value());
			if (rows[i].scoreWidth() > 0) g.drawString(font, rows[i].score(), pad + width - rows[i].scoreWidth(), y, -1, shadow.value());
		}
		pose.popMatrix();
	}
}
