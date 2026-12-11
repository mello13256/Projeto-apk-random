package dev.phantom.core.perf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.Clock;
import java.time.Instant;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;

public class PerformanceTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	@Test
	public void statsAndStutterDetection() {
		FrameTimeRecorder rec = new FrameTimeRecorder(200);

		for (int i = 0; i < 198; i++) {
			rec.record(10.0);
		}

		rec.stats();
		rec.record(100.0);
		rec.record(5.0);
		FrameTimeRecorder.Stats s = rec.stats();
		assertEquals(200, s.samples());
		assertEquals(10.0, s.medianMs(), 0.001);
		assertEquals(100.0, s.maxMs(), 0.001);
		assertEquals(1, s.stutters());
		assertEquals(1, rec.totalStutters());
		// Slowest 1% = 2 frames: 100ms and 10ms -> 55ms avg -> 18.2 FPS.
		assertEquals(1000.0 / 55.0, s.onePercentLowFps(), 0.01);
		assertEquals(5.0f, rec.sample(0), 0f);
		assertEquals(100.0f, rec.sample(1), 0f);
	}

	@Test
	public void ringBufferWrapsAndClockReset() {
		FrameTimeRecorder rec = new FrameTimeRecorder(4);
		rec.frame(0);
		rec.frame(16_000_000L);
		rec.resetClock();
		rec.frame(5_000_000_000L);
		assertEquals("gap after reset is not recorded", 1, rec.size());

		for (int i = 0; i < 10; i++) {
			rec.record(i + 1);
		}

		assertEquals(4, rec.size());
		assertEquals(10f, rec.sample(0), 0f);
		assertEquals(7f, rec.sample(3), 0f);
		assertEquals(FrameTimeRecorder.Stats.EMPTY, new FrameTimeRecorder(3).stats());
	}

	@Test
	public void profilerAndReport() {
		PhantomCore core = new PhantomCore(temp.getRoot().toPath(), new RecordingLogger(), Clock.systemUTC());
		core.start();
		core.profiler().record("module test", 2_000_000);
		core.profiler().record("module test", 4_000_000);
		core.profiler().record("hud x", 1_000);
		Profiler.Entry top = core.profiler().entries().get(0);
		assertEquals("module test", top.owner());
		assertEquals(2, top.calls());
		assertEquals(3000.0, top.averageMicros(), 0.001);

		core.frameTimes().record(16.0);
		String report = PerformanceReport.build(core, core.frameTimes(), core.profiler(), Instant.parse("2026-12-11T12:00:00Z"));
		assertTrue(report.contains("Average FPS: 62.5"));
		assertTrue(report.contains("module test"));
	}
}
