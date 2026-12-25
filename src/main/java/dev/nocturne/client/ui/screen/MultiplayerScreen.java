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
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.LanServer;
import net.minecraft.client.server.LanServerDetection;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Nocturne's server list, shown instead of the vanilla one: a wheel of servers on the left and a large showcase of the
 * chosen one on the right, over the same landscape as the main menu. The sky takes the colour of the server's icon.
 * Adding, editing, removing and quick connect happen inside the showcase, never in a window on top.
 */
public final class MultiplayerScreen extends SkyScreen {
	private static final int OFFLINE = BAD, ONLINE = 0xFF6FE8A8, WAITING = 0xFFFFD27A;

	private enum Form {ADD, EDIT, DIRECT, DELETE}

	/** Address chosen last, found again when the screen reopens. */
	private static String lastIp;

	private final List<Entry> entries = new ArrayList<>();
	private ServerList servers;
	private List<LanServer> lan = List.of();
	private final ServerStatusPinger pinger = new ServerStatusPinger();
	private LanServerDetection.LanServerList lanList;
	private LanServerDetection.LanServerDetector lanDetector;

	private int selected;
	private final Anim wheel = new Anim(0, 6);
	private final Anim hue = new Anim(0, 2.5f);
	private ServerData joining;

	private Form form = Form.ADD;
	private boolean formOpen;
	private final Anim formIn = new Anim(0, 8);
	private ServerData.ServerPackStatus packs = ServerData.ServerPackStatus.PROMPT;
	private boolean invalid;

	private final TextField name = new TextField(64, c -> true).frameless(true).role(FontRole.MEDIUM).placeholder(Lang.t("nocturne.servers.default_name"))
			.onSubmit(s -> focusAddress()).onCancel(this::closeForm);
	private final TextField address = new TextField(128, c -> !Character.isWhitespace(c)).frameless(true).role(FontRole.MEDIUM).placeholder("play.example.net")
			.onChange(s -> invalid = false).onSubmit(s -> submit()).onCancel(this::closeForm);

	private final GlowPill join = new GlowPill(Icons.ARROW_RIGHT, () -> true, this::activate);
	private final GlowPill edit = new GlowPill(Icons.PENCIL, () -> false, () -> openForm(Form.EDIT));
	private final GlowPill delete = new GlowPill(Icons.TRASH, () -> false, () -> openForm(Form.DELETE));
	private final GlowPill direct = new GlowPill(Icons.ZAP, () -> false, () -> openForm(Form.DIRECT));
	private final GlowPill add = new GlowPill(Icons.PLUS, () -> false, () -> openForm(Form.ADD));
	private final GlowPill submit = new GlowPill(Icons.CHECK, () -> true, this::submit);
	private final GlowPill cancel = new GlowPill(Icons.X, () -> false, this::closeForm);
	private final GlowPill packMode = new GlowPill(Icons.CHEVRON_RIGHT, () -> false, this::nextPackMode);
	// A subclass, so that MinecraftScreenMixin leaves it alone.
	private final VanillaLink vanilla = new VanillaLink(() -> minecraft.setScreen(new JoinMultiplayerScreen(this) {
	}));

	public MultiplayerScreen(Screen parent) {
		super(Component.translatable("multiplayer.title"), parent);
	}

	// ------------------------------------------------------------------ servers

	@Override
	protected void init() {
		super.init();
		joining = null;
		diveStart = 0;
		if (lanDetector == null) {
			lanList = new LanServerDetection.LanServerList();
			try {
				lanDetector = new LanServerDetection.LanServerDetector(lanList);
				lanDetector.start();
			} catch (IOException e) {
				Nocturne.LOG.warn("Could not look for servers on the local network: {}", e.getMessage());
			}
		}
		if (servers != null) return; // only the window changed size
		uiIn.snap(0);
		servers = new ServerList(minecraft);
		servers.load();
		rebuild(lastIp);
		wheel.snap(selected);
	}

