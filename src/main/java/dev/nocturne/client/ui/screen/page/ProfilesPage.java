package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.config.ProfileFormat;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.profile.ProfileManager;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Profile management: load, create, rename inline, duplicate, export and import (file dialog or drag and drop),
 * delete with confirmation. Every operation reports its result; imported files are validated data, never code.
 */
public final class ProfilesPage extends Page {
	private final ProfileManager profiles;
	private final Map<String, ProfileRow> rows = new HashMap<>();
	private final ScrollArea scroll = new ScrollArea();
	private final Button create;
	private final Button importButton;
	private final Button load;
	private final Button rename;
	private final Button duplicate;
	private final Button export;
	private final Button delete;
	private final Button openFolder;
	private final TextField renameField;
	private String selected;
	private String renaming;
	private long deleteArmedUntil;
	private volatile boolean dialogOpen;

	public ProfilesPage(ClickGuiScreen screen) {
		super(screen);
		this.profiles = screen.nocturne().profiles();
		this.create = new Button(() -> Lang.t("nocturne.profile.new"), Icons.PLUS, Button.Style.PRIMARY, this::createProfile);
		this.importButton = new Button(() -> Lang.t("nocturne.profile.import"), Icons.DOWNLOAD, Button.Style.SECONDARY, this::importDialog);
		this.load = new Button(() -> Lang.t("nocturne.profile.load"), Icons.PLAY, Button.Style.PRIMARY, () -> {
			if (selected != null) screen.report(screen.nocturne().loadProfile(selected));
		});
		this.rename = new Button(() -> Lang.t("nocturne.profile.rename"), Icons.PENCIL, Button.Style.SECONDARY, () -> startRename(selected));
		this.duplicate = new Button(() -> Lang.t("nocturne.profile.duplicate"), Icons.COPY, Button.Style.SECONDARY, () -> {
			if (selected == null) return;
			ProfileManager.Result result = profiles.duplicate(selected);
			screen.report(result);
			if (result.success()) selected = result.argument();
		});
		this.export = new Button(() -> Lang.t("nocturne.profile.export"), Icons.UPLOAD, Button.Style.SECONDARY, this::exportDialog);
		this.delete = new Button(() -> Lang.t(deleteArmed() ? "nocturne.profile.delete.confirm" : "nocturne.profile.delete"), Icons.TRASH,
				Button.Style.DANGER, this::onDelete);
		this.openFolder = new Button(() -> Lang.t("nocturne.profile.open_folder"), Icons.FOLDER_OPEN, Button.Style.GHOST,
				() -> Util.getPlatform().openPath(profiles.directory()));
		this.renameField = new TextField(ProfileFormat.MAX_NAME_LENGTH, c -> ProfileFormat.isValidName("a" + c))
				.onSubmit(this::commitRename)
				.onCancel(this::cancelRename)
				.onBlur(this::cancelRename);
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.page.profiles.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.profiles");
	}

	@Override
	public void onOpen() {
		profiles.refreshNames();
		if (selected == null) selected = profiles.active();
	}

	@Override
	public float headerActionsWidth() {
		return create.preferredWidth() + importButton.preferredWidth() + 6;
	}

