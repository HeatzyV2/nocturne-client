package dev.nocturne.client.ui.rendering;

import net.minecraft.client.gui.render.state.ScreenArea;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import java.util.ArrayList;

/** The element list of one GUI layer, keeping a {@link BoundsIndex} of what it holds. Minecraft only ever appends to it. */
public final class IndexedAreas<T> extends ArrayList<T> {
	private final BoundsIndex index = new BoundsIndex();

	@Override
	public boolean add(T element) {
		if (element instanceof ScreenArea area) {
			ScreenRectangle r = area.bounds();
			if (r != null) index.add(r.left(), r.top(), r.right(), r.bottom());
		}
		return super.add(element);
	}

	public boolean intersects(ScreenRectangle r) {
		return index.intersects(r.left(), r.top(), r.right(), r.bottom());
	}
}
