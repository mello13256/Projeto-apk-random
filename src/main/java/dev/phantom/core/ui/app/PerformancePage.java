package dev.phantom.core.ui.app;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.perf.FrameTimeRecorder;
import dev.phantom.core.perf.PerformanceReport;
import dev.phantom.core.perf.Profiler;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.UiContext;

/** Performance Lab: frame statistics, frame-time graph, PHANTOM's own cost per owner, reports. */
final class PerformancePage extends Container {
	private final PhantomCore core;
	private FrameTimeRecorder.Stats stats = FrameTimeRecorder.Stats.EMPTY;
	private long lastStats;

	PerformancePage(PhantomCore core) {
		this.core = core;
	}

	static void saveReport(PhantomCore core) {
		try {
			Path file = PerformanceReport.write(core, core.frameTimes(), core.profiler());
			core.notifications().info("Performance report saved", file.getFileName().toString());
		} catch (IOException e) {
			core.logger().error("Could not write performance report", e);
			core.notifications().warn("Performance report failed", e.getMessage());
		}
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		int half = (pw - 6) / 2;
		add(new InfoCard("Frames", this::drawFrames)).bounds(px, py, half, 92);
		add(new InfoCard("Frame time (last " + core.frameTimes().capacity() + ")", this::drawGraph)).bounds(px + half + 6, py, pw - half - 6, 92);
		add(new InfoCard("PHANTOM cost by owner", this::drawProfiler)).bounds(px, py + 98, pw, ph - 98 - 20);
		add(new Button("Save report", () -> saveReport(core)).style(Button.Style.PRIMARY)
				.tooltip("Writes config/phantom/reports/performance-<time>.txt")).bounds(px, py + ph - 16, 70, 14);
		add(new Button("Reset counters", core.profiler()::reset)).bounds(px + 74, py + ph - 16, 70, 14);
	}

	private void refresh() {
		long now = System.nanoTime();

		if (now - lastStats > 250_000_000L) {
			stats = core.frameTimes().stats();
			lastStats = now;
		}
	}

	private void drawFrames(Canvas c, UiContext ui, int x, int y, int w, int h) {
		refresh();
		String[][] rows = {
			{"Average FPS", String.format(Locale.ROOT, "%.1f", stats.averageFps())},
			{"1% low FPS", String.format(Locale.ROOT, "%.1f", stats.onePercentLowFps())},
			{"Median / p99", String.format(Locale.ROOT, "%.2f / %.2f ms", stats.medianMs(), stats.p99Ms())},
			{"Worst frame", String.format(Locale.ROOT, "%.2f ms", stats.maxMs())},
			{"Stutters", stats.stutters() + " in window, " + core.frameTimes().totalStutters() + " total"},
			{"Heap", (core.hud().game().memoryUsedBytes() >> 20) + " / " + (core.hud().game().memoryMaxBytes() >> 20) + " MB"}
		};

		for (int i = 0; i < rows.length; i++) {
			int ry = y + i * (c.lineHeight() + 2);
			c.text(rows[i][0], x, ry, PhantomTheme.textMuted(), false);
			c.text(c.ellipsize(rows[i][1], w - 80), x + 78, ry, PhantomTheme.text(), false);
		}
	}

	private void drawGraph(Canvas c, UiContext ui, int x, int y, int w, int h) {
		FrameTimeRecorder rec = core.frameTimes();
		double ceiling = Math.max(33.4, stats.p99Ms() * 1.2);
		int n = Math.min(rec.size(), w);
		int base = y + h;
		int ref = base - (int) Math.round(16.7 / ceiling * h);
		c.fill(x, ref, x + w, ref + 1, 0x30FFFFFF);
		c.text("16.7ms", x + w - c.textWidth("16.7ms"), ref - c.lineHeight(), PhantomTheme.textMuted(), false);

		for (int i = 0; i < n; i++) {
			float ms = rec.sample(i);
			int bh = Math.max(1, (int) Math.round(Math.min(1, ms / ceiling) * h));
			c.fill(x + w - 1 - i, base - bh, x + w - i, base, ms > 33 ? PhantomTheme.warning() : ui.accent());
		}
	}

	private void drawProfiler(Canvas c, UiContext ui, int x, int y, int w, int h) {
		List<Profiler.Entry> entries = core.profiler().entries();
		double window = Math.max(0.001, core.profiler().windowSeconds());

		if (entries.isEmpty()) {
			c.text("No PHANTOM code has been measured yet (enable modules and play for a moment).", x, y, PhantomTheme.textMuted(), false);
			return;
		}

		c.text("Owner", x, y, PhantomTheme.textMuted(), false);
		c.text("ms/s", x + w - 150, y, PhantomTheme.textMuted(), false);
		c.text("avg us", x + w - 100, y, PhantomTheme.textMuted(), false);
		c.text("calls", x + w - 45, y, PhantomTheme.textMuted(), false);
		int ry = y + c.lineHeight() + 3;

		for (Profiler.Entry e : entries) {
			if (ry + c.lineHeight() > y + h + 4) {
				break;
			}

			c.text(c.ellipsize(e.owner(), w - 160), x, ry, PhantomTheme.text(), false);
			c.text(String.format(Locale.ROOT, "%.3f", e.totalNanos() / 1e6 / window), x + w - 150, ry, PhantomTheme.text(), false);
			c.text(String.format(Locale.ROOT, "%.1f", e.averageMicros()), x + w - 100, ry, PhantomTheme.text(), false);
			c.text(Long.toString(e.calls()), x + w - 45, ry, PhantomTheme.textMuted(), false);
			ry += c.lineHeight() + 1;
		}
	}
}
