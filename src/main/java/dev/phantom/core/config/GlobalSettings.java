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
			"animations", "Animations", "Smooth interface transitions. Turn off for reduced motion (no fades or sliding toggles).", true));

	public final BooleanSetting singleplayerAuthorization = container.add(new BooleanSetting(
			"singleplayer_authorization", "Advantage tools in singleplayer",
			"Authorize Phantom Advantage tools in your own singleplayer worlds. Multiplayer always needs the Server Companion.", true));

	public final BooleanSetting highContrast = container.add(new BooleanSetting(
			"high_contrast", "High contrast", "Opaque dark surfaces and brighter text across PHANTOM's interface and HUD.", false));

	public final dev.phantom.core.setting.EnumSetting<PhantomTheme.ColorVision> colorVision = container.add(new dev.phantom.core.setting.EnumSetting<>(
			"color_vision", "Colour vision", "Replaces red/green status colours with a colour-blind-safe palette.", PhantomTheme.ColorVision.STANDARD, PhantomTheme.ColorVision::label));

	public final BooleanSetting modernFont = container.add(new BooleanSetting(
			"modern_font", "Modern font", "Use the Inter typeface in PHANTOM's interface and HUD. Off: Minecraft's pixel font.", true));

	private Boolean appliedContrast;
	private PhantomTheme.ColorVision appliedVision;

	/** Re-resolves the theme palette when an accessibility setting changed. Cheap enough to call every frame. */
	public void refreshTheme() {
		boolean contrast = highContrast.get();
		PhantomTheme.ColorVision vision = colorVision.get();

		if (appliedContrast == null || appliedContrast != contrast || appliedVision != vision) {
			appliedContrast = contrast;
			appliedVision = vision;
			PhantomTheme.setPalette(PhantomTheme.resolve(contrast, vision));
		}
	}

	public SettingContainer container() {
		return container;
	}
}
