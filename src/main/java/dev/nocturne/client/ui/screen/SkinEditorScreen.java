package dev.nocturne.client.ui.screen;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.skin.Skins;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.ColorButton;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.Segmented;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.components.Toggle;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * A skin editor: paint the 64×64 skin texture pixel by pixel with a live 3D preview, then save it to the skin
 * library or make it the account's skin. Areas the game never shows are dimmed so the player knows where to paint.
 */
public final class SkinEditorScreen extends NocturneScreen {
	private static final int S = Skins.Image.SIZE;
	private static final int UNDO_LIMIT = 64;
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne", "skin_editor/canvas");
	private static final float PAD = 16, COLUMN_W = 156, PREVIEW_MIN_W = 170;

	private enum Tool { PENCIL, ERASER, FILL, PICK }

	/** One face of a model part on the texture; overlay faces belong to the second layer. */
	private record Face(int x, int y, int w, int h, boolean overlay) {
		boolean contains(int px, int py) {
			return px >= x && py >= y && px < x + w && py < y + h;
		}
	}

	private int[] pixels;
	private boolean slim;
	private boolean showOverlay = true;
	private Tool tool = Tool.PENCIL;
	private final ColorSetting color = new ColorSetting("skin_editor_color", 0xFF8587FF, false);
	private final List<Integer> recent = new ArrayList<>();
	private final Deque<int[]> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
	private List<Face> faces;
	private boolean dirty = true, busy;

	private NativeImage image;
	private DynamicTexture texture;
	private PlayerModel wideModel, slimModel;
	private float yaw = 20;

	private final TextField name = new TextField(40, c -> c != '/' && c != '\\').placeholder(Lang.t("nocturne.skins.name_placeholder"));
	private final Button save = new Button(() -> Lang.t("nocturne.skins.save"), Icons.DOWNLOAD, Button.Style.SECONDARY, this::save);
	private final Button apply = new Button(() -> Lang.t("nocturne.skins.apply"), Icons.UPLOAD, Button.Style.PRIMARY, this::apply);
	private final Button back = new Button(() -> Lang.t("nocturne.accounts.back"), Icons.X, Button.Style.GHOST, this::onClose);
	private final IconButton[] tools = {
			tool(Icons.PENCIL, "nocturne.skins.tool.pencil", Tool.PENCIL),
			tool(Icons.X, "nocturne.skins.tool.eraser", Tool.ERASER),
			tool(Icons.DROPLETS, "nocturne.skins.tool.fill", Tool.FILL),
			tool(Icons.CROSSHAIR, "nocturne.skins.tool.pick", Tool.PICK)};
	private final IconButton undoButton = new IconButton(Icons.ROTATE_CCW, () -> Lang.t("nocturne.skins.undo"), this::undo);
	private final IconButton redoButton = new IconButton(Icons.ARROW_RIGHT, () -> Lang.t("nocturne.skins.redo"), this::redo);
	private final ColorButton colorButton = new ColorButton(color);
	private final Segmented<Boolean> model = new Segmented<>(List.of(false, true), () -> slim, v -> {
		slim = v;
		faces = null;
	}, v -> Lang.t(v ? "nocturne.skins.slim" : "nocturne.skins.classic"));
	private final Toggle overlayToggle = new Toggle(() -> showOverlay, v -> showOverlay = v);
	private final Button loadMine = new Button(() -> Lang.t("nocturne.skins.load_mine"), Icons.USERS, Button.Style.SECONDARY,
			() -> load(Skins.current()));
	private final Button loadNew = new Button(() -> Lang.t("nocturne.skins.load_new"), Icons.PLUS, Button.Style.GHOST,
			() -> replace(Skins.defaultSkin(minecraft.getUser().getProfileId())));
	private final TextField player = new TextField(16, c -> Character.isLetterOrDigit(c) || c == '_')
			.placeholder(Lang.t("nocturne.skins.player_placeholder")).icon(Icons.SEARCH);
	private final IconButton loadPlayer = new IconButton(Icons.DOWNLOAD, () -> Lang.t("nocturne.skins.import"), this::loadPlayer);
	private final Canvas canvas = new Canvas();
	private final Preview preview = new Preview();

