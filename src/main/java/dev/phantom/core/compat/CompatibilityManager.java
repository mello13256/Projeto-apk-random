package dev.phantom.core.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Checks the runtime against what PHANTOM was built and tested for, and flags installed mods
 * that overlap with PHANTOM features. Purely informational: it never disables anything itself.
 */
public final class CompatibilityManager {
	public static final String SUPPORTED_MINECRAFT = "26.4";

	public enum Severity {
		INFO,
		WARNING
	}

	public record Finding(Severity severity, String subject, String message) {
	}

	private record Known(Severity severity, String message) {
	}

	private static final Map<String, Known> KNOWN = Map.of(
			"sodium", new Known(Severity.INFO, "Rendering optimisation mod. PHANTOM draws only through the vanilla GUI pipeline, so they can run together."),
			"iris", new Known(Severity.INFO, "Shader mod. PHANTOM overlays are GUI-level and are not affected by shader packs."),
			"xaerominimap", new Known(Severity.WARNING, "Also provides a minimap. Disable one of the two minimaps to avoid duplicates."),
			"journeymap", new Known(Severity.WARNING, "Also provides minimap/world map. Disable PHANTOM World Intelligence or JourneyMap's minimap."),
			"replaymod", new Known(Severity.WARNING, "Also records sessions. Do not record with both at the same time."),
			"meteor-client", new Known(Severity.WARNING, "Another client: keybinds and HUD positions may overlap."),
			"wurst", new Known(Severity.WARNING, "Another client: keybinds and HUD positions may overlap."));

	private final String minecraftVersion;
	private final List<ModInfo> mods;
	private final List<Finding> findings = new ArrayList<>();

	public CompatibilityManager(String minecraftVersion, List<ModInfo> mods) {
		this.minecraftVersion = Objects.requireNonNull(minecraftVersion, "minecraftVersion");
		this.mods = List.copyOf(mods);
		analyse();
	}

	private void analyse() {
		if (!minecraftVersion.equals(SUPPORTED_MINECRAFT) && !minecraftVersion.startsWith(SUPPORTED_MINECRAFT + ".")) {
			findings.add(new Finding(Severity.WARNING, "minecraft",
					"Running " + minecraftVersion + "; PHANTOM targets " + SUPPORTED_MINECRAFT + ". Some features may misbehave."));
		}

		for (ModInfo mod : mods) {
			Known known = KNOWN.get(mod.id());

			if (known != null) {
				findings.add(new Finding(known.severity(), mod.name() + " " + mod.version(), known.message()));
			}
		}
	}

	public String minecraftVersion() {
		return minecraftVersion;
	}

	public List<ModInfo> mods() {
		return mods;
	}

	public List<Finding> findings() {
		return List.copyOf(findings);
	}

	public boolean isLoaded(String modId) {
		return mods.stream().anyMatch(mod -> mod.id().equals(modId));
	}

	public Optional<ModInfo> find(String modId) {
		return mods.stream().filter(mod -> mod.id().equals(modId)).findFirst();
	}
}
