package dev.phantom.client;

import org.slf4j.Logger;

import dev.phantom.core.PhantomLogger;

/** Routes core log output to the game's SLF4J logger (latest.log). */
final class Slf4jPhantomLogger implements PhantomLogger {
	private final Logger logger;

	Slf4jPhantomLogger(Logger logger) {
		this.logger = logger;
	}

	@Override
	public void info(String message) {
		logger.info(message);
	}

	@Override
	public void warn(String message) {
		logger.warn(message);
	}

	@Override
	public void error(String message, Throwable error) {
		logger.error(message, error);
	}
}