	public SkinEditorScreen(Screen parent, Skins.Image start, String skinName) {
		super(Component.translatable("nocturne.skins.editor"), parent);
		pixels = start.argb().clone();
		slim = start.slim();
		name.setText(skinName);
		player.onSubmit(s -> loadPlayer());
	}

	private IconButton tool(char icon, String key, Tool value) {
		return new IconButton(icon, () -> Lang.t(key), () -> tool = value).activeWhen(() -> tool == value, Theme.accent());
	}

	@Override
	protected void init() {
		super.init();
		try {
			if (wideModel == null) {
				EntityModelSet models = minecraft.getEntityModels();
				wideModel = new PlayerModel(models.bakeLayer(ModelLayers.PLAYER), false);
				slimModel = new PlayerModel(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
			}
			if (texture == null) {
				image = new NativeImage(S, S, true);
				texture = new DynamicTexture(TEXTURE::toString, image);
				minecraft.getTextureManager().register(TEXTURE, texture);
				dirty = true;
			}
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Skin editor: preview unavailable", e);
			wideModel = null;
		}
	}

	@Override
	public void removed() {
		if (texture != null) {
			minecraft.getTextureManager().release(TEXTURE); // closes the texture and its image
			texture = null;
			image = null;
		}
		super.removed();
	}

	// ------------------------------------------------------------------ editing

	private void snapshot() {
		undo.push(pixels.clone());
		if (undo.size() > UNDO_LIMIT) undo.removeLast();
		redo.clear();
	}

	private void undo() {
		if (undo.isEmpty()) return;
		redo.push(pixels);
		pixels = undo.pop();
		dirty = true;
	}

	private void redo() {
		if (redo.isEmpty()) return;
		undo.push(pixels);
		pixels = redo.pop();
		dirty = true;
	}

	private void replace(Skins.Image next) {
		snapshot();
		pixels = next.argb().clone();
		slim = next.slim();
		faces = null;
		dirty = true;
	}

	private void set(int px, int py, int argb) {
		if (px < 0 || py < 0 || px >= S || py >= S || pixels[py * S + px] == argb) return;
		pixels[py * S + px] = argb;
		dirty = true;
	}

	/** Paints with the current tool at a texture pixel; a drag joins the previous pixel with a line. */
	private void paint(int px, int py, int fromX, int fromY) {
		int argb = tool == Tool.ERASER ? 0 : color.argb() | 0xFF000000;
		int dx = Math.abs(px - fromX), dy = -Math.abs(py - fromY), sx = fromX < px ? 1 : -1, sy = fromY < py ? 1 : -1, err = dx + dy;
		int x = fromX, y = fromY;
		while (true) {
			set(x, y, argb);
			if (x == px && y == py) break;
			int e2 = 2 * err;
			if (e2 >= dy) {
				err += dy;
				x += sx;
			}
			if (e2 <= dx) {
				err += dx;
				y += sy;
			}
		}
	}

	/** Fills the same-coloured area around a pixel, without leaving the face it belongs to. */
	private void fill(int px, int py) {
		Face face = faceAt(px, py);
		if (face == null) return;
		int target = pixels[py * S + px], argb = color.argb() | 0xFF000000;
		if (target == argb) return;
		Deque<int[]> queue = new ArrayDeque<>();
		queue.add(new int[]{px, py});
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			if (!face.contains(p[0], p[1]) || pixels[p[1] * S + p[0]] != target) continue;
			pixels[p[1] * S + p[0]] = argb;
			queue.add(new int[]{p[0] + 1, p[1]});
			queue.add(new int[]{p[0] - 1, p[1]});
			queue.add(new int[]{p[0], p[1] + 1});
			queue.add(new int[]{p[0], p[1] - 1});
		}
		dirty = true;
	}

	private void pick(int px, int py) {
		int argb = pixels[py * S + px];
		if ((argb >>> 24) == 0) return;
		color.set(argb | 0xFF000000);
	}

