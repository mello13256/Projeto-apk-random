package dev.phantom.core.ui.app;

import java.util.List;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.command.CommandRegistry.Match;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.KeyInput;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.UiRoot;

/**
 * Keyboard-first command palette: type to fuzzy search, Up/Down to move, Enter to run,
 * Tab to toggle favourite, Esc to close. Empty query shows favourites and recent commands.
 */
public final class CommandPaletteUi extends UiRoot {
	private static final int ROWS = 9;
	private static final int ROW_H = 14;

	private final PhantomCore core;
	private final AppHost host;
	private final TextField query = new TextField("Search commands, modules, profiles...", 60);
	private List<Match> results = List.of();
	private int selected;
	private int boxX;
	private int boxY;
	private int boxW;

	public CommandPaletteUi(PhantomCore core, AppHost host) {
		super(new UiContext(core.global().accentColor::get, core.global().animations::get));
		this.core = core;
		this.host = host;
		query.onChange(text -> refresh());
		query.onSubmit(text -> runSelected());
		refresh();
	}

	private void refresh() {
		results = core.commands().search(query.text(), 50);
		selected = Math.min(selected, Math.max(0, results.size() - 1));
	}

	public List<Match> results() {
		return results;
	}

	public int selected() {
		return selected;
	}

	@Override
	public void layout(int sw, int sh) {
		clear();
		bounds(0, 0, sw, sh);
		boxW = Math.min(sw - 20, 340);
		boxX = (sw - boxW) / 2;
		boxY = Math.max(10, sh / 6);
		add(query).bounds(boxX + 6, boxY + 6, boxW - 12, 16);
		ui.focus(query);
	}

	private int first() {
		return Math.max(0, Math.min(selected - ROWS + 1, results.size() - ROWS));
	}

	@Override
	protected void drawBackground(Canvas canvas, UiContext ui) {
		int listH = Math.max(1, Math.min(ROWS, results.size())) * ROW_H;
		int boxH = 28 + listH + 16;
		canvas.roundPanel(boxX, boxY, boxW, boxH, 0xF5121521);
		canvas.outline(boxX, boxY, boxW, boxH, PhantomTheme.divider());
		int ry = boxY + 26;

		if (results.isEmpty()) {
			canvas.text("No matching command", boxX + 10, ry + 3, PhantomTheme.textMuted(), false);
		}

		int start = first();

		for (int i = start; i < Math.min(results.size(), start + ROWS); i++) {
			Match m = results.get(i);
			int rowY = ry + (i - start) * ROW_H;
			boolean isSelected = i == selected;

			if (isSelected) {
				canvas.roundPanel(boxX + 4, rowY, boxW - 8, ROW_H - 1, Colors.withAlpha(ui.accent(), 0.22f));
			}

			String star = m.favourite() ? "★ " : "";
			canvas.text(canvas.ellipsize(star + m.command().title(), boxW - 100), boxX + 10, rowY + 3, isSelected ? PhantomTheme.text() : Colors.fade(PhantomTheme.text(), 0.85f), false);
			String cat = m.command().category();
			canvas.text(cat, boxX + boxW - 10 - canvas.textWidth(cat), rowY + 3, PhantomTheme.textMuted(), false);
		}

		canvas.text("↑↓ move   Enter run   Tab favourite   Esc close", boxX + 10, boxY + boxH - 12, PhantomTheme.textMuted(), false);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext context) {
		int ry = boxY + 26;

		if (mx >= boxX && mx < boxX + boxW && my >= ry && my < ry + ROWS * ROW_H) {
			int index = first() + (int) ((my - ry) / ROW_H);

			if (index < results.size()) {
				selected = index;
				runSelected();
				return true;
			}
		}

		return super.mouseClicked(mx, my, button, context);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount, UiContext context) {
		move(amount > 0 ? -1 : 1);
		return true;
	}

	@Override
	public boolean key(KeyInput key) {
		switch (key.key()) {
			case UP -> move(-1);
			case DOWN -> move(1);
			case PAGE_UP -> move(-ROWS);
			case PAGE_DOWN -> move(ROWS);
			case TAB -> {
				if (!results.isEmpty()) {
					core.commands().toggleFavourite(results.get(selected).command().id());
					refresh();
				}
			}
			case ENTER -> runSelected();
			default -> {
				return super.key(key);
			}
		}

		return true;
	}

	private void move(int delta) {
		if (!results.isEmpty()) {
			selected = Math.floorMod(selected + delta, results.size());
		}
	}

	private void runSelected() {
		if (results.isEmpty()) {
			return;
		}

		String id = results.get(selected).command().id();
		host.close();
		core.commands().execute(id);
	}
}
