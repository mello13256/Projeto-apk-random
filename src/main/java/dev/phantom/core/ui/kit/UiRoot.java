package dev.phantom.core.ui.kit;

import dev.phantom.core.ui.PhantomTheme;

/**
 * Top of a widget tree. Owns the frame cycle, focus and tooltip drawing. The client layer drives
 * it from a Minecraft Screen; tests drive it directly.
 */
public abstract class UiRoot extends Container {
	protected final UiContext ui;

	protected UiRoot(UiContext ui) {
		this.ui = ui;
	}

	public UiContext ui() {
		return ui;
	}

	/** (Re)builds the layout for a new screen size. */
	public abstract void layout(int screenWidth, int screenHeight);

	private final dev.phantom.core.ui.Animation opening = new dev.phantom.core.ui.Animation(dev.phantom.core.ui.PhantomTheme.TRANSITION_NANOS);
	private boolean opened;
	private int lastWidth = -1;
	private int lastHeight = -1;
	private boolean dirty;

	/** Asks for a layout rebuild before the next frame (safe to call from event handlers). */
	public void invalidate() {
		dirty = true;
	}

	public void resize(int screenWidth, int screenHeight) {
		lastWidth = screenWidth;
		lastHeight = screenHeight;
		dirty = false;
		layout(screenWidth, screenHeight);
	}

	public void frame(Canvas canvas, double mouseX, double mouseY, long nowNanos) {
		ui.beginFrame(mouseX, mouseY, nowNanos);

		if (!opened) {
			opened = true;
			opening.setInstant(!ui.animations());
			opening.animateTo(true, nowNanos);
		}

		if (dirty && lastWidth >= 0) {
			resize(lastWidth, lastHeight);
		}

		tick(ui);
		canvas.setOpacity(opening.value(nowNanos));
		render(canvas, ui);
		drawTooltip(canvas);
		canvas.setOpacity(1f);
	}

	private void drawTooltip(Canvas canvas) {
		String text = ui.tooltip();

		if (text == null) {
			return;
		}

		int pad = 4;
		int maxWidth = Math.min(200, canvas.width() - 8);
		java.util.List<String> lines = wrap(canvas, text, maxWidth - pad * 2);
		int w = 0;

		for (String line : lines) {
			w = Math.max(w, canvas.textWidth(line));
		}

		int lineH = canvas.lineHeight() + 1;
		int h = lines.size() * lineH + pad * 2 - 1;
		int bx = (int) Math.min(ui.mouseX() + 8, canvas.width() - w - pad * 2 - 2);
		int by = (int) Math.min(ui.mouseY() + 10, canvas.height() - h - 2);
		Shapes.roundRect(canvas, bx, by, w + pad * 2, h, 3, 0xF5141831);
		Shapes.roundOutline(canvas, bx, by, w + pad * 2, h, 3, PhantomTheme.cardBorder());

		for (int i = 0; i < lines.size(); i++) {
			canvas.text(lines.get(i), bx + pad, by + pad + i * lineH, PhantomTheme.text(), false);
		}
	}

	static java.util.List<String> wrap(Canvas canvas, String text, int maxWidth) {
		java.util.List<String> lines = new java.util.ArrayList<>();

		for (String paragraph : text.split("\n")) {
			StringBuilder line = new StringBuilder();

			for (String word : paragraph.split(" ")) {
				String candidate = line.isEmpty() ? word : line + " " + word;

				if (canvas.textWidth(candidate) > maxWidth && !line.isEmpty()) {
					lines.add(line.toString());
					line = new StringBuilder(word);
				} else {
					line = new StringBuilder(candidate);
				}
			}

			lines.add(line.toString());
		}

		return lines;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext context) {
		boolean handled = super.mouseClicked(mx, my, button, context);

		// Clicking anywhere that does not take focus clears it (e.g. leaves a text field).
		if (ui.focused() != null && !ui.focused().contains(mx, my)) {
			ui.focus(null);
		}

		return handled;
	}

	public boolean click(double mx, double my, int button) {
		return mouseClicked(mx, my, button, ui);
	}

	/** Names of the widgets under a point, outermost first (input diagnostics). */
	public String pathAt(double mx, double my) {
		StringBuilder out = new StringBuilder(getClass().getSimpleName());
		Widget current = this;

		while (current instanceof Container c) {
			Widget hit = null;

			for (int i = c.children().size() - 1; i >= 0; i--) {
				Widget child = c.children().get(i);

				if (child.contains(mx, my)) {
					hit = child;
					break;
				}
			}

			if (hit == null) {
				break;
			}

			String name = hit.getClass().getSimpleName();
			out.append(" > ").append(name.isEmpty() ? hit.getClass().getName().replaceAll(".*\\.", "") : name)
					.append('[').append(hit.x()).append(',').append(hit.y()).append(' ').append(hit.width()).append('x').append(hit.height()).append(']');
			current = hit;
		}

		return out.toString();
	}

	public int layoutWidth() {
		return lastWidth;
	}

	public int layoutHeight() {
		return lastHeight;
	}

	public boolean release(double mx, double my, int button) {
		return mouseReleased(mx, my, button, ui);
	}

	public boolean drag(double mx, double my, int button, double dx, double dy) {
		return mouseDragged(mx, my, button, dx, dy, ui);
	}

	public boolean scroll(double mx, double my, double amount) {
		return mouseScrolled(mx, my, amount, ui);
	}

	public boolean key(KeyInput key) {
		Widget focused = ui.focused();
		return (focused != null && focused.keyPressed(key, ui)) || onKey(key);
	}

	public boolean type(String text) {
		Widget focused = ui.focused();
		return focused != null && focused.charTyped(text, ui);
	}

	/** Root-level shortcuts after the focused widget declined the key. */
	protected boolean onKey(KeyInput key) {
		return false;
	}
}
