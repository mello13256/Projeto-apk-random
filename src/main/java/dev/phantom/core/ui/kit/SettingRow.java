package dev.phantom.core.ui.kit;

import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.ColorSetting;
import dev.phantom.core.setting.EnumSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.setting.Setting;
import dev.phantom.core.ui.PhantomTheme;

/** Label on the left, matching control on the right, description as tooltip. */
public final class SettingRow extends Container {
	public static final int HEIGHT = 16;

	private final Setting<?> setting;
	private final Widget control;

	public SettingRow(Setting<?> setting, Runnable onChange) {
		this.setting = setting;
		this.control = add(controlFor(setting, onChange));
		tooltip(setting.description());
	}

	private static Widget controlFor(Setting<?> setting, Runnable onChange) {
		return switch (setting) {
			case BooleanSetting bool -> new Toggle(bool::get, () -> {
				bool.toggle();
				onChange.run();
			});
			case NumberSetting number -> new Slider(number, onChange);
			case EnumSetting<?> choice -> new Button(choice::displayValue, () -> {
				choice.cycle();
				onChange.run();
			});
			case ColorSetting color -> new Swatches(color, onChange);
		};
	}

	@Override
	protected void onBoundsChanged() {
		int controlWidth = switch (setting) {
			case BooleanSetting b -> Toggle.WIDTH;
			case NumberSetting n -> Math.min(80, width / 2);
			case EnumSetting<?> e -> Math.min(90, width / 2);
			case ColorSetting c -> Swatches.widthFor(c);
		};
		control.bounds(x + width - controlWidth, y + (height - 12) / 2, controlWidth, 12);
	}

	@Override
	protected void drawBackground(Canvas canvas, UiContext ui) {
		if (ui.hovered(this)) {
			Shapes.roundRect(canvas, x - 3, y, width + 6, height, 3, 0x12FFFFFF);
		}

		canvas.text(canvas.ellipsize(setting.name(), width - control.width() - 8), x, y + (height - canvas.lineHeight()) / 2 + 1, PhantomTheme.text(), false);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		// Clicking a boolean row's label toggles it too, which is a larger target.
		if (super.mouseClicked(mx, my, button, ui)) {
			return true;
		}

		return setting instanceof BooleanSetting && control.mouseClicked(mx, my, button, ui);
	}
}
