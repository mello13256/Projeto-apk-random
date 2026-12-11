package dev.phantom.modules.inventory;

import dev.phantom.core.inventory.InventoryOverlay;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;

/**
 * Search bar over every container screen with slot highlighting. Purely visual: it never moves items,
 * so it needs no server authorization.
 */
public final class InventorySearchModule extends Module implements InventoryOverlay.Settings {
	public static final String ID = "inventory.search";

	public final NumberSetting dim = addSetting(new NumberSetting("dim", "Dim non-matches", "How strongly slots that do not match are darkened.", 0.65, 0.2, 0.9, 0.05));
	public final BooleanSetting remember = addSetting(new BooleanSetting("remember", "Remember search", "Keep the last search when another container is opened.", true));
	public final BooleanSetting totals = addSetting(new BooleanSetting("totals", "Show total", "Show how many matching items the open container holds.", true));
	public final BooleanSetting autoFocus = addSetting(new BooleanSetting("auto_focus", "Focus on open", "Start typing into the search bar as soon as a container opens. Off: click the bar or press Ctrl+F.", false));

	private String lastQuery = "";

	public InventorySearchModule() {
		super(ModuleDescriptor.builder(ID, "Inventory Search", ModuleCategory.INVENTORY)
				.description("Search bar on inventories, chests and other containers. Highlights matching slots, dims the rest and totals the matches. Supports @mod, -exclude and \"phrases\".")
				.enabledByDefault(true)
				.build());
	}

	public String initialQuery() {
		return remember.get() ? lastQuery : "";
	}

	public void rememberQuery(String query) {
		lastQuery = query == null ? "" : query;
	}

	@Override
	public float dimStrength() {
		return dim.get().floatValue();
	}

	@Override
	public boolean showTotals() {
		return totals.get();
	}
}
