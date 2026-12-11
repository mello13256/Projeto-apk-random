package dev.phantom.core.graphics;

/**
 * Minecraft 26.4's own "preferred graphics backend" option (Vulkan or OpenGL), exposed to the PHANTOM UI.
 * The game reads it once at startup, so a change takes effect after a restart. Implemented by the client.
 */
public interface GraphicsBackend {
	enum Choice {
		/** Vanilla default: Vulkan first, OpenGL when Vulkan cannot start. */
		DEFAULT("Automatic", "Vulkan first, OpenGL if Vulkan cannot start (Minecraft's default)"),
		VULKAN("Vulkan", "Prefer Vulkan; falls back to OpenGL only if Vulkan fails"),
		OPENGL("OpenGL", "Prefer OpenGL (for drivers where Vulkan misbehaves)");

		private final String label;
		private final String description;

		Choice(String label, String description) {
			this.label = label;
			this.description = description;
		}

		public String label() {
			return label;
		}

		public String description() {
			return description;
		}
	}

	/** Backend the game is running on now, as the game describes it (e.g. "Vulkan …"). */
	String active();

	/** Value saved in the game's options. */
	Choice preferred();

	/** Value the running game was started with. */
	Choice atStartup();

	/** Saves the choice to the game's options; applies on the next start. */
	void setPreferred(Choice choice);

	default boolean restartNeeded() {
		return preferred() != atStartup();
	}
}
