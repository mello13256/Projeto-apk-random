package dev.phantom.client;

import java.nio.file.Path;
import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;

import dev.phantom.client.hud.HudEssentialsRenderer;
import dev.phantom.client.ui.clickgui.PhantomScreen;
import dev.phantom.core.PhantomCore;
import dev.phantom.modules.hud.HudEssentialsModule;

/**
 * Fabric entrypoint. Adapts game hooks onto {@link PhantomCore}; contains no feature logic.
 */
public final class PhantomClient implements ClientModInitializer {
	public static final String MOD_ID = "phantom";
	private static final Logger LOGGER = LoggerFactory.getLogger("PHANTOM");

	private static PhantomCore core;
	private static KeyMapping openGuiKey;

	@Override
	public void onInitializeClient() {
		Path configFile = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID).resolve("phantom.json");
		core = new PhantomCore(configFile, new Slf4jPhantomLogger(LOGGER), Clock.systemUTC());

		HudEssentialsModule hudEssentials = new HudEssentialsModule();
		core.registerModule(hudEssentials);
		core.start();

		registerKeyMappings();
		HudElementRegistry.addLast(id("hud_essentials"), new HudEssentialsRenderer(hudEssentials, core.global()));

		ClientTickEvents.END_CLIENT_TICK.register(PhantomClient::onEndTick);
		// Capability grants never outlive the connection that produced them.
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> core.permissions().revokeAll());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> core.shutdown());
	}

	private static void registerKeyMappings() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		openGuiKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.phantom.open_gui", InputConstants.KEY_RSHIFT, category),
				KeyMappingContext.IN_GAME);
	}

	private static void onEndTick(Minecraft client) {
		while (openGuiKey.consumeClick()) {
			if (client.gui.screen() == null) {
				client.gui.setScreen(new PhantomScreen(core));
			}
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static PhantomCore core() {
		return core;
	}
}
