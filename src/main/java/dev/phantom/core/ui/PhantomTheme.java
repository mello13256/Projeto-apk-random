package dev.phantom.core.ui;

import java.util.List;

/** PHANTOM design tokens. Values follow the specification palette. */
public final class PhantomTheme {
	public static final int BACKGROUND = 0xFF090A10;
	public static final int SURFACE = 0xFF121521;
	public static final int SURFACE_RAISED = 0xFF1A1E2E;
	public static final int PRIMARY = 0xFFA78BFA;
	public static final int SECONDARY = 0xFF55D6E8;
	public static final int SUCCESS = 0xFF66D9A5;
	public static final int WARNING = 0xFFF5C76A;
	public static final int TEXT = 0xFFEDF0FA;
	public static final int TEXT_MUTED = 0xFF8A90A6;
	public static final int DIVIDER = 0xFF262B3D;

	/** Overlay drawn behind PHANTOM screens. */
	public static final int SCRIM = 0xB0090A10;

	/** Accent presets offered by the accent colour setting. */
	public static final List<Integer> ACCENT_PRESETS = List.of(PRIMARY, SECONDARY, SUCCESS, WARNING, 0xFFF472B6, 0xFF60A5FA);

	/** Transition duration within the 120-200 ms range from the spec. */
	public static final long TRANSITION_NANOS = 160_000_000L;

	public static final int SPACING = 6;
	public static final int ROW_HEIGHT = 18;

	private static volatile java.util.function.IntSupplier accentSource = () -> PRIMARY;

	/** Current accent colour (user-customisable). Wired to the accent setting at startup. */
	public static int accent() {
		return accentSource.getAsInt();
	}

	public static void bindAccent(java.util.function.IntSupplier source) {
		accentSource = source;
	}

	private PhantomTheme() {
	}
}
