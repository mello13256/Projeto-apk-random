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

	/** Colour-vision modes. Palettes follow Okabe & Ito's colour-blind-safe set. */
	public enum ColorVision {
		STANDARD("Standard"),
		RED_GREEN("Red-green safe"),
		BLUE_YELLOW("Blue-yellow safe");

		private final String label;

		ColorVision(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}
	}

	/** Resolved semantic colours for the current accessibility settings. */
	public record Palette(int text, int textMuted, int surface, int surfaceRaised, int divider, int background, int success, int warning, int info) {
	}

	public static final Palette STANDARD = new Palette(TEXT, TEXT_MUTED, SURFACE, SURFACE_RAISED, DIVIDER, BACKGROUND, SUCCESS, WARNING, SECONDARY);

	public static Palette resolve(boolean highContrast, ColorVision vision) {
		int success = SUCCESS;
		int warning = WARNING;
		int info = SECONDARY;

		switch (vision) {
			case RED_GREEN -> {
				success = 0xFF56B4E9;
				warning = 0xFFE69F00;
				info = 0xFFCC79A7;
			}
			case BLUE_YELLOW -> {
				success = 0xFF009E73;
				warning = 0xFFD55E00;
				info = 0xFFCC79A7;
			}
			default -> {
			}
		}

		if (highContrast) {
			return new Palette(0xFFFFFFFF, 0xFFD2D6E4, 0xFF05060A, 0xFF1E2233, 0xFF8A90A6, 0xFF000000, success, warning, info);
		}

		return new Palette(TEXT, TEXT_MUTED, SURFACE, SURFACE_RAISED, DIVIDER, BACKGROUND, success, warning, info);
	}

	private static volatile Palette palette = STANDARD;

	public static void setPalette(Palette value) {
		palette = value;
	}

	public static Palette palette() {
		return palette;
	}

	public static int text() {
		return palette.text();
	}

	public static int textMuted() {
		return palette.textMuted();
	}

	public static int surface() {
		return palette.surface();
	}

	public static int surfaceRaised() {
		return palette.surfaceRaised();
	}

	public static int divider() {
		return palette.divider();
	}

	public static int background() {
		return palette.background();
	}

	public static int success() {
		return palette.success();
	}

	public static int warning() {
		return palette.warning();
	}

	public static int info() {
		return palette.info();
	}

	/** Entity category colour, remapped in colour-vision modes so hostile/passive never rely on red vs green. */
	public static int categoryColor(String category) {
		boolean safe = palette.success() != SUCCESS;

		return switch (category) {
			case "PLAYER" -> safe ? 0xFFF0E442 : 0xFF55D6E8;
			case "HOSTILE" -> safe ? palette.warning() : 0xFFF57C7C;
			case "PASSIVE" -> safe ? palette.success() : 0xFF66D9A5;
			case "WATER" -> 0xFF0072B2;
			default -> 0xFF8A90A6;
		};
	}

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
