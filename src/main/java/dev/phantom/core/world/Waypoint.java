package dev.phantom.core.world;

import java.util.Objects;

/** A saved location in one world. Immutable; edits produce a new instance. */
public record Waypoint(String id, String name, int x, int y, int z, String dimension, int color, boolean visible) {
	public Waypoint {
		Objects.requireNonNull(id, "id");
		name = name == null || name.isBlank() ? "Waypoint" : name.strip();
		dimension = dimension == null ? "" : dimension;
	}

	public Waypoint withVisible(boolean value) {
		return new Waypoint(id, name, x, y, z, dimension, color, value);
	}

	public Waypoint withName(String value) {
		return new Waypoint(id, value, x, y, z, dimension, color, visible);
	}

	public double distanceTo(double px, double py, double pz) {
		double dx = x + 0.5 - px;
		double dy = y - py;
		double dz = z + 0.5 - pz;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/**
	 * Direction to this waypoint relative to where the player looks, in degrees: 0 = straight ahead,
	 * positive = to the right. Uses Minecraft's yaw convention (0 = +Z, 90 = -X).
	 */
	public double relativeAngle(double px, double pz, float yaw) {
		double dx = x + 0.5 - px;
		double dz = z + 0.5 - pz;
		double target = Math.toDegrees(Math.atan2(-dx, dz));
		double relative = target - yaw;
		relative = ((relative % 360) + 540) % 360 - 180;
		return relative;
	}

	/** Arrow glyph for a relative angle (8 directions). */
	public static String arrow(double relativeAngle) {
		String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
		int index = (int) Math.round(((relativeAngle % 360) + 360) % 360 / 45.0) % 8;
		return arrows[index];
	}
}
