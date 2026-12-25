package dev.nocturne.client.ui.screen;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.mixin.CreateWorldScreenAccessor;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.Dropdown;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.Segmented;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.components.Toggle;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * World creation: every choice on one screen, next to the planet it makes. Continents follow the seed, the ground the
 * world type, the air the game mode, the clouds the difficulty. Minecraft's own screen stays behind as the engine: it
 * holds the settings, loads data packs and creates the world, so other mods and every option keep working.
 */
public final class CreationScreen extends SkyScreen {
	/** Set when the player asked for Minecraft's own screen: it is then left alone by MinecraftScreenMixin. */
	private static CreateWorldScreen keepVanilla;
	private static CreationScreen last;

	private final CreateWorldScreen engine;
	private final WorldCreationUiState state;
	private final TextField name = new TextField(32, c -> true).frameless(true).role(FontRole.MEDIUM);
	private final TextField seed = new TextField(32, c -> true).frameless(true).role(FontRole.MEDIUM).placeholder(Lang.t("nocturne.create.seed.random"));
	private final List<ModeCard> modes = new ArrayList<>();
	private final Segmented<Difficulty> difficulty;
	private final Dropdown<WorldTypeEntry> type;
	private final IconButton customize, dice;
	private final List<Switch> switches = new ArrayList<>();
	private final List<Button> extras = new ArrayList<>();
	private final GlowPill create = new GlowPill(Icons.CHEVRON_RIGHT, () -> true, this::create);
	private final VanillaLink vanilla;
	/** The planet comes into being again whenever its shape changes. */
	private final Anim birth = new Anim(0, 4);
	private int shape = -1;

	private CreationScreen(CreateWorldScreen engine) {
		super(Component.translatable("selectWorld.create"), null);
		this.engine = engine;
		state = engine.getUiState();
		state.onChanged();
		name.setText(state.getName());
		name.onChange(state::setName).onSubmit(s -> create());
		seed.setText(state.getSeed());
		seed.onChange(state::setSeed).onSubmit(s -> create());
		modes.add(new ModeCard(SelectedGameMode.SURVIVAL, '\ue5c6', "survival"));
		modes.add(new ModeCard(SelectedGameMode.CREATIVE, Icons.SPARKLES, "creative"));
		modes.add(new ModeCard(SelectedGameMode.HARDCORE, '\ue221', "hardcore"));
		difficulty = new Segmented<>(List.of(Difficulty.values()), state::getDifficulty, state::setDifficulty, d -> d.getDisplayName().getString());
		// Alt shows the extended list, as in Minecraft.
		type = new Dropdown<>(() -> minecraft.hasAltDown() ? state.getAltPresetList() : state.getNormalPresetList(), state::getWorldType, state::setWorldType,
				t -> t.describePreset().getString());
		customize = new IconButton(Icons.SLIDERS, () -> Component.translatable("selectWorld.customizeType").getString(), this::customize);
		dice = new IconButton('\ue2c5', () -> Lang.t("nocturne.create.seed.roll"), () -> {
			seed.setText(Long.toString(ThreadLocalRandom.current().nextLong()));
			state.setSeed(seed.text());
		});
		switches.add(new Switch("commands", new Toggle(state::isAllowCommands, state::setAllowCommands), true));
		switches.add(new Switch("structures", new Toggle(state::isGenerateStructures, state::setGenerateStructures), false));
		switches.add(new Switch("chest", new Toggle(state::isBonusChest, state::setBonusChest), true));
		extras.add(new Button(() -> Lang.t("nocturne.create.rules"), Icons.SCROLL_TEXT, Button.Style.SECONDARY, this::gameRules));
		extras.add(new Button(() -> Lang.t("nocturne.create.packs"), Icons.FOLDER, Button.Style.SECONDARY,
				() -> ((CreateWorldScreenAccessor) engine).nocturne$dataPacks(state.getSettings().dataConfiguration())));
		extras.add(new Button(() -> Lang.t("nocturne.create.experiments"), '\ue0d5', Button.Style.SECONDARY,
				() -> ((CreateWorldScreenAccessor) engine).nocturne$experiments(state.getSettings().dataConfiguration())));
		vanilla = new VanillaLink(() -> {
			keepVanilla = engine;
			minecraft.setScreen(engine);
		});
	}

