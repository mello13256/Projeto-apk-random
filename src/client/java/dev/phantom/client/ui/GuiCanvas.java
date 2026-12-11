package dev.phantom.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.kit.Canvas;

/** {@link Canvas} over Minecraft 26.4's GuiGraphicsExtractor. One instance is rebound every frame. */
public final class GuiCanvas implements Canvas {
	private static final int FINE = dev.phantom.core.ui.kit.Shapes.FINE;
	private static final GuiTextures TEXTURES = new GuiTextures();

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

	// ---- Typeface: Inter (SIL OFL, assets/phantom/font) through Minecraft's TrueType font provider, with the
	// Minecraft font as fallback for symbols Inter does not have. Off: Minecraft's pixel font.

	private static final net.minecraft.network.chat.Style UI = net.minecraft.network.chat.Style.EMPTY
			.withFont(new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("phantom", "ui")));
	private static final net.minecraft.network.chat.Style UI_BOLD = net.minecraft.network.chat.Style.EMPTY
			.withFont(new net.minecraft.network.chat.FontDescription.Resource(net.minecraft.resources.Identifier.fromNamespaceAndPath("phantom", "ui_bold")));
	private static volatile java.util.function.BooleanSupplier modernFont = () -> true;

	/** Styled text is built and measured once per string; the UI repeats the same strings every frame. */
	private static final java.util.Map<String, net.minecraft.network.chat.Component> STYLED = lru(1024);
	private static final java.util.Map<String, net.minecraft.network.chat.Component> STYLED_BOLD = lru(256);
	private static final java.util.Map<String, Integer> WIDTHS = lru(2048);

	private static <V> java.util.Map<String, V> lru(int max) {
		return new java.util.LinkedHashMap<>(max, 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(java.util.Map.Entry<String, V> eldest) {
				return size() > max;
			}
		};
	}

	public static void useModernFont(java.util.function.BooleanSupplier enabled) {
		modernFont = enabled;
	}

	private static net.minecraft.network.chat.Component styled(String text, boolean bold) {
		return (bold ? STYLED_BOLD : STYLED).computeIfAbsent(text, t -> net.minecraft.network.chat.Component.literal(t).withStyle(bold ? UI_BOLD : UI));
	}

	@Override
	public void text(String text, int x, int y, int argb, boolean shadow) {
		int color = a(argb);

		// Text with almost no alpha is skipped: the font renderer treats very low alpha as opaque.
		if (Colors.alpha(color) <= 8) {
			return;
		}

		if (modernFont.getAsBoolean()) {
			graphics.text(font, styled(text, false), x, y, color, shadow);
		} else {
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

		if (modernFont.getAsBoolean()) {
			// Scaled text is used for titles and big numbers: semibold weight.
			graphics.text(font, styled(text, true), 0, 0, color, false);
		} else {
			graphics.text(font, text, 0, 0, color, false);
		}

		graphics.pose().popMatrix();
	}

	// ---- Shapes as a few textured quads. Minecraft 26.4 compares each new GUI element with the ones already
	// submitted, so a shape made of dozens of strips gets expensive fast; these draw 1-8 elements each.

	private static int f(double guiPixels) {
		return (int) Math.round(guiPixels * FINE);
	}

	private void corner(net.minecraft.resources.Identifier mask, int x, int y, int r, int u, int v, int color) {
		int half = GuiTextures.MASK / 2;
		graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, mask, x, y, u, v, r, r, half, half, GuiTextures.MASK, GuiTextures.MASK, color);
	}

	@Override
	public void roundRect(double x, double y, double w, double h, double radius, int argb) {
		roundRectGradient(x, y, w, h, radius, argb, argb);
	}

	@Override
	public void roundRectGradient(double x, double y, double w, double h, double radius, int topArgb, int bottomArgb) {
		int top = a(topArgb);
		int bottom = a(bottomArgb);

		if (Colors.alpha(top) == 0 && Colors.alpha(bottom) == 0) {
			return;
		}

		int fx = f(x);
		int fy = f(y);
		int fw = f(w);
		int fh = f(h);
		int r = Math.min(f(radius), Math.min(fw, fh) / 2);
		graphics.pose().pushMatrix();
		graphics.pose().scale(1f / FINE, 1f / FINE);

		if (r <= 0) {
			graphics.fillGradient(fx, fy, fx + fw, fy + fh, top, bottom);
		} else {
			int bandTop = Colors.lerp(top, bottom, r / 2f / fh);
			int bandBottom = Colors.lerp(top, bottom, (fh - r / 2f) / fh);

			if (top == bottom) {
				graphics.fill(fx, fy + r, fx + fw, fy + fh - r, top);
			} else {
				graphics.fillGradient(fx, fy + r, fx + fw, fy + fh - r, Colors.lerp(top, bottom, r / (float) fh), Colors.lerp(top, bottom, (fh - r) / (float) fh));
			}

			graphics.fill(fx + r, fy, fx + fw - r, fy + r, bandTop);
			graphics.fill(fx + r, fy + fh - r, fx + fw - r, fy + fh, bandBottom);
			int half = GuiTextures.MASK / 2;
			net.minecraft.resources.Identifier disc = TEXTURES.disc();
			corner(disc, fx, fy, r, 0, 0, bandTop);
			corner(disc, fx + fw - r, fy, r, half, 0, bandTop);
			corner(disc, fx, fy + fh - r, r, 0, half, bandBottom);
			corner(disc, fx + fw - r, fy + fh - r, r, half, half, bandBottom);
		}

		graphics.pose().popMatrix();
	}

	@Override
	public void roundOutline(double x, double y, double w, double h, double radius, int argb) {
		int color = a(argb);

		if (Colors.alpha(color) == 0) {
			return;
		}

		int fx = f(x);
		int fy = f(y);
		int fw = f(w);
		int fh = f(h);
		int r = Math.max(1, Math.min(f(radius), Math.min(fw, fh) / 2));
		// The ring mask's stroke is 2 of 32 texels: match the straight edges to it.
		int t = Math.max(1, Math.round(r / 16f));
		graphics.pose().pushMatrix();
		graphics.pose().scale(1f / FINE, 1f / FINE);
		graphics.fill(fx + r, fy, fx + fw - r, fy + t, color);
		graphics.fill(fx + r, fy + fh - t, fx + fw - r, fy + fh, color);
		graphics.fill(fx, fy + r, fx + t, fy + fh - r, color);
		graphics.fill(fx + fw - t, fy + r, fx + fw, fy + fh - r, color);
		int half = GuiTextures.MASK / 2;
		net.minecraft.resources.Identifier ring = TEXTURES.ring();
		corner(ring, fx, fy, r, 0, 0, color);
		corner(ring, fx + fw - r, fy, r, half, 0, color);
		corner(ring, fx, fy + fh - r, r, 0, half, color);
		corner(ring, fx + fw - r, fy + fh - r, r, half, half, color);
		graphics.pose().popMatrix();
	}

	@Override
	public void disc(double cx, double cy, double radius, int argb) {
		int color = a(argb);

		if (Colors.alpha(color) == 0) {
			return;
		}

		int r = Math.max(1, f(radius));
		graphics.pose().pushMatrix();
		graphics.pose().scale(1f / FINE, 1f / FINE);
		graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, TEXTURES.disc(), f(cx) - r, f(cy) - r, 0, 0, r * 2, r * 2, GuiTextures.MASK, GuiTextures.MASK, GuiTextures.MASK, GuiTextures.MASK, color);
		graphics.pose().popMatrix();
	}

	@Override
	public void image(String key, int texWidth, int texHeight, int[] argb, long version, int x, int y, int w, int h) {
		net.minecraft.resources.Identifier id = TEXTURES.image(key, texWidth, texHeight, argb, version);
		graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, id, x, y, 0, 0, w, h, texWidth, texHeight, texWidth, texHeight, a(0xFFFFFFFF));
	}

	@Override
	public void layer() {
		graphics.nextStratum();
	}

	@Override
	public int textWidth(String text) {
		if (!modernFont.getAsBoolean()) {
			return font.width(text);
		}

		return WIDTHS.computeIfAbsent(text, t -> font.width(styled(t, false)));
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
