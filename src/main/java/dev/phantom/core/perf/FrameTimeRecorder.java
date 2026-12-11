package dev.phantom.core.perf;

import java.util.Arrays;

/**
 * Ring buffer of recent frame times (ms). Recording is allocation-free; statistics copy and sort
 * the window on demand, which the UI throttles.
 */
public final class FrameTimeRecorder {
	/** A frame counts as a stutter when it takes this many times the median and at least {@link #STUTTER_MIN_MS}. */
	public static final double STUTTER_FACTOR = 2.5;
	public static final double STUTTER_MIN_MS = 33.0;

	public record Stats(int samples, double averageMs, double medianMs, double p99Ms, double maxMs, double averageFps, double onePercentLowFps, int stutters) {
		public static final Stats EMPTY = new Stats(0, 0, 0, 0, 0, 0, 0, 0);
	}

	private final float[] samples;
	private int next;
	private int size;
	private long totalStutters;
	private double lastMedian = 16.7;
	private long lastNanos = -1;

	public FrameTimeRecorder(int capacity) {
		if (capacity < 2) {
			throw new IllegalArgumentException("capacity must be >= 2");
		}

		this.samples = new float[capacity];
	}

	/** Records the time since the previous call. */
	public void frame(long nowNanos) {
		if (lastNanos >= 0) {
			record((nowNanos - lastNanos) / 1_000_000.0);
		}

		lastNanos = nowNanos;
	}

	public void record(double millis) {
		if (millis <= 0 || Double.isNaN(millis)) {
			return;
		}

		if (millis >= STUTTER_MIN_MS && millis >= lastMedian * STUTTER_FACTOR) {
			totalStutters++;
		}

		samples[next] = (float) millis;
		next = (next + 1) % samples.length;
		size = Math.min(size + 1, samples.length);
	}

	/** Pause recording (e.g. the game was paused) so the gap is not recorded as a frame. */
	public void resetClock() {
		lastNanos = -1;
	}

	public int size() {
		return size;
	}

	public int capacity() {
		return samples.length;
	}

	/** Sample {@code ageIndex} frames ago (0 = newest). */
	public float sample(int ageIndex) {
		if (ageIndex < 0 || ageIndex >= size) {
			return 0f;
		}

		return samples[Math.floorMod(next - 1 - ageIndex, samples.length)];
	}

	public long totalStutters() {
		return totalStutters;
	}

	public Stats stats() {
		if (size == 0) {
			return Stats.EMPTY;
		}

		float[] sorted = new float[size];

		for (int i = 0; i < size; i++) {
			sorted[i] = sample(i);
		}

		Arrays.sort(sorted);
		double sum = 0;

		for (float v : sorted) {
			sum += v;
		}

		double avg = sum / size;
		double median = sorted[size / 2];
		double p99 = sorted[Math.min(size - 1, (int) Math.ceil(size * 0.99) - 1)];
		// "1% low" FPS: average FPS of the slowest 1% of frames (at least one frame).
		int worst = Math.max(1, size / 100);
		double worstSum = 0;

		for (int i = size - worst; i < size; i++) {
			worstSum += sorted[i];
		}

		int stutters = 0;

		for (float v : sorted) {
			if (v >= STUTTER_MIN_MS && v >= median * STUTTER_FACTOR) {
				stutters++;
			}
		}

		lastMedian = median;
		return new Stats(size, avg, median, p99, sorted[size - 1], 1000.0 / avg, 1000.0 / (worstSum / worst), stutters);
	}
}
