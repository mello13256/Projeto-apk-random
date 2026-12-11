package dev.phantom.core.ui.app;

import java.util.List;

import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.Widget;

/** Static text, optionally word-wrapped to a width. */
final class Label extends Widget {
	private final String text;
	private final int color;
	private final int wrapWidth;

	Label(String text) {
		this(text, PhantomTheme.textMuted(), 0);
	}

	Label(String text, int color, int wrapWidth) {
		this.text = text;
		this.color = color;
		this.wrapWidth = wrapWidth;
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		if (wrapWidth <= 0) {
			canvas.text(canvas.ellipsize(text, Math.max(10, width)), x, y, color, false);
			return;
		}

		List<String> lines = wrap(canvas, text, wrapWidth);

		for (int i = 0; i < lines.size(); i++) {
			canvas.text(lines.get(i), x, y + i * (canvas.lineHeight() + 1), color, false);
		}
	}

	static List<String> wrap(Canvas canvas, String text, int maxWidth) {
		java.util.ArrayList<String> lines = new java.util.ArrayList<>();
		StringBuilder line = new StringBuilder();

		for (String word : text.split(" ")) {
			String candidate = line.isEmpty() ? word : line + " " + word;

			if (canvas.textWidth(candidate) > maxWidth && !line.isEmpty()) {
				lines.add(line.toString());
				line = new StringBuilder(word);
			} else {
				line = new StringBuilder(candidate);
			}
		}

		if (!line.isEmpty()) {
			lines.add(line.toString());
		}

		return lines;
	}
}
