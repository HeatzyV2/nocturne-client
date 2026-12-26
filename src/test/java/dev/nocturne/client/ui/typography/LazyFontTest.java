package dev.nocturne.client.ui.typography;

import com.mojang.blaze3d.font.GlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class LazyFontTest {
	private int opened;
	private int closed;
	private final UnbakedGlyph letter = new EmptyGlyph(5);

	private final GlyphProvider real = new GlyphProvider() {
		@Override
		public UnbakedGlyph getGlyph(int codepoint) {
			return codepoint == 'A' ? letter : null;
		}

		@Override
		public IntSet getSupportedGlyphs() {
			return IntSet.of('A');
		}

		@Override
		public void close() {
			closed++;
		}
	};

	private GlyphProvider open() {
		opened++;
		return real;
	}

	@Test
	void whatMinecraftDoesWhileLoadingDoesNotOpenTheFont() {
		LazyFont font = new LazyFont(this::open);
		font.getSupportedGlyphs().forEach(c -> assertNotNull(font.getGlyph(c)));
		font.close();
		assertEquals(0, opened);
		assertNull(font.getGlyph('A'));
		assertEquals(0, opened);
	}

	@Test
	void opensOnceAndCloses() {
		LazyFont font = new LazyFont(this::open);
		assertSame(letter, font.getGlyph('A'));
		assertNull(font.getGlyph('B'));
		assertEquals(1, opened);
		font.close();
		font.close();
		assertEquals(1, closed);
		assertNull(font.getGlyph('A'));
	}

	@Test
	void aBrokenFileIsTriedOnce() {
		LazyFont font = new LazyFont(() -> {
			opened++;
			throw new IllegalStateException("broken");
		});
		assertNull(font.getGlyph('A'));
		assertNull(font.getGlyph('A'));
		assertEquals(1, opened);
	}
}
