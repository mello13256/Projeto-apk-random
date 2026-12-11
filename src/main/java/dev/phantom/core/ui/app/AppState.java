package dev.phantom.core.ui.app;

import java.util.LinkedHashSet;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.phantom.core.storage.JsonStore;

/** UI state that survives closing the screen and restarts: last page, filters, favourite modules. */
public final class AppState {
	public enum Page {
		DASHBOARD("Dashboard"),
		MODULES("Modules"),
		WORLD("World"),
		PERFORMANCE("Performance"),
		AUTOMATION("Automation"),
		PROFILES("Profiles"),
		EXTENSIONS("Extensions"),
		SETTINGS("Settings");

		private final String title;

		Page(String title) {
			this.title = title;
		}

		public String title() {
			return title;
		}
	}

	/** Special module filter values besides a category name. */
	public static final String FILTER_ALL = "all";
	public static final String FILTER_FAVOURITES = "favourites";

	private final JsonStore store;
	private final Set<String> favouriteModules = new LinkedHashSet<>();
	public Page page = Page.DASHBOARD;
	public String moduleFilter = FILTER_ALL;
	public String search = "";
	public String openModule;

	public AppState(JsonStore store) {
		this.store = store;
		JsonObject root = store.read();

		if (root.has("page") && root.get("page").isJsonPrimitive()) {
			try {
				page = Page.valueOf(root.get("page").getAsString());
			} catch (IllegalArgumentException ignored) {
				page = Page.DASHBOARD;
			}
		}

		if (root.has("favourite_modules") && root.get("favourite_modules").isJsonArray()) {
			for (JsonElement e : root.getAsJsonArray("favourite_modules")) {
				if (e.isJsonPrimitive()) {
					favouriteModules.add(e.getAsString());
				}
			}
		}
	}

	public boolean isFavourite(String moduleId) {
		return favouriteModules.contains(moduleId);
	}

	public void toggleFavourite(String moduleId) {
		if (!favouriteModules.remove(moduleId)) {
			favouriteModules.add(moduleId);
		}

		save();
	}

	public Set<String> favourites() {
		return Set.copyOf(favouriteModules);
	}

	public void save() {
		JsonObject root = new JsonObject();
		root.addProperty("page", page.name());
		JsonArray favs = new JsonArray();
		favouriteModules.forEach(favs::add);
		root.add("favourite_modules", favs);
		store.write(root);
	}
}
