package dev.phantom.core.hud;

import dev.phantom.core.module.Module;
import dev.phantom.core.ui.kit.Canvas;

/** An element drawn on the in-game HUD, owned by a module and positioned by a {@link HudAnchor}. */
public abstract class HudWidget {
	private final String id;
	private final String name;
	private final Module owner;
	private final HudAnchor anchor;

	protected HudWidget(String id, String name, Module owner, HudAnchor anchor) {
		this.id = id;
		this.name = name;
		this.owner = owner;
		this.anchor = anchor;
	}

	public String id() {
		return id;
	}

	public String name() {
		return name;
	}

	public HudAnchor anchor() {
		return anchor;
	}

	public Module owner() {
		return owner;
	}

	/** Visible when the owning module is enabled and the widget has something to show. */
	public boolean isVisible(GameSnapshot game) {
		return owner.isEnabled();
	}

	/** Measures and caches the size for this frame. Returns {width, height}. */
	public abstract int[] measure(Canvas canvas, GameSnapshot game);

	public abstract void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height);
}
