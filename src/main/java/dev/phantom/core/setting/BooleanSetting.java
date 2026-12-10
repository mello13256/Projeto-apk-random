package dev.phantom.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BooleanSetting extends Setting<Boolean> {
	public BooleanSetting(String id, String name, String description, boolean defaultValue) {
		super(id, name, description, defaultValue);
		initDefault();
	}

	public void toggle() {
		set(!get());
	}

	@Override
	public String displayValue() {
		return get() ? "On" : "Off";
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(get());
	}

	@Override
	public boolean loadJson(JsonElement json) {
		if (json != null && json.isJsonPrimitive() && json.getAsJsonPrimitive().isBoolean()) {
			set(json.getAsBoolean());
			return true;
		}

		return false;
	}

	@Override
	protected Boolean normalize(Boolean candidate) {
		return candidate;
	}
}
