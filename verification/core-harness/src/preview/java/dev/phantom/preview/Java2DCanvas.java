package dev.phantom.preview;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.kit.Canvas;

/**
 * Preview-only Canvas over Java2D. Renders the real PHANTOM UI code to a PNG at GUI scale 4
 * (1920x1080) so layouts can be reviewed without the game. The font is an approximation of
 * Minecraft's pixel font, so text widths differ slightly from the game.
 */
public final class Java2DCanvas implements Canvas {
	private final int guiWidth;
	private final int guiHeight;
	private final Graphics2D g;
	private final Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 7);
	private final Deque<AffineTransform> transforms = new ArrayDeque<>();
	private final java.util.List<Shape> clips = new java.util.ArrayList<>();
	private float opacity = 1f;

	public Java2DCanvas(BufferedImage image, int guiScale) {
		this.guiWidth = image.getWidth() / guiScale;
		this.guiHeight = image.getHeight() / guiScale;
		this.g = image.createGraphics();
		g.scale(guiScale, guiScale);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setFont(font);
	}

	private Color color(int argb) {
		return new Color(opacity >= 1 ? argb : Colors.fade(argb, opacity), true);
	}

	@Override
	public int width() {
		return guiWidth;
	}

	@Override
	public int height() {
		return guiHeight;
	}

	@Override
	public void setOpacity(float value) {
		opacity = value;
	}

	@Override
	public void fill(int x1, int y1, int x2, int y2, int argb) {
		if (x2 > x1 && y2 > y1) {
			g.setColor(color(argb));
			g.fillRect(x1, y1, x2 - x1, y2 - y1);
		}
	}

	@Override
	public void image(String key, int texWidth, int texHeight, int[] argb, long version, int x, int y, int w, int h) {
		BufferedImage img = new BufferedImage(texWidth, texHeight, BufferedImage.TYPE_INT_ARGB);
		img.setRGB(0, 0, texWidth, texHeight, argb, 0, texWidth);
		g.drawImage(img, x, y, x + w, y + h, 0, 0, texWidth, texHeight, null);
	}

	@Override
	public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
		if (x2 > x1 && y2 > y1) {
			g.setPaint(new GradientPaint(0, y1, color(top), 0, y2, color(bottom)));
			g.fillRect(x1, y1, x2 - x1, y2 - y1);
		}
	}

	@Override
	public void text(String text, int x, int y, int argb, boolean shadow) {
		g.setColor(color(argb));
		g.drawString(text, x, y + 7);
	}

	@Override
	public void textScaled(String text, float x, float y, float scale, int argb) {
		AffineTransform saved = g.getTransform();
		g.translate(x, y);
		g.scale(scale, scale);
		text(text, 0, 0, argb, false);
		g.setTransform(saved);
	}

	@Override
	public int textWidth(String text) {
		return g.getFontMetrics(font).stringWidth(text);
	}

	@Override
	public int lineHeight() {
		return 9;
	}

	@Override
	public void pushScale(float scale) {
		transforms.push(g.getTransform());
		g.scale(scale, scale);
	}

	@Override
	public void popScale() {
		g.setTransform(transforms.pop());
	}

	@Override
	public void pushClip(int x1, int y1, int x2, int y2) {
		clips.add(g.getClip());
		g.clipRect(x1, y1, x2 - x1, y2 - y1);
	}

	@Override
	public void popClip() {
		g.setClip(clips.remove(clips.size() - 1));
	}
}