	@Override
	public void renderHeaderActions(GuiGraphics g, float right, float y, float h) {
		float cw = create.preferredWidth();
		create.bounds(right - cw, y, cw, h);
		screen.draw(g, create);
		float iw = importButton.preferredWidth();
		importButton.setEnabled(!dialogOpen);
		importButton.bounds(right - cw - 6 - iw, y, iw, h);
		screen.draw(g, importButton);
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	@Override
	public boolean key(KeyEvent event) {
		if (screen.focused() != null) return false;
		if (event.key() == GLFW.GLFW_KEY_F2 && selected != null) {
			startRename(selected);
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_DELETE && selected != null) {
			onDelete();
			return true;
		}
		List<String> names = profiles.names();
		if (names.isEmpty()) return false;
		int index = Math.max(0, names.indexOf(selected));
		if (event.key() == GLFW.GLFW_KEY_DOWN) {
			selected = names.get(Math.min(names.size() - 1, index + 1));
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_UP) {
			selected = names.get(Math.max(0, index - 1));
			return true;
		}
		return false;
	}

	// ------------------------------------------------------------------ operations

	private void createProfile() {
		ProfileManager.Result result = profiles.create(profiles.uniqueName(Lang.t("nocturne.profile.default_name")));
		screen.report(result);
		if (result.success()) {
			selected = result.argument();
			startRename(selected);
		}
	}

	private void startRename(String name) {
		if (name == null) return;
		renaming = name;
		renameField.setText(name);
		screen.focus(renameField);
		renameField.selectAll();
	}

	private void commitRename(String value) {
		String from = renaming;
		renaming = null;
		screen.focus(null);
		if (from == null) return;
		String to = value.trim();
		if (to.isEmpty() || to.equals(from)) return;
		ProfileManager.Result result = profiles.rename(from, to);
		screen.report(result);
		if (result.success()) selected = to;
	}

	private void cancelRename() {
		renaming = null;
	}

	private boolean deleteArmed() {
		return System.currentTimeMillis() < deleteArmedUntil;
	}

	private void onDelete() {
		if (selected == null) return;
		if (!deleteArmed()) {
			deleteArmedUntil = System.currentTimeMillis() + 3000;
			return;
		}
		deleteArmedUntil = 0;
		ProfileManager.Result result = profiles.delete(selected);
		screen.report(result);
		if (result.success()) {
			screen.nocturne().appearance().applyAll();
			selected = profiles.active();
		}
	}

	/** Native file dialogs block, so they run off the render thread; results come back on it. */
	private void runDialog(Runnable dialog) {
		if (dialogOpen) return;
		dialogOpen = true;
		Runnable guarded = () -> {
			try {
				dialog.run();
			} catch (Throwable t) {
				Nocturne.LOG.warn("File dialog failed", t);
			} finally {
				dialogOpen = false;
			}
		};
		// macOS requires dialogs on the main thread; elsewhere, keep the game responsive.
		if (Util.getPlatform() == Util.OS.OSX) guarded.run();
		else {
			Thread thread = new Thread(guarded, "Nocturne file dialog");
			thread.setDaemon(true);
			thread.start();
		}
	}

	private void exportDialog() {
		String name = selected;
		if (name == null) return;
		String suggestion = profiles.directory().getParent().resolve(name + ".json").toAbsolutePath().toString();
		runDialog(() -> {
			String target;
			try (MemoryStack stack = MemoryStack.stackPush()) {
				PointerBuffer filters = stack.mallocPointer(1);
				filters.put(stack.UTF8("*.json")).flip();
				target = TinyFileDialogs.tinyfd_saveFileDialog(Lang.t("nocturne.profile.export.title"), suggestion, filters, Lang.t("nocturne.profile.file_type"));
			}
			if (target == null) return;
			String path = target.toLowerCase(Locale.ROOT).endsWith(".json") ? target : target + ".json";
			Minecraft.getInstance().execute(() -> screen.report(profiles.export(name, Path.of(path))));
		});
	}

	private void importDialog() {
		runDialog(() -> {
			String result;
			try (MemoryStack stack = MemoryStack.stackPush()) {
				PointerBuffer filters = stack.mallocPointer(1);
				filters.put(stack.UTF8("*.json")).flip();
				result = TinyFileDialogs.tinyfd_openFileDialog(Lang.t("nocturne.profile.import.title"), null, filters, Lang.t("nocturne.profile.file_type"), true);
			}
			if (result == null) return;
			List<Path> files = new ArrayList<>();
			for (String part : result.split("\\|")) if (!part.isBlank()) files.add(Path.of(part));
			Minecraft.getInstance().execute(() -> importFiles(files));
		});
	}

	/** Imports files chosen in the dialog or dropped onto the window. */
	public void importFiles(List<Path> files) {
		for (Path file : files) {
			ProfileManager.Result result = profiles.importFile(file);
			screen.report(result);
			if (result.success()) selected = result.argument();
		}
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		List<String> names = profiles.names();
		if (selected == null || !names.contains(selected)) selected = profiles.active();
		if (renaming != null && !names.contains(renaming)) renaming = null;

		float listW = Math.max(220, Math.min(300, w * 0.45f));
		scroll.viewport(x - 4, y, listW + 8, h - 26);
		float offset = scroll.offset();
		screen.pushClip(g, x - 4, y, listW + 8, h - 26);
		float cy = y - offset;
		float rowH = screen.nocturne().appearance().compact() ? 30 : 36;
		for (String name : names) {
			ProfileRow row = rows.computeIfAbsent(name, ProfileRow::new);
			row.bounds(x, cy, listW, rowH);
			screen.draw(g, row);
			if (name.equals(renaming)) {
				renameField.bounds(x + 34, cy + (rowH - 20) / 2f, listW - 44, 20);
				screen.draw(g, renameField);
			}
			cy += rowH + 2;
		}
		screen.popClip(g);
		scroll.setContentHeight(cy + offset - y);
		scroll.end(g, mx, my);

		// Drop hint under the list.
		Text.icon(g, Icons.DOWNLOAD, FontRole.ICONS_SMALL, x + 6, y + h - 8, Theme.TEXT_MUTED);
		Text.draw(g, Text.ellipsize(Lang.t("nocturne.profile.drop_hint"), FontRole.SMALL, listW - 16), FontRole.SMALL, x + 14, y + h - 10, Theme.TEXT_MUTED);

		renderDetail(g, x + listW + 16, y, w - listW - 16, h);
	}

	private void renderDetail(GuiGraphics g, float x, float y, float w, float h) {
		Render2D.glassCard(g, x, y, w, h, 10);
		if (selected == null) return;
		float ix = x + 16, iw = w - 32;
		boolean active = selected.equals(profiles.active());
		Render2D.roundRect(g, ix, y + 16, 30, 30, 8, active ? Theme.accentSoft() : Theme.SURFACE_ELEVATED);
		Text.icon(g, Icons.FOLDER, FontRole.ICONS_LARGE, ix + 15, y + 31, active ? Theme.accent() : Theme.TEXT_SECONDARY);
		Text.drawTracked(g, Lang.t(active ? "nocturne.profile.active" : "nocturne.profile.inactive").toUpperCase(Locale.ROOT), FontRole.SMALL,
				ix + 40, y + 19, active ? Theme.accent() : Theme.TEXT_MUTED, 1.2f);
		Text.draw(g, Text.ellipsize(selected, FontRole.TITLE, iw - 40), FontRole.TITLE, ix + 40, y + 30, Theme.TEXT_PRIMARY);

		float cy = y + 60;
		Path file = profiles.directory().resolve(selected + ".json");
		String modified = "—";
		String size = "—";
		try {
			if (Files.exists(file)) {
				modified = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(Files.getLastModifiedTime(file).toMillis()));
				size = String.format(Locale.ROOT, "%.1f KB", Files.size(file) / 1024.0);
			}
		} catch (IOException ignored) {
			// Metadata is informational only.
		}
		cy = meta(g, Lang.t("nocturne.profile.meta.modified"), modified, ix, cy, iw);
		cy = meta(g, Lang.t("nocturne.profile.meta.size"), size, ix, cy, iw);
		cy = meta(g, Lang.t("nocturne.profile.meta.format"), ProfileFormat.FORMAT_ID + " v" + dev.nocturne.client.config.ConfigMigration.CURRENT_SCHEMA, ix, cy, iw);
		cy += 10;

		float bw = (iw - 6) / 2f;
		load.setEnabled(!active);
		load.bounds(ix, cy, iw, 22);
		screen.draw(g, load);
		cy += 28;
		rename.bounds(ix, cy, bw, 20);
		screen.draw(g, rename);
		duplicate.bounds(ix + bw + 6, cy, bw, 20);
		screen.draw(g, duplicate);
		cy += 26;
		export.setEnabled(!dialogOpen);
		export.bounds(ix, cy, bw, 20);
		screen.draw(g, export);
		delete.setEnabled(profiles.names().size() > 1);
		delete.bounds(ix + bw + 6, cy, bw, 20);
		screen.draw(g, delete);
		cy += 26;
		if (deleteArmed()) {
			Text.draw(g, Text.ellipsize(Lang.t("nocturne.profile.delete.hint"), FontRole.SMALL, iw), FontRole.SMALL, ix, cy + 2, Theme.DANGER);
		}
		openFolder.bounds(ix - 6, y + h - 30, openFolder.preferredWidth(), 20);
		screen.draw(g, openFolder);
	}

