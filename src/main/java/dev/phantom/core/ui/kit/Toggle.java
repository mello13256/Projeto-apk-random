package dev.phantom.core.ui.kit;

import java.util.function.BooleanSupplier;

import dev.phantom.core.ui.Animation;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;

/** Animated switch. State is read from a supplier so it always reflects the real model. */
public class Toggle extends Widget {
	public static final int WIDTH = 18;
	public static final int HEIGHT = 10;

	private final BooleanSupplier state;
	private final Runnable onToggle;
	private final Animation knob = new Animation(PhantomTheme.TRANSITION_NANOS);
	private Boolean lastState;
	private BooleanSupplier locked = () -> false;

	public Toggle(BooleanSupplier state, Runnable onToggle) {
		this.state = state;
		this.onToggle = onToggle;
	}

	/** A locked toggle is drawn greyed out; clicking still calls onToggle so the owner can explain why. */
	public Toggle lockedWhen(BooleanSupplier locked) {
		this.locked = locked;
		return this;
	}

	@Override
	public void tick(UiContext ui) {
		boolean on = state.getAsBoolean();
		knob.setInstant(!ui.animations() || lastState == null);

		if (lastState == null || lastState != on) {
			knob.animateTo(on, ui.now());
			lastState = on;
		}
	}

	@Override
	protected void draw(Canvas canvas, UiContext ui) {
		float t = knob.value(ui.now());
		boolean isLocked = locked.getAsBoolean();
		int on = isLocked ? 0xFF3A3F55 : ui.accent();
		int track = Colors.lerp(0xFF2A2F45, on, t);
		int ty = y + (height - HEIGHT) / 2;

		if (t > 0.5f && !isLocked) {
			Shapes.glow(canvas, x, ty, WIDTH, HEIGHT, HEIGHT / 2.0, on, 2);
		}

		Shapes.roundRect(canvas, x, ty, WIDTH, HEIGHT, HEIGHT / 2.0, track);
		double knob = HEIGHT / 2.0 - 1.5;
		double kx = x + HEIGHT / 2.0 + t * (WIDTH - HEIGHT);
		Shapes.circle(canvas, kx, ty + HEIGHT / 2.0, knob, isLocked ? 0xFF6A6F85 : 0xFFF4F5FA);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		if (button != 0) {
			return false;
		}

		onToggle.run();
		return true;
	}
}
