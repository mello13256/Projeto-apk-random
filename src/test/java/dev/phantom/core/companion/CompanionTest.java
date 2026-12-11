package dev.phantom.core.companion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.google.gson.JsonParser;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.context.GameContext.Environment;
import dev.phantom.modules.advantage.AdvantageModules;
import dev.phantom.modules.advantage.AutoToolModule;

public class CompanionTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	@Test
	public void protocolRoundTripAndRejectsGarbage() {
		var caps = CompanionProtocol.decodeCapabilities(CompanionProtocol.encode(new CompanionProtocol.Capabilities(1, Set.of("a.b", "c.d")))).orElseThrow();
		assertEquals(Set.of("a.b", "c.d"), caps.granted());
		assertEquals("0.2", CompanionProtocol.decodeHello(CompanionProtocol.encode(new CompanionProtocol.Hello(1, "0.2"))).orElseThrow().clientVersion());
		assertTrue(CompanionProtocol.decodeAbility(CompanionProtocol.encode(new CompanionProtocol.AbilityRequest("flight", true))).orElseThrow().enabled());
		assertTrue(CompanionProtocol.decodeCapabilities("{").isEmpty());
		assertTrue(CompanionProtocol.decodeCapabilities("{\"protocol\":1}").isEmpty());
		assertTrue(CompanionProtocol.decodeAbility("[]").isEmpty());
		assertTrue(CompanionProtocol.decodeHello("x".repeat(CompanionProtocol.MAX_LENGTH + 1)).isEmpty());
	}

	@Test
	public void policyRules() {
		List<String> problems = new ArrayList<>();
		CompanionPolicy policy = CompanionPolicy.parse(JsonParser.parseString("""
				{"capabilities": {
				  "phantom.movement.flight": {"allow": "ops"},
				  "phantom.utility.auto_tool": {"allow": "everyone"},
				  "phantom.entities.through_walls": {"allow": ["Meln"]},
				  "phantom.bad": {"allow": 5}
				}}""").getAsJsonObject(), problems);
		assertEquals(1, problems.size());
		assertEquals(Set.of("phantom.utility.auto_tool"), policy.grantedFor("Steve", false));
		assertEquals(Set.of("phantom.utility.auto_tool", "phantom.movement.flight"), policy.grantedFor("Steve", true));
		assertTrue(policy.grantedFor("meln", false).contains("phantom.entities.through_walls"));

		CompanionPolicy reparsed = CompanionPolicy.parse(policy.toJson(), new ArrayList<>());
		assertEquals(policy.grantedFor("Meln", true), reparsed.grantedFor("Meln", true));
		assertTrue(CompanionPolicy.denyAll(List.of("x.y")).grantedFor("op", true).isEmpty());
	}

	@Test
	public void clientAppliesCompanionGrantOnlyForThatServer() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		core.registerModule(new AutoToolModule());
		core.start();
		GameContext a = new GameContext(Environment.MULTIPLAYER, "a.aternos.me", "minecraft:overworld", "survival");
		core.context().update(a);
		assertTrue(core.authorization().applyCompanionGrant(a, Set.of(AdvantageModules.AUTO_TOOL)));
		assertTrue(core.modules().enable("advantage.auto_tool").isEnabledAfterwards());

		core.context().update(new GameContext(Environment.MULTIPLAYER, "a.aternos.me", "minecraft:the_nether", "survival"));
		assertTrue("dimension change keeps the grant", core.modules().find("advantage.auto_tool").orElseThrow().isEnabled());

		core.context().update(new GameContext(Environment.MULTIPLAYER, "b.example.net", "minecraft:overworld", "survival"));
		assertTrue(core.permissions().currentGrant().capabilities().isEmpty());
		assertFalse(core.modules().find("advantage.auto_tool").orElseThrow().isEnabled());
		assertFalse("never applies outside multiplayer", core.authorization().applyCompanionGrant(GameContext.MENU, Set.of("x.y")));
	}
}
