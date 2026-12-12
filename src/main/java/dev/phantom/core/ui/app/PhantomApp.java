package dev.phantom.core.ui.app;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.storage.JsonStore;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Key;
import dev.phantom.core.ui.kit.Shapes;
import dev.phantom.core.ui.kit.KeyInput;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.UiRoot;

/** The PHANTOM main window: sidebar navigation and the active page. */
public final class PhantomApp extends UiRoot {
	private static final int SIDEBAR = 30;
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
		this.settings = new SettingsPage(core, this::invalidate);
		this.performance = new PerformancePage(core);
		this.world = new WorldPage(core, this);
		this.workflows = new WorkflowsPage(core, this);
	}

	/** Shows the Automation page with a workflow open in the editor. */
	public void openWorkflow(dev.phantom.core.automation.Workflow workflow) {
		state().page = AppState.Page.AUTOMATION;
		workflows.select(workflow);
		invalidate();
	}

	/** GUI position of the module search field's centre (for the in-game input test), or null when not shown. */
	public double[] searchFieldCenter() {
		return children().contains(search) || modulesShowsSearch() ? new double[] {search.x() + 8, search.y() + search.height() / 2.0} : null;
	}

	private boolean modulesShowsSearch() {
		return search.width() > 0;
	}

	public String searchText() {
		return search.text();
	}

	/** GUI position of a sidebar tab's centre (for the in-game input test). */
	public double[] tabCenter(AppState.Page page) {
		for (dev.phantom.core.ui.kit.Widget w : children()) {
			if (w instanceof IconButton b && b.page == page) {
				return new double[] {b.x() + b.width() / 2.0, b.y() + b.height() / 2.0};
			}
		}

		return null;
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

	static String icon(AppState.Page page) {
		return switch (page) {
			case DASHBOARD -> "\u25a6";
			case MODULES -> "\u25c8";
			case WORLD -> "\u25ce";
			case PERFORMANCE -> "\u26a1";
			case AUTOMATION -> "\u2699";
			case PROFILES -> "\u263b";
			case EXTENSIONS -> "\u2726";
			case SETTINGS -> "\u263c";
		};
	}

	@Override
	public void layout(int sw, int sh) {
		clear();
		panelW = Math.min(sw - 10, 620);
		panelH = Math.min(sh - 10, 350);
		panelX = (sw - panelW) / 2;
		panelY = (sh - panelH) / 2;
		bounds(0, 0, sw, sh);

		int navY = panelY + 34;

		for (AppState.Page page : AppState.Page.values()) {
			if (page == AppState.Page.SETTINGS) {
				continue;
			}

			add(new IconButton(icon(page), page.title(), () -> navigate(page), () -> state.page == page).forPage(page)).bounds(panelX + 6, navY, SIDEBAR - 12, 18);
			navY += 21;
		}

		add(new IconButton(icon(AppState.Page.SETTINGS), "Settings", () -> navigate(AppState.Page.SETTINGS), () -> state.page == AppState.Page.SETTINGS))
				.bounds(panelX + 6, panelY + panelH - 46, SIDEBAR - 12, 18);
		add(new Avatar(() -> navigate(AppState.Page.PROFILES))).bounds(panelX + 7, panelY + panelH - 24, SIDEBAR - 14, SIDEBAR - 14);

		int barX = panelX + SIDEBAR + 6;
		int barW = panelW - SIDEBAR - 12;
		int iconX = barX + barW - 24;
		add(new IconButton("\u2726", "Command palette (" + host.paletteKeyName() + ")", host::openPalette, () -> false)).bounds(iconX - 44, panelY + 8, 18, 16);
		add(new IconButton("\u2725", "HUD editor", host::openHudEditor, () -> false)).bounds(iconX - 22, panelY + 8, 18, 16);
		add(new IconButton("\u266a", "Notifications", () -> navigate(AppState.Page.DASHBOARD), () -> false)
				.badgeWhen(() -> !core.notifications().recent().isEmpty() && System.currentTimeMillis() - core.notifications().recent().get(0).createdMillis() < 60_000))
				.bounds(iconX, panelY + 8, 18, 16);

		int cx = panelX + SIDEBAR + 6;
		int cy = panelY + HEADER + 12;
		int cw = panelW - SIDEBAR - 12;
		int ch = panelH - HEADER - 18;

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

	/** Profile avatar: initial of the active profile in an accent ring. */
	private final class Avatar extends dev.phantom.core.ui.kit.Widget {
		private final Runnable action;

		Avatar(Runnable action) {
			this.action = action;
			tooltip("Profiles");
		}

		@Override
		protected void draw(Canvas canvas, UiContext ui) {
			double r = width / 2.0;
			Shapes.circle(canvas, x + r, y + r, r, Colors.lerp(ui.accent(), PhantomTheme.SECONDARY, 0.4f));
			Shapes.circle(canvas, x + r, y + r, r - 1.2, PhantomTheme.background());
			String initial = core.profiles().active().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
			canvas.text(initial, x + (width - canvas.textWidth(initial)) / 2, y + (height - canvas.lineHeight()) / 2 + 1, PhantomTheme.text(), false);
			Shapes.circle(canvas, x + width - 1.5, y + height - 1.5, 1.6, PhantomTheme.success());
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
			action.run();
			return true;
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
		Shapes.glow(canvas, panelX, panelY, panelW, panelH, 7, accent, 4);
		Shapes.roundRectGradient(canvas, panelX, panelY, panelW, panelH, 7, PhantomTheme.WINDOW_TOP, PhantomTheme.WINDOW_BOTTOM);
		// Soft accent haze in the top-right corner, like the reference's lighting.
		canvas.gradient(panelX + panelW / 2, panelY + 1, panelX + panelW - 3, panelY + panelH / 3, Colors.withAlpha(accent, 0.06f), 0x00000000);
		Shapes.roundOutline(canvas, panelX, panelY, panelW, panelH, 7, 0x22FFFFFF);
		canvas.fill(panelX + SIDEBAR, panelY + 6, panelX + SIDEBAR + 1, panelY + panelH - 6, 0x14FFFFFF);

		// Logo: ringed planet.
		double lx = panelX + SIDEBAR / 2.0;
		double ly = panelY + 16;
		Shapes.circle(canvas, lx, ly, 5.2, Colors.lerp(accent, PhantomTheme.SECONDARY, 0.3f));
		Shapes.circle(canvas, lx - 1, ly - 1, 3.6, Colors.lerp(accent, 0xFFFFFFFF, 0.25f));
		Shapes.arc(canvas, lx, ly, 9.5, 1.2, 200, 140, t -> PhantomTheme.spectrum(t));

		// Top bar pill.
		int barX = panelX + SIDEBAR + 6;
		int barW = panelW - SIDEBAR - 12;
		Shapes.roundRect(canvas, barX, panelY + 6, barW, 20, 6, 0x10FFFFFF);
		Shapes.roundOutline(canvas, barX, panelY + 6, barW, 20, 6, PhantomTheme.cardBorder());
		canvas.text(state.page.title(), barX + 9, panelY + 12, PhantomTheme.text(), false);
		String crumb = breadcrumb();
		int crumbX = barX + 17 + canvas.textWidth(state.page.title());
		canvas.text(canvas.ellipsize(crumb, barW - (crumbX - barX) - 80), crumbX, panelY + 12, PhantomTheme.textMuted(), false);
	}

	private String breadcrumb() {
		var ctx = core.context().current();
		String where = switch (ctx.environment()) {
			case MENU -> "main menu";
			case SINGLEPLAYER -> ctx.worldId();
			case MULTIPLAYER -> ctx.worldId();
		};
		var grant = core.permissions().currentGrant();
		String auth = grant.capabilities().isEmpty() ? "" : "  \u00b7  authorized (" + grant.capabilities().size() + ")";
		return "\u203a  " + core.profiles().active() + "  \u00b7  " + where + auth;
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