	private float meta(GuiGraphics g, String label, String value, float x, float y, float w) {
		Text.draw(g, label, FontRole.SMALL, x, y, Theme.TEXT_MUTED);
		Text.drawRight(g, Text.ellipsize(value, FontRole.SMALL, w * 0.65f), FontRole.SMALL, x + w, y, Theme.TEXT_SECONDARY);
		Render2D.hline(g, x, y + 11, w, Colors.withAlpha(Theme.BORDER, 0.6f));
		return y + 17;
	}

	private final class ProfileRow extends Widget {
		private final String name;

		ProfileRow(String name) {
			this.name = name;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			boolean isSelected = name.equals(selected);
			boolean active = name.equals(profiles.active());
			if (isSelected) {
				Render2D.roundRect(g, x, y, w, h, 8, Theme.SURFACE);
			} else if (hv > 0) {
				Render2D.roundRect(g, x, y, w, h, 8, Colors.withAlpha(Theme.SURFACE_HOVER, hv));
			}
			Text.icon(g, active ? Icons.CHECK : Icons.FOLDER, FontRole.ICONS, x + 18, y + h / 2f, active ? Theme.accent() : Theme.TEXT_SECONDARY);
			if (name.equals(renaming)) return;
			float badgeW = 0;
			if (active) {
				String badge = Lang.t("nocturne.profile.active");
				badgeW = Text.width(badge, FontRole.SMALL) + 12;
				float bx = x + w - 10 - badgeW;
				Render2D.roundRect(g, bx, y + (h - 14) / 2f, badgeW, 14, 7, Theme.accentSoft());
				Text.drawMiddle(g, badge, FontRole.SMALL, bx + 6, y + (h - 14) / 2f, 14, Theme.accent());
			}
			Text.drawMiddle(g, Text.ellipsize(name, FontRole.MEDIUM, w - 50 - badgeW), FontRole.MEDIUM, x + 34, y, h, Theme.TEXT_PRIMARY);
			if (focused) Render2D.focusRing(g, x, y, w, h, 8, Theme.accent());
		}

		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public void setFocused(boolean value) {
			super.setFocused(value);
			if (value) selected = name;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!UiHost.isHoverable(this, mx, my) || name.equals(renaming)) return false;
			selected = name;
			return true;
		}

		@Override
		public void activate() {
			if (!name.equals(profiles.active())) screen.report(screen.nocturne().loadProfile(name));
		}
	}
}
