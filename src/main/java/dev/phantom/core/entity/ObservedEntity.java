package dev.phantom.core.entity;

/**
 * One entity as the client sees it. Only data the game client already has is used.
 *
 * @param health    current health, or -1 if the entity has no health (items, projectiles...)
 * @param maxHealth maximum health, or -1
 */
public record ObservedEntity(int id, String name, Category category, double distance, float health, float maxHealth, boolean lineOfSight) {
	public enum Category {
		PLAYER("Players", 0xFF55D6E8),
		HOSTILE("Hostile", 0xFFF57C7C),
		PASSIVE("Passive", 0xFF66D9A5),
		WATER("Water", 0xFF5FA8F5),
		AMBIENT("Ambient", 0xFFB8B8C8),
		OTHER("Other", 0xFF8A90A6);

		private final String label;
		private final int color;

		Category(String label, int color) {
			this.label = label;
			this.color = color;
		}

		public String label() {
			return label;
		}

		public int color() {
			return color;
		}
	}
}
