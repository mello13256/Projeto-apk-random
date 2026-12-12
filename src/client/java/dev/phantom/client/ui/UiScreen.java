package dev.phantom.client.ui;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.KeyInput;
import dev.phantom.core.ui.kit.UiRoot;

/**
 * Hosts a PHANTOM {@link UiRoot} inside a Minecraft screen: forwards drawing and input.
 * Signatures verified against Minecraft 26.4 (javap of Screen / GuiEventListener / input records).
 */
public final class UiScreen extends Screen {
	private final UiRoot root;
	private final Runnable onRemoved;
	private final GuiCanvas canvas;

	public UiScreen(String title, UiRoot root, Runnable onRemoved) {
		super(Component.literal(title));
		this.root = root;
		this.onRemoved = onRemoved;
		this.canvas = new GuiCanvas(Minecraft.getInstance().font);
	}

	@Override
	protected void init() {
		root.resize(this.width, this.height);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// Background (including blur) was already extracted by Screen before this call.
		root.frame(canvas.bind(graphics), graphics.mouseX(), graphics.mouseY(), System.nanoTime());
	}

	/** The first input events of each session are logged, to diagnose interfaces that do not react on some machines. */
	private static int diagnosticsLeft = 40;
	private static final org.slf4j.Logger INPUT_LOG = org.slf4j.LoggerFactory.getLogger("PHANTOM input");

	private void diagnose(String what) {
		if (diagnosticsLeft > 0) {
			diagnosticsLeft--;
			INPUT_LOG.info("{} | screen {}x{} root {}x{} focus {}", what, width, height, root.layoutWidth(), root.layoutHeight(),
					root.ui().focused() == null ? "none" : root.ui().focused().getClass().getSimpleName());
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		boolean handled = false;
		RuntimeException failure = null;

		try {
			handled = root.click(event.x(), event.y(), event.button());
		} catch (RuntimeException e) {
			failure = e;
		}

		diagnose(String.format(java.util.Locale.ROOT, "click x=%.1f y=%.1f button=%d handled=%s under=%s%s", event.x(), event.y(), event.button(), handled,
				root.pathAt(event.x(), event.y()), failure == null ? "" : " FAILED " + failure));

		if (failure != null) {
			throw failure;
		}

		return handled || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		return root.release(event.x(), event.y(), event.button()) || super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		return root.drag(event.x(), event.y(), event.button(), dx, dy) || super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		return root.scroll(x, y, vertical) || super.mouseScrolled(x, y, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		// The UI gets the key first (e.g. Esc closes a drawer); otherwise vanilla handles it (Esc closes the screen).
		boolean handled = root.key(map(event));
		diagnose("key " + event.key() + " handled=" + handled);
		return handled || super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		boolean handled = root.type(event.codepointAsString());
		diagnose("char '" + event.codepointAsString() + "' handled=" + handled);
		return handled || super.charTyped(event);
	}

	@Override
	public void removed() {
		onRemoved.run();
		super.removed();
	}

	public static KeyInput map(KeyEvent event) {
		int k = event.key();
		Key key;

		if (event.isEscape()) {
			key = Key.ESCAPE;
		} else if (event.isSelectAll()) {
			key = Key.SELECT_ALL;
		} else if (k == InputConstants.KEY_RETURN) {
			key = Key.ENTER;
		} else if (k == InputConstants.KEY_TAB) {
			key = Key.TAB;
		} else if (k == InputConstants.KEY_BACKSPACE) {
			key = Key.BACKSPACE;
		} else if (k == InputConstants.KEY_DELETE) {
			key = Key.DELETE;
		} else if (k == InputConstants.KEY_LEFT) {
			key = Key.LEFT;
		} else if (k == InputConstants.KEY_RIGHT) {
			key = Key.RIGHT;
		} else if (k == InputConstants.KEY_UP) {
			key = Key.UP;
		} else if (k == InputConstants.KEY_DOWN) {
			key = Key.DOWN;
		} else if (k == InputConstants.KEY_HOME) {
			key = Key.HOME;
		} else if (k == InputConstants.KEY_END) {
			key = Key.END;
		} else if (k == InputConstants.KEY_PAGEUP) {
			key = Key.PAGE_UP;
		} else if (k == InputConstants.KEY_PAGEDOWN) {
			key = Key.PAGE_DOWN;
		} else {
			key = Key.OTHER;
		}

		return new KeyInput(key, event.hasShiftDown(), event.hasControlDown(), event.hasAltDown());
	}
}
