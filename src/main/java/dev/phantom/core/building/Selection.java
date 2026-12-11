package dev.phantom.core.building;

import java.util.Locale;

/** Cuboid between two block corners (inclusive), as used by the Building Suite. */
public record Selection(int x1, int y1, int z1, int x2, int y2, int z2) {
	public int minX() {
		return Math.min(x1, x2);
	}

	public int minY() {
		return Math.min(y1, y2);
	}

	public int minZ() {
		return Math.min(z1, z2);
	}

	public int maxX() {
		return Math.max(x1, x2);
	}

	public int maxY() {
		return Math.max(y1, y2);
	}

	public int maxZ() {
		return Math.max(z1, z2);
	}

	public int sizeX() {
		return maxX() - minX() + 1;
	}

	public int sizeY() {
		return maxY() - minY() + 1;
	}

	public int sizeZ() {
		return maxZ() - minZ() + 1;
	}

	public long volume() {
		return (long) sizeX() * sizeY() * sizeZ();
	}

	/** Straight-line distance between the centres of the two corner blocks. */
	public double distance() {
		double dx = x2 - x1;
		double dy = y2 - y1;
		double dz = z2 - z1;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	public boolean contains(int x, int y, int z) {
		return x >= minX() && x <= maxX() && y >= minY() && y <= maxY() && z >= minZ() && z <= maxZ();
	}

	public String describe() {
		return String.format(Locale.ROOT, "%d × %d × %d  ·  %,d blocks  ·  %.1f m", sizeX(), sizeY(), sizeZ(), volume(), distance());
	}
}
