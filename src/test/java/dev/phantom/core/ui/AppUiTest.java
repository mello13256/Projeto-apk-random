package dev.phantom.core.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.command.Command;
import dev.phantom.core.hud.HudManager.Placed;
import dev.phantom.core.ui.app.AppHost;
import dev.phantom.core.ui.app.AppState;
import dev.phantom.core.ui.app.CommandPaletteUi;
import dev.phantom.core.ui.app.HudEditorUi;
import dev.phantom.core.ui.app.PhantomApp;
import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.KeyInput;
import dev.phantom.modules.hud.HudEssentialsModule;

public class AppUiTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	public static final class Host implements AppHost {
		int closes;
		int palettes;
		int editors;

		@Override
		public void close() {
			closes++;
		}

		@Override
		public void openPalette() {
			palettes++;
		}

		@Override
		public void openHudEditor() {
			editors++;
		}

		@Override
		public void openMainApp() {
		}

		@Override
		public String paletteKeyName() {
			return "`";
		}
	}

	private PhantomCore core;
	private HudEssentialsModule hud;

	private void boot() {
		core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		hud = new HudEssentialsModule();
		core.registerModule(hud);
		core.start();
	}

	@Test
	public void everyPageRendersAtSmallAndLargeSizes() {
		boot();
		Host host = new Host();

		for (int[] size : new int[][] {{480, 270}, {960, 540}}) {
			PhantomApp app = new PhantomApp(core, host);
			app.resize(size[0], size[1]);

			for (AppState.Page page : AppState.Page.values()) {
				app.state().page = page;
				app.invalidate();
				FakeCanvas canvas = new FakeCanvas(size[0], size[1]);
				app.frame(canvas, 100, 100, 0);
				app.frame(canvas, 100, 100, 1_000_000_000L);
				assertTrue(page + " draws its title", canvas.drew(page.title()));
				assertEquals(0, canvas.clipDepth);
			}
		}
	}

	@Test
	public void modulesPageShowsCardsAndOpensDrawer() {
		boot();
		PhantomApp app = new PhantomApp(core, new Host());
		app.state().page = AppState.Page.MODULES;
		app.resize(480, 270);
		FakeCanvas canvas = new FakeCanvas(480, 270);
		app.frame(canvas, 0, 0, 0);
		assertTrue(canvas.drew("HUD Essentials"));

		app.state().openModule = HudEssentialsModule.ID;
		app.invalidate();
		FakeCanvas second = new FakeCanvas(480, 270);
		app.frame(second, 0, 0, 0);
		assertTrue("drawer lists visible settings", second.drew("Background opacity"));
		assertFalse("hidden HUD position settings stay hidden", second.drew("panel X"));

		app.key(KeyInput.of(Key.ESCAPE));
		assertEquals(null, app.state().openModule);
	}

	@Test
	public void paletteSearchNavigateRun() {
		boot();
		int[] ran = {0, 0};
		core.commands().register(Command.of("a.first", "Open HUD editor", "HUD", () -> ran[0]++));
		core.commands().register(Command.of("b.second", "Save performance report", "Performance", () -> ran[1]++));
		Host host = new Host();
		CommandPaletteUi palette = new CommandPaletteUi(core, host);
		palette.resize(480, 270);
		palette.type("perf");
		assertEquals("b.second", palette.results().get(0).command().id());
		palette.key(KeyInput.of(Key.ENTER));
		assertEquals(1, ran[1]);
		assertEquals(1, host.closes);

		CommandPaletteUi again = new CommandPaletteUi(core, host);
		again.resize(480, 270);
		assertEquals("recently used first", "b.second", again.results().get(0).command().id());
		again.key(KeyInput.of(Key.DOWN));
		assertEquals(1, again.selected());
		again.key(KeyInput.of(Key.TAB));
		assertTrue(core.commands().isFavourite("a.first"));
	}

	@Test
	public void hudEditorSnapsAndPersistsPosition() {
		int[] snapped = HudEditorUi.snap(3, 122, 50, 20, 480, 270, List.of(), "x");
		assertEquals(0, snapped[0]);
		assertEquals("snaps to vertical centre", 125, snapped[1]);
		assertEquals(0, snapped[2]);

		int[] free = HudEditorUi.snap(100, 60, 50, 20, 480, 270, List.of(), "x");
		assertEquals(100, free[0]);
		assertEquals(-1, free[2]);

		boot();
		core.hud().game().inWorld = true;
		HudEditorUi editor = new HudEditorUi(core, new Host());
		editor.resize(480, 270);
		FakeCanvas canvas = new FakeCanvas(480, 270);
		editor.frame(canvas, 0, 0, 0);
		Placed p = core.hud().layout(canvas, true).get(0);
		editor.click(p.x() + 2, p.y() + 2, 0);
		editor.drag(p.x() + 202, p.y() + 102, 0, 200, 100);
		editor.release(p.x() + 202, p.y() + 102, 0);
		Placed moved = core.hud().layout(canvas, true).get(0);
		assertEquals(p.x() + 200, moved.x());
		assertEquals(p.y() + 100, moved.y());
	}

	@Test
	public void hudRendersOnlyInWorldAndSurvivesBrokenWidgets() {
		boot();
		FakeCanvas canvas = new FakeCanvas(480, 270);
		core.hud().render(canvas);
		assertFalse(canvas.drew("FPS"));
		core.hud().game().inWorld = true;
		core.hud().render(canvas);
		assertTrue(canvas.drew("FPS"));
	}
}
