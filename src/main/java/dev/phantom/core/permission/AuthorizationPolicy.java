package dev.phantom.core.permission;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

import dev.phantom.core.context.ContextChangedEvent;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.event.EventBus;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleManager;

/**
 * Decides which capability grant applies in each context:
 * <ul>
 *   <li>Menu: nothing.</li>
 *   <li>Singleplayer: the player owns the world and nobody else is affected, so every capability
 *       declared by installed modules is granted, unless the user turned that off.</li>
 *   <li>Multiplayer (including LAN and "private" servers): nothing, until the Phantom Server
 *       Companion grants capabilities through its handshake.</li>
 * </ul>
 */
public final class AuthorizationPolicy {
	public static final String SINGLEPLAYER_SOURCE = "singleplayer";
	public static final String COMPANION_PREFIX = "companion:";

	/** Grant source id for a server's companion; tied to that server so it never carries over. */
	public static String companionSource(String worldId) {
		return COMPANION_PREFIX + worldId;
	}

	private final PermissionManager permissions;
	private final ModuleManager modules;
	private final BooleanSupplier allowInSingleplayer;

	public AuthorizationPolicy(EventBus events, PermissionManager permissions, ModuleManager modules, BooleanSupplier allowInSingleplayer) {
		this.permissions = Objects.requireNonNull(permissions, "permissions");
		this.modules = Objects.requireNonNull(modules, "modules");
		this.allowInSingleplayer = Objects.requireNonNull(allowInSingleplayer, "allowInSingleplayer");
		events.subscribe(ContextChangedEvent.class, this::onContext);
	}

	private void onContext(ContextChangedEvent event) {
		GameContext previous = event.previous();
		GameContext current = event.current();

		if (!event.worldChanged() && previous.environment() == current.environment()) {
			return;
		}

		apply(current);
	}

	/** Re-evaluates the grant for a context (also used when the singleplayer setting changes). */
	public void apply(GameContext context) {
		if (context.environment() == GameContext.Environment.SINGLEPLAYER && allowInSingleplayer.getAsBoolean()) {
			permissions.applyGrant(new CapabilityGrant(SINGLEPLAYER_SOURCE, declaredCapabilities()));
		} else if (!context.inWorld() || !permissions.currentGrant().sourceId().equals(companionSource(context.worldId()))) {
			// Leaving a world, or joining a server: start with nothing. The companion handshake applies its own grant.
			permissions.revokeAll();
		}
	}

	/**
	 * Applies a grant received from the Phantom Server Companion of the server the player is on.
	 * Ignored outside multiplayer, so a companion can never override singleplayer or menu state.
	 */
	public boolean applyCompanionGrant(GameContext context, Set<String> capabilities) {
		if (context.environment() != GameContext.Environment.MULTIPLAYER) {
			return false;
		}

		permissions.applyGrant(new CapabilityGrant(companionSource(context.worldId()), capabilities));
		return true;
	}

	/** Union of every capability that any installed module declares. */
	public Set<String> declaredCapabilities() {
		Set<String> all = new HashSet<>();

		for (Module module : modules.modules()) {
			all.addAll(module.descriptor().requirement().capabilities());
		}

		return all;
	}
}
