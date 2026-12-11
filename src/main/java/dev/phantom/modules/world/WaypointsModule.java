package dev.phantom.modules.world;

import java.util.List;
import java.util.Locale;

import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.world.Waypoint;
import dev.phantom.core.world.WaypointStore;

/** HUD list of the nearest waypoints with distance and a direction arrow. */
public final class WaypointsModule extends Module {
	public static final String ID = "world.waypoints";

	public final NumberSetting maxShown = addSetting(new NumberSetting("max_shown", "Waypoints shown", "How many of the nearest waypoints are listed.", 4, 1, 10, 1));
	public final dev.phantom.core.setting.BooleanSetting inWorld = addSetting(new dev.phantom.core.setting.BooleanSetting("in_world", "Labels in the world", "Show waypoint names and distances in the 3D world, visible through terrain.", true));
	private final HudAnchor anchor = hudAnchor("list", 0.995, 0.62);

	public WaypointsModule() {
		super(ModuleDescriptor.builder(ID, "Waypoints", ModuleCategory.WORLD)
				.description("Per-world saved locations with distance and direction on the HUD. Manage them in PHANTOM > World or with the command palette.")
				.enabledByDefault(true)
				.build());
	}

	@Override
	protected void onInitialize() {
		WaypointStore store = context().services().require(WaypointStore.class);
		context().services().require(HudManager.class).register(new ListWidget(this, anchor, store));
	}

	private static final class ListWidget extends HudWidget {
		private final WaypointsModule m;
		private final WaypointStore store;
		private List<Waypoint> shown = List.of();

		ListWidget(WaypointsModule module, HudAnchor anchor, WaypointStore store) {
			super("world.waypoints.list", "Waypoints", module, anchor);
			this.m = module;
			this.store = store;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && game.inWorld;
		}

		private String line(Waypoint w, GameSnapshot game) {
			double d = w.distanceTo(game.x, game.y, game.z);
			return Waypoint.arrow(w.relativeAngle(game.x, game.z, game.yaw)) + " " + w.name() + "  " + String.format(Locale.ROOT, d < 1000 ? "%.0fm" : "%.1fkm", d < 1000 ? d : d / 1000);
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			shown = store.nearest(game.dimension, game.x, game.y, game.z, m.maxShown.get().intValue());

			if (shown.isEmpty()) {
				return game.editingHud ? new int[] {110, 14} : new int[] {0, 0};
			}

			int w = 0;

			for (Waypoint wp : shown) {
				w = Math.max(w, canvas.textWidth(line(wp, game)));
			}

			return new int[] {w + 12, shown.size() * (canvas.lineHeight() + 2) + 6};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.7f));

			if (shown.isEmpty()) {
				canvas.text("No waypoints here", x + 6, y + 3, PhantomTheme.textMuted(), false);
				return;
			}

			for (int i = 0; i < shown.size(); i++) {
				Waypoint w = shown.get(i);
				int ty = y + 4 + i * (canvas.lineHeight() + 2);
				canvas.fill(x + 3, ty + 2, x + 6, ty + 5, w.color());
				canvas.text(line(w, game), x + 9, ty, PhantomTheme.text(), false);
			}
		}
	}
}
