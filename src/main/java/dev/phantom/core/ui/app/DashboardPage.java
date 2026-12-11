package dev.phantom.core.ui.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.perf.MetricsHistory;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.Shapes;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.Widget;

/**
 * Overview in the style of the reference design: FPS area chart, frame-rate gauge, department
 * radar, module checklist and four metric cards with sparklines. Everything shows live data.
 */
final class DashboardPage extends Container {
	private final PhantomCore core;
	private final AppHost host;
	private final AppState state;
	private final PhantomApp app;
	private final float[] buffer = new float[MetricsHistory.SIZE];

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
		int leftW = (int) (pw * 0.27);
		int midW = (int) (pw * 0.36);
		int rightW = pw - leftW - midW - gap * 2;
		int midX = px + leftW + gap;
		int rightX = midX + midW + gap;
		int topH = (int) (ph * 0.68);
		int smallH = ph - topH - gap;
		int chartH = (int) (ph * 0.48);

		add(new InfoCard("Frame rate", "⚡", this::drawFpsChart)).bounds(px, py, leftW, chartH);
		add(new InfoCard("Departments", "◈", this::drawRadar).iconColor(PhantomTheme.SECONDARY)).bounds(px, py + chartH + gap, leftW, ph - chartH - gap);
		add(new InfoCard("Performance", this::drawGauge)).bounds(midX, py, midW, topH);
		buildModuleList(rightX, py, rightW, topH);

		int smallW = (midW + gap + rightW - gap * 3) / 4;
		String[][] metrics = {{"⚡", "FPS"}, {"◎", "Ping"}, {"♥", "Memory"}, {"✹", "Entities"}};
		int[] colors = {PhantomTheme.PRIMARY, PhantomTheme.SECONDARY, PhantomTheme.PINK, 0xFF60A5FA};

