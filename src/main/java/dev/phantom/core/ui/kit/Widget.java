package dev.phantom.core.ui.kit;

/** Base class for retained-mode UI elements. Coordinates are absolute GUI pixels. */
public abstract class Widget {
	protected int x;
	protected int y;
	protected int width;
	protected int height;
	protected boolean visible = true;
	private boolean focused;
	private String tooltip;

	@SuppressWarnings("unchecked")
	public <T extends Widget> T bounds(int x, int y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		onBoundsChanged();
		return (T) this;
	}

	protected void onBoundsChanged() {
	}

	public int x() {
		return x;
	}

	public int y() {
		return y;
	}

	public int width() {
		return width;
	}

	public int height() {
		return height;
	}

	public boolean visible() {
		return visible;
	}

	public void setVisible(boolean visible) {
		this.visible = visible;
	}

	@SuppressWarnings("unchecked")
	public <T extends Widget> T tooltip(String tooltip) {
		this.tooltip = tooltip;
		return (T) this;
	}

	public String tooltip() {
		return tooltip;
	}

	public boolean contains(double mx, double my) {
		return visible && mx >= x && my >= y && mx < x + width && my < y + height;
	}

	/** Draws the widget; hovered widgets publish their tooltip through the context. */
	public final void render(Canvas canvas, UiContext ui) {
		if (!visible) {
			return;
		}

		draw(canvas, ui);

		if (tooltip != null && ui.hovered(this)) {
			ui.setTooltip(tooltip);
		}
	}

	protected abstract void draw(Canvas canvas, UiContext ui);

	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		return false;
	}

	public boolean mouseReleased(double mx, double my, int button, UiContext ui) {
		return false;
	}

	public boolean mouseDragged(double mx, double my, int button, double dx, double dy, UiContext ui) {
		return false;
	}

	public boolean mouseScrolled(double mx, double my, double amount, UiContext ui) {
		return false;
	}

	public boolean keyPressed(KeyInput key, UiContext ui) {
		return false;
	}

	public boolean charTyped(String text, UiContext ui) {
		return false;
	}

	public boolean isFocused() {
		return focused;
	}

	/**
	 * Whether this widget takes typed text while focused. Hosts use it to switch the platform's text input on
	 * (Minecraft 26.4 only delivers characters to a screen while text input is active).
	 */
	public boolean acceptsText() {
		return false;
	}

	void setFocused(boolean focused) {
		this.focused = focused;
	}

	/** Called every frame before rendering, for widgets whose content depends on live state. */
	public void tick(UiContext ui) {
	}
}
