package dev.nocturne.client.ui.screen;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Nocturne's world list, shown instead of the vanilla one: a gallery of the worlds' pictures standing over the lake,
 * which mirrors them. The camera travels along the shore from one to the next, and dives into the one that is opened.
 */
public final class WorldsScreen extends SkyScreen {
	private enum Form {EDIT, DELETE}

	private static final float PLAIN_HUE = 0.02f;
	/** World chosen last, found again when the screen reopens. */
	private static String lastId;

	private List<LevelSummary> worlds;
	private final List<Frame> frames = new ArrayList<>();
	private int selected;
	private final Anim walk = new Anim(0, 6);
	private final Anim hue = new Anim(0, 2.5f);

	private Form form = Form.EDIT;
	private boolean formOpen;
	private final Anim formIn = new Anim(0, 8);
	/** Which button Enter presses in the delete form; it always starts on the harmless one. */
	private boolean deleteArmed;

	private final TextField search = new TextField(32, c -> true).frameless(true).role(FontRole.SMALL).placeholder(Lang.t("nocturne.worlds.search"))
			.onChange(s -> filter()).onSubmit(s -> focus(null)).onCancel(this::clearSearch);
	private final TextField name = new TextField(64, c -> true).frameless(true).role(FontRole.MEDIUM).onSubmit(s -> rename()).onCancel(this::closeForm);

	private final GlowPill play = new GlowPill(Icons.PLAY, () -> true, this::activate);
	private final GlowPill edit = new GlowPill(Icons.PENCIL, () -> false, () -> openForm(Form.EDIT));
	private final GlowPill recreate = new GlowPill(Icons.COPY, () -> false, () -> vanilla(WorldSelectionList.WorldListEntry::recreateWorld));
	private final GlowPill delete = new GlowPill(Icons.TRASH, () -> false, () -> openForm(Form.DELETE));
	private final GlowPill create = new GlowPill(Icons.PLUS, () -> false, this::create);
	private final GlowPill save = new GlowPill(Icons.CHECK, () -> true, this::rename);
	private final GlowPill cancel = new GlowPill(Icons.X, () -> false, this::closeForm);
	private final GlowPill backup = new GlowPill(Icons.DOWNLOAD, () -> false, this::backUp);
	private final GlowPill folder = new GlowPill(Icons.FOLDER_OPEN, () -> false, this::openFolder);
	private final GlowPill more = new GlowPill(Icons.SLIDERS, () -> false, () -> vanilla(WorldSelectionList.WorldListEntry::editWorld));
	private final GlowPill keep = new GlowPill(Icons.CHECK, () -> !deleteArmed, this::closeForm);
	private final GlowPill remove = new GlowPill(Icons.TRASH, () -> deleteArmed, this::deleteWorld);
	// A subclass, so that MinecraftScreenMixin leaves it alone.
	private final VanillaLink vanilla = new VanillaLink(() -> minecraft.setScreen(new SelectWorldScreen(this) {
	}));

	public WorldsScreen(Screen parent) {
		super(Component.translatable("selectWorld.title"), parent);
	}

	// ------------------------------------------------------------------ worlds

	@Override
	protected void init() {
		super.init();
		diveStart = 0;
		if (worlds != null) return; // only the window changed size
		uiIn.snap(0);
		load();
	}

	private void load() {
		try {
			minecraft.getLevelSource().loadLevelSummaries(minecraft.getLevelSource().findLevelCandidates()).whenCompleteAsync((found, e) -> {
				if (minecraft.screen != this) return;
				if (e != null) Nocturne.LOG.warn("Could not list the worlds", e);
				show(e == null ? found : List.of());
			}, minecraft);
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Could not list the worlds", e);
			show(List.of());
		}
	}

	private void show(List<LevelSummary> found) {
		boolean first = worlds == null;
		worlds = found;
		releaseFrames();
		filter();
		if (first) walk.snap(selected);
	}

