package dev.phantom.core.hud;

import dev.phantom.core.setting.NumberSetting;

/** Persisted position of a HUD element as fractions of the free screen space. */
public record HudAnchor(NumberSetting x, NumberSetting y) {
	public int resolveX(int screenWidth, int elementWidth) {
		return (int) Math.round(x.get() * Math.max(0, screenWidth - elementWidth));
	}

	public int resolveY(int screenHeight, int elementHeight) {
		return (int) Math.round(y.get() * Math.max(0, screenHeight - elementHeight));
	}

	/** Stores a pixel position, converting back to fractions (clamped on screen). */
	public void moveTo(int px, int py, int screenWidth, int screenHeight, int elementWidth, int elementHeight) {
		int freeX = Math.max(1, screenWidth - elementWidth);
		int freeY = Math.max(1, screenHeight - elementHeight);
		x.set(Math.max(0, Math.min(1, px / (double) freeX)));
		y.set(Math.max(0, Math.min(1, py / (double) freeY)));
	}

	public void reset() {
		x.reset();
		y.reset();
	}
}
