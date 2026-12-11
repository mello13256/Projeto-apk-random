package dev.phantom.core.context;

import java.util.Objects;

import dev.phantom.core.event.EventBus;

/** Holds the current {@link GameContext} and announces changes on the event bus. */
public final class ContextEngine {
	private final EventBus events;
	private volatile GameContext current = GameContext.MENU;

	public ContextEngine(EventBus events) {
		this.events = Objects.requireNonNull(events, "events");
	}

	public GameContext current() {
		return current;
	}

	/** Returns true if the context changed (and an event was posted). */
	public boolean update(GameContext next) {
		Objects.requireNonNull(next, "next");
		GameContext previous = current;

		if (previous.equals(next)) {
			return false;
		}

		current = next;
		events.post(new ContextChangedEvent(previous, next));
		return true;
	}
}
