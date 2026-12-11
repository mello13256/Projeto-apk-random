package dev.phantom.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import dev.phantom.core.inventory.InventoryOverlay;
import dev.phantom.core.inventory.ItemInfo;
import dev.phantom.core.inventory.ItemQuery;
import dev.phantom.core.ui.FakeCanvas;
import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.KeyInput;

public class InventorySearchTest {
	private static final ItemInfo SWORD = new ItemInfo("Espada de Diamante", "minecraft:diamond_sword", 1);
	private static final ItemInfo POTION = new ItemInfo("Poção de Cura", "minecraft:potion", 3);
	private static final ItemInfo OAK_LOG = new ItemInfo("Oak Log", "minecraft:oak_log", 64);
	private static final ItemInfo COG = new ItemInfo("Cogwheel", "create:cogwheel", 12);

	@Test
	public void wordsMatchNameOrIdIgnoringCaseAndAccents() {
		assertTrue(ItemQuery.parse("ESPADA").matches(SWORD));
		assertTrue(ItemQuery.parse("diamond sword").matches(SWORD));
		assertTrue(ItemQuery.parse("pocao").matches(POTION));
		assertFalse(ItemQuery.parse("espada ouro").matches(SWORD));
	}

	@Test
	public void namespaceExclusionAndPhrases() {
		assertTrue(ItemQuery.parse("@create").matches(COG));
		assertFalse(ItemQuery.parse("@create").matches(OAK_LOG));
		assertFalse(ItemQuery.parse("log -oak").matches(OAK_LOG));
		assertTrue(ItemQuery.parse("\"oak log\"").matches(OAK_LOG));
		assertFalse(ItemQuery.parse("\"log oak\"").matches(OAK_LOG));
	}

	@Test
	public void emptyQueryMatchesNothingAndEmptySlotsNeverMatch() {
		assertTrue(ItemQuery.parse("   ").isEmpty());
		assertFalse(ItemQuery.parse("").matches(SWORD));
		assertFalse(ItemQuery.parse("a").matches(null));
		assertTrue(ItemQuery.parse("@").isEmpty());
	}

	private static InventoryOverlay overlay(String query) {
		return new InventoryOverlay(() -> 0xFFA78BFA, query, new InventoryOverlay.Settings() {
			@Override
			public float dimStrength() {
				return 0.6f;
			}

			@Override
			public boolean showTotals() {
				return true;
			}
		});
	}

	@Test
	public void overlayCountsMatchesAndPlacesBarAboveOrBelow() {
		InventoryOverlay o = overlay("log");
		List<InventoryOverlay.SlotView> slots = List.of(
				new InventoryOverlay.SlotView(10, 40, OAK_LOG),
				new InventoryOverlay.SlotView(28, 40, new ItemInfo("Spruce Log", "minecraft:spruce_log", 5)),
				new InventoryOverlay.SlotView(46, 40, SWORD),
				new InventoryOverlay.SlotView(64, 40, null));
		o.layout(0, 30, 176, 166, 240);
		o.render(new FakeCanvas(320, 240), slots, 0, 0, 0);
		assertEquals(2, o.matchedStacks());
		assertEquals(69, o.matchedItems());

		// No room above the container: the bar goes below it and still receives clicks.
		o.layout(0, 5, 176, 166, 240);
		assertTrue(o.mouseClicked(20, 5 + 166 + 3 + 4, 0));
		assertTrue(o.focused());
	}

	@Test
	public void focusedBarSwallowsKeysSoTypingDoesNotCloseTheInventory() {
		InventoryOverlay o = overlay("");
		o.layout(0, 40, 176, 166, 240);
		assertFalse("unfocused bar must let keys through", o.keyPressed(KeyInput.of(Key.OTHER)));
		assertFalse(o.charTyped("e"));

		assertTrue(o.mouseClicked(10, 40 - 3 - 7, 0));
		assertTrue(o.charTyped("e"));
		assertTrue(o.keyPressed(KeyInput.of(Key.OTHER)));
		assertEquals("e", o.text());

		assertFalse("ESC unfocuses and still closes the screen", o.keyPressed(KeyInput.of(Key.ESCAPE)));
		assertFalse(o.focused());

		// Clicking a slot unfocuses the bar and lets the click through to the container.
		o.mouseClicked(10, 40, 0);
		assertTrue(o.mouseClicked(10, 26, 1));
		assertEquals("right click clears", "", o.text());
		assertFalse(o.mouseClicked(100, 100, 0));
		assertFalse(o.focused());
	}

	@Test
	public void tooltipDetailsAreSearchable() {
		ItemInfo book = new ItemInfo("Enchanted Book", "minecraft:enchanted_book", 1, "Sharpness V");
		assertTrue(ItemQuery.parse("sharpness").matches(book));
		assertFalse(ItemQuery.parse("sharpness").matches(SWORD));
	}

	@Test
	public void sortPlannerConvergesToGroupedOrder() {
		java.util.List<dev.phantom.core.inventory.SortPlanner.Content> slots = new java.util.ArrayList<>();
		String[] ids = {"", "minecraft:stone", "minecraft:dirt", "", "minecraft:stone", "minecraft:apple", "minecraft:dirt", ""};
		int[] counts = {0, 10, 64, 0, 64, 3, 5, 0};

		for (int i = 0; i < ids.length; i++) {
			slots.add(new dev.phantom.core.inventory.SortPlanner.Content(ids[i], counts[i]));
		}

		int moves = 0;
		dev.phantom.core.inventory.SortPlanner.Swap swap;

		while ((swap = dev.phantom.core.inventory.SortPlanner.next(slots)) != null) {
			slots = dev.phantom.core.inventory.SortPlanner.apply(slots, swap);
			assertTrue("bounded number of swaps", ++moves <= ids.length);
		}

		assertEquals("minecraft:apple", slots.get(0).id());
		assertEquals("minecraft:dirt", slots.get(1).id());
		assertEquals(64, slots.get(1).count());
		assertEquals("minecraft:stone", slots.get(3).id());
		assertEquals(64, slots.get(3).count());
		assertTrue(slots.get(5).empty() && slots.get(7).empty());
	}
}
