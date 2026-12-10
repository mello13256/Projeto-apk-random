package dev.phantom.core.module;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.permission.PermissionManager;
import dev.phantom.core.permission.PermissionState;
import dev.phantom.core.permission.PermissionsChangedEvent;
import dev.phantom.core.service.ServiceRegistry;

/**
 * Owns module registration, dependency resolution, lifecycle and permission enforcement.
 *
 * <p>Invalid modules (missing dependency, dependency cycle, failing initializer) are marked
 * {@link Availability#UNAVAILABLE} with a reason instead of crashing the client.</p>
 */
public final class ModuleManager {
	public enum Availability {
		REGISTERED,
		READY,
		UNAVAILABLE
	}

	public enum EnableResult {
		ENABLED,
		ALREADY_ENABLED,
		NOT_FOUND,
		UNAVAILABLE,
		RESTRICTED,
		DEPENDENCY_FAILED,
		FAILED;

		public boolean isEnabledAfterwards() {
			return this == ENABLED || this == ALREADY_ENABLED;
		}
	}

	private final Map<String, Module> modules = new LinkedHashMap<>();
	private final Map<String, Availability> availability = new HashMap<>();
	private final Map<String, String> unavailableReasons = new HashMap<>();
	private final List<Module> initOrder = new ArrayList<>();
	private final EventBus events;
	private final PermissionManager permissions;
	private final ModuleContext context;
	private final PhantomLogger logger;
	private boolean initialized;

	public ModuleManager(EventBus events, ServiceRegistry services, PermissionManager permissions, PhantomLogger logger) {
		this.events = Objects.requireNonNull(events, "events");
		this.permissions = Objects.requireNonNull(permissions, "permissions");
		this.logger = Objects.requireNonNull(logger, "logger");
		this.context = new ModuleContext(events, services, permissions, logger);
		events.subscribe(PermissionsChangedEvent.class, e -> enforcePermissions());
	}

	public void register(Module module) {
		Objects.requireNonNull(module, "module");

		if (initialized) {
			throw new IllegalStateException("Modules must be registered before initialization: " + module.id());
		}

		if (modules.putIfAbsent(module.id(), module) != null) {
			throw new IllegalArgumentException("Duplicate module id: " + module.id());
		}

		availability.put(module.id(), Availability.REGISTERED);
	}

	/** Resolves dependencies and initializes modules in dependency order. Call once. */
	public void initializeAll() {
		if (initialized) {
			throw new IllegalStateException("ModuleManager already initialized");
		}

		initialized = true;
		Map<String, Integer> visitState = new HashMap<>();

		for (String id : modules.keySet()) {
			resolve(id, visitState, new ArrayList<>());
		}

		for (Module module : List.copyOf(initOrder)) {
			String missing = module.descriptor().dependencies().stream().filter(dep -> !isReady(dep)).findFirst().orElse(null);

			if (missing != null) {
				markUnavailable(module.id(), "dependency unavailable: " + missing);
				continue;
			}

			try {
				module.initialize(context);
				availability.put(module.id(), Availability.READY);
			} catch (RuntimeException e) {
				markUnavailable(module.id(), "initialization failed: " + e.getMessage());
				logger.error("Module " + module.id() + " failed to initialize", e);
			}
		}
	}

