package dev.phantom.modules.performance;

import java.util.List;
import java.util.Locale;

import dev.phantom.core.diagnostics.ChunkStat;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.world.Waypoint;

/**
 * Shows which loaded chunks around you carry the most entities and block entities, plus the chunk border
 * you stand in. Uses only what the client already has.
 */
public final class ChunkDiagnosticsModule extends Module {
	public static final String ID = "performance.chunks";

	public final BooleanSetting borders = addSetting(new BooleanSetting("borders", "Chunk borders", "Draw the edges of the chunk you are standing in.", true));
	public final NumberSetting radius = addSetting(new NumberSetting("radius", "Scan radius (chunks)", "How far around you chunks are inspected.", 4, 1, 8, 1));
	public final NumberSetting listed = addSetting(new NumberSetting("listed", "Chunks listed", "How many of the heaviest chunks the HUD shows.", 3, 1, 8, 1));
	private final HudAnchor anchor = hudAnchor("list", 0.005, 0.35);

	private volatile List<ChunkStat> heaviest = List.of();
	private volatile int loadedChunks;
	private volatile int scanned;

	public ChunkDiagnosticsModule() {
		super(ModuleDescriptor.builder(ID, "Chunk Diagnostics", ModuleCategory.PERFORMANCE)
				.description("Finds the heaviest loaded chunks near you (entities and block entities such as hoppers, chests and furnaces) and draws chunk borders. Helps track down farm lag.")
				.build());
	}

	@Override
	protected void onInitialize() {
		context().services().require(HudManager.class).register(new ListWidget(this, anchor));
	}

	/** Called by the client roughly once a second with the inspected chunks sorted heaviest first. */
	public void update(List<ChunkStat> sorted, int loaded, int scannedCount) {
		heaviest = List.copyOf(sorted.subList(0, Math.min(sorted.size(), 8)));
		loadedChunks = loaded;
		scanned = scannedCount;
	}

	public List<ChunkStat> heaviest() {
		return heaviest;
	}

	private static final class ListWidget extends HudWidget {
		private final ChunkDiagnosticsModule m;

		ListWidget(ChunkDiagnosticsModule module, HudAnchor anchor) {
			super("performance.chunks.list", "Chunk Diagnostics", module, anchor);
			this.m = module;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && (game.inWorld || game.editingHud);
		}

		private String[] lines(GameSnapshot game) {
			List<ChunkStat> list = m.heaviest;
			int shown = Math.min(list.size(), m.listed.get().intValue());
			String[] out = new String[1 + shown];
			out[0] = String.format(Locale.ROOT, "Chunks: %d loaded · %d scanned · in %d, %d", m.loadedChunks, m.scanned, Math.floorDiv(game.blockX, 16), Math.floorDiv(game.blockZ, 16));

			for (int i = 0; i < shown; i++) {
				ChunkStat s = list.get(i);
				double cx = s.chunkX() * 16 + 8;
				double cz = s.chunkZ() * 16 + 8;
				double angle = Math.toDegrees(Math.atan2(-(cx - game.x), cz - game.z)) - game.yaw;
				out[1 + i] = String.format(Locale.ROOT, "%s %d, %d  ·  %d ent  ·  %d tiles  ·  %.0fm", Waypoint.arrow(angle), s.chunkX(), s.chunkZ(), s.entities(), s.blockEntities(), Math.hypot(cx - game.x, cz - game.z));
			}

			return out;
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			String[] lines = lines(game);
			int w = 0;

			for (String l : lines) {
				w = Math.max(w, canvas.textWidth(l));
			}

			return new int[] {w + 12, lines.length * (canvas.lineHeight() + 2) + 6};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.7f));
			String[] lines = lines(game);

			for (int i = 0; i < lines.length; i++) {
				canvas.text(lines[i], x + 6, y + 4 + i * (canvas.lineHeight() + 2), i == 0 ? PhantomTheme.text() : PhantomTheme.textMuted(), false);
			}
		}
	}
}
