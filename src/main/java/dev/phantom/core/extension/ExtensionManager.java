package dev.phantom.core.extension;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import com.google.gson.JsonObject;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.command.CommandRegistry;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.notify.NotificationCenter;
import dev.phantom.core.storage.JsonStore;

/**
 * Discovers, validates and (after explicit user approval) loads extensions.
 *
 * <p>Approval is stored per extension <em>and version</em>: an update must be approved again.
 * Approving or revoking takes effect on the next start, because modules can only be registered
 * before the module system initializes. At runtime an extension can be deactivated, which disables
 * all of its modules.</p>
 */
public final class ExtensionManager {
	public static final int API_VERSION = 1;

	public enum Status {
		LOADED,
		PENDING_APPROVAL,
		INCOMPATIBLE,
		MISSING_DEPENDENCY,
		FAILED
	}

	public record Candidate(ExtensionDescriptor descriptor, Supplier<PhantomExtension> factory) {
	}

	public record Entry(ExtensionDescriptor descriptor, Status status, String detail, List<String> modules) {
	}

	private final JsonStore approvals;
	private final ModuleManager modules;
	private final EventBus events;
	private final NotificationCenter notifications;
	private final CommandRegistry commands;
	private final PhantomLogger logger;
	private final Map<String, Entry> entries = new LinkedHashMap<>();
	private final Map<String, ExtensionContext> contexts = new LinkedHashMap<>();

	public ExtensionManager(JsonStore approvals, ModuleManager modules, EventBus events, NotificationCenter notifications, CommandRegistry commands, PhantomLogger logger) {
		this.approvals = Objects.requireNonNull(approvals, "approvals");
		this.modules = modules;
		this.events = events;
		this.notifications = notifications;
		this.commands = commands;
		this.logger = logger;
	}

	/** Must run before {@link ModuleManager#initializeAll()}. Dependencies are loaded first. */
	public void load(Collection<Candidate> candidates) {
		Map<String, Candidate> byId = new LinkedHashMap<>();
		candidates.forEach(candidate -> byId.put(candidate.descriptor().id(), candidate));
		JsonObject approved = approvals.read();

		for (Candidate candidate : byId.values()) {
			load(candidate, byId, approved, new ArrayList<>());
		}

		long pending = entries.values().stream().filter(entry -> entry.status() == Status.PENDING_APPROVAL).count();

		if (pending > 0) {
			notifications.info("Extensions", pending + " extension(s) waiting for approval in PHANTOM > Extensions");
		}
	}

	private Status load(Candidate candidate, Map<String, Candidate> byId, JsonObject approved, List<String> chain) {
		ExtensionDescriptor descriptor = candidate.descriptor();
		Entry existing = entries.get(descriptor.id());

		if (existing != null) {
			return existing.status();
		}

		if (chain.contains(descriptor.id())) {
			return record(descriptor, Status.MISSING_DEPENDENCY, "dependency cycle: " + String.join(" -> ", chain));
		}

		if (descriptor.apiVersion() != API_VERSION) {
			return record(descriptor, Status.INCOMPATIBLE, "needs PHANTOM extension API " + descriptor.apiVersion() + ", this build provides " + API_VERSION);
		}

		chain.add(descriptor.id());

		for (String dependency : descriptor.dependencies()) {
			Candidate dep = byId.get(dependency);

			if (dep == null || load(dep, byId, approved, chain) != Status.LOADED) {
				return record(descriptor, Status.MISSING_DEPENDENCY, "requires extension " + dependency);
			}
		}

		if (!isApproved(approved, descriptor)) {
			return record(descriptor, Status.PENDING_APPROVAL, "not approved yet");
		}

		ExtensionContext context = new ExtensionContext(descriptor, modules, events, notifications, commands);

		try {
			candidate.factory().get().onRegister(context);
		} catch (RuntimeException | LinkageError e) {
			context.closeSubscriptions();
			logger.error("Extension " + descriptor.id() + " failed to register", e);
			return record(descriptor, Status.FAILED, e.getClass().getSimpleName() + ": " + e.getMessage());
		}

		contexts.put(descriptor.id(), context);
		entries.put(descriptor.id(), new Entry(descriptor, Status.LOADED, "", context.registeredModules()));
		logger.info("Loaded extension " + descriptor.id() + " " + descriptor.version());
		return Status.LOADED;
	}

	private Status record(ExtensionDescriptor descriptor, Status status, String detail) {
		entries.put(descriptor.id(), new Entry(descriptor, status, detail, List.of()));

		if (status != Status.PENDING_APPROVAL) {
			logger.warn("Extension " + descriptor.id() + ": " + status + " (" + detail + ")");
		}

		return status;
	}

	private static boolean isApproved(JsonObject approved, ExtensionDescriptor descriptor) {
		return approved.has(descriptor.id()) && approved.get(descriptor.id()).isJsonPrimitive()
				&& approved.get(descriptor.id()).getAsString().equals(descriptor.version());
	}

	public List<Entry> entries() {
		return List.copyOf(entries.values());
	}

	/** Approves the exact installed version. Takes effect on the next start. */
	public boolean approve(String id) {
		Entry entry = entries.get(id);

		if (entry == null) {
			return false;
		}

		JsonObject approved = approvals.read();
		approved.addProperty(id, entry.descriptor().version());
		return approvals.write(approved);
	}

	/** Removes approval. The extension will not load on the next start; its modules are disabled now. */
	public boolean revoke(String id) {
		JsonObject approved = approvals.read();
		boolean removed = approved.remove(id) != null;
		deactivate(id);
		return removed && approvals.write(approved);
	}

	/** Disables every module of a loaded extension and drops its event subscriptions. */
	public void deactivate(String id) {
		Entry entry = entries.get(id);
		ExtensionContext context = contexts.get(id);

		if (entry == null || context == null) {
			return;
		}

		entry.modules().forEach(modules::disable);
		context.closeSubscriptions();
	}
}
