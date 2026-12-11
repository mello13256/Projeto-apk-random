package dev.phantom.core.extension;

/** What an extension may do through its {@link ExtensionContext}. Declared up front, shown to the user on approval. */
public enum ExtensionPermission {
	/** Register modules (they go through the normal permission model). */
	MODULES,
	/** Subscribe to PHANTOM events. */
	EVENTS,
	/** Post user notifications. */
	NOTIFICATIONS,
	/** Add commands to the command palette. */
	COMMANDS
}
