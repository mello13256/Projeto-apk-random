package dev.phantom.core.inventory;

/**
 * What PHANTOM knows about the item stack in one visible slot.
 *
 * @param name  display name as the player sees it (custom names included)
 * @param id    registry id such as {@code minecraft:diamond_sword}
 * @param count stack size
 * @param details remaining tooltip text (enchantments, potion effects, lore…), searched too
 */
public record ItemInfo(String name, String id, int count, String details) {
	public ItemInfo {
		name = name == null ? "" : name;
		id = id == null ? "" : id;
		details = details == null ? "" : details;
	}

	public ItemInfo(String name, String id, int count) {
		this(name, id, count, "");
	}

	/** Namespace of the registry id ({@code minecraft} when the id has none). */
	public String namespace() {
		int colon = id.indexOf(':');
		return colon < 0 ? "minecraft" : id.substring(0, colon);
	}
}
