package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.modrinth.ModrinthPacks;
import dev.nocturne.client.modrinth.PackIcons;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.Segmented;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.components.Toggle;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Resource packs from Modrinth: search, sort, download into the resourcepacks folder and enable, without leaving
 * the game. Requests run in the background; results are applied on the render thread.
 */
public final class ResourcePacksPage extends Page {
	private static final int PAGE_SIZE = 20;
	private static final long SEARCH_DELAY_MS = 350;

	private enum Status { IDLE, LOADING, ERROR }

	private enum PackState { NONE, DOWNLOADING, FAILED }

	private final TextField search;
	private final Segmented<ModrinthPacks.Sort> sort;
	private final Toggle versionOnly;
	private final Button openFolder;
	private final ScrollArea scroll = new ScrollArea();
	private final Map<String, Button> buttons = new HashMap<>();
	private final Map<String, PackState> states = new HashMap<>();

	private final List<ModrinthPacks.Hit> hits = new ArrayList<>();
	private int total;
	private Status status = Status.IDLE;
	private int generation;
	private boolean loadingMore;

	private ModrinthPacks.Sort sortValue = ModrinthPacks.Sort.DOWNLOADS;
	private boolean onlyThisVersion = true;
	private String query = "";
	private String requestedQuery;
	private long changedAt;

	public ResourcePacksPage(ClickGuiScreen screen) {
		super(screen);
		search = new TextField(64, c -> true).placeholder(Lang.t("nocturne.packs.search")).icon(Icons.SEARCH)
				.onChange(text -> {
					query = text;
					changedAt = System.currentTimeMillis();
				})
				.onSubmit(text -> {
					query = text;
					refresh();
				});
		sort = new Segmented<>(List.of(ModrinthPacks.Sort.DOWNLOADS, ModrinthPacks.Sort.NEWEST, ModrinthPacks.Sort.UPDATED),
				() -> sortValue, value -> {
			sortValue = value;
			refresh();
		}, value -> Lang.t("nocturne.packs.sort." + value.name().toLowerCase(Locale.ROOT)));
		versionOnly = new Toggle(() -> onlyThisVersion, value -> {
			onlyThisVersion = value;
			refresh();
		});
		openFolder = new Button(() -> Lang.t("nocturne.packs.open_folder"), Icons.FOLDER_OPEN, Button.Style.GHOST,
				() -> Util.getPlatform().openPath(Minecraft.getInstance().getResourcePackDirectory()));
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.page.packs.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.resource_packs");
	}

	@Override
	public void onOpen() {
		if (requestedQuery == null) refresh();
	}

