package dev.phantom.core.module;

/** The departments defined by the specification. Phantom Advantage is its own department. */
public enum ModuleCategory {
	HUD("Core HUD"),
	WORLD("World Intelligence"),
	CAMERA("Camera Studio"),
	INVENTORY("Inventory Intelligence"),
	BUILDING("Building Suite"),
	REPLAY("Replay Studio"),
	PERFORMANCE("Performance Lab"),
	ENTITIES("Entity Observer"),
	SERVER("Server Companion"),
	ACCESSIBILITY("Accessibility Suite"),
	AUTOMATION("Automation Studio"),
	EXTENSIONS("Phantom Extensions"),
	ADVANTAGE("Phantom Advantage");

	private final String displayName;

	ModuleCategory(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}
}
