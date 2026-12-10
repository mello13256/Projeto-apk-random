package dev.phantom.core.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleManager;

/**
 * Persists global and per-module configuration as a single JSON document.
 *
 * <pre>{@code
 * {
 *   "schema_version": 1,
 *   "global":  { "accent_color": "#A78BFA", ... },
 *   "modules": { "hud.essentials": { "enabled": true, "settings": { ... } } }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Writes are atomic (temp file + move), so a crash mid-save cannot truncate the config.</li>
 *   <li>An unreadable file is moved to {@code <name>.corrupt-<timestamp>.json} and defaults apply.</li>
 *   <li>Invalid individual values fall back to their default and are reported; the rest still loads.</li>
 *   <li>Entries for modules that are not installed (e.g. a removed extension) are preserved on save.</li>
 *   <li>Capability grants are never stored here (see {@code PermissionManager}).</li>
 * </ul>
 */
public final class ConfigurationManager {
	public static final int SCHEMA_VERSION = 1;
	private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

	private final Path file;
	private final ModuleManager modules;
	private final GlobalSettings global;
	private final PhantomLogger logger;
	private final Clock clock;
	private final Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private JsonObject preservedModules = new JsonObject();

	public ConfigurationManager(Path file, ModuleManager modules, GlobalSettings global, PhantomLogger logger, Clock clock) {
		this.file = Objects.requireNonNull(file, "file");
		this.modules = Objects.requireNonNull(modules, "modules");
		this.global = Objects.requireNonNull(global, "global");
		this.logger = Objects.requireNonNull(logger, "logger");
		this.clock = Objects.requireNonNull(clock, "clock");
	}

	public Path file() {
		return file;
	}

	/** Loads the config file, recovering from corruption. Modules must already be initialized. */
	public LoadReport load() {
		List<String> warnings = new ArrayList<>();

		if (!Files.exists(file)) {
			applyDefaults();
			return new LoadReport(LoadReport.Outcome.FRESH, warnings, Optional.empty());
		}

		JsonObject root;

		try {
			root = parseRoot(Files.readString(file, StandardCharsets.UTF_8));
		} catch (IOException | ConfigException e) {
			Optional<Path> backup = moveAside();
			warnings.add("Configuration unreadable (" + e.getMessage() + "); defaults applied"
					+ backup.map(p -> ", original kept at " + p.getFileName()).orElse(""));
			logger.warn(warnings.get(warnings.size() - 1));
			applyDefaults();
			return new LoadReport(LoadReport.Outcome.RECOVERED, warnings, backup);
		}

		applyDocument(root, warnings);
		warnings.forEach(logger::warn);
		return new LoadReport(LoadReport.Outcome.LOADED, warnings, Optional.empty());
	}

	public void save() throws IOException {
		writeAtomically(file, gson.toJson(buildDocument()));
	}

	public void exportTo(Path target) throws IOException {
		writeAtomically(target, gson.toJson(buildDocument()));
	}

	/**
	 * Imports a previously exported file. Structural problems abort the import with nothing changed;
	 * individual bad values are reset to their defaults and returned as warnings.
	 */
	public List<String> importFrom(Path source) throws IOException, ConfigException {
		JsonObject root = parseRoot(Files.readString(source, StandardCharsets.UTF_8));
		List<String> warnings = new ArrayList<>();
		applyDocument(root, warnings);
		return warnings;
	}

	private JsonObject parseRoot(String text) throws ConfigException {
		JsonElement element;

		try {
			element = JsonParser.parseString(text);
		} catch (JsonParseException e) {
			throw new ConfigException("malformed JSON", e);
		}

		if (element == null || !element.isJsonObject()) {
			throw new ConfigException("root is not a JSON object");
		}

		JsonObject root = element.getAsJsonObject();

		if (!root.has("schema_version") || !root.get("schema_version").isJsonPrimitive()
				|| !root.getAsJsonPrimitive("schema_version").isNumber()) {
			throw new ConfigException("missing schema_version");
		}

		for (String section : List.of("global", "modules")) {
			if (root.has(section) && !root.get(section).isJsonObject()) {
				throw new ConfigException("'" + section + "' is not an object");
			}
		}

		return root;
	}

