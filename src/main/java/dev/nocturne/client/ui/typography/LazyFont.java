package dev.nocturne.client.ui.typography;

import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import dev.nocturne.client.core.Nocturne;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;

import java.util.function.Supplier;

/**
 * One of Nocturne's fonts, opened when its first character is drawn. Minecraft prepares every character of every font
 * each time it loads resources; with one font per role, family and pixel density that took several seconds, for
 * fonts that are mostly never used.
 */
public final class LazyFont implements GlyphProvider {
	/** Not a character. The only one announced: Minecraft drops a font without any, and asks for the others by itself. */
	private static final int MARK = 0xFFFF;
	private static final IntSet ANNOUNCED = IntSets.singleton(MARK);
	private static final UnbakedGlyph NOTHING = new EmptyGlyph(0);

	private final Supplier<GlyphProvider> open;
	private GlyphProvider font;
	private boolean done;

	public LazyFont(Supplier<GlyphProvider> open) {
		this.open = open;
	}

	@Override
	public synchronized UnbakedGlyph getGlyph(int codepoint) {
		if (codepoint == MARK) return NOTHING;
		if (!done) {
			done = true;
			try {
				font = open.get();
			} catch (Exception e) {
				Nocturne.LOG.warn("Could not open a Nocturne font", e);
			}
		}
		return font == null ? null : font.getGlyph(codepoint);
	}

	@Override
	public IntSet getSupportedGlyphs() {
		return ANNOUNCED;
	}

	@Override
	public synchronized void close() {
		done = true;
		if (font != null) font.close();
		font = null;
	}
}
