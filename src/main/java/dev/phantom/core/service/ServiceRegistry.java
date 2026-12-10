package dev.phantom.core.service;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Typed service locator. Modules talk to shared services through interfaces registered here
 * instead of referencing each other directly.
 */
public final class ServiceRegistry {
	private final Map<Class<?>, Object> services = new ConcurrentHashMap<>();

	public <T> void register(Class<T> type, T implementation) {
		Objects.requireNonNull(type, "type");
		Objects.requireNonNull(implementation, "implementation");

		if (!type.isInstance(implementation)) {
			throw new IllegalArgumentException(implementation.getClass().getName() + " does not implement " + type.getName());
		}

		Object previous = services.putIfAbsent(type, implementation);

		if (previous != null) {
			throw new IllegalStateException("Service already registered: " + type.getName());
		}
	}

	public <T> Optional<T> get(Class<T> type) {
		return Optional.ofNullable(services.get(type)).map(type::cast);
	}

	public <T> T require(Class<T> type) {
		return get(type).orElseThrow(() -> new IllegalStateException("Missing required service: " + type.getName()));
	}

	public boolean contains(Class<?> type) {
		return services.containsKey(type);
	}
}
