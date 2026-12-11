package dev.phantom.core.world;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.time.Clock;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.context.GameContext.Environment;

public class WaypointStoreTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	private PhantomCore boot() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		core.start();
		return core;
	}

	private static GameContext mp(String server) {
		return new GameContext(Environment.MULTIPLAYER, server, "minecraft:overworld", "survival");
	}

	@Test
	public void perWorldPersistence() {
		PhantomCore core = boot();
		assertFalse(core.waypoints().isLoaded());
		core.context().update(mp("a.example.net"));
		core.waypoints().add("Base", 10, 64, -20, "minecraft:overworld", 0xFF00FF00);
		core.context().update(mp("b.example.net"));
		assertTrue("other server has its own list", core.waypoints().all().isEmpty());
		core.context().update(GameContext.MENU);
		assertFalse(core.waypoints().isLoaded());

		PhantomCore again = boot();
		again.context().update(mp("A.Example.net"));
		assertEquals(1, again.waypoints().all().size());
		Waypoint base = again.waypoints().all().get(0);
		assertEquals("Base", base.name());
		assertEquals(0xFF00FF00, base.color());
	}

	@Test
	public void nearestFiltersDimensionAndVisibility() {
		PhantomCore core = boot();
		core.context().update(mp("x"));
		WaypointStore store = core.waypoints();
		Waypoint far = store.add("Far", 1000, 64, 0, "minecraft:overworld", 1);
		store.add("Near", 10, 64, 0, "minecraft:overworld", 1);
		store.add("Nether", 0, 64, 0, "minecraft:the_nether", 1);
		Waypoint hidden = store.add("Hidden", 1, 64, 0, "minecraft:overworld", 1);
		store.update(hidden.withVisible(false));

		var list = store.nearest("minecraft:overworld", 0, 64, 0, 5);
		assertEquals(2, list.size());
		assertEquals("Near", list.get(0).name());
		assertEquals(far.id(), list.get(1).id());
		assertTrue(store.remove(far.id()));
		assertEquals(1, store.nearest("minecraft:overworld", 0, 64, 0, 5).size());
	}

	@Test
	public void exportImportSkipsDuplicates() throws Exception {
		PhantomCore core = boot();
		core.context().update(mp("x"));
		core.waypoints().add("A", 1, 2, 3, "d", 1);
		Path file = temp.getRoot().toPath().resolve("wp.json");
		core.waypoints().exportTo(file);
		assertEquals(0, core.waypoints().importFrom(file));
		core.context().update(mp("y"));
		assertEquals(1, core.waypoints().importFrom(file));
		assertEquals("A", core.waypoints().all().get(0).name());
	}

	@Test
	public void directionMath() {
		Waypoint north = new Waypoint("id", "n", 0, 64, -100, "", 0, true);
		// Facing north (yaw 180): target straight ahead.
		assertEquals(0, north.relativeAngle(0.5, 0.5, 180f), 1.0);
		assertEquals("↑", Waypoint.arrow(north.relativeAngle(0.5, 0.5, 180f)));
		// Facing south (yaw 0): target behind.
		assertEquals(180, Math.abs(north.relativeAngle(0.5, 0.5, 0f)), 1.0);
		// Facing east (yaw -90): north is to the left.
		assertEquals(-90, north.relativeAngle(0.5, 0.5, -90f), 1.0);
		assertEquals("←", Waypoint.arrow(-90));
		assertEquals("sp_my_world", WaypointStore.folderName("sp/My World"));
	}
}
