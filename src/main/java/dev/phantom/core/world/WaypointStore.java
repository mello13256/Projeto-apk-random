package dev.phantom.core.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.context.ContextChangedEvent;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.storage.AtomicFiles;
import dev.phantom.core.storage.JsonStore;
import dev.phantom.core.ui.PhantomTheme;

/**
 * Waypoints of the current world, stored per world/server under
 * {@code config/phantom/worlds/<world key>/waypoints.json}. Loads automatically on world change.
 */
public final class WaypointStore {
	private final Path worldsDir;
	private final PhantomLogger logger;
	private final List<Waypoint> waypoints = new ArrayList<>();
	private JsonStore store;
	private String loadedKey = "";

	public WaypointStore(Path worldsDir, EventBus events, PhantomLogger logger) {
		this.worldsDir = worldsDir;
		this.logger = logger;
		events.subscribe(ContextChangedEvent.class, e -> {
			if (e.worldChanged()) {
				load(e.current());
			}
		});
	}

	/** Folder name for a world key: lower-case, only safe characters, never empty. */
	public static String folderName(String storageKey) {
		String safe = storageKey.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_");
		return safe.isEmpty() ? "_" : safe;
	}

	public synchronized void load(GameContext ctx) {
		waypoints.clear();
		loadedKey = ctx.inWorld() ? ctx.storageKey() : "";

		if (loadedKey.isEmpty()) {
			store = null;
			return;
		}

		store = new JsonStore(worldsDir.resolve(folderName(loadedKey)).resolve("waypoints.json"), logger);
		JsonObject root = store.read();

		if (root.has("waypoints") && root.get("waypoints").isJsonArray()) {
			waypoints.addAll(parse(root.getAsJsonArray("waypoints")));
		}
	}

	private List<Waypoint> parse(JsonArray array) {
		List<Waypoint> parsed = new ArrayList<>();

		for (JsonElement element : array) {
			if (!element.isJsonObject()) {
				continue;
			}

			JsonObject o = element.getAsJsonObject();

			try {
				parsed.add(new Waypoint(
						o.has("id") ? o.get("id").getAsString() : UUID.randomUUID().toString(),
						o.get("name").getAsString(),
						o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("z").getAsInt(),
						o.has("dimension") ? o.get("dimension").getAsString() : "",
						o.has("color") ? (int) Long.parseLong(o.get("color").getAsString().replace("#", ""), 16) | 0xFF000000 : PhantomTheme.SECONDARY,
						!o.has("visible") || o.get("visible").getAsBoolean()));
			} catch (RuntimeException e) {
				logger.warn("Skipping invalid waypoint entry: " + e.getMessage());
			}
		}

		return parsed;
	}

	private JsonArray serialize() {
		JsonArray array = new JsonArray();

		for (Waypoint w : waypoints) {
			JsonObject o = new JsonObject();
			o.addProperty("id", w.id());
			o.addProperty("name", w.name());
			o.addProperty("x", w.x());
			o.addProperty("y", w.y());
			o.addProperty("z", w.z());
			o.addProperty("dimension", w.dimension());
			o.addProperty("color", String.format(Locale.ROOT, "#%06X", w.color() & 0xFFFFFF));
			o.addProperty("visible", w.visible());
			array.add(o);
		}

		return array;
	}

	private void persist() {
		if (store != null) {
			JsonObject root = new JsonObject();
			root.add("waypoints", serialize());
			store.write(root);
		}
	}

	public synchronized boolean isLoaded() {
		return store != null;
	}

	public synchronized List<Waypoint> all() {
		return List.copyOf(waypoints);
	}

	public synchronized Waypoint add(String name, int x, int y, int z, String dimension, int color) {
		if (store == null) {
			throw new IllegalStateException("No world loaded");
		}

		Waypoint waypoint = new Waypoint(UUID.randomUUID().toString(), name, x, y, z, dimension, color, true);
		waypoints.add(waypoint);
		persist();
		return waypoint;
	}

	public synchronized boolean update(Waypoint changed) {
		for (int i = 0; i < waypoints.size(); i++) {
			if (waypoints.get(i).id().equals(changed.id())) {
				waypoints.set(i, changed);
				persist();
				return true;
			}
		}

		return false;
	}

	public synchronized boolean remove(String id) {
		boolean removed = waypoints.removeIf(w -> w.id().equals(id));

		if (removed) {
			persist();
		}

		return removed;
	}

	public synchronized Optional<Waypoint> find(String id) {
		return waypoints.stream().filter(w -> w.id().equals(id)).findFirst();
	}

	/** Visible waypoints in a dimension, nearest first. */
	public synchronized List<Waypoint> nearest(String dimension, double px, double py, double pz, int limit) {
		return waypoints.stream()
				.filter(w -> w.visible() && (w.dimension().isEmpty() || w.dimension().equals(dimension)))
				.sorted((a, b) -> Double.compare(a.distanceTo(px, py, pz), b.distanceTo(px, py, pz)))
				.limit(limit)
				.toList();
	}

	public synchronized void exportTo(Path file) throws IOException {
		JsonObject root = new JsonObject();
		root.addProperty("world", loadedKey);
		root.add("waypoints", serialize());
		AtomicFiles.write(file, root.toString());
	}

	/** Adds waypoints from an exported file (new ids, duplicates by name+position skipped). Returns how many were added. */
	public synchronized int importFrom(Path file) throws IOException {
		if (store == null) {
			throw new IllegalStateException("No world loaded");
		}

		JsonElement element;

		try {
			element = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
		} catch (JsonParseException e) {
			throw new IOException("Not a waypoint export: " + e.getMessage(), e);
		}

		if (!element.isJsonObject() || !element.getAsJsonObject().has("waypoints")) {
			throw new IOException("Not a waypoint export");
		}

		int added = 0;

		for (Waypoint w : parse(element.getAsJsonObject().getAsJsonArray("waypoints"))) {
			boolean duplicate = waypoints.stream().anyMatch(e -> e.name().equals(w.name()) && e.x() == w.x() && e.y() == w.y() && e.z() == w.z() && e.dimension().equals(w.dimension()));

			if (!duplicate) {
				waypoints.add(new Waypoint(UUID.randomUUID().toString(), w.name(), w.x(), w.y(), w.z(), w.dimension(), w.color(), w.visible()));
				added++;
			}
		}

		persist();
		return added;
	}

	public String loadedKey() {
		return loadedKey;
	}
}
