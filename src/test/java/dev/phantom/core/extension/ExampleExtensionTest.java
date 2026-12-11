package dev.phantom.core.extension;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.util.List;
import java.util.Set;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.example.sessiontimer.SessionTimerExtension;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.PhantomLogger;
import dev.phantom.core.extension.ExtensionManager.Candidate;

/** The example in examples/session-timer-extension loads through the real approval flow. */
public class ExampleExtensionTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	@Test
	public void exampleExtensionRegistersModuleAndCommandAfterApproval() {
		Candidate candidate = new Candidate(new ExtensionDescriptor("session_timer", "Session Timer", "1.0.0", ExtensionManager.API_VERSION,
				Set.of(ExtensionPermission.MODULES, ExtensionPermission.EVENTS, ExtensionPermission.NOTIFICATIONS, ExtensionPermission.COMMANDS), Set.of()),
				SessionTimerExtension::new);
		PhantomCore first = new PhantomCore(temp.getRoot().toPath(), PhantomLogger.NOOP, Clock.systemUTC());
		first.start(List.of(candidate));
		assertTrue(first.extensions().approve("session_timer"));

		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), PhantomLogger.NOOP, Clock.systemUTC());
		core.start(List.of(candidate));
		assertEquals(ExtensionManager.Status.LOADED, core.extensions().entries().get(0).status());
		assertTrue(core.modules().isReady("session_timer.timer"));
		assertTrue(core.commands().find("session_timer.restart").isPresent());
	}
}