	/** Remembers a colour once it has been painted with, newest first. */
	private void remember(int argb) {
		recent.remove(Integer.valueOf(argb));
		recent.addFirst(argb);
		if (recent.size() > 16) recent.removeLast();
	}

	private Face faceAt(int px, int py) {
		for (Face f : faces()) if (f.contains(px, py)) return f;
		return null;
	}

	/** Every face of the player model on the 64×64 texture (arms are 3 wide on slim skins). */
	private List<Face> faces() {
		if (faces != null) return faces;
		int arm = slim ? 3 : 4;
		List<Face> out = new ArrayList<>();
		int[][] parts = { // u, v, width, height, depth, overlay
				{0, 0, 8, 8, 8, 0}, {32, 0, 8, 8, 8, 1}, {16, 16, 8, 12, 4, 0}, {16, 32, 8, 12, 4, 1},
				{40, 16, arm, 12, 4, 0}, {40, 32, arm, 12, 4, 1}, {32, 48, arm, 12, 4, 0}, {48, 48, arm, 12, 4, 1},
				{0, 16, 4, 12, 4, 0}, {0, 32, 4, 12, 4, 1}, {16, 48, 4, 12, 4, 0}, {0, 48, 4, 12, 4, 1}};
		for (int[] p : parts) {
			int u = p[0], v = p[1], w = p[2], h = p[3], d = p[4];
			boolean overlay = p[5] == 1;
			out.add(new Face(u + d, v, w, d, overlay));             // top
			out.add(new Face(u + d + w, v, w, d, overlay));         // bottom
			out.add(new Face(u, v + d, d, h, overlay));             // right
			out.add(new Face(u + d, v + d, w, h, overlay));         // front
			out.add(new Face(u + d + w, v + d, d, h, overlay));     // left
			out.add(new Face(u + d + w + d, v + d, w, h, overlay)); // back
		}
		return faces = out;
	}

	private Skins.Image current() {
		return new Skins.Image(pixels.clone(), slim);
	}

	// ------------------------------------------------------------------ actions

	private void save() {
		try {
			String n = name.text().isBlank() ? "skin" : name.text();
			Skins.Saved saved = Skins.save(n, current());
			name.setText(saved.name());
			notify(true, Lang.t("nocturne.skins.saved", saved.name()));
		} catch (IOException | Skins.SkinException e) {
			fail(e);
		}
	}

	private void apply() {
		run(Skins.upload(current()), () -> notify(true, Lang.t("nocturne.skins.applied", name.text().isBlank() ? minecraft.getUser().getName() : name.text())));
	}

	private void loadPlayer() {
		String n = player.text().trim();
		if (!n.isEmpty()) load(Skins.byName(n));
	}

	private void load(CompletableFuture<Skins.Image> task) {
		if (busy) return;
		busy = true;
		task.whenComplete((img, error) -> minecraft.execute(() -> {
			busy = false;
			if (error != null) fail(error);
			else replace(img);
		}));
	}

	private void run(CompletableFuture<?> task, Runnable onSuccess) {
		if (busy) return;
		busy = true;
		task.whenComplete((v, error) -> minecraft.execute(() -> {
			busy = false;
			if (error == null) onSuccess.run();
			else fail(error);
		}));
	}

	private void fail(Throwable error) {
		Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
		Nocturne.LOG.warn("Skin editor: {}", cause.getMessage());
		notify(false, Lang.t(cause instanceof Skins.SkinException se ? se.key : "nocturne.skins.error.file"));
	}

	private void notify(boolean success, String text) {
		Nocturne.get().notifications().push(Lang.t("nocturne.skins.editor"), text, success ? Icons.CHECK : Icons.ALERT,
				success ? Theme.SUCCESS : Theme.DANGER);
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (event.hasControlDown() && event.key() == 90) { // Z
			if (event.hasShiftDown()) redo();
			else undo();
			return true;
		}
		if (event.hasControlDown() && event.key() == 89) { // Y
			redo();
			return true;
		}
		if (event.hasControlDown() || event.hasAltDown()) return false;
		Tool next = switch (event.key()) {
			case 66 -> Tool.PENCIL; // B
			case 69 -> Tool.ERASER; // E
			case 71 -> Tool.FILL;   // G
			case 73 -> Tool.PICK;   // I
			default -> null;
		};
		if (next == null) return false;
		tool = next;
		return true;
	}

