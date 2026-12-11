package dev.phantom.modules.performance;

import java.util.Locale;

import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.perf.FrameTimeRecorder;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;

/** Frame-time graph with FPS, 1% low and stutter count, drawn on the HUD. */
public final class PerformanceLabModule extends Module {
	public static final String ID = "performance.graph";

	public final NumberSetting frames = addSetting(new NumberSetting("frames", "Frames shown", "How many recent frames the graph shows.", 120, 30, 300, 10));
	public final NumberSetting scaleMs = addSetting(new NumberSetting("scale_ms", "Graph ceiling (ms)", "Frame time at the top of the graph.", 50, 10, 200, 5));
	public final BooleanSetting showStats = addSetting(new BooleanSetting("show_stats", "Statistics", "FPS, 1% low, p99 and stutters above the graph.", true));
	private final HudAnchor anchor = hudAnchor("graph", 0.005, 0.98);

	public PerformanceLabModule() {
		super(ModuleDescriptor.builder(ID, "Frame-time Graph", ModuleCategory.PERFORMANCE)
				.description("Live frame-time graph with average FPS, 1% low FPS, p99 frame time and stutter detection.")
				.build());
	}

	@Override
	protected void onInitialize() {
		FrameTimeRecorder recorder = context().services().require(FrameTimeRecorder.class);
		context().services().require(HudManager.class).register(new Graph(this, anchor, recorder));
	}

	private static final class Graph extends HudWidget {
		private static final int H = 36;
		private final PerformanceLabModule m;
		private final FrameTimeRecorder recorder;
		private FrameTimeRecorder.Stats stats = FrameTimeRecorder.Stats.EMPTY;
		private long lastStats;

		Graph(PerformanceLabModule module, HudAnchor anchor, FrameTimeRecorder recorder) {
			super("performance.graph", "Frame-time graph", module, anchor);
			this.m = module;
			this.recorder = recorder;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && game.inWorld;
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			int width = m.frames.get().intValue() + 8;
			int height = H + (m.showStats.get() ? canvas.lineHeight() + 3 : 0) + 6;
			return new int[] {width, height};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			long now = System.nanoTime();

			// Sorting the window is cheap but not free: refresh statistics 4 times per second.
			if (now - lastStats > 250_000_000L) {
				stats = recorder.stats();
				lastStats = now;
			}

			canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.75f));
			int gy = y + 3;

			if (m.showStats.get()) {
				String line = String.format(Locale.ROOT, "%.0f fps  low %.0f  p99 %.1fms  stutter %d", stats.averageFps(), stats.onePercentLowFps(), stats.p99Ms(), stats.stutters());
				canvas.text(canvas.ellipsize(line, width - 8), x + 4, gy, PhantomTheme.text(), false);
				gy += canvas.lineHeight() + 3;
			}

			double ceiling = m.scaleMs.get();
			int n = Math.min(recorder.size(), m.frames.get().intValue());
			int baseY = gy + H;
			// 60 FPS reference line.
			int ref = baseY - (int) Math.round(Math.min(1, 16.7 / ceiling) * H);
			canvas.fill(x + 4, ref, x + width - 4, ref + 1, 0x30FFFFFF);

			for (int i = 0; i < n; i++) {
				float ms = recorder.sample(i);
				int barH = Math.max(1, (int) Math.round(Math.min(1, ms / ceiling) * H));
				int color = ms >= FrameTimeRecorder.STUTTER_MIN_MS && ms >= stats.medianMs() * FrameTimeRecorder.STUTTER_FACTOR
						? PhantomTheme.warning() : (ms > 16.7 ? PhantomTheme.info() : PhantomTheme.success());
				int bx = x + width - 5 - i;
				canvas.fill(bx, baseY - barH, bx + 1, baseY, color);
			}
		}
	}
}
