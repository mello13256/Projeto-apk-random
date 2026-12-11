package dev.phantom.core.map;

import dev.phantom.core.ui.kit.Canvas;

/**
 * Renders the explored map into a pixel buffer that the canvas shows as one image (one GPU texture in game).
 * Rebuilt only when the view or the map changes.
 */
public final class MapRaster {
	private int[] pixels = new int[0];
	private int width;
	private int height;
	private long builtKey = Long.MIN_VALUE;
	private long version;
	private int painted;

	/** View parameters; equal views produce equal rasters. {@code cellsW × cellsH} is the image size. */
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
		version++;
		return true;
	}

	public void invalidate() {
		builtKey = Long.MIN_VALUE;
	}

	private void build(WorldMap map, View v) {
		width = Math.max(1, v.cellsW());
		height = Math.max(1, v.cellsH());

		if (pixels.length != width * height) {
			pixels = new int[width * height];
		}

		painted = 0;
		double rad = Math.toRadians(v.rotationDeg());
		double cos = Math.cos(rad);
		double sin = Math.sin(rad);
		double halfW = width / 2.0;
		double halfH = height / 2.0;
		double r2 = halfW * halfW;
		int lastCx = Integer.MIN_VALUE;
		int lastCz = Integer.MIN_VALUE;
		MapTile lastTile = null;

		for (int cy = 0; cy < height; cy++) {
			double oy = cy + 0.5 - halfH;

			for (int cx = 0; cx < width; cx++) {
				double ox = cx + 0.5 - halfW;
				int color = 0;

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

				pixels[cy * width + cx] = color;

				if (color != 0) {
					painted++;
				}
			}
		}
	}

	/** Number of explored (non-transparent) pixels in the last build. */
	public int painted() {
		return painted;
	}

	public int pixel(int x, int y) {
		return pixels[y * width + x];
	}

	/** Draws the raster as one image covering {@code w × h} GUI pixels at (x, y). */
	public void draw(Canvas canvas, String key, int x, int y, int w, int h) {
		if (painted > 0) {
			canvas.image(key, width, height, pixels, version, x, y, w, h);
		}
	}
}
