package dev.phantom.core.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.context.GameContext.Environment;
import dev.phantom.modules.hud.HudEssentialsModule;

public class ProfileManagerTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	private PhantomCore core;
	private HudEssentialsModule hud;

	private void boot() {
		core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		hud = new HudEssentialsModule();
		core.registerModule(hud);
		core.start();
	}

	@Test
	public void globMatching() {
		ProfileRule rule = new ProfileRule(Environment.MULTIPLAYER, "*.aternos.me", null, "smp");
		assertTrue(rule.matches(new GameContext(Environment.MULTIPLAYER, "PipiKakaLand-rUvq.aternos.me", "", "")));
		assertFalse(rule.matches(new GameContext(Environment.MULTIPLAYER, "aternos.me.evil.com", "", "")));
		assertFalse(rule.matches(new GameContext(Environment.SINGLEPLAYER, "x.aternos.me", "", "")));
		assertFalse("rules never match the menu", new ProfileRule(null, null, null, "any").matches(GameContext.MENU));
		assertTrue(new ProfileRule(null, null, "creative", "build").matches(new GameContext(Environment.SINGLEPLAYER, "w", "", "creative")));
	}

	@Test
	public void switchingSnapshotsAndRestoresState() {
		boot();
		hud.corner.set(HudEssentialsModule.Corner.TOP_RIGHT);
		assertTrue(core.profiles().switchTo("building"));

		// New profile starts as a copy; change it.
		assertEquals(HudEssentialsModule.Corner.TOP_RIGHT, hud.corner.get());
		hud.corner.set(HudEssentialsModule.Corner.BOTTOM_LEFT);
		core.modules().disable(HudEssentialsModule.ID);

		assertTrue(core.profiles().switchTo(ProfileManager.DEFAULT));
		assertEquals(HudEssentialsModule.Corner.TOP_RIGHT, hud.corner.get());
		assertTrue(hud.isEnabled());

		assertTrue(core.profiles().switchTo("building"));
		assertEquals(HudEssentialsModule.Corner.BOTTOM_LEFT, hud.corner.get());
		assertFalse(hud.isEnabled());
		assertTrue(core.profiles().profiles().containsAll(List.of("default", "building")));
	}

	@Test
	public void contextChangeAppliesRules() {
		boot();
		List<ProfileChangedEvent> events = new ArrayList<>();
		core.events().subscribe(ProfileChangedEvent.class, events::add);
		core.profiles().addRule(new ProfileRule(Environment.MULTIPLAYER, "*.aternos.me", null, "private-smp"));

		core.context().update(new GameContext(Environment.MULTIPLAYER, "abc.aternos.me", "minecraft:overworld", "survival"));
		assertEquals("private-smp", core.profiles().active());
		assertTrue(events.get(0).automatic());

		// Dimension change in the same world does not re-resolve.
		core.context().update(new GameContext(Environment.MULTIPLAYER, "abc.aternos.me", "minecraft:the_nether", "survival"));
		assertEquals(1, events.size());

		core.context().update(new GameContext(Environment.SINGLEPLAYER, "my world", "minecraft:overworld", "creative"));
		assertEquals(ProfileManager.DEFAULT, core.profiles().active());
	}

	@Test
	public void rulesAndActiveProfilePersist() {
		boot();
		core.profiles().addRule(new ProfileRule(null, null, "creative", "build"));
		core.profiles().switchTo("build");
		core.shutdown();

		boot();
		assertEquals("build", core.profiles().active());
		assertEquals(1, core.profiles().rules().size());
		assertEquals("creative", core.profiles().rules().get(0).gameMode());
	}

	@Test
	public void cannotDeleteActiveOrDefault() throws Exception {
		boot();
		core.profiles().switchTo("temp");
		assertFalse(core.profiles().delete("temp"));
		assertFalse(core.profiles().delete(ProfileManager.DEFAULT));
		core.profiles().switchTo(ProfileManager.DEFAULT);
		assertTrue(core.profiles().delete("temp"));
		assertFalse(Files.exists(temp.getRoot().toPath().resolve("profiles").resolve("temp.json")));
	}

	@Test
	public void idSanitising() {
		assertEquals("private-smp", ProfileManager.toId("  Private SMP! "));
		assertFalse(ProfileManager.isValidId("Bad Id"));
		assertTrue(ProfileManager.isValidId(Path.of("x").toString()));
	}
}
