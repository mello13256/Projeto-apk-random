package dev.phantom.core.automation;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.automation.Workflow.ActionType;
import dev.phantom.core.automation.Workflow.ConditionType;
import dev.phantom.core.automation.Workflow.Step;
import dev.phantom.core.automation.Workflow.Trigger;
import dev.phantom.core.command.CommandRegistry;
import dev.phantom.core.context.ContextChangedEvent;
import dev.phantom.core.context.ContextEngine;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.notify.NotificationCenter;
import dev.phantom.core.permission.PermissionsChangedEvent;
import dev.phantom.core.profile.ProfileChangedEvent;
import dev.phantom.core.profile.ProfileManager;
import dev.phantom.core.profile.ProfileRule;
import dev.phantom.core.storage.JsonStore;

/**
 * Runs {@link Workflow}s on PHANTOM events. Safety rules:
 * <ul>
 *   <li>Module actions go through {@link ModuleManager#enable}, so permissions are always enforced.</li>
 *   <li>RUN_COMMAND can only run command-palette commands (never workflows of type RUN_COMMAND recursively beyond the depth limit).</li>
 *   <li>Nested triggering (a workflow causing an event that triggers workflows) is limited to {@link #MAX_DEPTH}.</li>
 *   <li>Every run is recorded in an execution log.</li>
 * </ul>
 */
public final class AutomationEngine {
	public static final int MAX_DEPTH = 3;
	public static final int LOG_SIZE = 100;

	public record LogEntry(long timeMillis, String workflow, String message, boolean ok) {
	}

	private final JsonStore store;
	private final ModuleManager modules;
	private final ProfileManager profiles;
	private final ContextEngine context;
	private final NotificationCenter notifications;
	private final CommandRegistry commands;
	private final Clock clock;
	private final PhantomLogger logger;
	private final List<Workflow> workflows = new ArrayList<>();
	private final Map<String, String> variables = new HashMap<>();
	private final Deque<LogEntry> log = new ArrayDeque<>();
	private int depth;

	public AutomationEngine(JsonStore store, EventBus events, ModuleManager modules, ProfileManager profiles, ContextEngine context,
			NotificationCenter notifications, CommandRegistry commands, Clock clock, PhantomLogger logger) {
		this.store = store;
		this.modules = modules;
		this.profiles = profiles;
		this.context = context;
		this.notifications = notifications;
		this.commands = commands;
		this.clock = clock;
		this.logger = logger;

		events.subscribe(ContextChangedEvent.class, e -> {
			if (e.worldChanged() && e.current().inWorld()) {
				fire(Trigger.WORLD_JOIN);
			} else if (e.worldChanged() && !e.current().inWorld()) {
				fire(Trigger.WORLD_LEAVE);
			} else if (!e.previous().dimension().equals(e.current().dimension())) {
				fire(Trigger.DIMENSION_CHANGE);
			}

			if (e.current().inWorld() && !e.current().gameMode().isEmpty() && !e.previous().gameMode().equals(e.current().gameMode())) {
				fire(Trigger.GAME_MODE_CHANGE);
			}
		});
		events.subscribe(ProfileChangedEvent.class, e -> fire(Trigger.PROFILE_CHANGE));
		events.subscribe(PermissionsChangedEvent.class, e -> fire(Trigger.AUTHORIZATION_CHANGE));
	}

	// ---------------------------------------------------------------- persistence

	public void load() {
		workflows.clear();
		JsonObject root = store.read();

		if (root.has("workflows") && root.get("workflows").isJsonArray()) {
			for (JsonElement e : root.getAsJsonArray("workflows")) {
				parse(e).ifPresent(workflows::add);
			}
		}
	}

	static Optional<Workflow> parse(JsonElement element) {
		try {
			JsonObject o = element.getAsJsonObject();
			return Optional.of(new Workflow(o.get("id").getAsString(), o.has("name") ? o.get("name").getAsString() : "",
					!o.has("enabled") || o.get("enabled").getAsBoolean(), Trigger.valueOf(o.get("trigger").getAsString()),
					steps(o.getAsJsonArray("conditions")), steps(o.getAsJsonArray("actions"))));
		} catch (RuntimeException e) {
			return Optional.empty();
		}
	}

