package dev.phantom.core.notify;

import java.util.Objects;

/** A user-facing message. Posted on the event bus and kept in {@link NotificationCenter}'s history. */
public record Notification(Level level, String title, String message, long createdMillis) {
	public enum Level {
		INFO,
		SUCCESS,
		WARNING,
		ERROR
	}

	public Notification {
		Objects.requireNonNull(level, "level");
		title = Objects.requireNonNull(title, "title");
		message = message == null ? "" : message;
	}
}
