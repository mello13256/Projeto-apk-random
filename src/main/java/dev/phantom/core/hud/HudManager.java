package dev.phantom.core.hud;

import java.util.ArrayList;
import java.util.List;

import dev.phantom.core.PhantomLogger;
import dev.phantom.core.ui.kit.Canvas;

/** Draws every registered HUD widget at its anchored position; a failing widget is skipped, not fatal. */
public final class HudManager {
	public record Placed(HudWidget widget, int x, int y, int width, int height) {
	}

	private final List<HudWidget> widgets = new ArrayList<>();
	private final GameSnapshot game = new GameSnapshot();
	private final PhantomLogger logger;
	private final java.util.Set<String> failed = new java.util.HashSet<>();

	private dev.phantom.core.perf.Profiler profiler;

	public HudManager(PhantomLogger logger) {
		this.logger = logger;
	}

	public void setProfiler(dev.phantom.core.perf.Profiler profiler) {
		this.profiler = profiler;
	}

	public void register(HudWidget widget) {
		if (widgets.stream().anyMatch(w -> w.id().equals(widget.id()))) {
			throw new IllegalArgumentException("Duplicate HUD widget id: " + widget.id());
		}

		widgets.add(widget);
	}

	public List<HudWidget> widgets() {
		return List.copyOf(widgets);
	}

	public GameSnapshot game() {
		return game;
	}

	/** Positions of all currently visible widgets (used for drawing and by the HUD editor). */
	public List<Placed> layout(Canvas canvas, boolean includeHidden) {
		List<Placed> placed = new ArrayList<>(widgets.size());

		for (HudWidget widget : widgets) {
			if (failed.contains(widget.id()) || !(includeHidden || widget.isVisible(game))) {
				continue;
			}

			int[] size;

			try {
				size = widget.measure(canvas, game);
			} catch (RuntimeException e) {
				failed.add(widget.id());
				logger.error("HUD widget " + widget.id() + " failed and was disabled for this session", e);
				continue;
			}

			int w = size[0];
			int h = size[1];

			if (w <= 0 || h <= 0) {
				continue;
			}

			int x = widget.anchor().resolveX(canvas.width(), w);
			int y = widget.anchor().resolveY(canvas.height(), h);
			placed.add(new Placed(widget, x, y, w, h));
		}

		return placed;
	}

	public void render(Canvas canvas) {
		for (Placed p : layout(canvas, false)) {
			long start = System.nanoTime();

			try {
				// Each widget in its own layer: the game then compares new elements only within the widget.
				canvas.layer();
				p.widget().render(canvas, game, p.x(), p.y(), p.width(), p.height());

				if (profiler != null) {
					profiler.record("hud " + p.widget().id(), System.nanoTime() - start);
				}
			} catch (RuntimeException e) {
				failed.add(p.widget().id());
				logger.error("HUD widget " + p.widget().id() + " failed and was disabled for this session", e);
			}
		}
	}
}
