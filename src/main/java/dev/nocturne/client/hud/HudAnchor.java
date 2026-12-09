package dev.nocturne.client.hud;

/**
 * Nine screen anchors. An element stores its anchor plus an offset, so positions survive resolution and GUI scale
 * changes: an element in the bottom-right corner stays there on any screen.
 */
public enum HudAnchor {
	TOP_LEFT(0, 0), TOP_CENTER(0.5f, 0), TOP_RIGHT(1, 0),
	MIDDLE_LEFT(0, 0.5f), CENTER(0.5f, 0.5f), MIDDLE_RIGHT(1, 0.5f),
	BOTTOM_LEFT(0, 1), BOTTOM_CENTER(0.5f, 1), BOTTOM_RIGHT(1, 1);

	public final float fx;
	public final float fy;

	HudAnchor(float fx, float fy) {
		this.fx = fx;
		this.fy = fy;
	}

	/** The anchor whose region (screen split in thirds) contains the point. */
	public static HudAnchor nearest(float centerX, float centerY, float screenW, float screenH) {
		int col = centerX < screenW / 3f ? 0 : centerX < screenW * 2f / 3f ? 1 : 2;
		int row = centerY < screenH / 3f ? 0 : centerY < screenH * 2f / 3f ? 1 : 2;
		return values()[row * 3 + col];
	}
}
