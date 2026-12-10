package dev.phantom.core.ui;

/**
 * Time-based 0..1 transition. Time is passed in explicitly (nanoseconds) so the class is
 * deterministic in tests and needs no game clock.
 */
public final class Animation {
	private final long durationNanos;
	private long startNanos;
	private float from;
	private float to;
	private boolean instant;

	public Animation(long durationNanos) {
		if (durationNanos <= 0) {
			throw new IllegalArgumentException("duration must be positive");
		}

		this.durationNanos = durationNanos;
	}

	/** Starts animating from the current value towards 1 (forward) or 0 (backward). */
	public void animateTo(boolean forward, long nowNanos) {
		this.from = value(nowNanos);
		this.to = forward ? 1f : 0f;
		this.startNanos = nowNanos;
	}

	/** Disables interpolation; used for the reduced-motion / animations-off setting. */
	public void setInstant(boolean instant) {
		this.instant = instant;
	}

	public float value(long nowNanos) {
		if (instant) {
			return to;
		}

		float progress = (nowNanos - startNanos) / (float) durationNanos;

		if (progress >= 1f) {
			return to;
		}

		if (progress <= 0f) {
			return from;
		}

		return from + (to - from) * easeOutCubic(progress);
	}

	public boolean isFinished(long nowNanos) {
		return instant || nowNanos - startNanos >= durationNanos;
	}

	static float easeOutCubic(float t) {
		float inv = 1f - t;
		return 1f - inv * inv * inv;
	}
}
