package dev.nocturne.client.ui.rendering;

import java.util.Arrays;

/**
 * Answers "does this rectangle touch any rectangle added so far?" for one GUI layer. A coarse grid of tiles rejects
 * most queries at once; the others are settled exactly on a flat array of bounds. Always the same answer as testing
 * every rectangle.
 */
public final class BoundsIndex {
	private static final int TILE_BITS = 4, GRID = 64;

	/** Below this many rectangles, testing them all is as fast as the grid and needs no memory for it. */
	private static final int SMALL = 16;

	/** One bit per 16×16 tile; everything outside the grid counts in its border tiles. Null while small. */
	private long[] tiles;
	private int[] bounds = new int[16];
	private int size;

	public void add(int left, int top, int right, int bottom) {
		if (size == bounds.length) bounds = Arrays.copyOf(bounds, size * 2);
		bounds[size++] = left;
		bounds[size++] = top;
		bounds[size++] = right;
		bounds[size++] = bottom;
		if (tiles != null) {
			mark(left, top, right, bottom);
		} else if (size > SMALL * 4) {
			tiles = new long[GRID];
			for (int i = 0; i < size; i += 4) mark(bounds[i], bounds[i + 1], bounds[i + 2], bounds[i + 3]);
		}
	}

	private void mark(int left, int top, int right, int bottom) {
		long mask = columns(left, right);
		for (int y = tile(Math.min(top, bottom)), end = tile(Math.max(top, bottom)); y <= end; y++) tiles[y] |= mask;
	}

	public boolean intersects(int left, int top, int right, int bottom) {
		if (tiles != null) {
			long mask = columns(left, right), hit = 0;
			for (int y = tile(Math.min(top, bottom)), end = tile(Math.max(top, bottom)); y <= end; y++) hit |= tiles[y] & mask;
			if (hit == 0) return false;
		}
		int[] b = bounds;
		for (int i = 0; i < size; i += 4) {
			if (b[i] < right && b[i + 2] > left && b[i + 1] < bottom && b[i + 3] > top) return true;
		}
		return false;
	}

	private static long columns(int left, int right) {
		return -1L << tile(Math.min(left, right)) & -1L >>> GRID - 1 - tile(Math.max(left, right));
	}

	private static int tile(int v) {
		return Math.max(0, Math.min(GRID - 1, v >> TILE_BITS));
	}
}
