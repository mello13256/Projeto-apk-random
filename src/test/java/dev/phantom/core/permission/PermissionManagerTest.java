package dev.phantom.core.permission;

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

public class PermissionManagerTest {
	private final EventBus bus = new EventBus(new RecordingLogger());
	private final PermissionManager permissions = new PermissionManager(bus);

	@Test
	public void localRequirementIsLocalOnly() {
		assertEquals(PermissionState.LOCAL_ONLY, permissions.evaluate(CapabilityRequirement.LOCAL));
	}

	@Test
	public void serverRequirementIsRestrictedByDefault() {
		assertEquals(PermissionState.RESTRICTED, permissions.evaluate(CapabilityRequirement.server("phantom.movement.flight")));
		assertFalse(PermissionState.RESTRICTED.allowsOperation());
	}

	@Test
	public void grantMustCoverEveryCapability() {
		CapabilityRequirement both = CapabilityRequirement.server("phantom.a.one", "phantom.a.two");
		permissions.applyGrant(new CapabilityGrant("companion", Set.of("phantom.a.one")));
		assertEquals(PermissionState.RESTRICTED, permissions.evaluate(both));

		permissions.applyGrant(new CapabilityGrant("companion", Set.of("phantom.a.one", "phantom.a.two")));
		assertEquals(PermissionState.AUTHORIZED, permissions.evaluate(both));
	}

	@Test
	public void changesPostEventsOnlyWhenGrantDiffers() {
		List<PermissionsChangedEvent> events = new ArrayList<>();
		bus.subscribe(PermissionsChangedEvent.class, events::add);
		CapabilityGrant grant = new CapabilityGrant("companion", Set.of("phantom.x.y"));

		permissions.applyGrant(grant);
		permissions.applyGrant(new CapabilityGrant("companion", Set.of("phantom.x.y")));
		permissions.revokeAll();

		assertEquals(2, events.size());
		assertEquals(CapabilityGrant.NONE, events.get(1).current());
	}

	@Test
	public void requirementValidation() {
		assertThrows(IllegalArgumentException.class, () -> CapabilityRequirement.server());
		assertThrows(IllegalArgumentException.class, () -> CapabilityRequirement.server("NoDots"));
		assertThrows(IllegalArgumentException.class,
				() -> new CapabilityRequirement(CapabilityRequirement.Scope.LOCAL, Set.of("phantom.a.b")));
		assertTrue(CapabilityRequirement.server("phantom.movement.flight").capabilities().contains("phantom.movement.flight"));
	}

	@Test
	public void grantIsImmutable() {
		Set<String> mutable = new java.util.HashSet<>(Set.of("phantom.a.b"));
		CapabilityGrant grant = new CapabilityGrant("src", mutable);
		mutable.add("phantom.injected.cap");
		assertFalse(grant.capabilities().contains("phantom.injected.cap"));
	}
}
