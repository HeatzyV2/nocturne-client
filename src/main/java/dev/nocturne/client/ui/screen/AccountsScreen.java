package dev.nocturne.client.ui.screen;

import dev.nocturne.client.account.Accounts;
import dev.nocturne.client.account.Accounts.Account;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Avatar;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Saved accounts: switch between Microsoft and offline accounts, add new ones, reload the Microsoft session. */
public final class AccountsScreen extends NocturneScreen {
	private static final float CARD_W = 420;
	private static final float ROW_H = 38;
	private static final float RADIUS = 16;

	private record Row(Account account, Button use, IconButton remove) {
	}

	private final List<Row> rows = new ArrayList<>();
	private final Button reload = new Button(() -> Lang.t("nocturne.accounts.reload"), Icons.ROTATE_CCW, Button.Style.SECONDARY, this::reloadSession);
	private final Button addMicrosoft = new Button(() -> Lang.t("nocturne.accounts.add_microsoft"), Icons.USER_PLUS, Button.Style.PRIMARY, this::addMicrosoft);
	private final TextField offlineName = new TextField(16, c -> Character.isLetterOrDigit(c) || c == '_')
			.placeholder(Lang.t("nocturne.accounts.offline_placeholder")).icon(Icons.USERS);
	private final Button addOffline = new Button(() -> Lang.t("nocturne.accounts.add_offline"), Icons.PLUS, Button.Style.SECONDARY, this::addOffline);
	private final Button copyCode = new Button(() -> Lang.t("nocturne.accounts.copy"), Icons.COPY, Button.Style.GHOST, this::copyCode);
	private final Button openPage = new Button(() -> Lang.t("nocturne.accounts.open"), Icons.EXTERNAL_LINK, Button.Style.PRIMARY, this::openPage);
	private final Button back = new Button(() -> Lang.t("nocturne.accounts.back"), Icons.X, Button.Style.GHOST, this::onClose);

	// Written by sign-in threads, read by the render thread.
	private volatile boolean busy;
	private volatile Accounts.DeviceCode code;
	private volatile String status;
	private volatile int statusColor;
	private float scroll;

	public AccountsScreen(Screen parent) {
		super(Component.translatable("nocturne.accounts.title"), parent);
		offlineName.onSubmit(s -> addOffline());
		rebuildRows();
	}

	// ------------------------------------------------------------------ actions

	private void rebuildRows() {
		rows.clear();
		for (Account a : Accounts.list()) {
			rows.add(new Row(a,
					new Button(() -> Lang.t(Accounts.isCurrent(a) ? "nocturne.accounts.active" : "nocturne.accounts.use"), (char) 0,
							Button.Style.SECONDARY, () -> run(Accounts.switchTo(a))),
					new IconButton(Icons.TRASH, () -> Lang.t("nocturne.accounts.remove"), () -> {
						Accounts.remove(a);
						rebuildRows();
					})));
		}
	}

	private boolean onlineSession() {
		String token = minecraft.getUser().getAccessToken();
		return token != null && token.length() >= 20;
	}

	private void reloadSession() {
		// The account the launcher started the game with is not saved yet: signing it in saves it for next time.
		Accounts.currentMicrosoft().ifPresentOrElse(a -> run(Accounts.switchTo(a)), this::addMicrosoft);
	}

	private void addMicrosoft() {
		run(Accounts.addMicrosoft(c -> code = c));
	}

	private void addOffline() {
		if (busy) return;
		try {
			Accounts.useOffline(offlineName.text());
			offlineName.setText("");
			done(minecraft.getUser().getName());
		} catch (Accounts.AccountException e) {
			fail(e);
		}
	}

	private void run(CompletableFuture<Account> task) {
		if (busy) return;
		busy = true;
		code = null;
		status = Lang.t("nocturne.accounts.waiting");
		statusColor = Theme.TEXT_SECONDARY;
		task.whenComplete((account, error) -> minecraft.execute(() -> {
			busy = false;
			code = null;
			if (error == null) done(account.name());
			else fail(error);
		}));
	}

	private void done(String name) {
		status = Lang.t("nocturne.accounts.done", name);
		statusColor = Theme.SUCCESS;
		rebuildRows();
	}

	private void fail(Throwable error) {
		Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
		status = cause instanceof Accounts.AccountException ae ? Lang.t(ae.key) : Lang.t("nocturne.accounts.error.network");
		statusColor = Theme.DANGER;
		dev.nocturne.client.core.Nocturne.LOG.warn("Account switch failed: {}", cause.getMessage());
	}

	private void copyCode() {
		Accounts.DeviceCode c = code;
		if (c != null) minecraft.keyboardHandler.setClipboard(c.userCode());
	}

	private void openPage() {
		Accounts.DeviceCode c = code;
		if (c != null && c.verificationUri().startsWith("https://")) Util.getPlatform().openUri(URI.create(c.verificationUri()));
	}

	// ------------------------------------------------------------------ rendering

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		NightScene.draw(g, width, height, 0, 0);
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		Render2D.rect(g, 0, 0, viewW, viewH, Colors.withAlpha(0xFF000000, 0.35f));
		float listH = Math.min(Math.max(1, rows.size()), 5) * (ROW_H + 4);
		float h = 22 + 34 + 16 + listH + 16 + 30 + 10 + 30 + 16 + 64 + 16 + 26 + 18;
		float x = (viewW - CARD_W) / 2f, top = Math.max(16, (viewH - h) / 2f);
		float ix = x + 20, iw = CARD_W - 40;

