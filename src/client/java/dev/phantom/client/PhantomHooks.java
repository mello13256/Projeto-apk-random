package dev.phantom.client;

import java.util.function.DoublePredicate;

/**
 * The few values PHANTOM's mixins read or report. Kept tiny and static so that the injected code does no
 * work beyond a field read when the related modules are off.
 */
public final class PhantomHooks {
	private static volatile double zoom = 1;
	private static volatile Runnable attackListener = () -> { };
	private static volatile DoublePredicate scrollListener = amount -> false;

	private PhantomHooks() {
	}

	public static double zoom() {
		return zoom;
	}

	public static void setZoom(double value) {
		zoom = Math.max(1, value);
	}

	/** Called from {@code Minecraft.startAttack} (every attack click the game processes). */
	public static void attackClick() {
		attackListener.run();
	}

	public static void onAttackClick(Runnable listener) {
		attackListener = listener;
	}

	/** Called from {@code MouseHandler.onScroll}; returning true swallows the scroll. */
	public static boolean scroll(double amount) {
		return scrollListener.test(amount);
	}

	public static void onScroll(DoublePredicate listener) {
		scrollListener = listener;
	}
}
