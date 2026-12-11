package dev.phantom.core;

import java.nio.file.Path;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import dev.phantom.core.command.CommandRegistry;
import dev.phantom.core.compat.CompatibilityManager;
import dev.phantom.core.config.ConfigurationManager;
import dev.phantom.core.config.GlobalSettings;
import dev.phantom.core.config.LoadReport;
import dev.phantom.core.context.ContextEngine;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.extension.ExtensionManager;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.notify.NotificationCenter;
import dev.phantom.core.permission.AuthorizationPolicy;
import dev.phantom.core.permission.PermissionManager;
import dev.phantom.core.profile.ProfileManager;
import dev.phantom.core.service.ServiceRegistry;
import dev.phantom.core.storage.JsonStore;
import dev.phantom.core.ui.PhantomTheme;

/**
 * Composition root. Contains no Minecraft types, so the whole core boots and is tested
 * without the game; the Fabric layer only adapts game hooks onto it.
 *
 * <p>Startup order: extensions register their modules → modules initialize → configuration is
 * applied → profile rules load. Everything is also published in the {@link ServiceRegistry}.</p>
 */
public final class PhantomCore {
	private final Path configDir;
	private final PhantomLogger logger;
	private final Clock clock;
	private final EventBus events;
	private final ServiceRegistry services = new ServiceRegistry();
	private final PermissionManager permissions;
	private final ModuleManager modules;
	private final GlobalSettings global = new GlobalSettings();
	private final ConfigurationManager config;
	private final ContextEngine context;
	private final NotificationCenter notifications;
	private final CommandRegistry commands;
	private final ProfileManager profiles;
	private final ExtensionManager extensions;
	private final HudManager hud;
	private final AuthorizationPolicy authorization;
	private final dev.phantom.core.world.WaypointStore waypoints;
	private final dev.phantom.core.map.WorldMap worldMap;
	private final dev.phantom.core.replay.PathRecorder pathRecorder;
	private final dev.phantom.core.automation.AutomationEngine automation;
	private final dev.phantom.core.perf.Profiler profiler = new dev.phantom.core.perf.Profiler();
	private final dev.phantom.core.perf.FrameTimeRecorder frameTimes = new dev.phantom.core.perf.FrameTimeRecorder(600);
	private final dev.phantom.core.perf.MetricsHistory metrics = new dev.phantom.core.perf.MetricsHistory();
	private CompatibilityManager compatibility = new CompatibilityManager(CompatibilityManager.SUPPORTED_MINECRAFT, List.of());
	private boolean started;

	public PhantomCore(Path configDir, PhantomLogger logger, Clock clock) {
		this.configDir = Objects.requireNonNull(configDir, "configDir");
		this.logger = Objects.requireNonNull(logger, "logger");
		this.clock = Objects.requireNonNull(clock, "clock");
		this.events = new EventBus(logger);
		this.permissions = new PermissionManager(events);
		this.modules = new ModuleManager(events, services, permissions, logger);
		this.config = new ConfigurationManager(configDir.resolve("phantom.json"), modules, global, logger, clock);
		this.context = new ContextEngine(events);
		this.notifications = new NotificationCenter(events, clock);
		this.commands = new CommandRegistry(new JsonStore(configDir.resolve("palette.json"), logger), logger);
		this.profiles = new ProfileManager(configDir.resolve("profiles"), config, events, notifications, logger);
		this.hud = new HudManager(logger);
		this.waypoints = new dev.phantom.core.world.WaypointStore(configDir.resolve("worlds"), events, logger);
		this.worldMap = new dev.phantom.core.map.WorldMap(configDir.resolve("worlds"), events, logger);
		this.pathRecorder = new dev.phantom.core.replay.PathRecorder(configDir.resolve("replays"), logger);
		this.automation = new dev.phantom.core.automation.AutomationEngine(new JsonStore(configDir.resolve("workflows.json"), logger), events, modules,
				profiles, context, notifications, commands, clock, logger);
		this.authorization = new AuthorizationPolicy(events, permissions, modules, global.singleplayerAuthorization::get);
		this.extensions = new ExtensionManager(new JsonStore(configDir.resolve("extensions.json"), logger), modules, events, notifications, commands, logger);

		services.register(EventBus.class, events);
		services.register(PermissionManager.class, permissions);
		services.register(ModuleManager.class, modules);
		services.register(GlobalSettings.class, global);
		services.register(ConfigurationManager.class, config);
		services.register(ContextEngine.class, context);
		services.register(NotificationCenter.class, notifications);
		services.register(CommandRegistry.class, commands);
		services.register(ProfileManager.class, profiles);
		services.register(ExtensionManager.class, extensions);
		services.register(HudManager.class, hud);
		services.register(AuthorizationPolicy.class, authorization);
		services.register(dev.phantom.core.world.WaypointStore.class, waypoints);
		services.register(dev.phantom.core.map.WorldMap.class, worldMap);
		services.register(dev.phantom.core.replay.PathRecorder.class, pathRecorder);
		services.register(dev.phantom.core.automation.AutomationEngine.class, automation);
		services.register(dev.phantom.core.entity.EntityObservations.class, new dev.phantom.core.entity.EntityObservations());
		services.register(dev.phantom.core.perf.Profiler.class, profiler);
		services.register(dev.phantom.core.perf.FrameTimeRecorder.class, frameTimes);
		hud.setProfiler(profiler);
		PhantomTheme.bindAccent(global.accentColor::get);
	}

