package dev.phantom.core.permission;

import java.util.Objects;

import dev.phantom.core.event.EventBus;

/**
 * Evaluates module requirements against the currently active capability grant.
 *
 * <p>The default grant is {@link CapabilityGrant#NONE}: every server-scoped module is
 * {@link PermissionState#RESTRICTED} until a verified source applies a grant. Being on a
 * private server or in singleplayer does not change this by itself.</p>
 */
public final class PermissionManager {
	private final EventBus events;
	private volatile CapabilityGrant grant = CapabilityGrant.NONE;

	public PermissionManager(EventBus events) {
		this.events = Objects.requireNonNull(events, "events");
	}

	public PermissionState evaluate(CapabilityRequirement requirement) {
		Objects.requireNonNull(requirement, "requirement");

		return switch (requirement.scope()) {
			case LOCAL -> PermissionState.LOCAL_ONLY;
			case SERVER -> grant.capabilities().containsAll(requirement.capabilities())
					? PermissionState.AUTHORIZED
					: PermissionState.RESTRICTED;
		};
	}

	public CapabilityGrant currentGrant() {
		return grant;
	}

	/** Replaces the active grant. Intended for verified sources only (server companion handshake). */
	public void applyGrant(CapabilityGrant newGrant) {
		Objects.requireNonNull(newGrant, "newGrant");
		CapabilityGrant previous = grant;
		grant = newGrant;

		if (!previous.equals(newGrant)) {
			events.post(new PermissionsChangedEvent(previous, newGrant));
		}
	}

	/** Drops every grant, e.g. on disconnect. */
	public void revokeAll() {
		applyGrant(CapabilityGrant.NONE);
	}
}
