package dev.phantom.core;

/**
 * Minimal logging abstraction so the core never depends on a logging backend.
 * The Fabric layer adapts this to SLF4J; tests use an in-memory implementation.
 */
public interface PhantomLogger {
	void info(String message);

	void warn(String message);

	void error(String message, Throwable error);

	PhantomLogger NOOP = new PhantomLogger() {
		@Override
		public void info(String message) {
		}

		@Override
		public void warn(String message) {
		}

		@Override
		public void error(String message, Throwable error) {
		}
	};
}
