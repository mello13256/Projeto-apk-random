package dev.phantom.core.module;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.Test;

import dev.phantom.core.RecordingLogger;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.module.ModuleManager.Availability;
import dev.phantom.core.module.ModuleManager.EnableResult;
import dev.phantom.core.permission.CapabilityGrant;
import dev.phantom.core.permission.CapabilityRequirement;
import dev.phantom.core.permission.PermissionManager;
import dev.phantom.core.service.ServiceRegistry;

public class ModuleManagerTest {
	private final RecordingLogger logger = new RecordingLogger();
	private final EventBus bus = new EventBus(logger);
	private final PermissionManager permissions = new PermissionManager(bus);
	private final ModuleManager manager = new ModuleManager(bus, new ServiceRegistry(), permissions, logger);

	@Test
	public void duplicateIdsAreRejected() {
		manager.register(new TestModule("a"));
		assertThrows(IllegalArgumentException.class, () -> manager.register(new TestModule("a")));
	}

	@Test
	public void registrationAfterInitializationIsRejected() {
		manager.initializeAll();
		assertThrows(IllegalStateException.class, () -> manager.register(new TestModule("late")));
	}

	@Test
	public void initializesDependenciesFirst() {
		List<String> order = new ArrayList<>();
		TestModule top = new TestModule("top", "mid") {
			@Override
			protected void onInitialize() {
				order.add("top");
			}
		};
		TestModule mid = new TestModule("mid", "base") {
			@Override
			protected void onInitialize() {
				order.add("mid");
			}
		};
		TestModule base = new TestModule("base") {
			@Override
			protected void onInitialize() {
				order.add("base");
			}
		};
		manager.register(top);
		manager.register(mid);
		manager.register(base);
		manager.initializeAll();

		assertEquals(List.of("base", "mid", "top"), order);
	}

	@Test
	public void missingDependencyMakesModuleUnavailableWithoutCrashing() {
		manager.register(new TestModule("orphan", "ghost"));
		manager.register(new TestModule("fine"));
		manager.initializeAll();

		assertEquals(Availability.UNAVAILABLE, manager.availability("orphan"));
		assertTrue(manager.unavailableReason("orphan").orElseThrow().contains("ghost"));
		assertTrue(manager.isReady("fine"));
		assertEquals(EnableResult.UNAVAILABLE, manager.enable("orphan"));
	}

	@Test
	public void dependencyCyclesAreDetected() {
		manager.register(new TestModule("a", "b"));
		manager.register(new TestModule("b", "c"));
		manager.register(new TestModule("c", "a"));
		manager.register(new TestModule("d", "a"));
		manager.register(new TestModule("free"));
		manager.initializeAll();

		for (String id : List.of("a", "b", "c", "d")) {
			assertEquals(id, Availability.UNAVAILABLE, manager.availability(id));
		}

		assertTrue(manager.unavailableReason("a").orElseThrow().contains("cycle"));
		assertTrue(manager.isReady("free"));
	}

	@Test
	public void failingInitializerMarksModuleAndDependentsUnavailable() {
		TestModule broken = new TestModule("broken");
		broken.failOnInit = true;
		TestModule dependent = new TestModule("dependent", "broken");
		manager.register(broken);
		manager.register(dependent);
		manager.initializeAll();

		assertEquals(Availability.UNAVAILABLE, manager.availability("broken"));
		assertEquals(Availability.UNAVAILABLE, manager.availability("dependent"));
		assertFalse("dependent must not be initialized", dependent.calls.contains("init"));
	}

	@Test
	public void enablingEnablesDependenciesFirst() {
		TestModule base = new TestModule("base");
		TestModule top = new TestModule("top", "base");
		manager.register(base);
		manager.register(top);
		manager.initializeAll();

		assertEquals(EnableResult.ENABLED, manager.enable("top"));
		assertTrue(base.isEnabled());
		assertTrue(top.isEnabled());
		assertEquals(EnableResult.ALREADY_ENABLED, manager.enable("top"));
	}

