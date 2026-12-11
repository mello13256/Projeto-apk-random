package dev.phantom.core.extension;

import java.util.Objects;
import java.util.Set;

/** Extension metadata, read from the providing mod's fabric.mod.json. */
public record ExtensionDescriptor(String id, String name, String version, int apiVersion, Set<ExtensionPermission> permissions, Set<String> dependencies) {
	public ExtensionDescriptor {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(name, "name");
		Objects.requireNonNull(version, "version");
		permissions = Set.copyOf(permissions);
		dependencies = Set.copyOf(dependencies);
	}
}
