package dev.phantom.core.ui.kit;

import dev.phantom.core.ui.Colors;

/**
 * Vector-style primitives drawn at {@link #FINE}× the GUI resolution, so rounded corners, rings,
 * lines and charts look smooth instead of blocky. Coordinates are GUI pixels (fractions allowed).
 * The common shapes (rounded rectangles, outlines, discs) are {@link Canvas} operations: the in-game canvas
 * draws them with a few textured quads, because Minecraft 26.4 checks every new GUI element against the
 * ones already submitted (cost grows with the square of the element count). The strip versions here are
 * the fallback used by previews and tests.
 */
public final class Shapes {
	public static final int FINE = 4;

	private Shapes() {
	}

	/** Pixel buffers of cached shapes, by key; the least recently used are dropped past 48 entries. */
	private static final java.util.Map<String, int[]> BUFFERS = new java.util.LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(java.util.Map.Entry<String, int[]> eldest) {
			return size() > 48;
		}
	};
	private static final java.util.Map<String, Long> PAINTED = new java.util.HashMap<>();

	/**
	 * Paints {@code painter} into a pixel buffer covering the GUI rectangle (x, y, w, h) at {@link #FINE}× and
	 * shows it as one image. The painter runs only when {@code version} changes, so a chart made of hundreds
	 * of strips costs one textured quad per frame.
	 */
	public static void cached(Canvas c, String kind, double x, double y, double w, double h, long version, java.util.function.Consumer<Canvas> painter) {
		if (c.offscreen()) {
			painter.accept(c);
			return;
		}

		int gx = (int) Math.floor(x);
		int gy = (int) Math.floor(y);
		int gw = (int) Math.ceil(x + w) - gx;
		int gh = (int) Math.ceil(y + h) - gy;

		if (gw <= 0 || gh <= 0) {
			return;
		}

		int tw = gw * FINE;
		int th = gh * FINE;
		String key = kind + "@" + gx + "," + gy + "," + gw + "," + gh;
		int[] buffer = BUFFERS.get(key);
		Long painted = PAINTED.get(key);

		if (buffer == null || buffer.length != tw * th || painted == null || painted != version) {
			if (buffer == null || buffer.length != tw * th) {
				buffer = new int[tw * th];
				BUFFERS.put(key, buffer);
			}

			painter.accept(new PixelCanvas(buffer, tw, th, gx, gy, FINE));
			PAINTED.put(key, version);
		}

		c.image(key, tw, th, buffer, version, gx, gy, gw, gh);
	}

	private static long mix(long h, double v) {
		return h * 31 + Double.doubleToLongBits(v);
	}

	private static int f(double guiPixels) {
		return (int) Math.round(guiPixels * FINE);
	}

	/** Filled rectangle with rounded corners of {@code radius} GUI pixels. */
	public static void roundRect(Canvas c, double x, double y, double w, double h, double radius, int color) {
		if (Colors.alpha(color) == 0 || w <= 0 || h <= 0) {
			return;
		}

		c.roundRect(x, y, w, h, radius, color);
	}

	/** Fallback for {@link Canvas#roundRect}: one fill per quarter-pixel row of the corners. */
	public static void roundRectStrips(Canvas c, double x, double y, double w, double h, double radius, int color) {
		if (Colors.alpha(color) == 0 || w <= 0 || h <= 0) {
			return;
		}

		int fx = f(x);
		int fy = f(y);
		int fw = f(w);
		int fh = f(h);
		int r = Math.min(f(radius), Math.min(fw, fh) / 2);
		c.pushScale(1f / FINE);
		c.fill(fx, fy + r, fx + fw, fy + fh - r, color);

		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
			c.fill(fx + inset, fy + i, fx + fw - inset, fy + i + 1, color);
			c.fill(fx + inset, fy + fh - i - 1, fx + fw - inset, fy + fh - i, color);
		}

		c.popScale();
	}

	/** Rounded rectangle filled with a vertical gradient. */
	public static void roundRectGradient(Canvas c, double x, double y, double w, double h, double radius, int top, int bottom) {
		if (w > 0 && h > 0) {
			c.roundRectGradient(x, y, w, h, radius, top, bottom);
		}
	}

	/** Fallback for {@link Canvas#roundRectGradient}. */
	public static void roundRectGradientStrips(Canvas c, double x, double y, double w, double h, double radius, int top, int bottom) {
		int fx = f(x);
		int fy = f(y);
		int fw = f(w);
		int fh = f(h);
		int r = Math.min(f(radius), Math.min(fw, fh) / 2);
		c.pushScale(1f / FINE);
		c.gradient(fx, fy + r, fx + fw, fy + fh - r, Colors.lerp(top, bottom, r / (float) fh), Colors.lerp(top, bottom, (fh - r) / (float) fh));

		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
			c.fill(fx + inset, fy + i, fx + fw - inset, fy + i + 1, Colors.lerp(top, bottom, i / (float) fh));
			c.fill(fx + inset, fy + fh - i - 1, fx + fw - inset, fy + fh - i, Colors.lerp(top, bottom, (fh - i) / (float) fh));
		}

		c.popScale();
	}

	/** Thin rounded border (a quarter GUI pixel). */
	public static void roundOutline(Canvas c, double x, double y, double w, double h, double radius, int color) {
		if (Colors.alpha(color) != 0 && w > 0 && h > 0) {
			c.roundOutline(x, y, w, h, radius, color);
		}
	}

	/** Fallback for {@link Canvas#roundOutline}. */
	public static void roundOutlineStrips(Canvas c, double x, double y, double w, double h, double radius, int color) {
		int fx = f(x);
		int fy = f(y);
		int fw = f(w);
		int fh = f(h);
		int r = Math.min(f(radius), Math.min(fw, fh) / 2);
		int t = Math.max(1, FINE / 3);
		c.pushScale(1f / FINE);
		c.fill(fx + r, fy, fx + fw - r, fy + t, color);
		c.fill(fx + r, fy + fh - t, fx + fw - r, fy + fh, color);
		c.fill(fx, fy + r, fx + t, fy + fh - r, color);
		c.fill(fx + fw - t, fy + r, fx + fw, fy + fh - r, color);

		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
			int next = i + 1 < r ? r - (int) Math.round(Math.sqrt(Math.max(0, r * r - (r - i - 1.5) * (r - i - 1.5)))) : 0;
			int span = Math.max(t, inset - next);
			c.fill(fx + inset, fy + i, fx + inset + span, fy + i + 1, color);
			c.fill(fx + fw - inset - span, fy + i, fx + fw - inset, fy + i + 1, color);
			c.fill(fx + inset, fy + fh - i - 1, fx + inset + span, fy + fh - i, color);
			c.fill(fx + fw - inset - span, fy + fh - i - 1, fx + fw - inset, fy + fh - i, color);
		}

		c.popScale();
	}

	/** Soft outer glow: a few expanding, fading rounded rectangles. */
	public static void glow(Canvas c, double x, double y, double w, double h, double radius, int color, int layers) {
		for (int i = layers; i >= 1; i--) {
			roundRect(c, x - i, y - i, w + i * 2, h + i * 2, radius + i, Colors.fade(color, 0.10f / i));
		}
	}

	/** Filled circle. */
	public static void circle(Canvas c, double cx, double cy, double radius, int color) {
		if (Colors.alpha(color) != 0 && radius > 0) {
			c.disc(cx, cy, radius, color);
		}
	}

	/** Fallback for {@link Canvas#disc}. */
	public static void circleStrips(Canvas c, double cx, double cy, double radius, int color) {
		if (radius >= 12) {
			bigCircle(c, cx, cy, radius, color);
			return;
		}

		int fcx = f(cx);
		int fcy = f(cy);
		int r = Math.max(1, f(radius));
		c.pushScale(1f / FINE);

		for (int dy = -r; dy < r; dy++) {
			double yy = dy + 0.5;
			int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - yy * yy)));
			c.fill(fcx - half, fcy + dy, fcx + half, fcy + dy + 1, color);
		}

		c.popScale();
	}

	/**
	 * Large circles (minimap) at whole-pixel rows, with equal rows merged into one rectangle. Whole pixels keep
	 * merged rectangles on pixel boundaries; at 1/4-pixel coordinates the GPU leaves visible seams between them.
	 */
	private static void bigCircle(Canvas c, double cx, double cy, double radius, int color) {
		int top = (int) Math.floor(cy - radius);
		int bottom = (int) Math.ceil(cy + radius);
		int runStart = top;
		int runL = 0;
		int runR = -1;

		for (int y = top; y <= bottom; y++) {
			int l = 0;
			int r = -1;

			if (y < bottom) {
				double dy = y + 0.5 - cy;
				double half = Math.sqrt(Math.max(0, radius * radius - dy * dy));
				l = (int) Math.round(cx - half);
				r = (int) Math.round(cx + half);
			}

			if (l != runL || r != runR) {
				if (runR > runL) {
					c.fill(runL, runStart, runR, y, color);
				}

				runStart = y;
				runL = l;
				runR = r;
			}
		}
	}

	/** Full ring (circle outline of a given thickness). */
	/** Circle outline. Cached as an image. */
	public static void ring(Canvas c, double cx, double cy, double radius, double thickness, int color) {
		long v = mix(mix(mix(color, radius), thickness), (cx - Math.floor(cx)) * 7 + (cy - Math.floor(cy)));
		cached(c, "ring", cx - radius - 1, cy - radius - 1, radius * 2 + 2, radius * 2 + 2, v, p -> ringStrips(p, cx, cy, radius, thickness, color));
	}

	private static void ringStrips(Canvas c, double cx, double cy, double radius, double thickness, int color) {
		int fcx = f(cx);
		int fcy = f(cy);
		int ro = Math.max(1, f(radius));
		int ri = Math.max(0, ro - Math.max(1, f(thickness)));
		c.pushScale(1f / FINE);

		for (int dy = -ro; dy < ro; dy++) {
			double yy = dy + 0.5;
			int outer = (int) Math.round(Math.sqrt(Math.max(0, ro * ro - yy * yy)));

			if (Math.abs(yy) < ri) {
				int inner = (int) Math.round(Math.sqrt(ri * ri - yy * yy));
				c.fill(fcx - outer, fcy + dy, fcx - inner, fcy + dy + 1, color);
				c.fill(fcx + inner, fcy + dy, fcx + outer, fcy + dy + 1, color);
			} else {
				c.fill(fcx - outer, fcy + dy, fcx + outer, fcy + dy + 1, color);
			}
		}

		c.popScale();
	}

	public interface Gradient {
		int color(float t);
	}

	/**
	 * Arc of a ring from {@code startDeg} sweeping {@code sweepDeg} (0° = right, clockwise, screen
	 * coordinates), coloured along its length, with round caps.
	 */
	/** Thick arc with a colour gradient along it. Cached as an image. */
	public static void arc(Canvas c, double cx, double cy, double radius, double thickness, double startDeg, double sweepDeg, Gradient gradient) {
		long v = mix(mix(mix(mix(gradient.color(0f), gradient.color(0.5f)), gradient.color(1f)), startDeg), sweepDeg);
		v = mix(mix(v, radius), thickness);
		cached(c, "arc", cx - radius - 1, cy - radius - 1, radius * 2 + 2, radius * 2 + 2, v, p -> arcStrips(p, cx, cy, radius, thickness, startDeg, sweepDeg, gradient));
	}

	private static void arcStrips(Canvas c, double cx, double cy, double radius, double thickness, double startDeg, double sweepDeg, Gradient gradient) {
		if (sweepDeg <= 0) {
			return;
		}

		double rc = (radius - thickness / 2) * FINE;
		int size = Math.max(2, f(thickness));
		int half = size / 2;
		int steps = Math.max(8, (int) Math.ceil(Math.toRadians(sweepDeg) * rc / Math.max(1, size * 0.35)));
		int fcx = f(cx);
		int fcy = f(cy);
		c.pushScale(1f / FINE);

		for (int i = 0; i <= steps; i++) {
			float t = i / (float) steps;
			double a = Math.toRadians(startDeg + sweepDeg * t);
			int px = fcx + (int) Math.round(Math.cos(a) * rc);
			int py = fcy + (int) Math.round(Math.sin(a) * rc);
			int color = gradient.color(t);
			// A small plus-shaped stamp reads as a round brush.
			c.fill(px - half, py - half / 2, px + half, py + half / 2, color);
			c.fill(px - half / 2, py - half, px + half / 2, py + half, color);
			c.fill(px - (half * 3) / 4, py - (half * 3) / 4, px + (half * 3) / 4, py + (half * 3) / 4, color);
		}

		c.popScale();
	}

	/** Straight line of a given thickness. */
	public static void line(Canvas c, double x1, double y1, double x2, double y2, double thickness, int color) {
		double dx = (x2 - x1) * FINE;
		double dy = (y2 - y1) * FINE;
		double len = Math.sqrt(dx * dx + dy * dy);
		int size = Math.max(1, f(thickness));
		int steps = Math.max(1, (int) Math.ceil(len / Math.max(1, size * 0.6)));
		int sx = f(x1);
		int sy = f(y1);
		c.pushScale(1f / FINE);

		for (int i = 0; i <= steps; i++) {
			int px = sx + (int) Math.round(dx * i / steps);
			int py = sy + (int) Math.round(dy * i / steps);
			c.fill(px - size / 2, py - size / 2, px + (size + 1) / 2, py + (size + 1) / 2, color);
		}

		c.popScale();
	}

	/**
	 * Area chart: values (0..1, oldest first) as a smooth line with a fading fill underneath.
	 * Returns nothing; draws inside the rectangle.
	 */
	/** Smoothed area chart. Cached as an image, repainted only when the values change. */
	public static void areaChart(Canvas c, double x, double y, double w, double h, float[] values, int count, int lineColor, boolean dots) {
		long v = mix(mix(lineColor, count), dots ? 1 : 0);

		for (int i = 0; i < count; i++) {
			v = v * 31 + Float.floatToIntBits(values[i]);
		}

		cached(c, "area", x - 2, y - 2, w + 4, h + 4, v, p -> areaChartStrips(p, x, y, w, h, values, count, lineColor, dots));
	}

	private static void areaChartStrips(Canvas c, double x, double y, double w, double h, float[] values, int count, int lineColor, boolean dots) {
		if (count < 2) {
			return;
		}

		int fx = f(x);
		int fy = f(y);
		int fw = f(w);
		int fh = f(h);
		int top = Colors.withAlpha(lineColor, 0.38f);
		int bottom = Colors.withAlpha(lineColor, 0.0f);
		c.pushScale(1f / FINE);
		int column = 2;

		for (int px = 0; px < fw; px += column) {
			float v = sample(values, count, px / (float) Math.max(1, fw - 1));
			int py = fy + fh - Math.round(v * fh);
			c.gradient(fx + px, py, fx + Math.min(fw, px + column), fy + fh, top, bottom);
		}

		int prevY = fy + fh - Math.round(sample(values, count, 0) * fh);
		int thick = Math.max(2, FINE / 2);

		for (int px = 1; px < fw; px++) {
			int py = fy + fh - Math.round(sample(values, count, px / (float) Math.max(1, fw - 1)) * fh);
			c.fill(fx + px - 1, Math.min(prevY, py) - thick / 2, fx + px + 1, Math.max(prevY, py) + thick / 2 + 1, lineColor);
			prevY = py;
		}

		c.popScale();

		if (dots) {
			for (int i = 0; i < 5; i++) {
				float t = (i + 1) / 6f;
				double dx = x + t * w;
				double dy = y + h - sample(values, count, t) * h;
				circle(c, dx, dy, 1.6, 0xFFFFFFFF);
				circle(c, dx, dy, 1.0, lineColor);
			}
		}
	}

	/** Cosine-interpolated sample at position t (0..1) of the first {@code count} values. */
	static float sample(float[] values, int count, float t) {
		float pos = Math.max(0, Math.min(1, t)) * (count - 1);
		int i = (int) Math.floor(pos);
		int j = Math.min(count - 1, i + 1);
		float frac = pos - i;
		float smooth = (float) (1 - Math.cos(frac * Math.PI)) / 2f;
		return values[i] * (1 - smooth) + values[j] * smooth;
	}

	/** Radar/spider chart: polygon of values (0..1) over a web of {@code values.length} axes. */
	/** Radar (spider) chart. Cached as an image. */
	public static void radar(Canvas c, double cx, double cy, double radius, float[] values, int fillColor, int webColor) {
		long v = mix(mix(fillColor, webColor), radius);

		for (float value : values) {
			v = v * 31 + Float.floatToIntBits(value);
		}

		cached(c, "radar", cx - radius - 2, cy - radius - 2, radius * 2 + 4, radius * 2 + 4, v, p -> radarStrips(p, cx, cy, radius, values, fillColor, webColor));
	}

	private static void radarStrips(Canvas c, double cx, double cy, double radius, float[] values, int fillColor, int webColor) {
		int n = values.length;

		if (n < 3) {
			return;
		}

		for (int ring = 1; ring <= 3; ring++) {
			double r = radius * ring / 3;

			for (int i = 0; i < n; i++) {
				double a1 = Math.toRadians(-90 + 360.0 * i / n);
				double a2 = Math.toRadians(-90 + 360.0 * (i + 1) / n);
				line(c, cx + Math.cos(a1) * r, cy + Math.sin(a1) * r, cx + Math.cos(a2) * r, cy + Math.sin(a2) * r, 0.3, webColor);
			}
		}

		// Filled polygon via horizontal spans at fine resolution.
		double[] px = new double[n];
		double[] py = new double[n];

		for (int i = 0; i < n; i++) {
			double a = Math.toRadians(-90 + 360.0 * i / n);
			double r = radius * Math.max(0.05, Math.min(1, values[i]));
			px[i] = (cx + Math.cos(a) * r) * FINE;
			py[i] = (cy + Math.sin(a) * r) * FINE;
		}

		double minY = Double.MAX_VALUE;
		double maxY = -Double.MAX_VALUE;

		for (double v : py) {
			minY = Math.min(minY, v);
			maxY = Math.max(maxY, v);
		}

		c.pushScale(1f / FINE);

		for (int yy = (int) Math.floor(minY); yy <= (int) Math.ceil(maxY); yy++) {
			double scan = yy + 0.5;
			double left = Double.MAX_VALUE;
			double right = -Double.MAX_VALUE;

			for (int i = 0; i < n; i++) {
				int j = (i + 1) % n;
				double ya = py[i];
				double yb = py[j];

				if ((scan >= ya && scan < yb) || (scan >= yb && scan < ya)) {
					double xx = px[i] + (scan - ya) / (yb - ya) * (px[j] - px[i]);
					left = Math.min(left, xx);
					right = Math.max(right, xx);
				}
			}

			if (left < right) {
				float t = (float) ((yy - minY) / Math.max(1, maxY - minY));
				c.fill((int) Math.round(left), yy, (int) Math.round(right), yy + 1, Colors.lerp(fillColor, Colors.withAlpha(0xFF55D6E8, Colors.alpha(fillColor) / 255f), t));
			}
		}

		c.popScale();

		for (int i = 0; i < n; i++) {
			int j = (i + 1) % n;
			line(c, px[i] / FINE, py[i] / FINE, px[j] / FINE, py[j] / FINE, 0.4, Colors.withAlpha(fillColor, 1f));
			circle(c, px[i] / FINE, py[i] / FINE, 1.2, 0xFFFFFFFF);
		}
	}
}
