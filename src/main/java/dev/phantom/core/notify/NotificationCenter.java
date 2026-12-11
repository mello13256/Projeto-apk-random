package dev.phantom.core.notify;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

import dev.phantom.core.event.EventBus;

/** Central place for user notifications. The HUD shows them as toasts; the dashboard lists history. */
public final class NotificationCenter {
	public static final int HISTORY = 50;

	private final EventBus events;
	private final Clock clock;
	private final Deque<Notification> history = new ArrayDeque<>();

	public NotificationCenter(EventBus events, Clock clock) {
		this.events = Objects.requireNonNull(events, "events");
		this.clock = Objects.requireNonNull(clock, "clock");
	}

	public Notification post(Notification.Level level, String title, String message) {
		Notification notification = new Notification(level, title, message, clock.millis());

		synchronized (history) {
			history.addFirst(notification);

			while (history.size() > HISTORY) {
				history.removeLast();
			}
		}

		events.post(notification);
		return notification;
	}

	public Notification info(String title, String message) {
		return post(Notification.Level.INFO, title, message);
	}

	public Notification warn(String title, String message) {
		return post(Notification.Level.WARNING, title, message);
	}

	/** Newest first. */
	public List<Notification> recent() {
		synchronized (history) {
			return new ArrayList<>(history);
		}
	}
}
