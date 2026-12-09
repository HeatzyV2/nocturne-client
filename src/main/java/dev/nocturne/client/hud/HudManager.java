package dev.nocturne.client.hud;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleManager;
import dev.nocturne.client.ui.theme.Appearance;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the HUD elements of enabled modules as one Fabric HUD layer drawn after the vanilla HUD.
 * Data refresh happens on ticks; frames only draw.
 */
public final class HudManager {
	public static final Identifier LAYER = Identifier.fromNamespaceAndPath("nocturne", "hud");

	private final ModuleManager modules;
	private final HudContext context;
	private final List<HudModule> hudModules = new ArrayList<>();
	private boolean editorOpen;

	public HudManager(ModuleManager modules, Appearance appearance) {
		this.modules = modules;
		this.context = new HudContext(appearance);
	}

	public void initialize() {
		for (Module module : modules.all()) if (module instanceof HudModule hud) hudModules.add(hud);
		HudElementRegistry.addLast(LAYER, this::render);
		ChatHudEditor.register(this);
	}

	public List<HudModule> hudModules() {
		return hudModules;
	}

	public HudContext context() {
		return context;
	}

	public void setEditorOpen(boolean open) {
		this.editorOpen = open;
	}

	public boolean isEditorOpen() {
		return editorOpen;
	}

	public int enabledCount() {
		int n = 0;
		for (HudModule hud : hudModules) if (hud.isEnabled()) n++;
		return n;
	}

	/** End of client tick: refresh the data of enabled, non-realtime elements. */
	public void tick(Minecraft mc) {
		if (mc.player == null) return;
		for (HudModule hud : hudModules) {
			if (hud.isEnabled() && !hud.realtime()) hud.update(mc);
		}
	}

	private void render(GuiGraphics g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (editorOpen || mc.player == null) return;
		int w = g.guiWidth();
		int h = g.guiHeight();
		double scale = mc.getWindow().getGuiScale();
		boolean editing = ChatHudEditor.isEditing(mc);
		for (HudModule hud : hudModules) {
			if (!hud.isEnabled() || (!editing && !hud.hud().isVisibleNow(mc))) continue;
			if (hud.realtime()) hud.update(mc);
			if (!hud.hasContent(mc)) {
				if (!editing) continue;
				hud.preview();
			}
			hud.hud().render(g, context, w, h, scale);
		}
	}
}
