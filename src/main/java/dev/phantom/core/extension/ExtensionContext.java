package dev.phantom.core.extension;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import dev.phantom.core.command.Command;
import dev.phantom.core.command.CommandRegistry;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.event.Subscription;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.notify.NotificationCenter;

/** The only API an extension receives. Each call checks the matching declared permission. */
public final class ExtensionContext {
	private final ExtensionDescriptor descriptor;
	private final ModuleManager modules;
	private final EventBus events;
	private final NotificationCenter notifications;
	private final CommandRegistry commands;
	private final List<String> registeredModules = new ArrayList<>();
	private final List<Subscription> subscriptions = new ArrayList<>();

	ExtensionContext(ExtensionDescriptor descriptor, ModuleManager modules, EventBus events, NotificationCenter notifications, CommandRegistry commands) {
		this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
		this.modules = modules;
		this.events = events;
		this.notifications = notifications;
		this.commands = commands;
	}

	public ExtensionDescriptor descriptor() {
		return descriptor;
	}

	public void registerModule(Module module) {
		require(ExtensionPermission.MODULES);

		if (!module.id().startsWith(descriptor.id() + ".")) {
			throw new IllegalArgumentException("Extension modules must be namespaced as '" + descriptor.id() + ".<name>': " + module.id());
		}

		modules.register(module);
		registeredModules.add(module.id());
	}

	public <T> void subscribe(Class<T> type, Consumer<? super T> handler) {
		require(ExtensionPermission.EVENTS);
		subscriptions.add(events.subscribe(type, handler));
	}

	public void notify(String title, String message) {
		require(ExtensionPermission.NOTIFICATIONS);
		notifications.info(descriptor.name() + ": " + title, message);
	}

	public void registerCommand(Command command) {
		require(ExtensionPermission.COMMANDS);

		if (!command.id().startsWith(descriptor.id() + ".")) {
			throw new IllegalArgumentException("Extension commands must be namespaced as '" + descriptor.id() + ".<name>'");
		}

		commands.register(command);
	}

	List<String> registeredModules() {
		return List.copyOf(registeredModules);
	}

	void closeSubscriptions() {
		subscriptions.forEach(Subscription::close);
		subscriptions.clear();
	}

	private void require(ExtensionPermission permission) {
		if (!descriptor.permissions().contains(permission)) {
			throw new IllegalStateException("Extension " + descriptor.id() + " did not declare permission " + permission);
		}
	}
}
