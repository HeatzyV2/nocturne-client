package dev.nocturne.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A bounded decimal value snapped to a step. Rendered as a slider with a numeric input. */
public final class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;
	private String unit = "";

	public NumberSetting(String id, double defaultValue, double min, double max, double step) {
		super(id, defaultValue);
		if (min >= max) throw new IllegalArgumentException("min must be < max");
		this.min = min;
		this.max = max;
		this.step = step;
	}

	public NumberSetting unit(String unit) {
		this.unit = unit;
		return this;
	}

	public String unit() {
		return unit;
	}

	public double min() {
		return min;
	}

	public double max() {
		return max;
	}

	public double step() {
		return step;
	}

	public double value() {
		return get();
	}

	public float floatValue() {
		return get().floatValue();
	}

	public int intValue() {
		return (int) Math.round(get());
	}

	/** Normalised position in [0, 1]. */
	public double progress() {
		return (get() - min) / (max - min);
	}

	public void setProgress(double t) {
		set(min + Math.max(0, Math.min(1, t)) * (max - min));
	}

	public int decimals() {
		if (step >= 1) return 0;
		if (step >= 0.1) return 1;
		return 2;
	}

	public String format() {
		return format(get());
	}

	public String format(double v) {
		return switch (decimals()) {
			case 0 -> Long.toString(Math.round(v));
			case 1 -> String.format(java.util.Locale.ROOT, "%.1f", v);
			default -> String.format(java.util.Locale.ROOT, "%.2f", v);
		};
	}

	@Override
	protected Double sanitize(Double candidate) {
		double v = candidate;
		if (Double.isNaN(v) || Double.isInfinite(v)) return get();
		v = Math.max(min, Math.min(max, v));
		if (step > 0) {
			v = min + Math.round((v - min) / step) * step;
			v = Math.max(min, Math.min(max, v));
			// Remove floating point noise (0.30000000000000004).
			double scale = Math.pow(10, decimals() + 2);
			v = Math.round(v * scale) / scale;
		}
		return v;
	}

	@Override
	public JsonElement write() {
		return new JsonPrimitive(get());
	}

	@Override
	protected Double parse(JsonElement element) {
		JsonPrimitive primitive = element.getAsJsonPrimitive();
		return primitive.isNumber() ? primitive.getAsDouble() : null;
	}
}