	/** Depth-first topological sort. 0 = unvisited, 1 = visiting, 2 = done. */
	private boolean resolve(String id, Map<String, Integer> state, List<String> path) {
		int current = state.getOrDefault(id, 0);

		if (current == 2) {
			return availability.get(id) != Availability.UNAVAILABLE;
		}

		if (current == 1) {
			int start = path.indexOf(id);
			List<String> cycle = new ArrayList<>(path.subList(start, path.size()));
			cycle.add(id);
			for (String member : cycle) {
				markUnavailable(member, "dependency cycle: " + String.join(" -> ", cycle));
			}
			return false;
		}

		Module module = modules.get(id);
		state.put(id, 1);
		path.add(id);
		boolean ok = true;

		for (String dep : module.descriptor().dependencies()) {
			if (!modules.containsKey(dep)) {
				markUnavailable(id, "missing dependency: " + dep);
				ok = false;
			} else if (!resolve(dep, state, path)) {
				if (availability.get(id) != Availability.UNAVAILABLE) {
					markUnavailable(id, "dependency unavailable: " + dep);
				}
				ok = false;
			}
		}

		path.remove(path.size() - 1);
		state.put(id, 2);

		if (ok && availability.get(id) != Availability.UNAVAILABLE) {
			initOrder.add(module);
			return true;
		}

		return false;
	}

	private void markUnavailable(String id, String reason) {
		if (availability.get(id) != Availability.UNAVAILABLE) {
			availability.put(id, Availability.UNAVAILABLE);
			unavailableReasons.put(id, reason);
			logger.warn("Module " + id + " unavailable: " + reason);
		}
	}

	/** Enables the module, enabling its dependencies first. */
	public EnableResult enable(String id) {
		Module module = modules.get(id);

		if (module == null) {
			return EnableResult.NOT_FOUND;
		}

		if (!isReady(id)) {
			return EnableResult.UNAVAILABLE;
		}

		if (module.isEnabled()) {
			return EnableResult.ALREADY_ENABLED;
		}

		if (!permissionState(module).allowsOperation()) {
			return EnableResult.RESTRICTED;
		}

		// Dependencies are acyclic: cycles were rejected during initializeAll().
		for (String dep : module.descriptor().dependencies()) {
			if (!enable(dep).isEnabledAfterwards()) {
				return EnableResult.DEPENDENCY_FAILED;
			}
		}

		try {
			module.enableInternal();
		} catch (RuntimeException e) {
			logger.error("Module " + id + " failed to enable", e);
			return EnableResult.FAILED;
		}

		events.post(new ModuleStateChangedEvent(module, true));
		return EnableResult.ENABLED;
	}

	/** Disables the module, first disabling every enabled module that depends on it. */
	public boolean disable(String id) {
		Module module = modules.get(id);

		if (module == null || !module.isEnabled()) {
			return false;
		}

		for (Module dependent : modules.values()) {
			if (dependent.isEnabled() && dependent.descriptor().dependencies().contains(id)) {
				disable(dependent.id());
			}
		}

		try {
			module.disableInternal();
		} catch (RuntimeException e) {
			logger.error("Module " + id + " threw while disabling; it was disabled anyway", e);
		}

		events.post(new ModuleStateChangedEvent(module, false));
		return true;
	}

	/** Disables every enabled module whose permission state became RESTRICTED. */
	public void enforcePermissions() {
		for (Module module : modules.values()) {
			if (module.isEnabled() && !permissionState(module).allowsOperation()) {
				logger.warn("Disabling " + module.id() + ": authorization no longer available");
				disable(module.id());
			}
		}
	}

	/** Disables everything in reverse initialization order. */
	public void shutdown() {
		List<Module> reversed = new ArrayList<>(initOrder);
		Collections.reverse(reversed);

		for (Module module : reversed) {
			disable(module.id());
		}
	}

	public PermissionState permissionState(Module module) {
		return permissions.evaluate(module.descriptor().requirement());
	}

	public Optional<Module> find(String id) {
		return Optional.ofNullable(modules.get(id));
	}

	public Collection<Module> modules() {
		return Collections.unmodifiableCollection(modules.values());
	}

	public List<Module> byCategory(ModuleCategory category) {
		return modules.values().stream().filter(m -> m.descriptor().category() == category).toList();
	}

	public Availability availability(String id) {
		return availability.get(id);
	}

	public Optional<String> unavailableReason(String id) {
		return Optional.ofNullable(unavailableReasons.get(id));
	}

	public boolean isReady(String id) {
		return availability.get(id) == Availability.READY;
	}
}
