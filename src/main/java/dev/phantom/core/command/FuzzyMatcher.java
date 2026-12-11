package dev.phantom.core.command;

import java.util.Locale;

/**
 * Subsequence matcher in the style of editor command palettes. Scores reward consecutive
 * characters and matches at word starts; -1 means no match.
 */
public final class FuzzyMatcher {
	private FuzzyMatcher() {
	}

	public static int score(String query, String candidate) {
		if (query.isEmpty()) {
			return 0;
		}

		String q = query.toLowerCase(Locale.ROOT);
		String c = candidate.toLowerCase(Locale.ROOT);
		int score = 0;
		int qi = 0;
		int previous = -2;

		for (int ci = 0; ci < c.length() && qi < q.length(); ci++) {
			if (c.charAt(ci) != q.charAt(qi)) {
				continue;
			}

			score += 1;

			if (ci == previous + 1) {
				score += 5;
			}

			if (ci == 0 || !Character.isLetterOrDigit(c.charAt(ci - 1))) {
				score += 8;
			}

			previous = ci;
			qi++;
		}

		if (qi < q.length()) {
			return -1;
		}

		if (c.startsWith(q)) {
			score += 20;
		}

		return score - Math.min(c.length() / 8, 5);
	}
}
