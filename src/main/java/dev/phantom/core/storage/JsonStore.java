package dev.phantom.core.storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import dev.phantom.core.PhantomLogger;

/**
 * Small JSON document on disk (waypoints, palette history, approvals, ...). Reads never throw:
 * an unreadable file is logged and treated as empty, and is overwritten on the next save.
 */
public final class JsonStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private final Path file;
	private final PhantomLogger logger;

	public JsonStore(Path file, PhantomLogger logger) {
		this.file = Objects.requireNonNull(file, "file");
		this.logger = Objects.requireNonNull(logger, "logger");
	}

	public Path file() {
		return file;
	}

	public JsonObject read() {
		if (!Files.exists(file)) {
			return new JsonObject();
		}

		try {
			JsonElement element = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));

			if (element != null && element.isJsonObject()) {
				return element.getAsJsonObject();
			}

			logger.warn("Ignoring " + file.getFileName() + ": root is not an object");
		} catch (IOException | JsonParseException e) {
			logger.warn("Ignoring unreadable " + file.getFileName() + ": " + e.getMessage());
		}

		return new JsonObject();
	}

	public boolean write(JsonObject root) {
		try {
			AtomicFiles.write(file, GSON.toJson(root));
			return true;
		} catch (IOException e) {
			logger.error("Failed to write " + file, e);
			return false;
		}
	}
}