	/** What to show for Minecraft's creation screen; the same screen again when it comes back from one of its pages. */
	public static net.minecraft.client.gui.screens.Screen of(CreateWorldScreen engine) {
		if (engine == keepVanilla) return engine;
		keepVanilla = null;
		if (last == null || last.engine != engine) last = new CreationScreen(engine);
		last.diveStart = 0;
		return last;
	}

	// ------------------------------------------------------------------ actions

	private void create() {
		if (diveStart != 0) return;
		focus(null);
		closeOverlay();
		UiSounds.click();
		if (Voyage.enabled()) {
			Voyage.begin(state.getName(), code(), Math.max(0, shape / 8), planetX, planetY, planetR, 0.16f);
			((CreateWorldScreenAccessor) engine).nocturne$create();
			return;
		}
		diveStart = System.nanoTime();
	}

	private void customize() {
		PresetEditor editor = state.getPresetEditor();
		if (editor != null) minecraft.setScreen(editor.createEditScreen(engine, state.getSettings()));
	}

	private void gameRules() {
		minecraft.setScreen(new EditGameRulesScreen(state.getGameRules().copy(state.getSettings().dataConfiguration().enabledFeatures()), rules -> {
			minecraft.setScreen(engine);
			rules.ifPresent(state::setGameRules);
		}));
	}

	/** The engine goes back to where creation was opened from and removes its temporary files. */
	@Override
	public void onClose() {
		if (diveStart != 0) return;
		last = null;
		engine.popScreen();
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (overlay() != null || !event.isConfirmation()) return false;
		create();
		return true;
	}

	/** The settings behind the screen (self-test). */
	public WorldCreationUiState stateForTest() {
		return state;
	}

	/** Minecraft's own screen (self-test). */
	public CreateWorldScreen engineForTest() {
		return engine;
	}

	// ------------------------------------------------------------------ frame

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		NightScene.draw(g, width, height, px(), py(), 0.16f + 0.4f * dive(), 0.55f, 0.20f);
		g.fillGradient(0, 0, width, height, 0x5205050C, 0x9405050C);
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		float in = Anim.easeOutCubic(uiIn.update(1f)), dive = dive();
		float left = PAD, w = Math.min(440, viewW * 0.56f);
		float free = viewW - left - w;
		float radius = Math.min(free / 2 - 22, viewH * 0.30f);
		float cx = left + w + free / 2 + 4, cy = 48 + (viewH - 48 - PAD - 84) / 2;
		cy = Math.max(cy, 40 + radius);

