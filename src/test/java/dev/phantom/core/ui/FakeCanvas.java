package dev.phantom.core.ui;

import java.util.ArrayList;
import java.util.List;

import dev.phantom.core.ui.kit.Canvas;

/** Records text and counts fills; 6px per character, 9px lines. Checks clip balance. */
public final class FakeCanvas implements Canvas {
	public final List<String> texts = new ArrayList<>();
	public int fills;
	public int clipDepth;
	private final int width;
	private final int height;

	public FakeCanvas(int width, int height) {
		this.width = width;
		this.height = height;
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return height;
	}

	@Override
	public void setOpacity(float opacity) {
	}

	@Override
	public void fill(int x1, int y1, int x2, int y2, int argb) {
		fills++;
	}

	@Override
	public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) {
		fills++;
	}

	@Override
	public void text(String text, int x, int y, int argb, boolean shadow) {
		texts.add(text);
	}

	@Override
	public void textScaled(String text, float x, float y, float scale, int argb) {
		texts.add(text);
	}

	@Override
	public int textWidth(String text) {
		return text.length() * 6;
	}

	@Override
	public int lineHeight() {
		return 9;
	}

	public int scaleDepth;

	@Override
	public void pushScale(float scale) {
		scaleDepth++;
	}

	@Override
	public void popScale() {
		scaleDepth--;
	}

	@Override
	public void pushClip(int x1, int y1, int x2, int y2) {
		clipDepth++;
	}

	@Override
	public void popClip() {
		clipDepth--;

		if (clipDepth < 0) {
			throw new IllegalStateException("unbalanced clip");
		}
	}

	public boolean drew(String fragment) {
		return texts.stream().anyMatch(t -> t.contains(fragment));
	}
}