	@Override
	public void onClose() {
		PackIcons.releaseAll();
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	// ------------------------------------------------------------------ requests

	private void refresh() {
		requestedQuery = query;
		hits.clear();
		total = 0;
		scroll.reset();
		load(0);
	}

	private void load(int offset) {
		int request = ++generation;
		status = Status.LOADING;
		loadingMore = offset > 0;
		ModrinthPacks.get().search(requestedQuery, sortValue, onlyThisVersion, offset, PAGE_SIZE).whenComplete((page, error) ->
				Minecraft.getInstance().execute(() -> {
					if (request != generation) return;
					loadingMore = false;
					if (error != null) {
						status = Status.ERROR;
						return;
					}
					hits.addAll(page.hits());
					total = page.total();
					status = Status.IDLE;
				}));
	}

	private void download(ModrinthPacks.Hit hit) {
		if (states.get(hit.id()) == PackState.DOWNLOADING) return;
		states.put(hit.id(), PackState.DOWNLOADING);
		ModrinthPacks.get().download(hit).whenComplete((file, error) -> Minecraft.getInstance().execute(() -> {
			if (error != null) {
				Nocturne.LOG.warn("Resource pack download failed: {}", hit.slug(), error);
				states.put(hit.id(), PackState.FAILED);
				notify(false, Lang.t("nocturne.packs.failed", hit.title()));
				return;
			}
			states.remove(hit.id());
			notify(true, Lang.t("nocturne.packs.downloaded", hit.title()));
		}));
	}

	private void toggle(ModrinthPacks.Hit hit, String file) {
		boolean enable = !ModrinthPacks.isEnabled(file);
		try {
			boolean ok = ModrinthPacks.setEnabled(file, enable);
			if (enable && !ok) notify(false, Lang.t("nocturne.packs.enable_failed", hit.title()));
			else notify(true, Lang.t(enable ? "nocturne.packs.enabled" : "nocturne.packs.disabled", hit.title()));
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Could not change resource pack {}", file, e);
			notify(false, Lang.t("nocturne.packs.enable_failed", hit.title()));
		}
	}

	private void notify(boolean success, String text) {
		screen.nocturne().notifications().push(Lang.t("nocturne.nav.resource_packs"), text,
				success ? Icons.CHECK : Icons.ALERT, success ? Theme.SUCCESS : Theme.DANGER);
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		// Debounced search while typing.
		if (!query.equals(requestedQuery) && System.currentTimeMillis() - changedAt > SEARCH_DELAY_MS) refresh();

		// Toolbar: search, sort, version filter.
		float barH = 20;
		float sortW = 230;
		String versionLabel = Lang.t("nocturne.packs.only_version", ModrinthPacks.gameVersion());
		float versionW = Text.width(versionLabel, FontRole.SMALL) + Toggle.WIDTH + 10;
		float searchW = Math.max(140, w - sortW - versionW - 20);
		search.bounds(x, y, searchW, barH);
		screen.draw(g, search);
		sort.bounds(x + searchW + 8, y, Math.min(sortW, w - searchW - versionW - 20), barH);
		screen.draw(g, sort);
		float vx = x + w - versionW;
		Text.drawMiddle(g, versionLabel, FontRole.SMALL, vx, y, barH, Theme.TEXT_SECONDARY);
		versionOnly.bounds(x + w - Toggle.WIDTH, y + (barH - Toggle.HEIGHT) / 2f, Toggle.WIDTH, Toggle.HEIGHT);
		screen.draw(g, versionOnly);

		float listY = y + barH + 10;
		float footerH = 24;
		float listH = h - (listY - y) - footerH;

		if (hits.isEmpty()) {
			String message = switch (status) {
				case LOADING -> Lang.t("nocturne.packs.loading");
				case ERROR -> Lang.t("nocturne.packs.error");
				case IDLE -> Lang.t("nocturne.packs.empty");
			};
			char icon = status == Status.ERROR ? Icons.WIFI : status == Status.LOADING ? Icons.HOURGLASS : Icons.SEARCH;
			Text.icon(g, icon, FontRole.ICONS_LARGE, x + w / 2f, listY + listH / 2f - 12, Theme.TEXT_MUTED);
			Text.drawCentered(g, message, FontRole.BODY, x + w / 2f, listY + listH / 2f + 4, Theme.TEXT_SECONDARY);
		} else {
			renderList(g, x, listY, w, listH, mx, my);
		}

		// Footer: folder and attribution.
		float fy = y + h - footerH + 4;
		openFolder.bounds(x - 6, fy, openFolder.preferredWidth(), 20);
		screen.draw(g, openFolder);
		String credit = total > 0 ? Lang.t("nocturne.packs.credit_count", format(total)) : Lang.t("nocturne.packs.credit");
		Text.drawRight(g, credit, FontRole.SMALL, x + w, fy + 6, Theme.TEXT_MUTED);
	}

	private void renderList(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		scroll.viewport(x - 4, y, w + 8, h);
		float offset = scroll.offset();
		screen.pushClip(g, x - 4, y, w + 8, h);
		int columns = w >= 520 ? 2 : 1;
		float gap = 8;
		float cardW = (w - gap * (columns - 1)) / columns;
		float cardH = 66;
		float top = y - offset;
		for (int i = 0; i < hits.size(); i++) {
			float cx = x + (i % columns) * (cardW + gap);
			float cy = top + (i / columns) * (cardH + gap);
			if (cy + cardH < y - 4 || cy > y + h + 4) continue;
			card(g, hits.get(i), cx, cy, cardW, cardH, mx, my);
		}
		int rows = (hits.size() + columns - 1) / columns;
		float contentH = rows * (cardH + gap);
		if (status == Status.LOADING && loadingMore) {
			Text.drawCentered(g, Lang.t("nocturne.packs.loading"), FontRole.SMALL, x + w / 2f, top + contentH + 4, Theme.TEXT_MUTED);
			contentH += 22;
		}
		screen.popClip(g);
		scroll.setContentHeight(contentH);
		scroll.end(g, mx, my);

		// Infinite scroll: fetch the next page when the end comes into view.
		if (status == Status.IDLE && hits.size() < total && offset + h > contentH - cardH * 2) load(hits.size());
	}

	private void card(GuiGraphics g, ModrinthPacks.Hit hit, float x, float y, float w, float h, double mx, double my) {
		boolean hover = mx >= x && my >= y && mx < x + w && my < y + h;
		Render2D.roundRectBordered(g, x, y, w, h, 9, hover ? Theme.SURFACE_HOVER : Theme.SURFACE,
				Colors.withAlpha(Theme.BORDER, hover ? 1f : 0.6f), 0.5f);

		// Icon
		float is = h - 16;
		float ix = x + 8, iy = y + 8;
		Identifier icon = PackIcons.get(hit.iconUrl());
		if (icon != null) {
			Render2D.image(g, icon, ix, iy, is, is, 0xFFFFFFFF);
		} else {
			Render2D.roundRect(g, ix, iy, is, is, 7, Theme.SURFACE_ELEVATED);
			Text.icon(g, Icons.IMAGE, FontRole.ICONS_LARGE, ix + is / 2f, iy + is / 2f, Theme.TEXT_MUTED);
		}

		// Action button
		String file = ModrinthPacks.get().installedFile(hit.id());
		PackState state = states.getOrDefault(hit.id(), PackState.NONE);
		Button button = buttons.computeIfAbsent(hit.id(), id -> new Button(() -> label(hit), Icons.DOWNLOAD, Button.Style.PRIMARY, () -> act(hit)));
		boolean enabled = file != null && ModrinthPacks.isEnabled(file);
		button.setStyle(state == PackState.FAILED ? Button.Style.DANGER : file == null ? Button.Style.PRIMARY
				: enabled ? Button.Style.GHOST : Button.Style.SECONDARY);
		button.setEnabled(state != PackState.DOWNLOADING);
		float bw = Math.max(86, button.preferredWidth());
		button.bounds(x + w - bw - 8, y + h - 28, bw, 20);
		screen.draw(g, button);

		// Text
		float tx = ix + is + 10;
		float tw = x + w - tx - 10;
		Text.draw(g, Text.ellipsize(hit.title(), FontRole.SEMIBOLD, tw), FontRole.SEMIBOLD, tx, y + 9, Theme.TEXT_PRIMARY);
		String by = Lang.t("nocturne.packs.by", hit.author()) + "  ·  " + Lang.t("nocturne.packs.downloads", format(hit.downloads()));
		Text.draw(g, Text.ellipsize(by, FontRole.SMALL, tw), FontRole.SMALL, tx, y + 23, Theme.TEXT_MUTED);
		Text.draw(g, Text.ellipsize(hit.description(), FontRole.SMALL, tw - bw - 6), FontRole.SMALL, tx, y + h - 22, Theme.TEXT_SECONDARY);
	}

	private String label(ModrinthPacks.Hit hit) {
		PackState state = states.getOrDefault(hit.id(), PackState.NONE);
		if (state == PackState.DOWNLOADING) return Lang.t("nocturne.packs.downloading");
		if (state == PackState.FAILED) return Lang.t("nocturne.packs.retry");
		String file = ModrinthPacks.get().installedFile(hit.id());
		if (file == null) return Lang.t("nocturne.packs.download");
		return Lang.t(ModrinthPacks.isEnabled(file) ? "nocturne.packs.disable" : "nocturne.packs.enable");
	}

	private void act(ModrinthPacks.Hit hit) {
		String file = ModrinthPacks.get().installedFile(hit.id());
		if (file == null || states.get(hit.id()) == PackState.FAILED) download(hit);
		else toggle(hit, file);
	}

	private static String format(long n) {
		if (n >= 1_000_000) return String.format(Locale.ROOT, "%.1fM", n / 1_000_000.0);
		if (n >= 1_000) return String.format(Locale.ROOT, "%.1fk", n / 1_000.0);
		return Long.toString(n);
	}
}
