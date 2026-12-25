package dev.nocturne.client.module.utility;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.fx.Ease;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.online.Blocks;
import dev.nocturne.client.online.NocturneOnline;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Chat bubbles above the head of Nocturne players, read from the normal server chat. */
public final class ChatBubblesModule extends Module {
	private static final int LINE = 26, MAX_LINES = 4;
	private static final double MAX_DISTANCE = 28;
	private static final Map<Integer, Bubble> BUBBLES = new HashMap<>();

	private final BoolSetting own = settings.bool("own", true);
	private final NumberSetting scale = settings.number("scale", 1, 0.5, 1.5, 0.1).unit("x");

	private static final class Bubble {
		final List<String> lines;
		final long start = System.currentTimeMillis(), life;
		boolean visible = true;
		long checked;

		Bubble(List<String> lines, long life) {
			this.lines = lines;
			this.life = life;
		}
	}

	public ChatBubblesModule() {
		super("chat_bubbles", ModuleCategory.UTILITY, Icons.MESSAGE_CIRCLE, false);
		HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(Nocturne.MOD_ID, "chat_bubbles"),
				(g, delta) -> render(g, delta.getGameTimeDeltaPartialTick(true)));
	}

	/** Every line added to the chat, on the client thread. */
	public static void onChat(String raw) {
		Minecraft mc = Minecraft.getInstance();
		if (Hooks.chatBubbles == null || !Hooks.chatBubbles.isEnabled() || mc.level == null || mc.player == null) return;
		String text = raw.replaceAll("§.", "").trim();
		AbstractClientPlayer author = null;
		int from = Integer.MAX_VALUE, to = 0;
		for (AbstractClientPlayer p : mc.level.players()) {
			String name = p.getName().getString();
			int at = word(text, name);
			if (at >= 0 && at < from) {
				from = at;
				to = at + name.length();
				author = p;
			}
		}
		if (author == null) return;
		boolean shown = author == mc.player ? Hooks.chatBubbles.own.value()
				: NocturneOnline.isNocturnePlayer(author.getUUID()) && !Blocks.blocked(author.getUUID());
		String message = shown ? message(text, from, to) : null;
		if (message != null) say(author, message, 3500 + Math.min(5500, message.length() * 70L));
	}

	/** Shows a bubble whatever the chat says (rock-paper-scissors). */
	public static void say(Entity who, String text, long millis) {
		BUBBLES.put(who.getId(), new Bubble(lines(text), millis));
	}

	/** Position of a name as a whole word, or -1. */
	static int word(String text, String name) {
		if (name.length() < 2) return -1;
		for (int at = text.indexOf(name); at >= 0; at = text.indexOf(name, at + 1)) {
			int end = at + name.length();
			if ((at == 0 || !letter(text.charAt(at - 1))) && (end >= text.length() || !letter(text.charAt(end)))) return at;
		}
		return -1;
	}

	private static boolean letter(char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}

	/** What follows "Name:", "Name >", "Name »"..., or null when the line is not that player talking in public. */
	static String message(String text, int from, int to) {
		String before = text.substring(0, from);
		if (from > 48 || before.contains(": ") || before.contains("> ") || before.contains("->") || before.contains("→")) return null;
		// Vanilla style "<Name> message".
		String after = text.substring(to);
		for (int i = 0; i < Math.min(after.length(), 26); i++) {
			char c = after.charAt(i);
			if (c == '→' || c == '-' && i + 1 < after.length() && after.charAt(i + 1) == '>') return null; // private message
			if (c == ':' || c == '>' || c == '»' || c == '›' || c == '➤') {
				String message = after.substring(i + 1).trim();
				return message.isEmpty() || message.length() > 256 ? null : message;
			}
		}
		return null;
	}

	static List<String> lines(String text) {
		List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split("\\s+")) {
			while (word.length() > LINE) {
				if (!line.isEmpty()) out.add(line.toString());
				line.setLength(0);
				out.add(word.substring(0, LINE));
				word = word.substring(LINE);
			}
			if (!line.isEmpty() && line.length() + 1 + word.length() > LINE) {
				out.add(line.toString());
				line.setLength(0);
			}
			if (!line.isEmpty()) line.append(' ');
			line.append(word);
		}
		if (!line.isEmpty()) out.add(line.toString());
		if (out.size() > MAX_LINES) {
			out = new ArrayList<>(out.subList(0, MAX_LINES));
			out.set(MAX_LINES - 1, out.getLast() + "…");
		}
		return out;
	}

	private void render(GuiGraphics g, float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (BUBBLES.isEmpty()) return;
		long now = System.currentTimeMillis();
		BUBBLES.values().removeIf(b -> now - b.start > b.life);
		if (mc.level == null || mc.player == null || mc.options.hideGui) return;
		Camera camera = mc.gameRenderer.getMainCamera();
		Vec3 eye = camera.position();
		for (Map.Entry<Integer, Bubble> entry : BUBBLES.entrySet()) {
			Entity who = mc.level.getEntity(entry.getKey());
			if (who == null || who == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
			if (who != mc.player && (who.isInvisible() || who.isShiftKeyDown())) continue;
			Bubble b = entry.getValue();
			if (now - b.checked > 150) {
				b.checked = now;
				b.visible = who == mc.player || mc.player.hasLineOfSight(who);
			}
			if (!b.visible) continue;
			Vec3 at = who.getPosition(partial).add(0, who.getBbHeight() + 0.62, 0);
			Vec3 offset = at.subtract(eye);
			double depth = offset.dot(new Vec3(camera.forwardVector()));
			if (depth < 0.3 || offset.lengthSqr() > MAX_DISTANCE * MAX_DISTANCE) continue;
			Vec3 screen = mc.gameRenderer.projectPointToScreen(at);
			draw(g, (float) (screen.x + 1) / 2 * g.guiWidth(), (float) (1 - screen.y) / 2 * g.guiHeight(),
					Math.clamp((float) (6 / depth), 0.45f, 1f) * scale.floatValue(), b, now - b.start);
		}
	}

	private static void draw(GuiGraphics g, float x, float y, float scale, Bubble b, long age) {
		float alpha = Math.min(1, age / 120f) * Math.min(1, (b.life - age) / 300f);
		if (alpha <= 0) return;
		float w = 18;
		for (String line : b.lines) w = Math.max(w, Text.width(line, FontRole.BODY) + 14);
		float h = b.lines.size() * 10 + 8, pop = Ease.backOut(Math.min(1, age / 300f)) * scale;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(pop, pop);
		int white = Colors.fade(0xF2F7F7FF, alpha), ink = Colors.fade(0xFF1B1824, alpha);
		Render2D.roundRect(g, -w / 2 + 0.5f, -h - 4, w, h + 1.5f, 8, Colors.fade(0x38000000, alpha));
		Render2D.roundRect(g, -w / 2, -h - 5, w, h, 8, white);
		for (int i = 0; i < 5; i++) Render2D.rect(g, -4 + i * 0.8f, -5 + i, 8 - i * 1.6f, 1, white);
		for (int i = 0; i < b.lines.size(); i++) Text.drawCentered(g, b.lines.get(i), FontRole.BODY, 0, -h - 5 + 5.5f + i * 10, ink);
		g.pose().popMatrix();
	}
}
