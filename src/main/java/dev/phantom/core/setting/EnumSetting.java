package dev.phantom.core.setting;

import java.util.Objects;
import java.util.function.Function;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final Class<E> type;
	private final Function<E, String> labeler;

	public EnumSetting(String id, String name, String description, E defaultValue, Function<E, String> labeler) {
		super(id, name, description, defaultValue);
		this.type = defaultValue.getDeclaringClass();
		this.labeler = Objects.requireNonNull(labeler, "labeler");
		initDefault();
	}

	public Class<E> type() {
		return type;
	}

	/** Moves to the next constant, wrapping around. */
	public void cycle() {
		E[] values = type.getEnumConstants();
		set(values[(get().ordinal() + 1) % values.length]);
	}

	@Override
	public String displayValue() {
		return labeler.apply(get());
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(get().name());
	}

	@Override
	public boolean loadJson(JsonElement json) {
		if (json == null || !json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) {
			return false;
		}

		String name = json.getAsString();

		for (E constant : type.getEnumConstants()) {
			if (constant.name().equals(name)) {
				set(constant);
				return true;
			}
		}

		return false;
	}

	@Override
	protected E normalize(E candidate) {
		return candidate;
	}
}
