package dev.phantom.core.event;

/** Events implementing this stop propagating once cancelled. */
public interface Cancellable {
	boolean isCancelled();

	void setCancelled(boolean cancelled);
}
