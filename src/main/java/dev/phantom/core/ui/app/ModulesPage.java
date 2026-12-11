package dev.phantom.core.ui.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.command.FuzzyMatcher;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.module.ModuleManager.EnableResult;
import dev.phantom.core.setting.Setting;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.ScrollPane;
import dev.phantom.core.ui.kit.SettingRow;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.UiContext;

/** Searchable, filterable module catalogue with a settings drawer. */
final class ModulesPage extends Container {
	private final PhantomCore core;
	private final AppState state;
	private final PhantomApp app;
	private final TextField search;

	ModulesPage(PhantomCore core, AppState state, PhantomApp app, TextField search) {
		this.core = core;
		this.state = state;
		this.app = app;
		this.search = search;
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		int chipX = px;

		for (String filter : filters()) {
			String label = switch (filter) {
				case AppState.FILTER_ALL -> "All";
				case AppState.FILTER_FAVOURITES -> "★ Favourites";
				default -> ModuleCategory.valueOf(filter).shortName();
			};
			Canvas measure = app.measureCanvas();
			int w = (measure == null ? label.length() * 6 : measure.textWidth(label)) + 10;

			if (chipX + w > px + pw - 104) {
				break;
			}

			add(new Button(label, () -> {
				state.moduleFilter = filter;
				app.invalidate();
			}).style(Button.Style.GHOST).selectedWhen(() -> state.moduleFilter.equals(filter))).bounds(chipX, py, w, 14);
			chipX += w + 2;
		}

		add(search).bounds(px + pw - 100, py, 100, 14);

		ScrollPane grid = add(new ScrollPane()).bounds(px, py + 20, pw, ph - 20);
		List<Module> shown = visibleModules();
		int cols = pw >= 520 ? 4 : pw >= 300 ? 3 : 2;
		int gap = 5;
		int cardW = (pw - 4 - gap * (cols - 1)) / cols;

		for (int i = 0; i < shown.size(); i++) {
			Module module = shown.get(i);
			int col = i % cols;
			int row = i / cols;
			grid.place(new ModuleCard(module, core.modules(), state, () -> toggle(module), () -> {
				state.openModule = module.id();
				app.invalidate();
			}), col * (cardW + gap), row * (ModuleCard.HEIGHT + gap), cardW, ModuleCard.HEIGHT);
		}

		if (shown.isEmpty()) {
			grid.place(new Label(search.text().isBlank() ? "No modules in this filter." : "No module matches \"" + search.text() + "\"."), 0, 4, pw, 12);
		}

		if (state.openModule != null) {
			core.modules().find(state.openModule).ifPresent(module -> add(drawer(module, px, py, pw, ph)));
		}
	}

	private List<String> filters() {
		List<String> filters = new ArrayList<>(List.of(AppState.FILTER_ALL, AppState.FILTER_FAVOURITES));

		for (ModuleCategory category : ModuleCategory.values()) {
			if (!core.modules().byCategory(category).isEmpty()) {
				filters.add(category.name());
			}
		}

		return filters;
	}

	List<Module> visibleModules() {
		String query = search.text().trim().toLowerCase(Locale.ROOT);
		List<Module> result = new ArrayList<>();

		for (Module module : core.modules().modules()) {
			boolean filterOk = switch (state.moduleFilter) {
				case AppState.FILTER_ALL -> true;
				case AppState.FILTER_FAVOURITES -> state.isFavourite(module.id());
				default -> module.descriptor().category().name().equals(state.moduleFilter);
			};

			if (!filterOk) {
				continue;
			}

			if (!query.isEmpty() && FuzzyMatcher.score(query, module.descriptor().displayName()) < 0
					&& !module.descriptor().description().toLowerCase(Locale.ROOT).contains(query)) {
				continue;
			}

			result.add(module);
		}

		return result;
	}

	private void toggle(Module module) {
		ModuleManager manager = core.modules();

		if (module.isEnabled()) {
			manager.disable(module.id());
			return;
		}

		EnableResult result = manager.enable(module.id());

		switch (result) {
			case ENABLED, ALREADY_ENABLED -> {
			}
			case RESTRICTED -> core.notifications().warn(module.descriptor().displayName(), "Locked: this server has not authorized it.");
			case UNAVAILABLE -> core.notifications().warn(module.descriptor().displayName(),
					"Unavailable: " + manager.unavailableReason(module.id()).orElse("see log"));
			default -> core.notifications().warn(module.descriptor().displayName(), "Could not enable (" + result + "), see log.");
		}
	}

	private Container drawer(Module module, int px, int py, int pw, int ph) {
		int dw = Math.min(230, pw * 3 / 5);
		int dx = px + pw - dw;
		Container drawer = new Container() {
			@Override
			protected void drawBackground(Canvas canvas, UiContext ui) {
				canvas.fill(px, py, dx, py + ph, 0x66090A10);
				canvas.roundPanel(x, y, width, height, 0xFF151827);
				canvas.fill(x, y, x + 1, y + height, ui.accent());
				canvas.text(canvas.ellipsize(module.descriptor().displayName(), width - 30), x + 8, y + 7, PhantomTheme.text(), false);
				String perm = core.modules().permissionState(module).name().replace('_', ' ');
				canvas.text(module.descriptor().category().displayName() + "  ·  " + perm, x + 8, y + 19, PhantomTheme.textMuted(), false);
			}

			@Override
			public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
				if (!super.mouseClicked(mx, my, button, ui) && mx < dx) {
					state.openModule = null;
					app.invalidate();
				}

				return true;
			}

			@Override
			public boolean contains(double mx, double my) {
				return mx >= px && mx < px + pw && my >= py && my < py + ph;
			}
		};
		drawer.bounds(dx, py, dw, ph);
		drawer.add(new Button("✕", () -> {
			state.openModule = null;
			app.invalidate();
		}).style(Button.Style.GHOST)).bounds(dx + dw - 16, py + 4, 12, 12);

		ScrollPane list = drawer.add(new ScrollPane()).bounds(dx + 8, py + 32, dw - 14, ph - 56);
		int rowY = 0;
		list.place(new Label(module.descriptor().description(), PhantomTheme.textMuted(), dw - 20), 0, rowY, dw - 20, 20);
		rowY += 24;
		int shown = 0;

		for (Setting<?> setting : module.settings().all()) {
			if (setting.hidden()) {
				continue;
			}

			list.place(new SettingRow(setting, () -> { }), 0, rowY, dw - 20, SettingRow.HEIGHT);
			rowY += SettingRow.HEIGHT + 2;
			shown++;
		}

		if (shown == 0) {
			list.place(new Label("This module has no settings."), 0, rowY, dw - 20, 12);
		}

		drawer.add(new Button("Reset to defaults", () -> {
			module.settings().all().stream().filter(s -> !s.hidden()).forEach(Setting::reset);
			core.notifications().info(module.descriptor().displayName(), "Settings reset to defaults");
		}).style(Button.Style.SECONDARY)).bounds(dx + 8, py + ph - 20, 90, 14);
		return drawer;
	}
}
