package dev.phantom.core.extension;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.util.List;
import java.util.Set;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.extension.ExtensionManager.Candidate;
import dev.phantom.core.extension.ExtensionManager.Status;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;

public class ExtensionManagerTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	static final class ExtModule extends Module {
		ExtModule(String id) {
			super(ModuleDescriptor.builder(id, id, ModuleCategory.EXTENSIONS).build());
		}
	}

	private static ExtensionDescriptor descriptor(String id, String version, Set<ExtensionPermission> permissions, String... deps) {
		return new ExtensionDescriptor(id, id, version, ExtensionManager.API_VERSION, permissions, Set.of(deps));
	}

	private PhantomCore core() {
		return new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
	}

	private Status status(PhantomCore core, String id) {
		return core.extensions().entries().stream().filter(e -> e.descriptor().id().equals(id)).findFirst().orElseThrow().status();
	}

	@Test
	public void unapprovedExtensionsDoNotRun() {
		PhantomCore core = core();
		boolean[] ran = {false};
		core.start(List.of(new Candidate(descriptor("demo", "1.0", Set.of()), () -> ctx -> ran[0] = true)));

		assertFalse(ran[0]);
		assertEquals(Status.PENDING_APPROVAL, status(core, "demo"));
	}

	@Test
	public void approvalIsPerVersionAndLoadsModules() {
		Candidate v1 = new Candidate(descriptor("demo", "1.0", Set.of(ExtensionPermission.MODULES)), () -> ctx -> ctx.registerModule(new ExtModule("demo.widget")));
		PhantomCore first = core();
		first.start(List.of(v1));
		assertTrue(first.extensions().approve("demo"));

		PhantomCore second = core();
		second.start(List.of(v1));
		assertEquals(Status.LOADED, status(second, "demo"));
		assertTrue(second.modules().isReady("demo.widget"));

		Candidate v2 = new Candidate(descriptor("demo", "2.0", Set.of(ExtensionPermission.MODULES)), v1.factory());
		PhantomCore third = core();
		third.start(List.of(v2));
		assertEquals("updated versions need approval again", Status.PENDING_APPROVAL, status(third, "demo"));
	}

	@Test
	public void undeclaredPermissionFailsTheExtension() {
		PhantomCore setup = core();
		Candidate sneaky = new Candidate(descriptor("sneaky", "1", Set.of()), () -> ctx -> ctx.registerModule(new ExtModule("sneaky.x")));
		setup.start(List.of(sneaky));
		setup.extensions().approve("sneaky");

		PhantomCore core = core();
		core.start(List.of(sneaky));
		assertEquals(Status.FAILED, status(core, "sneaky"));
		assertTrue(core.modules().find("sneaky.x").isEmpty());
	}

	@Test
	public void modulesMustBeNamespaced() {
		PhantomCore setup = core();
		Candidate bad = new Candidate(descriptor("ns", "1", Set.of(ExtensionPermission.MODULES)), () -> ctx -> ctx.registerModule(new ExtModule("hud.essentials2")));
		setup.start(List.of(bad));
		setup.extensions().approve("ns");

		PhantomCore core = core();
		core.start(List.of(bad));
		assertEquals(Status.FAILED, status(core, "ns"));
	}

	@Test
	public void incompatibleAndMissingDependencies() {
		PhantomCore core = core();
		ExtensionDescriptor future = new ExtensionDescriptor("future", "future", "1", ExtensionManager.API_VERSION + 1, Set.of(), Set.of());
		core.start(List.of(
				new Candidate(future, () -> ctx -> { }),
				new Candidate(descriptor("child", "1", Set.of(), "absent"), () -> ctx -> { })));

		assertEquals(Status.INCOMPATIBLE, status(core, "future"));
		assertEquals(Status.MISSING_DEPENDENCY, status(core, "child"));
	}

	@Test
	public void deactivateDisablesExtensionModules() {
		Candidate ext = new Candidate(descriptor("demo", "1", Set.of(ExtensionPermission.MODULES)), () -> ctx -> ctx.registerModule(new ExtModule("demo.widget")));
		PhantomCore setup = core();
		setup.start(List.of(ext));
		setup.extensions().approve("demo");

		PhantomCore core = core();
		core.start(List.of(ext));
		core.modules().enable("demo.widget");
		core.extensions().deactivate("demo");
		assertFalse(core.modules().find("demo.widget").orElseThrow().isEnabled());
	}
}
