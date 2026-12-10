package dev.phantom.core.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class UtilTest {
	private static final long MS = 1_000_000L;

	@Test
	public void frameCounterMeasuresSteadyRate() {
		FrameCounter counter = new FrameCounter();
		long t = 0;

		// Slightly more than one second of frames: the window closes on the first frame at >= 1 s.
		for (int i = 0; i <= 125; i++) {
			counter.frame(t);
			t += 1_000_000_000L / 120;
		}

		assertEquals(120, counter.fps(), 1);
		assertEquals(8.33, counter.lastFrameMillis(), 0.01);
		assertEquals(8.33, counter.averageFrameMillis(), 0.01);
	}

	@Test
	public void frameCounterReportsZeroBeforeFirstWindow() {
		FrameCounter counter = new FrameCounter();
		counter.frame(0);
		counter.frame(16 * MS);
		assertEquals(0, counter.fps());
		assertEquals(16.0, counter.lastFrameMillis(), 1e-9);
	}

	@Test
	public void frameCounterResetIgnoresGap() {
		FrameCounter counter = new FrameCounter();
		long t = 0;

		for (int i = 0; i <= 60; i++) {
			counter.frame(t);
			t += 1_000_000_000L / 60;
		}

		counter.reset();
		t += 10_000 * MS;

		for (int i = 0; i <= 32; i++) {
			counter.frame(t);
			t += 1_000_000_000L / 30;
		}

		assertEquals(30, counter.fps(), 1);
	}

	@Test
	public void directionFromMinecraftYaw() {
		assertEquals(Direction8.SOUTH, Direction8.fromYaw(0f));
		assertEquals(Direction8.WEST, Direction8.fromYaw(90f));
		assertEquals(Direction8.NORTH, Direction8.fromYaw(180f));
		assertEquals(Direction8.NORTH, Direction8.fromYaw(-180f));
		assertEquals(Direction8.EAST, Direction8.fromYaw(-90f));
		assertEquals(Direction8.EAST, Direction8.fromYaw(270f));
		assertEquals(Direction8.SOUTH_WEST, Direction8.fromYaw(45f));
		assertEquals(Direction8.SOUTH, Direction8.fromYaw(359f));
		assertEquals(Direction8.SOUTH, Direction8.fromYaw(720f + 10f));
		assertEquals(Direction8.SOUTH_EAST, Direction8.fromYaw(-45f));
	}
}