		Render2D.glow(g, x + CARD_W * 0.5f, top + h * 0.2f, CARD_W * 0.8f, h * 0.4f, Colors.withAlpha(Theme.accent(), 0.10f));
		Render2D.roundRect(g, x, top, CARD_W, h, RADIUS, Colors.withAlpha(Theme.MIDNIGHT, 0.86f));
		Render2D.roundOutline(g, x, top, CARD_W, h, RADIUS, Colors.withAlpha(0xFFFFFFFF, 0.09f));

		// Header: current session and the reload button.
		float iy = top + 22;
		Text.draw(g, Lang.t("nocturne.accounts.title"), FontRole.SEMIBOLD, ix, iy, Theme.TEXT_PRIMARY);
		String type = Lang.t(onlineSession() ? "nocturne.accounts.type.microsoft" : "nocturne.accounts.type.offline");
		Text.draw(g, Lang.t("nocturne.accounts.current", minecraft.getUser().getName() + " · " + type), FontRole.SMALL, ix, iy + 16, Theme.TEXT_SECONDARY);
		if (onlineSession()) {
			float rw = reload.preferredWidth();
			reload.setEnabled(!busy);
			reload.bounds(ix + iw - rw, iy - 2, rw, 26);
			draw(g, reload);
		}
		iy += 34;
		Render2D.hline(g, ix, iy, iw, Colors.withAlpha(0xFFFFFFFF, 0.07f));
		iy += 16;

		// Saved accounts.
		float maxScroll = Math.max(0, rows.size() * (ROW_H + 4) - listH);
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		if (rows.isEmpty()) {
			Text.drawMiddle(g, Lang.t("nocturne.accounts.empty"), FontRole.BODY, ix, iy, ROW_H, Theme.TEXT_MUTED);
		} else {
			pushClip(g, ix - 2, iy - 2, iw + 4, listH + 2);
			float ry = iy - scroll;
			for (Row row : rows) {
				if (ry + ROW_H >= iy - 2 && ry <= iy + listH) drawRow(g, row, ix, ry, iw);
				ry += ROW_H + 4;
			}
			popClip(g);
		}
		iy += listH + 16;

		// Add accounts.
		addMicrosoft.setEnabled(!busy);
		addMicrosoft.bounds(ix, iy, iw, 30);
		draw(g, addMicrosoft);
		iy += 30 + 10;
		float bw = addOffline.preferredWidth();
		offlineName.bounds(ix, iy, iw - bw - 8, 30);
		draw(g, offlineName);
		addOffline.setEnabled(!busy);
		addOffline.bounds(ix + iw - bw, iy, bw, 30);
		draw(g, addOffline);
		iy += 30 + 16;

		// Status: the device code while Microsoft waits, else the last result.
		Render2D.roundRect(g, ix, iy, iw, 64, 10, Colors.withAlpha(Theme.SURFACE, 0.8f));
		Accounts.DeviceCode c = code;
		if (c != null) {
			Text.draw(g, Lang.t("nocturne.accounts.code", c.verificationUri()), FontRole.SMALL, ix + 12, iy + 10, Theme.TEXT_SECONDARY);
			Text.draw(g, c.userCode(), FontRole.TITLE, ix + 12, iy + 28, Theme.accent());
			float ow = openPage.preferredWidth(), cw = copyCode.preferredWidth();
			openPage.bounds(ix + iw - 12 - ow, iy + 32, ow, 24);
			copyCode.bounds(openPage.x - 6 - cw, iy + 32, cw, 24);
			draw(g, copyCode);
			draw(g, openPage);
		} else if (status != null) {
			float ly = iy + 12;
			for (String line : Text.wrap(status, FontRole.BODY, iw - 24)) {
				Text.draw(g, line, FontRole.BODY, ix + 12, ly, statusColor);
				ly += 14;
				if (ly > iy + 52) break;
			}
		} else {
			Text.draw(g, Lang.t("nocturne.accounts.hint"), FontRole.SMALL, ix + 12, iy + 12, Theme.TEXT_MUTED);
		}
		iy += 64 + 16;

		float backW = back.preferredWidth();
		back.bounds(x + (CARD_W - backW) / 2f, iy, backW, 26);
		draw(g, back);
	}

	private void drawRow(GuiGraphics g, Row row, float x, float y, float w) {
		Account a = row.account();
		boolean current = Accounts.isCurrent(a);
		Render2D.roundRect(g, x, y, w, ROW_H, 9, Colors.withAlpha(current ? Theme.accent() : Theme.SURFACE, current ? 0.14f : 0.7f));
		if (current) Render2D.roundOutline(g, x, y, w, ROW_H, 9, Colors.withAlpha(Theme.accent(), 0.4f));
		Avatar.draw(g, a.uuid().toString(), a.name(), x + 8, y + 7, 24, null);
		Text.draw(g, a.name(), FontRole.MEDIUM, x + 42, y + 8, Theme.TEXT_PRIMARY);
		String type = Lang.t(a.type() == Accounts.Type.MICROSOFT ? "nocturne.accounts.type.microsoft" : "nocturne.accounts.type.offline");
		Text.draw(g, type, FontRole.SMALL, x + 42, y + 22, a.type() == Accounts.Type.MICROSOFT ? Theme.SECONDARY : Theme.TEXT_MUTED);

		row.remove().bounds(x + w - 30, y + 7, 24, 24);
		draw(g, row.remove());
		float uw = row.use().preferredWidth();
		row.use().setEnabled(!busy && !current);
		row.use().bounds(row.remove().x - 8 - uw, y + 7, uw, 24);
		draw(g, row.use());
	}

	@Override
	protected boolean onScroll(double mx, double my, double amount) {
		scroll -= (float) amount * 20f;
		return true;
	}
}
