package dev.phantom.modules.advantage;

import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.permission.CapabilityRequirement;

/** Capability ids used by Phantom Advantage. Server owners grant these through the companion. */
public final class AdvantageModules {
	public static final String FLIGHT = "phantom.movement.flight";
	public static final String AUTO_TOOL = "phantom.utility.auto_tool";
	public static final String ENTITIES_THROUGH_WALLS = "phantom.entities.through_walls";
	public static final String AUTO_FISH = "phantom.utility.auto_fish";
	public static final String INVENTORY_SORT = "phantom.inventory.sort";

	private AdvantageModules() {
	}

	static ModuleDescriptor descriptor(String id, String name, String description, String capability) {
		return ModuleDescriptor.builder(id, name, ModuleCategory.ADVANTAGE)
				.description(description + " Requires authorization: " + capability + ".")
				.requires(CapabilityRequirement.server(capability))
				.build();
	}

	/** Base for Advantage modules; behaviour lives in the client layer and checks {@link Module#isEnabled()}. */
	abstract static class AdvantageModule extends Module {
		AdvantageModule(ModuleDescriptor descriptor) {
			super(descriptor);
		}
	}
}
