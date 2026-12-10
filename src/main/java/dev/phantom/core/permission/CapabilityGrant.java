package dev.phantom.core.permission;

import java.util.Objects;
import java.util.Set;

/**
 * An immutable set of capabilities granted by a verified source, such as the Phantom Server
 * Companion handshake (Phase 6).
 *
 * <p>Grants are never read from the local configuration file. A user editing
 * {@code phantom.json} cannot authorize a server-scoped module.</p>
 */
public record CapabilityGrant(String sourceId, Set<String> capabilities) {
	public static final CapabilityGrant NONE = new CapabilityGrant("none", Set.of());

	public CapabilityGrant {
		Objects.requireNonNull(sourceId, "sourceId");
		capabilities = Set.copyOf(Objects.requireNonNull(capabilities, "capabilities"));
	}
}
