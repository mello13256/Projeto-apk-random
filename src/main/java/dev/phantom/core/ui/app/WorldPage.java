package dev.phantom.core.ui.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.ScrollPane;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.world.Waypoint;
import dev.phantom.core.world.WaypointStore;

/** World Intelligence: waypoints of the current world, with create, hide, delete, export and import. */
final class WorldPage extends Container {
	private final PhantomCore core;
	private final PhantomApp app;
	private final TextField name = new TextField("Waypoint name", 32);
	private int colorIndex;
	private boolean showMap = true;
	private final MapView mapView;

	WorldPage(PhantomCore core, PhantomApp app) {
		this.core = core;
		this.app = app;
		name.onSubmit(text -> create());
		this.mapView = new MapView(core, app::invalidate);
	}

	static Waypoint addHere(PhantomCore core, String name, int color) {
		GameSnapshot g = core.hud().game();
		String label = name == null || name.isBlank() ? "Waypoint " + (core.waypoints().all().size() + 1) : name;
		return core.waypoints().add(label, g.blockX, g.blockY, g.blockZ, g.dimension, color);
	}

	private void create() {
		if (!core.waypoints().isLoaded()) {
			return;
		}

		int color = PhantomTheme.ACCENT_PRESETS.get(colorIndex % PhantomTheme.ACCENT_PRESETS.size());
		Waypoint w = addHere(core, name.text(), color);
		name.setText("");
		colorIndex++;
		core.notifications().info("Waypoint added", w.name() + " at " + w.x() + " " + w.y() + " " + w.z());
		app.invalidate();
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		WaypointStore store = core.waypoints();
		add(new Button("Map", () -> {
			showMap = true;
			app.invalidate();
		}).style(showMap ? Button.Style.PRIMARY : Button.Style.SECONDARY)).bounds(px, py, 44, 14);
		add(new Button("Waypoints", () -> {
			showMap = false;
			app.invalidate();
		}).style(showMap ? Button.Style.SECONDARY : Button.Style.PRIMARY)).bounds(px + 48, py, 60, 14);

		if (showMap) {
			buildMap(px, py + 18, pw, ph - 18);
			return;
		}

		py += 18;
		ph -= 18;
		String world = store.isLoaded() ? store.loadedKey() : "not in a world";
		add(new ProfilesPage.Heading("Waypoints · " + world)).bounds(px, py, pw, 12);

		ScrollPane list = add(new ScrollPane()).bounds(px, py + 16, pw, ph - 40);
		GameSnapshot g = core.hud().game();
		List<Waypoint> all = store.all().stream().sorted(Comparator.comparingDouble(w -> w.distanceTo(g.x, g.y, g.z))).toList();
		int rowY = 0;

		for (Waypoint w : all) {
			String text = w.name() + "   " + w.x() + " " + w.y() + " " + w.z() + "   " + w.dimension().replace("minecraft:", "")
					+ String.format(Locale.ROOT, "   %.0fm", w.distanceTo(g.x, g.y, g.z));
			list.place(new ProfilesPage.Row(text, w.visible() ? "" : "hidden"), 0, rowY, pw - 6, 16);
			list.place(new Button(w.visible() ? "Hide" : "Show", () -> {
				store.update(w.withVisible(!w.visible()));
				app.invalidate();
			}), pw - 96, rowY + 1, 40, 14);
			list.place(new Button("Delete", () -> {
				store.remove(w.id());
				app.invalidate();
			}).style(Button.Style.DANGER), pw - 52, rowY + 1, 42, 14);
			rowY += 18;
		}

		if (all.isEmpty()) {
			list.place(new Label(store.isLoaded() ? "No waypoints in this world yet." : "Join a world to manage its waypoints."), 0, 0, pw, 12);
		}

		int by = py + ph - 18;
		add(name).bounds(px, by, 120, 14);
		add(new Button("Add here", this::create).style(Button.Style.PRIMARY).enabledWhen(store::isLoaded)).bounds(px + 124, by, 54, 14);
		add(new Button("Export", this::export).enabledWhen(store::isLoaded)
				.tooltip("Writes config/phantom/exports/waypoints-<world>.json")).bounds(px + pw - 112, by, 54, 14);
		add(new Button("Import", this::importLatest).enabledWhen(store::isLoaded)
				.tooltip("Adds waypoints from the newest .json in config/phantom/imports/")).bounds(px + pw - 54, by, 54, 14);
	}

	private static final String[] DIMENSIONS = {"minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"};

	private void buildMap(int px, int py, int pw, int ph) {
		add(mapView).bounds(px, py, pw, ph - 18);
		int by = py + ph - 14;
		String dim = mapView.dimension();
		add(new Button(() -> dim.replace("minecraft:", "").replace('_', ' '), () -> {
			int i = java.util.Arrays.asList(DIMENSIONS).indexOf(mapView.dimension());
			mapView.setDimension(DIMENSIONS[(i + 1) % DIMENSIONS.length]);
			app.invalidate();
		}).tooltip("Switch dimension")).bounds(px, by, 80, 14);
		add(new Button("Center on me", () -> {
			mapView.recenter();
			app.invalidate();
		})).bounds(px + 84, by, 70, 14);
		int labelSpace = pw - 180 - 4 - 160;

		if (labelSpace >= 60) {
			add(new Label(core.worldMap().tileCount(mapView.dimension()) + " chunks")).bounds(px + 160, by + 3, labelSpace, 10);
		}
		add(name).bounds(px + pw - 180, by, 120, 14);
		add(new Button("Add here", this::create).style(Button.Style.PRIMARY).enabledWhen(core.waypoints()::isLoaded)).bounds(px + pw - 56, by, 56, 14);
	}

	private void export() {
		Path file = core.configDir().resolve("exports").resolve("waypoints-" + WaypointStore.folderName(core.waypoints().loadedKey()) + ".json");

		try {
			core.waypoints().exportTo(file);
			core.notifications().info("Waypoints exported", file.getFileName().toString());
		} catch (IOException e) {
			core.notifications().warn("Export failed", e.getMessage());
		}
	}

	private void importLatest() {
		Path dir = core.configDir().resolve("imports");

		try {
			Files.createDirectories(dir);
			Path latest;

			try (Stream<Path> files = Files.list(dir)) {
				latest = files.filter(p -> p.toString().endsWith(".json")).max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
			}

			if (latest == null) {
				core.notifications().warn("Nothing to import", "Put an exported waypoints .json in config/phantom/imports/");
				return;
			}

			int added = core.waypoints().importFrom(latest);
			core.notifications().info("Waypoints imported", added + " added from " + latest.getFileName());
			app.invalidate();
		} catch (IOException e) {
			core.notifications().warn("Import failed", e.getMessage());
		}
	}
}
