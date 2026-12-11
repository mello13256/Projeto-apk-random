package dev.phantom.client;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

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
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import dev.phantom.client.ext.ExtensionDiscovery;
import dev.phantom.client.game.BuiltinCommands;
import dev.phantom.client.game.GameTracker;
import dev.phantom.client.ui.ClientHost;
import dev.phantom.client.ui.GuiCanvas;
import dev.phantom.core.PhantomCore;
import dev.phantom.core.compat.CompatibilityManager;
import dev.phantom.core.compat.ModInfo;
import dev.phantom.modules.hud.HudEssentialsModule;
import dev.phantom.modules.hud.NotificationsModule;

/** Fabric entrypoint. Adapts game hooks onto {@link PhantomCore}; contains no feature logic. */
public final class PhantomClient implements ClientModInitializer {
	public static final String MOD_ID = "phantom";
	private static final Logger LOGGER = LoggerFactory.getLogger("PHANTOM");

	private static PhantomCore core;
	private static ClientHost host;
	private static GameTracker tracker;
	private static KeyMapping openKey;
	private static KeyMapping paletteKey;
	private static KeyMapping hudEditorKey;
	private static dev.phantom.client.game.EntityScanner entityScanner;
	private static dev.phantom.client.advantage.AutoToolController autoTool;
	private static dev.phantom.client.map.MapSampler mapSampler;
	private static dev.phantom.client.world.ChunkScanner chunkScanner;
	private static dev.phantom.client.camera.CameraController cameraController;
	private static dev.phantom.client.combat.CombatTracker combatTracker;
	private static dev.phantom.client.advantage.AutoFishController autoFishController;
	private static dev.phantom.client.replay.PathController pathController;
	private static dev.phantom.modules.camera.CameraStudioModule cameraModule;
	private static KeyMapping zoomKey;

	@Override
	public void onInitializeClient() {
		Slf4jPhantomLogger logger = new Slf4jPhantomLogger(LOGGER);
		core = new PhantomCore(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID), logger, Clock.systemUTC());
		core.setCompatibility(new CompatibilityManager(minecraftVersion(), loadedMods()));

		core.registerModule(new HudEssentialsModule());
		core.registerModule(new NotificationsModule());
		core.registerModule(new dev.phantom.modules.performance.PerformanceLabModule());
		var waypointsModule = new dev.phantom.modules.world.WaypointsModule();
		core.registerModule(waypointsModule);
		var building = new dev.phantom.modules.building.BuildingSuiteModule();
		core.registerModule(building);
		var chunkDiagnostics = new dev.phantom.modules.performance.ChunkDiagnosticsModule();
		core.registerModule(chunkDiagnostics);
		var minimap = new dev.phantom.modules.world.MinimapModule();
		core.registerModule(minimap);
		var observer = new dev.phantom.modules.entities.EntityObserverModule();
		var awareness = new dev.phantom.modules.advantage.EntityAwarenessModule();
		var autoToolModule = new dev.phantom.modules.advantage.AutoToolModule();
		core.registerModule(observer);
		core.registerModule(awareness);
		core.registerModule(autoToolModule);
		core.registerModule(new dev.phantom.modules.advantage.FlightModule());
		var camera = new dev.phantom.modules.camera.CameraStudioModule();
		core.registerModule(camera);
		var combat = new dev.phantom.modules.advantage.CombatLabModule();
		core.registerModule(combat);
		var autoFish = new dev.phantom.modules.advantage.AutoFishModule();
		core.registerModule(autoFish);
		var pathModule = new dev.phantom.modules.replay.PathRecorderModule(core.pathRecorder());
		core.registerModule(pathModule);
		dev.phantom.client.ui.GuiCanvas.useModernFont(() -> core.global().modernFont.get());
		var graphicsBackend = new dev.phantom.client.graphics.VanillaGraphicsBackend();
		core.services().register(dev.phantom.core.graphics.GraphicsBackend.class, graphicsBackend);
		var inventorySearch = new dev.phantom.modules.inventory.InventorySearchModule();
		core.registerModule(inventorySearch);
		var inventorySort = new dev.phantom.modules.inventory.InventorySortModule();
		core.registerModule(inventorySort);
		core.services().register(dev.phantom.core.advantage.AbilityBridge.class, new dev.phantom.client.advantage.ClientAbilityBridge());

