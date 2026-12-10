package dev.phantom.core.ui;

import java.util.Locale;

/** ARGB colour helpers. All colours are packed 0xAARRGGBB ints, which is what Minecraft's GUI expects. */
public final class Colors {
	private Colors() {
	}

	/** Parses {@code #RRGGBB} (opaque) or {@code #AARRGGBB}. Throws IllegalArgumentException otherwise. */
	public static int parseHex(String text) {
		if (text == null || !text.startsWith("#")) {
			throw new IllegalArgumentException("Colour must start with '#': " + text);
		}

		String digits = text.substring(1);

		if (!digits.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) {
			throw new IllegalArgumentException("Colour must be #RRGGBB or #AARRGGBB: " + text);
		}

		long value = Long.parseLong(digits, 16);
		return digits.length() == 6 ? (int) (0xFF000000L | value) : (int) value;
	}

	/** Formats as {@code #RRGGBB} when opaque, otherwise {@code #AARRGGBB}. Uppercase. */
	public static String toHex(int argb) {
		if (alpha(argb) == 0xFF) {
			return String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
		}

		return String.format(Locale.ROOT, "#%08X", argb);
	}

	public static int alpha(int argb) {
		return (argb >>> 24) & 0xFF;
	}

	/** Replaces the alpha channel; {@code alpha} is clamped to 0..1. */
	public static int withAlpha(int argb, float alpha) {
		int a = Math.round(clamp01(alpha) * 255f);
		return (a << 24) | (argb & 0xFFFFFF);
	}

	/** Multiplies the existing alpha channel; useful for fade animations. */
	public static int fade(int argb, float factor) {
		int a = Math.round(alpha(argb) * clamp01(factor));
		return (a << 24) | (argb & 0xFFFFFF);
	}

	/** Linear interpolation per channel, {@code t} clamped to 0..1. */
	public static int lerp(int from, int to, float t) {
		float k = clamp01(t);
		int a = lerpChannel(from >>> 24, to >>> 24, k);
		int r = lerpChannel((from >> 16) & 0xFF, (to >> 16) & 0xFF, k);
		int g = lerpChannel((from >> 8) & 0xFF, (to >> 8) & 0xFF, k);
		int b = lerpChannel(from & 0xFF, to & 0xFF, k);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	private static int lerpChannel(int from, int to, float t) {
		return Math.round(from + (to - from) * t) & 0xFF;
	}

	private static float clamp01(float value) {
		return value < 0f ? 0f : (value > 1f ? 1f : value);
	}
}
