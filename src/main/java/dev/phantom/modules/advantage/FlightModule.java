package dev.phantom.modules.advantage;

import dev.phantom.core.advantage.AbilityBridge;
import dev.phantom.core.notify.NotificationCenter;

/**
 * Authorized flight. The server grants the ability (singleplayer: integrated server; multiplayer:
 * the Phantom Server Companion), so movement stays legitimate from the server's point of view.
 */
public final class FlightModule extends AdvantageModules.AdvantageModule {
	public static final String ID = "advantage.flight";

	public FlightModule() {
		super(AdvantageModules.descriptor(ID, "Authorized Flight",
				"Asks the server to allow creative-style flight (double-tap jump). Removed again when disabled or when authorization ends.",
				AdvantageModules.FLIGHT));
	}

	@Override
	protected void onEnable() {
		if (!context().services().require(AbilityBridge.class).setMayFly(true)) {
			context().services().require(NotificationCenter.class).warn("Authorized Flight", "The server could not apply flight.");
		}
	}

	@Override
	protected void onDisable() {
		context().services().get(AbilityBridge.class).ifPresent(bridge -> bridge.setMayFly(false));
	}
}
