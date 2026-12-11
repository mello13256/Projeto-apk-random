package dev.phantom.core.ui.app;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.storage.JsonStore;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.KeyInput;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.UiRoot;

/** The PHANTOM main window: sidebar navigation and the active page. */
public final class PhantomApp extends UiRoot {
	private static final int SIDEBAR = 76;
	private static final int HEADER = 22;

	private final PhantomCore core;
	private final AppHost host;
	private final AppState state;
	private final TextField search = new TextField("Search modules", 40);
	private final DashboardPage dashboard;
	private final ModulesPage modules;
	private final ProfilesPage profiles;
	private final ExtensionsPage extensions;
	private final SettingsPage settings;
	private final PerformancePage performance;
	private final WorldPage world;
	private final WorkflowsPage workflows;
	private Canvas measure;
	private int panelX;
	private int panelY;
	private int panelW;
	private int panelH;

	public PhantomApp(PhantomCore core, AppHost host) {
		super(new UiContext(core.global().accentColor::get, core.global().animations::get));
		this.core = core;
		this.host = host;
		this.state = new AppState(new JsonStore(core.configDir().resolve("ui.json"), core.logger()));
		this.search.onChange(text -> invalidate());
		this.dashboard = new DashboardPage(core, host, state, this);
		this.modules = new ModulesPage(core, state, this, search);
		this.profiles = new ProfilesPage(core, this);
		this.extensions = new ExtensionsPage(core, this);
		this.settings = new SettingsPage(core);
		this.performance = new PerformancePage(core);
		this.world = new WorldPage(core, this);
		this.workflows = new WorkflowsPage(core, this);
	}

	public AppState state() {
		return state;
	}

	Canvas measureCanvas() {
		return measure;
	}

	@Override
	public void frame(Canvas canvas, double mouseX, double mouseY, long nowNanos) {
		if (measure == null) {
			measure = canvas;
			invalidate();
		}

		measure = canvas;
		core.global().refreshTheme();
		super.frame(canvas, mouseX, mouseY, nowNanos);
	}

	@Override
	public void layout(int sw, int sh) {
		clear();
		panelW = Math.min(sw - 12, 600);
		panelH = Math.min(sh - 12, 340);
		panelX = (sw - panelW) / 2;
		panelY = (sh - panelH) / 2;
		bounds(0, 0, sw, sh);

		int navY = panelY + 30;

		for (AppState.Page page : AppState.Page.values()) {
			add(new Button(page.title(), () -> navigate(page))
					.style(Button.Style.GHOST)
					.selectedWhen(() -> state.page == page)).bounds(panelX + 6, navY, SIDEBAR - 12, 15);
			navY += 17;
		}

		add(new Button("HUD editor", host::openHudEditor).style(Button.Style.GHOST)).bounds(panelX + 6, navY + 6, SIDEBAR - 12, 15);
		add(new Button("Palette", host::openPalette).style(Button.Style.GHOST).tooltip("Shortcut: " + host.paletteKeyName()))
				.bounds(panelX + 6, navY + 23, SIDEBAR - 12, 15);

		int cx = panelX + SIDEBAR + 8;
		int cy = panelY + HEADER + 8;
		int cw = panelW - SIDEBAR - 16;
		int ch = panelH - HEADER - 14;

		switch (state.page) {
			case DASHBOARD -> add(dashboard).build(cx, cy, cw, ch);
			case MODULES -> add(modules).build(cx, cy, cw, ch);
			case PERFORMANCE -> add(performance).build(cx, cy, cw, ch);
			case WORLD -> add(world).build(cx, cy, cw, ch);
			case AUTOMATION -> add(workflows).build(cx, cy, cw, ch);
			case PROFILES -> add(profiles).build(cx, cy, cw, ch);
			case EXTENSIONS -> add(extensions).build(cx, cy, cw, ch);
			case SETTINGS -> add(settings).build(cx, cy, cw, ch);
		}
	}

	void navigate(AppState.Page page) {
		state.page = page;
		state.openModule = null;
		state.save();
		invalidate();
	}

	@Override
	protected void drawBackground(Canvas canvas, UiContext ui) {
		int accent = ui.accent();
		canvas.panel(panelX, panelY, panelW, panelH, Colors.withAlpha(PhantomTheme.background(), 0.96f));
		canvas.panel(panelX, panelY, SIDEBAR, panelH, PhantomTheme.surface());
		canvas.gradient(panelX + SIDEBAR, panelY, panelX + panelW - 1, panelY + HEADER, Colors.withAlpha(accent, 0.10f), 0x00000000);
		canvas.textScaled("PHANTOM", panelX + 8, panelY + 9, 1.25f, accent);
		canvas.text(state.page.title(), panelX + SIDEBAR + 8, panelY + 8, PhantomTheme.text(), false);
		String right = "Profile: " + core.profiles().active();
		canvas.text(right, panelX + panelW - canvas.textWidth(right) - 8, panelY + 8, PhantomTheme.textMuted(), false);
		canvas.fill(panelX + SIDEBAR, panelY + HEADER, panelX + panelW, panelY + HEADER + 1, PhantomTheme.divider());
		canvas.text("v" + versionLabel(), panelX + 8, panelY + panelH - 12, PhantomTheme.textMuted(), false);
	}

	private static String versionLabel() {
		String v = PhantomApp.class.getPackage().getImplementationVersion();
		return v == null ? "dev" : v;
	}

	@Override
	protected boolean onKey(KeyInput key) {
		if (key.key() == Key.ESCAPE && state.openModule != null) {
			state.openModule = null;
			invalidate();
			return true;
		}

		return false;
	}

	/** Writes a performance report (also exposed as a palette command). */
	public static void savePerformanceReport(PhantomCore core) {
		PerformancePage.saveReport(core);
	}

	/** Adds a waypoint at the player's position (palette command). */
	public static void addWaypointHere(PhantomCore core) {
		dev.phantom.core.world.Waypoint w = WorldPage.addHere(core, null, PhantomTheme.SECONDARY);
		core.notifications().info("Waypoint added", w.name() + " at " + w.x() + " " + w.y() + " " + w.z());
	}

	/** Called by the client when the screen closes. */
	public void onClose() {
		state.save();
		core.save();
	}
}
