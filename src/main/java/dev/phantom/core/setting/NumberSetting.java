package dev.phantom.core.setting;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Bounded number. Values are clamped to [min, max] and snapped to the step. */
public final class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;

	public NumberSetting(String id, String name, String description, double defaultValue, double min, double max, double step) {
		super(id, name, description, defaultValue);

		if (!(min < max) || !(step > 0) || Double.isInfinite(min) || Double.isInfinite(max)) {
			throw new IllegalArgumentException("Invalid bounds for " + id);
		}

		this.min = min;
		this.max = max;
		this.step = step;
		initDefault();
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

	public void increment() {
		set(get() + step);
	}

	public void decrement() {
		set(get() - step);
	}

	@Override
	public String displayValue() {
		double value = get();
		return value == Math.rint(value) ? Long.toString((long) value) : String.format(Locale.ROOT, "%.2f", value);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(get());
	}

	@Override
	public boolean loadJson(JsonElement json) {
		if (json == null || !json.isJsonPrimitive() || !json.getAsJsonPrimitive().isNumber()) {
			return false;
		}

		double raw = json.getAsDouble();

		if (Double.isNaN(raw) || Double.isInfinite(raw)) {
			return false;
		}

		set(raw);
		return true;
	}

	@Override
	protected Double normalize(Double candidate) {
		if (candidate.isNaN() || candidate.isInfinite()) {
			throw new IllegalArgumentException("Not a finite number: " + candidate);
		}

		double clamped = Math.max(min, Math.min(max, candidate));
		double steps = Math.round((clamped - min) / step);
		double snapped = min + steps * step;
		// Remove binary noise such as 0.30000000000000004 before clamping again.
		snapped = new BigDecimal(snapped).setScale(10, RoundingMode.HALF_UP).doubleValue();
		return Math.max(min, Math.min(max, snapped));
	}
}
