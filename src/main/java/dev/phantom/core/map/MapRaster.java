package dev.phantom.core.map;

import java.util.Arrays;

import dev.phantom.core.ui.kit.Canvas;

/**
 * Turns the explored map into horizontal runs of equal colour so that a map view costs a few thousand
 * rectangle fills instead of one per cell. Rebuilt only when the view or the map changes.
 */
public final class MapRaster {
	private int[] runs = new int[1024];
	private int runCount;
	private long builtKey = Long.MIN_VALUE;

	/** View parameters; equal views produce equal rasters. */
	public record View(String dimension, double centerX, double centerZ, double blocksPerCell, int cellsW, int cellsH, int cellSize, double rotationDeg, boolean round) {
	}

	/**
	 * Rebuilds when the view or the map revision changed.
	 *
	 * @return true when the raster was rebuilt
	 */
	public boolean update(WorldMap map, View view) {
		long key = map.revision() * 31 + view.hashCode();

		if (key == builtKey) {
			return false;
		}

		builtKey = key;
		build(map, view);
		return true;
	}

	public void invalidate() {
		builtKey = Long.MIN_VALUE;
	}

	private void build(WorldMap map, View v) {
		runCount = 0;
		double rad = Math.toRadians(v.rotationDeg());
		double cos = Math.cos(rad);
		double sin = Math.sin(rad);
		double halfW = v.cellsW() / 2.0;
		double halfH = v.cellsH() / 2.0;
		double r2 = halfW * halfW;
		int lastCx = Integer.MIN_VALUE;
		int lastCz = Integer.MIN_VALUE;
		MapTile lastTile = null;

		for (int cy = 0; cy < v.cellsH(); cy++) {
			int runStart = -1;
			int runColor = 0;
			double oy = cy + 0.5 - halfH;

			for (int cx = 0; cx <= v.cellsW(); cx++) {
				int color = 0;

				if (cx < v.cellsW()) {
					double ox = cx + 0.5 - halfW;

					if (!v.round() || ox * ox + oy * oy <= r2) {
						double wx = (ox * cos - oy * sin) * v.blocksPerCell() + v.centerX();
						double wz = (ox * sin + oy * cos) * v.blocksPerCell() + v.centerZ();
						int bx = (int) Math.floor(wx);
						int bz = (int) Math.floor(wz);
						int tcx = bx >> 4;
						int tcz = bz >> 4;

						// Consecutive cells usually fall in the same chunk: look the tile up once per chunk.
						if (tcx != lastCx || tcz != lastCz) {
							lastCx = tcx;
							lastCz = tcz;
							lastTile = map.tile(v.dimension(), tcx, tcz);
						}

						color = lastTile == null ? 0 : lastTile.color(bx & 15, bz & 15);
					}
				}

				if (color != runColor || cx == v.cellsW()) {
					if (runColor != 0 && runStart >= 0) {
						push(runStart, cy, cx - runStart, runColor);
					}

					runStart = cx;
					runColor = color;
				}
			}
		}
	}

	private void push(int x, int y, int length, int color) {
		if ((runCount + 1) * 4 > runs.length) {
			runs = Arrays.copyOf(runs, runs.length * 2);
		}

		int i = runCount * 4;
		runs[i] = x;
		runs[i + 1] = y;
		runs[i + 2] = length;
		runs[i + 3] = color;
		runCount++;
	}

	public int runCount() {
		return runCount;
	}

	/** Draws the raster with its top-left corner at (x, y); each cell is {@code cellSize} GUI pixels. */
	public void draw(Canvas canvas, int x, int y, int cellSize, float alpha) {
		int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24;

		for (int r = 0; r < runCount; r++) {
			int i = r * 4;
			int rx = x + runs[i] * cellSize;
			int ry = y + runs[i + 1] * cellSize;
			canvas.fill(rx, ry, rx + runs[i + 2] * cellSize, ry + cellSize, a | (runs[i + 3] & 0xFFFFFF));
		}
	}
}
