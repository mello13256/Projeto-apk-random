package dev.phantom.core.ui.kit;

import dev.phantom.core.ui.Colors;

/**
 * Vector-style primitives drawn at {@link #FINE}× the GUI resolution, so rounded corners, rings,
 * lines and charts look smooth instead of blocky. Coordinates are GUI pixels (fractions allowed).
 * Every shape is a small number of axis-aligned fills: no textures, no custom shaders, so it works
 * on both the Vulkan and OpenGL backends of Minecraft 26.4.
 */
public final class Shapes {
	public static final int FINE = 4;

	private Shapes() {
	}

	private static int f(double guiPixels) {
		return (int) Math.round(guiPixels * FINE);
	}

	/** Filled rectangle with rounded corners of {@code radius} GUI pixels. */
	public static void roundRect(Canvas c, double x, double y, double w, double h, double radius, int color) {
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

	/** 1-physical-pixel rounded border. */
	public static void roundOutline(Canvas c, double x, double y, double w, double h, double radius, int color) {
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
	public static void ring(Canvas c, double cx, double cy, double radius, double thickness, int color) {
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
	public static void arc(Canvas c, double cx, double cy, double radius, double thickness, double startDeg, double sweepDeg, Gradient gradient) {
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
	public static void areaChart(Canvas c, double x, double y, double w, double h, float[] values, int count, int lineColor, boolean dots) {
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
	public static void radar(Canvas c, double cx, double cy, double radius, float[] values, int fillColor, int webColor) {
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
