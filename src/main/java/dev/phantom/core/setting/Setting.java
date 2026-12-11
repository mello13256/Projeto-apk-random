package dev.phantom.core.setting;

import java.util.Objects;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;

/**
 * A typed, validated, persistable configuration value.
 *
 * <p>Every write goes through {@link #normalize}, so a setting can never hold an invalid value,
 * whether it came from the UI or from a hand-edited JSON file.</p>
 */
public abstract sealed class Setting<T> permits BooleanSetting, NumberSetting, EnumSetting, ColorSetting {
	private static final Pattern ID = Pattern.compile("[a-z0-9_]+");

	private final String id;
	private final String name;
	private final String description;
	private final T defaultValue;
	private T value;
	private boolean hidden;

	protected Setting(String id, String name, String description, T defaultValue) {
		if (id == null || !ID.matcher(id).matches()) {
			throw new IllegalArgumentException("Invalid setting id: " + id);
		}

		this.id = id;
		this.name = Objects.requireNonNull(name, "name");
		this.description = Objects.requireNonNull(description, "description");
		this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
	}

	/** Must be called by subclass constructors once their own fields are assigned. */
	protected final void initDefault() {
		this.value = normalize(defaultValue);
	}

	public final String id() {
		return id;
	}

	public final String name() {
		return name;
	}

	public final String description() {
		return description;
	}

	public final T defaultValue() {
		return defaultValue;
	}

	/** Hidden settings are persisted (and captured by profiles) but not shown in settings screens. */
	public final boolean hidden() {
		return hidden;
	}

	public final void markHidden() {
		this.hidden = true;
	}

	public final T get() {
		return value;
	}

	/** @throws IllegalArgumentException if the value cannot be normalized into a valid one */
	public final void set(T newValue) {
		this.value = normalize(Objects.requireNonNull(newValue, "value"));
	}

	public final void reset() {
		this.value = normalize(defaultValue);
	}

	/** Human-readable value for the UI. */
	public abstract String displayValue();

	public abstract JsonElement toJson();

	/**
	 * Applies a stored value. Returns false (and leaves the current value untouched) if the JSON
	 * has the wrong type or an unusable value.
	 */
	public abstract boolean loadJson(JsonElement json);

	/** Returns a valid version of {@code candidate} or throws IllegalArgumentException. */
	protected abstract T normalize(T candidate);
}
