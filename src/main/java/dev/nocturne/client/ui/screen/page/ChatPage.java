package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.online.Blocks;
import dev.nocturne.client.online.ChatService;
import dev.nocturne.client.online.ChatService.Conversation;
import dev.nocturne.client.online.ChatService.Delivery;
import dev.nocturne.client.online.ChatService.Friend;
import dev.nocturne.client.online.ChatService.Message;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Avatar;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Private messages with Nocturne friends, the same conversations as in the Nocturne launcher. Friends and chats on
 * the left (faces, presence, last message, unread counts), the open conversation on the right with message
 * bubbles grouped by sender and day, and a composer at the bottom. Messages arrive live.
 */
public final class ChatPage extends Page {
	private static final float ROW_H = 34;
	private static final float LINE_H = 11;
	private static final long GROUP_GAP_MS = 5 * 60_000L;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	private final ChatService chat = ChatService.get();
	private final TextField addField;
	private final TextField composer;
	private final SendButton send;
	private final IconButton remove;
	private final IconButton block;
	private final Button stateAction;
	private final ScrollArea listScroll = new ScrollArea();
	private final ScrollArea messageScroll = new ScrollArea();
	private final Map<String, Row> rows = new HashMap<>();
	private final List<Hotspot> hotspots = new ArrayList<>();
	private int hotspotIndex;

	private String selectedFriend;
	private String selectedConversation;
	private boolean opening;
	private String addFeedback;
	private boolean addFeedbackError;
	private long addFeedbackAt;
	private boolean adding;
	private long removeArmedUntil;
	private long blockArmedUntil;
	private String shownConversation;
	private int shownCount;
	private boolean snapPending;

	public ChatPage(ClickGuiScreen screen) {
		super(screen);
		addField = new TextField(32, c -> Character.isLetterOrDigit(c) || c == '_')
				.placeholder(Lang.t("nocturne.chat.add_placeholder")).icon(Icons.USER_PLUS)
				.onSubmit(this::addFriend);
		composer = new TextField(ChatService.MAX_LENGTH, c -> c >= 32 && c != 127).onSubmit(text -> sendCurrent());
		send = new SendButton();
		remove = new IconButton(Icons.USER_MINUS, () -> Lang.t(removeArmed() ? "nocturne.chat.remove_confirm" : "nocturne.chat.remove"), this::onRemove)
				.activeWhen(this::removeArmed, Theme.DANGER);
		block = new IconButton(Icons.SHIELD, () -> Lang.t(blockArmed() ? "nocturne.chat.block_confirm" : "nocturne.chat.block"), this::onBlock)
				.activeWhen(this::blockArmed, Theme.DANGER);
		stateAction = new Button(() -> Lang.t("nocturne.chat.state.enable"), Icons.ZAP, Button.Style.PRIMARY, this::enableFromState);
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.page.chat.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.chat");
	}

	@Override
	public void onOpen() {
		chat.ensureRunning();
		chat.refreshSoon();
		snapPending = true;
	}

	@Override
	public void onClose() {
		chat.pageFrame(null);
	}

	// ------------------------------------------------------------------ header: live status

	private String statusText() {
		return switch (chat.state()) {
			case READY -> Lang.t("nocturne.chat.status.live");
			case CONNECTING -> Lang.t("nocturne.chat.status.connecting");
			case UNREACHABLE -> Lang.t("nocturne.chat.status.reconnecting");
			default -> null;
		};
	}

	@Override
	public float headerActionsWidth() {
		String s = statusText();
		return s == null ? 0 : Text.width(s, FontRole.SMALL) + 22;
	}

