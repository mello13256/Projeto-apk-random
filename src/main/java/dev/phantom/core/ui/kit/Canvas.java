package dev.phantom.core.ui.kit;

/**
 * Drawing surface for PHANTOM UI and HUD, in GUI-scaled pixels. Implemented by the client layer
 * over Minecraft's GuiGraphicsExtractor and by a recording fake in tests.
 */
public interface Canvas {
	int width();

	/** Multiplies the alpha of everything drawn afterwards (fade transitions). 1 = opaque. */
	void setOpacity(float opacity);

	int height();

	void fill(int x1, int y1, int x2, int y2, int argb);

	void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb);

	void text(String text, int x, int y, int argb, boolean shadow);

	/** Text drawn at a scale around its top-left corner (titles, compact labels). */
	void textScaled(String text, float x, float y, float scale, int argb);

	int textWidth(String text);

	int lineHeight();

	/** Clips drawing to a rectangle; calls nest and must be balanced with {@link #popClip()}. */
	void pushClip(int x1, int y1, int x2, int y2);

	void popClip();

	default void outline(int x, int y, int w, int h, int argb) {
		fill(x, y, x + w, y + 1, argb);
		fill(x, y + h - 1, x + w, y + h, argb);
		fill(x, y + 1, x + 1, y + h - 1, argb);
		fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
	}

	/** Rectangle with 1px cut corners, which reads as rounded at GUI scale. */
	default void panel(int x, int y, int w, int h, int argb) {
		if (w < 3 || h < 3) {
			fill(x, y, x + w, y + h, argb);
			return;
		}

		fill(x + 1, y, x + w - 1, y + h, argb);
		fill(x, y + 1, x + 1, y + h - 1, argb);
		fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
	}

	default void centeredText(String text, int centerX, int y, int argb) {
		text(text, centerX - textWidth(text) / 2, y, argb, false);
	}

	/** Truncates with "..." so the text fits {@code maxWidth}. */
	default String ellipsize(String text, int maxWidth) {
		if (textWidth(text) <= maxWidth) {
			return text;
		}

		String dots = "...";
		int end = text.length();

		while (end > 0 && textWidth(text.substring(0, end) + dots) > maxWidth) {
			end--;
		}

		return text.substring(0, end) + dots;
	}
}
