package dev.phantom.core.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UiMathTest {
	@Test
	public void hexParsing() {
		assertEquals(0xFFA78BFA, Colors.parseHex("#A78BFA"));
		assertEquals(0x80A78BFA, Colors.parseHex("#80a78bfa"));
		assertThrows(IllegalArgumentException.class, () -> Colors.parseHex("A78BFA"));
		assertThrows(IllegalArgumentException.class, () -> Colors.parseHex("#12345"));
		assertThrows(IllegalArgumentException.class, () -> Colors.parseHex("#GGGGGG"));
		assertEquals("#A78BFA", Colors.toHex(PhantomTheme.PRIMARY));
	}

	@Test
	public void alphaHelpers() {
		assertEquals(0x80FFFFFF, Colors.withAlpha(0xFFFFFFFF, 128 / 255f));
		assertEquals(0x00123456, Colors.withAlpha(0xFF123456, -1f));
		assertEquals(0x40123456, Colors.fade(0x80123456, 0.5f));
		assertEquals(0xFF808080, Colors.lerp(0xFF000000, 0xFFFFFFFF, 0.5f));
	}

	@Test
	public void lerpEndpoints() {
		assertEquals(0xFF000000, Colors.lerp(0xFF000000, 0xFFFFFFFF, 0f));
		assertEquals(0xFFFFFFFF, Colors.lerp(0xFF000000, 0xFFFFFFFF, 1f));
		assertEquals(0xFFFFFFFF, Colors.lerp(0xFF000000, 0xFFFFFFFF, 3f));
	}

	@Test
	public void animationProgressesAndSettles() {
		Animation a = new Animation(PhantomTheme.TRANSITION_NANOS);
		a.animateTo(true, 0);
		assertEquals(0f, a.value(0), 0f);

		float mid = a.value(PhantomTheme.TRANSITION_NANOS / 2);
		assertTrue("ease-out is past halfway at half time", mid > 0.5f && mid < 1f);
		assertEquals(1f, a.value(PhantomTheme.TRANSITION_NANOS), 0f);
		assertTrue(a.isFinished(PhantomTheme.TRANSITION_NANOS));

		a.animateTo(false, PhantomTheme.TRANSITION_NANOS);
		assertEquals(1f, a.value(PhantomTheme.TRANSITION_NANOS), 0f);
		assertEquals(0f, a.value(PhantomTheme.TRANSITION_NANOS * 2), 0f);
	}

	@Test
	public void reversingMidwayStartsFromCurrentValue() {
		Animation a = new Animation(100);
		a.animateTo(true, 0);
		float at50 = a.value(50);
		a.animateTo(false, 50);
		assertEquals(at50, a.value(50), 1e-6f);
	}

	@Test
	public void instantModeSkipsInterpolation() {
		Animation a = new Animation(100);
		a.setInstant(true);
		a.animateTo(true, 0);
		assertEquals(1f, a.value(0), 0f);
		assertTrue(a.isFinished(0));
	}
}
