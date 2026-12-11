package dev.phantom.core.automation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.automation.Workflow.Step;
import dev.phantom.core.automation.Workflow.Trigger;
import dev.phantom.core.command.Command;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.context.GameContext.Environment;
import dev.phantom.modules.advantage.FlightModule;
import dev.phantom.modules.hud.HudEssentialsModule;

public class AutomationEngineTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	private PhantomCore boot() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		core.registerModule(new HudEssentialsModule());
		core.registerModule(new FlightModule());
		core.start();
		return core;
	}

	@Test
	public void specExampleSwitchesProfileInCreative() {
		PhantomCore core = boot();
		assertTrue(core.automation().save(AutomationEngine.creativeBuildingTemplate()).isEmpty());
		core.context().update(new GameContext(Environment.SINGLEPLAYER, "w", "minecraft:overworld", "survival"));
		assertEquals("default", core.profiles().active());
		core.context().update(new GameContext(Environment.SINGLEPLAYER, "w", "minecraft:overworld", "creative"));
		assertEquals("building", core.profiles().active());
		assertTrue(core.automation().log().get(0).ok());
	}

	@Test
	public void validationRejectsBadWorkflows() {
		PhantomCore core = boot();
		Workflow bad = new Workflow("x", "x", true, Trigger.MANUAL, List.of(new Step("NOPE", "", "")),
				List.of(new Step("ENABLE_MODULE", "missing.module", ""), new Step("RUN_COMMAND", "workflow.run.x", "")));
		List<String> problems = core.automation().save(bad);
		assertEquals(3, problems.size());
		assertTrue(core.automation().workflows().isEmpty());
		assertFalse(core.automation().save(new Workflow("y", "y", true, Trigger.MANUAL, List.of(), List.of())).isEmpty());
	}

	@Test
	public void moduleActionsRespectPermissions() {
		PhantomCore core = boot();
		core.context().update(new GameContext(Environment.MULTIPLAYER, "public.net", "minecraft:overworld", "survival"));
		Workflow fly = new Workflow("f", "fly", true, Trigger.MANUAL, List.of(), List.of(new Step("ENABLE_MODULE", FlightModule.ID, "")));
		core.automation().save(fly);
		core.automation().run(fly, "test");
		assertFalse("automation cannot bypass authorization", core.modules().find(FlightModule.ID).orElseThrow().isEnabled());
		assertTrue(core.automation().log().get(0).message().contains("RESTRICTED"));
	}

	@Test
	public void conditionsVariablesCommandsAndPersistence() {
		PhantomCore core = boot();
		int[] ran = {0};
		core.commands().register(Command.of("test.cmd", "Test", "Test", () -> ran[0]++));
		Workflow setVar = new Workflow("a", "set", true, Trigger.MANUAL, List.of(), List.of(new Step("SET_VARIABLE", "mode", "pvp")));
		Workflow useVar = new Workflow("b", "use", true, Trigger.MANUAL, List.of(new Step("VARIABLE_EQUALS", "mode", "pvp")),
				List.of(new Step("RUN_COMMAND", "test.cmd", ""), new Step("DISABLE_MODULE", HudEssentialsModule.ID, "")));
		core.automation().save(setVar);
		core.automation().save(useVar);
		assertFalse(core.automation().run(useVar, "t"));
		core.automation().run(setVar, "t");
		assertTrue(core.automation().run(useVar, "t"));
		assertEquals(1, ran[0]);
		assertFalse(core.modules().find(HudEssentialsModule.ID).orElseThrow().isEnabled());

		PhantomCore again = boot();
		assertEquals(2, again.automation().workflows().size());
	}
}