		core.start(ExtensionDiscovery.discover(logger));

		host = new ClientHost(core, () -> paletteKey);
		tracker = new GameTracker(core);
		entityScanner = new dev.phantom.client.game.EntityScanner(core, observer, awareness);
		autoTool = new dev.phantom.client.advantage.AutoToolController(autoToolModule);
		BuiltinCommands.register(core, host);
		dev.phantom.client.inventory.InventorySearchController.register(core, inventorySearch, inventorySort);
		mapSampler = new dev.phantom.client.map.MapSampler(core.worldMap(), minimap);
		chunkScanner = new dev.phantom.client.world.ChunkScanner(chunkDiagnostics);
		dev.phantom.client.world.BuildingController.register(core, building);
		dev.phantom.client.world.WorldOverlay.register(core, waypointsModule, building, chunkDiagnostics, pathModule);
		combatTracker = new dev.phantom.client.combat.CombatTracker(core, combat);
		autoFishController = new dev.phantom.client.advantage.AutoFishController(core, autoFish);
		pathController = new dev.phantom.client.replay.PathController(core, pathModule);
		cameraModule = camera;
		dev.phantom.client.game.CompanionClient.register(core, FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev"));
		registerKeyMappings();
		cameraController = new dev.phantom.client.camera.CameraController(core, cameraModule, zoomKey);

		GuiCanvas hudCanvas = new GuiCanvas(Minecraft.getInstance().font);
		HudElementRegistry.addLast(id("hud"), graphics -> {
			tracker.onFrame(Minecraft.getInstance());
			core.hud().render(hudCanvas.bind(graphics));
		});

		ClientTickEvents.END_CLIENT_TICK.register(PhantomClient::onEndTick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> core.shutdown());
	}

	private static void registerKeyMappings() {
		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.phantom.open_gui", InputConstants.KEY_RSHIFT, category), KeyMappingContext.IN_GAME);
		paletteKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.phantom.palette", InputConstants.KEY_GRAVE, category), KeyMappingContext.IN_GAME);
		hudEditorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.phantom.hud_editor", InputConstants.KEY_H, category), KeyMappingContext.IN_GAME);
		zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.phantom.zoom", InputConstants.KEY_C, category), KeyMappingContext.IN_GAME);
	}

	private static void onEndTick(Minecraft client) {
		tracker.onClientTick(client);
		entityScanner.tick(client);
		autoTool.tick(client);
		mapSampler.tick(client);
		chunkScanner.tick(client);
		cameraController.tick(client);
		combatTracker.tick(client);
		autoFishController.tick(client);
		pathController.tick(client);
		boolean free = client.gui.screen() == null;

		while (openKey.consumeClick()) {
			if (free) {
				host.openMainApp();
			}
		}

		while (paletteKey.consumeClick()) {
			if (free) {
				host.openPalette();
			}
		}

		while (hudEditorKey.consumeClick()) {
			if (free) {
				host.openHudEditor();
			}
		}
	}

	private static String minecraftVersion() {
		return FabricLoader.getInstance().getModContainer("minecraft")
				.map(container -> container.getMetadata().getVersion().getFriendlyString())
				.orElse(CompatibilityManager.SUPPORTED_MINECRAFT);
	}

	private static List<ModInfo> loadedMods() {
		List<ModInfo> mods = new ArrayList<>();

		for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
			var meta = container.getMetadata();
			mods.add(new ModInfo(meta.getId(), meta.getName(), meta.getVersion().getFriendlyString()));
		}

		return mods;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public static ClientHost host() {
		return host;
	}

	public static KeyMapping zoomKey() {
		return zoomKey;
	}

	public static PhantomCore core() {
		return core;
	}
}