	@Test
	public void disablingCascadesToDependents() {
		TestModule base = new TestModule("base");
		TestModule top = new TestModule("top", "base");
		manager.register(base);
		manager.register(top);
		manager.initializeAll();
		manager.enable("top");

		assertTrue(manager.disable("base"));
		assertFalse(base.isEnabled());
		assertFalse(top.isEnabled());
		assertFalse(manager.disable("base"));
	}

	@Test
	public void listenersAreCleanedUpOnDisable() {
		TestModule module = new TestModule("m");
		manager.register(module);
		manager.initializeAll();
		manager.enable("m");

		bus.post("while enabled");
		manager.disable("m");
		bus.post("after disable");

		assertEquals(List.of("while enabled"), module.received);
		assertEquals(0, bus.listenerCount(String.class));
	}

	@Test
	public void failingEnableRollsBack() {
		TestModule module = new TestModule("m");
		module.failOnEnable = true;
		manager.register(module);
		manager.initializeAll();

		assertEquals(EnableResult.FAILED, manager.enable("m"));
		assertFalse(module.isEnabled());
		assertEquals("listener registered before the failure must be removed", 0, bus.listenerCount(String.class));
	}

	@Test
	public void failingDisableStillDisables() {
		TestModule module = new TestModule("m");
		module.failOnDisable = true;
		manager.register(module);
		manager.initializeAll();
		manager.enable("m");

		assertTrue(manager.disable("m"));
		assertFalse(module.isEnabled());
		assertEquals(0, bus.listenerCount(String.class));
	}

	@Test
	public void serverScopedModuleIsRestrictedWithoutGrant() {
		manager.register(new TestModule("flight", CapabilityRequirement.server("phantom.movement.flight")));
		manager.initializeAll();

		assertEquals(EnableResult.RESTRICTED, manager.enable("flight"));
	}

	@Test
	public void revokingGrantDisablesAuthorizedModules() {
		TestModule flight = new TestModule("flight", CapabilityRequirement.server("phantom.movement.flight"));
		TestModule local = new TestModule("local");
		manager.register(flight);
		manager.register(local);
		manager.initializeAll();

		permissions.applyGrant(new CapabilityGrant("companion", Set.of("phantom.movement.flight")));
		assertEquals(EnableResult.ENABLED, manager.enable("flight"));
		manager.enable("local");

		permissions.revokeAll();
		assertFalse(flight.isEnabled());
		assertTrue("local modules are unaffected", local.isEnabled());
	}

	@Test
	public void dependencyRestrictionBlocksDependent() {
		manager.register(new TestModule("server_feature", CapabilityRequirement.server("phantom.test.cap")));
		manager.register(new TestModule("ui_for_it", "server_feature"));
		manager.initializeAll();

		assertEquals(EnableResult.DEPENDENCY_FAILED, manager.enable("ui_for_it"));
	}

	@Test
	public void settingsCannotBeAddedAfterInitialization() {
		TestModule module = new TestModule("m");
		manager.register(module);
		manager.initializeAll();

		assertThrows(IllegalStateException.class,
				() -> module.addSetting(new dev.phantom.core.setting.BooleanSetting("late", "Late", "", true)));
	}

	@Test
	public void shutdownDisablesEverything() {
		TestModule base = new TestModule("base");
		TestModule top = new TestModule("top", "base");
		manager.register(base);
		manager.register(top);
		manager.initializeAll();
		manager.enable("top");

		manager.shutdown();
		assertFalse(base.isEnabled());
		assertFalse(top.isEnabled());
	}

	@Test
	public void stateChangeEventsArePosted() {
		List<String> events = new ArrayList<>();
		bus.subscribe(ModuleStateChangedEvent.class, e -> events.add(e.module().id() + "=" + e.enabled()));
		manager.register(new TestModule("m"));
		manager.initializeAll();

		manager.enable("m");
		manager.disable("m");
		assertEquals(List.of("m=true", "m=false"), events);
	}

	@Test
	public void invalidDescriptorsAreRejected() {
		assertThrows(IllegalArgumentException.class, () -> ModuleDescriptor.builder("Bad Id", "x", ModuleCategory.HUD).build());
		assertThrows(IllegalArgumentException.class, () -> ModuleDescriptor.builder("self", "x", ModuleCategory.HUD).dependsOn("self").build());
	}
}
