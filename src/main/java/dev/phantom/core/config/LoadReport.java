package dev.phantom.core.config;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** What happened while loading configuration, for logging and (later) user-facing notices. */
public record LoadReport(Outcome outcome, List<String> warnings, Optional<Path> backup) {
	public enum Outcome {
		/** No file existed; defaults were applied. */
		FRESH,
		/** File loaded (possibly with per-value warnings). */
		LOADED,
		/** File was unreadable; it was moved aside and defaults were applied. */
		RECOVERED
	}

	public LoadReport {
		warnings = List.copyOf(warnings);
	}
}
