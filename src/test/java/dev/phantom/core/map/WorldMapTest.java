package dev.phantom.core.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.event.EventBus;

public class WorldMapTest {
	static MapTile solid(int color, int height) {
		int[] c = new int[MapTile.AREA];
		short[] h = new short[MapTile.AREA];
		Arrays.fill(c, color);
		Arrays.fill(h, (short) height);
		return new MapTile(c, h);
	}

	static WorldMap map(Path dir) {
		WorldMap map = new WorldMap(dir, new EventBus(PhantomLogger.NOOP), PhantomLogger.NOOP);
		map.switchWorld(new GameContext(GameContext.Environment.SINGLEPLAYER, "World", "minecraft:overworld", "survival"));
		return map;
	}

	@Test
	public void lookupsWorkWithNegativeCoordinates() throws Exception {
		WorldMap map = map(Files.createTempDirectory("map"));
		map.put("minecraft:overworld", -1, -1, solid(0xFF112233, 70));
		assertEquals(0xFF112233, map.color("minecraft:overworld", -1, -16));
		assertEquals(0, map.color("minecraft:overworld", 0, 0));
		assertEquals(70, map.height("minecraft:overworld", -5, -5, 0));
		assertEquals(42, map.height("minecraft:overworld", 3, 3, 42));
	}

	@Test
	public void fileFormatRoundTrips() throws Exception {
		Map<Long, MapTile> tiles = new HashMap<>();
		tiles.put(MapTile.key(-3, 7), solid(0xFF445566, -12));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		WorldMap.write(out, tiles);
		Map<Long, MapTile> back = new HashMap<>();
		WorldMap.read(new ByteArrayInputStream(out.toByteArray()), back);
		MapTile t = back.get(MapTile.key(-3, 7));
		assertNotNull(t);
		assertEquals(0xFF445566, t.color(15, 15));
		assertEquals(-12, t.height(0, 0));
	}

	@Test
	public void savesAndReloadsPerWorld() throws Exception {
		Path dir = Files.createTempDirectory("map");
		WorldMap map = map(dir);
		map.put("minecraft:the_nether", 2, 2, solid(0xFF800000, 40));
		map.close();

		WorldMap reopened = map(dir);
		assertEquals(0xFF800000, reopened.color("minecraft:the_nether", 40, 40));
		assertEquals(1, reopened.tileCount("minecraft:the_nether"));
	}

	@Test
	public void rasterPaintsExploredPixelsOnly() throws Exception {
		WorldMap map = map(Files.createTempDirectory("map"));
		map.put("d", 0, 0, solid(0xFF00FF00, 64));
		MapRaster raster = new MapRaster();
		assertTrue(raster.update(map, new MapRaster.View("d", 8, 8, 1, 32, 32, 1, 0, false)));
		assertEquals("only the 16x16 explored chunk is painted", 256, raster.painted());
		assertEquals(0xFF00FF00, raster.pixel(8, 8));
		assertEquals(0, raster.pixel(0, 0));
		assertTrue("unchanged view and map does not rebuild", !raster.update(map, new MapRaster.View("d", 8, 8, 1, 32, 32, 1, 0, false)));
		raster.update(map, new MapRaster.View("d", 8, 8, 1, 16, 16, 1, 0, true));
		assertTrue("round view clips corners", raster.painted() < 256 && raster.pixel(0, 0) == 0);
	}
}
