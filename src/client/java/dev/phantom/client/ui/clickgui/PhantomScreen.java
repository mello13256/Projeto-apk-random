package dev.phantom.client.ui.clickgui;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleManager;
import dev.phantom.core.module.ModuleManager.EnableResult;
import dev.phantom.core.permission.PermissionState;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.ColorSetting;
import dev.phantom.core.setting.EnumSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.setting.Setting;
import dev.phantom.core.setting.SettingContainer;
import dev.phantom.core.ui.Animation;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;

/**
 * Phase 1 ClickGUI: categories → modules → settings, in a three-column panel.
 *
 * <p>Interaction uses vanilla {@link Button} widgets on purpose: their input handling is part of
 * the verified 26.4 API surface, so every control on this screen works. PHANTOM's own widget
 * toolkit (custom input handling, drag, search) is Phase 2 work once the input event API has been
 * verified in game. Every action rebuilds the widgets, which keeps state and labels in sync.</p>
 */
public final class PhantomScreen extends Screen {
	private static final int HEADER = 22;
	private static final int FOOTER = 16;
	private static final int ROW = PhantomTheme.ROW_HEIGHT + 2;
	private static final int GAP = PhantomTheme.SPACING;
	private static final String GLOBAL_KEY = "global";

	/** Survives closing and reopening the screen within a session. */
	private static ModuleCategory lastCategory = ModuleCategory.HUD;
	private static String lastSelection = GLOBAL_KEY;

	private final PhantomCore core;
	private final Animation openAnimation = new Animation(PhantomTheme.TRANSITION_NANOS);
	private String status = "";
	private int statusColor = PhantomTheme.TEXT_MUTED;
	private int modulePage;
	private int settingPage;

	// Layout computed in init(); also used for drawing.
	private int panelX;
	private int panelY;
	private int panelW;
	private int panelH;
	private int categoryX;
	private int categoryW;
	private int moduleX;
	private int moduleW;
	private int settingX;
	private int settingW;
	private int bodyY;
	private int bodyH;
	private String settingsTitle = "";

	public PhantomScreen(PhantomCore core) {
		super(Component.literal("PHANTOM"));
		this.core = core;
		openAnimation.setInstant(!core.global().animations.get());
		openAnimation.animateTo(true, System.nanoTime());
	}

	@Override
	protected void init() {
		panelW = Math.min(this.width - 20, 480);
		panelH = Math.min(this.height - 20, 300);
		panelX = (this.width - panelW) / 2;
		panelY = (this.height - panelH) / 2;
		bodyY = panelY + HEADER + GAP;
		bodyH = panelH - HEADER - FOOTER - GAP * 2;

		categoryX = panelX + GAP;
		categoryW = Math.max(90, panelW * 26 / 100);
		moduleX = categoryX + categoryW + GAP;
		moduleW = Math.max(100, panelW * 32 / 100);
		settingX = moduleX + moduleW + GAP;
		settingW = panelX + panelW - GAP - settingX;

		buildCategories();
		buildModules();
		buildSettings();
	}

	private void buildCategories() {
		int y = bodyY;
		int lastRowY = bodyY + bodyH - PhantomTheme.ROW_HEIGHT - ROW;

		for (ModuleCategory category : ModuleCategory.values()) {
			List<Module> modules = core.modules().byCategory(category);

			// The searchable catalogue (Phase 2) replaces this list; until then never overlap the footer button.
			if (y > lastRowY) {
				break;
			}

			// Only departments that already contain modules are listed: no empty, dead entries.
			if (modules.isEmpty()) {
				continue;
			}

			String prefix = category == lastCategory ? "> " : "";
			Button button = Button.builder(Component.literal(prefix + category.displayName()), b -> {
						lastCategory = category;
						modulePage = 0;
						rebuildWidgets();
					})
					.pos(categoryX, y)
					.size(categoryW, PhantomTheme.ROW_HEIGHT)
					.tooltip(Tooltip.create(Component.literal(modules.size() + " module(s)")))
					.build();
			button.active = category != lastCategory;
			this.addRenderableWidget(button);
			y += ROW;
		}

		String prefix = GLOBAL_KEY.equals(lastSelection) ? "> " : "";
		Button global = Button.builder(Component.literal(prefix + "Client settings"), b -> {
					lastSelection = GLOBAL_KEY;
					settingPage = 0;
					rebuildWidgets();
				})
				.pos(categoryX, bodyY + bodyH - PhantomTheme.ROW_HEIGHT)
				.size(categoryW, PhantomTheme.ROW_HEIGHT)
				.tooltip(Tooltip.create(Component.literal("Accent colour, animations and other client-wide options.")))
				.build();
		global.active = !GLOBAL_KEY.equals(lastSelection);
		this.addRenderableWidget(global);
	}

