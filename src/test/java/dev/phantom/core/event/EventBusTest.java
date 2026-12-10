package dev.phantom.core.event;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import dev.phantom.core.RecordingLogger;

public class EventBusTest {
	interface Marker {
	}

	static class BaseEvent {
	}

	static final class ChildEvent extends BaseEvent implements Marker {
	}

	static final class StoppableEvent implements Cancellable {
		private boolean cancelled;

		@Override
		public boolean isCancelled() {
			return cancelled;
		}

		@Override
		public void setCancelled(boolean cancelled) {
			this.cancelled = cancelled;
		}
	}

	private final RecordingLogger logger = new RecordingLogger();
	private final EventBus bus = new EventBus(logger);

	@Test
	public void deliversToExactTypeAndReturnsSameEvent() {
		List<String> seen = new ArrayList<>();
		bus.subscribe(String.class, seen::add);

		String event = "hello";
		assertSame(event, bus.post(event));
		assertEquals(List.of("hello"), seen);
	}

	@Test
	public void supertypeAndInterfaceListenersReceiveSubtypes() {
		List<String> seen = new ArrayList<>();
		bus.subscribe(BaseEvent.class, e -> seen.add("base"));
		bus.subscribe(Marker.class, e -> seen.add("marker"));
		bus.subscribe(ChildEvent.class, e -> seen.add("child"));

		bus.post(new ChildEvent());
		assertEquals(3, seen.size());
		assertTrue(seen.containsAll(List.of("base", "marker", "child")));

		seen.clear();
		bus.post(new BaseEvent());
		assertEquals(List.of("base"), seen);
	}

	@Test
	public void priorityThenRegistrationOrder() {
		List<String> order = new ArrayList<>();
		bus.subscribe(String.class, EventPriority.LOW, e -> order.add("low"));
		bus.subscribe(String.class, EventPriority.NORMAL, e -> order.add("normal-1"));
		bus.subscribe(String.class, EventPriority.HIGHEST, e -> order.add("highest"));
		bus.subscribe(String.class, EventPriority.NORMAL, e -> order.add("normal-2"));

		bus.post("x");
		assertEquals(List.of("highest", "normal-1", "normal-2", "low"), order);
	}

	@Test
	public void throwingListenerIsIsolatedAndLogged() {
		List<String> seen = new ArrayList<>();
		bus.subscribe(String.class, EventPriority.HIGH, e -> {
			throw new IllegalStateException("boom");
		});
		bus.subscribe(String.class, seen::add);

		bus.post("still delivered");
		assertEquals(List.of("still delivered"), seen);
		assertEquals(1, logger.errors.size());
	}

	@Test
	public void closingSubscriptionStopsDeliveryAndIsIdempotent() {
		List<String> seen = new ArrayList<>();
		Subscription subscription = bus.subscribe(String.class, seen::add);
		bus.post("a");

		subscription.close();
		subscription.close();
		bus.post("b");

		assertFalse(subscription.isActive());
		assertEquals(List.of("a"), seen);
		assertEquals(0, bus.listenerCount(String.class));
	}

	@Test
	public void cancellationStopsLaterListeners() {
		List<String> seen = new ArrayList<>();
		bus.subscribe(StoppableEvent.class, EventPriority.HIGH, e -> {
			seen.add("first");
			e.setCancelled(true);
		});
		bus.subscribe(StoppableEvent.class, e -> seen.add("second"));

		assertTrue(bus.post(new StoppableEvent()).isCancelled());
		assertEquals(List.of("first"), seen);
	}

	@Test
	public void listenerAddedAfterFirstPostIsSeen() {
		List<String> seen = new ArrayList<>();
		bus.post("warm cache");
		bus.subscribe(String.class, seen::add);
		bus.post("after");
		assertEquals(List.of("after"), seen);
	}

	@Test
	public void unsubscribingDuringDispatchIsSafe() {
		List<String> seen = new ArrayList<>();
		Subscription[] holder = new Subscription[1];
		holder[0] = bus.subscribe(String.class, e -> {
			seen.add("once");
			holder[0].close();
		});

		bus.post("1");
		bus.post("2");
		assertEquals(List.of("once"), seen);
	}
}
