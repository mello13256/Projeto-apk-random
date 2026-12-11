package dev.phantom.core.perf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Accumulates time spent in PHANTOM code per owner (module event listeners, HUD widgets).
 * Two {@code System.nanoTime()} calls per measured section; no allocation after the first call.
 */
public final class Profiler {
	public record Entry(String owner, long calls, long totalNanos, double averageMicros) {
	}

	private static final class Counter {
		final LongAdder calls = new LongAdder();
		final LongAdder nanos = new LongAdder();
	}

	private final Map<String, Counter> counters = new ConcurrentHashMap<>();
	private volatile long since = System.nanoTime();

	public void record(String owner, long nanos) {
		Counter counter = counters.computeIfAbsent(owner, k -> new Counter());
		counter.calls.increment();
		counter.nanos.add(nanos);
	}

	/** Most expensive first. */
	public List<Entry> entries() {
		List<Entry> list = new ArrayList<>();

		counters.forEach((owner, c) -> {
			long calls = c.calls.sum();
			long nanos = c.nanos.sum();
			list.add(new Entry(owner, calls, nanos, calls == 0 ? 0 : nanos / 1000.0 / calls));
		});

		list.sort(Comparator.comparingLong(Entry::totalNanos).reversed());
		return list;
	}

	/** Seconds covered by the current counters. */
	public double windowSeconds() {
		return (System.nanoTime() - since) / 1e9;
	}

	public void reset() {
		counters.clear();
		since = System.nanoTime();
	}
}
