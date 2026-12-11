package dev.phantom.client.world;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.building.Selection;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.world.Waypoint;
import dev.phantom.modules.building.BuildingSuiteModule;
import dev.phantom.modules.performance.ChunkDiagnosticsModule;
import dev.phantom.modules.world.WaypointsModule;

/**
 * Everything PHANTOM draws inside the 3D world, submitted as vanilla gizmos right before the level
 * renderer collects them (Fabric {@code LevelRenderEvents.BEFORE_GIZMOS}).
 */
public final class WorldOverlay {
	/** Waypoint labels further than this are drawn at this distance along the line of sight so they stay visible. */
	private static final double LABEL_RANGE = 48;

	private WorldOverlay() {
	}

	public static void register(PhantomCore core, WaypointsModule waypoints, BuildingSuiteModule building, ChunkDiagnosticsModule chunks, dev.phantom.modules.replay.PathRecorderModule path) {
		LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
			Minecraft mc = Minecraft.getInstance();

			if (mc.player == null || mc.level == null) {
				return;
			}

			// Open the level renderer's per-frame collector explicitly: gizmos created without an active collector
			// are dropped, and this event is not guaranteed to run inside one.
			try (Gizmos.TemporaryCollection collection = mc.levelRenderer.collectPerFrameRenderThreadGizmos()) {
				if (waypoints.isEnabled() && waypoints.inWorld.get()) {
					drawWaypoints(core, mc);
				}

				if (building.isEnabled() && building.outline.get()) {
					drawSelection(building);
				}

				if (chunks.isEnabled() && chunks.borders.get()) {
					drawChunkBorders(mc);
				}

				if (path.isEnabled() && path.trail.get()) {
					drawTrail(mc, path);
				}
			} catch (RuntimeException e) {
				core.logger().error("PHANTOM world overlay failed; in-world drawing disabled until restart", e);
				waypoints.inWorld.set(false);
				building.outline.set(false);
				chunks.borders.set(false);
				path.trail.set(false);
			}
		});
	}

	private static void drawWaypoints(PhantomCore core, Minecraft mc) {
		Vec3 eye = mc.player.getEyePosition();
		String dimension = mc.level.dimension().identifier().toString();

		for (Waypoint w : core.waypoints().all()) {
			if (!w.visible() || !w.dimension().equals(dimension)) {
				continue;
			}

			Vec3 target = new Vec3(w.x() + 0.5, w.y() + 1.2, w.z() + 0.5);
			double distance = target.distanceTo(eye);
			Vec3 at = distance > LABEL_RANGE ? eye.add(target.subtract(eye).normalize().scale(LABEL_RANGE)) : target;
			int color = 0xFF000000 | w.color();
			String label = w.name() + String.format(Locale.ROOT, distance < 1000 ? "  %.0fm" : "  %.1fkm", distance < 1000 ? distance : distance / 1000);
			// Billboard text has a fixed size in the world; grow it with distance so it stays readable.
			float scale = TextGizmo.Style.DEFAULT_SCALE * (float) Math.max(1, Math.min(distance, LABEL_RANGE) / 8);
			Gizmos.billboardText(label, at, TextGizmo.Style.forColorAndCentered(color).withScale(scale)).setAlwaysOnTop();

			if (distance <= LABEL_RANGE) {
				Gizmos.cuboid(new BlockPos(w.x(), w.y(), w.z()), GizmoStyle.stroke(color, 2f));
			}
		}
	}

	private static void drawSelection(BuildingSuiteModule building) {
		Selection s = building.selection();

		if (s == null) {
			return;
		}

		int accent = PhantomTheme.accent();
		AABB box = new AABB(s.minX(), s.minY(), s.minZ(), s.maxX() + 1, s.maxY() + 1, s.maxZ() + 1);
		Gizmos.cuboid(box, GizmoStyle.strokeAndFill(accent, 2.5f, Colors.withAlpha(accent, 0.08f)));

		for (int i = 1; i <= 2; i++) {
			int[] c = building.corner(i);

			if (c != null) {
				Gizmos.cuboid(new BlockPos(c[0], c[1], c[2]), GizmoStyle.stroke(i == 1 ? 0xFF55D6E8 : 0xFFE879F9, 3f));
			}
		}

		if (building.labels.get()) {
			TextGizmo.Style style = TextGizmo.Style.whiteAndCentered();
			Gizmos.billboardText(Integer.toString(s.sizeX()), new Vec3((box.minX + box.maxX) / 2, box.maxY + 0.3, box.minZ), style);
			Gizmos.billboardText(Integer.toString(s.sizeZ()), new Vec3(box.minX, box.maxY + 0.3, (box.minZ + box.maxZ) / 2), style);
			Gizmos.billboardText(Integer.toString(s.sizeY()), new Vec3(box.minX, (box.minY + box.maxY) / 2, box.minZ), style);
		}
	}

	private static void drawTrail(Minecraft mc, dev.phantom.modules.replay.PathRecorderModule path) {
		dev.phantom.core.replay.PathRecording shown = path.recorder().shown();

		if (shown == null) {
			return;
		}

		java.util.List<dev.phantom.core.replay.PathRecording.Point> points = shown.points();
		String dimension = mc.level.dimension().identifier().toString();
		int from = Math.max(1, points.size() - path.trailLength.get().intValue());

		for (int i = from; i < points.size(); i++) {
			var a = points.get(i - 1);
			var b = points.get(i);

			if (a.dimension().equals(dimension) && b.dimension().equals(dimension)) {
				Gizmos.line(new Vec3(a.x(), a.y() + 0.1, a.z()), new Vec3(b.x(), b.y() + 0.1, b.z()), 0xFFFF5A6E, 2f);
			}
		}
	}

	private static void drawChunkBorders(Minecraft mc) {
		int cx = Math.floorDiv(mc.player.getBlockX(), 16) * 16;
		int cz = Math.floorDiv(mc.player.getBlockZ(), 16) * 16;
		double y = mc.player.getY();
		double low = Math.max(mc.level.getMinY(), y - 48);
		double high = y + 48;
		int color = 0xFFF2C14E;

		for (int[] corner : new int[][] {{0, 0}, {16, 0}, {0, 16}, {16, 16}}) {
			Gizmos.line(new Vec3(cx + corner[0], low, cz + corner[1]), new Vec3(cx + corner[0], high, cz + corner[1]), color, 2f);
		}

		for (int dy = -2; dy <= 2; dy++) {
			double ly = Math.floor(y) + dy * 4;
			Gizmos.line(new Vec3(cx, ly, cz), new Vec3(cx + 16, ly, cz), Colors.withAlpha(color, 0.5f), 1f);
			Gizmos.line(new Vec3(cx, ly, cz + 16), new Vec3(cx + 16, ly, cz + 16), Colors.withAlpha(color, 0.5f), 1f);
			Gizmos.line(new Vec3(cx, ly, cz), new Vec3(cx, ly, cz + 16), Colors.withAlpha(color, 0.5f), 1f);
			Gizmos.line(new Vec3(cx + 16, ly, cz), new Vec3(cx + 16, ly, cz + 16), Colors.withAlpha(color, 0.5f), 1f);
		}
	}
}
