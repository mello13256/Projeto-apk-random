package dev.phantom.core.building;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Counts blocks by name (air excluded by the caller) and lists them most-common first. */
public final class BlockTally {
	public record Entry(String block, long count) {
	}

	private final Map<String, Long> counts = new HashMap<>();
	private long total;

	public void add(String block) {
		counts.merge(block, 1L, Long::sum);
		total++;
	}

	public long total() {
		return total;
	}

	public List<Entry> sorted() {
		List<Entry> out = new ArrayList<>();
		counts.forEach((k, v) -> out.add(new Entry(k, v)));
		out.sort((a, b) -> a.count() != b.count() ? Long.compare(b.count(), a.count()) : a.block().compareTo(b.block()));
		return out;
	}

	/** Stacks of 64 plus remainder, e.g. "3 stacks + 12". */
	public static String stacks(long count) {
		long stacks = count / 64;
		long rest = count % 64;
		return stacks == 0 ? Long.toString(rest) : rest == 0 ? stacks + (stacks == 1 ? " stack" : " stacks") : stacks + (stacks == 1 ? " stack + " : " stacks + ") + rest;
	}
}