	@Override
	public void renderHeaderActions(GuiGraphics g, float right, float y, float h) {
		String s = statusText();
		if (s == null) return;
		ChatService.State st = chat.state();
		int tone = st == ChatService.State.READY ? Theme.SUCCESS : Theme.WARNING;
		float w = Text.width(s, FontRole.SMALL) + 22;
		float x = right - w;
		Render2D.roundRect(g, x, y + 2, w, h - 4, (h - 4) / 2f, Colors.withAlpha(tone, 0.10f));
		Render2D.roundOutline(g, x, y + 2, w, h - 4, (h - 4) / 2f, Colors.withAlpha(tone, 0.28f));
		float pulse = st == ChatService.State.READY ? 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 420.0) : 1f;
		Render2D.glow(g, x + 9, y + h / 2f, 8, Colors.withAlpha(tone, 0.45f * pulse));
		Render2D.circle(g, x + 9, y + h / 2f, 2.2f, tone);
		Text.drawMiddle(g, s, FontRole.SMALL, x + 15, y, h, Colors.mix(tone, Theme.TEXT_PRIMARY, 0.35f));
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return listScroll.scroll(mx, my, amount) || messageScroll.scroll(mx, my, amount);
	}

	@Override
	public boolean typed(CharacterEvent event) {
		if (selectedConversation == null || chat.state() != ChatService.State.READY) return false;
		screen.focus(composer);
		return composer.charTyped(event);
	}

	@Override
	public boolean key(KeyEvent event) {
		if (screen.focused() != null) return false;
		// Alt + Up / Down: previous / next chat.
		if (event.hasAltDown() && (event.key() == GLFW.GLFW_KEY_UP || event.key() == GLFW.GLFW_KEY_DOWN)) {
			List<Entry> entries = entries();
			int i = -1;
			for (int k = 0; k < entries.size(); k++) if (entries.get(k).friend.id().equals(selectedFriend)) i = k;
			int next = Math.max(0, Math.min(entries.size() - 1, i + (event.key() == GLFW.GLFW_KEY_DOWN ? 1 : -1)));
			if (!entries.isEmpty()) select(entries.get(next).friend);
			return true;
		}
		return false;
	}

	// ------------------------------------------------------------------ actions

	private void addFriend(String name) {
		String n = name.trim();
		if (n.length() < 3 || adding) return;
		adding = true;
		chat.addFriend(n, error -> {
			adding = false;
			addFeedbackAt = System.currentTimeMillis();
			addFeedbackError = error != null;
			addFeedback = error != null ? Lang.t(error) : Lang.t("nocturne.chat.added", n);
			if (error == null) {
				addField.setText("");
				screen.focus(null);
			}
		});
	}

	private void select(Friend friend) {
		if (friend.id().equals(selectedFriend) && selectedConversation != null) return;
		selectedFriend = friend.id();
		selectedConversation = null;
		removeArmedUntil = blockArmedUntil = 0;
		composer.setText("");
		Conversation existing = chat.conversationWith(friend.id());
		if (existing != null) {
			selectedConversation = existing.id();
			snapPending = true;
			return;
		}
		if (!friend.member()) return;
		opening = true;
		chat.openConversation(friend, id -> {
			opening = false;
			if (friend.id().equals(selectedFriend)) {
				selectedConversation = id;
				snapPending = true;
			}
		});
	}

	/** Opens the conversation with a friend (pop-ups, self-test). */
	public void showConversationWith(String friendId) {
		Friend f = friendById(friendId);
		if (f != null) select(f);
	}

	private void sendCurrent() {
		String text = composer.text();
		if (selectedConversation == null || text.isBlank()) return;
		chat.send(selectedConversation, text);
		composer.setText("");
		messageScroll.revealEnd();
	}

	private boolean removeArmed() {
		return System.currentTimeMillis() < removeArmedUntil;
	}

	private void onRemove() {
		if (selectedFriend == null) return;
		if (!removeArmed()) {
			removeArmedUntil = System.currentTimeMillis() + 3000;
			return;
		}
		chat.removeFriend(selectedFriend);
		selectedFriend = null;
		selectedConversation = null;
		removeArmedUntil = blockArmedUntil = 0;
	}

	private boolean blockArmed() {
		return System.currentTimeMillis() < blockArmedUntil;
	}

	private void onBlock() {
		Friend friend = selectedFriendData();
		if (friend == null) return;
		if (!blockArmed()) {
			blockArmedUntil = System.currentTimeMillis() + 3000;
			return;
		}
		selectedFriend = null;
		selectedConversation = null;
		blockArmedUntil = 0;
		setBlocked(Blocks.uuid(friend.uuid()), friend.name(), true);
	}

	private void setBlocked(UUID uuid, String name, boolean blocked) {
		Blocks.set(uuid, name, blocked, ok -> {
			addFeedbackAt = System.currentTimeMillis();
			addFeedbackError = !ok;
			addFeedback = Lang.t(!ok ? "nocturne.block.failed" : blocked ? "nocturne.block.done" : "nocturne.block.undone", name);
			chat.refreshSoon();
		});
	}

	private void enableFromState() {
		if (Hooks.online == null) return;
		if (!Hooks.online.isEnabled()) Hooks.online.setEnabled(true);
		Hooks.online.enableChat();
		chat.ensureRunning();
	}

	// ------------------------------------------------------------------ data for the list

	private record Entry(Friend friend, Conversation conversation) {
	}

	/** Conversations first (newest on top), then friends you have not talked to yet, online first. */
	private List<Entry> entries() {
		List<Entry> out = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (Conversation c : chat.conversations()) {
			Friend live = friendById(c.friend().id());
			Friend f = live != null ? live : c.friend();
			out.add(new Entry(f, c));
			seen.add(f.id());
		}
		for (Friend f : chat.friends()) if (!seen.contains(f.id())) out.add(new Entry(f, null));
		return out;
	}

	private Friend friendById(String id) {
		if (id == null) return null;
		for (Friend f : chat.friends()) if (f.id().equals(id)) return f;
		return null;
	}

	private Friend selectedFriendData() {
		Friend f = friendById(selectedFriend);
		if (f != null) return f;
		for (Conversation c : chat.conversations()) if (c.friend().id().equals(selectedFriend)) return c.friend();
		return null;
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		hotspotIndex = 0;
		ChatService.State state = chat.state();
		boolean usable = state == ChatService.State.READY || (state == ChatService.State.UNREACHABLE && chat.listsLoaded())
				|| (state == ChatService.State.CONNECTING && chat.listsLoaded());
		if (!usable) {
			chat.pageFrame(null);
			renderState(g, state, x, y, w, h);
			return;
		}
		if (selectedConversation != null && chat.conversations().stream().noneMatch(c -> c.id().equals(selectedConversation))
				&& !opening && chat.listsLoaded()) {
			// The friend was removed (here or in the launcher).
			Friend f = selectedFriendData();
			if (f == null) {
				selectedFriend = null;
				selectedConversation = null;
			}
		}
		chat.pageFrame(selectedConversation);

		float listW = Math.max(176, Math.min(226, w * 0.34f));
		renderList(g, x, y, listW, h, mx, my);
		renderConversation(g, x + listW + 14, y, w - listW - 14, h, mx, my);
	}

	private void renderList(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		addField.bounds(x, y, w, 22);
		screen.draw(g, addField);
		float top = y + 28;
		if (adding) {
			drawDots(g, x + 8, top + 4, Theme.TEXT_SECONDARY);
			top += 14;
		} else if (addFeedback != null && System.currentTimeMillis() - addFeedbackAt < 4500) {
			int tone = addFeedbackError ? Theme.DANGER : Theme.SUCCESS;
			Text.icon(g, addFeedbackError ? Icons.ALERT : Icons.CHECK, FontRole.ICONS_SMALL, x + 5, top + 4, tone);
			Text.draw(g, Text.ellipsize(addFeedback, FontRole.SMALL, w - 14), FontRole.SMALL, x + 12, top + 1, tone);
			top += 14;
		}

		List<Entry> entries = entries();
		float viewH = y + h - top;
		listScroll.viewport(x - 4, top, w + 8, viewH);
		float offset = listScroll.offset();
		screen.pushClip(g, x - 4, top, w + 8, viewH);
		float cy = top - offset;
		boolean conversationsHeader = false, friendsHeader = false;
		for (Entry e : entries) {
			if (e.conversation != null && !conversationsHeader) {
				cy = sectionLabel(g, Lang.t("nocturne.chat.section.conversations"), x, cy);
				conversationsHeader = true;
			} else if (e.conversation == null && !friendsHeader) {
				if (conversationsHeader) cy += 6;
				cy = sectionLabel(g, Lang.t("nocturne.chat.section.friends"), x, cy);
				friendsHeader = true;
			}
			Row row = rows.computeIfAbsent(e.friend.id(), k -> new Row());
			row.entry = e;
			row.bounds(x, cy, w, ROW_H);
			screen.draw(g, row);
			cy += ROW_H + 2;
		}
		List<Blocks.Blocked> blocked = Blocks.all();
		if (!blocked.isEmpty()) {
			cy = sectionLabel(g, Lang.t("nocturne.chat.section.blocked"), x, cy + 6);
			for (Blocks.Blocked b : blocked) {
				Hotspot unblock = hotspot(() -> setBlocked(b.uuid(), b.name(), false));
				unblock.bounds(x + w - 24, cy, 20, 18);
				screen.draw(g, unblock);
				boolean hover = unblock.contains(mx, my) && UiHost.isHoverable(unblock, mx, my);
				Text.drawMiddle(g, Text.ellipsize(b.name(), FontRole.MEDIUM, w - 40), FontRole.MEDIUM, x + 8, cy, 18, Theme.TEXT_MUTED);
				Text.icon(g, Icons.X, FontRole.ICONS_SMALL, x + w - 14, cy + 9, hover ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);
				cy += 20;
			}
		}
		if (entries.isEmpty() && blocked.isEmpty()) {
			float ey = top + 18;
			Render2D.glow(g, x + w / 2f, ey + 16, 40, Colors.withAlpha(Theme.accent(), 0.25f));
			Text.icon(g, Icons.USERS, FontRole.ICONS_LARGE, x + w / 2f, ey + 16, Theme.accent());
			float ty = ey + 36;
			for (String line : Text.wrap(Lang.t("nocturne.chat.no_friends"), FontRole.SMALL, w - 20)) {
				Text.drawCentered(g, line, FontRole.SMALL, x + w / 2f, ty, Theme.TEXT_SECONDARY);
				ty += 10;
			}
		}
		screen.popClip(g);
		listScroll.setContentHeight(cy + offset - top);
		listScroll.end(g, mx, my);
	}

	private float sectionLabel(GuiGraphics g, String text, float x, float y) {
		Text.drawTracked(g, text.toUpperCase(Locale.ROOT), FontRole.SMALL, x + 4, y + 3, Theme.TEXT_MUTED, 1.2f);
		return y + 15;
	}

	private void renderConversation(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		Render2D.glassCard(g, x, y, w, h, 12);
		Friend friend = selectedFriendData();
		if (friend == null) {
			renderWelcome(g, x, y, w, h);
			return;
		}

		// Header: face, name, presence, remove.
		float hh = 48;
		Render2D.glow(g, x + 30, y + 24, 60, 30, Colors.withAlpha(Theme.accent(), 0.16f));
		Avatar.draw(g, friend.uuid(), friend.name(), x + 14, y + 10, 28, friend.member() ? friend.online() : null);
		Text.draw(g, Text.ellipsize(friend.name(), FontRole.SEMIBOLD, w - 134), FontRole.SEMIBOLD, x + 50, y + 13, Theme.TEXT_PRIMARY);
		String status = presence(friend);
		int statusColor = friend.online() ? Theme.SUCCESS : Theme.TEXT_MUTED;
		Text.draw(g, Text.ellipsize(status, FontRole.SMALL, w - 134), FontRole.SMALL, x + 50, y + 26, Colors.mix(statusColor, Theme.TEXT_SECONDARY, 0.4f));
		remove.bounds(x + w - 14 - 20, y + 14, 20, 20);
		screen.draw(g, remove);
		block.bounds(x + w - 14 - 44, y + 14, 20, 20);
		screen.draw(g, block);
		Render2D.hline(g, x + 12, y + hh, w - 24, Colors.withAlpha(0xFFFFFFFF, 0.06f));

		if (!friend.member()) {
			renderCentered(g, x, y + hh, w, h - hh, Icons.MOON, Lang.t("nocturne.chat.not_member.title", friend.name()),
					Lang.t("nocturne.chat.not_member.body"));
			return;
		}
		if (selectedConversation == null) {
			drawDots(g, x + w / 2f - 8, y + h / 2f, Theme.TEXT_SECONDARY);
			return;
		}

		float composerH = 44;
		float top = y + hh + 1, bottom = y + h - composerH;
		renderMessages(g, friend, x, top, w, bottom - top, mx, my);
		renderComposer(g, friend, x, bottom, w, composerH);
	}

	private String presence(Friend friend) {
		if (!friend.member()) return Lang.t("nocturne.chat.not_member.short");
		if (!friend.online()) return Lang.t("nocturne.chat.offline");
		return friend.server() == null || friend.server().isBlank() ? Lang.t("nocturne.chat.online")
				: Lang.t("nocturne.chat.playing", friend.server());
	}

	private void renderMessages(GuiGraphics g, Friend friend, float x, float y, float w, float h, double mx, double my) {
		List<Message> list = chat.messages(selectedConversation);
		if (!selectedConversation.equals(shownConversation)) {
			shownConversation = selectedConversation;
			shownCount = -1;
			snapPending = true;
			messageScroll.reset();
		}
		boolean wasAtEnd = messageScroll.atEnd();

		if (list.isEmpty()) {
			if (chat.loadingMessages(selectedConversation)) {
				drawDots(g, x + w / 2f - 8, y + h / 2f, Theme.TEXT_SECONDARY);
			} else {
				float cy = y + h / 2f - 34;
				Render2D.glow(g, x + w / 2f, cy + 18, 46, Colors.withAlpha(Theme.accent(), 0.22f));
				Avatar.draw(g, friend.uuid(), friend.name(), x + w / 2f - 18, cy, 36, null);
				Text.drawCentered(g, Lang.t("nocturne.chat.empty.title", friend.name()), FontRole.SEMIBOLD, x + w / 2f, cy + 46, Theme.TEXT_PRIMARY);
				Text.drawCentered(g, Lang.t("nocturne.chat.empty.body"), FontRole.SMALL, x + w / 2f, cy + 59, Theme.TEXT_SECONDARY);
			}
			return;
		}

		float pad = 14;
		float maxBubble = Math.min(300, (w - pad * 2) * 0.72f);
		messageScroll.viewport(x + 4, y, w - 8, h);
		float offset = messageScroll.offset();
		screen.pushClip(g, x + 2, y, w - 4, h);
		float cy = y + 10 - offset;
		LocalDate lastDay = null;
		Message prev = null;
		for (int i = 0; i < list.size(); i++) {
			Message m = list.get(i);
			Message next = i + 1 < list.size() ? list.get(i + 1) : null;
			LocalDate day = day(m.time());
			if (!day.equals(lastDay)) {
				cy = daySeparator(g, day, x, cy, w);
				lastDay = day;
				prev = null;
			}
			boolean groupStart = prev == null || prev.mine() != m.mine() || m.time() - prev.time() > GROUP_GAP_MS;
			boolean groupEnd = next == null || next.mine() != m.mine() || next.time() - m.time() > GROUP_GAP_MS || !day(next.time()).equals(day);
			if (groupStart && prev != null) cy += 8;
			cy = bubble(g, friend, m, groupStart, groupEnd, x + pad, cy, w - pad * 2, maxBubble, mx, my);
			cy += groupEnd ? 4 : 2;
			prev = m;
		}
		cy += 6;
		screen.popClip(g);
		messageScroll.setContentHeight(cy + offset - y);
		if (snapPending) {
			messageScroll.snapToEnd();
			snapPending = false;
		} else if (list.size() != shownCount && shownCount >= 0 && (wasAtEnd || list.getLast().mine())) {
			messageScroll.revealEnd();
		}
		shownCount = list.size();
		messageScroll.end(g, mx, my);
		// Soft fade under the header so bubbles slide away instead of being cut.
		Render2D.gradientV(g, x + 2, y, w - 4, 8, Colors.withAlpha(Theme.MIDNIGHT, 0.55f), 0);
	}

	private float daySeparator(GuiGraphics g, LocalDate day, float x, float y, float w) {
		LocalDate today = LocalDate.now();
		String label = day.equals(today) ? Lang.t("nocturne.chat.today")
				: day.equals(today.minusDays(1)) ? Lang.t("nocturne.chat.yesterday")
				: day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()));
		float lw = Text.width(label, FontRole.SMALL) + 16;
		float cx = x + w / 2f;
		Render2D.hline(g, x + 24, y + 7, w / 2f - lw / 2f - 30, Colors.withAlpha(0xFFFFFFFF, 0.06f));
		Render2D.hline(g, cx + lw / 2f + 6, y + 7, w / 2f - lw / 2f - 30, Colors.withAlpha(0xFFFFFFFF, 0.06f));
		Render2D.roundRect(g, cx - lw / 2f, y + 1, lw, 13, 6.5f, Colors.withAlpha(0xFFFFFFFF, 0.05f));
		Text.drawMiddle(g, label, FontRole.SMALL, cx - lw / 2f + 8, y + 1, 13, Theme.TEXT_SECONDARY);
		return y + 22;
	}

	private float bubble(GuiGraphics g, Friend friend, Message m, boolean groupStart, boolean groupEnd, float x, float y, float w,
						 float maxW, double mx, double my) {
		boolean mine = m.mine();
		float avatar = 18;
		float indent = mine ? 0 : avatar + 7;
		List<String> lines = m.text().isBlank() ? List.of() : Text.wrap(m.text(), FontRole.BODY, maxW - 20);
		boolean image = m.image() != null;
		float textW = 0;
		for (String l : lines) textW = Math.max(textW, Text.width(l, FontRole.BODY));
		float imageW = image ? Text.width(Lang.t("nocturne.chat.open_image"), FontRole.MEDIUM) + 30 : 0;
		float bw = Math.max(26, Math.max(textW + 20, imageW + (image ? 12 : 0)));
		float bh = lines.size() * LINE_H + 10 + (image ? 24 : 0) + (lines.isEmpty() && image ? -6 : 0);
		float bx = mine ? x + w - bw : x + indent;

		// Corners: the side facing the sender is tighter inside a group, like a thread.
		float big = 9, small = 3;
		float tl = !mine && !groupStart ? small : big, bl = !mine && !groupEnd ? small : big;
		float tr = mine && !groupStart ? small : big, br = mine && !groupEnd ? small : big;
		boolean failed = m.delivery() == Delivery.FAILED;
		float alpha = m.delivery() == Delivery.SENDING ? 0.6f : 1f;
		float prevAlpha = Render2D.pushAlpha(alpha);
		if (mine) {
			int accent = Theme.accent();
			// Deep enough for white text to read clearly, with the accent glowing at the edge.
			int base = Colors.mix(accent, 0xFF120F24, 0.42f);
			int deep = Colors.mix(Theme.accent2(), 0xFF120F24, 0.35f);
			if (groupEnd) Render2D.glow(g, bx + bw / 2f, y + bh / 2f, bw * 0.7f, bh, Colors.withAlpha(accent, 0.14f));
			Render2D.roundRect(g, bx, y, bw, bh, tl, tr, bl, br, base);
			Render2D.gradientH(g, bx + bw * 0.4f, y + 1, bw * 0.6f - 1, bh - 2, 0, Colors.withAlpha(deep, 0.6f));
			Render2D.roundOutline(g, bx, y, bw, bh, Math.min(tr, br), Colors.withAlpha(accent, 0.45f));
			Render2D.hline(g, bx + 6, y + 0.5f, bw - 12, Colors.withAlpha(0xFFFFFFFF, 0.18f));
			if (failed) Render2D.roundOutline(g, bx, y, bw, bh, big, Theme.DANGER);
		} else {
			Render2D.roundRect(g, bx, y, bw, bh, tl, tr, bl, br, Theme.SURFACE_ELEVATED);
			Render2D.roundOutline(g, bx, y, bw, bh, Math.min(tl, bl), Colors.withAlpha(0xFFFFFFFF, 0.07f));
		}
		int textColor = mine ? 0xFFFFFFFF : Theme.TEXT_PRIMARY;
		float ty = y + 5.5f;
		for (String l : lines) {
			Text.draw(g, l, FontRole.BODY, bx + 10, ty, textColor);
			ty += LINE_H;
		}
		if (image) {
			float iy = lines.isEmpty() ? y + 4 : ty + 1;
			float iw = bw - 12;
			Hotspot spot = hotspot(() -> openUrl(m.image()));
			spot.bounds(bx + 6, iy, iw, 20);
			screen.draw(g, spot);
			boolean hv = spot.contains(mx, my) && UiHost.isHoverable(spot, mx, my);
			Render2D.roundRect(g, bx + 6, iy, iw, 20, 6, Colors.withAlpha(mine ? 0xFF000000 : 0xFFFFFFFF, hv ? 0.22f : 0.12f));
			Text.icon(g, Icons.IMAGE, FontRole.ICONS_SMALL, bx + 16, iy + 10, textColor);
			Text.drawMiddle(g, Lang.t("nocturne.chat.open_image"), FontRole.MEDIUM, bx + 25, iy, 20, textColor);
			Text.icon(g, Icons.EXTERNAL_LINK, FontRole.ICONS_SMALL, bx + 6 + iw - 9, iy + 10, Colors.withAlpha(textColor, 0.7f));
		}
		Render2D.setAlpha(prevAlpha);

		if (!mine && groupEnd) Avatar.draw(g, friend.uuid(), friend.name(), x, y + bh - avatar, avatar, null);

		float end = y + bh;
		if (groupEnd || failed) {
			String time = TIME.format(Instant.ofEpochMilli(m.time()).atZone(ZoneId.systemDefault()));
			float metaY = end + 3;
			if (mine) {
				char icon = switch (m.delivery()) {
					case SENT -> Icons.CHECK_CHECK;
					case SENDING -> Icons.CLOCK;
					case FAILED -> Icons.ALERT;
				};
				int iconColor = failed ? Theme.DANGER : m.delivery() == Delivery.SENT ? Colors.mix(Theme.accent(), Theme.TEXT_SECONDARY, 0.3f) : Theme.TEXT_MUTED;
				String label = failed ? Lang.t("nocturne.chat.failed") : time;
				float lw = Text.width(label, FontRole.SMALL);
				float right = x + w;
				Text.icon(g, icon, FontRole.ICONS_SMALL, right - 4, metaY + 3.5f, iconColor);
				Text.drawRight(g, label, FontRole.SMALL, right - 11, metaY, failed ? Theme.DANGER : Theme.TEXT_MUTED);
				if (failed) {
					Hotspot spot = hotspot(() -> chat.retry(m));
					spot.bounds(right - 14 - lw, metaY - 2, lw + 16, 12);
					screen.draw(g, spot);
				}
			} else {
				Text.draw(g, time, FontRole.SMALL, x + indent + 2, metaY, Theme.TEXT_MUTED);
			}
			end += 14;
		}
		return end;
	}

	private void renderComposer(GuiGraphics g, Friend friend, float x, float y, float w, float h) {
		Render2D.hline(g, x + 12, y, w - 24, Colors.withAlpha(0xFFFFFFFF, 0.06f));
		float fx = x + 12, fy = y + 10, fh = 24;
		float sendSize = 24;
		composer.placeholder(Lang.t("nocturne.chat.compose", friend.name()));
		composer.bounds(fx, fy, w - 24 - sendSize - 8, fh);
		screen.draw(g, composer);
		send.setEnabled(!composer.text().isBlank());
		send.bounds(x + w - 12 - sendSize, fy, sendSize, sendSize);
		screen.draw(g, send);
		int len = composer.text().length();
		if (len > ChatService.MAX_LENGTH - 300) {
			String c = len + " / " + ChatService.MAX_LENGTH;
			Text.drawRight(g, c, FontRole.SMALL, x + w - 12 - sendSize - 14, fy - 9, len >= ChatService.MAX_LENGTH ? Theme.DANGER : Theme.TEXT_MUTED);
		}
	}

	private void renderWelcome(GuiGraphics g, float x, float y, float w, float h) {
		renderCentered(g, x, y, w, h, Icons.MESSAGES, Lang.t("nocturne.chat.welcome.title"), Lang.t("nocturne.chat.welcome.body"));
	}

	private void renderCentered(GuiGraphics g, float x, float y, float w, float h, char icon, String title, String body) {
		float cx = x + w / 2f;
		List<String> lines = Text.wrap(body, FontRole.BODY, Math.min(260, w - 40));
		float total = 44 + 16 + lines.size() * 11;
		float top = y + (h - total) / 2f;
		float t = (System.currentTimeMillis() % 6000) / 6000f;
		float bob = (float) Math.sin(t * Math.PI * 2) * 1.5f;
		Render2D.glow(g, cx, top + 18, 60, Colors.withAlpha(Theme.accent(), 0.30f));
		Render2D.glow(g, cx + 14, top + 26, 40, Colors.withAlpha(Theme.accent2(), 0.18f));
		Render2D.circle(g, cx, top + 18 + bob, 18, Colors.withAlpha(Theme.accent(), 0.14f));
		Render2D.ring(g, cx, top + 18 + bob, 18, 1f, Colors.withAlpha(Theme.accent(), 0.45f));
		Text.icon(g, icon, FontRole.ICONS_LARGE, cx, top + 18 + bob, Colors.mix(Theme.accent(), 0xFFFFFFFF, 0.3f));
		Text.drawCentered(g, title, FontRole.SEMIBOLD, cx, top + 44, Theme.TEXT_PRIMARY);
		float ty = top + 60;
		for (String l : lines) {
			Text.drawCentered(g, l, FontRole.BODY, cx, ty, Theme.TEXT_SECONDARY);
			ty += 11;
		}
	}

	/** Whole-page message when chat cannot be used (off, offline account, connecting). */
	private void renderState(GuiGraphics g, ChatService.State state, float x, float y, float w, float h) {
		String key = switch (state) {
			case OFF -> "off";
			case CHAT_OFF -> "chat_off";
			case NO_ACCOUNT -> "no_account";
			case UNREACHABLE -> "unreachable";
			default -> "connecting";
		};
		char icon = switch (state) {
			case OFF, CHAT_OFF -> Icons.MESSAGE_CIRCLE;
			case NO_ACCOUNT -> Icons.SHIELD;
			case UNREACHABLE -> Icons.WIFI;
			default -> Icons.MOON;
		};
		float cw = Math.min(360, w), ch = Math.min(220, h);
		float cx = x + (w - cw) / 2f, cy = y + (h - ch) / 2f - 10;
		Render2D.glassCard(g, cx, cy, cw, ch, 14);
		boolean button = state == ChatService.State.OFF && Hooks.online != null && dev.nocturne.client.online.Endpoints.enabled()
				|| state == ChatService.State.CHAT_OFF;
		renderCentered(g, cx, cy, cw, ch - (button ? 30 : 0), icon, Lang.t("nocturne.chat.state." + key + ".title"),
				Lang.t("nocturne.chat.state." + key + ".body"));
		if (state == ChatService.State.CONNECTING) drawDots(g, cx + cw / 2f - 8, cy + ch - 26, Theme.accent());
		if (button) {
			float bw = stateAction.preferredWidth();
			stateAction.bounds(cx + (cw - bw) / 2f, cy + ch - 40, bw, 22);
			screen.draw(g, stateAction);
		}
	}

	private static void drawDots(GuiGraphics g, float x, float y, int color) {
		long now = System.currentTimeMillis();
		for (int i = 0; i < 3; i++) {
			float p = (float) (0.5 + 0.5 * Math.sin(now / 180.0 - i * 0.9));
			Render2D.circle(g, x + i * 8, y - p * 2, 2.2f, Colors.withAlpha(color, 0.35f + 0.65f * p));
		}
	}

	private static LocalDate day(long millis) {
		return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate();
	}

	private static void openUrl(String url) {
		if (url != null && url.startsWith("https://")) Util.getPlatform().openUri(URI.create(url));
	}

	private Hotspot hotspot(Runnable action) {
		Hotspot h;
		if (hotspotIndex < hotspots.size()) h = hotspots.get(hotspotIndex);
		else {
			h = new Hotspot();
			hotspots.add(h);
		}
		hotspotIndex++;
		h.action = action;
		return h;
	}

	// ------------------------------------------------------------------ widgets

	/** One friend or conversation in the list. */
	private final class Row extends Widget {
		Entry entry;

		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			Friend f = entry.friend;
			boolean active = f.id().equals(selectedFriend);
			int accent = Theme.accent();
			if (active) {
				Render2D.roundRect(g, x, y, w, h, 8, Colors.withAlpha(accent, 0.13f));
				Render2D.gradientH(g, x + 2, y + 1, w * 0.6f, h - 2, Colors.withAlpha(accent, 0.12f), 0);
				Render2D.roundOutline(g, x, y, w, h, 8, Colors.withAlpha(accent, 0.30f));
			} else if (hv > 0) {
				Render2D.roundRect(g, x, y, w, h, 8, Colors.withAlpha(0xFFFFFFFF, 0.045f * hv));
			}
			Avatar.draw(g, f.uuid(), f.name(), x + 7, y + 6, 22, f.member() ? f.online() : null);

			int unread = entry.conversation == null ? 0 : chat.unread(entry.conversation.id());
			float right = x + w - 8;
			String time = entry.conversation != null && entry.conversation.last() != null ? shortTime(entry.conversation.last().time()) : null;
			if (time != null) {
				Text.drawRight(g, time, FontRole.SMALL, right, y + 7, unread > 0 ? accent : Theme.TEXT_MUTED);
			}
			float nameMax = w - 38 - (time != null ? Text.width(time, FontRole.SMALL) + 8 : 6);
			Text.draw(g, Text.ellipsize(f.name(), FontRole.MEDIUM, nameMax), FontRole.MEDIUM, x + 36, y + 7,
					active || unread > 0 ? Theme.TEXT_PRIMARY : Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, 0.5f + 0.5f * hv));

			String sub;
			int subColor = Theme.TEXT_MUTED;
			if (entry.conversation != null && entry.conversation.last() != null) {
				Message last = entry.conversation.last();
				String body = last.text().isBlank() ? Lang.t("nocturne.chat.image") : last.text().replaceAll("\\s+", " ");
				sub = last.mine() ? Lang.t("nocturne.chat.you") + body : body;
				subColor = unread > 0 ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY;
			} else {
				sub = presence(f);
				if (f.online()) subColor = Colors.mix(Theme.SUCCESS, Theme.TEXT_SECONDARY, 0.4f);
			}
			float subMax = w - 44 - (unread > 0 ? 22 : 0);
			Text.draw(g, Text.ellipsize(sub, FontRole.SMALL, subMax), FontRole.SMALL, x + 36, y + 19, subColor);
			if (unread > 0) {
				String n = unread > 99 ? "99+" : Integer.toString(unread);
				float bw = Math.max(12, Text.width(n, FontRole.SMALL) + 7);
				Render2D.glow(g, right - bw / 2f, y + 22, 12, Colors.withAlpha(accent, 0.4f));
				Render2D.roundRect(g, right - bw, y + 16.5f, bw, 11, 5.5f, accent);
				Text.drawMiddle(g, n, FontRole.SMALL, right - bw + (bw - Text.width(n, FontRole.SMALL)) / 2f, y + 16.5f, 11, 0xFFFFFFFF);
			}
			if (focused) Render2D.focusRing(g, x, y, w, h, 8, accent);
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			activate();
			return true;
		}

		@Override
		public void activate() {
			UiSounds.click();
			select(entry.friend);
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (focused && (event.isConfirmation() || event.key() == GLFW.GLFW_KEY_SPACE)) {
				activate();
				return true;
			}
			return false;
		}
	}

	/** Round send button with a soft accent glow, lit when there is something to send. */
	private final class SendButton extends Widget {
		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			float cx = x + w / 2f, cy = y + h / 2f, r = w / 2f;
			int accent = Theme.accent();
			if (enabled) {
				Render2D.glow(g, cx, cy, r * 2.2f, Colors.withAlpha(accent, 0.30f + 0.2f * hv));
				Render2D.circle(g, cx, cy, r, Colors.mix(accent, 0xFFFFFFFF, 0.12f * hv));
				Render2D.circle(g, cx, cy - r * 0.25f, r * 0.75f, Colors.withAlpha(0xFFFFFFFF, 0.06f));
			} else {
				Render2D.circle(g, cx, cy, r, Theme.SURFACE_ELEVATED);
			}
			Text.icon(g, Icons.SEND, FontRole.ICONS_SMALL, cx - 0.5f, cy + 0.5f, enabled ? 0xFFFFFFFF : Theme.TEXT_MUTED);
			if (focused) Render2D.focusRing(g, x, y, w, h, w / 2f, accent);
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !enabled || !UiHost.isHoverable(this, mx, my)) return false;
			activate();
			return true;
		}

		@Override
		public void activate() {
			UiSounds.click();
			sendCurrent();
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (focused && (event.isConfirmation() || event.key() == GLFW.GLFW_KEY_SPACE)) {
				activate();
				return true;
			}
			return false;
		}
	}

	/** Invisible clickable area (image links, retry), registered with the screen for this frame. */
	private static final class Hotspot extends Widget {
		Runnable action;

		@Override
		public void render(GuiGraphics g, double mx, double my) {
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			UiSounds.click();
			action.run();
			return true;
		}
	}

	private static String shortTime(long millis) {
		LocalDate d = day(millis);
		LocalDate today = LocalDate.now();
		if (d.equals(today)) return TIME.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
		if (d.equals(today.minusDays(1))) return Lang.t("nocturne.chat.yesterday");
		if (d.isAfter(today.minusDays(7))) return d.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault());
		return d.format(DateTimeFormatter.ofPattern("dd/MM"));
	}
}