	/** Rebuilds the gallery: "new world", then the worlds that match the search, the last played first. */
	private void filter() {
		String wanted = search.text().trim().toLowerCase(Locale.ROOT);
		List<Frame> old = new ArrayList<>(frames);
		frames.clear();
		frames.add(kept(old, null));
		if (worlds != null) for (LevelSummary w : worlds) {
			if (w.getLevelName().toLowerCase(Locale.ROOT).contains(wanted) || w.getLevelId().toLowerCase(Locale.ROOT).contains(wanted)) frames.add(kept(old, w));
		}
		for (Frame f : old) if (!frames.contains(f)) f.release();
		selected = Math.min(1, frames.size() - 1);
		if (wanted.isEmpty()) for (int i = 1; i < frames.size(); i++) if (frames.get(i).world.getLevelId().equals(lastId)) selected = i;
	}

	private static Frame kept(List<Frame> old, LevelSummary world) {
		for (Frame f : old) if (f.world == world) return f;
		return new Frame(world);
	}

	private void clearSearch() {
		if (search.text().isEmpty()) return;
		search.setText("");
		filter();
	}

	private void releaseFrames() {
		for (Frame f : frames) f.release();
		frames.clear();
	}

	@Override
	public void removed() {
		super.removed();
		releaseFrames();
		formOpen = false;
		worlds = null; // read again when this screen comes back
	}

	private LevelSummary current() {
		return frames.isEmpty() ? null : frames.get(selected).world;
	}

	private void select(int index) {
		int to = Math.max(0, Math.min(frames.size() - 1, index));
		if (to == selected) return;
		selected = to;
		if (current() != null) lastId = current().getLevelId();
		UiSounds.note(0.8f + 0.09f * (selected % 8));
	}

	/** Runs an action of Minecraft's own list on the chosen world, with all its checks and warnings. */
	private void vanilla(java.util.function.Consumer<WorldSelectionList.WorldListEntry> action) {
		LevelSummary world = current();
		if (world == null) return;
		lastId = world.getLevelId();
		WorldSelectionList list = new WorldSelectionList.Builder(minecraft, this).width(width).height(height).build();
		action.accept(list.new WorldListEntry(list, world));
		// Minecraft leaves its waiting message up when a world cannot be read.
		if (minecraft.screen instanceof GenericMessageScreen) minecraft.setScreen(this);
	}

	private void activate() {
		if (diveStart != 0 || worlds == null) return;
		if (current() == null) create();
		else if (current().primaryActionActive()) {
			UiSounds.click();
			if (Voyage.enabled()) {
				Voyage.begin(current().getLevelName(), current().getLevelId(), false, width / (float) height * -0.33f, 0.26f, 0.06f, 0.10f);
				uiIn.snap(0);
				vanilla(WorldSelectionList.WorldListEntry::joinWorld);
			} else diveStart = System.nanoTime();
		}
	}

	/** Development self-test only: joins this world as a click on it would. */
	public void joinForTest(String id) {
		for (int i = 0; i < frames.size(); i++) if (frames.get(i).world != null && frames.get(i).world.getLevelId().equals(id)) selected = i;
		activate();
	}

	private void create() {
		UiSounds.click();
		CreateWorldScreen.openFresh(minecraft, () -> minecraft.setScreen(this));
	}

	// ------------------------------------------------------------------ forms

	private void openForm(Form kind) {
		LevelSummary world = current();
		if (world == null || !(kind == Form.EDIT ? world.canEdit() : world.canDelete())) return;
		UiSounds.click();
		form = kind;
		formOpen = true;
		deleteArmed = false;
		name.setText(world.getLevelName());
		focus(kind == Form.EDIT ? name : null);
	}

	private void closeForm() {
		formOpen = false;
		focus(null);
	}

	private interface WorldAction {
		void run(LevelStorageSource.LevelStorageAccess access) throws Exception;
	}

