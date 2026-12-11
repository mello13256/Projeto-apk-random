package dev.phantom.core.module;

/** The departments defined by the specification. Phantom Advantage is its own department. */
public enum ModuleCategory {
	HUD("Core HUD", "HUD"),
	WORLD("World Intelligence", "World"),
	CAMERA("Camera Studio", "Camera"),
	INVENTORY("Inventory Intelligence", "Inventory"),
	BUILDING("Building Suite", "Building"),
	REPLAY("Replay Studio", "Replay"),
	PERFORMANCE("Performance Lab", "Perf"),
	ENTITIES("Entity Observer", "Entities"),
	SERVER("Server Companion", "Server"),
	ACCESSIBILITY("Accessibility Suite", "Access"),
	AUTOMATION("Automation Studio", "Auto"),
	EXTENSIONS("Phantom Extensions", "Ext"),
	ADVANTAGE("Phantom Advantage", "Advantage");

	private final String displayName;
	private final String shortName;

	ModuleCategory(String displayName, String shortName) {
		this.displayName = displayName;
		this.shortName = shortName;
	}

	public String shortName() {
		return shortName;
	}

	public String displayName() {
		return displayName;
	}
}
