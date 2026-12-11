package dev.phantom.core.hud;

/**
 * Game values the HUD and dashboard read, refreshed by the client layer once per frame.
 * Plain mutable fields on purpose: one instance, written on the render thread, no allocation.
 */
public final class GameSnapshot {
	public boolean inWorld;
	public int fps;
	public double frameMillis;
	public double x;
	public double y;
	public double z;
	public int blockX;
	public int blockY;
	public int blockZ;
	public float yaw;
	public String dimension = "";
	public String biome = "";
	/** Round-trip latency in ms as reported by the server, or -1 when unknown (e.g. singleplayer). */
	public int pingMillis = -1;
	public int entityCount;
	public String gameMode = "";
	/** True while the HUD editor is open, so empty widgets can show a placeholder to position. */
	public boolean editingHud;

	public long memoryUsedBytes() {
		Runtime runtime = Runtime.getRuntime();
		return runtime.totalMemory() - runtime.freeMemory();
	}

	public long memoryMaxBytes() {
		return Runtime.getRuntime().maxMemory();
	}
}
