package dev.phantom.client.gametest;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import dev.phantom.client.PhantomClient;
import dev.phantom.core.PhantomCore;
import dev.phantom.core.ui.app.AppState;
import dev.phantom.modules.building.BuildingSuiteModule;
import dev.phantom.modules.inventory.InventorySearchModule;

/**
 * Runs the real game (CI: {@code runProductionClientGameTest}) and exercises PHANTOM in a singleplayer world,
 * saving screenshots of every screen. Only invoked when Fabric's client gametest mode is enabled; never in normal play.
 */
@SuppressWarnings("UnstableApiUsage")
public final class PhantomClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		// A normal (not flat) world: real terrain is what makes the minimap and map expensive.
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
			world.getConnection().waitForChunksRender();
			BlockPos p = context.computeOnClient(mc -> mc.player.blockPosition());
			int x = p.getX();
			int y = p.getY();
			int z = p.getZ();

			// Some terrain so the minimap has something to show, and items for the inventory screens.
			world.getServer().runCommand(String.format("fill %d %d %d %d %d %d water", x + 4, y - 1, z - 12, x + 14, y - 1, z - 2));
			world.getServer().runCommand(String.format("fill %d %d %d %d %d %d stone", x - 14, y - 1, z + 3, x - 4, y + 2, z + 9));
			world.getServer().runCommand(String.format("fill %d %d %d %d %d %d oak_log", x - 3, y, z - 8, x - 3, y + 4, z - 8));
			world.getServer().runCommand("give @a oak_log 64");
			world.getServer().runCommand("give @a spruce_log 17");
			world.getServer().runCommand("give @a diamond_sword");
			world.getServer().runCommand("give @a cobblestone 40");
			world.getServer().runCommand("give @a fishing_rod");
			world.getServer().runCommand("give @a birch_log 9");
			context.waitTicks(5);

			context.runOnClient(mc -> {
				PhantomCore core = PhantomClient.core();
				core.waypoints().add("Base", x + 20, y, z + 20, "minecraft:overworld", 0x55D6E8);
				core.waypoints().add("Mine", x - 30, y, z - 25, "minecraft:overworld", 0xE879F9);
				core.modules().enable("performance.chunks");
				core.modules().enable("advantage.combat_lab");
				core.modules().enable(BuildingSuiteModule.ID);
				core.modules().find(BuildingSuiteModule.ID).map(BuildingSuiteModule.class::cast).ifPresent(b -> {
					b.setCorner(1, x - 14, y - 1, z + 3);
					b.setCorner(2, x - 4, y + 2, z + 9);
				});
				core.commands().execute("replay.start");
			});

			context.getInput().lookAt(160, 20);
			context.waitTicks(140);
			context.takeScreenshot("phantom-01-hud");

			context.getInput().lookAt(new BlockPos(x - 9, y, z + 6));
			context.waitTicks(10);
			context.takeScreenshot("phantom-01b-world-overlay");
			context.getInput().lookAt(new BlockPos(x - 30, y + 1, z - 25));
			context.waitTicks(10);
			context.takeScreenshot("phantom-01c-waypoint");
			context.getInput().lookAt(160, 20);
			context.waitTicks(5);

			context.getInput().holdKey(PhantomClient.zoomKey());
			context.waitTicks(30);
			context.takeScreenshot("phantom-02-zoom");
			context.getInput().releaseKey(PhantomClient.zoomKey());
			context.waitTicks(30);

			int shot = 3;
			realInput(context);

			for (AppState.Page page : AppState.Page.values()) {
				context.runOnClient(mc -> PhantomClient.host().openPage(page));
				context.waitTicks(25);
				context.takeScreenshot(String.format("phantom-%02d-app-%s", shot++, page.name().toLowerCase()));
			}

			context.runOnClient(mc -> {
				var workflow = dev.phantom.core.automation.AutomationEngine.creativeBuildingTemplate();
				PhantomClient.core().automation().save(workflow);
				PhantomClient.core().automation().run(workflow, "test");
				PhantomClient.host().openWorkflow(workflow);
			});
			context.waitTicks(25);
			context.takeScreenshot(String.format("phantom-%02d-workflow-editor", shot++));

			// Graphics backend option: reads and writes the game's own setting (restored afterwards).
			context.runOnClient(mc -> {
				var gfx = PhantomClient.core().services().require(dev.phantom.core.graphics.GraphicsBackend.class);
				org.slf4j.LoggerFactory.getLogger("PHANTOM-TEST").info("graphics backend: active={}, preferred={}", gfx.active(), gfx.preferred());
				gfx.setPreferred(dev.phantom.core.graphics.GraphicsBackend.Choice.OPENGL);

				if (!gfx.restartNeeded()) {
					throw new AssertionError("restart should be needed after changing the backend");
				}

				PhantomClient.host().openPage(AppState.Page.SETTINGS);
			});
			context.waitTicks(10);
			context.takeScreenshot(String.format("phantom-%02d-settings-graphics", shot++));
			context.runOnClient(mc -> PhantomClient.core().services().require(dev.phantom.core.graphics.GraphicsBackend.class)
					.setPreferred(dev.phantom.core.graphics.GraphicsBackend.Choice.DEFAULT));

			context.runOnClient(mc -> PhantomClient.host().openPalette());
			context.waitTicks(10);
			context.takeScreenshot(String.format("phantom-%02d-palette", shot++));

			context.runOnClient(mc -> {
				PhantomClient.core().modules().find(InventorySearchModule.ID).map(InventorySearchModule.class::cast).ifPresent(m -> m.rememberQuery("log -birch"));
				mc.gui.setScreen(new InventoryScreen(mc.player));
			});
			context.waitTicks(10);
			context.takeScreenshot(String.format("phantom-%02d-inventory-search", shot++));
			context.setScreen(() -> null);
			context.waitTicks(5);

			context.runOnClient(mc -> PhantomClient.core().commands().execute("replay.stop"));
			context.waitTicks(5);

			// Performance phases: same walk with PHANTOM's modules off, at defaults, and all on.
			java.util.Set<String> defaults = context.computeOnClient(mc -> {
				java.util.Set<String> on = new java.util.HashSet<>();
				PhantomClient.core().modules().modules().forEach(m -> {
					if (m.isEnabled()) {
						on.add(m.descriptor().id());
					}
				});
				return on;
			});
			perfPhase(context, "all-off", mc -> PhantomClient.core().modules().modules().forEach(m -> PhantomClient.core().modules().disable(m.descriptor().id())));
			perfPhase(context, "defaults", mc -> defaults.forEach(id -> PhantomClient.core().modules().enable(id)));
			perfPhase(context, "all-on", mc -> PhantomClient.core().modules().modules().forEach(m -> PhantomClient.core().modules().enable(m.descriptor().id())));
			context.waitTicks(5);
		}
	}

	/**
	 * Clicks a sidebar tab and types into the module search with window-level mouse and keyboard input, the way a
	 * player does, and fails if the interface does not react. 26.4 numbers mouse buttons the SDL way (left = 1), and
	 * characters only arrive while text input is on, so both are checked.
	 */
	private static void realInput(ClientGameTestContext context) {
		org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger("PHANTOM-TEST");
		// Like a player at 1080p with automatic GUI scale: open with the key, then click.
		context.getInput().resizeWindow(1920, 1080);
		context.setScreen(() -> null);
		context.waitTicks(10);
		context.getInput().pressKey(InputConstants.KEY_RSHIFT);
		context.waitTicks(10);
		context.runOnClient(mc -> {
			PhantomClient.host().app().state().page = AppState.Page.DASHBOARD;
			PhantomClient.host().app().invalidate();
		});
		context.waitTicks(5);
		double[] tab = context.computeOnClient(mc -> {
			double scale = mc.getWindow().getScreenWidth() / (double) mc.gui.screen().width;
			double[] c = PhantomClient.host().app().tabCenter(AppState.Page.MODULES);
			log.info("input test: screen {} gui width {} window {} scale {} modules tab at {}", mc.gui.screen().getClass().getSimpleName(), mc.gui.screen().width,
					mc.getWindow().getScreenWidth(), scale, c == null ? "none" : c[0] + "," + c[1]);
			return c == null ? null : new double[] {c[0] * scale, c[1] * scale, scale};
		});
		context.getInput().setCursorPos(tab[0], tab[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
		AppState.Page page = context.computeOnClient(mc -> PhantomClient.host().app().state().page);
		log.info("input test: after clicking the Modules tab the page is {}", page);
		context.takeScreenshot("phantom-00-input-click-tab");

		double[] field = context.computeOnClient(mc -> PhantomClient.host().app().searchFieldCenter());
		context.getInput().setCursorPos(field[0] * tab[2], field[1] * tab[2]);
		context.waitTicks(2);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		boolean textInput = context.computeOnClient(mc -> mc.gui.screen() instanceof dev.phantom.client.ui.UiScreen ui && ui.textInputActive());
		log.info("input test: text input active after clicking the search field: {}", textInput);
		context.getInput().typeChars("hud");
		context.waitTicks(5);
		String text = context.computeOnClient(mc -> PhantomClient.host().app().searchText());
		log.info("input test: module search text after typing is '{}'", text);
		context.takeScreenshot("phantom-00-input-typed-search");

		if (page != AppState.Page.MODULES || !"hud".equals(text) || !textInput) {
			throw new AssertionError("PHANTOM interface did not react to real input: page=" + page + ", search='" + text + "', textInput=" + textInput);
		}

		context.getInput().resizeWindow(854, 480);
		context.waitTicks(5);
	}

	private static final org.slf4j.Logger PERF = org.slf4j.LoggerFactory.getLogger("PHANTOM-PERF");

	/** Walks forward for 10 s with a given module set and logs FPS plus PHANTOM's own profiler entries. */
	private static void perfPhase(ClientGameTestContext context, String name, java.util.function.Consumer<net.minecraft.client.Minecraft> setup) {
		context.runOnClient(setup::accept);
		context.runOnClient(mc -> PhantomClient.core().profiler().reset());
		context.waitTicks(40);
		context.getInput().holdKey(options -> options.keyUp);
		int samples = 0;
		long fpsSum = 0;

		for (int i = 0; i < 10; i++) {
			context.waitTicks(20);
			fpsSum += context.computeOnClient(mc -> mc.getFps());
			samples++;
		}

		context.getInput().releaseKey(options -> options.keyUp);
		double fps = (double) fpsSum / samples;
		PERF.info("phase {}: avg FPS {} ({} ms/frame)", name, String.format("%.1f", fps), String.format("%.2f", 1000 / Math.max(fps, 0.1)));
		context.runOnClient(mc -> PhantomClient.core().profiler().entries().stream().limit(12)
				.forEach(e -> PERF.info("phase {}: {} calls={} avg={}us total={}ms", name, e.owner(), e.calls(), String.format("%.1f", e.averageMicros()), e.totalNanos() / 1_000_000)));
	}
}
