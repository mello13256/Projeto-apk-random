package dev.phantom.core.config;

import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.ColorSetting;
import dev.phantom.core.setting.SettingContainer;
import dev.phantom.core.ui.PhantomTheme;

/** Client-wide settings. Every setting here is read by the UI or HUD; none is decorative. */
public final class GlobalSettings {
	private final SettingContainer container = new SettingContainer();

	public final ColorSetting accentColor = container.add(new ColorSetting(
			"accent_color", "Accent colour", "Highlight colour used across PHANTOM's interface and HUD.",
			PhantomTheme.PRIMARY, PhantomTheme.ACCENT_PRESETS));

	public final BooleanSetting animations = container.add(new BooleanSetting(
			"animations", "Animations", "Smooth interface transitions. Turn off for reduced motion.", true));

	public SettingContainer container() {
		return container;
	}
}
