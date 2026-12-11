package dev.phantom.core.profile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.config.ConfigException;
import dev.phantom.core.config.ConfigurationManager;
import dev.phantom.core.context.ContextChangedEvent;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.notify.NotificationCenter;
import dev.phantom.core.storage.JsonStore;

/**
 * Profiles are complete configuration snapshots (enabled modules, every module setting including
 * HUD layout, global UI settings) stored as {@code profiles/<id>.json} in the same format as the
 * main config. Switching saves the current state into the active profile, then applies the target.
 * A profile that does not exist yet starts as a copy of the current state.
 *
 * <p>Rules pick a profile automatically when the game context changes; the first matching rule
 * wins, otherwise {@code default}. A manual switch holds until the next world change.</p>
 */
public final class ProfileManager {
	public static final String DEFAULT = "default";
	private static final Pattern ID = Pattern.compile("[a-z0-9_-]{1,32}");

	private final Path directory;
	private final ConfigurationManager config;
	private final EventBus events;
	private final NotificationCenter notifications;
	private final PhantomLogger logger;
	private final JsonStore rulesStore;
	private final List<ProfileRule> rules = new ArrayList<>();
	private String active = DEFAULT;

	public ProfileManager(Path directory, ConfigurationManager config, EventBus events, NotificationCenter notifications, PhantomLogger logger) {
		this.directory = Objects.requireNonNull(directory, "directory");
		this.config = Objects.requireNonNull(config, "config");
		this.events = Objects.requireNonNull(events, "events");
		this.notifications = Objects.requireNonNull(notifications, "notifications");
		this.logger = Objects.requireNonNull(logger, "logger");
		this.rulesStore = new JsonStore(directory.resolve("rules.json"), logger);
		events.subscribe(ContextChangedEvent.class, this::onContextChanged);
	}

	public static boolean isValidId(String id) {
		return id != null && ID.matcher(id).matches();
	}

	public static String toId(String name) {
		String id = name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-").replaceAll("^-+|-+$", "");
		return id.length() > 32 ? id.substring(0, 32) : id;
	}

	/** Reads rules and the last active profile id. Call after the configuration has been loaded. */
	public void load() {
		rules.clear();
		JsonObject root = rulesStore.read();

		if (root.has("active") && root.get("active").isJsonPrimitive() && isValidId(root.get("active").getAsString())) {
			active = root.get("active").getAsString();
		}

		if (root.has("rules") && root.get("rules").isJsonArray()) {
			for (JsonElement element : root.getAsJsonArray("rules")) {
				parseRule(element);
			}
		}
	}

	private void parseRule(JsonElement element) {
		if (!element.isJsonObject()) {
			return;
		}

		JsonObject json = element.getAsJsonObject();
		String profile = string(json, "profile");

		if (!isValidId(profile)) {
			logger.warn("Ignoring profile rule without a valid profile id");
			return;
		}

		GameContext.Environment environment = null;
		String env = string(json, "environment");

		if (env != null) {
			try {
				environment = GameContext.Environment.valueOf(env.toUpperCase(Locale.ROOT));
			} catch (IllegalArgumentException e) {
				logger.warn("Ignoring profile rule with unknown environment " + env);
				return;
			}
		}

		rules.add(new ProfileRule(environment, string(json, "world"), string(json, "game_mode"), profile));
	}

	private static String string(JsonObject json, String key) {
		return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : null;
	}

	public String active() {
		return active;
	}

	public List<ProfileRule> rules() {
		return List.copyOf(rules);
	}

	public void addRule(ProfileRule rule) {
		requireValid(rule.profileId());
		rules.add(rule);
		persist();
	}

	public boolean removeRule(int index) {
		if (index < 0 || index >= rules.size()) {
			return false;
		}

		rules.remove(index);
		persist();
		return true;
	}

	/** All known profiles: the default, every saved profile file and every profile named by a rule. */
	public List<String> profiles() {
		TreeSet<String> ids = new TreeSet<>();
		ids.add(DEFAULT);
		ids.add(active);
		rules.forEach(rule -> ids.add(rule.profileId()));

		if (Files.isDirectory(directory)) {
			try (Stream<Path> files = Files.list(directory)) {
				files.map(path -> path.getFileName().toString())
						.filter(name -> name.endsWith(".json") && !name.equals("rules.json"))
						.map(name -> name.substring(0, name.length() - 5))
						.filter(ProfileManager::isValidId)
						.forEach(ids::add);
			} catch (IOException e) {
				logger.warn("Could not list profiles: " + e.getMessage());
			}
		}

		return List.copyOf(ids);
	}

	/** Profile the rules select for a context (or the default). */
	public String resolve(GameContext context) {
		for (ProfileRule rule : rules) {
			if (rule.matches(context)) {
				return rule.profileId();
			}
		}

		return DEFAULT;
	}

	public boolean switchTo(String id) {
		return switchTo(id, false);
	}

	private boolean switchTo(String id, boolean automatic) {
		requireValid(id);

		if (id.equals(active)) {
			return false;
		}

		String previous = active;

		try {
			config.exportTo(path(previous));
			Path target = path(id);

			if (Files.exists(target)) {
				List<String> warnings = config.importFrom(target);

				if (!warnings.isEmpty()) {
					notifications.warn("Profile " + id, warnings.size() + " setting(s) were invalid and reset");
				}
			} else {
				config.exportTo(target);
			}
		} catch (IOException | ConfigException e) {
			logger.error("Could not switch profile to " + id, e);
			notifications.warn("Profile switch failed", id + ": " + e.getMessage());
			return false;
		}

		active = id;
		persist();
		config.saveQuietly();
		events.post(new ProfileChangedEvent(previous, id, automatic));
		notifications.info("Profile", (automatic ? "Switched automatically to " : "Switched to ") + id);
		return true;
	}

	public boolean delete(String id) {
		requireValid(id);

		if (id.equals(DEFAULT) || id.equals(active)) {
			return false;
		}

		rules.removeIf(rule -> rule.profileId().equals(id));
		persist();

		try {
			return Files.deleteIfExists(path(id));
		} catch (IOException e) {
			logger.error("Could not delete profile " + id, e);
			return false;
		}
	}

	private void onContextChanged(ContextChangedEvent event) {
		if (event.current().inWorld() && (event.worldChanged() || !event.previous().gameMode().equals(event.current().gameMode()))) {
			switchTo(resolve(event.current()), true);
		}
	}

	Path path(String id) {
		return directory.resolve(id + ".json");
	}

	private void persist() {
		JsonObject root = new JsonObject();
		root.addProperty("active", active);
		JsonArray array = new JsonArray();

		for (ProfileRule rule : rules) {
			JsonObject json = new JsonObject();

			if (rule.environment() != null) {
				json.addProperty("environment", rule.environment().name());
			}

			if (rule.worldPattern() != null) {
				json.addProperty("world", rule.worldPattern());
			}

			if (rule.gameMode() != null) {
				json.addProperty("game_mode", rule.gameMode());
			}

			json.addProperty("profile", rule.profileId());
			array.add(json);
		}

		root.add("rules", array);
		rulesStore.write(root);
	}

	private static void requireValid(String id) {
		if (!isValidId(id)) {
			throw new IllegalArgumentException("Invalid profile id: " + id);
		}
	}
}
