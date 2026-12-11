package dev.phantom.core.ui.kit;

import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;

/** Horizontal slider bound to a {@link NumberSetting}; click, drag or scroll to change. */
public class Slider extends Widget {
	private final NumberSetting setting;
	private final Runnable onChange;

	public Slider(NumberSetting setting, Runnable onChange) {
		this.setting = setting;
		this.onChange = onChange;
	}

	private double fraction() {
		return (setting.get() - setting.min()) / (setting.max() - setting.min());
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		String value = setting.displayValue();
		int trackW = trackWidth();
		int trackY = y + height / 2 - 1;
		Shapes.roundRect(canvas, x, trackY, trackW, 3, 1.5, 0xFF2A2F45);
		double filled = fraction() * (trackW - 2);
		Shapes.roundRect(canvas, x, trackY, filled + 2, 3, 1.5, ui.accent());
		Shapes.circle(canvas, x + 1 + filled, trackY + 1.5, ui.hovered(this) ? 3.6 : 3.2, 0xFFFFFFFF);
		canvas.text(value, x + trackW + 4, y + (height - canvas.lineHeight()) / 2 + 1, Colors.fade(PhantomTheme.text(), 0.9f), false);
	}

	/** Space reserved on the right for the value label, fixed so dragging maps consistently. */
	private static final int VALUE_SPACE = 28;

	private int trackWidth() {
		return Math.max(10, width - VALUE_SPACE);
	}

	private void setFromMouse(double mx) {
		int trackW = trackWidth();
		double t = Math.max(0, Math.min(1, (mx - x) / trackW));
		double before = setting.get();
		setting.set(setting.min() + t * (setting.max() - setting.min()));

		if (setting.get() != before) {
			onChange.run();
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		if (button != 0) {
			return false;
		}

		setFromMouse(mx);
		return true;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy, UiContext ui) {
		setFromMouse(mx);
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount, UiContext ui) {
		double before = setting.get();

		if (amount > 0) {
			setting.increment();
		} else if (amount < 0) {
			setting.decrement();
		}

		if (setting.get() != before) {
			onChange.run();
		}

		return true;
	}
}
