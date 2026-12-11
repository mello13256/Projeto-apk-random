package dev.phantom.core.ui.app;

import java.util.List;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.compat.CompatibilityManager;
import dev.phantom.core.context.GameContext;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.module.Module;
import dev.phantom.core.notify.Notification;
import dev.phantom.core.permission.CapabilityGrant;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;

/** Overview: session, performance, modules, authorization, notifications and compatibility. */
final class DashboardPage extends Container {
	private final PhantomCore core;
	private final AppHost host;
	private final AppState state;
	private final PhantomApp app;

	DashboardPage(PhantomCore core, AppHost host, AppState state, PhantomApp app) {
		this.core = core;
		this.host = host;
		this.state = state;
		this.app = app;
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		int gap = 6;
		int heroH = 52;

		add(new InfoCard("Session", this::drawSession)).bounds(px, py, pw, heroH);
		int bx = px + pw - 6;

		for (Button b : List.of(
				new Button("Command palette", host::openPalette).style(Button.Style.PRIMARY).tooltip("Shortcut: " + host.paletteKeyName()),
				new Button("HUD editor", host::openHudEditor),
				new Button("Modules", () -> {
					state.page = AppState.Page.MODULES;
					app.invalidate();
				}))) {
			int w = 70;
			bx -= w;
			add(b).bounds(bx, py + heroH - 20, w, 14);
			bx -= 4;
		}

		int rowY = py + heroH + gap;
		int rowH = Math.max(56, (ph - heroH - gap * 2) / 2);
		int third = (pw - gap * 2) / 3;
		add(new InfoCard("Performance", this::drawPerformance)).bounds(px, rowY, third, rowH);
		add(new InfoCard("Modules", this::drawModules)).bounds(px + third + gap, rowY, third, rowH);
		add(new InfoCard("Server authorization", this::drawAuthorization)).bounds(px + (third + gap) * 2, rowY, pw - (third + gap) * 2, rowH);

		int row2Y = rowY + rowH + gap;
		int row2H = py + ph - row2Y;
		int half = (pw - gap) / 2;
		add(new InfoCard("Notifications", this::drawNotifications)).bounds(px, row2Y, half, row2H);
		add(new InfoCard("Compatibility", this::drawCompatibility)).bounds(px + half + gap, row2Y, pw - half - gap, row2H);
	}

	private void drawSession(Canvas c, dev.phantom.core.ui.kit.UiContext ui, int x, int y, int w, int h) {
		GameContext ctx = core.context().current();
		String where = switch (ctx.environment()) {
			case MENU -> "Main menu";
			case SINGLEPLAYER -> "Singleplayer · " + ctx.worldId();
			case MULTIPLAYER -> "Multiplayer · " + ctx.worldId();
		};
		c.textScaled("PHANTOM", x, y, 1.5f, ui.accent());
		c.text(c.ellipsize(where, w / 2), x, y + 18, PhantomTheme.text(), false);
		String detail = ctx.inWorld() ? ctx.dimension() + (ctx.gameMode().isEmpty() ? "" : " · " + ctx.gameMode()) : "";
		c.text(c.ellipsize("Profile: " + core.profiles().active() + (detail.isEmpty() ? "" : "  ·  " + detail), w / 2 + 40), x, y + 29, PhantomTheme.textMuted(), false);
	}

	private void drawPerformance(Canvas c, dev.phantom.core.ui.kit.UiContext ui, int x, int y, int w, int h) {
		GameSnapshot g = core.hud().game();
		c.textScaled(Integer.toString(g.fps), x, y, 2f, PhantomTheme.text());
		c.text("FPS", x + (int) (c.textWidth(Integer.toString(g.fps)) * 2f) + 4, y + 7, PhantomTheme.textMuted(), false);
		c.text(String.format(java.util.Locale.ROOT, "%.1f ms / frame", g.frameMillis), x, y + 20, PhantomTheme.textMuted(), false);
		long used = g.memoryUsedBytes() >> 20;
		long max = Math.max(1, g.memoryMaxBytes() >> 20);
		int barY = y + 32;

		if (barY + 14 <= y + h + 6) {
			c.text("Memory " + used + " / " + max + " MB", x, barY, PhantomTheme.textMuted(), false);
			c.panel(x, barY + 10, w, 3, 0xFF2A2F45);
			float ratio = Math.min(1f, used / (float) max);
			c.panel(x, barY + 10, Math.max(2, Math.round(w * ratio)), 3, ratio > 0.85f ? PhantomTheme.warning() : PhantomTheme.success());
		}
	}

