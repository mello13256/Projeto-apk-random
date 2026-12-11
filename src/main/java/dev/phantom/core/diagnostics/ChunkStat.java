package dev.phantom.core.diagnostics;

/** Load figures of one client-side chunk. */
public record ChunkStat(int chunkX, int chunkZ, int entities, int blockEntities) {
	/** Simple weight used for ranking: block entities tick and render, entities cost more each. */
	public int weight() {
		return entities * 3 + blockEntities;
	}
}
