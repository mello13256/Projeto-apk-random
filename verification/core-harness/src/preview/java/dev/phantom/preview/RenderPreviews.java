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
}
