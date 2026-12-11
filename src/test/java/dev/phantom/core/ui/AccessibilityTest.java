package dev.phantom.core.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.time.Clock;

import org.junit.After;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;

public class AccessibilityTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	@After
	public void reset() {
		PhantomTheme.setPalette(PhantomTheme.STANDARD);
	}

	@Test
	public void settingsDriveThePalette() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		core.start();
		assertEquals(PhantomTheme.TEXT, PhantomTheme.text());

		core.global().highContrast.set(true);
		core.global().refreshTheme();
		assertEquals(0xFFFFFFFF, PhantomTheme.text());

		core.global().colorVision.set(PhantomTheme.ColorVision.RED_GREEN);
		core.global().refreshTheme();
		assertNotEquals("status colours change", PhantomTheme.SUCCESS, PhantomTheme.success());
		assertNotEquals("hostile and passive stay distinguishable", PhantomTheme.categoryColor("HOSTILE"), PhantomTheme.categoryColor("PASSIVE"));
		assertEquals(PhantomTheme.warning(), PhantomTheme.categoryColor("HOSTILE"));
	}

	@Test
	public void everyModeHasDistinctStatusColours() {
		for (boolean contrast : new boolean[] {false, true}) {
			for (PhantomTheme.ColorVision vision : PhantomTheme.ColorVision.values()) {
				PhantomTheme.Palette p = PhantomTheme.resolve(contrast, vision);
				assertNotEquals(p.success(), p.warning());
				assertNotEquals(p.text(), p.surface());
			}
		}
	}
}
