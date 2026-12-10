package dev.phantom.core.util;

/**
 * Measures frame rate and frame time from frame timestamps. Fed once per rendered frame;
 * time is injected so the logic is testable without the game.
 */
public final class FrameCounter {
	private static final long WINDOW_NANOS = 1_000_000_000L;

	private long windowStart = -1;
	private long lastFrame = -1;
	private int framesInWindow;
	private int fps;
	private double lastFrameMillis;
	private double averageFrameMillis;

	public void frame(long nowNanos) {
		if (lastFrame >= 0) {
			lastFrameMillis = (nowNanos - lastFrame) / 1_000_000.0;
		}

		lastFrame = nowNanos;

		if (windowStart < 0) {
			windowStart = nowNanos;
			return;
		}

		framesInWindow++;
		long elapsed = nowNanos - windowStart;

		if (elapsed >= WINDOW_NANOS) {
			fps = (int) Math.round(framesInWindow * 1_000_000_000.0 / elapsed);
			averageFrameMillis = elapsed / 1_000_000.0 / framesInWindow;
			framesInWindow = 0;
			windowStart = nowNanos;
		}
	}

	/** Frames per second over the last completed one-second window (0 until the first window ends). */
	public int fps() {
		return fps;
	}

	/** Duration of the most recent frame; noisy, meant for graphs rather than text. */
	public double lastFrameMillis() {
		return lastFrameMillis;
	}

	/** Mean frame time over the last completed window; stable enough for on-screen text. */
	public double averageFrameMillis() {
		return averageFrameMillis;
	}

	/** Call after a pause (e.g. HUD hidden) so the gap does not distort the next window. */
	public void reset() {
		windowStart = -1;
		lastFrame = -1;
		framesInWindow = 0;
	}
}
