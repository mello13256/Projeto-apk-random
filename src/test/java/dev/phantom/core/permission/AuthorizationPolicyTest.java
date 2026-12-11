package dev.phantom.core.permission;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.util.Set;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.advantage.AbilityBridge;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.context.GameContext.Environment;
import dev.phantom.modules.advantage.AdvantageModules;
import dev.phantom.modules.advantage.AutoToolModule;
import dev.phantom.modules.advantage.FlightModule;

public class AuthorizationPolicyTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	@Test
	public void singleplayerGrantsDeclaredCapabilitiesMultiplayerDoesNot() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		boolean[] flying = {false};
		core.services().register(AbilityBridge.class, allowed -> {
			flying[0] = allowed;
			return true;
		});
		AutoToolModule autoTool = new AutoToolModule();
		FlightModule flight = new FlightModule();
		core.registerModule(autoTool);
		core.registerModule(flight);
		core.start();

		assertEquals(PermissionState.RESTRICTED, core.modules().permissionState(autoTool));
		core.context().update(new GameContext(Environment.SINGLEPLAYER, "world", "minecraft:overworld", "survival"));
		assertEquals("singleplayer", core.permissions().currentGrant().sourceId());
		assertEquals(Set.of(AdvantageModules.AUTO_TOOL, AdvantageModules.FLIGHT), core.permissions().currentGrant().capabilities());
		assertTrue(core.modules().enable(FlightModule.ID).isEnabledAfterwards());
		assertTrue(flying[0]);

		core.context().update(new GameContext(Environment.MULTIPLAYER, "public.server.net", "minecraft:overworld", "survival"));
		assertTrue(core.permissions().currentGrant().capabilities().isEmpty());
		assertFalse("authorization ended: module disabled", flight.isEnabled());
		assertFalse("flight was removed server-side", flying[0]);
		assertEquals(ModuleManagerResult.RESTRICTED, ModuleManagerResult.of(core.modules().enable(FlightModule.ID)));
	}

	@Test
	public void singleplayerAuthorizationCanBeTurnedOff() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		core.registerModule(new AutoToolModule());
		core.start();
		core.global().singleplayerAuthorization.set(false);
		core.context().update(new GameContext(Environment.SINGLEPLAYER, "world", "", ""));
		assertTrue(core.permissions().currentGrant().capabilities().isEmpty());
	}

	/** Small adapter so the assertion reads clearly. */
	enum ModuleManagerResult {
		RESTRICTED,
		OTHER;

		static ModuleManagerResult of(dev.phantom.core.module.ModuleManager.EnableResult r) {
			return r == dev.phantom.core.module.ModuleManager.EnableResult.RESTRICTED ? RESTRICTED : OTHER;
		}
	}
}
