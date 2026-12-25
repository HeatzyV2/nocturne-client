package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.cosmetic.Look;
import dev.nocturne.client.cosmos.Constellation;
import dev.nocturne.client.cosmos.CosmosModule;
import dev.nocturne.client.cosmos.CosmosWorld;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.setting.Setting;
import dev.nocturne.client.online.ChatService;
import dev.nocturne.client.online.NocturneOnline;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.SettingRow;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.rendering.Stars;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Cosmos in one page: click a planet and the sky, your weapons and your kills take its style. Your constellation is below. */
public final class CosmosPage extends Page {
	private final CosmosModule cosmos = Hooks.cosmos;
	private final List<Planet> planets = new ArrayList<>();
	private final List<SettingRow> rows = new ArrayList<>();
	private final ScrollArea scroll = new ScrollArea();
	private final Anim arrival = new Anim(0, 5);
	private final StarMap map = new StarMap();
	private final Button previous = new Button(() -> "", Icons.CHEVRON_LEFT, Button.Style.GHOST, () -> turn(-1));
	private final Button next = new Button(() -> "", Icons.CHEVRON_RIGHT, Button.Style.GHOST, () -> turn(1));
	private final Button attempt = new Button(() -> Lang.t("nocturne.cosmos.try"), Icons.PLAY, Button.Style.PRIMARY, () -> {
		Minecraft.getInstance().setScreen(null);
		cosmos.preview(false);
	});
	/** Whose sky is on the map: 0 for yours, then the friends who have one. */
	private int viewed;

	/** Someone's constellation. */
	private record Sky(String name, UUID player, int lit) {
	}

	public CosmosPage(ClickGuiScreen screen) {
		super(screen);
		for (CosmosWorld world : CosmosWorld.values()) planets.add(new Planet(world));
		for (Setting<?> s : cosmos.settings().all()) if (s != cosmos.world && !s.isHidden()) rows.add(new SettingRow(s));
		rows.add(new SettingRow(screen.nocturne().preferences().voyage));
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.cosmos.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.cosmos");
	}

	@Override
	public void onOpen() {
		arrival.snap(0);
		scroll.reset();
		viewed = 0;
	}

	@Override
	public float headerActionsWidth() {
		return attempt.preferredWidth();
	}

	@Override
	public void renderHeaderActions(GuiGraphics g, float right, float y, float h) {
		float w = attempt.preferredWidth();
		attempt.setEnabled(Minecraft.getInstance().level != null && cosmos.isEnabled() && cosmos.kills.value());
		attempt.bounds(right - w, y, w, h);
		screen.draw(g, attempt);
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		float top = Math.max(112, Math.min(200, h * 0.44f)), column = w / planets.size(), t = arrival.update(1f);
		for (Planet planet : planets) {
			int i = planet.world.ordinal();
			planet.radius = Math.min(column * 0.24f, (top - 40) * 0.40f) * (0.7f + 0.3f * t);
			planet.bounds(x + column * i, y - 6, column, top);
			float before = Render2D.pushAlpha(Math.min(1, t * 1.6f));
			screen.draw(g, planet);
			Render2D.setAlpha(before);
		}
		float gap = 12, below = y + top + 4, height = h - top - 4, left = Math.round(w * 0.44f);
		renderSettings(g, x, below, left, height, mx, my);
		renderConstellation(g, x + left + gap, below, w - left - gap, height);
	}

	private void renderSettings(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		Render2D.glassCard(g, x, y, w, h, 10);
		scroll.viewport(x, y + 4, w, h - 8);
		screen.pushClip(g, x, y + 4, w, h - 8);
		float cy = y + 6 - scroll.offset(), from = cy;
		for (SettingRow row : rows) {
			if (!row.setting.isVisible()) continue;
			row.render(g, x + 12, cy, w - 24, true, mx, my);
			screen.draw(g, row.control);
			cy += row.height(true);
		}
		screen.popClip(g);
		scroll.setContentHeight(cy - from + 4);
		scroll.end(g, mx, my);
	}

	// ------------------------------------------------------------------ constellation

