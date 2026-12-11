package dev.phantom.core.ui.app;

import java.util.List;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudManager.Placed;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.UiContext;
import dev.phantom.core.ui.kit.UiRoot;

/**
 * Live HUD editor: shows every HUD element of enabled modules over the game, drag to move,
 * snapping to screen edges, centre lines and other elements. Positions are module settings, so
 * they persist and follow the active profile.
 */
public final class HudEditorUi extends UiRoot {
	public static final int SNAP = 4;

	private final PhantomCore core;
	private final AppHost host;
	private Placed dragging;
	private double grabDX;
	private double grabDY;
	private int guideX = -1;
	private int guideY = -1;
	private Canvas lastCanvas;

	public HudEditorUi(PhantomCore core, AppHost host) {
		super(new UiContext(core.global().accentColor::get, core.global().animations::get));
		this.core = core;
		this.host = host;
	}

	@Override
	public void layout(int sw, int sh) {
		clear();
		bounds(0, 0, sw, sh);
		add(new Button("Done", host::openMainApp).style(Button.Style.PRIMARY)).bounds(sw / 2 - 52, sh - 22, 50, 15);
		add(new Button("Reset positions", () -> {
			core.hud().widgets().forEach(w -> w.anchor().reset());
			core.notifications().info("HUD editor", "Positions reset");
		})).bounds(sw / 2 + 2, sh - 22, 80, 15);
	}

	@Override
	public void frame(Canvas canvas, double mouseX, double mouseY, long nowNanos) {
		lastCanvas = canvas;
		core.hud().game().editingHud = true;
		super.frame(canvas, mouseX, mouseY, nowNanos);
	}

	@Override
	protected void drawBackground(Canvas canvas, UiContext ui) {
		HudManager hud = core.hud();
		canvas.fill(0, 0, canvas.width(), canvas.height(), 0x40000000);
		canvas.fill(canvas.width() / 2, 0, canvas.width() / 2 + 1, canvas.height(), 0x18FFFFFF);
		canvas.fill(0, canvas.height() / 2, canvas.width(), canvas.height() / 2 + 1, 0x18FFFFFF);

		for (Placed p : hud.layout(canvas, true)) {
			boolean active = p.widget().isVisible(hud.game());
			p.widget().render(canvas, hud.game(), p.x(), p.y(), p.width(), p.height());
			boolean hover = dragging == p || (dragging == null && contains(p, ui.mouseX(), ui.mouseY()));
			int color = hover ? ui.accent() : Colors.withAlpha(ui.accent(), 0.45f);
			canvas.outline(p.x() - 1, p.y() - 1, p.width() + 2, p.height() + 2, color);

			if (hover || !active) {
				String label = p.widget().name() + (active ? "" : " (hidden in game)");
				canvas.text(label, p.x(), Math.max(0, p.y() - 11), PhantomTheme.text(), true);
			}
		}

		if (guideX >= 0) {
			canvas.fill(guideX, 0, guideX + 1, canvas.height(), ui.accent());
		}

		if (guideY >= 0) {
			canvas.fill(0, guideY, canvas.width(), guideY + 1, ui.accent());
		}

		canvas.centeredText("Drag elements to move them · Esc or Done to finish", canvas.width() / 2, 6, PhantomTheme.text());
	}

	private static boolean contains(Placed p, double mx, double my) {
		return mx >= p.x() && my >= p.y() && mx < p.x() + p.width() && my < p.y() + p.height();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button, UiContext context) {
		if (super.mouseClicked(mx, my, button, context) || lastCanvas == null || button != 0) {
			return true;
		}

		List<Placed> placed = core.hud().layout(lastCanvas, true);

		for (int i = placed.size() - 1; i >= 0; i--) {
			Placed p = placed.get(i);

			if (contains(p, mx, my)) {
				dragging = p;
				grabDX = mx - p.x();
				grabDY = my - p.y();
				return true;
			}
		}

		return false;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy, UiContext context) {
		if (dragging == null || lastCanvas == null) {
			return super.mouseDragged(mx, my, button, dx, dy, context);
		}

		int sw = lastCanvas.width();
		int sh = lastCanvas.height();
		int w = dragging.width();
		int h = dragging.height();
		int nx = (int) Math.round(mx - grabDX);
		int ny = (int) Math.round(my - grabDY);
		int[] snapped = snap(nx, ny, w, h, sw, sh, core.hud().layout(lastCanvas, true), dragging.widget().id());
		guideX = snapped[2];
		guideY = snapped[3];
		dragging.widget().anchor().moveTo(snapped[0], snapped[1], sw, sh, w, h);
		dragging = new Placed(dragging.widget(), snapped[0], snapped[1], w, h);
		return true;
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button, UiContext context) {
		if (dragging != null) {
			dragging = null;
			guideX = -1;
			guideY = -1;
			return true;
		}

		return super.mouseReleased(mx, my, button, context);
	}

	/**
	 * Snaps a rectangle to screen edges, the screen centre and edges of other elements.
	 * Returns {x, y, guideX or -1, guideY or -1}.
	 */
	public static int[] snap(int x, int y, int w, int h, int sw, int sh, List<Placed> others, String selfId) {
		int bestX = x;
		int bestY = y;
		int guideX = -1;
		int guideY = -1;
		int dxBest = SNAP + 1;
		int dyBest = SNAP + 1;
		java.util.List<int[]> xTargets = new java.util.ArrayList<>();
		java.util.List<int[]> yTargets = new java.util.ArrayList<>();
		xTargets.add(new int[] {0, 0});
		xTargets.add(new int[] {sw - w, sw});
		xTargets.add(new int[] {sw / 2 - w / 2, sw / 2});
		yTargets.add(new int[] {0, 0});
		yTargets.add(new int[] {sh - h, sh});
		yTargets.add(new int[] {sh / 2 - h / 2, sh / 2});

		for (Placed o : others) {
			if (o.widget().id().equals(selfId)) {
				continue;
			}

			xTargets.add(new int[] {o.x(), o.x()});
			xTargets.add(new int[] {o.x() + o.width() - w, o.x() + o.width()});
			yTargets.add(new int[] {o.y() + o.height() + 2, o.y() + o.height() + 1});
			yTargets.add(new int[] {o.y() - h - 2, o.y() - 1});
		}

		for (int[] t : xTargets) {
			int d = Math.abs(x - t[0]);

			if (d <= SNAP && d < dxBest) {
				dxBest = d;
				bestX = t[0];
				guideX = t[1];
			}
		}

		for (int[] t : yTargets) {
			int d = Math.abs(y - t[0]);

			if (d <= SNAP && d < dyBest) {
				dyBest = d;
				bestY = t[0];
				guideY = t[1];
			}
		}

		bestX = Math.max(0, Math.min(sw - w, bestX));
		bestY = Math.max(0, Math.min(sh - h, bestY));
		return new int[] {bestX, bestY, guideX, guideY};
	}

	public void onClose() {
		core.hud().game().editingHud = false;
		core.save();
	}
}
