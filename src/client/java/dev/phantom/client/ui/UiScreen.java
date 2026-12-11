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

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return root.click(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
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
		return root.key(map(event)) || super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		return root.type(event.codepointAsString()) || super.charTyped(event);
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