	private void buildModules() {
		List<Module> modules = core.modules().byCategory(lastCategory);
		int perPage = Math.max(1, (bodyH - ROW) / ROW);
		modulePage = clampPage(modulePage, modules.size(), perPage);
		int y = bodyY;
		int selectW = 20;

		for (Module module : page(modules, modulePage, perPage)) {
			ModuleManager manager = core.modules();
			PermissionState permission = manager.permissionState(module);
			boolean ready = manager.isReady(module.id());
			String state = !ready ? "N/A" : (module.isEnabled() ? "ON" : (permission.allowsOperation() ? "OFF" : "LOCKED"));

			Button toggle = Button.builder(Component.literal(module.descriptor().displayName() + ": " + state), b -> toggle(module))
					.pos(moduleX, y)
					.size(moduleW - selectW - 2, PhantomTheme.ROW_HEIGHT)
					.tooltip(Tooltip.create(Component.literal(moduleTooltip(module, permission))))
					.build();
			toggle.active = ready;
			this.addRenderableWidget(toggle);

			boolean selected = module.id().equals(lastSelection);
			Button select = Button.builder(Component.literal(selected ? "<" : ">"), b -> {
						lastSelection = module.id();
						settingPage = 0;
						rebuildWidgets();
					})
					.pos(moduleX + moduleW - selectW, y)
					.size(selectW, PhantomTheme.ROW_HEIGHT)
					.tooltip(Tooltip.create(Component.literal("Show settings")))
					.build();
			select.active = ready && !selected && !module.settings().isEmpty();
			this.addRenderableWidget(select);
			y += ROW;
		}

		addPager(moduleX, moduleW, modules.size(), perPage, modulePage, delta -> {
			modulePage += delta;
			rebuildWidgets();
		});
	}

	private void buildSettings() {
		SettingContainer container;

		if (GLOBAL_KEY.equals(lastSelection)) {
			container = core.global().container();
			settingsTitle = "Client settings";
		} else {
			Module module = core.modules().find(lastSelection).orElse(null);

			if (module == null) {
				lastSelection = GLOBAL_KEY;
				buildSettings();
				return;
			}

			container = module.settings();
			settingsTitle = module.descriptor().displayName();
		}

		List<Setting<?>> settings = new ArrayList<>(container.all());
		int top = bodyY + 12;
		int perPage = Math.max(1, (bodyY + bodyH - ROW - top) / ROW);
		settingPage = clampPage(settingPage, settings.size(), perPage);
		int y = top;

		for (Setting<?> setting : page(settings, settingPage, perPage)) {
			addSettingControl(setting, y);
			y += ROW;
		}

		addPager(settingX, settingW, settings.size(), perPage, settingPage, delta -> {
			settingPage += delta;
			rebuildWidgets();
		});
	}

	private void addSettingControl(Setting<?> setting, int y) {
		Tooltip tooltip = Tooltip.create(Component.literal(setting.description()));
		String label = setting.name() + ": " + setting.displayValue();

		switch (setting) {
			case BooleanSetting bool -> addButton(label, settingX, y, settingW, tooltip, bool::toggle);
			case EnumSetting<?> choice -> addButton(label, settingX, y, settingW, tooltip, choice::cycle);
			case ColorSetting color -> addButton(label, settingX, y, settingW - 16, tooltip, color::cycle);
			case NumberSetting number -> {
				int stepW = 18;
				Button minus = addButton("-", settingX, y, stepW, tooltip, number::decrement);
				Button value = addButton(label, settingX + stepW + 2, y, settingW - stepW * 2 - 4, tooltip, () -> {
				});
				value.active = false;
				Button plus = addButton("+", settingX + settingW - stepW, y, stepW, tooltip, number::increment);
				minus.active = number.get() > number.min();
				plus.active = number.get() < number.max();
			}
		}
	}

	private Button addButton(String label, int x, int y, int w, Tooltip tooltip, Runnable action) {
		Button button = Button.builder(Component.literal(label), b -> {
					action.run();
					rebuildWidgets();
				})
				.pos(x, y)
				.size(w, PhantomTheme.ROW_HEIGHT)
				.tooltip(tooltip)
				.build();
		return this.addRenderableWidget(button);
	}

	private void addPager(int x, int w, int total, int perPage, int current, java.util.function.IntConsumer move) {
		if (total <= perPage) {
			return;
		}

		int pages = (total + perPage - 1) / perPage;
		int y = bodyY + bodyH - PhantomTheme.ROW_HEIGHT;
		int half = (w - 2) / 2;
		Button prev = Button.builder(Component.literal("<  " + (current + 1) + "/" + pages), b -> move.accept(-1))
				.pos(x, y).size(half, PhantomTheme.ROW_HEIGHT).build();
		Button next = Button.builder(Component.literal(">"), b -> move.accept(1))
				.pos(x + half + 2, y).size(w - half - 2, PhantomTheme.ROW_HEIGHT).build();
		prev.active = current > 0;
		next.active = current < pages - 1;
		this.addRenderableWidget(prev);
		this.addRenderableWidget(next);
	}

