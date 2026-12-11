package dev.phantom.core.advantage;

/**
 * Applies player abilities on the <em>server</em> side, so authorized features never fake state
 * the server did not grant. Implemented by the client layer: in singleplayer it runs on the
 * integrated server; in multiplayer it asks the Phantom Server Companion.
 */
public interface AbilityBridge {
	/** Returns false if the change could not be requested (e.g. no companion on this server). */
	boolean setMayFly(boolean allowed);
}
