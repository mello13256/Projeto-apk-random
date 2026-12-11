package dev.phantom.core.ui.kit;

import java.util.function.IntSupplier;

/** Per-frame state shared by widgets: mouse, time, accent colour, focus and tooltip. */
public final class UiContext {
	private final IntSupplier accent;
	private final java.util.function.BooleanSupplier animations;
	private double mouseX = -1;
	private double mouseY = -1;
	private long now;
	private Widget focused;
	private String tooltip;

	public UiContext(IntSupplier accent, java.util.function.BooleanSupplier animations) {
		this.accent = accent;
		this.animations = animations;
	}

	public void beginFrame(double mouseX, double mouseY, long nowNanos) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.now = nowNanos;
		this.tooltip = null;
	}

	public double mouseX() {
		return mouseX;
	}

	public double mouseY() {
		return mouseY;
	}

	public long now() {
		return now;
	}

	public int accent() {
		return accent.getAsInt();
	}

	public boolean animations() {
		return animations.getAsBoolean();
	}

	public boolean hovered(Widget widget) {
		return widget.contains(mouseX, mouseY);
	}

	public Widget focused() {
		return focused;
	}

	public void focus(Widget widget) {
		if (focused == widget) {
			return;
		}

		if (focused != null) {
			focused.setFocused(false);
		}

		focused = widget;

		if (widget != null) {
			widget.setFocused(true);
		}
	}

	public void setTooltip(String text) {
		if (text != null && !text.isEmpty()) {
			tooltip = text;
		}
	}

	public String tooltip() {
		return tooltip;
	}
}