	private void toggle(Module module) {
		ModuleManager manager = core.modules();

		if (module.isEnabled()) {
			manager.disable(module.id());
			setStatus(module.descriptor().displayName() + " disabled", PhantomTheme.TEXT_MUTED);
		} else {
			EnableResult result = manager.enable(module.id());

			switch (result) {
				case ENABLED, ALREADY_ENABLED -> setStatus(module.descriptor().displayName() + " enabled", PhantomTheme.SUCCESS);
				case RESTRICTED -> setStatus("Locked: this server has not authorized " + module.descriptor().displayName(), PhantomTheme.WARNING);
				case DEPENDENCY_FAILED -> setStatus("A required module could not be enabled", PhantomTheme.WARNING);
				default -> setStatus("Could not enable " + module.descriptor().displayName() + " (" + result + "), see log", PhantomTheme.WARNING);
			}
		}

		rebuildWidgets();
	}

	private String moduleTooltip(Module module, PermissionState permission) {
		StringBuilder text = new StringBuilder(module.descriptor().description());
		core.modules().unavailableReason(module.id()).ifPresent(reason -> text.append(" | Unavailable: ").append(reason));
		text.append(" | Permission: ").append(permission);
		return text.toString();
	}

	private void setStatus(String message, int color) {
		this.status = message;
		this.statusColor = color;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// The background (including the menu blur) is already extracted by
		// Screen.extractRenderStateWithTooltipAndSubtitles before this method runs.
		// Calling extractBackground here blurs twice and 26.4 throws
		// "Can only blur once per frame" (verified in game, 2026-12-11).
		float alpha = openAnimation.value(System.nanoTime());
		int accent = core.global().accentColor.get();

		graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, Colors.fade(Colors.withAlpha(PhantomTheme.BACKGROUND, 0.92f), alpha));
		graphics.fill(panelX, panelY, panelX + panelW, panelY + HEADER, Colors.fade(PhantomTheme.SURFACE, alpha));
		graphics.fill(panelX, panelY + HEADER - 1, panelX + panelW, panelY + HEADER, Colors.fade(accent, alpha));

		int textY = panelY + (HEADER - this.font.lineHeight) / 2 + 1;
		graphics.text(this.font, "PHANTOM", panelX + GAP + 2, textY, Colors.fade(accent, alpha));
		graphics.text(this.font, "CLIENT", panelX + GAP + 2 + this.font.width(Component.literal("PHANTOM ")), textY,
				Colors.fade(PhantomTheme.TEXT_MUTED, alpha));
		String grant = "Grant: " + core.permissions().currentGrant().sourceId();
		graphics.text(this.font, grant, panelX + panelW - GAP - this.font.width(Component.literal(grant)), textY,
				Colors.fade(PhantomTheme.TEXT_MUTED, alpha));

		graphics.fill(moduleX - GAP / 2 - 1, bodyY, moduleX - GAP / 2, bodyY + bodyH, Colors.fade(PhantomTheme.DIVIDER, alpha));
		graphics.fill(settingX - GAP / 2 - 1, bodyY, settingX - GAP / 2, bodyY + bodyH, Colors.fade(PhantomTheme.DIVIDER, alpha));
		graphics.text(this.font, settingsTitle, settingX, bodyY, Colors.fade(PhantomTheme.TEXT, alpha));

		drawColorSwatches(graphics, alpha);

		if (!status.isEmpty()) {
			graphics.text(this.font, status, panelX + GAP + 2, panelY + panelH - FOOTER + 4, Colors.fade(statusColor, alpha));
		}

		super.extractRenderState(graphics);
	}

	/** Paints the current colour next to each visible colour setting button. */
	private void drawColorSwatches(GuiGraphicsExtractor graphics, float alpha) {
		SettingContainer container = GLOBAL_KEY.equals(lastSelection)
				? core.global().container()
				: core.modules().find(lastSelection).map(Module::settings).orElse(null);

		if (container == null) {
			return;
		}

		int top = bodyY + 12;
		int perPage = Math.max(1, (bodyY + bodyH - ROW - top) / ROW);
		List<Setting<?>> visible = page(new ArrayList<>(container.all()), settingPage, perPage);

		for (int i = 0; i < visible.size(); i++) {
			if (visible.get(i) instanceof ColorSetting color) {
				int x = settingX + settingW - 14;
				int y = top + i * ROW + 2;
				graphics.fill(x - 1, y - 1, x + 15, y + PhantomTheme.ROW_HEIGHT - 3, Colors.fade(PhantomTheme.DIVIDER, alpha));
				graphics.fill(x, y, x + 14, y + PhantomTheme.ROW_HEIGHT - 4, Colors.fade(color.get(), alpha));
			}
		}
	}

	@Override
	public void onClose() {
		core.save();
		super.onClose();
	}

	private static int clampPage(int page, int total, int perPage) {
		int pages = Math.max(1, (total + perPage - 1) / perPage);
		return Math.max(0, Math.min(page, pages - 1));
	}

	private static <T> List<T> page(List<T> items, int page, int perPage) {
		int from = Math.min(items.size(), page * perPage);
		int to = Math.min(items.size(), from + perPage);
		return items.subList(from, to);
	}
}
