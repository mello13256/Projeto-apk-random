package dev.phantom.core.command;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.RecordingLogger;
import dev.phantom.core.storage.JsonStore;

public class CommandRegistryTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	private CommandRegistry registry() {
		return new CommandRegistry(new JsonStore(temp.getRoot().toPath().resolve("palette.json"), new RecordingLogger()), new RecordingLogger());
	}

	@Test
	public void fuzzyScoring() {
		assertTrue(FuzzyMatcher.score("hud", "HUD Editor") > FuzzyMatcher.score("hud", "Show Undo Dialog"));
		assertEquals(-1, FuzzyMatcher.score("xyz", "HUD Editor"));
		assertTrue(FuzzyMatcher.score("wp", "Add waypoint") > 0);
		assertTrue(FuzzyMatcher.score("perf", "Performance report") > FuzzyMatcher.score("perf", "Open profile picker"));
	}

	@Test
	public void searchRunHistoryAndFavourites() {
		CommandRegistry registry = registry();
		int[] runs = {0};
		registry.register(Command.of("hud.editor", "Open HUD editor", "HUD", () -> runs[0]++));
		registry.register(Command.of("perf.report", "Save performance report", "Performance", () -> runs[0]++));
		registry.register(new Command("wp.add", "Add waypoint here", "World", List.of("marker"), () -> runs[0]++, () -> false));

		assertEquals("hud.editor", registry.search("hud", 10).get(0).command().id());
		assertTrue("unavailable commands are hidden", registry.search("marker", 10).isEmpty());
		assertFalse(registry.execute("wp.add"));

		assertTrue(registry.execute("perf.report"));
		assertEquals(1, runs[0]);
		assertEquals("perf.report", registry.search("", 10).get(0).command().id());

		assertTrue(registry.toggleFavourite("hud.editor"));
		assertEquals("hud.editor", registry.search("", 10).get(0).command().id());

		CommandRegistry reloaded = registry();
		assertTrue(reloaded.isFavourite("hud.editor"));
		assertEquals(List.of("perf.report"), reloaded.history());
		assertFalse(reloaded.toggleFavourite("hud.editor"));
	}

	@Test
	public void failingCommandIsContained() {
		CommandRegistry registry = registry();
		registry.register(Command.of("boom", "Boom", "Test", () -> {
			throw new IllegalStateException("x");
		}));
		assertFalse(registry.execute("boom"));
	}
}
