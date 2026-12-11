package dev.phantom.core.ui.kit;

import dev.phantom.core.setting.ColorSetting;
import dev.phantom.core.ui.PhantomTheme;

/** Row of colour presets for a {@link ColorSetting}. */
public class Swatches extends Widget {
	private static final int SIZE = 9;
	private static final int GAP = 3;
	private final ColorSetting setting;
	private final Runnable onChange;

	public Swatches(ColorSetting setting, Runnable onChange) {
		this.setting = setting;
		this.onChange = onChange;
	}

	public static int widthFor(ColorSetting setting) {
		return setting.presets().size() * (SIZE + GAP) - GAP;
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		int sy = y + (height - SIZE) / 2;

		for (int i = 0; i < setting.presets().size(); i++) {
			int sx = x + i * (SIZE + GAP);
			int color = setting.presets().get(i);

			if (color == setting.get()) {
				canvas.outline(sx - 2, sy - 2, SIZE + 4, SIZE + 4, PhantomTheme.text());
			}

			canvas.panel(sx, sy, SIZE, SIZE, color);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		int index = (int) ((mx - x) / (SIZE + GAP));

		if (index < 0 || index >= setting.presets().size()) {
			return false;
		}

		setting.set(setting.presets().get(index));
		onChange.run();
		return true;
	}
}
