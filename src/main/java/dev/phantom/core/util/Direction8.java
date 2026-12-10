package dev.phantom.core.util;

/**
 * Compass direction from a Minecraft yaw angle.
 *
 * <p>Minecraft yaw: 0° faces south (+Z), 90° west (-X), 180° north (-Z), 270°/-90° east (+X).</p>
 */
public enum Direction8 {
	SOUTH("S", "+Z"),
	SOUTH_WEST("SW", "-X +Z"),
	WEST("W", "-X"),
	NORTH_WEST("NW", "-X -Z"),
	NORTH("N", "-Z"),
	NORTH_EAST("NE", "+X -Z"),
	EAST("E", "+X"),
	SOUTH_EAST("SE", "+X +Z");

	private static final Direction8[] VALUES = values();

	private final String shortName;
	private final String axes;

	Direction8(String shortName, String axes) {
		this.shortName = shortName;
		this.axes = axes;
	}

	public String shortName() {
		return shortName;
	}

	public String axes() {
		return axes;
	}

	public static Direction8 fromYaw(float yaw) {
		double normalized = ((yaw % 360.0) + 360.0) % 360.0;
		int index = (int) Math.round(normalized / 45.0) % 8;
		return VALUES[index];
	}
}
