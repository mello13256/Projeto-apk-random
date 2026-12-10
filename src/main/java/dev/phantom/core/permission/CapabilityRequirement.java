package dev.phantom.core.permission;

import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * What a module needs in order to operate.
 *
 * <p>{@link Scope#LOCAL} modules never need a grant. {@link Scope#SERVER} modules declare one or
 * more capability ids (e.g. {@code phantom.movement.flight}) that a verified grant must contain.</p>
 */
public record CapabilityRequirement(Scope scope, Set<String> capabilities) {
	private static final Pattern CAPABILITY_ID = Pattern.compile("[a-z0-9_]+(\\.[a-z0-9_]+)+");

	public static final CapabilityRequirement LOCAL = new CapabilityRequirement(Scope.LOCAL, Set.of());

	public enum Scope {
		LOCAL,
		SERVER
	}

	public CapabilityRequirement {
		Objects.requireNonNull(scope, "scope");
		capabilities = Set.copyOf(Objects.requireNonNull(capabilities, "capabilities"));

		if (scope == Scope.LOCAL && !capabilities.isEmpty()) {
			throw new IllegalArgumentException("LOCAL requirements cannot list capabilities");
		}

		if (scope == Scope.SERVER && capabilities.isEmpty()) {
			throw new IllegalArgumentException("SERVER requirements must list at least one capability");
		}

		for (String capability : capabilities) {
			if (!CAPABILITY_ID.matcher(capability).matches()) {
				throw new IllegalArgumentException("Invalid capability id: " + capability);
			}
		}
	}

	public static CapabilityRequirement server(String... capabilities) {
		return new CapabilityRequirement(Scope.SERVER, Set.of(capabilities));
	}
}
