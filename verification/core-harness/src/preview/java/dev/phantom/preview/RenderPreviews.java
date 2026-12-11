package dev.phantom.preview;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

import javax.imageio.ImageIO;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.PhantomLogger;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.ui.app.AppHost;
import dev.phantom.core.ui.app.AppState;
import dev.phantom.core.ui.app.CommandPaletteUi;
import dev.phantom.core.ui.app.PhantomApp;
import dev.phantom.modules.advantage.AutoToolModule;
import dev.phantom.modules.advantage.EntityAwarenessModule;
import dev.phantom.modules.advantage.FlightModule;
import dev.phantom.modules.entities.EntityObserverModule;
import dev.phantom.modules.hud.HudEssentialsModule;
import dev.phantom.modules.hud.NotificationsModule;
import dev.phantom.modules.performance.PerformanceLabModule;
import dev.phantom.modules.world.WaypointsModule;

/** Renders every page of the real UI to PNGs with synthetic sample data (clearly preview data). */
public final class RenderPreviews {
	public static void main(String[] args) throws Exception {
		Path out = Path.of(args.length > 0 ? args[0] : "previews");
		Files.createDirectories(out);
		PhantomCore core = new PhantomCore(Files.createTempDirectory("phantom-preview"), PhantomLogger.NOOP, Clock.systemUTC());
		core.registerModule(new HudEssentialsModule());
		core.registerModule(new NotificationsModule());
		core.registerModule(new PerformanceLabModule());
		core.registerModule(new WaypointsModule());
		core.registerModule(new EntityObserverModule());
		core.registerModule(new EntityAwarenessModule());
		core.registerModule(new AutoToolModule());
		core.registerModule(new FlightModule());
		core.registerModule(new dev.phantom.modules.world.MinimapModule());
		core.registerModule(new dev.phantom.modules.inventory.InventorySearchModule());
		core.services().register(dev.phantom.core.graphics.GraphicsBackend.class, new dev.phantom.core.graphics.GraphicsBackend() {
			private Choice preferred = Choice.DEFAULT;

			public String active() {
				return "Vulkan 1.3 (preview)";
			}

			public Choice preferred() {
				return preferred;
			}

			public Choice atStartup() {
				return Choice.DEFAULT;
			}

			public void setPreferred(Choice choice) {
				preferred = choice;
			}
		});
		core.start();
		core.context().update(new GameContext(GameContext.Environment.SINGLEPLAYER, "New World", "minecraft:overworld", "survival"));
		core.modules().enable(EntityObserverModule.ID);
		core.modules().enable(FlightModule.ID);

		long t = 0;

		for (int i = 0; i < 120; i++) {
			int fps = (int) (110 + 30 * Math.sin(i / 9.0) + 12 * Math.sin(i / 3.0));
			core.metrics().sample(t, fps, (900L + i * 6 + (long) (80 * Math.sin(i / 5.0))) << 20, 40 + (int) (15 * Math.sin(i / 4.0)), 60 + i % 17);
			core.frameTimes().record(1000.0 / fps);
			t += 500;
		}

		var game = core.hud().game();
		fillSyntheticTerrain(core.worldMap());
		game.x = 20.5;
		game.z = -14.5;
		game.y = 70;
		game.blockX = 20;
		game.blockY = 70;
		game.blockZ = -15;
		game.yaw = 35;
		game.dimension = "minecraft:overworld";
		core.waypoints().add("Base", 60, 68, 30, "minecraft:overworld", 0xFF55D6E8);
		core.waypoints().add("Mine", -90, 40, -70, "minecraft:overworld", 0xFFE879F9);
		game.inWorld = true;
		game.fps = 132;
		game.frameMillis = 7.6;

		AppHost host = new AppHost() {
			public void close() { }
			public void openPalette() { }
			public void openHudEditor() { }
			public void openMainApp() { }
			public String paletteKeyName() { return "`"; }
		};

		for (AppState.Page page : AppState.Page.values()) {
			PhantomApp app = new PhantomApp(core, host);
			app.state().page = page;
			render(app, out.resolve(page.name().toLowerCase() + ".png"));
		}

		render(new CommandPaletteUi(core, host), out.resolve("palette.png"));
		renderInventory(out.resolve("inventory_search.png"));
		renderHud(core, out.resolve("hud.png"));
		System.out.println("Previews written to " + out.toAbsolutePath());
	}

