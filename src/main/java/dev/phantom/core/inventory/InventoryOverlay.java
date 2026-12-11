package dev.phantom.core.inventory;

import java.util.List;
import java.util.function.IntSupplier;

import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.KeyInput;
import dev.phantom.core.ui.kit.Shapes;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.UiContext;

/**
 * Search bar and slot highlighting drawn on top of a container screen (inventory, chest, furnace…).
 * Game independent: the client adapter feeds it the container rectangle and the visible slots.
 */
public final class InventoryOverlay {
	/** One visible slot in screen coordinates (16×16 item area); {@code item} is null for empty slots. */
	public record SlotView(int x, int y, ItemInfo item) {
	}

	public static final int BAR_HEIGHT = 14;

	private final UiContext ui;
	private final TextField field;
	private final Settings settings;
	private ItemQuery query = ItemQuery.parse("");
	private int barX;
	private int barY;
	private int barW;
	private int matchedStacks;
	private int matchedItems;

	/** Live values read from the module each frame. */
	public interface Settings {
		float dimStrength();

		boolean showTotals();
	}

	private java.util.function.BooleanSupplier sortAvailable = () -> false;
	private java.util.function.BooleanSupplier sorting = () -> false;
	private Runnable onSort = () -> { };
	private int sortX;

	/** Shows a Sort button while {@code available} is true. */
	public InventoryOverlay sortButton(java.util.function.BooleanSupplier available, java.util.function.BooleanSupplier running, Runnable action) {
		this.sortAvailable = available;
		this.sorting = running;
		this.onSort = action;
		return this;
	}

	static final int SORT_WIDTH = 30;

	public InventoryOverlay(IntSupplier accent, String initialQuery, Settings settings) {
		this.ui = new UiContext(accent, () -> true);
		this.settings = settings;
		this.field = new TextField("Search items  ·  @mod  -exclude", 64).onChange(text -> query = ItemQuery.parse(text));
		field.setText(initialQuery == null ? "" : initialQuery);
		query = ItemQuery.parse(field.text());
	}

	public String text() {
		return field.text();
	}

	public boolean focused() {
		return ui.focused() == field;
	}

	public void focus() {
		ui.focus(field);
	}

	public int matchedStacks() {
		return matchedStacks;
	}

	public int matchedItems() {
		return matchedItems;
	}

	/** Places the bar above the container, or below it when there is no room above. */
	public void layout(int left, int top, int imageWidth, int imageHeight, int screenHeight) {
		barW = Math.max(80, imageWidth);
		barX = left;
		barY = top - BAR_HEIGHT - 3 >= 0 ? top - BAR_HEIGHT - 3 : Math.min(screenHeight - BAR_HEIGHT, top + imageHeight + 3);
		int sortSpace = sortAvailable.getAsBoolean() ? SORT_WIDTH + 4 : 0;
		sortX = barX + barW - SORT_WIDTH;
		field.bounds(barX, barY, barW - (settings.showTotals() ? 44 : 0) - sortSpace, BAR_HEIGHT);
	}

	public void render(Canvas canvas, List<SlotView> slots, double mouseX, double mouseY, long nowNanos) {
		ui.beginFrame(mouseX, mouseY, nowNanos);
		matchedStacks = 0;
		matchedItems = 0;

		if (!query.isEmpty()) {
			int dim = Colors.withAlpha(0xFF05060C, settings.dimStrength());
			int accent = ui.accent();

			for (SlotView slot : slots) {
				if (query.matches(slot.item())) {
					matchedStacks++;
					matchedItems += Math.max(1, slot.item().count());
					Shapes.roundOutline(canvas, slot.x() - 1, slot.y() - 1, 18, 18, 2, accent);
					canvas.fill(slot.x(), slot.y(), slot.x() + 16, slot.y() + 16, Colors.withAlpha(accent, 0.18f));
				} else {
					canvas.fill(slot.x(), slot.y(), slot.x() + 16, slot.y() + 16, dim);
				}
			}
		}

		field.render(canvas, ui);

		boolean sortShown = sortAvailable.getAsBoolean();

		if (sortShown) {
			boolean hover = mouseX >= sortX && mouseX < sortX + SORT_WIDTH && mouseY >= barY && mouseY < barY + BAR_HEIGHT;
			boolean running = sorting.getAsBoolean();
			Shapes.roundRect(canvas, sortX, barY, SORT_WIDTH, BAR_HEIGHT, 3, running ? ui.accent() : hover ? PhantomTheme.surfaceRaised() : PhantomTheme.surface());
			String label = running ? "···" : "Sort";
			canvas.text(label, sortX + (SORT_WIDTH - canvas.textWidth(label)) / 2, barY + (BAR_HEIGHT - canvas.lineHeight()) / 2 + 1, PhantomTheme.text(), false);
		}

		if (settings.showTotals()) {
			int px = barX + barW - 40 - (sortShown ? SORT_WIDTH + 4 : 0);
			Shapes.roundRect(canvas, px, barY, 40, BAR_HEIGHT, 3, query.isEmpty() ? PhantomTheme.surface() : Colors.withAlpha(ui.accent(), 0.85f));
			String label = query.isEmpty() ? "—" : matchedItems > 999 ? "999+" : Integer.toString(matchedItems);
			canvas.text(label, px + 20 - canvas.textWidth(label) / 2, barY + (BAR_HEIGHT - canvas.lineHeight()) / 2 + 1, PhantomTheme.text(), false);
		}
	}

	/** @return true when the click landed on the bar (and must not reach the container). */
	public boolean mouseClicked(double mx, double my, int button) {
		if (sortAvailable.getAsBoolean() && mx >= sortX && mx < sortX + SORT_WIDTH && my >= barY && my < barY + BAR_HEIGHT) {
			if (button == 0 && !sorting.getAsBoolean()) {
				onSort.run();
			}

			return true;
		}

		if (field.contains(mx, my)) {
			if (button == 1) {
				field.setText("");
				query = ItemQuery.parse("");
			}

			field.mouseClicked(mx, my, button, ui);
			return true;
		}

		if (focused()) {
			ui.focus(null);
		}

		return false;
	}

	/**
	 * @return true when the key was used by the search bar. While the bar is focused every key except ESC is
	 *         swallowed so that typing "e" does not close the inventory.
	 */
	public boolean keyPressed(KeyInput input) {
		if (!focused()) {
			return false;
		}

		if (input.key() == Key.ESCAPE || input.key() == Key.ENTER) {
			ui.focus(null);
			return input.key() == Key.ENTER;
		}

		field.keyPressed(input, ui);
		return true;
	}

	public boolean charTyped(String text) {
		return focused() && field.charTyped(text, ui);
	}
}
