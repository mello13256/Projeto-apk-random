package dev.phantom.core.setting;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Ordered group of settings with JSON (de)serialization and per-value validation. */
public final class SettingContainer {
	private final Map<String, Setting<?>> settings = new LinkedHashMap<>();

	public <S extends Setting<?>> S add(S setting) {
		if (settings.putIfAbsent(setting.id(), setting) != null) {
			throw new IllegalArgumentException("Duplicate setting id: " + setting.id());
		}

		return setting;
	}

	public Collection<Setting<?>> all() {
		return Collections.unmodifiableCollection(settings.values());
	}

	public Optional<Setting<?>> find(String id) {
		return Optional.ofNullable(settings.get(id));
	}

	public boolean isEmpty() {
		return settings.isEmpty();
	}

	public void resetAll() {
		settings.values().forEach(Setting::reset);
	}

	public JsonObject toJson() {
		JsonObject json = new JsonObject();
		settings.forEach((id, setting) -> json.add(id, setting.toJson()));
		return json;
	}

	/**
	 * Loads values present in {@code json}. Invalid values are reset to their default and reported;
	 * unknown keys are reported and ignored. Settings absent from the JSON keep their current value.
	 */
	public void loadJson(JsonObject json, String path, List<String> warnings) {
		for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
			Setting<?> setting = settings.get(entry.getKey());

			if (setting == null) {
				warnings.add("Unknown setting ignored: " + path + "." + entry.getKey());
				continue;
			}

			if (!setting.loadJson(entry.getValue())) {
				setting.reset();
				warnings.add("Invalid value for " + path + "." + entry.getKey() + ", reset to default");
			}
		}
	}
}