		// The dive: the camera falls towards the new world.
		float grow = 1 + 7 * dive;
		renderPlanet(g, cx + (viewW / 2 - cx) * smooth(dive * 1.6f), cy + (viewH / 2 - cy) * smooth(dive * 1.6f), radius * grow);
		float previous = Render2D.pushAlpha(in * (1 - Math.min(1, dive * 3)));
		renderHeading(g, Lang.t("nocturne.create.title"), Lang.t("nocturne.create.line"));
		renderForm(g, left, w);
		renderCaption(g, cx, cy + radius + 16, free - 24);
		renderFoot(g, Lang.t("nocturne.create.hint"), vanilla);
		Render2D.setAlpha(previous);
		// Fully dark before the vanilla loading screens take over.
		if (dive > 0) Render2D.rect(g, 0, 0, viewW, viewH, Colors.withAlpha(0xFF05050C, smooth((dive - 0.55f) / 0.45f)));
		if (dive >= 1) {
			diveStart = 0;
			((CreateWorldScreenAccessor) engine).nocturne$create();
		}
	}

	private void renderForm(GuiGraphics g, float x, float w) {
		boolean live = diveStart == 0, free = !state.isDebug();
		// Rows need 262 units; taller windows spread them out.
		float spare = Math.max(0, viewH - 58 - PAD - 262), gap = 9 + Math.min(15, spare / 7), cardH = 56 + Math.min(16, spare / 8);
		float y = 58 + Math.max(0, spare - 6 * (gap - 9) - (cardH - 56)) / 2;

		input(g, name, Lang.t("nocturne.create.name"), x, y, w, live, false);
		if (name.contains(mouseX, mouseY) && !name.isFocused()) tooltip(Component.translatable("selectWorld.targetFolder", state.getTargetFolder()).getString());
		y += 41 + gap;

		float cardW = (w - 16) / 3;
		for (int i = 0; i < modes.size(); i++) {
			ModeCard card = modes.get(i);
			card.setEnabled(free);
			card.bounds(x + i * (cardW + 8), y, cardW, cardH);
			place(g, card, live);
		}
		y += cardH + gap;

		Text.draw(g, Lang.t("nocturne.create.difficulty"), FontRole.SMALL, x + 2, y, LABEL);
		boolean choose = !state.isHardcore();
		if (!choose) Text.drawRight(g, Lang.t("nocturne.create.difficulty.locked"), FontRole.SMALL, x + w - 2, y, LABEL);
		difficulty.setEnabled(choose);
		difficulty.bounds(x, y + 10, w, 22);
		dimmed(g, difficulty, choose, live);
		y += 32 + gap;

		float half = (w - 10) / 2;
		boolean editable = free && state.getPresetEditor() != null;
		Text.draw(g, Lang.t("nocturne.create.type"), FontRole.SMALL, x + 2, y, LABEL);
		type.bounds(x, y + 11, half - (editable ? 34 : 0), 30);
		place(g, type, live);
		if (editable) {
			customize.bounds(x + half - 28, y + 12, 28, 28);
			place(g, customize, live);
		}
		input(g, seed, Lang.t("nocturne.create.seed"), x + half + 10, y, half, live, false);
		seed.w -= 26;
		dice.bounds(x + w - 30, y + 14, 24, 24);
		place(g, dice, live);
		y += 41 + gap;

		float third = w / 3;
		for (int i = 0; i < switches.size(); i++) {
			Switch s = switches.get(i);
			boolean on = free && !(s.softOnly && state.isHardcore());
			s.toggle.setEnabled(on);
			s.toggle.bounds(x + i * third, y + 2, Toggle.WIDTH, 16);
			dimmed(g, s.toggle, on, live);
			Text.drawMiddle(g, Text.ellipsize(Lang.t("nocturne.create." + s.key), FontRole.MEDIUM, third - Toggle.WIDTH - 12), FontRole.MEDIUM, x + i * third + Toggle.WIDTH + 7, y, 20,
					Colors.withAlpha(0xFFFFFFFF, on ? 1 : 0.45f));
			if (mouseX >= x + i * third && mouseX < x + (i + 1) * third - 6 && mouseY >= y && mouseY < y + 20 && overlay() == null) tooltip(Lang.t("nocturne.create." + s.key + ".desc"));
		}
		y += 20 + gap;

		float bx = x;
		for (Button extra : extras) {
			float bw = extra.preferredWidth();
			extra.bounds(bx, y, bw, 22);
			place(g, extra, live);
			bx += bw + 6;
		}
	}

	private void dimmed(GuiGraphics g, Widget widget, boolean usable, boolean live) {
		float previous = Render2D.pushAlpha(usable ? 1 : 0.45f);
		place(g, widget, live);
		Render2D.setAlpha(previous);
	}

	private void renderCaption(GuiGraphics g, float cx, float y, float w) {
		String title = state.getName().isBlank() ? Component.translatable("selectWorld.newWorld").getString() : state.getName();
		drawName(g, title, FontRole.TITLE, cx, y, w, true);
		String line = state.getGameMode().displayName.getString() + "  ·  " + state.getWorldType().describePreset().getString();
		Text.drawCentered(g, Text.ellipsize(line, FontRole.SMALL, w), FontRole.SMALL, cx, y + 19, LABEL);
		create.label(Lang.t("nocturne.create.go"));
		create.bounds(cx - create.width() / 2, y + 34, create.width(), 28);
		place(g, create, diveStart == 0);
	}

	// ------------------------------------------------------------------ planet

	private void renderPlanet(GuiGraphics g, float cx, float cy, float r) {
		SelectedGameMode mode = state.getGameMode();
		int kind = kind(state.getWorldType()), look = mode == SelectedGameMode.HARDCORE ? 1 : mode == SelectedGameMode.CREATIVE ? 2 : 0;
		long value = state.getSettings().options().seed();
		int land = Math.floorMod(Long.hashCode(value * 0x9E3779B97F4A7C15L), 4093);
		if (land * 8 + kind != shape) {
			// While a seed is typed the planet only trembles; the first time it grows from nothing.
			birth.snap(shape == -1 ? 0 : Math.min(birth.get(), 0.86f));
			shape = land * 8 + kind;
		}
		r *= birth.update(1f);
		int air = look == 1 ? 0xFFFF5A45 : look == 2 ? 0xFFFFD27A : 0xFF7CB8FF;
		Render2D.glow(g, cx, cy, r * 2.1f, Colors.withAlpha(air, 0.20f));
		int turn = (int) (System.nanoTime() / 1_000_000 % 90_000 * 65536 / 90_000);
		Render2D.planet(g, cx, cy, r, land, code(), turn);
		planetX = (cx - viewW / 2) / viewH;
		planetY = cy / viewH;
		planetR = r / viewH;
	}

	/** Where the planet stands, in screen heights: the voyage starts from there. */
	private float planetX, planetY, planetR;

	/** What the planet looks like, see planet.fsh. */
	private int code() {
		SelectedGameMode mode = state.getGameMode();
		return kind(state.getWorldType()) + (mode == SelectedGameMode.HARDCORE ? 16 : mode == SelectedGameMode.CREATIVE ? 32 : 0)
				+ (state.isGenerateStructures() ? 64 : 0) + 128 * state.getDifficulty().getId();
	}

	private static int kind(WorldTypeEntry entry) {
		String id = entry.preset() == null ? "" : entry.preset().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		return switch (id) {
			case "flat" -> 1;
			case "large_biomes" -> 2;
			case "amplified" -> 3;
			case "single_biome_surface" -> 4;
			case "debug_all_block_states" -> 5;
			default -> 0;
		};
	}

	// ------------------------------------------------------------------ widgets

	private static final int LABEL = 0xFFC3C4D4;

	/** {@code softOnly}: not available in Hardcore. */
	private record Switch(String key, Toggle toggle, boolean softOnly) {
	}

	private final class ModeCard extends Widget {
		private final SelectedGameMode mode;
		private final char icon;
		private final String key;
		private final Anim chosen = new Anim(0, 11);

		ModeCard(SelectedGameMode mode, char icon, String key) {
			this.mode = mode;
			this.icon = icon;
			this.key = key;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = Math.max(hoverAmount(mx, my), focused ? 1 : 0), on = chosen.update(state.getGameMode() == mode);
			int tint = mode == SelectedGameMode.HARDCORE ? 0xFFFF7A68 : mode == SelectedGameMode.CREATIVE ? 0xFFFFD27A : 0xFF7CB8FF;
			if (on > 0) Render2D.glow(g, x + w / 2, y + h / 2, w * 0.75f, h, Colors.withAlpha(tint, 0.22f * on));
			Render2D.roundRect(g, x, y, w, h, 12, Colors.mix(Colors.withAlpha(0xFF0A0A18, 0.60f + 0.10f * hv), Colors.withAlpha(Colors.mix(0xFF0A0A18, tint, 0.24f), 0.86f), on));
			Render2D.roundOutline(g, x, y, w, h, 12, Colors.mix(Colors.withAlpha(0xFFFFFFFF, 0.16f + 0.20f * hv), tint, on));
			Text.icon(g, icon, FontRole.ICONS, x + 17, y + 17, Colors.mix(0xFFFFFFFF, tint, on));
			Text.drawMiddle(g, mode.displayName.getString(), FontRole.SEMIBOLD, x + 31, y, 34, 0xFFFFFFFF);
			float ly = y + 32;
			for (String line : Text.wrap(Lang.t("nocturne.create." + key + ".desc"), FontRole.SMALL, w - 20)) {
				if (ly > y + h - 8) break;
				Text.draw(g, line, FontRole.SMALL, x + 11, ly, LABEL);
				ly += 10;
			}
		}

		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			activate();
			return true;
		}

		@Override
		public void activate() {
			UiSounds.click();
			state.setGameMode(mode);
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (!focused || event.key() != 32) return false;
			activate();
			return true;
		}
	}
}
