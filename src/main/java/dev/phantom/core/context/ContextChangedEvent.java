package dev.phantom.core.context;

/** Posted when the game context changes (join, leave, dimension or game mode change). */
public record ContextChangedEvent(GameContext previous, GameContext current) {
	public boolean worldChanged() {
		return !previous.storageKey().equals(current.storageKey());
	}
}