	private List<Sky> skies() {
		List<Sky> skies = new ArrayList<>();
		skies.add(new Sky(Lang.t("nocturne.cosmos.yours"), Minecraft.getInstance().getUser().getProfileId(), Constellation.get().lit()));
		for (ChatService.Friend friend : ChatService.get().friends()) {
			UUID player = uuid(friend.uuid());
			Look look = player == null ? null : NocturneOnline.look(player);
			int lit = look == null ? 0 : Constellation.parse(look.stars());
			if (lit != 0) skies.add(new Sky(Lang.t("nocturne.cosmos.of", friend.name()), player, lit));
		}
		return skies;
	}

	/** With or without dashes, as the service may send either. */
	private static UUID uuid(String text) {
		try {
			String s = text.replace("-", "");
			return s.length() != 32 ? null : new UUID(Long.parseUnsignedLong(s.substring(0, 16), 16), Long.parseUnsignedLong(s.substring(16), 16));
		} catch (RuntimeException e) {
			return null;
		}
	}

	private void turn(int by) {
		viewed = Math.floorMod(viewed + by, skies().size());
	}

	private void renderConstellation(GuiGraphics g, float x, float y, float w, float h) {
		List<Sky> skies = skies();
		viewed = Math.min(viewed, skies.size() - 1);
		Sky sky = skies.get(viewed);
		Render2D.glassCard(g, x, y, w, h, 10);
		Text.draw(g, Text.ellipsize(sky.name, FontRole.SEMIBOLD, w - 130), FontRole.SEMIBOLD, x + 14, y + 12, Theme.TEXT_PRIMARY);
		float right = x + w - 14;
		if (skies.size() > 1) {
			next.bounds(right - 16, y + 6, 20, 20);
			previous.bounds(right - 38, y + 6, 20, 20);
			screen.draw(g, previous);
			screen.draw(g, next);
			right -= 46;
		}
		Text.drawRight(g, Integer.bitCount(sky.lit) + " / " + Constellation.COUNT, FontRole.SEMIBOLD, right, y + 12, cosmos.world.value().light);
		map.show(sky);
		map.bounds(x + 10, y + 26, w - 20, h - 48);
		screen.draw(g, map);

		// The star under the pointer, or the next one to light.
		int star = map.pointed >= 0 ? map.pointed : viewed == 0 ? Integer.numberOfTrailingZeros(~sky.lit) : -1;
		float ty = y + h - 17;
		if (star >= 0 && star < Constellation.COUNT) {
			Constellation.Feat feat = Constellation.Feat.values()[star];
			boolean lit = (sky.lit >> star & 1) == 1;
			String what = map.pointed < 0 ? Lang.t("nocturne.cosmos.next", Lang.t(feat.key())) : Lang.t(feat.key());
			String state = lit ? Lang.t("nocturne.cosmos.lit") : viewed == 0 ? progress(feat) : "";
			Text.drawRight(g, state, FontRole.SMALL, x + w - 14, ty, lit ? cosmos.world.value().light : Theme.TEXT_SECONDARY);
			Text.draw(g, Text.ellipsize(what, FontRole.SMALL, w - 40 - Text.width(state, FontRole.SMALL)), FontRole.SMALL, x + 14, ty, Theme.TEXT_PRIMARY);
		} else if (viewed == 0) {
			Text.draw(g, Lang.t("nocturne.cosmos.complete"), FontRole.SMALL, x + 14, ty, cosmos.world.value().light);
		}
	}

	private static String progress(Constellation.Feat feat) {
		long unit = feat.stat == Constellation.Stat.SECONDS ? 3600 : 1;
		return Constellation.get().value(feat.stat) / unit + " / " + feat.goal / unit;
	}

	/** Development self-test only: the next constellation, as a click on the arrow. */
	public void turnForTest() {
		turn(1);
	}

	/** A constellation: its stars, and the links between those that are lit. */
	private final class StarMap extends Widget {
		private Sky sky;
		private Constellation.Shape shape;
		private int pointed = -1;

