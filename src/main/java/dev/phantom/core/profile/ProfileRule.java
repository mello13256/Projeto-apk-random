package dev.phantom.core.profile;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import dev.phantom.core.context.GameContext;

/**
 * Selects a profile automatically. Null criteria match anything. {@code worldPattern} is a
 * case-insensitive glob where {@code *} matches any run of characters (e.g. {@code *.aternos.me}).
 */
public record ProfileRule(GameContext.Environment environment, String worldPattern, String gameMode, String profileId) {
	public ProfileRule {
		Objects.requireNonNull(profileId, "profileId");
		worldPattern = worldPattern == null || worldPattern.isBlank() ? null : worldPattern.trim().toLowerCase(Locale.ROOT);
		gameMode = gameMode == null || gameMode.isBlank() ? null : gameMode.trim().toLowerCase(Locale.ROOT);
	}

	public boolean matches(GameContext context) {
		if (!context.inWorld()) {
			return false;
		}

		if (environment != null && environment != context.environment()) {
			return false;
		}

		if (gameMode != null && !gameMode.equals(context.gameMode())) {
			return false;
		}

		return worldPattern == null || glob(worldPattern).matcher(context.worldId()).matches();
	}

	static Pattern glob(String pattern) {
		StringBuilder regex = new StringBuilder();

		for (String part : pattern.split("\\*", -1)) {
			if (!regex.isEmpty()) {
				regex.append(".*");
			}

			regex.append(Pattern.quote(part));
		}

		return Pattern.compile(regex.toString());
	}
}
