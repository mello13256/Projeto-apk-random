package dev.phantom.core;

import java.util.ArrayList;
import java.util.List;

/** Test logger that keeps every message so tests can assert on warnings and errors. */
public final class RecordingLogger implements PhantomLogger {
	public final List<String> infos = new ArrayList<>();
	public final List<String> warnings = new ArrayList<>();
	public final List<String> errors = new ArrayList<>();

	@Override
	public void info(String message) {
		infos.add(message);
	}

	@Override
	public void warn(String message) {
		warnings.add(message);
	}

	@Override
	public void error(String message, Throwable error) {
		errors.add(message);
	}
}
