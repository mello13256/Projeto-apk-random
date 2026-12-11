package dev.phantom.client.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import dev.phantom.core.diagnostics.ChunkStat;
import dev.phantom.core.map.MapTile;
import dev.phantom.modules.performance.ChunkDiagnosticsModule;

/** Once a second, counts entities and block entities of the loaded chunks around the player. */
public final class ChunkScanner {
	private final ChunkDiagnosticsModule module;
	private int ticks;

	public ChunkScanner(ChunkDiagnosticsModule module) {
		this.module = module;
	}

	public void tick(Minecraft mc) {
		if (!module.isEnabled() || mc.level == null || mc.player == null || ++ticks % 20 != 0) {
			return;
		}

		int radius = module.radius.get().intValue();
		int pcx = Math.floorDiv(mc.player.getBlockX(), 16);
		int pcz = Math.floorDiv(mc.player.getBlockZ(), 16);
		Map<Long, int[]> entities = new HashMap<>();

		for (Entity e : mc.level.entitiesForRendering()) {
			ChunkPos p = e.chunkPosition();

			if (Math.abs(p.x() - pcx) <= radius && Math.abs(p.z() - pcz) <= radius) {
				entities.computeIfAbsent(MapTile.key(p.x(), p.z()), k -> new int[1])[0]++;
			}
		}

		List<ChunkStat> stats = new ArrayList<>();

		for (int cx = pcx - radius; cx <= pcx + radius; cx++) {
			for (int cz = pcz - radius; cz <= pcz + radius; cz++) {
				LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);

				if (chunk != null) {
					int[] count = entities.get(MapTile.key(cx, cz));
					stats.add(new ChunkStat(cx, cz, count == null ? 0 : count[0], chunk.getBlockEntities().size()));
				}
			}
		}

		stats.sort((a, b) -> Integer.compare(b.weight(), a.weight()));
		module.update(stats, mc.level.getChunkSource().getLoadedChunksCount(), stats.size());
	}
}
