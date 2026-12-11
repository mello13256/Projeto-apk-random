package dev.phantom.modules.world;

import java.util.Locale;

import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.map.MapRaster;
import dev.phantom.core.map.WorldMap;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Shapes;
import dev.phantom.core.world.Waypoint;
import dev.phantom.core.world.WaypointStore;

/** HUD minimap drawn from terrain the client has loaded (see {@link WorldMap}). */
public final class MinimapModule extends Module {
	public static final String ID = "world.minimap";

	public final NumberSetting size = addSetting(new NumberSetting("size", "Size", "Minimap size in GUI pixels.", 96, 56, 200, 4));
	public final NumberSetting zoom = addSetting(new NumberSetting("zoom", "Blocks per pixel", "How many blocks each minimap pixel covers. Lower = closer.", 1, 0.5, 4, 0.5));
	public final BooleanSetting round = addSetting(new BooleanSetting("round", "Round", "Circular minimap instead of square.", true));
	public final BooleanSetting rotate = addSetting(new BooleanSetting("rotate", "Rotate with player", "Keep your facing direction pointing up. Off: north is up.", false));
	public final BooleanSetting waypoints = addSetting(new BooleanSetting("waypoints", "Show waypoints", "Draw waypoints of this dimension, pinned to the edge when far.", true));
	public final BooleanSetting coords = addSetting(new BooleanSetting("coords", "Show coordinates", "Coordinates below the map.", true));
	private final HudAnchor anchor = hudAnchor("map", 0.995, 0.01);

	public MinimapModule() {
		super(ModuleDescriptor.builder(ID, "Minimap", ModuleCategory.WORLD)
				.description("Top-down map of the terrain around you, built only from chunks your client has loaded. Explored areas are saved per world and shown in PHANTOM > World > Map.")
				.enabledByDefault(true)
				.build());
	}

	@Override
	protected void onInitialize() {
		WorldMap map = context().services().require(WorldMap.class);
		WaypointStore store = context().services().require(WaypointStore.class);
		context().services().require(HudManager.class).register(new MapWidget(this, anchor, map, store));
	}

	private static final class MapWidget extends HudWidget {
		private final MinimapModule m;
		private final WorldMap map;
		private final WaypointStore store;
		private final MapRaster raster = new MapRaster();

		MapWidget(MinimapModule module, HudAnchor anchor, WorldMap map, WaypointStore store) {
			super("world.minimap.map", "Minimap", module, anchor);
			this.m = module;
			this.map = map;
			this.store = store;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && (game.inWorld || game.editingHud);
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			int s = m.size.get().intValue();
			return new int[] {s, s + (m.coords.get() ? canvas.lineHeight() + 4 : 0)};
		}

		@Override
		public void render(Canvas c, GameSnapshot game, int x, int y, int width, int height) {
			int s = m.size.get().intValue();
			boolean round = m.round.get();
			double half = s / 2.0;
			double cx = x + half;
			double cy = y + half;

			if (round) {
				Shapes.circle(c, cx, cy, half + 1.5, PhantomTheme.cardBorder());
				Shapes.circle(c, cx, cy, half, Colors.withAlpha(PhantomTheme.background(), 0.85f));
			} else {
				Shapes.roundRect(c, x - 1, y - 1, s + 2, s + 2, 4, PhantomTheme.cardBorder());
				Shapes.roundRect(c, x, y, s, s, 3, Colors.withAlpha(PhantomTheme.background(), 0.85f));
			}

			double rotation = m.rotate.get() ? game.yaw + 180 : 0;
			double bpc = m.zoom.get();
			// Two image pixels per GUI pixel: sharper map, still a single textured quad.
			raster.update(map, new MapRaster.View(game.dimension, Math.floor(game.x) + 0.5, Math.floor(game.z) + 0.5, bpc / 2, s * 2, s * 2, 1, Math.round(rotation), round));
			raster.draw(c, "minimap", x, y, s, s);

			if (m.waypoints.get()) {
				for (Waypoint w : store.all()) {
					if (!w.visible() || !w.dimension().equals(game.dimension)) {
						continue;
					}

					double[] p = project(w.x() + 0.5 - game.x, w.z() + 0.5 - game.z, rotation, bpc);
					double px = p[0];
					double py = p[1];
					double limit = half - 3;
					double len = round ? Math.hypot(px, py) : Math.max(Math.abs(px), Math.abs(py));

					if (len > limit) {
						px *= limit / len;
						py *= limit / len;
					}

					Shapes.circle(c, cx + px, cy + py, 2.6, 0xFF000000);
					Shapes.circle(c, cx + px, cy + py, 2, w.color() | 0xFF000000);
				}
			}

			// Player marker: an arrow pointing where the player looks (straight up when the map rotates).
			double heading = Math.toRadians(m.rotate.get() ? 180 : game.yaw);
			double fx = -Math.sin(heading);
			double fy = Math.cos(heading);
			double tipX = cx + fx * 5;
			double tipY = cy + fy * 5;
			double backX = cx - fx * 3;
			double backY = cy - fy * 3;
			Shapes.line(c, backX - fy * 3.5, backY + fx * 3.5, tipX, tipY, 1.6, 0xFFFFFFFF);
			Shapes.line(c, backX + fy * 3.5, backY - fx * 3.5, tipX, tipY, 1.6, 0xFFFFFFFF);
			Shapes.circle(c, cx, cy, 1.4, PhantomTheme.accent());

			String north = "N";
			double[] n = project(0, -1, rotation, 1);
			double nl = Math.hypot(n[0], n[1]);
			c.text(north, (int) Math.round(cx + n[0] / nl * (half - 6)) - c.textWidth(north) / 2, (int) Math.round(cy + n[1] / nl * (half - 6)) - c.lineHeight() / 2, PhantomTheme.text(), true);

			if (m.coords.get()) {
				String text = String.format(Locale.ROOT, "%d, %d, %d", game.blockX, game.blockY, game.blockZ);
				c.text(text, (int) Math.round(cx) - c.textWidth(text) / 2, y + s + 3, PhantomTheme.text(), true);
			}
		}

		/** World offset → minimap offset in GUI pixels for the given rotation. */
		private static double[] project(double dx, double dz, double rotationDeg, double blocksPerCell) {
			double rad = Math.toRadians(-rotationDeg);
			double ox = (dx * Math.cos(rad) - dz * Math.sin(rad)) / blocksPerCell;
			double oy = (dx * Math.sin(rad) + dz * Math.cos(rad)) / blocksPerCell;
			return new double[] {ox, oy};
		}
	}
}