		for (int i = 0; i < 4; i++) {
			int index = i;
			int color = colors[i];
			add(new InfoCard(metrics[i][1], metrics[i][0], (c, ui, x, y, w, h) -> drawMetric(c, x, y, w, h, index, color)).iconColor(color))
					.bounds(midX + i * (smallW + gap), py + topH + gap, smallW, smallH);
		}
	}

	// ------------------------------------------------------------------ cards

	private void drawFpsChart(Canvas c, UiContext ui, int x, int y, int w, int h) {
		MetricsHistory.Series fps = core.metrics().fps;
		String now = Math.round(fps.latest()) + " fps";
		// The card title sits on the left of the same row: show the value only when both fit.
		if (w >= c.textWidth("Frame rate") + c.textWidth(now) + 40) {
			c.text(now, x + w - c.textWidth(now) - 12, y - 13, PhantomTheme.textMuted(), false);
		}

		if (fps.size() < 2) {
			c.text("Collecting…", x, y + h / 2 - 4, PhantomTheme.textMuted(), false);
			return;
		}

		for (int i = 1; i <= 3; i++) {
			c.fill(x, y + h * i / 4, x + w, y + h * i / 4 + 1, 0x0CFFFFFF);
		}

		int n = fps.normalised(buffer, Math.max(60, fps.max() * 1.15f));
		Shapes.areaChart(c, x, y + 2, w, h - 10, buffer, n, ui.accent(), true);

		for (int i = 0; i < 6; i++) {
			double tx = x + i * (w - 8) / 5.0;
			Shapes.roundRect(c, tx, y + h - 3, 8, 1.6, 0.8, i == 2 ? ui.accent() : 0x30FFFFFF);
		}
	}

	private void drawRadar(Canvas c, UiContext ui, int x, int y, int w, int h) {
		List<ModuleCategory> categories = new ArrayList<>();

		for (ModuleCategory category : ModuleCategory.values()) {
			if (!core.modules().byCategory(category).isEmpty()) {
				categories.add(category);
			}
		}

		while (categories.size() < 5) {
			ModuleCategory filler = ModuleCategory.values()[categories.size() + 7 < ModuleCategory.values().length ? categories.size() + 7 : 0];

			if (categories.contains(filler)) {
				break;
			}

			categories.add(filler);
		}

		float[] values = new float[categories.size()];

		for (int i = 0; i < values.length; i++) {
			List<Module> mods = core.modules().byCategory(categories.get(i));
			long on = mods.stream().filter(Module::isEnabled).count();
			values[i] = mods.isEmpty() ? 0.05f : Math.max(0.12f, on / (float) mods.size());
		}

		// Leave room for the widest label on both sides so labels stay inside the card.
		int widest = 0;

		for (ModuleCategory category : categories) {
			widest = Math.max(widest, c.textWidth(category.shortName()));
		}

		double r = Math.min((w - 2 * widest - 12) / 2.0, (h - 22) / 2.0);
		// Too small for readable labels around the web: draw the web alone, larger.
		boolean labels = r >= 28;

		if (!labels) {
			r = Math.max(8, Math.min(w - 8, h - 6) / 2.0);
		}
		double cx = x + w / 2.0;
		double cy = y + h / 2.0;
		Shapes.radar(c, cx, cy, r, values, Colors.withAlpha(ui.accent(), 0.55f), 0x22FFFFFF);

		for (int i = 0; labels && i < values.length; i++) {
			double a = Math.toRadians(-90 + 360.0 * i / values.length);
			String label = categories.get(i).shortName();
			double ax = Math.cos(a);
			// Anchor labels away from the web: left of it on the left side, right of it on the right.
			int lx = (int) Math.round(cx + ax * (r + 4)) - (ax < -0.3 ? c.textWidth(label) : ax > 0.3 ? 0 : c.textWidth(label) / 2);
			int ly = (int) Math.round(cy + Math.sin(a) * (r + 6)) - 4;
			lx = Math.max(x, Math.min(x + w - c.textWidth(label), lx));
			c.text(label, lx, ly, PhantomTheme.textMuted(), false);
		}
	}

	private void drawGauge(Canvas c, UiContext ui, int x, int y, int w, int h) {
		GameSnapshot g = core.hud().game();
		int stripH = 24;
		int gaugeH = h - stripH - 6;
		double r = Math.min(w / 2.0 - 8, gaugeH / 2.0 - 1);
		double cx = x + w / 2.0;
		double cy = y + gaugeH / 2.0 + 2;
		double target = Math.max(60, core.metrics().fps.max());
		float fraction = (float) Math.min(1, g.fps / target);

		// Tick marks around the dial.
		for (int i = 0; i <= 24; i++) {
			double a = Math.toRadians(150 + 240.0 * i / 24);
			double r1 = r + 2.5;
			double r2 = r + (i % 4 == 0 ? 4.5 : 3.6);
			Shapes.line(c, cx + Math.cos(a) * r1, cy + Math.sin(a) * r1, cx + Math.cos(a) * r2, cy + Math.sin(a) * r2, 0.35, 0x33FFFFFF);
		}

		Shapes.arc(c, cx, cy, r - 1, 4.2, 150 + 240 * fraction, 240 * (1 - fraction), t -> 0x14FFFFFF);
		Shapes.arc(c, cx, cy, r - 1, 4.2, 150, 240 * Math.max(0.02, fraction), t -> PhantomTheme.spectrum(t * fraction));
		Shapes.ring(c, cx, cy, r - 7, 0.4, 0x18FFFFFF);

		String value = Integer.toString(g.fps);
		float scale = r > 30 ? 2.5f : 1.8f;
		int vw = Math.round(c.textWidth(value) * scale);
		Shapes.roundRect(c, cx - vw / 2.0 - 6, cy - 10, vw + 12, 9 * scale + 2, 4, 0x14FFFFFF);
		c.textScaled(value, (float) (cx - vw / 2.0), (float) (cy - 9), scale, PhantomTheme.text());
		String sub = String.format(Locale.ROOT, "%.1f ms  ·  low %.0f", g.frameMillis, core.frameTimes().stats().onePercentLowFps());
		c.centeredText(sub, (int) cx, (int) (cy + 9 * scale - 4), PhantomTheme.textMuted());

		for (int i = 0; i < 5; i++) {
			Shapes.circle(c, cx - 8 + i * 4, cy + 9 * scale + 8, 0.9, i < Math.round(fraction * 5) ? ui.accent() : 0x40FFFFFF);
		}

		// Memory strip, like the reference's bottom row inside the gauge card.
		int sy = y + h - stripH;
		Shapes.roundRect(c, x, sy, w, stripH, 4, 0x10FFFFFF);
		Shapes.roundOutline(c, x, sy, w, stripH, 4, PhantomTheme.cardBorder());
		Shapes.circle(c, x + 12, sy + stripH / 2.0, 7, Colors.withAlpha(ui.accent(), 0.25f));
		Shapes.ring(c, x + 12, sy + stripH / 2.0, 7, 0.6, Colors.withAlpha(ui.accent(), 0.8f));
		c.text("↗", x + 9, sy + 8, ui.accent(), false);
		long used = g.memoryUsedBytes() >> 20;
		long max = Math.max(1, g.memoryMaxBytes() >> 20);
		c.text("Heap", x + 24, sy + 4, PhantomTheme.text(), false);
		c.text(used + " / " + max + " MB", x + 24, sy + 13, PhantomTheme.textMuted(), false);
		MetricsHistory.Series mem = core.metrics().memoryMb;
		int n = mem.normalised(buffer, Math.max(1, max));
		String pct = Math.round(100.0 * used / max) + "%";
		int pw = c.textWidth(pct) + 10;
		// The sparkline fills the space between the text and the % pill, and is skipped when there is none.
		int sparkX = x + 24 + c.textWidth(used + " / " + max + " MB") + 8;
		int sparkW = x + w - pw - 12 - sparkX;

		if (sparkW >= 16) {
			Shapes.areaChart(c, sparkX, sy + 5, sparkW, stripH - 10, buffer, n, PhantomTheme.PINK, false);
		}

		Shapes.roundRect(c, x + w - pw - 6, sy + 7, pw, 10, 5, Colors.withAlpha(ui.accent(), 0.35f));
		c.text(pct, x + w - pw - 1, sy + 8, PhantomTheme.text(), false);
	}

	private void drawMetric(Canvas c, int x, int y, int w, int h, int index, int color) {
		MetricsHistory m = core.metrics();
		MetricsHistory.Series series;
		String value;
		float max;

		switch (index) {
			case 0 -> {
				series = m.fps;
				value = Math.round(series.latest()) + " fps";
				max = Math.max(60, series.max() * 1.1f);
			}
			case 1 -> {
				series = m.ping;
				value = core.hud().game().pingMillis < 0 ? "local" : Math.round(series.latest()) + " ms";
				max = Math.max(50, series.max() * 1.1f);
			}
			case 2 -> {
				series = m.memoryMb;
				value = Math.round(series.latest()) + " MB";
				max = Math.max(1, core.hud().game().memoryMaxBytes() >> 20);
			}
			default -> {
				series = m.entities;
				value = Math.round(series.latest()) + " loaded";
				max = Math.max(10, series.max() * 1.1f);
			}
		}

		c.text(c.ellipsize(value, w), x, y - 2, PhantomTheme.text(), false);
		int n = series.normalised(buffer, max);
		Shapes.areaChart(c, x, y + 9, w, Math.max(6, h - 9), buffer, n, color, false);
	}

	// ------------------------------------------------------------------ module checklist

	private void buildModuleList(int x, int y, int w, int h) {
		add(new InfoCard("Modules", "☑", (c, ui, bx, by, bw, bh) -> {
			long on = core.modules().modules().stream().filter(Module::isEnabled).count();
			String count = on + "/" + core.modules().modules().size();
			c.text(count, bx + bw - c.textWidth(count) - 10, by - 13, PhantomTheme.textMuted(), false);
		}).iconColor(PhantomTheme.PINK)).bounds(x, y, w, h);

		List<Module> ordered = new ArrayList<>();
		core.modules().modules().stream().filter(m -> state.isFavourite(m.id())).forEach(ordered::add);
		core.modules().modules().stream().filter(m -> !ordered.contains(m)).forEach(ordered::add);
		int rowH = 17;
		int listY = y + InfoCard.HEADER + 3;
		int maxRows = Math.max(1, (h - InfoCard.HEADER - 26) / (rowH + 3));

		for (int i = 0; i < Math.min(maxRows, ordered.size()); i++) {
			add(new ModuleRow(ordered.get(i))).bounds(x + 6, listY + i * (rowH + 3), w - 12, rowH);
		}

		add(new OpenModules()).bounds(x + 6, y + h - 22, w - 12, 16);
	}

	private final class ModuleRow extends Widget {
		private final Module module;

		ModuleRow(Module module) {
			this.module = module;
			tooltip(module.descriptor().description());
		}

		@Override
		protected void draw(Canvas c, UiContext ui) {
			boolean hover = ui.hovered(this);
			boolean on = module.isEnabled();
			boolean locked = !core.modules().permissionState(module).allowsOperation();
			Shapes.roundRect(c, x, y, width, height, 3, hover ? Colors.withAlpha(ui.accent(), 0.10f) : 0x0AFFFFFF);
			Shapes.roundOutline(c, x, y, width, height, 3, hover ? Colors.withAlpha(ui.accent(), 0.7f) : 0x10FFFFFF);
			double cx = x + 8.5;
			double cy = y + height / 2.0;

			if (on) {
				Shapes.circle(c, cx, cy, 4.2, Colors.withAlpha(ui.accent(), 0.30f));
				Shapes.ring(c, cx, cy, 4.2, 0.7, ui.accent());
				Shapes.line(c, cx - 2, cy, cx - 0.6, cy + 1.5, 0.7, PhantomTheme.text());
				Shapes.line(c, cx - 0.6, cy + 1.5, cx + 2.2, cy - 1.6, 0.7, PhantomTheme.text());
			} else {
				Shapes.ring(c, cx, cy, 4.2, 0.6, locked ? 0x30FFFFFF : 0x66FFFFFF);
			}

			int tx = x + 16;
			c.text(c.ellipsize(module.descriptor().displayName(), width - 34), tx, y + 4, on ? PhantomTheme.text() : PhantomTheme.textMuted(), false);
			int dot = locked ? PhantomTheme.warning() : (on ? PhantomTheme.spectrum(module.id().hashCode() % 3 / 2f + 0.25f) : 0x40FFFFFF);
			Shapes.circle(c, x + width - 14, cy, 1.4, dot);

			for (int i = 0; i < 3; i++) {
				c.fill(x + width - 8, y + 6 + i * 2, x + width - 4, y + 7 + i * 2, 0x40FFFFFF);
			}
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
			if (button != 0) {
				return false;
			}

			if (module.isEnabled()) {
				core.modules().disable(module.id());
			} else {
				var result = core.modules().enable(module.id());

				if (!result.isEnabledAfterwards()) {
					core.notifications().warn(module.descriptor().displayName(),
							result == dev.phantom.core.module.ModuleManager.EnableResult.RESTRICTED ? "Locked: not authorized here" : "Could not enable (" + result + ")");
				}
			}

			return true;
		}
	}

	private final class OpenModules extends Widget {
		@Override
		protected void draw(Canvas c, UiContext ui) {
			boolean hover = ui.hovered(this);
			Shapes.roundRect(c, x, y, width, height, 4, 0x0AFFFFFF);
			Shapes.roundRect(c, x + 3, y + 3, 10, 10, 3, 0x18FFFFFF);
			c.text("+", x + 6, y + 4, PhantomTheme.textMuted(), false);
			c.text("All modules", x + 17, y + 4, PhantomTheme.textMuted(), false);
			int bw = Math.min(46, width / 3);
			int accent = ui.accent();

			if (hover) {
				Shapes.glow(c, x + width - bw - 3, y + 3, bw, height - 6, 5, accent, 2);
			}

			Shapes.roundRect(c, x + width - bw - 3, y + 3, bw, height - 6, 5, Colors.lerp(accent, PhantomTheme.PINK, 0.15f));
			c.centeredText("Open", x + width - bw / 2 - 3, y + 4, 0xFF0B0B12);
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
			state.page = AppState.Page.MODULES;
			app.invalidate();
			return true;
		}
	}
}