	// ------------------------------------------------------------------ rendering

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		NightScene.draw(g, width, height, 0, 0);
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		if (dirty && image != null) {
			for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) image.setPixel(x, y, pixels[y * S + x]);
			texture.upload();
			dirty = false;
		}
		Render2D.rect(g, 0, 0, viewW, viewH, Colors.withAlpha(0xFF000000, 0.45f));

		// Top bar: title, name, save, apply, back.
		float top = 14;
		Text.draw(g, Lang.t("nocturne.skins.editor"), FontRole.SEMIBOLD, PAD, top + 7, Theme.TEXT_PRIMARY);
		float bw = back.preferredWidth(), aw = apply.preferredWidth(), sw = save.preferredWidth();
		back.bounds(viewW - PAD - bw, top, bw, 24);
		apply.setEnabled(!busy && Skins.canUpload());
		apply.bounds(back.x - 8 - aw, top, aw, 24);
		save.bounds(apply.x - 8 - sw, top, sw, 24);
		name.bounds(save.x - 8 - 170, top, 170, 24);
		draw(g, name);
		draw(g, save);
		draw(g, apply);
		draw(g, back);

		float bodyY = top + 24 + 16;
		renderColumn(g, PAD, bodyY);

		// Canvas: as large as fits, whole units per texture pixel when possible.
		float canvasX = PAD + COLUMN_W + PAD;
		float avail = Math.min(viewH - bodyY - PAD, viewW - canvasX - PAD - PREVIEW_MIN_W - PAD);
		float px = Math.max(2, (float) Math.floor(avail / S));
		float size = px * S;
		canvas.bounds(canvasX, bodyY, size, size);
		draw(g, canvas);

		float previewX = canvasX + size + PAD;
		preview.bounds(previewX, bodyY, viewW - previewX - PAD, size);
		draw(g, preview);
	}

	private void renderColumn(GuiGraphics g, float x, float y) {
		Render2D.roundRect(g, x - 8, y - 8, COLUMN_W + 16, viewH - y - PAD + 16, 12, Colors.withAlpha(Theme.MIDNIGHT, 0.8f));
		float s = 22, gap = (COLUMN_W - 6 * s) / 5f;
		for (int i = 0; i < tools.length; i++) {
			tools[i].bounds(x + i * (s + gap), y, s, s);
			draw(g, tools[i]);
		}
		undoButton.setEnabled(!undo.isEmpty());
		undoButton.bounds(x + 4 * (s + gap), y, s, s);
		draw(g, undoButton);
		redoButton.setEnabled(!redo.isEmpty());
		redoButton.bounds(x + 5 * (s + gap), y, s, s);
		draw(g, redoButton);
		y += s + 10;

		colorButton.bounds(x, y, COLUMN_W, 26);
		draw(g, colorButton);
		y += 26 + 8;
		renderSwatches(g, x, y);
		y += 2 * 16 + 4 + 10;

		model.bounds(x, y, COLUMN_W, 22);
		draw(g, model);
		y += 22 + 10;
		Text.drawMiddle(g, Lang.t("nocturne.skins.overlay"), FontRole.SMALL, x, y, Toggle.HEIGHT, Theme.TEXT_SECONDARY);
		overlayToggle.bounds(x + COLUMN_W - Toggle.WIDTH, y, Toggle.WIDTH, Toggle.HEIGHT);
		draw(g, overlayToggle);
		y += Toggle.HEIGHT + 14;

		Render2D.hline(g, x, y, COLUMN_W, Colors.withAlpha(0xFFFFFFFF, 0.07f));
		y += 10;
		float half = (COLUMN_W - 6) / 2f;
		loadMine.setEnabled(!busy);
		loadMine.bounds(x, y, half, 24);
		draw(g, loadMine);
		loadNew.bounds(x + half + 6, y, half, 24);
		draw(g, loadNew);
		y += 24 + 8;
		player.bounds(x, y, COLUMN_W - 28, 24);
		draw(g, player);
		loadPlayer.setEnabled(!busy);
		loadPlayer.bounds(x + COLUMN_W - 24, y + 1, 22, 22);
		draw(g, loadPlayer);
		y += 24 + 12;

		for (String line : Text.wrap(Lang.t("nocturne.skins.shortcuts"), FontRole.SMALL, COLUMN_W)) {
			if (y > viewH - PAD - 10) break;
			Text.draw(g, line, FontRole.SMALL, x, y, Theme.TEXT_MUTED);
			y += 12;
		}
	}

	private final Swatches swatches = new Swatches();

	private void renderSwatches(GuiGraphics g, float x, float y) {
		swatches.bounds(x, y, COLUMN_W, 2 * 16 + 4);
		draw(g, swatches);
	}

	/** Recently used colours; a click picks one. */
	private final class Swatches extends Widget {
		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float cell = 16, gap = (w - 8 * cell) / 7f;
			for (int i = 0; i < 16; i++) {
				float cx = x + (i % 8) * (cell + gap), cy = y + (i / 8) * (cell + 4);
				if (i < recent.size()) {
					Render2D.roundRect(g, cx, cy, cell, cell, 4, recent.get(i));
					if ((recent.get(i) | 0xFF000000) == (color.argb() | 0xFF000000)) Render2D.roundOutline(g, cx - 1, cy - 1, cell + 2, cell + 2, 5, Theme.accent());
				} else {
					Render2D.roundOutline(g, cx, cy, cell, cell, 4, Colors.withAlpha(0xFFFFFFFF, 0.08f));
				}
			}
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!contains(mx, my)) return false;
			float cell = 16, gap = (w - 8 * cell) / 7f;
			int col = (int) ((mx - x) / (cell + gap)), row = (int) ((my - y) / (cell + 4));
			int i = row * 8 + col;
			if (col < 8 && row < 2 && i < recent.size()) color.set(recent.get(i));
			return true;
		}
	}

	/** The texture, pixel by pixel. Left button: the current tool; right button: pick a colour. */
	private final class Canvas extends Widget {
		private int lastX = -1, lastY = -1;
		private boolean stroke;

		private int pixelX(double mx) {
			return (int) Math.floor((mx - x) / (w / S));
		}

		private int pixelY(double my) {
			return (int) Math.floor((my - y) / (h / S));
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float p = w / S;
			Render2D.rect(g, x - 2, y - 2, w + 4, h + 4, Colors.withAlpha(Theme.MIDNIGHT, 0.9f));
			Render2D.rect(g, x, y, w, h, 0xFF0B0B12);
			// Painted areas get a checkerboard (transparency shows), unused ones stay dark.
			for (Face f : faces()) {
				for (int cy = 0; cy < f.h(); cy += 2) {
					for (int cx = 0; cx < f.w(); cx += 2) {
						boolean light = ((f.x() + cx) / 2 + (f.y() + cy) / 2) % 2 == 0;
						Render2D.rect(g, x + (f.x() + cx) * p, y + (f.y() + cy) * p, Math.min(2, f.w() - cx) * p, Math.min(2, f.h() - cy) * p,
								light ? 0xFF2A2A36 : 0xFF20202A);
					}
				}
			}
			Render2D.image(g, TEXTURE, x, y, w, h, 0xFFFFFFFF);
			if (p >= 5) {
				int line = Colors.withAlpha(0xFFFFFFFF, 0.05f);
				for (int i = 1; i < S; i++) {
					Render2D.vline(g, x + i * p, y, h, line);
					Render2D.hline(g, x, y + i * p, w, line);
				}
			}
			for (Face f : faces()) {
				Render2D.outline(g, x + f.x() * p, y + f.y() * p, f.w() * p, f.h() * p, 0.5f,
						Colors.withAlpha(f.overlay() ? Theme.SECONDARY : Theme.accent(), 0.35f));
			}
			int hx = pixelX(mx), hy = pixelY(my);
			if (contains(mx, my) && hx >= 0 && hy >= 0 && hx < S && hy < S) {
				Render2D.outline(g, x + hx * p, y + hy * p, p, p, 1, 0xFFFFFFFF);
				Face face = faceAt(hx, hy);
				String where = hx + ", " + hy + (face == null ? "" : face.overlay() ? "  ·  " + Lang.t("nocturne.skins.layer.outer") : "  ·  " + Lang.t("nocturne.skins.layer.base"));
				Text.draw(g, where, FontRole.SMALL, x, y + h + 4, Theme.TEXT_MUTED);
			}
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!contains(mx, my)) return false;
			int px = pixelX(mx), py = pixelY(my);
			if (px < 0 || py < 0 || px >= S || py >= S) return true;
			if (button == 1 || tool == Tool.PICK) {
				pick(px, py);
				if (tool == Tool.PICK) tool = Tool.PENCIL;
				return true;
			}
			if (button != 0) return false;
			snapshot();
			if (tool == Tool.FILL) {
				fill(px, py);
				remember(color.argb() | 0xFF000000);
				return true;
			}
			stroke = true;
			lastX = px;
			lastY = py;
			paint(px, py, px, py);
			if (tool == Tool.PENCIL) remember(color.argb() | 0xFF000000);
			return true;
		}

		@Override
		public boolean mouseDragged(double mx, double my, int button) {
			if (!stroke) return false;
			int px = Math.max(0, Math.min(S - 1, pixelX(mx))), py = Math.max(0, Math.min(S - 1, pixelY(my)));
			paint(px, py, lastX, lastY);
			lastX = px;
			lastY = py;
			return true;
		}

		@Override
		public boolean mouseReleased(double mx, double my, int button) {
			stroke = false;
			return true;
		}
	}

	/** The 3D player wearing the skin being edited; drag to turn it. */
	private final class Preview extends Widget {
		private double dragX = Double.NaN;

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			Render2D.roundRect(g, x, y, w, h, 12, Colors.withAlpha(Theme.MIDNIGHT, 0.7f));
			Render2D.glow(g, x + w / 2f, y + h * 0.45f, w * 0.5f, h * 0.45f, Colors.withAlpha(Theme.accent(), 0.12f));
			Text.drawCentered(g, Lang.t("nocturne.skins.drag_to_turn"), FontRole.SMALL, x + w / 2f, y + h - 16, Theme.TEXT_MUTED);
			if (wideModel == null) return;
			PlayerModel m = slim ? slimModel : wideModel;
			m.resetPose();
			m.setAllVisible(true);
			m.hat.visible = m.jacket.visible = m.leftSleeve.visible = m.rightSleeve.visible = showOverlay;
			m.leftPants.visible = m.rightPants.visible = showOverlay;

			float s = (float) (unit / guiScale());
			float boxH = h - 36;
			float cx = x + w / 2f, cy = y + 8 + boxH / 2f;
			int x0 = Math.round((cx - boxH * 0.5f) * s), x1 = Math.round((cx + boxH * 0.5f) * s);
			int y0 = Math.round((cy - boxH * 0.5f) * s), y1 = Math.round((cy + boxH * 0.5f) * s);
			Matrix3x2fStack pose = g.pose();
			pose.pushMatrix();
			pose.scale(1f / s, 1f / s);
			g.submitSkinRenderState(m, TEXTURE, 0.9f * (y1 - y0) / 2.125f, -4f, yaw, -1.0625f, x0, y0, x1, y1);
			pose.popMatrix();
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!contains(mx, my)) return false;
			dragX = mx;
			return true;
		}

		@Override
		public boolean mouseDragged(double mx, double my, int button) {
			if (Double.isNaN(dragX)) return false;
			yaw += (float) (mx - dragX) * 1.6f;
			dragX = mx;
			return true;
		}

		@Override
		public boolean mouseReleased(double mx, double my, int button) {
			dragX = Double.NaN;
			return true;
		}
	}
}
