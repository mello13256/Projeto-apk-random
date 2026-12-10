package dev.phantom.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.config.ConfigurationManager;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.permission.PermissionManager;
import dev.phantom.core.service.ServiceRegistry;
import dev.phantom.modules.hud.HudEssentialsModule;

public class CoreBootstrapTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	@Test
	public void serviceRegistryBasics() {
		ServiceRegistry services = new ServiceRegistry();
		services.register(CharSequence.class, "value");

		assertEquals("value", services.require(CharSequence.class));
		assertTrue(services.get(Integer.class).isEmpty());
		assertThrows(IllegalStateException.class, () -> services.register(CharSequence.class, "other"));
		assertThrows(IllegalStateException.class, () -> services.require(Integer.class));
	}

	@Test
	public void coreRegistersItsServices() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath().resolve("phantom.json"), new RecordingLogger(), Clock.systemUTC());

		assertSame(core.events(), core.services().require(EventBus.class));
		assertSame(core.modules(), core.services().require(ModuleManager.class));
		assertSame(core.permissions(), core.services().require(PermissionManager.class));
		assertSame(core.config(), core.services().require(ConfigurationManager.class));
	}

	@Test
	public void hudModuleBootsEnabledAndPersists() {
		Path file = temp.getRoot().toPath().resolve("phantom.json");
		PhantomCore core = new PhantomCore(file, new RecordingLogger(), Clock.systemUTC());
		HudEssentialsModule hud = new HudEssentialsModule();
		core.registerModule(hud);
		core.start();

		assertTrue(hud.isEnabled());
		hud.corner.set(HudEssentialsModule.Corner.BOTTOM_RIGHT);
		core.shutdown();
		assertFalse(hud.isEnabled());

		PhantomCore again = new PhantomCore(file, new RecordingLogger(), Clock.systemUTC());
		HudEssentialsModule reloaded = new HudEssentialsModule();
		again.registerModule(reloaded);
		again.start();
		assertEquals(HudEssentialsModule.Corner.BOTTOM_RIGHT, reloaded.corner.get());
	}

	@Test
	public void saveFailureIsReportedNotThrown() throws IOException {
		Path blocker = temp.getRoot().toPath().resolve("not-a-dir");
		Files.writeString(blocker, "file in the way");
		RecordingLogger logger = new RecordingLogger();
		PhantomCore core = new PhantomCore(blocker.resolve("phantom.json"), logger, Clock.systemUTC());
		core.start();

		assertFalse(core.save());
		assertEquals(1, logger.errors.size());
	}

	@Test
	public void startTwiceIsRejected() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath().resolve("phantom.json"), new RecordingLogger(), Clock.systemUTC());
		core.start();
		assertThrows(IllegalStateException.class, core::start);
	}
}
