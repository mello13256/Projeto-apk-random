package dev.phantom.core;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

import dev.phantom.core.config.ConfigurationManager;
import dev.phantom.core.config.GlobalSettings;
import dev.phantom.core.config.LoadReport;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.permission.PermissionManager;
import dev.phantom.core.service.ServiceRegistry;

/**
 * Composition root. Contains no Minecraft types, so the whole core boots and is tested
 * without the game; the Fabric layer only adapts game hooks onto it.
 */
public final class PhantomCore {
	private final PhantomLogger logger;
	private final EventBus events;
	private final ServiceRegistry services = new ServiceRegistry();
	private final PermissionManager permissions;
	private final ModuleManager modules;
	private final GlobalSettings global = new GlobalSettings();
	private final ConfigurationManager config;
	private boolean started;

	public PhantomCore(Path configFile, PhantomLogger logger, Clock clock) {
		this.logger = Objects.requireNonNull(logger, "logger");
		this.events = new EventBus(logger);
		this.permissions = new PermissionManager(events);
		this.modules = new ModuleManager(events, services, permissions, logger);
		this.config = new ConfigurationManager(configFile, modules, global, logger, clock);

		services.register(EventBus.class, events);
		services.register(PermissionManager.class, permissions);
		services.register(ModuleManager.class, modules);
		services.register(GlobalSettings.class, global);
		services.register(ConfigurationManager.class, config);
	}

	public void registerModule(Module module) {
		modules.register(module);
	}

	/** Initializes modules and applies the saved configuration. */
	public LoadReport start() {
		if (started) {
			throw new IllegalStateException("PHANTOM core already started");
		}

		started = true;
		modules.initializeAll();
		LoadReport report = config.load();
		logger.info("PHANTOM core started: " + modules.modules().size() + " module(s), config " + report.outcome());
		return report;
	}

	/** Saves configuration; failures are logged, never thrown into the game loop. */
	public boolean save() {
		try {
			config.save();
			return true;
		} catch (IOException e) {
			logger.error("Failed to save PHANTOM configuration to " + config.file(), e);
			return false;
		}
	}

	public void shutdown() {
		if (started) {
			save();
			modules.shutdown();
		}
	}

	public EventBus events() {
		return events;
	}

	public ServiceRegistry services() {
		return services;
	}

	public PermissionManager permissions() {
		return permissions;
	}

	public ModuleManager modules() {
		return modules;
	}

	public GlobalSettings global() {
		return global;
	}

	public ConfigurationManager config() {
		return config;
	}
}
