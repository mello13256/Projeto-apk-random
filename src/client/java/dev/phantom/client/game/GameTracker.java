package dev.phantom.client.game;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.util.FrameCounter;

/**
 * Feeds the core with game state: the {@link GameContext} once per client tick and the HUD
 * {@link GameSnapshot} once per rendered frame. Reads only what the client already has.
 */
public final class GameTracker {
	private final PhantomCore core;
	private final FrameCounter frames = new FrameCounter();
	private int lastBiomeX = Integer.MIN_VALUE;
	private int lastBiomeY;
	private int lastBiomeZ;

	public GameTracker(PhantomCore core) {
		this.core = core;
	}

	public void onClientTick(Minecraft mc) {
		core.context().update(context(mc));
	}

	static GameContext context(Minecraft mc) {
		LocalPlayer player = mc.player;

		if (player == null || mc.level == null) {
			return GameContext.MENU;
		}

		String dimension = mc.level.dimension().identifier().toString();
		String mode = mc.gameMode != null && mc.gameMode.getPlayerMode() != null
				? mc.gameMode.getPlayerMode().name().toLowerCase(Locale.ROOT) : "";

		if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
			String world = mc.getSingleplayerServer().getWorldData().getLevelName();
			return new GameContext(GameContext.Environment.SINGLEPLAYER, world, dimension, mode);
		}

		ServerData server = mc.getCurrentServer();
		return new GameContext(GameContext.Environment.MULTIPLAYER, server != null ? server.ip : "unknown", dimension, mode);
	}

	/** Called once per frame from the HUD element, before HUD widgets render. */
	public void onFrame(Minecraft mc) {
		core.global().refreshTheme();
		GameSnapshot game = core.hud().game();
		long now = System.nanoTime();
		frames.frame(now);
		core.frameTimes().frame(now);
		game.fps = mc.getFps();
		game.frameMillis = frames.averageFrameMillis();
		LocalPlayer player = mc.player;
		game.inWorld = player != null && mc.level != null;
		core.metrics().sample(System.currentTimeMillis(), game.fps, game.memoryUsedBytes(), game.pingMillis, game.inWorld ? mc.level.getEntityCount() : 0);

		if (!game.inWorld) {
			return;
		}

		game.x = player.getX();
		game.y = player.getY();
		game.z = player.getZ();
		var pos = player.blockPosition();
		game.blockX = pos.getX();
		game.blockY = pos.getY();
		game.blockZ = pos.getZ();
		game.yaw = player.getYRot();
		GameContext ctx = core.context().current();
		game.dimension = ctx.dimension();
		game.gameMode = ctx.gameMode();
		game.entityCount = mc.level.getEntityCount();
		var info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(player.getUUID()) : null;
		game.pingMillis = mc.hasSingleplayerServer() || info == null ? -1 : info.getLatency();

		// Biome lookup is a map read; refresh only when the block position changes.
		if (pos.getX() != lastBiomeX || pos.getY() != lastBiomeY || pos.getZ() != lastBiomeZ) {
			lastBiomeX = pos.getX();
			lastBiomeY = pos.getY();
			lastBiomeZ = pos.getZ();
			String name = mc.level.getBiome(pos).getRegisteredName();
			game.biome = name.startsWith("minecraft:") ? name.substring(10) : name;
		}
	}
}