	/** Holds the lock of the chosen world while {@code action} runs. */
	private void access(WorldAction action) {
		String id = current().getLevelId();
		try (LevelStorageSource.LevelStorageAccess access = minecraft.getLevelSource().validateAndCreateAccess(id)) {
			action.run(access);
		} catch (Exception e) {
			Nocturne.LOG.error("Could not access world {}", id, e);
			SystemToast.onWorldAccessFailure(minecraft, id);
		}
	}

	private void rename() {
		if (!formOpen || name.text().isBlank()) return;
		lastId = current().getLevelId();
		String title = name.text().trim();
		access(a -> a.renameLevel(title));
		closeForm();
		UiSounds.note(1.5f);
		load();
	}

	private void backUp() {
		UiSounds.click();
		access(EditWorldScreen::makeBackupAndShowToast);
	}

	private void openFolder() {
		UiSounds.click();
		Util.getPlatform().openPath(minecraft.getLevelSource().getLevelPath(current().getLevelId()));
	}

	private void deleteWorld() {
		if (!formOpen || form != Form.DELETE) return;
		closeForm();
		WorldSelectionList list = new WorldSelectionList.Builder(minecraft, this).build();
		list.new WorldListEntry(list, current()).doDeleteWorld();
		UiSounds.note(0.6f);
		load();
	}

