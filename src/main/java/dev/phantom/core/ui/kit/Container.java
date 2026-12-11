package dev.phantom.core.ui.kit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Groups widgets. Draws children in insertion order; dispatches pointer events top-most first.
 * The widget that accepts a click captures the drag/release that follows.
 */
public class Container extends Widget {
	protected final List<Widget> children = new ArrayList<>();
	private Widget captured;

	public <T extends Widget> T add(T widget) {
		children.add(widget);
		return widget;
	}

	public void remove(Widget widget) {
		children.remove(widget);

		if (captured == widget) {
			captured = null;
		}
	}

	public void clear() {
		children.clear();
		captured = null;
	}

	public List<Widget> children() {
		return Collections.unmodifiableList(children);
	}

	@Override
	public void tick(UiContext ui) {
		for (Widget child : List.copyOf(children)) {
			if (child.visible()) {
				child.tick(ui);
			}
		}
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		drawBackground(canvas, ui);

		for (Widget child : children) {
			child.render(canvas, ui);
		}
	}

	protected void drawBackground(Canvas canvas, UiContext ui) {
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		for (int i = children.size() - 1; i >= 0; i--) {
			Widget child = children.get(i);

			if (child.contains(mx, my) && child.mouseClicked(mx, my, button, ui)) {
				captured = child;
				return true;
			}
		}

		return false;
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button, UiContext ui) {
		Widget target = captured;
		captured = null;
		return target != null && target.mouseReleased(mx, my, button, ui);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy, UiContext ui) {
		return captured != null && captured.mouseDragged(mx, my, button, dx, dy, ui);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount, UiContext ui) {
		for (int i = children.size() - 1; i >= 0; i--) {
			Widget child = children.get(i);

			if (child.contains(mx, my) && child.mouseScrolled(mx, my, amount, ui)) {
				return true;
			}
		}

		return false;
	}
}
