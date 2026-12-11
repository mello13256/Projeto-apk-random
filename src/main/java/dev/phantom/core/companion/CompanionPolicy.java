package dev.phantom.core.companion;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Server owner's decision per capability. Rules: {@code "everyone"}, {@code "ops"}, {@code "none"}
 * or a list of player names (case-insensitive). Unknown or missing capabilities are denied.
 *
 * <pre>{"capabilities": {"phantom.movement.flight": {"allow": "ops"}, "phantom.utility.auto_tool": {"allow": ["Meln"]}}}</pre>
 */
public final class CompanionPolicy {
	public sealed interface Rule permits Everyone, OpsOnly, Nobody, Players {
	}

	public record Everyone() implements Rule {
	}

	public record OpsOnly() implements Rule {
	}

	public record Nobody() implements Rule {
	}

	public record Players(Set<String> names) implements Rule {
		public Players {
			Set<String> lower = new HashSet<>();
			names.forEach(n -> lower.add(n.toLowerCase(Locale.ROOT)));
			names = Set.copyOf(lower);
		}
	}

	private final Map<String, Rule> rules;

	public CompanionPolicy(Map<String, Rule> rules) {
		this.rules = Map.copyOf(rules);
	}

	public Map<String, Rule> rules() {
		return rules;
	}

	/** Secure default: every known capability is listed but denied until the owner changes it. */
	public static CompanionPolicy denyAll(Iterable<String> capabilities) {
		Map<String, Rule> map = new LinkedHashMap<>();
		capabilities.forEach(c -> map.put(c, new Nobody()));
		return new CompanionPolicy(map);
	}

	public Set<String> grantedFor(String playerName, boolean isOp) {
		Set<String> granted = new HashSet<>();
		String name = playerName.toLowerCase(Locale.ROOT);

		rules.forEach((capability, rule) -> {
			boolean allowed = switch (rule) {
				case Everyone e -> true;
				case OpsOnly o -> isOp;
				case Nobody n -> false;
				case Players p -> p.names().contains(name);
			};

			if (allowed) {
				granted.add(capability);
			}
		});

		return granted;
	}

	/** Parses a policy; invalid entries are reported in {@code problems} and treated as denied. */
	public static CompanionPolicy parse(JsonObject root, List<String> problems) {
		Map<String, Rule> map = new LinkedHashMap<>();

		if (!root.has("capabilities") || !root.get("capabilities").isJsonObject()) {
			problems.add("missing 'capabilities' object");
			return new CompanionPolicy(map);
		}

		for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("capabilities").entrySet()) {
			Rule rule = parseRule(entry.getValue());

			if (rule == null) {
				problems.add("invalid rule for " + entry.getKey() + " (use \"everyone\", \"ops\", \"none\" or a list of names)");
				rule = new Nobody();
			}

			map.put(entry.getKey(), rule);
		}

		return new CompanionPolicy(map);
	}

	private static Rule parseRule(JsonElement element) {
		if (!element.isJsonObject() || !element.getAsJsonObject().has("allow")) {
			return null;
		}

		JsonElement allow = element.getAsJsonObject().get("allow");

		if (allow.isJsonArray()) {
			Set<String> names = new HashSet<>();

			for (JsonElement e : allow.getAsJsonArray()) {
				if (!e.isJsonPrimitive()) {
					return null;
				}

				names.add(e.getAsString());
			}

			return new Players(names);
		}

		if (!allow.isJsonPrimitive()) {
			return null;
		}

		return switch (allow.getAsString().toLowerCase(Locale.ROOT)) {
			case "everyone" -> new Everyone();
			case "ops" -> new OpsOnly();
			case "none" -> new Nobody();
			default -> null;
		};
	}

	public JsonObject toJson() {
		JsonObject caps = new JsonObject();

		rules.forEach((capability, rule) -> {
			JsonObject o = new JsonObject();

			switch (rule) {
				case Everyone e -> o.addProperty("allow", "everyone");
				case OpsOnly op -> o.addProperty("allow", "ops");
				case Nobody n -> o.addProperty("allow", "none");
				case Players p -> {
					JsonArray names = new JsonArray();
					p.names().stream().sorted().forEach(names::add);
					o.add("allow", names);
				}
			}

			caps.add(capability, o);
		});

		JsonObject root = new JsonObject();
		root.add("capabilities", caps);
		return root;
	}
}
