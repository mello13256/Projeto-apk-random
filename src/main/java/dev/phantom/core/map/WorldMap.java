package dev.phantom.core.map;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.context.ContextChangedEvent;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.world.WaypointStore;

/**
 * Explored terrain of the current world, per dimension, kept in memory and saved under
 * {@code config/phantom/worlds/<world>/map/<dimension>.phmap} (gzip). Only chunks the client actually
 * received are ever stored: nothing is guessed or fetched.
 */
public final class WorldMap {
	public static final int MAX_TILES_PER_DIMENSION = 24_576;
	private static final int MAGIC = 0x50484D31; // "PHM1"

	private final Path worldsDir;
	private final PhantomLogger logger;
	private final Map<String, Map<Long, MapTile>> dimensions = new java.util.concurrent.ConcurrentHashMap<>();
	private final Map<String, Boolean> dirty = new HashMap<>();
	private final ExecutorService saver = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "PHANTOM map saver");
		t.setDaemon(true);
		return t;
	});
	private volatile String worldKey = "";
	private volatile long revision;
	private long lastSave;

	public WorldMap(Path worldsDir, EventBus events, PhantomLogger logger) {
		this.worldsDir = worldsDir;
		this.logger = logger;
		events.subscribe(ContextChangedEvent.class, e -> {
			if (e.worldChanged()) {
				switchWorld(e.current());
			}
		});
	}

	public synchronized void switchWorld(GameContext ctx) {
		saveAll();
		dimensions.clear();
		dirty.clear();
		worldKey = ctx.inWorld() ? ctx.storageKey() : "";
		revision++;
	}

	/** Increases every time a tile changes; renderers use it to know when to rebuild. */
	public long revision() {
		return revision;
	}

	public boolean active() {
		return !worldKey.isEmpty();
	}

	public synchronized void put(String dimension, int cx, int cz, MapTile tile) {
		if (worldKey.isEmpty()) {
			return;
		}

		Map<Long, MapTile> tiles = tiles(dimension);
		MapTile previous = tiles.get(MapTile.key(cx, cz));

		// Re-sampling an unchanged chunk must not invalidate every map view.
		if (previous != null && java.util.Arrays.equals(previous.colors(), tile.colors()) && java.util.Arrays.equals(previous.heights(), tile.heights())) {
			return;
		}

		if (tiles.size() >= MAX_TILES_PER_DIMENSION && !tiles.containsKey(MapTile.key(cx, cz))) {
			evictFarthest(tiles, cx, cz);
		}

		tiles.put(MapTile.key(cx, cz), tile);
		dirty.put(dimension, true);
		revision++;
	}

	private static void evictFarthest(Map<Long, MapTile> tiles, int cx, int cz) {
		long worst = 0;
		long worstDist = -1;

		for (long key : tiles.keySet()) {
			long dx = MapTile.keyX(key) - (long) cx;
			long dz = MapTile.keyZ(key) - (long) cz;
			long d = dx * dx + dz * dz;

			if (d > worstDist) {
				worstDist = d;
				worst = key;
			}
		}

		tiles.remove(worst);
	}

	/** Lock-free read (tiles are immutable and the maps concurrent), so renderers never wait for the sampler. */
	public MapTile tile(String dimension, int cx, int cz) {
		return tiles(dimension).get(MapTile.key(cx, cz));
	}

	public int tileCount(String dimension) {
		return tiles(dimension).size();
	}

	/** Colour of a block column, 0 when unexplored. */
	public int color(String dimension, int bx, int bz) {
		MapTile t = tiles(dimension).get(MapTile.key(Math.floorDiv(bx, 16), Math.floorDiv(bz, 16)));
		return t == null ? 0 : t.color(Math.floorMod(bx, 16), Math.floorMod(bz, 16));
	}

	/** Surface height of a block column, or {@code fallback} when unexplored. */
	public int height(String dimension, int bx, int bz, int fallback) {
		MapTile t = tiles(dimension).get(MapTile.key(Math.floorDiv(bx, 16), Math.floorDiv(bz, 16)));
		return t == null || t.color(Math.floorMod(bx, 16), Math.floorMod(bz, 16)) == 0 ? fallback : t.height(Math.floorMod(bx, 16), Math.floorMod(bz, 16));
	}

	private Map<Long, MapTile> tiles(String dimension) {
		return dimensions.computeIfAbsent(dimension, this::load);
	}

	private Path file(String dimension) {
		return worldsDir.resolve(WaypointStore.folderName(worldKey)).resolve("map").resolve(WaypointStore.folderName(dimension) + ".phmap");
	}

	private Map<Long, MapTile> load(String dimension) {
		Map<Long, MapTile> tiles = new java.util.concurrent.ConcurrentHashMap<>();

		if (worldKey.isEmpty()) {
			return tiles;
		}

		Path file = file(dimension);

		if (!Files.isRegularFile(file)) {
			return tiles;
		}

		try (InputStream raw = Files.newInputStream(file)) {
			read(raw, tiles);
		} catch (IOException | RuntimeException e) {
			logger.warn("Map " + file.getFileName() + " is unreadable and will be rebuilt as you explore: " + e.getMessage());
			tiles.clear();
		}

		return tiles;
	}

	static void read(InputStream raw, Map<Long, MapTile> into) throws IOException {
		try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw)))) {
			if (in.readInt() != MAGIC) {
				throw new IOException("not a PHANTOM map file");
			}

			int count = in.readInt();

			if (count < 0 || count > MAX_TILES_PER_DIMENSION) {
				throw new IOException("bad tile count " + count);
			}

			for (int i = 0; i < count; i++) {
				long key = in.readLong();
				int[] colors = new int[MapTile.AREA];
				short[] heights = new short[MapTile.AREA];

				for (int j = 0; j < MapTile.AREA; j++) {
					colors[j] = in.readInt();
				}

				for (int j = 0; j < MapTile.AREA; j++) {
					heights[j] = in.readShort();
				}

				into.put(key, new MapTile(colors, heights));
			}
		}
	}

	static void write(OutputStream raw, Map<Long, MapTile> tiles) throws IOException {
		try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(raw)))) {
			out.writeInt(MAGIC);
			out.writeInt(tiles.size());

			for (Map.Entry<Long, MapTile> e : tiles.entrySet()) {
				out.writeLong(e.getKey());

				for (int c : e.getValue().colors()) {
					out.writeInt(c);
				}

				for (short h : e.getValue().heights()) {
					out.writeShort(h);
				}
			}
		}
	}

	/** Saves everything and waits (bounded) for the writes; used on shutdown. */
	public void close() {
		saveAll();
		saver.shutdown();

		try {
			if (!saver.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS)) {
				logger.warn("Map save still running at shutdown");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/** Saves changed dimensions at most once a minute; called from the client tick. */
	public synchronized void saveIfDue(long nowMillis) {
		if (nowMillis - lastSave >= 60_000) {
			lastSave = nowMillis;
			saveAll();
		}
	}

	/** Writes every changed dimension on the background saver thread (tiles are immutable, so a shallow copy is a consistent snapshot). */
	public synchronized void saveAll() {
		if (worldKey.isEmpty()) {
			return;
		}

		for (Map.Entry<String, Map<Long, MapTile>> e : dimensions.entrySet()) {
			if (!Boolean.TRUE.equals(dirty.get(e.getKey()))) {
				continue;
			}

			dirty.put(e.getKey(), false);
			Path file = file(e.getKey());
			Map<Long, MapTile> snapshot = new HashMap<>(e.getValue());
			saver.execute(() -> {
				try {
					Files.createDirectories(file.getParent());
					Path tmp = file.resolveSibling(file.getFileName() + ".tmp");

					try (OutputStream out = Files.newOutputStream(tmp)) {
						write(out, snapshot);
					}

					Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
				} catch (IOException ex) {
					logger.warn("Could not save map " + file + ": " + ex.getMessage());
				}
			});
		}
	}
}