	/** Rebuilds the wheel, keeping what is already known of each server, and selects {@code ip} if it is there. */
	private void rebuild(String ip) {
		List<Entry> old = new ArrayList<>(entries);
		entries.clear();
		for (int i = 0; i < servers.size(); i++) entries.add(entry(old, servers.get(i)));
		for (LanServer s : lan) {
			Entry known = null;
			for (Entry e : old) if (e.data != null && e.data.isLan() && e.data.ip.equals(s.getAddress())) known = e;
			entries.add(known != null ? known : new Entry(new ServerData(s.getMotd(), s.getAddress(), ServerData.Type.LAN)));
		}
		entries.add(new Entry(null));
		for (Entry e : old) if (!entries.contains(e)) e.release();
		selected = Math.min(selected, entries.size() - 1);
		if (ip != null) for (int i = 0; i < entries.size(); i++) if (entries.get(i).data != null && entries.get(i).data.ip.equals(ip)) selected = i;
	}

	private static Entry entry(List<Entry> old, ServerData data) {
		for (Entry e : old) if (e.data == data) return e;
		return new Entry(data);
	}

	private void ping(ServerData data) {
		ServerList list = servers;
		data.setState(ServerData.State.PINGING);
		data.motd = CommonComponents.EMPTY;
		data.players = null;
		data.playerList = List.of();
		Util.ioPool().execute(() -> {
			try {
				pinger.pingServer(data, () -> minecraft.execute(() -> {
					if (!data.isLan() && list == servers) list.save(); // keeps the new icon
				}), () -> data.setState(data.protocol == SharedConstants.getCurrentVersion().protocolVersion()
						? ServerData.State.SUCCESSFUL : ServerData.State.INCOMPATIBLE), EventLoopGroupHolder.remote(minecraft.options.useNativeTransport()));
			} catch (Exception e) {
				data.setState(ServerData.State.UNREACHABLE);
			}
		});
	}

	private void refresh() {
		pinger.removeAll();
		for (Entry e : entries) if (e.data != null) e.data.setState(ServerData.State.INITIAL);
		UiSounds.note(1.5f);
	}

	@Override
	public void tick() {
		super.tick();
		pinger.tick();
		// The pinger only reports a failure through the message.
		for (Entry e : entries) {
			if (e.data != null && e.data.state() == ServerData.State.PINGING && e.data.motd.getContents() instanceof TranslatableContents t
					&& t.getKey().equals("multiplayer.status.cannot_connect")) e.data.setState(ServerData.State.UNREACHABLE);
		}
		List<LanServer> found = lanList == null ? null : lanList.takeDirtyServers();
		if (found != null) {
			lan = List.copyOf(found);
			rebuild(current().data == null ? null : current().data.ip);
		}
	}

	@Override
	public void removed() {
		super.removed();
		if (lanDetector != null) {
			lanDetector.interrupt();
			lanDetector = null;
		}
		pinger.removeAll();
		for (Entry e : entries) e.release();
		entries.clear();
		servers = null; // read again when this screen comes back
	}

	private Entry current() {
		return entries.get(selected);
	}

	private void select(int index) {
		int to = Math.max(0, Math.min(entries.size() - 1, index));
		if (to == selected) return;
		selected = to;
		if (current().data != null) lastIp = current().data.ip;
		UiSounds.note(0.8f + 0.09f * (selected % 8));
	}

	private void move(int by) {
		int to = selected + by;
		if (current().data == null || current().data.isLan() || to < 0 || to >= servers.size()) return;
		servers.swap(selected, to);
		Entry moved = entries.remove(selected);
		entries.add(to, moved);
		selected = to;
		UiSounds.note(1.3f);
	}

	/** Joins the chosen server, or opens the form on the last row. */
	private void activate() {
		if (current().data == null) openForm(Form.ADD);
		else join(current().data);
	}

