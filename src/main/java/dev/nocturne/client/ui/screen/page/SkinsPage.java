package dev.nocturne.client.ui.screen.page;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.online.SkinHeads;
import dev.nocturne.client.skin.Skins;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.screen.SkinEditorScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** The skin library: change the account's skin in game, import skins by player name, open the skin editor. */
public final class SkinsPage extends Page {
	private record Card(Skins.Saved skin, Button apply, IconButton edit, IconButton delete) {
	}

	private final TextField player = new TextField(16, c -> Character.isLetterOrDigit(c) || c == '_')
			.placeholder(Lang.t("nocturne.skins.player_placeholder")).icon(Icons.SEARCH);
	private final Button importPlayer = new Button(() -> Lang.t("nocturne.skins.import"), Icons.DOWNLOAD, Button.Style.SECONDARY, this::importPlayer);
	private final Button saveCurrent = new Button(() -> Lang.t("nocturne.skins.save_current"), Icons.COPY, Button.Style.GHOST, this::saveCurrent);
	private final Button create = new Button(() -> Lang.t("nocturne.skins.create"), Icons.PENCIL, Button.Style.PRIMARY, this::create);
	private final Button openFolder = new Button(() -> Lang.t("nocturne.packs.open_folder"), Icons.FOLDER_OPEN, Button.Style.GHOST, this::openFolder);
	private final ScrollArea scroll = new ScrollArea();
	private final List<Card> cards = new ArrayList<>();
	private final Map<String, Identifier> faces = new HashMap<>();
	private boolean busy;
	private int counter;

	public SkinsPage(ClickGuiScreen screen) {
		super(screen);
		player.onSubmit(s -> importPlayer());
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.page.skins.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.skins");
	}

	@Override
	public void onOpen() {
		reload();
	}

	@Override
	public void onClose() {
		releaseFaces();
	}

