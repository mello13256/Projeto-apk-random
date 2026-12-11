package dev.phantom.core.ui.app;

import java.util.Locale;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.map.MapRaster;
import dev.phantom.core.map.WorldMap;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Shapes;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.Widget;
import dev.phantom.core.world.Waypoint;

/** Pannable, zoomable map of explored terrain. Drag to pan, scroll to zoom, right-click to drop a waypoint. */
final class MapView extends Widget {
	static final int CELL = 2;

	private final PhantomCore core;
	private final MapRaster raster = new MapRaster();
	private final Runnable changed;
	private double centerX;
	private double centerZ;
	private double blocksPerCell = 2;
	private boolean following = true;
	private String dimension = "";

	MapView(PhantomCore core, Runnable changed) {
		this.core = core;
		this.changed = changed;
	}

	String dimension() {
		return dimension.isEmpty() ? core.hud().game().dimension : dimension;
	}

	void setDimension(String value) {
		dimension = value;
		following = value.equals(core.hud().game().dimension);
	}

	void recenter() {
		following = true;
		dimension = "";
	}

	double blocksPerCell() {
		return blocksPerCell;
	}

	@Override
	protected void draw(Canvas c, UiContext ui) {
		GameSnapshot g = core.hud().game();
		WorldMap map = core.worldMap();

		if (following) {
			centerX = g.x;
			centerZ = g.z;
		}

		Shapes.roundRect(c, x, y, width, height, 4, Colors.withAlpha(0xFF04050B, 0.9f));
		c.pushClip(x, y, x + width, y + height);
		int cellsW = width / CELL;
		int cellsH = height / CELL;
		String dim = dimension();
		raster.update(map, new MapRaster.View(dim, Math.round(centerX * 4) / 4.0, Math.round(centerZ * 4) / 4.0, blocksPerCell, cellsW, cellsH, CELL, 0, false));
		raster.draw(c, "worldmap", x, y, cellsW * CELL, cellsH * CELL);

		if (raster.painted() == 0) {
			String msg = map.active() ? "Nothing explored here yet. Walk around with the Minimap module on." : "Join a world to see its map.";
			c.text(msg, x + (width - c.textWidth(msg)) / 2, y + height / 2 - 4, PhantomTheme.textMuted(), false);
		}

		for (Waypoint w : core.waypoints().all()) {
			if (!w.visible() || !w.dimension().equals(dim)) {
				continue;
			}

			double[] p = toScreen(w.x() + 0.5, w.z() + 0.5);

			if (contains(p[0], p[1])) {
				Shapes.circle(c, p[0], p[1], 3.2, 0xFF000000);
				Shapes.circle(c, p[0], p[1], 2.5, w.color() | 0xFF000000);
				c.text(w.name(), (int) p[0] + 5, (int) p[1] - 4, PhantomTheme.text(), true);
			}
		}

		drawPath(c, dim);

		if (g.inWorld && dim.equals(g.dimension)) {
			double[] p = toScreen(g.x, g.z);
			double h = Math.toRadians(g.yaw);
			double fx = -Math.sin(h);
			double fy = Math.cos(h);
			Shapes.line(c, p[0] - fx * 3 - fy * 3.5, p[1] - fy * 3 + fx * 3.5, p[0] + fx * 5, p[1] + fy * 5, 1.6, 0xFFFFFFFF);
			Shapes.line(c, p[0] - fx * 3 + fy * 3.5, p[1] - fy * 3 - fx * 3.5, p[0] + fx * 5, p[1] + fy * 5, 1.6, 0xFFFFFFFF);
			Shapes.circle(c, p[0], p[1], 1.5, PhantomTheme.accent());
		}

		c.popClip();

		// Scale bar and hovered coordinates.
		int barBlocks = niceScale(blocksPerCell * 40 / CELL);
		int barPx = (int) Math.round(barBlocks / blocksPerCell * CELL);
		int sx = x + 8;
		int sy = y + height - 10;
		c.fill(sx, sy, sx + barPx, sy + 1, PhantomTheme.text());
		c.fill(sx, sy - 3, sx + 1, sy + 1, PhantomTheme.text());
		c.fill(sx + barPx - 1, sy - 3, sx + barPx, sy + 1, PhantomTheme.text());
		c.text(barBlocks + " m", sx + barPx + 4, sy - 4, PhantomTheme.text(), true);

		if (ui.hovered(this)) {
			double[] w = toWorld(ui.mouseX(), ui.mouseY());
			int bx = (int) Math.floor(w[0]);
			int bz = (int) Math.floor(w[1]);
			int by = map.height(dim, bx, bz, Integer.MIN_VALUE);
			String text = by == Integer.MIN_VALUE ? String.format(Locale.ROOT, "%d, %d", bx, bz) : String.format(Locale.ROOT, "%d, %d, %d", bx, by, bz);
			c.text(text, x + width - c.textWidth(text) - 8, y + height - 13, PhantomTheme.text(), true);
			ui.setTooltip("Drag to pan · scroll to zoom · right-click to add a waypoint");
		}
	}

