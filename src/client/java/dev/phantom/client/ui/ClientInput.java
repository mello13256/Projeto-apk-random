package dev.phantom.client.ui;

import net.minecraft.client.input.MouseButtonInfo;

/**
 * Translates Minecraft 26.4 input to the PHANTOM core's conventions.
 *
 * <p>26.4 reads input through SDL: mouse buttons are numbered from 1 (left 1, middle 2, right 3, see
 * {@code InputConstants.MOUSE_BUTTON_*}), while the core uses 0 = left, 1 = right, 2 = middle. Always go through
 * {@link MouseButtonInfo#isLeftMouse()} and friends instead of comparing raw numbers.
 */
public final class ClientInput {
	private ClientInput() {
	}

	public static int coreButton(MouseButtonInfo info) {
		if (info.isLeftMouse()) {
			return 0;
		}

		if (info.isRightMouse()) {
			return 1;
		}

		if (info.isMiddleMouse()) {
			return 2;
		}

		return Math.max(3, info.button() - 1);
	}
}
