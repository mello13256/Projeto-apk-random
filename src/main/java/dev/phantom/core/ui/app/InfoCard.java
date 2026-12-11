package dev.phantom.core.ui.app;

import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.UiContext;

/** Dashboard card: title plus live content drawn every frame from the model. */
public class InfoCard extends Container {
	public interface Body {
		void draw(Canvas canvas, UiContext ui, int x, int y, int width, int height);
	}

	public static final int HEADER = 14;
	private final String title;
	private final Body body;

	public InfoCard(String title, Body body) {
		this.title = title;
		this.body = body;
	}

	@Override
	protected void drawBackground(Canvas canvas, UiContext ui) {
		canvas.panel(x, y, width, height, PhantomTheme.surface());
		canvas.text(title.toUpperCase(java.util.Locale.ROOT), x + 6, y + 5, PhantomTheme.textMuted(), false);
		body.draw(canvas, ui, x + 6, y + HEADER + 2, width - 12, height - HEADER - 6);
	}
}
