package dev.phantom.core.module;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import dev.phantom.core.permission.CapabilityRequirement;

/** Static metadata every module declares: identity, category, dependencies and permission needs. */
public record ModuleDescriptor(
		String id,
		String displayName,
		String description,
		ModuleCategory category,
		Set<String> dependencies,
		CapabilityRequirement requirement,
		boolean enabledByDefault
) {
	private static final Pattern ID = Pattern.compile("[a-z0-9_]+(\\.[a-z0-9_]+)*");

	public ModuleDescriptor {
		if (id == null || !ID.matcher(id).matches()) {
			throw new IllegalArgumentException("Invalid module id: " + id);
		}

		Objects.requireNonNull(displayName, "displayName");
		Objects.requireNonNull(description, "description");
		Objects.requireNonNull(category, "category");
		Objects.requireNonNull(requirement, "requirement");
		dependencies = Set.copyOf(Objects.requireNonNull(dependencies, "dependencies"));

		if (dependencies.contains(id)) {
			throw new IllegalArgumentException("Module cannot depend on itself: " + id);
		}
	}

	public static Builder builder(String id, String displayName, ModuleCategory category) {
		return new Builder(id, displayName, category);
	}

	public static final class Builder {
		private final String id;
		private final String displayName;
		private final ModuleCategory category;
		private final Set<String> dependencies = new LinkedHashSet<>();
		private String description = "";
		private CapabilityRequirement requirement = CapabilityRequirement.LOCAL;
		private boolean enabledByDefault;

		private Builder(String id, String displayName, ModuleCategory category) {
			this.id = id;
			this.displayName = displayName;
			this.category = category;
		}

		public Builder description(String description) {
			this.description = description;
			return this;
		}

		public Builder dependsOn(String moduleId) {
			dependencies.add(moduleId);
			return this;
		}

		public Builder requires(CapabilityRequirement requirement) {
			this.requirement = requirement;
			return this;
		}

		public Builder enabledByDefault(boolean enabled) {
			this.enabledByDefault = enabled;
			return this;
		}

		public ModuleDescriptor build() {
			return new ModuleDescriptor(id, displayName, description, category, dependencies, requirement, enabledByDefault);
		}
	}
}