	private void releaseFaces() {
		for (Identifier id : faces.values()) {
			if (id != null) Minecraft.getInstance().getTextureManager().release(id);
		}
		faces.clear();
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	// ------------------------------------------------------------------ actions

	private void reload() {
		releaseFaces(); // a skin saved under an existing name has a new face
		cards.clear();
		for (Skins.Saved s : Skins.list()) {
			cards.add(new Card(s,
					new Button(() -> Lang.t("nocturne.skins.apply"), Icons.UPLOAD, Button.Style.PRIMARY, () -> apply(s)),
					new IconButton(Icons.PENCIL, () -> Lang.t("nocturne.skins.edit"), () -> edit(s)),
					new IconButton(Icons.TRASH, () -> Lang.t("nocturne.skins.delete"), () -> delete(s))));
		}
	}

	private void apply(Skins.Saved saved) {
		Skins.Image image;
		try {
			image = Skins.load(saved);
		} catch (IOException | Skins.SkinException e) {
			fail(e);
			return;
		}
		run(Skins.upload(image), () -> notify(true, Lang.t("nocturne.skins.applied", saved.name())));
	}

	private void edit(Skins.Saved saved) {
		try {
			Minecraft.getInstance().setScreen(new SkinEditorScreen(screen, Skins.load(saved), saved.name()));
		} catch (IOException | Skins.SkinException e) {
			fail(e);
		}
	}

	private void delete(Skins.Saved saved) {
		try {
			Files.deleteIfExists(saved.file());
		} catch (IOException e) {
			Nocturne.LOG.warn("Could not delete skin {}", saved.file(), e);
		}
		reload();
	}

	private void importPlayer() {
		String name = player.text().trim();
		if (name.isEmpty()) return;
		run(Skins.byName(name).thenAccept(image -> save(name, image)), () -> {
			player.setText("");
			notify(true, Lang.t("nocturne.skins.imported", name));
		});
	}

	private void saveCurrent() {
		String name = Minecraft.getInstance().getUser().getName();
		run(Skins.current().thenAccept(image -> save(name, image)), () -> notify(true, Lang.t("nocturne.skins.imported", name)));
	}

	private void create() {
		Minecraft.getInstance().setScreen(new SkinEditorScreen(screen, Skins.defaultSkin(Minecraft.getInstance().getUser().getProfileId()), ""));
	}

	private void openFolder() {
		try {
			Files.createDirectories(Skins.dir());
		} catch (IOException ignored) {
			// openPath reports the missing folder itself.
		}
		Util.getPlatform().openPath(Skins.dir());
	}

	private static void save(String name, Skins.Image image) {
		try {
			Skins.save(name, image);
		} catch (IOException e) {
			throw new Skins.SkinException("nocturne.skins.error.file", e.toString());
		}
	}

	private void run(CompletableFuture<?> task, Runnable onSuccess) {
		if (busy) return;
		busy = true;
		task.whenComplete((v, error) -> Minecraft.getInstance().execute(() -> {
			busy = false;
			reload();
			if (error == null) onSuccess.run();
			else fail(error);
		}));
	}

	private void fail(Throwable error) {
		Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
		Nocturne.LOG.warn("Skin action failed: {}", cause.getMessage());
		notify(false, Lang.t(cause instanceof Skins.SkinException se ? se.key : "nocturne.skins.error.file"));
	}

	private void notify(boolean success, String text) {
		screen.nocturne().notifications().push(Lang.t("nocturne.nav.skins"), text,
				success ? Icons.CHECK : Icons.ALERT, success ? Theme.SUCCESS : Theme.DANGER);
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		float barH = 20;
		float iw = importPlayer.preferredWidth(), sw = saveCurrent.preferredWidth(), cw = create.preferredWidth();
		float fieldW = Math.max(120, w - iw - sw - cw - 24);
		player.bounds(x, y, fieldW, barH);
		screen.draw(g, player);
		importPlayer.setEnabled(!busy);
		importPlayer.bounds(x + fieldW + 8, y, iw, barH);
		screen.draw(g, importPlayer);
		saveCurrent.setEnabled(!busy);
		saveCurrent.bounds(x + w - cw - sw - 8, y, sw, barH);
		screen.draw(g, saveCurrent);
		create.bounds(x + w - cw, y, cw, barH);
		screen.draw(g, create);

		float noteY = y + barH + 8;
		boolean online = Skins.canUpload();
		Text.draw(g, Lang.t(online ? "nocturne.skins.note" : "nocturne.skins.offline"), FontRole.SMALL, x, noteY,
				online ? Theme.TEXT_MUTED : Theme.WARNING);

		float listY = noteY + 18;
		float footerH = 24;
		float listH = h - (listY - y) - footerH;
		if (cards.isEmpty()) {
			Text.icon(g, Icons.USERS, FontRole.ICONS_LARGE, x + w / 2f, listY + listH / 2f - 12, Theme.TEXT_MUTED);
			Text.drawCentered(g, Lang.t("nocturne.skins.empty"), FontRole.BODY, x + w / 2f, listY + listH / 2f + 4, Theme.TEXT_SECONDARY);
		} else {
			renderGrid(g, x, listY, w, listH, mx, my, online);
		}

		openFolder.bounds(x - 6, y + h - footerH + 4, openFolder.preferredWidth(), 20);
		screen.draw(g, openFolder);
	}

	private void renderGrid(GuiGraphics g, float x, float y, float w, float h, double mx, double my, boolean online) {
		scroll.viewport(x - 4, y, w + 8, h);
		float offset = scroll.offset();
		screen.pushClip(g, x - 4, y, w + 8, h);
		int columns = Math.max(1, (int) ((w + 8) / 200));
		float gap = 8, cardW = (w - gap * (columns - 1)) / columns, cardH = 58;
		float top = y - offset;
		for (int i = 0; i < cards.size(); i++) {
			float cx = x + (i % columns) * (cardW + gap), cy = top + (i / columns) * (cardH + gap);
			if (cy + cardH < y - 4 || cy > y + h + 4) continue;
			card(g, cards.get(i), cx, cy, cardW, cardH, mx, my, online);
		}
		screen.popClip(g);
		scroll.setContentHeight(((cards.size() + columns - 1) / columns) * (cardH + gap));
		scroll.end(g, mx, my);
	}

	private void card(GuiGraphics g, Card card, float x, float y, float w, float h, double mx, double my, boolean online) {
		boolean hover = mx >= x && my >= y && mx < x + w && my < y + h;
		Render2D.roundRectBordered(g, x, y, w, h, 9, hover ? Theme.SURFACE_HOVER : Theme.SURFACE,
				Colors.withAlpha(Theme.BORDER, hover ? 1f : 0.6f), 0.5f);
		float fs = h - 18;
		Identifier face = face(card.skin());
		if (face != null) Render2D.image(g, face, x + 9, y + 9, fs, fs, 0xFFFFFFFF);
		else Render2D.roundRect(g, x + 9, y + 9, fs, fs, 6, Theme.SURFACE_ELEVATED);

		card.delete().bounds(x + w - 30, y + 8, 22, 22);
		screen.draw(g, card.delete());
		card.edit().bounds(card.delete().x - 24, y + 8, 22, 22);
		screen.draw(g, card.edit());

		float tx = x + 9 + fs + 10, tw = card.edit().x - tx - 4;
		Text.draw(g, Text.ellipsize(card.skin().name(), FontRole.SEMIBOLD, tw), FontRole.SEMIBOLD, tx, y + 11, Theme.TEXT_PRIMARY);
		Text.draw(g, Lang.t(card.skin().slim() ? "nocturne.skins.slim" : "nocturne.skins.classic"), FontRole.SMALL, tx, y + 25, Theme.TEXT_MUTED);
		float aw = Math.max(80, card.apply().preferredWidth());
		card.apply().setEnabled(online && !busy);
		card.apply().bounds(x + w - aw - 8, y + h - 26, aw, 20);
		screen.draw(g, card.apply());
	}

	/** The skin's face as a small texture, read once per file. */
	private Identifier face(Skins.Saved skin) {
		String key = skin.file().toString();
		Identifier id = faces.get(key);
		if (id != null || faces.containsKey(key)) return id;
		faces.put(key, null);
		try {
			NativeImage face = SkinHeads.face(Files.readAllBytes(skin.file()));
			if (face == null) return null;
			id = Identifier.fromNamespaceAndPath("nocturne", "skins/face_" + (counter++));
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, face));
			faces.put(key, id);
			return id;
		} catch (Exception e) {
			return null;
		}
	}
}
