package dev.phantom.core.module;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import dev.phantom.core.event.EventPriority;
import dev.phantom.core.event.Subscription;
import dev.phantom.core.setting.Setting;
import dev.phantom.core.setting.SettingContainer;

/**
 * Base class for every PHANTOM module.
 *
 * <p>Lifecycle (driven only by {@link ModuleManager}): register → initialize → enable/disable → shutdown.
 * Event listeners added with {@link #listen} while enabling are closed automatically on disable,
 * so a module cannot leak listeners.</p>
 */
public abstract class Module {
	private final ModuleDescriptor descriptor;
	private final SettingContainer settings = new SettingContainer();
	private final List<Subscription> enabledSubscriptions = new ArrayList<>();
	private ModuleContext context;
	private volatile boolean enabled;

	protected Module(ModuleDescriptor descriptor) {
		this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
	}

	public final ModuleDescriptor descriptor() {
		return descriptor;
	}

	public final String id() {
		return descriptor.id();
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final SettingContainer settings() {
		return settings;
	}

	/** Declares a setting. Only allowed before initialization (normally in the constructor). */
	protected final <S extends Setting<?>> S addSetting(S setting) {
		if (context != null) {
			throw new IllegalStateException("Settings must be declared before initialization: " + id());
		}

		return settings.add(setting);
	}

	protected final ModuleContext context() {
		if (context == null) {
			throw new IllegalStateException("Module not initialized: " + id());
		}

		return context;
	}

	/** Subscribes for as long as the module stays enabled. Call from {@link #onEnable}. */
	protected final <T> void listen(Class<T> type, Consumer<? super T> handler) {
		listen(type, EventPriority.NORMAL, handler);
	}

	protected final <T> void listen(Class<T> type, EventPriority priority, Consumer<? super T> handler) {
		if (!enabled) {
			throw new IllegalStateException("listen() is only valid while enabling or enabled: " + id());
		}

		enabledSubscriptions.add(context().events().subscribe(type, priority, handler));
	}

	protected void onInitialize() {
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	final void initialize(ModuleContext moduleContext) {
		this.context = Objects.requireNonNull(moduleContext, "moduleContext");
		onInitialize();
	}

	/** Runs onEnable; on failure everything registered so far is rolled back and the error rethrown. */
	final void enableInternal() {
		enabled = true;

		try {
			onEnable();
		} catch (RuntimeException e) {
			enabled = false;
			closeSubscriptions();
			throw e;
		}
	}

	/** Always leaves the module disabled and listener-free, even if onDisable throws. */
	final void disableInternal() {
		try {
			onDisable();
		} finally {
			enabled = false;
			closeSubscriptions();
		}
	}

	private void closeSubscriptions() {
		enabledSubscriptions.forEach(Subscription::close);
		enabledSubscriptions.clear();
	}
}
