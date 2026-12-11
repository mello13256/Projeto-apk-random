package dev.phantom.core.command;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.storage.JsonStore;

/** Commands for the palette, with fuzzy search, recent history and favourites (persisted). */
public final class CommandRegistry {
	public static final int HISTORY = 20;

	public record Match(Command command, int score, boolean favourite) {
	}

	private final Map<String, Command> commands = new LinkedHashMap<>();
	private final List<java.util.function.Supplier<List<Command>>> providers = new ArrayList<>();
	private final Deque<String> history = new ArrayDeque<>();
	private final Set<String> favourites = new LinkedHashSet<>();
	private final JsonStore store;
	private final PhantomLogger logger;

	public CommandRegistry(JsonStore store, PhantomLogger logger) {
		this.store = store;
		this.logger = logger;
		JsonObject root = store.read();
		readList(root, "history").forEach(history::addLast);
		favourites.addAll(readList(root, "favourites"));
	}

	private static List<String> readList(JsonObject root, String key) {
		List<String> values = new ArrayList<>();

		if (root.has(key) && root.get(key).isJsonArray()) {
			for (JsonElement element : root.getAsJsonArray(key)) {
				if (element.isJsonPrimitive()) {
					values.add(element.getAsString());
				}
			}
		}

		return values;
	}

	public void register(Command command) {
		if (commands.putIfAbsent(command.id(), command) != null) {
			throw new IllegalArgumentException("Duplicate command id: " + command.id());
		}
	}

	/**
	 * Adds commands computed on demand (e.g. one "Switch to profile X" per existing profile).
	 * Evaluated on every search and execute, so they always reflect the current state.
	 */
	public void addProvider(java.util.function.Supplier<List<Command>> provider) {
		providers.add(provider);
	}

	private List<Command> all() {
		List<Command> all = new ArrayList<>(commands.values());

		for (java.util.function.Supplier<List<Command>> provider : providers) {
			all.addAll(provider.get());
		}

		return all;
	}

	public Optional<Command> find(String id) {
		Command direct = commands.get(id);
		return direct != null ? Optional.of(direct) : all().stream().filter(c -> c.id().equals(id)).findFirst();
	}

	public int size() {
		return commands.size();
	}

	/**
	 * Empty query: favourites, then recent commands, then the rest. Otherwise fuzzy matches over
	 * title, category and keywords; favourites and recently used commands get a small boost.
	 */
	public List<Match> search(String query, int limit) {
		List<Match> results = new ArrayList<>();
		List<String> recent = new ArrayList<>(history);

		for (Command command : all()) {
			if (!command.available().getAsBoolean()) {
				continue;
			}

			boolean favourite = favourites.contains(command.id());
			int score;

			if (query.isBlank()) {
				int recentIndex = recent.indexOf(command.id());
				score = (favourite ? 1000 : 0) + (recentIndex >= 0 ? 500 - recentIndex : 0);
			} else {
				score = FuzzyMatcher.score(query, command.title());
				score = Math.max(score, FuzzyMatcher.score(query, command.category() + " " + command.title()) - 2);

				for (String keyword : command.keywords()) {
					score = Math.max(score, FuzzyMatcher.score(query, keyword) - 3);
				}

				if (score < 0) {
					continue;
				}

				score += (favourite ? 6 : 0) + (recent.contains(command.id()) ? 3 : 0);
			}

			results.add(new Match(command, score, favourite));
		}

		results.sort(Comparator.comparingInt(Match::score).reversed().thenComparing(m -> m.command().title()));
		return results.size() > limit ? results.subList(0, limit) : results;
	}

	/** Runs a command and records it in history. Exceptions are logged, never propagated to the UI. */
	public boolean execute(String id) {
		Command command = find(id).orElse(null);

		if (command == null || !command.available().getAsBoolean()) {
			return false;
		}

		history.remove(id);
		history.addFirst(id);

		while (history.size() > HISTORY) {
			history.removeLast();
		}

		persist();

		try {
			command.action().run();
			return true;
		} catch (RuntimeException e) {
			logger.error("Command " + id + " failed", e);
			return false;
		}
	}

	public boolean toggleFavourite(String id) {
		boolean nowFavourite = favourites.add(id) || !favourites.remove(id);
		persist();
		return nowFavourite;
	}

	public boolean isFavourite(String id) {
		return favourites.contains(id);
	}

	public List<String> history() {
		return List.copyOf(history);
	}

	private void persist() {
		JsonObject root = new JsonObject();
		JsonArray h = new JsonArray();
		history.forEach(h::add);
		JsonArray f = new JsonArray();
		favourites.forEach(f::add);
		root.add("history", h);
		root.add("favourites", f);
		store.write(root);
	}
}
