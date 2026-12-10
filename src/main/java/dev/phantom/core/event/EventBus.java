package dev.phantom.core.event;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import dev.phantom.core.PhantomLogger;

/**
 * Type-based synchronous event bus.
 *
 * <ul>
 *   <li>Listeners registered for a supertype or interface also receive subtypes.</li>
 *   <li>Order: priority first, then registration order.</li>
 *   <li>A throwing listener is logged and isolated; the remaining listeners still run.</li>
 *   <li>Cancelled {@link Cancellable} events are not delivered to later listeners.</li>
 *   <li>Dispatch arrays are cached per event class and rebuilt only when listeners change,
 *       so posting does not allocate in the steady state.</li>
 * </ul>
 */
public final class EventBus {
	private static final Listener<?>[] NO_LISTENERS = new Listener<?>[0];

	private final Map<Class<?>, CopyOnWriteArrayList<Listener<?>>> listeners = new ConcurrentHashMap<>();
	private final Map<Class<?>, Listener<?>[]> dispatchCache = new ConcurrentHashMap<>();
	private final Map<Class<?>, List<Class<?>>> hierarchyCache = new ConcurrentHashMap<>();
	private final AtomicLong order = new AtomicLong();
	private final PhantomLogger logger;

	public EventBus(PhantomLogger logger) {
		this.logger = Objects.requireNonNull(logger, "logger");
	}

	public <T> Subscription subscribe(Class<T> type, Consumer<? super T> handler) {
		return subscribe(type, EventPriority.NORMAL, handler);
	}

	public <T> Subscription subscribe(Class<T> type, EventPriority priority, Consumer<? super T> handler) {
		Objects.requireNonNull(type, "type");
		Objects.requireNonNull(priority, "priority");
		Objects.requireNonNull(handler, "handler");

		Listener<T> listener = new Listener<>(type, handler, priority, order.getAndIncrement());
		listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(listener);
		dispatchCache.clear();
		return listener.subscription(this);
	}

	/**
	 * Delivers the event to every matching listener and returns it, so callers can read
	 * results such as cancellation.
	 */
	public <T> T post(T event) {
		Objects.requireNonNull(event, "event");
		Listener<?>[] targets = dispatchCache.computeIfAbsent(event.getClass(), this::buildDispatch);
		Cancellable cancellable = event instanceof Cancellable c ? c : null;

		for (Listener<?> listener : targets) {
			if (cancellable != null && cancellable.isCancelled()) {
				break;
			}

			try {
				listener.deliver(event);
			} catch (RuntimeException e) {
				logger.error("Event listener failed for " + event.getClass().getSimpleName(), e);
			}
		}

		return event;
	}

	public int listenerCount(Class<?> type) {
		List<Listener<?>> list = listeners.get(type);
		return list == null ? 0 : list.size();
	}

	private void remove(Listener<?> listener) {
		List<Listener<?>> list = listeners.get(listener.type());

		if (list != null && list.remove(listener)) {
			dispatchCache.clear();
		}
	}

	private Listener<?>[] buildDispatch(Class<?> eventClass) {
		List<Listener<?>> collected = new ArrayList<>();

		for (Class<?> type : hierarchy(eventClass)) {
			List<Listener<?>> list = listeners.get(type);

			if (list != null) {
				collected.addAll(list);
			}
		}

		if (collected.isEmpty()) {
			return NO_LISTENERS;
		}

		Listener<?>[] array = collected.toArray(NO_LISTENERS);
		Arrays.sort(array, Comparator.<Listener<?>>comparingInt(l -> l.priority().ordinal()).thenComparingLong(Listener::order));
		return array;
	}

	private List<Class<?>> hierarchy(Class<?> root) {
		return hierarchyCache.computeIfAbsent(root, start -> {
			Set<Class<?>> seen = new LinkedHashSet<>();
			Deque<Class<?>> queue = new ArrayDeque<>();
			queue.add(start);

			while (!queue.isEmpty()) {
				Class<?> current = queue.poll();

				if (current == null || !seen.add(current)) {
					continue;
				}

				if (current.getSuperclass() != null) {
					queue.add(current.getSuperclass());
				}

				queue.addAll(Arrays.asList(current.getInterfaces()));
			}

			return List.copyOf(seen);
		});
	}

	private record Listener<T>(Class<T> type, Consumer<? super T> handler, EventPriority priority, long order) {
		void deliver(Object event) {
			handler.accept(type.cast(event));
		}

		Subscription subscription(EventBus bus) {
			AtomicBoolean active = new AtomicBoolean(true);
			Listener<T> self = this;

			return new Subscription() {
				@Override
				public void close() {
					if (active.compareAndSet(true, false)) {
						bus.remove(self);
					}
				}

				@Override
				public boolean isActive() {
					return active.get();
				}
			};
		}
	}
}
