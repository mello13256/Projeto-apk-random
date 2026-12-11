package dev.phantom.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.kit.Canvas;

/** {@link Canvas} over Minecraft 26.4's GuiGraphicsExtractor. One instance is rebound every frame. */
public final class GuiCanvas implements Canvas {
	private Font font;
	private GuiGraphicsExtractor graphics;
	private float opacity = 1f;

	/**
	 * @param font may be null when created during mod initialisation (the font is not loaded yet); it is then
	 *             taken from the client on the first {@link #bind}.
	 */
	public GuiCanvas(Font font) {
		this.font = font;
	}

	public GuiCanvas bind(GuiGraphicsExtractor graphics) {
		if (font == null) {
			font = net.minecraft.client.Minecraft.getInstance().font;
		}

		this.graphics = graphics;
		this.opacity = 1f;
		return this;
	}

	private int a(int argb) {
		return opacity >= 1f ? argb : Colors.fade(argb, opacity);
	}

	@Override
	public int width() {
		return graphics.guiWidth();
	}

	@Override
	public int height() {
		return graphics.guiHeight();
	}

	@Override
	public void setOpacity(float opacity) {
		this.opacity = Math.max(0f, Math.min(1f, opacity));
	}

	@Override
	public void fill(int x1, int y1, int x2, int y2, int argb) {
		int color = a(argb);

		if (Colors.alpha(color) != 0 && x2 > x1 && y2 > y1) {
			graphics.fill(x1, y1, x2, y2, color);
		}
	}

	@Override
	public void gradient(int x1, int y1, int x2, int y2, int topArgb, int bottomArgb) {
		graphics.fillGradient(x1, y1, x2, y2, a(topArgb), a(bottomArgb));
	}

	@Override
	public void text(String text, int x, int y, int argb, boolean shadow) {
		int color = a(argb);

		// Text with almost no alpha is skipped: the font renderer treats very low alpha as opaque.
		if (Colors.alpha(color) > 8) {
			graphics.text(font, text, x, y, color, shadow);
		}
	}

	@Override
	public void textScaled(String text, float x, float y, float scale, int argb) {
		int color = a(argb);

		if (Colors.alpha(color) <= 8) {
			return;
		}

		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, 0, 0, color, false);
		graphics.pose().popMatrix();
	}

	@Override
	public int textWidth(String text) {
		return font.width(text);
	}

	@Override
	public int lineHeight() {
		return font.lineHeight;
	}

	@Override
	public void pushScale(float scale) {
		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);
	}

	@Override
	public void popScale() {
		graphics.pose().popMatrix();
	}

	@Override
	public void pushClip(int x1, int y1, int x2, int y2) {
		graphics.enableScissor(x1, y1, x2, y2);
	}

	@Override
	public void popClip() {
		graphics.disableScissor();
	}
}
