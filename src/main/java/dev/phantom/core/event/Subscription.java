package dev.phantom.core.event;

/** Handle returned by {@link EventBus#subscribe}. Closing it removes the listener; closing twice is safe. */
public interface Subscription extends AutoCloseable {
	@Override
	void close();

	boolean isActive();
}
