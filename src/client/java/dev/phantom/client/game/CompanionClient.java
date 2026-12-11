package dev.phantom.client.game;

import net.minecraft.client.Minecraft;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.companion.CompanionProtocol;
import dev.phantom.net.PhantomPayloads;

/** Client half of the companion handshake: says hello on multiplayer servers and applies grants. */
public final class CompanionClient {
	private CompanionClient() {
	}

	public static void register(PhantomCore core, String clientVersion) {
		ClientPlayNetworking.registerGlobalReceiver(PhantomPayloads.Capabilities.TYPE, (payload, context) ->
				CompanionProtocol.decodeCapabilities(payload.json()).ifPresent(caps -> {
					Minecraft mc = Minecraft.getInstance();
					// The context engine updates on ticks; make sure it reflects this server before applying.
					core.context().update(GameTracker.context(mc));

					if (core.authorization().applyCompanionGrant(core.context().current(), caps.granted())) {
						core.notifications().info("Server authorization",
								caps.granted().isEmpty() ? "This server grants no PHANTOM capabilities" : caps.granted().size() + " capability(ies) granted");
					}
				}));

		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> {
			// Singleplayer authorization is decided locally; only real servers get a hello.
			if (!client.hasSingleplayerServer() && ClientPlayNetworking.canSend(PhantomPayloads.Hello.TYPE)) {
				ClientPlayNetworking.send(new PhantomPayloads.Hello(CompanionProtocol.encode(new CompanionProtocol.Hello(CompanionProtocol.VERSION, clientVersion))));
			}
		});
	}

	/** Asks the companion to apply an ability. Returns false when the server has no companion. */
	public static boolean requestAbility(String ability, boolean enabled) {
		if (!ClientPlayNetworking.canSend(PhantomPayloads.Ability.TYPE)) {
			return false;
		}

		ClientPlayNetworking.send(new PhantomPayloads.Ability(CompanionProtocol.encode(new CompanionProtocol.AbilityRequest(ability, enabled))));
		return true;
	}
}
