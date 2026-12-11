package dev.phantom.client.map;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;

import dev.phantom.core.map.MapTile;
import dev.phantom.core.map.WorldMap;
import dev.phantom.modules.world.MinimapModule;

/**
 * Reads the top-down colours of chunks the client has loaded and stores them in {@link WorldMap}.
 * Works within a per-tick budget so it never stalls a frame; the chunks around the player are re-read
 * periodically so building and digging show up.
 */
public final class MapSampler {
	private static final int CHUNKS_PER_TICK = 3;
	private static final int REFRESH_RADIUS = 2;
	private static final int REFRESH_TICKS = 100;

	private final WorldMap map;
	private final MinimapModule module;
	private final ArrayDeque<Long> queue = new ArrayDeque<>();
	private final Set<Long> queued = new HashSet<>();
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
	private int ticks;
	private String lastDimension = "";

	public MapSampler(WorldMap map, MinimapModule module) {
		this.map = map;
		this.module = module;
		ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> enqueue(chunk.getPos().x(), chunk.getPos().z()));
	}

	private void enqueue(int cx, int cz) {
		long key = MapTile.key(cx, cz);

		if (queued.add(key)) {
			queue.add(key);
		}
	}

	public void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		LocalPlayer player = mc.player;

		if (level == null || player == null || !module.isEnabled() || !map.active()) {
			queue.clear();
			queued.clear();
			return;
		}

		String dimension = level.dimension().identifier().toString();

		if (!dimension.equals(lastDimension)) {
			lastDimension = dimension;
			queue.clear();
			queued.clear();
		}

		int pcx = Math.floorDiv(player.getBlockX(), 16);
		int pcz = Math.floorDiv(player.getBlockZ(), 16);

		if (++ticks % REFRESH_TICKS == 0 || map.tile(dimension, pcx, pcz) == null) {
			for (int dx = -REFRESH_RADIUS; dx <= REFRESH_RADIUS; dx++) {
				for (int dz = -REFRESH_RADIUS; dz <= REFRESH_RADIUS; dz++) {
					enqueue(pcx + dx, pcz + dz);
				}
			}
		}

		boolean ceiling = dimension.equals("minecraft:the_nether");

		for (int i = 0; i < CHUNKS_PER_TICK && !queue.isEmpty(); i++) {
			long key = queue.poll();
			queued.remove(key);
			int cx = MapTile.keyX(key);
			int cz = MapTile.keyZ(key);

			if (level.hasChunk(cx, cz)) {
				map.put(dimension, cx, cz, sample(level, cx, cz, ceiling, player.getBlockY()));
			}
		}

		map.saveIfDue(System.currentTimeMillis());
	}

	private MapTile sample(ClientLevel level, int cx, int cz, boolean ceiling, int playerY) {
		int[] colors = new int[MapTile.AREA];
		short[] heights = new short[MapTile.AREA];
		int minY = level.getMinY();

		for (int lz = 0; lz < 16; lz++) {
			for (int lx = 0; lx < 16; lx++) {
				int bx = cx * 16 + lx;
				int bz = cz * 16 + lz;
				int top = ceiling ? caveTop(level, bx, bz, playerY, minY) : level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1;

				if (top < minY) {
					continue;
				}

				int y = top;
				BlockState state = level.getBlockState(pos.set(bx, y, bz));
				MapColor color = state.getMapColor(level, pos);

				// Skip blocks without a map colour (glass, grass tufts…), like the vanilla map does.
				for (int down = 0; down < 4 && color == MapColor.NONE && y > minY; down++) {
					y--;
					state = level.getBlockState(pos.set(bx, y, bz));
					color = state.getMapColor(level, pos);
				}

				if (color == MapColor.NONE) {
					continue;
				}

				MapColor.Brightness brightness;

				if (!state.getFluidState().isEmpty()) {
					int depth = 0;

					while (depth < 12 && y - depth - 1 > minY && !level.getBlockState(pos.set(bx, y - depth - 1, bz)).getFluidState().isEmpty()) {
						depth++;
					}

					brightness = depth < 2 ? MapColor.Brightness.HIGH : depth < 5 ? MapColor.Brightness.NORMAL : MapColor.Brightness.LOW;
				} else {
					int north = ceiling ? y : level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz - 1) - 1;
					brightness = !level.hasChunk(cx, Math.floorDiv(bz - 1, 16)) || north == y ? MapColor.Brightness.NORMAL : north < y ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
				}

				colors[lz * 16 + lx] = 0xFF000000 | color.calculateARGBColor(brightness);
				heights[lz * 16 + lx] = (short) y;
			}
		}

		return new MapTile(colors, heights);
	}

	/** Nether: first floor below the player's height (the bedrock roof would hide everything). */
	private int caveTop(ClientLevel level, int bx, int bz, int playerY, int minY) {
		int start = Math.min(playerY + 2, 120);
		boolean sawAir = false;

		for (int y = start; y > Math.max(minY, start - 48); y--) {
			boolean air = level.getBlockState(pos.set(bx, y, bz)).isAir();

			if (air) {
				sawAir = true;
			} else if (sawAir) {
				return y;
			}
		}

		return minY - 1;
	}
}