		void show(Sky next) {
			if (sky == null || !sky.player.equals(next.player)) shape = Constellation.shape(next.player);
			sky = next;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			CosmosWorld world = cosmos.world.value();
			float cx = x + w / 2, cy = y + h / 2, scale = Math.min(w / 2 - 16, (h / 2 - 10) / 0.6f);
			Render2D.glow(g, cx, cy, w * 0.42f, h * 0.55f, Colors.withAlpha(world.color, 0.13f));
			double t = System.nanoTime() / 1e9;
			boolean inside = UiHost.isHoverable(this, mx, my);
			pointed = -1;
			float nearest = 13;
			for (int i = 0; i < Constellation.COUNT && inside; i++) {
				float d = (float) Math.hypot(cx + shape.x()[i] * scale - mx, cy - shape.y()[i] * scale - my);
				if (d < nearest) {
					nearest = d;
					pointed = i;
				}
			}
			for (int i = 1; i < Constellation.COUNT; i++) {
				int from = shape.from()[i];
				boolean both = (sky.lit >> i & 1) == 1 && (sky.lit >> from & 1) == 1;
				Stars.link(g, cx + shape.x()[from] * scale, cy - shape.y()[from] * scale, cx + shape.x()[i] * scale, cy - shape.y()[i] * scale,
						both ? 1.6f : 0.9f, Colors.withAlpha(both ? world.light : 0xFFFFFFFF, both ? 0.85f : 0.10f));
			}
			for (int i = 0; i < Constellation.COUNT; i++) {
				float sx = cx + shape.x()[i] * scale, sy = cy - shape.y()[i] * scale, over = i == pointed ? 1 : 0;
				if ((sky.lit >> i & 1) == 1) {
					float twinkle = 0.85f + 0.15f * (float) Math.sin(t * (1.1 + 0.13 * i) + i * 2.4), r = 1.7f + 0.9f * i / Constellation.COUNT + 0.8f * over;
					Render2D.glow(g, sx, sy, r * 6.5f, Colors.withAlpha(world.light, 0.75f * twinkle));
					Render2D.glow(g, sx, sy, r * 9, 1.3f, Colors.withAlpha(0xFFFFFFFF, 0.6f * twinkle));
					Render2D.glow(g, sx, sy, 1.3f, r * 9, Colors.withAlpha(0xFFFFFFFF, 0.6f * twinkle));
					Render2D.circle(g, sx, sy, r, 0xFFFFFFFF);
				} else {
					Render2D.circle(g, sx, sy, 1.6f + over, Colors.withAlpha(0xFFFFFFFF, 0.30f + 0.4f * over));
				}
			}
		}
	}

	/** One of the five worlds. */
	private final class Planet extends Widget {
		private final CosmosWorld world;
		private final Anim chosen = new Anim(0, 8);
		private float radius;

		Planet(CosmosWorld world) {
			this.world = world;
		}

		private boolean on() {
			return cosmos.isEnabled() && cosmos.world.value() == world;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float on = chosen.update(on()), hv = hoverAmount(mx, my), cx = x + w / 2, cy = y + (h - 34) / 2;
			float r = radius * (1 + 0.16f * on + 0.06f * hv), shown = 0.62f + 0.38f * Math.max(on, hv);
			Render2D.glow(g, cx, cy, r * 2.3f, Colors.withAlpha(world.color, 0.14f + 0.30f * on + 0.08f * hv));
			float before = Render2D.pushAlpha(shown);
			Render2D.planet(g, cx, cy, r, 11, world.kind, (int) (System.nanoTime() / 1_000_000 % 120_000 * 65536 / 120_000));
			Render2D.setAlpha(before);
			float ty = y + h - 28;
			Text.drawCentered(g, Text.ellipsize(Lang.t("nocturne.enum.cosmosworld." + world.id()), FontRole.SEMIBOLD, w - 4), FontRole.SEMIBOLD, cx, ty, Colors.mix(Theme.TEXT_SECONDARY, 0xFFFFFFFF, Math.max(on, hv)));
			String line = Lang.t(on() ? "nocturne.cosmos.chosen" : "nocturne.cosmos.line." + world.id());
			Text.drawCentered(g, Text.ellipsize(line, FontRole.SMALL, w - 4), FontRole.SMALL, cx, ty + 14, on() ? world.light : Theme.TEXT_MUTED);
			if (focused) Render2D.focusRing(g, x + 4, y + 2, w - 8, h - 2, 10, Theme.accent());
		}

		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			activate();
			return true;
		}

		/** Takes this planet; the one already chosen switches Cosmos off. */
		@Override
		public void activate() {
			UiSounds.click();
			if (on()) cosmos.setEnabled(false);
			else {
				cosmos.world.set(world);
				cosmos.setEnabled(true);
			}
		}
	}
}
