package dev.phantom.modules.inventory;

import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.permission.CapabilityRequirement;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.modules.advantage.AdvantageModules;

/**
 * Adds a Sort button to containers. Moving items is automation, so it needs the
 * {@value AdvantageModules#INVENTORY_SORT} capability (singleplayer, or granted by a server's companion).
 */
public final class InventorySortModule extends Module {
	public static final String ID = "inventory.sort";

	public final NumberSetting swapsPerTick = addSetting(new NumberSetting("swaps_per_tick", "Swaps per tick", "How many swaps are sent each tick while sorting (each swap is three clicks).", 2, 1, 8, 1));

	public InventorySortModule() {
		super(ModuleDescriptor.builder(ID, "Inventory Sort", ModuleCategory.INVENTORY)
				.description("Sort button on chests and your inventory: groups items by type, bigger stacks first. Requires authorization: " + AdvantageModules.INVENTORY_SORT + ".")
				.requires(CapabilityRequirement.server(AdvantageModules.INVENTORY_SORT))
				.build());
	}
}
