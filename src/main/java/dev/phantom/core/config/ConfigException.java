package dev.phantom.core.config;

/** Raised when a configuration file is structurally invalid and nothing was applied. */
public final class ConfigException extends Exception {
	private static final long serialVersionUID = 1L;

	public ConfigException(String message) {
		super(message);
	}

	public ConfigException(String message, Throwable cause) {
		super(message, cause);
	}
}
