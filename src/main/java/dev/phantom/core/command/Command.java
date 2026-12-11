package dev.phantom.core.command;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Something the command palette can run. {@code available} hides commands that do not apply in
 * the current state (e.g. "Add waypoint here" outside a world).
 */
public record Command(String id, String title, String category, List<String> keywords, Runnable action, BooleanSupplier available) {
	public Command {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(title, "title");
		Objects.requireNonNull(category, "category");
		keywords = List.copyOf(keywords);
		Objects.requireNonNull(action, "action");
		available = available == null ? () -> true : available;
	}

	public static Command of(String id, String title, String category, Runnable action) {
		return new Command(id, title, category, List.of(), action, null);
	}
}
