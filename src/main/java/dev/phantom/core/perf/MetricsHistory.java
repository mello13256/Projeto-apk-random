package dev.phantom.core.perf;

/** Recent samples (twice per second) of FPS, heap, ping and entity count for dashboard charts. */
public final class MetricsHistory {
	public static final int SIZE = 120;
	public static final long INTERVAL_MILLIS = 500;

	public static final class Series {
		private final float[] values = new float[SIZE];
		private int next;
		private int size;

		void add(float value) {
			values[next] = value;
			next = (next + 1) % SIZE;
			size = Math.min(size + 1, SIZE);
		}

		public int size() {
			return size;
		}

		public float latest() {
			return size == 0 ? 0 : values[Math.floorMod(next - 1, SIZE)];
		}

		/** Copies samples oldest-first into {@code out}, normalised to 0..1 by {@code max}. Returns the count. */
		public int normalised(float[] out, float max) {
			float m = max > 0 ? max : 1;

			for (int i = 0; i < size; i++) {
				out[i] = Math.min(1f, values[Math.floorMod(next - size + i, SIZE)] / m);
			}

			return size;
		}

		public float max() {
			float m = 0;

			for (int i = 0; i < size; i++) {
				m = Math.max(m, values[Math.floorMod(next - size + i, SIZE)]);
			}

			return m;
		}
	}

	public final Series fps = new Series();
	public final Series memoryMb = new Series();
	public final Series ping = new Series();
	public final Series entities = new Series();
	private long lastSample;

	/** Records a sample if the interval elapsed. Returns true when a sample was taken. */
	public boolean sample(long nowMillis, int fpsValue, long memoryBytes, int pingMillis, int entityCount) {
		if (nowMillis - lastSample < INTERVAL_MILLIS) {
			return false;
		}

		lastSample = nowMillis;
		fps.add(fpsValue);
		memoryMb.add(memoryBytes >> 20);
		ping.add(Math.max(0, pingMillis));
		entities.add(entityCount);
		return true;
	}
}
