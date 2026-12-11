package dev.phantom.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.Test;

import dev.phantom.core.combat.CombatStats;
import dev.phantom.core.replay.PathRecorder;
import dev.phantom.core.replay.PathRecording;
import dev.phantom.modules.camera.CameraStudioModule;

public class SessionToolsTest {
	@Test
	public void combatStatsCountClicksPerSecondComboAndAccuracy() {
		CombatStats s = new CombatStats();

		for (int i = 0; i < 8; i++) {
			s.click(1_000 + i * 100);
		}

		assertEquals(8, s.cps(1_800));
		assertEquals("clicks older than a second drop out", 2, s.cps(2_550));
		s.hit(1_000, 2.5);
		s.hit(1_100, 3.5);
		assertEquals(2, s.combo());
		assertEquals(0.25, s.accuracy(), 1e-9);
		assertEquals(3.0, s.averageReach(), 1e-9);
		s.taken(1_200, 2);
		assertEquals("being hit ends the combo", 0, s.combo());
		assertEquals(2, s.bestCombo());
		s.dealt(1_300, 10);
		assertEquals(2.0, s.dps(1_400), 1e-9);
		assertEquals(0.0, s.dps(7_000), 1e-9);
		s.reset();
		assertTrue(Double.isNaN(s.accuracy()));
	}

	@Test
	public void pathRecorderSamplesOnMovementAndExports() throws Exception {
		Path dir = Files.createTempDirectory("replays");
		PathRecorder r = new PathRecorder(dir, PhantomLogger.NOOP);
		assertFalse(r.sample(0, 0, 64, 0, "o"));
		r.start("world", 0);
		assertTrue(r.sample(0, 0, 64, 0, "o"));
		assertFalse("tiny moves are skipped", r.sample(50, 0.1, 64, 0.1, "o"));
		assertTrue(r.sample(100, 3, 64, 4, "o"));
		assertTrue("idle point every 5 s", r.sample(5_200, 3, 64, 4, "o"));
		assertTrue(r.sample(5_300, 3, 64, 4, "n"));
		PathRecording done = r.stop(6_000);
		assertNotNull(done);
		assertEquals(4, done.size());
		assertEquals(5.0, done.distance(), 1e-9);
		assertEquals("dimension change is an event", 1, done.events().size());
		assertEquals(done, r.shown());
		Path file = r.export(done);
		assertNotNull(file);
		assertTrue(Files.readString(file).contains("phantom-path/1"));
		r.clearShown();
		assertNull(r.shown());
	}

	@Test
	public void zoomEasesTowardsFactorAndBack() {
		CameraStudioModule m = new CameraStudioModule();
		m.setZooming(true);

		for (int i = 0; i < 40; i++) {
			m.tick();
		}

		assertEquals(4.0, m.magnification(), 1e-9);
		m.setZooming(false);

		for (int i = 0; i < 40; i++) {
			m.tick();
		}

		assertEquals(1.0, m.magnification(), 1e-9);
	}
}
