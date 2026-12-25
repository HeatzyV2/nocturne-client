package dev.nocturne.client.module.utility;

import dev.nocturne.client.fx.Ease;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Payments: a card when someone pays you on the server, and a "x2" button in the chat that sends back
 * double. The button only ever acts on a click, once, and its hover text says exactly how much goes to whom.
 */
public final class PaymentsModule extends HudModule {
	public enum PayStyle { CARD, NEON, DONUT, TEXT, CREAM, GLASS, LUXURY, PIXEL, PILL, TICKET }

	private static final String AMOUNT = "\\$\\s?([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*([KkMmBbTt]?)";
	private static final Pattern PAID = Pattern.compile("\\s*(?<name>\\.?[A-Za-z0-9_]{1,16}) (?:paid you|(?:vous a|t'a) payé) " + AMOUNT + "\\.?\\s*");
	private static final Pattern PAID_BY = Pattern.compile("\\s*You were paid " + AMOUNT + " by (?<name>\\.?[A-Za-z0-9_]{1,16})\\.?\\s*");
	private static final String CLICK = "nocturne-x2 ";
	private static final float W = 150, H = 34, STEP = 38;
	private static final int MAX = 4;
	private static final long LIFE_MS = 4510;

	private final EnumSetting<PayStyle> style = settings.choice("style", PayStyle.CARD);
	private final BoolSetting card = settings.bool("card", true);
	private final BoolSetting doubleButton = settings.bool("double_button", true);

	private final List<Paid> paid = new ArrayList<>();
	/** Commands waiting for a click; each one is removed when used. */
	private final Map<String, String> tokens = new HashMap<>();
	private int nextToken = 1;

	public record Payment(String name, double amount) {
	}

	private record Paid(Payment payment, long start) {
	}