	private void drawPath(Canvas c, String dim) {
		dev.phantom.core.replay.PathRecording shown = core.pathRecorder().shown();

		if (shown == null) {
			return;
		}

		double[][] prev = {null};
		int color = 0xFFFF5A6E;

		shown.forEachPoint(p -> {
			if (!p.dimension().equals(dim)) {
				prev[0] = null;
				return;
			}

			double[] s = toScreen(p.x(), p.z());

			if (prev[0] == null) {
				prev[0] = s;
				return;
			}

			// Skip segments shorter than 2 GUI pixels: invisible, but each would cost draw calls.
			if (Math.abs(s[0] - prev[0][0]) + Math.abs(s[1] - prev[0][1]) >= 2) {
				Shapes.line(c, prev[0][0], prev[0][1], s[0], s[1], 1.2, color);
				prev[0] = s;
			}
		});

		for (dev.phantom.core.replay.PathRecording.Event e : shown.events()) {
			double[] s = toScreen(e.x(), e.z());
			Shapes.circle(c, s[0], s[1], 2, e.type().equals("death") ? 0xFFFF3030 : 0xFFF2C14E);
		}
	}

	static int niceScale(double target) {
		int[] steps = {1, 2, 5};
		int best = 1;

		for (int pow = 1; pow <= 100_000; pow *= 10) {
			for (int s : steps) {
				if (s * pow <= target) {
					best = s * pow;
				}
			}
		}

		return best;
	}

	double[] toScreen(double wx, double wz) {
		return new double[] {x + width / 2.0 + (wx - centerX) / blocksPerCell * CELL, y + height / 2.0 + (wz - centerZ) / blocksPerCell * CELL};
	}

	double[] toWorld(double sx, double sy) {
		return new double[] {centerX + (sx - x - width / 2.0) / CELL * blocksPerCell, centerZ + (sy - y - height / 2.0) / CELL * blocksPerCell};
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext ui) {
		if (button == 1 && core.waypoints().isLoaded()) {
			double[] w = toWorld(mx, my);
			int bx = (int) Math.floor(w[0]);
			int bz = (int) Math.floor(w[1]);
			String dim = dimension();
			int by = core.worldMap().height(dim, bx, bz, core.hud().game().blockY) + 1;
			int color = PhantomTheme.ACCENT_PRESETS.get(core.waypoints().all().size() % PhantomTheme.ACCENT_PRESETS.size());
			Waypoint added = core.waypoints().add("Marker " + (core.waypoints().all().size() + 1), bx, by, bz, dim, color);
			core.notifications().info("Waypoint added", added.name() + " at " + bx + " " + by + " " + bz);
			changed.run();
		}

		return true;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy, UiContext ui) {
		following = false;
		centerX -= dx / CELL * blocksPerCell;
		centerZ -= dy / CELL * blocksPerCell;
		return true;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount, UiContext ui) {
		double[] before = toWorld(mx, my);
		blocksPerCell = Math.max(0.25, Math.min(32, amount > 0 ? blocksPerCell / 1.5 : blocksPerCell * 1.5));
		double[] after = toWorld(mx, my);

		if (!following) {
			centerX += before[0] - after[0];
			centerZ += before[1] - after[1];
		}

		return true;
	}
}