	private static List<Step> steps(JsonArray array) {
		List<Step> steps = new ArrayList<>();

		if (array != null) {
			for (JsonElement e : array) {
				JsonObject o = e.getAsJsonObject();
				steps.add(new Step(o.get("type").getAsString(), o.has("arg") ? o.get("arg").getAsString() : "", o.has("arg2") ? o.get("arg2").getAsString() : ""));
			}
		}

		return steps;
	}

	private static JsonArray toJson(List<Step> steps) {
		JsonArray array = new JsonArray();

		for (Step s : steps) {
			JsonObject o = new JsonObject();
			o.addProperty("type", s.type());
			o.addProperty("arg", s.arg());

			if (!s.arg2().isEmpty()) {
				o.addProperty("arg2", s.arg2());
			}

			array.add(o);
		}

		return array;
	}

	private void persist() {
		JsonArray array = new JsonArray();

		for (Workflow w : workflows) {
			JsonObject o = new JsonObject();
			o.addProperty("id", w.id());
			o.addProperty("name", w.name());
			o.addProperty("enabled", w.enabled());
			o.addProperty("trigger", w.trigger().name());
			o.add("conditions", toJson(w.conditions()));
			o.add("actions", toJson(w.actions()));
			array.add(o);
		}

		JsonObject root = new JsonObject();
		root.add("workflows", array);
		store.write(root);
	}

	// ---------------------------------------------------------------- editing

	public List<Workflow> workflows() {
		return List.copyOf(workflows);
	}

	public Optional<Workflow> find(String id) {
		return workflows.stream().filter(w -> w.id().equals(id)).findFirst();
	}

	/** Adds or replaces a workflow after validation. Returns the validation problems (empty = saved). */
	public List<String> save(Workflow workflow) {
		List<String> problems = validate(workflow);

		if (!problems.isEmpty()) {
			return problems;
		}

		workflows.removeIf(w -> w.id().equals(workflow.id()));
		workflows.add(workflow);
		persist();
		return problems;
	}

	public static String newId() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	public boolean remove(String id) {
		boolean removed = workflows.removeIf(w -> w.id().equals(id));

		if (removed) {
			persist();
		}

		return removed;
	}

	public List<String> validate(Workflow w) {
		List<String> problems = new ArrayList<>();

		if (w.actions().isEmpty()) {
			problems.add("A workflow needs at least one action.");
		}

		for (Step c : w.conditions()) {
			ConditionType type = conditionType(c.type());

			if (type == null) {
				problems.add("Unknown condition " + c.type());
			} else if (type == ConditionType.MODULE_ENABLED && modules.find(c.arg()).isEmpty()) {
				problems.add("Unknown module " + c.arg());
			} else if (type == ConditionType.ENVIRONMENT_IS && environment(c.arg()) == null) {
				problems.add("Environment must be MENU, SINGLEPLAYER or MULTIPLAYER");
			}
		}

		for (Step a : w.actions()) {
			ActionType type = actionType(a.type());

			if (type == null) {
				problems.add("Unknown action " + a.type());
				continue;
			}

			switch (type) {
				case ENABLE_MODULE, DISABLE_MODULE, TOGGLE_MODULE -> {
					if (modules.find(a.arg()).isEmpty()) {
						problems.add("Unknown module " + a.arg());
					}
				}
				case SWITCH_PROFILE -> {
					if (!ProfileManager.isValidId(a.arg())) {
						problems.add("Invalid profile id " + a.arg());
					}
				}
				case RUN_COMMAND -> {
					if (a.arg().startsWith("workflow.")) {
						problems.add("Workflows cannot start other workflows through RUN_COMMAND");
					}
				}
				case NOTIFY -> {
					if (a.arg().isBlank()) {
						problems.add("Notification needs a title");
					}
				}
				case SET_VARIABLE -> {
					if (a.arg().isBlank()) {
						problems.add("Variable needs a name");
					}
				}
			}
		}

		return problems;
	}