	private static void render(dev.phantom.core.ui.kit.UiRoot root, Path file) throws Exception {
		BufferedImage image = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		// Stand-in for the blurred game world behind the screen.
		g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x2B3A55), 1920, 1080, new java.awt.Color(0x18301F)));
		g.fillRect(0, 0, 1920, 1080);
		g.dispose();
		Java2DCanvas canvas = new Java2DCanvas(image, 4);
		root.resize(canvas.width(), canvas.height());
		root.frame(canvas, -1, -1, 0);
		root.frame(canvas, -1, -1, 1_000_000_000L);
		ImageIO.write(image, "png", new File(file.toString()));
	}

	/** Mock chest + player inventory (vanilla geometry, item icons as coloured squares) with the search overlay. */
	private static void renderInventory(Path file) throws Exception {
		BufferedImage image = new BufferedImage(1440, 1080, BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x2B3A55), 1440, 1080, new java.awt.Color(0x18301F)));
		g.fillRect(0, 0, 1440, 1080);
		g.dispose();
		Java2DCanvas c = new Java2DCanvas(image, 4);
		int left = (c.width() - 176) / 2;
		int top = (c.height() - 222) / 2 + 4;
		c.fill(left, top, left + 176, top + 222, 0xFFC6C6C6);
		c.text("Large Chest", left + 8, top + 6, 0xFF404040, false);
		c.text("Inventory", left + 8, top + 128, 0xFF404040, false);
		String[][] items = {
				{"Oak Log", "minecraft:oak_log", "64", "FF8B6A3E"}, {"Spruce Log", "minecraft:spruce_log", "32", "FF5A4026"},
				{"Diamond Sword", "minecraft:diamond_sword", "1", "FF4FE0D8"}, {"Cobblestone", "minecraft:cobblestone", "64", "FF7A7A7A"},
				{"Birch Log", "minecraft:birch_log", "17", "FFD8D3B4"}, {"Bread", "minecraft:bread", "9", "FFC8902E"},
				{"Iron Ingot", "minecraft:iron_ingot", "23", "FFD8D8D8"}, {"Oak Planks", "minecraft:oak_planks", "48", "FFB4905A"},
				{"Torch", "minecraft:torch", "40", "FFF2C14E"}, {"Stripped Oak Log", "minecraft:stripped_oak_log", "6", "FFB08A55"}};
		java.util.List<dev.phantom.core.inventory.InventoryOverlay.SlotView> slots = new java.util.ArrayList<>();
		java.util.Random random = new java.util.Random(7);

		for (int row = 0; row < 10; row++) {
			for (int col = 0; col < 9; col++) {
				int x = left + 8 + col * 18;
				int y = row < 6 ? top + 18 + row * 18 : row < 9 ? top + 140 + (row - 6) * 18 : top + 198;
				c.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8B8B8B);
				c.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
				c.fill(x - 1, y - 1, x + 16, y, 0xFF373737);
				c.fill(x - 1, y, x, y + 16, 0xFF373737);
				dev.phantom.core.inventory.ItemInfo info = null;

				if (random.nextInt(10) < 6) {
					String[] it = items[random.nextInt(items.length)];
					info = new dev.phantom.core.inventory.ItemInfo(it[0], it[1], Integer.parseInt(it[2]));
					c.fill(x + 2, y + 2, x + 14, y + 14, (int) Long.parseLong(it[3], 16));
					c.text(it[2], x + 17 - c.textWidth(it[2]), y + 9, 0xFFFFFFFF, true);
				}

				slots.add(new dev.phantom.core.inventory.InventoryOverlay.SlotView(x, y, info));
			}
		}

		var overlay = new dev.phantom.core.inventory.InventoryOverlay(() -> 0xFFA78BFA, "log -stripped", new dev.phantom.core.inventory.InventoryOverlay.Settings() {
			public float dimStrength() { return 0.65f; }
			public boolean showTotals() { return true; }
		});
		overlay.layout(left, top, 176, 222, c.height());
		overlay.render(c, slots, -1, -1, 0);
		ImageIO.write(image, "png", new File(file.toString()));
	}

	private static double noise(double x, double z) {
		return Math.sin(x * 0.045 + Math.cos(z * 0.031) * 2) * 0.6 + Math.sin(z * 0.052 + x * 0.013) * 0.5 + Math.sin((x + z) * 0.11) * 0.18;
	}

	/** Fake terrain (water, beaches, grass, forest, stone) so the map views can be previewed outside the game. */
	private static void fillSyntheticTerrain(dev.phantom.core.map.WorldMap map) {
		for (int cx = -14; cx <= 14; cx++) {
			for (int cz = -10; cz <= 10; cz++) {
				if (Math.hypot(cx, cz) > 12.5 + Math.sin(cx * 0.7 + cz) * 1.5) {
					continue;
				}

				int[] colors = new int[256];
				short[] heights = new short[256];

				for (int lz = 0; lz < 16; lz++) {
					for (int lx = 0; lx < 16; lx++) {
						int bx = cx * 16 + lx;
						int bz = cz * 16 + lz;
						int h = (int) Math.round(64 + noise(bx, bz) * 14);
						int north = (int) Math.round(64 + noise(bx, bz - 1) * 14);
						int rgb;

						if (h < 62) {
							int depth = 62 - h;
							rgb = depth < 2 ? 0x4C6CFF : depth < 6 ? 0x3F5BD8 : 0x3349B0;
						} else {
							boolean forest = Math.sin(bx * 0.21) * Math.cos(bz * 0.17) > 0.35;
							rgb = h < 64 ? 0xF7E9A3 : h > 75 ? 0x8F8F8F : forest ? 0x007C00 : 0x7FB238;
							double shade = north > h ? 0.71 : north < h ? 1.0 : 0.86;
							rgb = ((int) (((rgb >> 16) & 255) * shade) << 16) | ((int) (((rgb >> 8) & 255) * shade) << 8) | (int) ((rgb & 255) * shade);
						}

						colors[lz * 16 + lx] = 0xFF000000 | rgb;
						heights[lz * 16 + lx] = (short) h;
					}
				}

				map.put("minecraft:overworld", cx, cz, new dev.phantom.core.map.MapTile(colors, heights));
			}
		}
	}

	private static void renderHud(PhantomCore core, Path file) throws Exception {
		BufferedImage image = new BufferedImage(1920, 1080, BufferedImage.TYPE_INT_ARGB);
		var g = image.createGraphics();
		g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x6E9BC9), 0, 1080, new java.awt.Color(0x4C7A3A)));
		g.fillRect(0, 0, 1920, 1080);
		g.dispose();
		Java2DCanvas canvas = new Java2DCanvas(image, 4);
		core.hud().render(canvas);
		ImageIO.write(image, "png", new File(file.toString()));
	}
}