	// ------------------------------------------------------------------ frame

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		float at = walk.update(selected);
		NightScene.look(panStart - 0.08f + 0.03f * at + 0.10f * (1 - uiIn.get()), hue.update(frames.isEmpty() ? PLAIN_HUE : frames.get(selected).hue));
		NightScene.draw(g, width, height, px(), py(), 0.10f + 0.6f * dive(), width / (float) height * -0.33f, 0.26f, 0.06f);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		super.render(g, mx, my, partialTick);
		if (diveStart != 0 && minecraft.screen == this && (dive() >= 1f || Anim.speed() <= 0f)) {
			diveStart = 0;
			uiIn.snap(0);
			NightScene.land(0.7f);
			vanilla(WorldSelectionList.WorldListEntry::joinWorld);
		}
	}

	private float size() {
		return Math.max(126, Math.min(280, viewH * 0.35f));
	}

	/** Where the pictures stand, just above the water. */
	private float shore() {
		return viewH * 0.80f;
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		float d = dive();
		float ui = uiIn.update(worlds != null) * (1 - smooth(d * 1.8f));
		float f = formIn.update(formOpen);
		if (worlds == null) return;
		renderGallery(g, f, d);
		float before = Render2D.pushAlpha(ui);
		if (ui > 0.01f) {
			renderHeader(g);
			float at = walk.get();
			for (int i = 0; i < frames.size(); i++) {
				float o = i - at, a = smooth(1 - Math.abs(o) * 2.1f) * (1 - f);
				if (a > 0.01f) renderTitle(g, frames.get(i).world, i, viewW / 2 + o * 60, a);
			}
			if (f > 0.01f && current() != null) renderForm(g, f);
		}
		Render2D.setAlpha(before);
	}

	private void renderHeader(GuiGraphics g) {
		int total = worlds.size();
		float y = renderHeading(g, Lang.t("nocturne.worlds.title"), total == 1 ? Lang.t("nocturne.worlds.count.one") : Lang.t("nocturne.worlds.count", total));
		create.label(Lang.t("nocturne.worlds.new")).bounds(viewW - PAD - create.width(), y, create.width(), 24);
		draw(g, create);
		float w = 150, x = create.x - 8 - w;
		boolean on = search.isFocused() || !search.text().isEmpty();
		Render2D.roundRect(g, x, y, w, 24, 12, Colors.withAlpha(0xFF0A0A18, 0.55f));
		Render2D.roundOutline(g, x, y, w, 24, 12, Colors.withAlpha(on ? NightScene.light(true) : 0xFFFFFFFF, on ? 0.9f : 0.28f));
		Text.icon(g, Icons.SEARCH, FontRole.ICONS_SMALL, x + 14, y + 12, 0xFFFFFFFF);
		search.bounds(x + 24, y, w - 34, 24);
		place(g, search, !formOpen);
		renderFoot(g, Lang.t("nocturne.worlds.hint"), vanilla);
	}

	// ------------------------------------------------------------------ the gallery

	private void renderGallery(GuiGraphics g, float f, float d) {
		float big = size(), small = big * 0.66f, at = walk.get(), shore = shore();
		float in = uiIn.get();
		// Far ones first, so that nearer ones stand in front of them.
		List<Integer> order = new ArrayList<>();
		for (int i = 0; i < frames.size(); i++) order.add(i);
		order.sort((a, b) -> Float.compare(Math.abs(b - at), Math.abs(a - at)));
		for (int i : order) {
			Frame frame = frames.get(i);
			float o = i - at, far = Math.abs(o), near = smooth(1 - far);
			float s = small + (big - small) * near;
			float cx = viewW / 2 + Math.signum(o) * (Math.min(far, 1) * (big / 2 + small / 2 + 30) + Math.max(far - 1, 0) * (small + 20));
			if (cx + s / 2 < -20 || cx - s / 2 > viewW + 20) continue;
			// While a form is open the chosen picture steps aside for it.
			cx += (formX() - 44 - big / 2 - viewW / 2) * f * near;
			float rise = smooth(in * 1.8f - 0.14f * Math.min(5, far));
			float bob = (float) Math.sin(System.nanoTime() / 1e9 * 0.9 + i * 1.7) * 1.6f;
			float y = shore - 8 - s + bob + (1 - rise) * 46;
			float a = rise * (1 - f * (1 - near)) * (1 - smooth(d * 2) * (1 - near)) * (1 - 0.18f * Math.min(4, Math.max(0, far - 1)));
			if (a < 0.01f) continue;
			frame.index = i;
			frame.near = near;
			var pose = g.pose();
			pose.pushMatrix();
			if (d > 0 && near > 0.5f) {
				float zoom = 1 + 1.6f * d;
				pose.translate(cx, y + s / 2);
				pose.scale(zoom, zoom);
				pose.translate(-cx, -(y + s / 2));
				a *= 1 - smooth(d * 1.4f - 0.4f);
			}
			frame.bounds(cx - s / 2, y, s, s);
			float before = Render2D.pushAlpha(a);
			frame.water = shore + 4 - bob - (y + s) + (1 - rise) * 46;
			if (a > 0.5f && !formOpen && diveStart == 0) draw(g, frame);
			else frame.render(g, -1e4, -1e4);
			Render2D.setAlpha(before);
			pose.popMatrix();
		}
	}

	private static String plain(String text) {
		String clean = ChatFormatting.stripFormatting(text);
		return clean == null || clean.isBlank() ? text : clean.trim();
	}

	/** Why a world cannot be opened, or should be opened with care; null when all is well. */
	private static String problem(LevelSummary w) {
		if (w instanceof LevelSummary.CorruptedLevelSummary) return Lang.t("nocturne.worlds.corrupted");
		if (w instanceof LevelSummary.SymlinkLevelSummary) return Lang.t("nocturne.worlds.symlink");
		if (w.isLocked()) return Lang.t("nocturne.worlds.locked");
		if (w.requiresManualConversion()) return Lang.t("nocturne.worlds.conversion");
		if (!w.isCompatible()) return Lang.t("nocturne.worlds.incompatible", w.getWorldVersionName().getString());
		if (w.isDowngrade()) return Lang.t("nocturne.worlds.newer", w.getWorldVersionName().getString());
		return null;
	}

	private void renderTitle(GuiGraphics g, LevelSummary w, int index, float cx, float a) {
		boolean live = index == selected && !formOpen && diveStart == 0 && a > 0.6f;
		boolean compact = viewH < 440;
		String title = w == null ? Lang.t("nocturne.worlds.new") : plain(w.getLevelName());
		// Between the moon and its opposite; long names are written smaller.
		float room = viewW * 0.56f;
		FontRole hero = compact || Text.width(title, FontRole.HERO) > room ? FontRole.DISPLAY : FontRole.HERO;
		float before = Render2D.pushAlpha(a);
		int light = Colors.mix(NightScene.light(true), 0xFFFFFFFF, 0.35f);
		// Laid out upwards from the picture.
		float y = shore() - 8 - size() - (compact ? 14 : 24) - 28, buttons = y;

		String problem = w == null ? null : problem(w);
		String line, kicker;
		boolean hardcore = false;
		if (w == null) {
			kicker = Lang.t("nocturne.worlds.new.kicker");
			line = Lang.t(frames.size() == 1 && !search.text().isBlank() ? "nocturne.worlds.none" : "nocturne.worlds.new.desc");
		} else if (problem != null) {
			kicker = Lang.t("nocturne.worlds.problem");
			line = problem;
		} else {
			hardcore = w.isHardcore();
			kicker = Lang.t("nocturne.worlds.mode." + (hardcore ? "hardcore" : w.getGameMode().getName()));
			List<String> parts = new ArrayList<>();
			String ago = MainMenuScreen.ago(w.getLastPlayed());
			if (!ago.isEmpty()) parts.add(ago);
			parts.add(w.getWorldVersionName().getString());
			if (w.hasCommands()) parts.add(Lang.t("nocturne.worlds.commands"));
			if (w.isExperimental()) parts.add(Lang.t("nocturne.worlds.experimental"));
			line = String.join("   ·   ", parts);
		}
		y -= compact ? 18 : 24;
		Text.drawCentered(g, Text.ellipsize(line, FontRole.MEDIUM, viewW - 2 * PAD), FontRole.MEDIUM, cx, y, problem != null ? 0xFFFFC2C9 : 0xFFE0E1EC);
		y -= Text.capHeight(hero) + (compact ? 9 : 14);
		drawName(g, title, hero, cx, y, room, true);
		if (!compact) {
			kicker = kicker.toUpperCase(Locale.ROOT);
			y -= 21;
			Text.drawTracked(g, kicker, FontRole.SMALL, cx - Text.trackedWidth(kicker, FontRole.SMALL, 2.4f) / 2, y, problem != null || hardcore ? BAD : light, 2.4f);
		}

		List<GlowPill> row = new ArrayList<>();
		if (w == null) {
			row.add(play.label(Lang.t("nocturne.worlds.create")));
		} else {
			if (w.primaryActionActive()) row.add(play.label(Lang.t(w instanceof LevelSummary.CorruptedLevelSummary ? "nocturne.worlds.repair"
					: w instanceof LevelSummary.SymlinkLevelSummary ? "nocturne.worlds.details" : "nocturne.worlds.play")));
			if (w.canEdit()) row.add(edit.label(Lang.t("nocturne.worlds.edit")));
			if (w.canRecreate()) row.add(recreate.label(Lang.t("nocturne.worlds.recreate")));
			if (w.canDelete()) row.add(delete.label(Lang.t("nocturne.worlds.delete")));
		}
		float total = 8 * (row.size() - 1);
		for (GlowPill p : row) total += p.width() + (p == play ? 20 : 0);
		row(g, row, cx - total / 2, buttons, 28, live);
		Render2D.setAlpha(before);
	}

	private void row(GuiGraphics g, List<GlowPill> pills, float x, float y, float h, boolean live) {
		for (GlowPill p : pills) {
			p.bounds(x, y, p.width() + (p == play ? 20 : 0), h);
			place(g, p, live);
			x += p.w + 8;
		}
	}

	// ------------------------------------------------------------------ the form

	private float formX() {
		return Math.max(PAD + size() + 44, viewW * 0.47f);
	}

	private void renderForm(GuiGraphics g, float f) {
		boolean live = formOpen && f > 0.4f;
		float x = formX() + (1 - f) * 40, w = Math.min(340, viewW - x - PAD);
		float height = form == Form.EDIT ? 42 + 50 + 24 + 16 + 28 : 42 + 26 + 18 + 28;
		float y = shore() - 8 - size() / 2 - height / 2;
		float before = Render2D.pushAlpha(f);
		Text.draw(g, Text.ellipsize(Lang.t("nocturne.worlds.form." + form.name().toLowerCase(Locale.ROOT)), FontRole.DISPLAY, w), FontRole.DISPLAY, x, y, 0xFFFFFFFF);
		y += 42;
		if (form == Form.EDIT) {
			input(g, name, Lang.t("nocturne.worlds.form.name"), x, y, w, live, name.text().isBlank());
			y += 50;
			row(g, List.of(backup.label(Lang.t("nocturne.worlds.form.backup")), folder.label(Lang.t("nocturne.worlds.form.folder")),
					more.label(Lang.t("nocturne.worlds.form.more"))), x, y, 24, live);
			y += 24 + 16;
			row(g, List.of(save.label(Lang.t("nocturne.worlds.form.save")), cancel.label(Lang.t("nocturne.servers.form.cancel"))), x, y, 28, live);
		} else {
			for (String line : Text.wrap(Lang.t("nocturne.worlds.form.delete.desc", plain(current().getLevelName())), FontRole.MEDIUM, w)) {
				Text.draw(g, line, FontRole.MEDIUM, x, y, 0xFFE0E1EC);
				y += 13;
			}
			y += 18;
			row(g, List.of(keep.label(Lang.t("nocturne.worlds.form.keep")), remove.label(Lang.t("nocturne.worlds.delete"))), x, y, 28, live);
		}
		Render2D.setAlpha(before);
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean keyPressed(KeyEvent event) {
		// The arrows keep walking along the gallery while a search is being typed.
		if (focused() == search && (event.key() == GLFW.GLFW_KEY_LEFT || event.key() == GLFW.GLFW_KEY_RIGHT)) return onKey(event);
		return super.keyPressed(event);
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (diveStart != 0) return true;
		int key = event.key();
		boolean left = key == GLFW.GLFW_KEY_LEFT, right = key == GLFW.GLFW_KEY_RIGHT;
		if (formOpen) {
			if (event.isEscape()) closeForm();
			else if (form == Form.DELETE && (left || right)) {
				deleteArmed = right;
				UiSounds.note(right ? 0.7f : 1f);
			} else if (event.isConfirmation()) {
				if (form == Form.EDIT) rename();
				else if (deleteArmed) deleteWorld();
				else closeForm();
			}
			return true;
		}
		if (left) select(selected - 1);
		else if (right) select(selected + 1);
		else if (key == GLFW.GLFW_KEY_HOME) select(Math.min(1, frames.size() - 1));
		else if (key == GLFW.GLFW_KEY_END) select(frames.size() - 1);
		else if (key == GLFW.GLFW_KEY_DELETE) openForm(Form.DELETE);
		else if (event.isConfirmation()) activate();
		else return false;
		return true;
	}

	@Override
	protected boolean onChar(CharacterEvent event) {
		if (formOpen || diveStart != 0 || worlds == null || event.codepoint() <= ' ') return false;
		focus(search);
		return search.charTyped(event);
	}

	@Override
	protected boolean onScroll(double mx, double my, double amount) {
		if (!formOpen && diveStart == 0 && amount != 0) select(selected + (amount > 0 ? -1 : 1));
		return true;
	}

	/** Development self-test only. */
	public void editForTest() {
		openForm(Form.EDIT);
	}

	/** Development self-test only. */
	public void recreateForTest() {
		vanilla(WorldSelectionList.WorldListEntry::recreateWorld);
	}

	/** Development self-test only: renames the chosen world through the form. */
	public void renameForTest(String title) {
		openForm(Form.EDIT);
		name.setText(title);
		rename();
	}

	// ------------------------------------------------------------------ widgets

	/** A picture of the gallery and its reflection: a world, or "new world" when {@code world} is null. */
	private static final class Frame extends Widget {
		final LevelSummary world;
		int index;
		/** 1 for the chosen one, 0 from its neighbours on. */
		float near;
		/** Gap between the picture and its reflection. */
		float water;
		/** Shift that tints the sky with the main colour of the picture. */
		float hue = PLAIN_HUE;
		private FaviconTexture picture;
		private boolean loaded;

		Frame(LevelSummary world) {
			this.world = world;
		}

		void release() {
			if (picture != null) picture.close();
			picture = null;
			loaded = false;
		}

		private void load() {
			if (loaded) return;
			loaded = true;
			byte[] png = world == null ? null : MainMenuScreen.read(world.getIcon());
			if (png == null) return;
			FaviconTexture texture = FaviconTexture.forWorld(Minecraft.getInstance().getTextureManager(), world.getLevelId());
			try {
				NativeImage image = NativeImage.read(png);
				hue = mainHue(image);
				texture.upload(image);
				picture = texture;
			} catch (java.io.IOException | RuntimeException e) {
				texture.close(); // damaged picture: the icon stands in
			}
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			load();
			float lit = Math.max(near, 0.45f * hoverAmount(mx, my));
			int light = NightScene.light(true);
			int glass = Colors.mix(0xFF12122A, light, 0.22f);
			Render2D.reflection(g, picture == null ? null : picture.textureLocation(), x, y + h + water, w, h,
					Colors.withAlpha(picture == null ? glass : 0xFFB9BCE0, 0.30f + 0.22f * near));
			Render2D.glow(g, x + w / 2, y + h / 2, w * 0.95f, h * 0.95f, Colors.withAlpha(light, 0.10f + 0.26f * lit));
			if (picture != null) {
				Render2D.image(g, picture.textureLocation(), x, y, w, h, 0xFFFFFFFF);
			} else {
				Render2D.gradientV(g, x, y, w, h, Colors.withAlpha(glass, 0.92f), Colors.withAlpha(Colors.mix(glass, light, 0.25f), 0.92f));
				if (world == null) {
					Text.icon(g, Icons.PLUS, FontRole.ICONS_HERO, x + w / 2, y + h / 2, 0xFFFFFFFF);
				} else { // no picture yet: each world has its own moon
					int id = world.getLevelId().hashCode() & 0xFFFF;
					NightScene.moon(g, x + w / 2, y + h * 0.46f, w * 0.17f, 0.35f + id % 60 / 100f, id % 50, 1f);
				}
			}
			// The others wait in the dusk, with their name on them.
			if (near < 0.99f) {
				Render2D.rect(g, x, y, w, h, Colors.withAlpha(0xFF06061A, 0.38f * (1 - lit)));
				Render2D.gradientV(g, x, y + h * 0.55f, w, h * 0.45f, 0x0006061A, Colors.withAlpha(0xFF06061A, 0.85f * (1 - near)));
				if (UiHost.get() instanceof WorldsScreen screen) {
					float before = Render2D.pushAlpha(1 - near);
					screen.drawName(g, world == null ? Lang.t("nocturne.worlds.new") : plain(world.getLevelName()), FontRole.SEMIBOLD, x + w / 2, y + h - 18, w - 16, true);
					Render2D.setAlpha(before);
				}
			}
			Render2D.outline(g, x, y, w, h, 0.5f + 0.5f * near, Colors.mix(Colors.withAlpha(0xFFFFFFFF, 0.22f), Colors.withAlpha(Colors.mix(light, 0xFFFFFFFF, 0.4f), 0.95f), lit));
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !contains(mx, my) || !(UiHost.get() instanceof WorldsScreen screen)) return false;
			if (screen.selected == index) screen.activate();
			else screen.select(index);
			return true;
		}
	}
}
