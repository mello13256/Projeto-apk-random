package dev.phantom.core.ui.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.PhantomLogger;
import dev.phantom.core.ui.FakeCanvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.Widget;
import dev.phantom.modules.hud.HudEssentialsModule;

/** Clicks and typing through the real widget tree, the way the game screen forwards them. */
public class AppInteractionTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	static <T extends Widget> List<T> find(Widget root, Class<T> type) {
		List<T> out = new ArrayList<>();

		if (type.isInstance(root)) {
			out.add(type.cast(root));
		}

		if (root instanceof Container c) {
			for (Widget w : c.children()) {
				out.addAll(find(w, type));
			}
		}

		return out;
	}

	@Test
	public void sidebarTabsAndModuleSearchRespondToInput() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), PhantomLogger.NOOP, Clock.systemUTC());
		core.registerModule(new HudEssentialsModule());
		core.start();
		PhantomApp app = new PhantomApp(core, new dev.phantom.core.ui.AppUiTest.Host());
		FakeCanvas canvas = new FakeCanvas(480, 270);
		app.resize(480, 270);
		long t = 0;
		app.frame(canvas, 0, 0, t += 16_000_000);
		app.frame(canvas, 0, 0, t += 16_000_000);

		List<IconButton> icons = find(app, IconButton.class);
		assertTrue("sidebar icons exist", icons.size() >= 8);

		IconButton second = icons.get(1);
		double cx = second.x() + second.width() / 2.0;
		double cy = second.y() + second.height() / 2.0;
		assertTrue("click on the second tab is handled", app.click(cx, cy, 0));
		app.release(cx, cy, 0);
		app.frame(canvas, cx, cy, t += 16_000_000);
		assertEquals(AppState.Page.MODULES, app.state().page);

		TextField search = find(app, TextField.class).stream().findFirst().orElse(null);
		assertNotNull("modules page has a search field", search);
		double sx = search.x() + 5;
		double sy = search.y() + search.height() / 2.0;
		assertTrue(app.click(sx, sy, 0));
		app.release(sx, sy, 0);
		app.frame(canvas, sx, sy, t += 16_000_000);
		assertTrue("focused search field asks the host for text input", app.ui().focused() != null && app.ui().focused().acceptsText());
		assertTrue("typing reaches the search field", app.type("h"));
		app.frame(canvas, sx, sy, t += 16_000_000);
		assertTrue("second character still reaches it after the rebuild", app.type("u"));
		app.frame(canvas, sx, sy, t += 16_000_000);
		TextField after = find(app, TextField.class).stream().findFirst().orElseThrow();
		assertEquals("hu", after.text());
	}
}