	private static ConditionType conditionType(String name) {
		try {
			return ConditionType.valueOf(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static ActionType actionType(String name) {
		try {
			return ActionType.valueOf(name);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static GameContext.Environment environment(String name) {
		try {
			return GameContext.Environment.valueOf(name.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	// ---------------------------------------------------------------- execution

	public void fire(Trigger trigger) {
		for (Workflow w : List.copyOf(workflows)) {
			if (w.enabled() && w.trigger() == trigger) {
				run(w, trigger.label());
			}
		}
	}

	/** Runs a workflow now if its conditions hold. Returns true if actions ran. */
	public boolean run(Workflow w, String cause) {
		if (depth >= MAX_DEPTH) {
			record(w, "skipped: nested automation limit reached (" + cause + ")", false);
			return false;
		}

		depth++;

		try {
			for (Step c : w.conditions()) {
				if (!holds(c)) {
					record(w, "conditions not met (" + c.type() + " " + c.arg() + ")", true);
					return false;
				}
			}

			List<String> results = new ArrayList<>();

			for (Step a : w.actions()) {
				results.add(execute(a));
			}

			record(w, cause + ": " + String.join(", ", results), true);
			return true;
		} catch (RuntimeException e) {
			logger.error("Workflow " + w.name() + " failed", e);
			record(w, "failed: " + e.getMessage(), false);
			return false;
		} finally {
			depth--;
		}
	}

	boolean holds(Step c) {
		GameContext ctx = context.current();
		ConditionType type = conditionType(c.type());

		if (type == null) {
			return false;
		}

		return switch (type) {
			case ENVIRONMENT_IS -> ctx.environment() == environment(c.arg());
			case WORLD_MATCHES -> new ProfileRule(null, c.arg(), null, "x").matches(ctx);
			case GAME_MODE_IS -> ctx.gameMode().equalsIgnoreCase(c.arg());
			case DIMENSION_IS -> ctx.dimension().equals(c.arg()) || ctx.dimension().equals("minecraft:" + c.arg());
			case MODULE_ENABLED -> modules.find(c.arg()).map(m -> m.isEnabled()).orElse(false);
			case PROFILE_IS -> profiles.active().equals(c.arg());
			case VARIABLE_EQUALS -> c.arg2().equals(variables.getOrDefault(c.arg(), ""));
		};
	}

	private String execute(Step a) {
		ActionType type = actionType(a.type());

		if (type == null) {
			return "unknown action " + a.type();
		}

		return switch (type) {
			case ENABLE_MODULE -> a.arg() + " " + modules.enable(a.arg());
			case DISABLE_MODULE -> a.arg() + (modules.disable(a.arg()) ? " disabled" : " already off");
			case TOGGLE_MODULE -> modules.find(a.arg()).map(m -> m.isEnabled() ? (modules.disable(a.arg()) ? a.arg() + " disabled" : "")
					: a.arg() + " " + modules.enable(a.arg())).orElse("unknown module " + a.arg());
			case SWITCH_PROFILE -> profiles.switchTo(a.arg()) ? "profile " + a.arg() : "profile unchanged";
			case NOTIFY -> {
				notifications.info(a.arg(), a.arg2());
				yield "notified";
			}
			case RUN_COMMAND -> a.arg().startsWith("workflow.") ? "refused" : (commands.execute(a.arg()) ? "ran " + a.arg() : "command unavailable: " + a.arg());
			case SET_VARIABLE -> {
				variables.put(a.arg(), a.arg2());
				yield a.arg() + "=" + a.arg2();
			}
		};
	}

	private void record(Workflow w, String message, boolean ok) {
		synchronized (log) {
			log.addFirst(new LogEntry(clock.millis(), w.name(), message, ok));

			while (log.size() > LOG_SIZE) {
				log.removeLast();
			}
		}
	}

	public List<LogEntry> log() {
		synchronized (log) {
			return List.copyOf(log);
		}
	}

	public Map<String, String> variables() {
		return Map.copyOf(variables);
	}

	/** Template from the specification: creative mode → Building profile + notification. */
	public static Workflow creativeBuildingTemplate() {
		return new Workflow(newId(), "Creative → Building profile", true, Trigger.GAME_MODE_CHANGE,
				List.of(new Step("GAME_MODE_IS", "creative", "")),
				List.of(new Step("SWITCH_PROFILE", "building", ""), new Step("NOTIFY", "Automation", "Building profile active")));
	}
}
