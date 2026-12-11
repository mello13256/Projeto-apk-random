package dev.phantom.core.ui.app;

/** What the UI needs from the game client: screen navigation and key names. */
public interface AppHost {
	void close();

	void openPalette();

	void openHudEditor();

	void openMainApp();

	/** Display name of the key bound to the command palette (e.g. "`"). */
	String paletteKeyName();
}
