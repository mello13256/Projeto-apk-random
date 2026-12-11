package dev.phantom.core.inventory;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Search expression for inventory slots.
 *
 * <ul>
 *   <li>{@code dia sword} – every word must appear in the display name, the registry id or the tooltip</li>
 *   <li>{@code @create} – items whose id namespace starts with {@code create}</li>
 *   <li>{@code -wood} – excludes items matching {@code wood}</li>
 *   <li>{@code "oak log"} – quoted phrase matched as a whole</li>
 * </ul>
 * Matching ignores case and accents, so {@code espada} finds "Espada de Diamante" and {@code pocao} finds "Poção".
 */
public final class ItemQuery {
	private static final ItemQuery EMPTY = new ItemQuery(List.of(), List.of(), List.of());

	private final List<String> include;
	private final List<String> exclude;
	private final List<String> namespaces;

	private ItemQuery(List<String> include, List<String> exclude, List<String> namespaces) {
		this.include = include;
		this.exclude = exclude;
		this.namespaces = namespaces;
	}

	public static ItemQuery parse(String raw) {
		if (raw == null || raw.isBlank()) {
			return EMPTY;
		}

		List<String> include = new ArrayList<>();
		List<String> exclude = new ArrayList<>();
		List<String> namespaces = new ArrayList<>();

		for (String token : tokenize(raw)) {
			boolean negate = token.startsWith("-") && token.length() > 1;
			String body = negate ? token.substring(1) : token;

			if (body.startsWith("@") && body.length() > 1 && !negate) {
				namespaces.add(normalize(body.substring(1)));
			} else if (!body.isEmpty() && !body.equals("@")) {
				(negate ? exclude : include).add(normalize(body));
			}
		}

		return new ItemQuery(List.copyOf(include), List.copyOf(exclude), List.copyOf(namespaces));
	}

	private static List<String> tokenize(String raw) {
		List<String> tokens = new ArrayList<>();
		StringBuilder current = new StringBuilder();
		boolean quoted = false;

		for (int i = 0; i < raw.length(); i++) {
			char ch = raw.charAt(i);

			if (ch == '"') {
				quoted = !quoted;
			} else if (Character.isWhitespace(ch) && !quoted) {
				if (!current.isEmpty()) {
					tokens.add(current.toString());
					current.setLength(0);
				}
			} else {
				current.append(ch);
			}
		}

		if (!current.isEmpty()) {
			tokens.add(current.toString());
		}

		return tokens;
	}

	/** Lower case, accents stripped, underscores read as spaces (so ids match natural words). */
	static String normalize(String text) {
		String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
		StringBuilder out = new StringBuilder(decomposed.length());

		for (int i = 0; i < decomposed.length(); i++) {
			char ch = decomposed.charAt(i);

			if (Character.getType(ch) != Character.NON_SPACING_MARK) {
				out.append(ch == '_' ? ' ' : ch);
			}
		}

		return out.toString().toLowerCase(Locale.ROOT);
	}

	public boolean isEmpty() {
		return include.isEmpty() && exclude.isEmpty() && namespaces.isEmpty();
	}

	public boolean matches(ItemInfo item) {
		if (item == null || isEmpty()) {
			return false;
		}

		String haystack = normalize(item.name()) + "\n" + normalize(item.id()) + "\n" + normalize(item.details());

		for (String word : include) {
			if (!haystack.contains(word)) {
				return false;
			}
		}

		for (String word : exclude) {
			if (haystack.contains(word)) {
				return false;
			}
		}

		if (!namespaces.isEmpty()) {
			String ns = normalize(item.namespace());
			return namespaces.stream().anyMatch(ns::startsWith);
		}

		return true;
	}
}
