package dev.phantom.core.ui.app;

import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.Toggle;
import dev.phantom.core.ui.kit.UiContext;

/** Grid card for one module: toggle, favourite star, click to open its settings. */
final class ModuleCard extends Container {
	static final int HEIGHT = 44;

	private final Module module;
	private final ModuleManager modules;
	private final Runnable onOpen;
	private final Toggle toggle;
	private final Button star;

	ModuleCard(Module module, ModuleManager modules, AppState state, Runnable onToggle, Runnable onOpen) {
		this.module = module;
		this.modules = modules;
		this.onOpen = onOpen;
		this.toggle = add(new Toggle(module::isEnabled, onToggle)
				.lockedWhen(() -> !modules.permissionState(module).allowsOperation() || !modules.isReady(module.id())));
		this.star = add(new Button(() -> state.isFavourite(module.id()) ? "★" : "☆", () -> state.toggleFavourite(module.id()))
				.style(Button.Style.GHOST)
				.selectedWhen(() -> state.isFavourite(module.id())));
		star.tooltip("Favourite");
		tooltip(module.descriptor().description());
	}

	@Override
	protected void onBoundsChanged() {
		toggle.bounds(x + width - Toggle.WIDTH - 6, y + 6, Toggle.WIDTH, Toggle.HEIGHT);
		star.bounds(x + width - 16, y + height - 15, 12, 11);
	}

	@Override
	protected void drawBackground(Canvas canvas, UiContext ui) {
		boolean hover = ui.hovered(this);
		boolean on = module.isEnabled();

		if (on) {
			dev.phantom.core.ui.kit.Shapes.glow(canvas, x, y, width, height, PhantomTheme.RADIUS, ui.accent(), 2);
		}

		InfoCard.card(canvas, x, y, width, height, hover);

		if (on) {
			dev.phantom.core.ui.kit.Shapes.roundOutline(canvas, x, y, width, height, PhantomTheme.RADIUS, dev.phantom.core.ui.Colors.withAlpha(ui.accent(), 0.55f));
		}

		String state = !modules.isReady(module.id()) ? "Unavailable"
				: !modules.permissionState(module).allowsOperation() ? "Locked" : module.descriptor().category().displayName();
		canvas.text(canvas.ellipsize(state, width - 36), x + 7, y + 7, Colors.fade(PhantomTheme.textMuted(), 0.9f), false);
		canvas.text(canvas.ellipsize(module.descriptor().displayName(), width - 26), x + 7, y + height - 14, on ? PhantomTheme.text() : Colors.fade(PhantomTheme.text(), 0.7f), false);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		if (super.mouseClicked(mx, my, button, ui)) {
			return true;
		}

		if (button == 0) {
			onOpen.run();
			return true;
		}

		return false;
	}
}