	private void applyDocument(JsonObject root, List<String> warnings) {
		int version = root.get("schema_version").getAsInt();

		if (version > SCHEMA_VERSION) {
			warnings.add("Configuration was written by a newer PHANTOM (schema " + version + "); unknown fields are ignored");
		}

		global.container().resetAll();

		if (root.has("global")) {
			global.container().loadJson(root.getAsJsonObject("global"), "global", warnings);
		}

		JsonObject moduleSection = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
		preservedModules = new JsonObject();

		for (Map.Entry<String, JsonElement> entry : moduleSection.entrySet()) {
			// Keep entries we cannot apply (module not installed or unavailable) so they survive a save.
			if (modules.find(entry.getKey()).isEmpty() || !modules.isReady(entry.getKey())) {
				preservedModules.add(entry.getKey(), entry.getValue().deepCopy());
			}
		}

		for (Module module : modules.modules()) {
			if (!modules.isReady(module.id())) {
				continue;
			}

			module.settings().resetAll();
			boolean wantEnabled = module.descriptor().enabledByDefault();
			JsonElement element = moduleSection.get(module.id());

			if (element != null) {
				if (!element.isJsonObject()) {
					warnings.add("Entry for module " + module.id() + " is not an object; defaults used");
				} else {
					JsonObject entry = element.getAsJsonObject();

					if (entry.has("settings") && entry.get("settings").isJsonObject()) {
						module.settings().loadJson(entry.getAsJsonObject("settings"), module.id(), warnings);
					}

					if (entry.has("enabled")) {
						JsonElement flag = entry.get("enabled");

						if (flag.isJsonPrimitive() && flag.getAsJsonPrimitive().isBoolean()) {
							wantEnabled = flag.getAsBoolean();
						} else {
							warnings.add("Invalid 'enabled' flag for " + module.id() + "; default used");
						}
					}
				}
			}

			applyEnabled(module, wantEnabled, warnings);
		}
	}

	private void applyDefaults() {
		global.container().resetAll();
		preservedModules = new JsonObject();

		for (Module module : modules.modules()) {
			if (modules.isReady(module.id())) {
				module.settings().resetAll();
				applyEnabled(module, module.descriptor().enabledByDefault(), new ArrayList<>());
			}
		}
	}

	private void applyEnabled(Module module, boolean wantEnabled, List<String> warnings) {
		if (wantEnabled) {
			ModuleManager.EnableResult result = modules.enable(module.id());

			if (!result.isEnabledAfterwards()) {
				warnings.add("Module " + module.id() + " could not be enabled: " + result);
			}
		} else {
			modules.disable(module.id());
		}
	}

	private JsonObject buildDocument() {
		JsonObject root = new JsonObject();
		root.addProperty("schema_version", SCHEMA_VERSION);
		root.add("global", global.container().toJson());

		JsonObject moduleSection = preservedModules.deepCopy();

		for (Module module : modules.modules()) {
			if (!modules.isReady(module.id())) {
				continue;
			}

			JsonObject entry = new JsonObject();
			entry.addProperty("enabled", module.isEnabled());

			if (!module.settings().isEmpty()) {
				entry.add("settings", module.settings().toJson());
			}

			moduleSection.add(module.id(), entry);
		}

		root.add("modules", moduleSection);
		return root;
	}

	private void writeAtomically(Path target, String content) throws IOException {
		Path parent = target.toAbsolutePath().getParent();
		Files.createDirectories(parent);
		Path temp = Files.createTempFile(parent, target.getFileName().toString(), ".tmp");

		try {
			Files.writeString(temp, content, StandardCharsets.UTF_8);

			try {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
			}
		} finally {
			Files.deleteIfExists(temp);
		}
	}

	private Optional<Path> moveAside() {
		String name = file.getFileName().toString();
		String base = name.endsWith(".json") ? name.substring(0, name.length() - 5) : name;
		Path backup = file.resolveSibling(base + ".corrupt-" + BACKUP_STAMP.format(clock.instant()) + ".json");

		try {
			Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
			return Optional.of(backup);
		} catch (IOException e) {
			logger.error("Could not back up corrupted configuration " + file, e);
			return Optional.empty();
		}
	}
}
