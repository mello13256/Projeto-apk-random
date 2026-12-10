package dev.phantom.core.event;

/** Listener ordering. Declaration order is execution order: HIGHEST runs first. */
public enum EventPriority {
	HIGHEST,
	HIGH,
	NORMAL,
	LOW,
	LOWEST
}
