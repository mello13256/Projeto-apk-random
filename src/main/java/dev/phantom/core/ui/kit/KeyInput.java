package dev.phantom.core.ui.kit;

/** A key press with modifier state. */
public record KeyInput(Key key, boolean shift, boolean control, boolean alt) {
	public static KeyInput of(Key key) {
		return new KeyInput(key, false, false, false);
	}
}
