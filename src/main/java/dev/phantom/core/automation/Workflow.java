package dev.phantom.core.automation;

import java.util.List;
import java.util.Objects;

/**
 * Declarative automation: when {@code trigger} happens and every condition holds, run the actions
 * in order. Only the fixed vocabulary below exists; there is no way to run arbitrary code.
 */
public record Workflow(String id, String name, boolean enabled, Trigger trigger, List<Step> conditions, List<Step> actions) {
	public enum Trigger {
		WORLD_JOIN("World joined"),
		WORLD_LEAVE("World left"),
		DIMENSION_CHANGE("Dimension changed"),
		GAME_MODE_CHANGE("Game mode changed"),
		PROFILE_CHANGE("Profile switched"),
		AUTHORIZATION_CHANGE("Server authorization changed"),
		MANUAL("Run manually / from palette");

		private final String label;

		Trigger(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}
	}

	public enum ConditionType {
		ENVIRONMENT_IS, WORLD_MATCHES, GAME_MODE_IS, DIMENSION_IS, MODULE_ENABLED, PROFILE_IS, VARIABLE_EQUALS
	}

	public enum ActionType {
		ENABLE_MODULE, DISABLE_MODULE, TOGGLE_MODULE, SWITCH_PROFILE, NOTIFY, RUN_COMMAND, SET_VARIABLE
	}

	/** A condition or action: a type name plus up to two string arguments. */
	public record Step(String type, String arg, String arg2) {
		public Step {
			Objects.requireNonNull(type, "type");
			arg = arg == null ? "" : arg;
			arg2 = arg2 == null ? "" : arg2;
		}
	}

	public Workflow {
		Objects.requireNonNull(id, "id");
		name = name == null || name.isBlank() ? id : name;
		Objects.requireNonNull(trigger, "trigger");
		conditions = List.copyOf(conditions);
		actions = List.copyOf(actions);
	}

	public Workflow withEnabled(boolean value) {
		return new Workflow(id, name, value, trigger, conditions, actions);
	}
}
