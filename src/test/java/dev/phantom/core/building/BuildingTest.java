package dev.phantom.core.building;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.phantom.modules.building.BuildingSuiteModule;

public class BuildingTest {
	@Test
	public void selectionIsInclusiveInAnyCornerOrder() {
		Selection s = new Selection(10, 70, -5, 1, 64, 4);
		assertEquals(10, s.sizeX());
		assertEquals(7, s.sizeY());
		assertEquals(10, s.sizeZ());
		assertEquals(700, s.volume());
		assertTrue(s.contains(1, 64, -5));
		assertFalse(s.contains(0, 64, -5));
		assertEquals(Math.sqrt(81 + 36 + 81), s.distance(), 1e-9);
	}

	@Test
	public void tallySortsAndFormatsStacks() {
		BlockTally t = new BlockTally();

		for (int i = 0; i < 130; i++) {
			t.add("minecraft:stone");
		}

		t.add("minecraft:glass");
		assertEquals("minecraft:stone", t.sorted().get(0).block());
		assertEquals(131, t.total());
		assertEquals("2 stacks + 2", BlockTally.stacks(130));
		assertEquals("1 stack", BlockTally.stacks(64));
		assertEquals("5", BlockTally.stacks(5));
	}

	@Test
	public void moduleSelectionWithOneCornerIsOneBlock() {
		BuildingSuiteModule m = new BuildingSuiteModule();
		assertNull(m.selection());
		m.setCorner(2, 3, 4, 5);
		assertEquals(1, m.selection().volume());
		m.setCorner(1, 0, 4, 5);
		assertEquals(4, m.selection().volume());
		m.clear();
		assertNull(m.selection());
	}
}
