package dev.phantom.core.ui.kit;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;

public class Button extends Widget {
	public enum Style {
		/** Filled with the accent colour: the main action of a view. */
		PRIMARY,
		/** Raised surface: ordinary actions. */
		SECONDARY,
		/** Text only until hovered: navigation and low-emphasis actions. */
		GHOST,
		/** Warning tint: destructive actions. */
		DANGER
	}

	private final Supplier<String> label;
	private final Runnable action;
	private Style style = Style.SECONDARY;
	private BooleanSupplier enabled = () -> true;
	private BooleanSupplier selected = () -> false;

	public Button(String label, Runnable action) {
		this(() -> label, action);
	}

	public Button(Supplier<String> label, Runnable action) {
		this.label = label;
		this.action = action;
	}

	public Button style(Style style) {
		this.style = style;
		return this;
	}

	public Button enabledWhen(BooleanSupplier enabled) {
		this.enabled = enabled;
		return this;
	}

	public Button selectedWhen(BooleanSupplier selected) {
		this.selected = selected;
		return this;
	}

	public boolean isEnabled() {
		return enabled.getAsBoolean();
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		boolean active = isEnabled();
		boolean hover = active && ui.hovered(this);
		boolean isSelected = selected.getAsBoolean();
		int accent = ui.accent();
		int background;
		int text;

		switch (style) {
			case PRIMARY -> {
				background = hover ? Colors.lerp(accent, 0xFFFFFFFF, 0.15f) : accent;
				text = 0xFF0B0B12;
			}
			case DANGER -> {
				background = hover ? 0xFF4A2A2E : 0xFF35222A;
				text = 0xFFFF9AA2;
			}
			case GHOST -> {
				background = isSelected ? Colors.withAlpha(accent, 0.20f) : (hover ? 0x14FFFFFF : 0);
				text = isSelected ? accent : (hover ? PhantomTheme.text() : PhantomTheme.textMuted());
			}
			default -> {
				background = isSelected ? Colors.withAlpha(accent, 0.22f) : (hover ? 0x2EFFFFFF : 0x18FFFFFF);
				text = isSelected ? accent : PhantomTheme.text();
			}
		}

		if (!active) {
			text = Colors.fade(text, 0.4f);
			background = Colors.fade(background, 0.5f);
		}

		if (Colors.alpha(background) > 0) {
			if (style == Style.PRIMARY && active) {
				Shapes.glow(canvas, x, y, width, height, height / 2.0, background, hover ? 3 : 2);
			}

			Shapes.roundRect(canvas, x, y, width, height, Math.min(4, height / 2.0), background);
		}

		String raw = label.get();
		// Icon labels (1-2 chars) are never truncated; text labels keep a small padding.
		String value = raw.length() <= 2 ? raw : canvas.ellipsize(raw, width - 6);
		canvas.text(value, x + (width - canvas.textWidth(value)) / 2, y + (height - canvas.lineHeight()) / 2 + 1, text, false);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		if (button != 0 || !isEnabled()) {
			return false;
		}

		action.run();
		return true;
	}
}
