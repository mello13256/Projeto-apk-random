package dev.phantom.core.setting;

import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import dev.phantom.core.ui.Colors;

/** ARGB colour stored as a hex string. The UI cycles through presets; JSON accepts any colour. */
public final class ColorSetting extends Setting<Integer> {
	private final List<Integer> presets;

	public ColorSetting(String id, String name, String description, int defaultValue, List<Integer> presets) {
		super(id, name, description, defaultValue);

		if (presets.isEmpty()) {
			throw new IllegalArgumentException("Colour setting needs at least one preset: " + id);
		}

		this.presets = List.copyOf(presets);
		initDefault();
	}

	public List<Integer> presets() {
		return presets;
	}

	/** Advances to the next preset; a custom (non-preset) colour moves to the first preset. */
	public void cycle() {
		int index = presets.indexOf(get());
		set(presets.get((index + 1) % presets.size()));
	}

	@Override
	public String displayValue() {
		return Colors.toHex(get());
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(Colors.toHex(get()));
	}

	@Override
	public boolean loadJson(JsonElement json) {
		if (json == null || !json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) {
			return false;
		}

		try {
			set(Colors.parseHex(json.getAsString()));
			return true;
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	@Override
	protected Integer normalize(Integer candidate) {
		return candidate;
	}
}
