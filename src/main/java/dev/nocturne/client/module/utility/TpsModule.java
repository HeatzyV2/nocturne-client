package dev.nocturne.client.module.utility;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** Estimated server TPS (ServerTimeMixin feeds the time packets). Hidden until two packets have arrived. */
public final class TpsModule extends TextHudModule {
	private final TpsEstimator estimator = new TpsEstimator();
	private ClientLevel level;
	private boolean available;

	public TpsModule() {
		super("tps", ModuleCategory.UTILITY, Icons.WIFI, false, HudAnchor.TOP_RIGHT, -4, 44);
		labelMode.set(LabelMode.VALUE_FIRST);
	}

	/** Called on the main thread for every time packet. */
	public void onTimePacket(long gameTime) {
		estimator.onTimePacket(gameTime, System.nanoTime());
	}

	@Override
	protected String computeValue(Minecraft mc) {
		if (mc.level != level) {
			level = mc.level;
			estimator.reset();
		}
		double tps = estimator.tps();
		available = mc.level != null && !Double.isNaN(tps);
		return available ? String.format(java.util.Locale.ROOT, "%.1f TPS", tps) : "";
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return available;
	}

	@Override
	public void preview() {
		super.preview();
		available = true;
	}

	@Override
	protected String label() {
		return "";
	}

	@Override
	protected String previewValue() {
		return "20.0 TPS";
	}
}
