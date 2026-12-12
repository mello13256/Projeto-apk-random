package dev.phantom.core.ui.app;

import java.util.function.BooleanSupplier;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Shapes;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.Widget;

/** Square icon button for the sidebar and top bar; name shown as tooltip. */
final class IconButton extends Widget {
	private final String icon;
	private final Runnable action;
	private final BooleanSupplier selected;
	private BooleanSupplier badge = () -> false;
	AppState.Page page;

	IconButton forPage(AppState.Page value) {
		page = value;
		return this;
	}

	IconButton(String icon, String name, Runnable action, BooleanSupplier selected) {
		this.icon = icon;
		this.action = action;
		this.selected = selected;
		tooltip(name);
	}

	IconButton badgeWhen(BooleanSupplier badge) {
		this.badge = badge;
		return this;
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		boolean on = selected.getAsBoolean();
		boolean hover = ui.hovered(this);
		int accent = ui.accent();

		if (on) {
			Shapes.glow(canvas, x, y, width, height, 4, accent, 2);
			Shapes.roundRect(canvas, x, y, width, height, 4, Colors.withAlpha(accent, 0.22f));
			Shapes.roundOutline(canvas, x, y, width, height, 4, Colors.withAlpha(accent, 0.55f));
		} else if (hover) {
			Shapes.roundRect(canvas, x, y, width, height, 4, 0x16FFFFFF);
		}

		int color = on ? accent : (hover ? PhantomTheme.text() : PhantomTheme.textMuted());
		canvas.text(icon, x + (width - canvas.textWidth(icon)) / 2, y + (height - canvas.lineHeight()) / 2 + 1, color, false);

		if (badge.getAsBoolean()) {
			Shapes.circle(canvas, x + width - 3.5, y + 3.5, 1.6, PhantomTheme.PINK);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		if (button != 0) {
			return false;
		}

		action.run();
		return true;
	}
}