	private void join(ServerData data) {
		if (joining != null) return;
		UiSounds.click();
		if (Voyage.enabled()) {
			// The planet comes closer while Minecraft connects: nothing is waited for.
			Voyage.begin(plain(data.name), data.ip, true, width / (float) height * 0.36f, 0.19f, 0.075f, 0.22f);
			uiIn.snap(0);
			ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(data.ip), data, false, null);
			return;
		}
		joining = data;
		diveStart = System.nanoTime();
	}

	// ------------------------------------------------------------------ forms

	private void openForm(Form kind) {
		ServerData data = current().data;
		if ((kind == Form.EDIT || kind == Form.DELETE) && (data == null || data.isLan())) return;
		UiSounds.click();
		form = kind;
		formOpen = true;
		invalid = false;
		name.setText(kind == Form.EDIT ? data.name : "");
		address.setText(kind == Form.EDIT ? data.ip : kind == Form.DIRECT ? minecraft.options.lastMpIp : "");
		packs = kind == Form.EDIT ? data.getResourcePackStatus() : ServerData.ServerPackStatus.PROMPT;
		focus(kind == Form.DELETE ? null : kind == Form.DIRECT ? address : name);
		if (kind == Form.DIRECT) address.selectAll();
	}

	private void closeForm() {
		formOpen = false;
		focus(null);
	}

	private void focusAddress() {
		focus(address);
	}

	private void nextPackMode() {
		packs = ServerData.ServerPackStatus.values()[(packs.ordinal() + 1) % 3];
		UiSounds.click();
	}

	private void submit() {
		if (!formOpen) return;
		ServerData data = current().data;
		if (form == Form.DELETE) {
			servers.remove(data);
			servers.save();
			rebuild(null);
			closeForm();
			UiSounds.note(0.6f);
			return;
		}
		String ip = address.text().trim();
		if (ip.isEmpty() || !ServerAddress.isValidAddress(ip)) {
			invalid = true;
			focus(address);
			return;
		}
		String title = name.text().isBlank() ? Lang.t("nocturne.servers.default_name") : name.text().trim();
		switch (form) {
			case ADD -> {
				ServerData hidden = servers.unhide(ip);
				ServerData added = hidden != null ? hidden : new ServerData(title, ip, ServerData.Type.OTHER);
				added.name = title;
				added.setResourcePackStatus(packs);
				if (hidden == null) servers.add(added, false);
				servers.save();
				rebuild(null);
				for (int i = 0; i < entries.size(); i++) if (entries.get(i).data == added) selected = i;
				lastIp = ip;
			}
			case EDIT -> {
				if (!data.ip.equals(ip)) {
					data.setIconBytes(null);
					data.setState(ServerData.State.INITIAL);
				}
				data.name = title;
				data.ip = ip;
				data.setResourcePackStatus(packs);
				servers.save();
				lastIp = ip;
			}
			case DIRECT -> {
				minecraft.options.lastMpIp = ip;
				minecraft.options.save();
				ServerData known = servers.get(ip);
				if (known == null) {
					known = new ServerData(Lang.t("nocturne.servers.default_name"), ip, ServerData.Type.OTHER);
					servers.add(known, true);
					servers.save();
				}
				closeForm();
				join(known);
				return;
			}
			default -> {
			}
		}
		closeForm();
		UiSounds.note(1.5f);
	}

	// ------------------------------------------------------------------ frame

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		float at = wheel.update(selected);
		NightScene.look(panStart + 0.10f + 0.022f * at - 0.10f * (1 - uiIn.get()), hue.update(formOpen && form != Form.EDIT ? 0.05f : current().hue));
		NightScene.draw(g, width, height, px(), py(), 0.22f + 0.5f * dive(), width / (float) height * 0.36f, 0.19f, 0.075f);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		super.render(g, mx, my, partialTick);
		if (joining != null && (dive() >= 1f || Anim.speed() <= 0f)) {
			ServerData data = joining;
			joining = null;
			uiIn.snap(0);
			NightScene.land(0.72f);
			ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(data.ip), data, false, null);
		}
	}

	private float listWidth() {
		return Math.max(196, Math.min(290, viewW * 0.29f));
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		float ui = uiIn.update(true) * (1 - smooth(dive() * 1.8f));
		float f = formIn.update(formOpen);
		// Shade under the wheel only: the landscape stays clear on the other side.
		Render2D.gradientH(g, 0, 0, viewW * 0.62f, viewH, Colors.withAlpha(0xFF04040C, 0.46f * ui), 0);
		float before = Render2D.pushAlpha(ui);
		if (ui > 0.01f) {
			renderHeader(g);
			renderWheel(g, 1 - 0.65f * f);
			float x = PAD + listWidth() + 62 + (1 - ui) * 40, w = viewW - x - PAD;
			float at = wheel.get();
			for (int i = 0; i < entries.size(); i++) {
				// Tied to the wheel: one showcase leaves as the next one arrives.
				float o = i - at, a = smooth(1 - Math.abs(o) * 2.1f) * (1 - f);
				if (a > 0.01f) renderShowcase(g, entries.get(i), i, x, w, o * 34, a);
			}
			if (f > 0.01f) renderForm(g, x, Math.min(w, 360), f);
		}
		Render2D.setAlpha(before);
	}

	private void renderHeader(GuiGraphics g) {
		int online = 0, total = entries.size() - 1;
		for (Entry e : entries) if (e.online()) online++;
		float y = renderHeading(g, Lang.t("nocturne.servers.title"), Lang.t("nocturne.servers.count", total, online));

		add.label(Lang.t("nocturne.servers.add")).bounds(viewW - PAD - add.width(), y, add.width(), 24);
		direct.label(Lang.t("nocturne.servers.direct")).bounds(add.x - 8 - direct.width(), y, direct.width(), 24);
		draw(g, add);
		draw(g, direct);

		renderFoot(g, Lang.t("nocturne.servers.hint"), vanilla);
	}

	// ------------------------------------------------------------------ the wheel

	private void renderWheel(GuiGraphics g, float dim) {
		float top = 62, bottom = viewH - 40, w = listWidth();
		float cy = (top + bottom) / 2, pitch = viewH < 440 ? 44 : 52, at = wheel.get();
		// The rail the rows turn around.
		Render2D.gradientV(g, PAD + w + 27, top, 1, cy - top, 0x00FFFFFF, Colors.withAlpha(0xFFFFFFFF, 0.30f * dim));
		Render2D.gradientV(g, PAD + w + 27, cy, 1, bottom - cy, Colors.withAlpha(0xFFFFFFFF, 0.30f * dim), 0x00FFFFFF);
		int light = NightScene.light(true);
		Render2D.glow(g, PAD + w + 27.5f, cy, 13, Colors.withAlpha(light, 0.6f * dim));
		Render2D.circle(g, PAD + w + 27.5f, cy, 2.6f, Colors.withAlpha(0xFFFFFFFF, dim));

		for (int i = 0; i < entries.size(); i++) {
			Entry e = entries.get(i);
			float o = i - at, y = cy + o * pitch;
			float a = smooth(Math.min(y - top, bottom - y) / (pitch * 0.9f));
			if (a < 0.01f) continue;
			if (e.data != null && e.data.state() == ServerData.State.INITIAL && !closing()) ping(e.data);
			float near = smooth(1 - Math.abs(o));
			float h = 38 + 6 * near;
			float rise = smooth(uiIn.get() * 1.8f - 0.12f * Math.min(6, Math.abs(o)));
			// The rows bend away from the rail, like the rim of a wheel.
			float x = PAD + 16 * near - Math.min(14, o * o * 1.1f) - (1 - rise) * 60 + 4;
			e.bounds(x, y - h / 2, w, h);
			e.index = i;
			float before = Render2D.pushAlpha(a * dim * rise);
			if (a > 0.5f && !formOpen && joining == null) draw(g, e);
			else e.render(g, -1, -1);
			Render2D.setAlpha(before);
		}
	}

	private static String count(int n) {
		// French groups digits with a narrow space that the interface font lacks.
		return NumberFormat.getIntegerInstance().format(n).replace('\u202F', ' ').replace('\u00A0', ' ');
	}

	private static String plain(String name) {
		String clean = ChatFormatting.stripFormatting(name);
		return clean == null || clean.isBlank() ? Lang.t("nocturne.servers.default_name") : clean.trim();
	}

	private static void signal(GuiGraphics g, float x, float y, float size, ServerData data) {
		int bars = !answered(data) ? 0 : data.ping < 80 ? 4 : data.ping < 160 ? 3 : data.ping < 320 ? 2 : 1;
		int color = bars == 0 ? OFFLINE : bars >= 3 ? ONLINE : WAITING;
		boolean waiting = data.state() == ServerData.State.PINGING || data.state() == ServerData.State.INITIAL;
		int sweep = (int) (System.nanoTime() / 140_000_000L % 6);
		for (int i = 0; i < 4; i++) {
			float h = size * (0.34f + 0.22f * i), w = size * 0.18f;
			boolean on = waiting ? sweep == i : i < bars;
			Render2D.roundRect(g, x + i * size * 0.28f, y + size - h, w, h, w / 2, on ? waiting ? 0xFFFFFFFF : color : Colors.withAlpha(0xFFFFFFFF, 0.20f));
		}
	}

	private static boolean answered(ServerData data) {
		return data.state() == ServerData.State.SUCCESSFUL || data.state() == ServerData.State.INCOMPATIBLE;
	}

	// ------------------------------------------------------------------ the showcase

	private void renderShowcase(GuiGraphics g, Entry e, int index, float x, float w, float shift, float a) {
		boolean live = index == selected && !formOpen && joining == null && a > 0.6f;
		boolean compact = viewH < 440;
		float tile = compact ? 46 : 64;
		FontRole hero = compact ? FontRole.DISPLAY : FontRole.HERO;
		float cap = Text.capHeight(hero);
		float height = tile + 20 + cap + 16 + 22 + (e.data == null ? 0 : 18 + 44) + 20 + 28;
		float y = (62 + viewH - 40) / 2 - height / 2 + shift;
		float before = Render2D.pushAlpha(a);
		int light = NightScene.light(true);

		Render2D.glow(g, x + tile / 2, y + tile / 2, tile * 1.5f, Colors.withAlpha(light, 0.34f));
		if (e.picture != null) {
			Render2D.image(g, e.picture.textureLocation(), x, y, tile, tile, 0xFFFFFFFF);
		} else {
			Render2D.roundRect(g, x, y, tile, tile, 14, Colors.withAlpha(Colors.mix(0xFF0A0A18, light, 0.25f), 0.8f));
			Render2D.roundOutline(g, x, y, tile, tile, 14, Colors.withAlpha(light, 0.6f));
			Text.icon(g, e.icon(), FontRole.ICONS_HERO, x + tile / 2, y + tile / 2, 0xFFFFFFFF);
		}
		if (e.data != null) {
			int color = e.stateColor();
			String state = Lang.t(e.stateKey());
			float py = y + tile / 2 - 9, pw = Text.width(state, FontRole.SMALL) + 26;
			Render2D.roundRect(g, x + tile + 14, py, pw, 18, 9, Colors.withAlpha(Colors.mix(0xFF0A0A18, color, 0.18f), 0.8f));
			Render2D.glow(g, x + tile + 24, py + 9, 7, Colors.withAlpha(color, 0.6f));
			Render2D.circle(g, x + tile + 24, py + 9, 2.2f, color);
			Text.drawMiddle(g, state, FontRole.SMALL, x + tile + 32, py, 18, 0xFFFFFFFF);
			if (w > 300) Text.drawMiddle(g, Text.ellipsize(e.data.ip, FontRole.SMALL, w - tile - pw - 30), FontRole.SMALL, x + tile + 14 + pw + 10, py, 18, 0xFFC3C4D4);
		}
		y += tile + 20;
		drawName(g, e.data == null ? Lang.t("nocturne.servers.add") : plain(e.data.name), hero, x, y, w, false);
		y += cap + 16;
		if (e.data == null) {
			Text.draw(g, Lang.t("nocturne.servers.add.desc"), FontRole.MEDIUM, x, y, 0xFFE0E1EC);
		} else if (e.data.state() == ServerData.State.UNREACHABLE) {
			Text.draw(g, Lang.t("nocturne.servers.offline.desc"), FontRole.MEDIUM, x, y, 0xFFE0E1EC);
		} else {
			// Minecraft's font keeps the colours and the symbols servers use.
			List<FormattedCharSequence> lines = minecraft.font.split(e.data.motd, (int) w);
			for (int i = 0; i < Math.min(2, lines.size()); i++) {
				g.drawString(minecraft.font, lines.get(i), Math.round(x), Math.round(y) + i * 11, Render2D.fade(0xFFC4C5D6), true);
			}
		}
		y += 22;
		if (e.data != null) {
			y += 18;
			renderStats(g, e.data, x, y, Math.min(w, 400), live);
			y += 44;
		}
		y += 20;
		join.label(Lang.t(e.data == null ? "nocturne.servers.add" : "nocturne.servers.join")).bounds(x, y, join.width() + 16, 28);
		place(g, join, live);
		if (e.data != null && !e.data.isLan()) {
			edit.label(Lang.t("nocturne.servers.edit")).bounds(join.x + join.w + 8, y, edit.width(), 28);
			place(g, edit, live);
			delete.label(Lang.t("nocturne.servers.delete")).bounds(edit.x + edit.w + 8, y, delete.width(), 28);
			place(g, delete, live);
		}
		Render2D.setAlpha(before);
	}

	private void renderStats(GuiGraphics g, ServerData data, float x, float y, float w, boolean live) {
		float gap = 8, cw = (w - 2 * gap) / 3;
		boolean known = answered(data);
		String players = known && data.players != null ? count(data.players.online()) : "–";
		stat(g, x, y, cw, "nocturne.servers.players", players);
		if (known && data.players != null) {
			float used = Math.min(1f, data.players.online() / (float) Math.max(1, data.players.max()));
			float left = Text.width(players, FontRole.TITLE);
			String max = "/ " + count(data.players.max());
			if (left + Text.width(max, FontRole.SMALL) + 26 < cw) Text.draw(g, max, FontRole.SMALL, x + 10 + left + 5, y + 25, 0xFFC3C4D4);
			Render2D.roundRect(g, x + 10, y + 38, cw - 20, 2, 1, Colors.withAlpha(0xFFFFFFFF, 0.16f));
			Render2D.roundRect(g, x + 10, y + 38, Math.max(2, (cw - 20) * used), 2, 1, NightScene.light(true));
			if (live && !data.playerList.isEmpty() && mouseX >= x && mouseX < x + cw && mouseY >= y && mouseY < y + 44) {
				tooltip(data.playerList.stream().limit(6).map(c -> plain(c.getString())).collect(Collectors.joining(", ")));
			}
		}
		stat(g, x + cw + gap, y, cw, "nocturne.servers.ping", known ? data.ping + " ms" : "–");
		signal(g, x + 2 * cw + gap - 26, y + 9, 13, data);
		stat(g, x + 2 * (cw + gap), y, cw, "nocturne.servers.version", known ? plain(data.version.getString()) : "–");
	}

	private static void stat(GuiGraphics g, float x, float y, float w, String key, String value) {
		Render2D.roundRect(g, x, y, w, 44, 11, Colors.withAlpha(0xFF0A0A18, 0.55f));
		Render2D.roundOutline(g, x, y, w, 44, 11, Colors.withAlpha(0xFFFFFFFF, 0.12f));
		Text.draw(g, Lang.t(key), FontRole.SMALL, x + 10, y + 8, 0xFFC3C4D4);
		FontRole role = Text.width(value, FontRole.TITLE) > w - 20 ? FontRole.SEMIBOLD : FontRole.TITLE;
		Text.draw(g, Text.ellipsize(value, role, w - 20), role, x + 10, y + 21, 0xFFFFFFFF);
	}

	// ------------------------------------------------------------------ the form

	private void renderForm(GuiGraphics g, float x, float w, float f) {
		boolean live = formOpen && f > 0.4f;
		boolean fields = form != Form.DELETE;
		float height = 22 + 20 + (form == Form.DIRECT ? 50 : fields ? 100 + 36 : 26) + 14 + 28;
		float y = (62 + viewH - 40) / 2 - height / 2 + (1 - f) * 26;
		float before = Render2D.pushAlpha(f);
		Text.draw(g, Text.ellipsize(Lang.t("nocturne.servers.form." + form.name().toLowerCase(java.util.Locale.ROOT)), FontRole.DISPLAY, viewW - x - PAD), FontRole.DISPLAY, x, y, 0xFFFFFFFF);
		y += 22 + 20;
		if (!fields) {
			String who = current().data == null ? "" : plain(current().data.name);
			for (String line : Text.wrap(Lang.t("nocturne.servers.form.delete.desc", who), FontRole.MEDIUM, w)) {
				Text.draw(g, line, FontRole.MEDIUM, x, y, 0xFFE0E1EC);
				y += 13;
			}
		} else {
			if (form != Form.DIRECT) {
				input(g, name, Lang.t("nocturne.servers.form.name"), x, y, w, live, false);
				y += 50;
			}
			input(g, address, Lang.t(invalid ? "nocturne.servers.form.invalid" : "nocturne.servers.form.address"), x, y, w, live, invalid);
			y += 50;
			if (form != Form.DIRECT) {
				Text.drawMiddle(g, Lang.t("nocturne.servers.form.packs"), FontRole.MEDIUM, x, y, 24, 0xFFE0E1EC);
				packMode.label(Lang.t("nocturne.servers.form.packs." + packs.name().toLowerCase(java.util.Locale.ROOT)));
				packMode.bounds(x + w - packMode.width(), y, packMode.width(), 24);
				place(g, packMode, live);
				y += 36;
			}
		}
		y += 14;
		submit.label(Lang.t(switch (form) {
			case ADD -> "nocturne.servers.add";
			case EDIT -> "nocturne.servers.form.save";
			case DIRECT -> "nocturne.servers.form.connect";
			case DELETE -> "nocturne.servers.delete";
		})).bounds(x, y, submit.width() + 8, 28);
		place(g, submit, live);
		cancel.label(Lang.t("nocturne.servers.form.cancel")).bounds(submit.x + submit.w + 8, y, cancel.width(), 28);
		place(g, cancel, live);
		Render2D.setAlpha(before);
	}

	// ------------------------------------------------------------------ input

	@Override
	protected boolean onKey(KeyEvent event) {
		if (joining != null) return true;
		int key = event.key();
		if (formOpen) {
			if (event.isEscape()) closeForm();
			else if (event.isConfirmation()) submit();
			return true;
		}
		switch (key) {
			case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> {
				if (event.hasShiftDown()) move(-1);
				else select(selected - 1);
			}
			case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> {
				if (event.hasShiftDown()) move(1);
				else select(selected + 1);
			}
			case GLFW.GLFW_KEY_HOME -> select(0);
			case GLFW.GLFW_KEY_END -> select(entries.size() - 1);
			case GLFW.GLFW_KEY_DELETE -> openForm(Form.DELETE);
			case GLFW.GLFW_KEY_F5 -> refresh();
			default -> {
				if (!event.isConfirmation()) return false;
				activate();
			}
		}
		return true;
	}

	@Override
	protected boolean onScroll(double mx, double my, double amount) {
		if (!formOpen && joining == null && amount != 0) select(selected + (amount > 0 ? -1 : 1));
		return true;
	}

	/** Development self-test only: fills a form (ADD, EDIT, DIRECT) and confirms it. */
	public void submitForTest(String kind, String title, String ip) {
		openForm(Form.valueOf(kind));
		name.setText(title);
		address.setText(ip);
		submit();
	}

	// ------------------------------------------------------------------ widgets

	/** A row of the wheel: a server, or the "add" row when {@code data} is null. */
	private static final class Entry extends Widget {
		final ServerData data;
		int index;
		FaviconTexture picture;
		private byte[] shown;
		/** Shift that tints the sky with the main colour of the icon. */
		float hue = 0.05f;

		Entry(ServerData data) {
			this.data = data;
		}

		boolean online() {
			return data != null && (answered(data) || data.isLan());
		}

		char icon() {
			return data == null ? Icons.PLUS : data.isLan() ? Icons.MONITOR : Icons.NAVIGATION;
		}

		int stateColor() {
			return switch (data.state()) {
				case SUCCESSFUL -> ONLINE;
				case UNREACHABLE -> OFFLINE;
				default -> WAITING;
			};
		}

		String stateKey() {
			if (data.isLan()) return "nocturne.servers.state.lan";
			return "nocturne.servers.state." + switch (data.state()) {
				case SUCCESSFUL -> "online";
				case UNREACHABLE -> "offline";
				case INCOMPATIBLE -> "incompatible";
				default -> "pinging";
			};
		}

		void release() {
			if (picture != null) picture.close();
			picture = null;
			shown = null;
		}

		private void loadIcon() {
			byte[] png = data == null ? null : data.getIconBytes();
			if (png == shown) return;
			release();
			shown = png;
			if (png == null) return;
			FaviconTexture texture = FaviconTexture.forServer(net.minecraft.client.Minecraft.getInstance().getTextureManager(), data.ip);
			try {
				NativeImage image = NativeImage.read(png);
				hue = mainHue(image);
				texture.upload(image);
				picture = texture;
			} catch (IOException | RuntimeException e) {
				texture.close(); // damaged picture: the icon stands in
			}
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			loadIcon();
			MultiplayerScreen screen = UiHost.get() instanceof MultiplayerScreen s ? s : null;
			float near = screen == null ? 0 : smooth(1 - Math.abs(index - screen.wheel.get()));
			float f = Math.max(near, 0.4f * hoverAmount(mx, my));
			int light = NightScene.light(true);
			if (near > 0.01f) Render2D.glow(g, x + w / 2, y + h / 2, w * 0.62f, h, Colors.withAlpha(light, 0.22f * near));
			Render2D.roundRect(g, x, y, w, h, 12, Colors.mix(Colors.withAlpha(0xFF0A0A18, 0.42f), Colors.withAlpha(Colors.mix(0xFF0A0A18, light, 0.26f), 0.86f), f));
			Render2D.roundOutline(g, x, y, w, h, 12, Colors.mix(Colors.withAlpha(0xFFFFFFFF, 0.10f), Colors.withAlpha(light, 0.9f), f));
			float side = h - 14, ix = x + 7, iy = y + 7;
			if (picture != null) {
				Render2D.image(g, picture.textureLocation(), ix, iy, side, side, 0xFFFFFFFF);
			} else {
				Render2D.roundRect(g, ix, iy, side, side, 7, Colors.withAlpha(light, 0.16f));
				Text.icon(g, icon(), FontRole.ICONS, ix + side / 2, iy + side / 2, 0xFFFFFFFF);
			}
			float tx = ix + side + 10, right = x + w - 11;
			if (data == null) {
				Text.drawMiddle(g, Lang.t("nocturne.servers.add"), FontRole.SEMIBOLD, tx, y, h, 0xFFFFFFFF);
				return;
			}
			signal(g, right - 12, y + h / 2 - 6, 12, data);
			if (screen != null) screen.drawName(g, plain(data.name), FontRole.SEMIBOLD, tx, y + h / 2 - 9, right - 20 - tx, false);
			String line = answered(data) && data.players != null
					? count(data.players.online()) + " / " + count(data.players.max())
					: Lang.t(stateKey());
			Text.draw(g, Text.ellipsize(line, FontRole.SMALL, right - 20 - tx), FontRole.SMALL, tx, y + h / 2 + 4, 0xFFC3C4D4);
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !contains(mx, my) || !(UiHost.get() instanceof MultiplayerScreen screen)) return false;
			if (screen.selected == index) screen.activate();
			else screen.select(index);
			return true;
		}
	}
}
