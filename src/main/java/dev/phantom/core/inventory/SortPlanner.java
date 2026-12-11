package dev.phantom.core.inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Plans an inventory sort as a sequence of swaps. Each call looks at the live slot contents and returns the
 * next swap, so the plan stays correct even when the server or a merge changes something in between.
 * Order: items grouped by id (alphabetical), larger stacks first, empty slots last.
 */
public final class SortPlanner {
	/** Contents of one slot of the region being sorted; {@code id} is empty for an empty slot. */
	public record Content(String id, int count) {
		public boolean empty() {
			return id == null || id.isEmpty() || count <= 0;
		}
	}

	public record Swap(int from, int to) {
	}

	private static final Comparator<Content> ORDER = Comparator.<Content, Boolean>comparing(Content::empty)
			.thenComparing(c -> c.empty() ? "" : c.id())
			.thenComparing(Comparator.comparingInt(Content::count).reversed());

	private SortPlanner() {
	}

	public static List<Content> target(List<Content> current) {
		List<Content> sorted = new ArrayList<>(current);
		sorted.sort(ORDER);
		return sorted;
	}

	/** Next swap to perform (indices into {@code current}), or null when the region is sorted. */
	public static Swap next(List<Content> current) {
		List<Content> target = target(current);

		for (int i = 0; i < current.size(); i++) {
			Content want = target.get(i);
			Content have = current.get(i);

			if (sameKind(want, have)) {
				continue;
			}

			int best = -1;

			for (int j = i + 1; j < current.size(); j++) {
				Content c = current.get(j);

				if (sameKind(want, c) && (best < 0 || c.count() > current.get(best).count())) {
					best = j;
				}
			}

			return best < 0 ? null : new Swap(best, i);
		}

		return null;
	}

	private static boolean sameKind(Content a, Content b) {
		return a.empty() ? b.empty() : !b.empty() && a.id().equals(b.id());
	}

	/** Applies a swap to a copy, for tests and previews. */
	public static List<Content> apply(List<Content> current, Swap swap) {
		List<Content> out = new ArrayList<>(current);
		Content a = out.get(swap.from());
		out.set(swap.from(), out.get(swap.to()));
		out.set(swap.to(), a);
		return out;
	}
}
