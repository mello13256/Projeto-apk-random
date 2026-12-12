package dev.phantom.client.ui;

import java.util.function.Supplier;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.ui.app.AppHost;
import dev.phantom.core.ui.app.CommandPaletteUi;
import dev.phantom.core.ui.app.HudEditorUi;
import dev.phantom.core.ui.app.PhantomApp;

/** Opens PHANTOM screens. The app root is kept for the session so its state survives reopening. */
public final class ClientHost implements AppHost {
	private final PhantomCore core;
	private final Supplier<KeyMapping> paletteKey;
	private PhantomApp app;

	public ClientHost(PhantomCore core, Supplier<KeyMapping> paletteKey) {
		this.core = core;
		this.paletteKey = paletteKey;
	}

	private static Minecraft mc() {
		return Minecraft.getInstance();
	}

	@Override
	public void close() {
		mc().gui.setScreen(null);
	}

	@Override
	public void openMainApp() {
		if (app == null) {
			app = new PhantomApp(core, this);
		}

		PhantomApp root = app;
		mc().gui.setScreen(new UiScreen("PHANTOM", root, root::onClose));
	}

	/** The main app, if it was opened (used by the in-game test). */
	public PhantomApp app() {
		return app;
	}

	/** Opens the main app on a given page (used by the in-game test). */
	public void openPage(dev.phantom.core.ui.app.AppState.Page page) {
		openMainApp();
		app.state().page = page;
		app.invalidate();
	}

	/** Opens the workflow editor on a workflow (used by the in-game test). */
	public void openWorkflow(dev.phantom.core.automation.Workflow workflow) {
		openMainApp();
		app.openWorkflow(workflow);
	}

	@Override
	public void openPalette() {
		mc().gui.setScreen(new UiScreen("PHANTOM command palette", new CommandPaletteUi(core, this), () -> { }));
	}

	@Override
	public void openHudEditor() {
		HudEditorUi editor = new HudEditorUi(core, this);
		mc().gui.setScreen(new UiScreen("PHANTOM HUD editor", editor, editor::onClose));
	}

	@Override
	public String paletteKeyName() {
		KeyMapping key = paletteKey.get();
		return key == null ? "?" : key.getTranslatedKeyMessage().getString();
	}
}