	public PaymentsModule() {
		super("payments", ModuleCategory.UTILITY, Icons.BELL, false, HudAnchor.TOP_RIGHT, -8, 60);
		hud.background.set(false);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (isEnabled() && !overlay) receive(parse(message.getString()));
		});
	}

	/** The payment a chat line announces, or null. */
	static Payment parse(String raw) {
		if (raw.length() > 120) return null;
		String line = raw.replaceAll("§.", "");
		Matcher m = PAID.matcher(line);
		int first = 2;
		if (!m.matches()) {
			m = PAID_BY.matcher(line);
			first = 1;
			if (!m.matches()) return null;
		}
		double amount = Double.parseDouble(m.group(first).replace(",", ""));
		amount *= switch (m.group(first + 1).toUpperCase(Locale.ROOT)) {
			case "K" -> 1e3;
			case "M" -> 1e6;
			case "B" -> 1e9;
			case "T" -> 1e12;
			default -> 1;
		};
		return amount > 0 ? new Payment(m.group("name"), amount) : null;
	}

	/** Exact amount for the command. */
	static String plain(double v) {
		return Math.abs(v - Math.rint(v)) < 1e-6 ? Long.toString(Math.round(v)) : String.format(Locale.ROOT, "%.2f", v);
	}

	static String compact(double v) {
		String[] units = {"", "K", "M", "B", "T"};
		int i = 0;
		for (; v >= 1000 && i < units.length - 1; i++) v /= 1000;
		return (Math.abs(v - Math.rint(v)) < 0.05 ? Long.toString(Math.round(v)) : String.format(Locale.ROOT, "%.1f", v)) + units[i];
	}

	/** Also used by the self-test. */
	public void receive(Payment p) {
		if (p == null) return;
		if (card.value()) {
			paid.addFirst(new Paid(p, System.currentTimeMillis()));
			if (paid.size() > MAX) paid.removeLast();
		}
		if (doubleButton.value()) addButton(p);
	}

	private void addButton(Payment p) {
		double twice = p.amount * 2;
		String token = Integer.toString(nextToken++);
		tokens.put(token, "pay " + p.name + " " + plain(twice));
		Component hover = Component.literal(Lang.t("nocturne.payments.hover", "$" + compact(twice) + " (" + plain(twice) + ")", p.name));
		Component line = Component.literal("  ↳ ").withColor(0x8E8784)
				.append(Component.literal("[x2 → $" + compact(twice) + "]").withStyle(s -> s.withColor(0x3FD07A).withBold(true)
						.withClickEvent(new ClickEvent.RunCommand("/" + CLICK + token)).withHoverEvent(new HoverEvent.ShowText(hover))))
				.append(Component.literal(" " + Lang.t("nocturne.payments.to", p.name)).withColor(0xCBC5C2));
		// Next task: this message must land below the one that announced the payment.
		Minecraft mc = Minecraft.getInstance();
		mc.schedule(() -> mc.gui.getChat().addMessage(line));
	}

	/** A command run by a click in the chat; true when it was our button (nothing must reach the server as is). */
	public static boolean onClick(String command) {
		if (!command.startsWith(CLICK)) return false;
		Minecraft mc = Minecraft.getInstance();
		String pay = Hooks.payments == null ? null : Hooks.payments.tokens.remove(command.substring(CLICK.length()).trim());
		if (pay == null) mc.gui.getChat().addMessage(Component.literal("§7" + Lang.t("nocturne.payments.used")));
		else if (mc.player != null) mc.player.connection.sendCommand(pay);
		return true;
	}

	@Override
	public void update(Minecraft mc) {
		paid.removeIf(p -> System.currentTimeMillis() - p.start > LIFE_MS);
	}

	@Override
	public void preview() {
		if (paid.isEmpty()) paid.add(new Paid(new Payment("Steve", 2500), System.currentTimeMillis()));
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return !paid.isEmpty();
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return W;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return H + STEP * Math.max(0, paid.size() - 1);
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float w, float h) {
		long now = System.currentTimeMillis();
		for (int i = 0; i < paid.size(); i++) {
			Paid p = paid.get(i);
			float age = now - p.start;
			float in = Ease.backOut(Math.min(1, age / 460)), out = Ease.clamp01((age - 4060) / 450);
			float alpha = Math.min(1, age / 140) * (1 - out * out);
			if (alpha <= 0.02f) continue;
			float zoom = (0.8f + 0.2f * in) * (1 - 0.08f * out);
			float count = Ease.clamp01((age - 120) / 900);
			double shown = p.payment.amount * (count >= 1 ? 1 : 1 - Math.pow(2, -10 * count));
			g.pose().pushMatrix();
			g.pose().translate(x + (1 - in) * 60 + out * out * 70 + W / 2, y + i * STEP + H / 2);
			g.pose().scale(zoom, zoom);
			g.pose().translate(-W / 2, -H / 2);
			float previous = Render2D.pushAlpha(alpha);
			try {
				draw(g, style.value(), "+$" + compact(shown), p.payment.name, now);
				if (age > 260) Render2D.roundRect(g, 8, 31.8f, 134 * (1 - Ease.clamp01((age - 260) / 3800)), 1.2f, 0.6f, 0x70FFFFFF);
			} finally {
				Render2D.setAlpha(previous);
			}
			g.pose().popMatrix();
		}
	}

	private static void draw(GuiGraphics g, PayStyle style, String amount, String name, long now) {
		String from = Lang.t("nocturne.payments.from", name);
		String title = Lang.t("nocturne.payments.received");
		switch (style) {
			case CARD -> {
				box(g, 11, 0xF5171313, 0xFF2B262E);
				Render2D.roundRect(g, 5, 8, 3, 18, 1.5f, 0xFF3FD07A);
				coin(g, 22, 9.5f, 0xFF1D3A2A, 0xFF3FD07A);
				text(g, title, 37, 7, 0.95f, false, 0xFF8E8784);
				text(g, amount, 37, 18, 1.2f, true, 0xFFF4F2F8);
				text(g, from, 37 + width(amount, 1.2f, true) + 5, 19, 0.95f, false, 0xFFCBC5C2);
			}
			case NEON -> {
				float wave = (now % 2400) / 2400f * (float) Math.PI * 2;
				int a = Colors.mix(0xFF7B83C5, 0xFFFF5FD2, 0.5f + 0.5f * (float) Math.sin(wave)), b = Colors.mix(0xFF3DE8FF, 0xFF7B83C5, 0.5f + 0.5f * (float) Math.cos(wave));
				Render2D.glow(g, W / 2, H / 2, W * 0.6f, H, Colors.withAlpha(a, 0.35f));
				Render2D.roundRectBordered(g, 0, 0, W, H, 17, 0xF00C0A14, Colors.mix(a, b, 0.5f), 1.2f);
				coin(g, 17, 9, a, 0xFFFFFFFF);
				text(g, amount, 33, 6, 1.25f, true, 0xFFFFFFFF);
				text(g, from, 33, 20, 1, false, 0xFFC9CDFF);
			}
			case DONUT -> {
				box(g, 10, 0xFFFFD9E8, 0xFFE89BB8);
				Render2D.circle(g, 17, 17, 11, 0xFFC98A4B);
				Render2D.circle(g, 17, 17, 9.5f, 0xFFFF7FB0);
				int[] sprinkles = {0xFFFFFFFF, 0xFF6FD3FF, 0xFFFFE066, 0xFF8CF29A};
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4 + 0.3;
					Render2D.circle(g, 17 + (float) Math.cos(a) * 6.5f, 17 + (float) Math.sin(a) * 6.5f, 1.1f, sprinkles[i % 4]);
				}
				Render2D.circle(g, 17, 17, 3.5f, 0xFFFFD9E8);
				text(g, amount, 34, 6, 1.25f, true, 0xFF6B2C45);
				text(g, from, 34, 20, 1, false, 0xFF9A4F70);
			}
			case TEXT -> {
				text(g, amount, 5, 7, 1.7f, true, 0x90000000);
				text(g, amount, 4, 6, 1.7f, true, 0xFF3FD07A);
				text(g, from, 6, 24, 1, false, 0x90000000);
				text(g, from, 5, 23, 1, false, 0xFFF4F2F8);
			}
			case CREAM -> {
				box(g, 6, 0xFFF7F4EE, 0xFFD9CFBF);
				coin(g, 17, 10, 0xFFE0A030, 0xFF8A5A00);
				text(g, title, 33, 7, 1, true, 0xFF8A6A30);
				text(g, amount + "  " + from, 33, 19, 1, false, 0xFF2B262E);
			}
			case GLASS -> {
				box(g, 12, 0x90FFFFFF, 0xB0FFFFFF);
				Render2D.roundRect(g, 1, 1, W - 2, H / 2, 11, 0x31FFFFFF);
				coin(g, 18, 9.5f, 0xC0FFFFFF, 0xFF2E9E5E);
				text(g, amount, 34, 6, 1.25f, true, 0xFF1B1A1F);
				text(g, from, 34, 20, 1, false, 0xFF3A3A44);
			}
			case LUXURY -> {
				Render2D.roundRectBordered(g, 0, 0, W, H, 4, 0xFF0D0B0B, 0xFFD4AF37, 1.2f);
				Render2D.roundOutline(g, 3, 3, W - 6, H - 6, 3, 0x50F6DA8A);
				Text.icon(g, Icons.STAR, FontRole.ICONS_SMALL, 14, H / 2, 0xFFE8C46A);
				text(g, title.toUpperCase(Locale.ROOT), 24, 6, 0.85f, true, 0xFFB8995A);
				text(g, amount, 24, 17, 1.2f, true, 0xFFF6DA8A);
				text(g, from, 24 + width(amount, 1.2f, true) + 5, 18, 1, false, 0xFFCFC2AA);
			}
			case PIXEL -> {
				Render2D.rect(g, 0, 0, W, H, 0xFF000000);
				Render2D.rect(g, 1, 1, W - 2, H - 2, 0xFF8B8B8B);
				Render2D.rect(g, 2, 2, W - 3, H - 3, 0xFF373737);
				Render2D.rect(g, 2, 2, W - 4, H - 4, 0xFF5A5A5A);
				Render2D.rect(g, 6, 9, 16, 16, 0xFF3C8A2E);
				Render2D.rect(g, 8, 11, 12, 12, 0xFF5BC44A);
				var font = Minecraft.getInstance().font;
				g.drawString(font, "$", 11, 13, Render2D.fade(0xFFFFFFFF), false);
				g.drawString(font, amount, 27, 8, Render2D.fade(0xFFFFFF55), true);
				g.drawString(font, from, 27, 19, Render2D.fade(0xFFE0E0E0), true);
			}
			case PILL -> {
				Render2D.roundRect(g, 0, 4, W, 26, 13, 0xFF2FBF6B);
				Render2D.roundRect(g, 2, 5, W - 4, 13, 11, 0x31FFFFFF);
				coin(g, 15, 9, 0xFFFFFFFF, 0xFF2FBF6B);
				text(g, amount + " · " + name, 29, 13, 1.05f, true, 0xFFFFFFFF);
			}
			case TICKET -> {
				Render2D.roundRect(g, 0, 0, W, H, 3, 0xFFFDFBF5);
				for (int i = 0; i < W; i += 6) Render2D.rect(g, i, H - 1, 3, 1, 0xFFBDB6A6);
				Render2D.rect(g, 40, 4, 1, H - 8, 0xFFD8D1C0);
				text(g, "$", 15, 12, 1.4f, true, 0xFF2B262E);
				text(g, amount, 47, 6, 1.2f, true, 0xFF2B262E);
				text(g, from, 47, 20, 1, false, 0xFF6B6455);
			}
		}
	}

	private static void box(GuiGraphics g, float radius, int fill, int border) {
		Render2D.roundRect(g, 2, 4, W - 4, H, radius, 0x40000000);
		Render2D.roundRectBordered(g, 0, 0, W, H, radius, fill, border, 1);
	}

	private static void coin(GuiGraphics g, float cx, float radius, int fill, int sign) {
		Render2D.circle(g, cx, H / 2, radius, fill);
		Text.drawCentered(g, "$", FontRole.SEMIBOLD, cx, H / 2 - Text.capHeight(FontRole.SEMIBOLD) / 2, sign);
	}

	private static float width(String s, float scale, boolean bold) {
		return Text.width(s, bold ? FontRole.SEMIBOLD : FontRole.SMALL) * scale;
	}

	private static void text(GuiGraphics g, String s, float x, float y, float scale, boolean bold, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		FontRole role = bold ? FontRole.SEMIBOLD : FontRole.SMALL;
		Text.draw(g, Text.ellipsize(s, role, (W - 6 - x) / scale), role, 0, 0, color);
		g.pose().popMatrix();
	}
}
