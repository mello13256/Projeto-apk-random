package dev.phantom.core.context;

import java.util.Locale;
import java.util.Objects;

/**
 * Where the player currently is. Produced by the client adapter, consumed by profiles,
 * waypoints, automation and permission logic.
 *
 * @param environment MENU, SINGLEPLAYER or MULTIPLAYER
 * @param worldId     singleplayer: world folder/level name; multiplayer: lower-case server address; MENU: ""
 * @param dimension   dimension id such as {@code minecraft:overworld}, or "" in menus
 * @param gameMode    survival, creative, adventure, spectator, or "" when unknown
 */
public record GameContext(Environment environment, String worldId, String dimension, String gameMode) {
	public enum Environment {
		MENU,
		SINGLEPLAYER,
		MULTIPLAYER
	}

	public static final GameContext MENU = new GameContext(Environment.MENU, "", "", "");

	public GameContext {
		Objects.requireNonNull(environment, "environment");
		worldId = worldId == null ? "" : worldId.trim().toLowerCase(Locale.ROOT);
		dimension = dimension == null ? "" : dimension;
		gameMode = gameMode == null ? "" : gameMode.toLowerCase(Locale.ROOT);
	}

	public boolean inWorld() {
		return environment != Environment.MENU;
	}

	/** Stable key for per-world data: e.g. {@code mp/play.example.net} or {@code sp/new world}. */
	public String storageKey() {
		return switch (environment) {
			case MENU -> "menu";
			case SINGLEPLAYER -> "sp/" + worldId;
			case MULTIPLAYER -> "mp/" + worldId;
		};
	}
}
