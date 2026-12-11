package dev.phantom.client.game;

import java.util.ArrayList;
import java.util.List;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.command.Command;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleManager.EnableResult;
import dev.phantom.core.ui.app.AppHost;

/** Commands every installation has: navigation, module toggles and profile switching. */
public final class BuiltinCommands {
	private BuiltinCommands() {
	}

	public static void register(PhantomCore core, AppHost host) {
		core.commands().register(new Command("phantom.open", "Open PHANTOM", "PHANTOM", List.of("menu", "dashboard", "gui"), host::openMainApp, null));
		core.commands().register(new Command("phantom.hud_editor", "Open HUD editor", "HUD", List.of("layout", "move"), host::openHudEditor, null));
		core.commands().register(new Command("phantom.save", "Save configuration", "PHANTOM", List.of("config"), () -> {
			if (core.save()) {
				core.notifications().info("Configuration", "Saved");
			}
		}, null));

		core.commands().register(new Command("performance.report", "Save performance report", "Performance", List.of("fps", "lag", "stutter"),
				() -> dev.phantom.core.ui.app.PhantomApp.savePerformanceReport(core), null));

		core.commands().register(new Command("waypoint.add_here", "Add waypoint here", "World", List.of("mark", "location", "save position"),
				() -> dev.phantom.core.ui.app.PhantomApp.addWaypointHere(core), () -> core.waypoints().isLoaded()));

		core.commands().addProvider(() -> {
			List<Command> commands = new ArrayList<>();

			for (Module module : core.modules().modules()) {
				String name = module.descriptor().displayName();
				commands.add(new Command("module.toggle." + module.id(), (module.isEnabled() ? "Disable " : "Enable ") + name,
						module.descriptor().category().displayName(), List.of(name, module.id()), () -> toggle(core, module),
						() -> core.modules().isReady(module.id())));
			}

			for (String profile : core.profiles().profiles()) {
				commands.add(new Command("profile.switch." + profile, "Switch profile: " + profile, "Profiles", List.of("profile " + profile),
						() -> core.profiles().switchTo(profile), () -> !profile.equals(core.profiles().active())));
			}

			for (var workflow : core.automation().workflows()) {
				commands.add(new Command("workflow.run." + workflow.id(), "Run workflow: " + workflow.name(), "Automation",
						List.of("automation " + workflow.name()), () -> core.automation().run(workflow, "palette"), null));
			}

			for (var waypoint : core.waypoints().all()) {
				commands.add(new Command("waypoint.toggle." + waypoint.id(), (waypoint.visible() ? "Hide waypoint: " : "Show waypoint: ") + waypoint.name(), "World",
						List.of("waypoint " + waypoint.name()), () -> core.waypoints().update(waypoint.withVisible(!waypoint.visible())), null));
			}

			return commands;
		});
	}

	private static void toggle(PhantomCore core, Module module) {
		if (module.isEnabled()) {
			core.modules().disable(module.id());
			core.notifications().info(module.descriptor().displayName(), "Disabled");
			return;
		}

		EnableResult result = core.modules().enable(module.id());

		if (result.isEnabledAfterwards()) {
			core.notifications().info(module.descriptor().displayName(), "Enabled");
		} else {
			core.notifications().warn(module.descriptor().displayName(), result == EnableResult.RESTRICTED ? "Locked: not authorized here" : "Could not enable (" + result + ")");
		}
	}
}