	public void registerModule(Module module) {
		modules.register(module);
	}

	public void setCompatibility(CompatibilityManager compatibility) {
		this.compatibility = Objects.requireNonNull(compatibility, "compatibility");
	}

	public LoadReport start() {
		return start(List.of());
	}

	/** Loads approved extensions, initializes modules, applies saved configuration and profile rules. */
	public LoadReport start(Collection<ExtensionManager.Candidate> extensionCandidates) {
		if (started) {
			throw new IllegalStateException("PHANTOM core already started");
		}

		started = true;
		extensions.load(extensionCandidates);
		modules.initializeAll();
		LoadReport report = config.load();
		profiles.load();
		global.refreshTheme();
		automation.load();

		if (report.outcome() == LoadReport.Outcome.RECOVERED) {
			notifications.warn("Configuration recovered", "The config file was unreadable; defaults applied and the original was backed up.");
		}

		logger.info("PHANTOM core started: " + modules.modules().size() + " module(s), config " + report.outcome() + ", profile " + profiles.active());
		return report;
	}

	/** Saves configuration; failures are logged, never thrown into the game loop. */
	public boolean save() {
		return config.saveQuietly();
	}

	public void shutdown() {
		if (started) {
			save();
			modules.shutdown();
		}

		worldMap.close();
	}

	public Path configDir() {
		return configDir;
	}

	public Clock clock() {
		return clock;
	}

	public PhantomLogger logger() {
		return logger;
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

	public ContextEngine context() {
		return context;
	}

	public NotificationCenter notifications() {
		return notifications;
	}

	public CommandRegistry commands() {
		return commands;
	}

	public ProfileManager profiles() {
		return profiles;
	}

	public ExtensionManager extensions() {
		return extensions;
	}

	public dev.phantom.core.perf.Profiler profiler() {
		return profiler;
	}

	public dev.phantom.core.perf.MetricsHistory metrics() {
		return metrics;
	}

	public dev.phantom.core.perf.FrameTimeRecorder frameTimes() {
		return frameTimes;
	}

	public dev.phantom.core.automation.AutomationEngine automation() {
		return automation;
	}

	public dev.phantom.core.replay.PathRecorder pathRecorder() {
		return pathRecorder;
	}

	public dev.phantom.core.map.WorldMap worldMap() {
		return worldMap;
	}

	public dev.phantom.core.world.WaypointStore waypoints() {
		return waypoints;
	}

	public AuthorizationPolicy authorization() {
		return authorization;
	}

	public HudManager hud() {
		return hud;
	}

	public CompatibilityManager compatibility() {
		return compatibility;
	}
}
