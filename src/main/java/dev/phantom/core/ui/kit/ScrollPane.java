package dev.phantom.core.ui.kit;

import java.util.ArrayList;
import java.util.List;

import dev.phantom.core.ui.PhantomTheme;

/**
 * Vertically scrolling region. Children are added at positions relative to the pane's content
 * origin; the pane moves them as it scrolls and clips drawing and hit-testing to its bounds.
 */
public class ScrollPane extends Container {
	private record Placement(Widget widget, int relX, int relY) {
	}

	private final List<Placement> placements = new ArrayList<>();
	private int contentHeight;
	private double scroll;
	private boolean draggingBar;

	/** Adds a child of the given size at a position relative to the content origin. */
	public <T extends Widget> T place(T widget, int relX, int relY, int width, int height) {
		widget.bounds(x + relX, y + relY, width, height);
		placements.add(new Placement(widget, relX, relY));
		add(widget);
		contentHeight = Math.max(contentHeight, relY + widget.height());
		reposition();
		return widget;
	}

	@Override
	public void clear() {
		super.clear();
		placements.clear();
		contentHeight = 0;
	}

	public void resetScroll() {
		scroll = 0;
		reposition();
	}

	public int contentHeight() {
		return contentHeight;
	}

	public double scroll() {
		return scroll;
	}

	private int maxScroll() {
		return Math.max(0, contentHeight - height + 4);
	}

	@Override
	protected void onBoundsChanged() {
		reposition();
	}

	private void reposition() {
		scroll = Math.max(0, Math.min(scroll, maxScroll()));

		for (Placement p : placements) {
			Widget w = p.widget();
			w.bounds(x + p.relX(), y + p.relY() - (int) Math.round(scroll), w.width(), w.height());
		}
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		canvas.pushClip(x, y, x + width, y + height);

		for (Widget child : children) {
			if (child.y() + child.height() >= y && child.y() <= y + height) {
				child.render(canvas, ui);
			}
		}

		canvas.popClip();

		if (maxScroll() > 0) {
			int barH = Math.max(12, height * height / Math.max(1, contentHeight));
			int barY = y + (int) Math.round((height - barH) * (scroll / maxScroll()));
			Shapes.roundRect(canvas, x + width - 3, barY, 2, barH, 1, draggingBar ? PhantomTheme.textMuted() : 0x40FFFFFF);
		}

		// Tooltips of clipped-out children must not leak: hovered() already requires the mouse to be over them,
		// and children outside the viewport are not rendered.
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		if (maxScroll() > 0 && mx >= x + width - 5) {
			draggingBar = true;
			return true;
		}

		return super.mouseClicked(mx, my, button, ui);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy, UiContext ui) {
		if (draggingBar) {
			scrollBy(dy * contentHeight / Math.max(1, height));
			return true;
		}

		return super.mouseDragged(mx, my, button, dx, dy, ui);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button, UiContext ui) {
		if (draggingBar) {
			draggingBar = false;
			return true;
		}

		return super.mouseReleased(mx, my, button, ui);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount, UiContext ui) {
		if (super.mouseScrolled(mx, my, amount, ui)) {
			return true;
		}

		if (maxScroll() == 0) {
			return false;
		}

		scrollBy(-amount * 16);
		return true;
	}

	public void scrollBy(double pixels) {
		scroll += pixels;
		reposition();
	}

	/** Scrolls the minimum needed so that the content range [relY, relY + h) is visible. */
	public void ensureVisible(int relY, int h) {
		if (relY < scroll) {
			scroll = relY;
		} else if (relY + h > scroll + height) {
			scroll = relY + h - height;
		}

		reposition();
	}
}
