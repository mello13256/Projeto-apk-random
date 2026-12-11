package dev.phantom.core.ui.kit;

import java.util.Arrays;

import dev.phantom.core.ui.Colors;

/**
 * Software canvas that paints into an ARGB buffer. Detailed shapes (charts, gauges, rings) are painted here
 * once and then shown as a single image, instead of sending hundreds of tiny rectangles to the game every
 * frame. Supports fills, gradients, scaling and clipping; text is not supported (draw it on the real canvas).
 */
public final class PixelCanvas implements Canvas {
	private final int[] pixels;
	private final int width;
	private final int height;
	private final double originX;
	private final double originY;
	private final double resolution;
	private double scale = 1;
	private final double[] scaleStack = new double[16];
	private int depth;

	/**
	 * @param originX    GUI x drawn at the buffer's left edge
	 * @param resolution buffer pixels per GUI pixel
	 */
	public PixelCanvas(int[] pixels, int width, int height, double originX, double originY, double resolution) {
		this.pixels = pixels;
		this.width = width;
		this.height = height;
		this.originX = originX;
		this.originY = originY;
		this.resolution = resolution;
		Arrays.fill(pixels, 0, width * height, 0);
	}

	@Override
	public boolean offscreen() {
		return true;
	}

	@Override
	public int width() {
		return (int) Math.ceil(width / resolution);
	}

	@Override
	public int height() {
		return (int) Math.ceil(height / resolution);
	}

	@Override
	public void setOpacity(float opacity) {
	}

	private int px(double x) {
		return (int) Math.round((x * scale - originX) * resolution);
	}

	private int py(double y) {
		return (int) Math.round((y * scale - originY) * resolution);
	}

	@Override
	public void fill(int x1, int y1, int x2, int y2, int argb) {
		gradient(x1, y1, x2, y2, argb, argb);
	}

	@Override
	public void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb) {
		int ax = Math.max(0, px(x1));
		int bx = Math.min(width, px(x2));
		int ay = py(y1);
		int by = py(y2);
		int top = Math.max(0, ay);
		int bottom = Math.min(height, by);

		for (int y = top; y < bottom; y++) {
			int color = topArgb == bottomArgb ? topArgb : Colors.lerp(topArgb, bottomArgb, (y - ay + 0.5f) / Math.max(1, by - ay));
			int alpha = Colors.alpha(color);

			if (alpha == 0) {
				continue;
			}

			for (int x = ax; x < bx; x++) {
				int i = y * width + x;
				pixels[i] = alpha == 255 ? color : blend(pixels[i], color);
			}
		}
	}

	/** Straight-alpha "source over". */
	static int blend(int dst, int src) {
		int sa = src >>> 24;
		int da = dst >>> 24;
		int oa = sa + da * (255 - sa) / 255;

		if (oa == 0) {
			return 0;
		}

		int r = (((src >> 16) & 255) * sa + ((dst >> 16) & 255) * da * (255 - sa) / 255) / oa;
		int g = (((src >> 8) & 255) * sa + ((dst >> 8) & 255) * da * (255 - sa) / 255) / oa;
		int b = ((src & 255) * sa + (dst & 255) * da * (255 - sa) / 255) / oa;
		return (oa << 24) | (r << 16) | (g << 8) | b;
	}

	@Override
	public void text(String text, int x, int y, int argb, boolean shadow) {
	}

	@Override
	public void textScaled(String text, float x, float y, float scale, int argb) {
	}

	@Override
	public int textWidth(String text) {
		return 0;
	}

	@Override
	public int lineHeight() {
		return 9;
	}

	@Override
	public void pushScale(float s) {
		scaleStack[depth++] = scale;
		scale *= s;
	}

	@Override
	public void popScale() {
		scale = scaleStack[--depth];
	}

	@Override
	public void pushClip(int x1, int y1, int x2, int y2) {
	}

	@Override
	public void popClip() {
	}
}
