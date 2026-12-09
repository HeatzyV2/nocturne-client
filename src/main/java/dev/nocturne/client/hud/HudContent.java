package dev.nocturne.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * What a HUD element shows. Data is computed in {@link #update(Minecraft)} (20 times per second) and only drawn
 * in {@link #render}: rendering never queries the world or allocates new strings unless the data changed.
 */
public interface HudContent {
	/** Refresh cached data. Called on the client thread every tick while the element is enabled. */
	void update(Minecraft mc);

	/** Fill the cache with representative data for the HUD editor when nothing real is available. */
	default void preview() {
	}

	/** Whether there is anything to show right now (e.g. no potion effects → hidden). */
	default boolean hasContent(Minecraft mc) {
		return true;
	}

	/** Elements that animate per frame (keystrokes) return true and are updated every frame instead. */
	default boolean realtime() {
		return false;
	}

	float contentWidth(HudContext ctx);

	float contentHeight(HudContext ctx);

	void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height);
}
