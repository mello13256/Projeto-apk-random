package dev.phantom.client.advantage;

import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

import dev.phantom.core.advantage.AbilityBridge;

/**
 * Singleplayer: changes the ability on the integrated server thread, exactly as /gamemode or a
 * command would. Multiplayer: not possible without the Phantom Server Companion (planned), so the
 * request is refused instead of faking client-side flight.
 */
public final class ClientAbilityBridge implements AbilityBridge {
	@Override
	public boolean setMayFly(boolean allowed) {
		Minecraft mc = Minecraft.getInstance();

		if (mc.player == null || !mc.hasSingleplayerServer() || mc.getSingleplayerServer() == null) {
			return false;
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
