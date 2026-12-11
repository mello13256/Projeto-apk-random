package dev.phantom.core.ui.app;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.Shapes;
import dev.phantom.core.ui.kit.UiContext;

/** Rounded gradient card with an icon chip, title and live content drawn every frame. */
public class InfoCard extends Container {
	public interface Body {
		void draw(Canvas canvas, UiContext ui, int x, int y, int width, int height);
	}

	public static final int HEADER = 18;
	private final String title;
	private final String icon;
	private final Body body;
	private int iconColor;

	public InfoCard(String title, Body body) {
		this(title, null, body);
	}

	public InfoCard(String title, String icon, Body body) {
		this.title = title;
		this.icon = icon;
		this.body = body;
	}

	public InfoCard iconColor(int color) {
		this.iconColor = color;
		return this;
	}

	@Override
	protected void drawBackground(Canvas canvas, UiContext ui) {
		card(canvas, x, y, width, height, ui.hovered(this));
		int tx = x + 7;

		if (icon != null) {
			int color = iconColor != 0 ? iconColor : ui.accent();
			Shapes.roundRect(canvas, x + 6, y + 5, 11, 11, 3, Colors.withAlpha(color, 0.22f));
			canvas.text(icon, x + 6 + (11 - canvas.textWidth(icon)) / 2, y + 7, color, false);
			tx = x + 21;
		}

		canvas.text(canvas.ellipsize(title, width - (tx - x) - 16), tx, y + 7, PhantomTheme.text(), false);
		canvas.text("···", x + width - 13, y + 5, PhantomTheme.textMuted(), false);
		body.draw(canvas, ui, x + 7, y + HEADER + 2, width - 14, height - HEADER - 7);
	}

	/** Shared card surface: gradient fill, faint border, brighter border on hover. */
	public static void card(Canvas canvas, int x, int y, int w, int h, boolean hover) {
		Shapes.roundRectGradient(canvas, x, y, w, h, PhantomTheme.RADIUS, PhantomTheme.cardTop(), PhantomTheme.cardBottom());
		Shapes.roundOutline(canvas, x, y, w, h, PhantomTheme.RADIUS, hover ? 0x33FFFFFF : PhantomTheme.cardBorder());
	}
}
