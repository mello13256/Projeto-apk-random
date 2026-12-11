package dev.phantom.client.advantage;

import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

import dev.phantom.core.advantage.AbilityBridge;

/**
 * Singleplayer: changes the ability on the integrated server thread, exactly as a command would.
 * Multiplayer: asks the Phantom Server Companion, which re-checks authorization; without a
 * companion the request is refused instead of faking client-side flight.
 */
public final class ClientAbilityBridge implements AbilityBridge {
	@Override
	public boolean setMayFly(boolean allowed) {
		Minecraft mc = Minecraft.getInstance();

		if (mc.player == null) {
			return false;
		}

		if (!mc.hasSingleplayerServer() || mc.getSingleplayerServer() == null) {
			// Multiplayer: the Server Companion applies (and re-checks) it.
			return dev.phantom.client.game.CompanionClient.requestAbility("flight", allowed);
		}

		var uuid = mc.player.getUUID();
		var server = mc.getSingleplayerServer();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);

			if (player == null || player.isCreative() || player.isSpectator()) {
				return;
			}

			player.getAbilities().mayfly = allowed;

			if (!allowed) {
				player.getAbilities().flying = false;
			}

			player.onUpdateAbilities();
		});
		return true;
	}
}