	private void drawModules(Canvas c, dev.phantom.core.ui.kit.UiContext ui, int x, int y, int w, int h) {
		long enabled = core.modules().modules().stream().filter(Module::isEnabled).count();
		int total = core.modules().modules().size();
		c.textScaled(Long.toString(enabled), x, y, 2f, PhantomTheme.text());
		c.text("/ " + total + " enabled", x + (int) (c.textWidth(Long.toString(enabled)) * 2f) + 4, y + 7, PhantomTheme.textMuted(), false);
		int ly = y + 20;

		for (String id : state.favourites()) {
			if (ly + c.lineHeight() > y + h + 4) {
				break;
			}

			Module m = core.modules().find(id).orElse(null);

			if (m != null) {
				c.text((m.isEnabled() ? "● " : "○ ") + c.ellipsize(m.descriptor().displayName(), w - 10), x, ly, m.isEnabled() ? ui.accent() : PhantomTheme.textMuted(), false);
				ly += c.lineHeight() + 1;
			}
		}

		if (state.favourites().isEmpty()) {
			c.text(c.ellipsize("Star modules to pin them here.", w), x, ly, PhantomTheme.textMuted(), false);
		}
	}

	private void drawAuthorization(Canvas c, dev.phantom.core.ui.kit.UiContext ui, int x, int y, int w, int h) {
		CapabilityGrant grant = core.permissions().currentGrant();
		boolean none = grant.capabilities().isEmpty();
		c.text(none ? "No authorization" : "Authorized by " + grant.sourceId(), x, y, none ? PhantomTheme.textMuted() : PhantomTheme.success(), false);
		c.text(grant.capabilities().size() + " capability(ies) granted", x, y + 11, PhantomTheme.textMuted(), false);
		int ly = y + 24;

		for (String cap : grant.capabilities().stream().sorted().toList()) {
			if (ly + c.lineHeight() > y + h + 4) {
				break;
			}

			c.text(c.ellipsize(cap, w), x, ly, PhantomTheme.text(), false);
			ly += c.lineHeight() + 1;
		}

		if (none) {
			c.text(c.ellipsize("Advantage tools stay locked.", w), x, ly, PhantomTheme.textMuted(), false);
		}
	}

	private void drawNotifications(Canvas c, dev.phantom.core.ui.kit.UiContext ui, int x, int y, int w, int h) {
		List<Notification> recent = core.notifications().recent();

		if (recent.isEmpty()) {
			c.text("Nothing new.", x, y, PhantomTheme.textMuted(), false);
			return;
		}

		int ly = y;

		for (Notification n : recent) {
			if (ly + c.lineHeight() > y + h + 4) {
				break;
			}

			int color = switch (n.level()) {
				case SUCCESS -> PhantomTheme.success();
				case WARNING, ERROR -> PhantomTheme.warning();
				default -> PhantomTheme.info();
			};
			c.fill(x, ly + 2, x + 3, ly + 5, color);
			c.text(c.ellipsize(n.title() + ": " + n.message(), w - 8), x + 7, ly, PhantomTheme.text(), false);
			ly += c.lineHeight() + 2;
		}
	}

	private void drawCompatibility(Canvas c, dev.phantom.core.ui.kit.UiContext ui, int x, int y, int w, int h) {
		CompatibilityManager compat = core.compatibility();
		c.text("Minecraft " + compat.minecraftVersion() + " · " + compat.mods().size() + " mods loaded", x, y, PhantomTheme.textMuted(), false);
		int ly = y + 12;

		if (compat.findings().isEmpty()) {
			c.text("No known conflicts.", x, ly, PhantomTheme.success(), false);
			return;
		}

		for (CompatibilityManager.Finding f : compat.findings()) {
			if (ly + c.lineHeight() > y + h + 4) {
				break;
			}

			int color = f.severity() == CompatibilityManager.Severity.WARNING ? PhantomTheme.warning() : PhantomTheme.info();
			c.text(c.ellipsize(f.subject(), w), x, ly, color, false);
			ly += c.lineHeight() + 1;
		}

	}
}
