package dev.phantom.core.map;

/**
 * Top-down colours and surface heights of one 16×16 chunk column, indexed {@code z * 16 + x}.
 * A colour of 0 means "not sampled". Tiles are immutable once stored: the sampler builds a new one.
 */
public record MapTile(int[] colors, short[] heights) {
	public static final int SIZE = 16;
	public static final int AREA = SIZE * SIZE;

	public MapTile {
		if (colors.length != AREA || heights.length != AREA) {
			throw new IllegalArgumentException("tile arrays must have " + AREA + " entries");
		}
	}

	public int color(int lx, int lz) {
		return colors[lz * SIZE + lx];
	}

	public int height(int lx, int lz) {
		return heights[lz * SIZE + lx];
	}

	public static long key(int cx, int cz) {
		return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
	}

	public static int keyX(long key) {
		return (int) (key >> 32);
	}

	public static int keyZ(long key) {
		return (int) key;
	}
}
