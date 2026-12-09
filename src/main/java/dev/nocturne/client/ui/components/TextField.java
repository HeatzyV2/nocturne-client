package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** Single-line text input with caret, select-all, clipboard and validation. */
public class TextField extends Widget {
	private String text = "";
	private int caret;
	private boolean allSelected;
	private final int maxLength;
	private final Predicate<Character> filter;
	private String placeholder = "";
	private char icon;
	private Consumer<String> onChange = s -> {};
	private Consumer<String> onSubmit = s -> {};
	private Runnable onCancel = () -> {};
	private Runnable onBlur = () -> {};
	private FontRole role = FontRole.BODY;
	private boolean frameless;

	public TextField(int maxLength, Predicate<Character> filter) {
		this.maxLength = maxLength;
		this.filter = filter;
	}

	public TextField placeholder(String placeholder) {
		this.placeholder = placeholder;
		return this;
	}

	public TextField icon(char icon) {
		this.icon = icon;
		return this;
	}

	public TextField onChange(Consumer<String> onChange) {
		this.onChange = onChange;
		return this;
	}

	public TextField onSubmit(Consumer<String> onSubmit) {
		this.onSubmit = onSubmit;
		return this;
	}

	public TextField onCancel(Runnable onCancel) {
		this.onCancel = onCancel;
		return this;
	}

	public TextField onBlur(Runnable onBlur) {
		this.onBlur = onBlur;
		return this;
	}

	@Override
	public void setFocused(boolean value) {
		boolean was = focused;
		super.setFocused(value);
		if (was && !value) {
			allSelected = false;
			onBlur.run();
		}
	}

	public TextField role(FontRole role) {
		this.role = role;
		return this;
	}

	public TextField frameless(boolean frameless) {
		this.frameless = frameless;
		return this;
	}

	public String text() {
		return text;
	}

	public void setText(String value) {
		text = value.length() > maxLength ? value.substring(0, maxLength) : value;
		caret = text.length();
		allSelected = false;
	}

	public void selectAll() {
		allSelected = !text.isEmpty();
		caret = text.length();
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		if (!frameless) {
			int border = focused ? Theme.accent() : Colors.mix(Theme.BORDER, 0xFF3A3C58, hv);
			Render2D.roundRectBordered(g, x, y, w, h, 6, Theme.OBSIDIAN, border, focused ? 1f : 0.5f);
		}
		float tx = x + (frameless ? 0 : 8);
		if (icon != 0) {
			Text.icon(g, icon, FontRole.ICONS_SMALL, tx + 4, y + h / 2f, Theme.TEXT_MUTED);
			tx += 14;
		}
		float avail = x + w - tx - (frameless ? 0 : 8);
		Render2D.clip(g, tx, y, avail, h);
		if (text.isEmpty() && !focused) {
			Text.drawMiddle(g, placeholder, role, tx, y, h, Theme.TEXT_MUTED);
		} else {
			String before = text.substring(0, caret);
			float caretX = Text.width(before, role);
			float scroll = Math.max(0, caretX - avail + 4);
			if (allSelected) {
				Render2D.rect(g, tx - scroll, y + h / 2f - 5, Text.width(text, role), 10, Colors.withAlpha(Theme.accent(), 0.35f));
			}
			Text.drawMiddle(g, text, role, tx - scroll, y, h, Theme.TEXT_PRIMARY);
			if (focused && (System.currentTimeMillis() / 530) % 2 == 0) {
				Render2D.rect(g, tx - scroll + caretX, y + h / 2f - 5, 0.75f, 10, Theme.accent());
			}
		}
		Render2D.unclip(g);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!UiHost.isHoverable(this, mx, my)) return false;
		UiHost host = UiHost.get();
		if (host != null) host.focus(this);
		caret = text.length();
		allSelected = false;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!focused) return false;
		int key = event.key();
		if (event.isSelectAll()) {
			selectAll();
			return true;
		}
		if (event.isCopy()) {
			Minecraft.getInstance().keyboardHandler.setClipboard(text);
			return true;
		}
		if (event.isPaste()) {
			insert(Minecraft.getInstance().keyboardHandler.getClipboard());
			return true;
		}
		switch (key) {
			case GLFW.GLFW_KEY_BACKSPACE -> {
				if (allSelected) replaceAll("");
				else if (caret > 0) {
					text = text.substring(0, caret - 1) + text.substring(caret);
					caret--;
					onChange.accept(text);
				}
				return true;
			}
			case GLFW.GLFW_KEY_DELETE -> {
				if (allSelected) replaceAll("");
				else if (caret < text.length()) {
					text = text.substring(0, caret) + text.substring(caret + 1);
					onChange.accept(text);
				}
				return true;
			}
			case GLFW.GLFW_KEY_LEFT -> {
				caret = allSelected ? 0 : Math.max(0, caret - 1);
				allSelected = false;
				return true;
			}
			case GLFW.GLFW_KEY_RIGHT -> {
				caret = Math.min(text.length(), caret + 1);
				allSelected = false;
				return true;
			}
			case GLFW.GLFW_KEY_HOME -> {
				caret = 0;
				allSelected = false;
				return true;
			}
			case GLFW.GLFW_KEY_END -> {
				caret = text.length();
				allSelected = false;
				return true;
			}
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
				onSubmit.accept(text);
				return true;
			}
			case GLFW.GLFW_KEY_ESCAPE -> {
				onCancel.run();
				UiHost host = UiHost.get();
				if (host != null) host.focus(null);
				return true;
			}
			default -> {
				return false;
			}
		}
	}

	private void replaceAll(String value) {
		text = "";
		caret = 0;
		allSelected = false;
		insert(value);
		onChange.accept(text);
	}

	private void insert(String value) {
		if (allSelected) {
			text = "";
			caret = 0;
			allSelected = false;
		}
		StringBuilder clean = new StringBuilder();
		for (char c : value.toCharArray()) if (filter.test(c) && c >= 32) clean.append(c);
		String insert = clean.toString();
		int room = maxLength - text.length();
		if (room <= 0 || insert.isEmpty()) return;
		if (insert.length() > room) insert = insert.substring(0, room);
		text = text.substring(0, caret) + insert + text.substring(caret);
		caret += insert.length();
		onChange.accept(text);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (!focused) return false;
		insert(event.codepointAsString());
		return true;
	}
}
