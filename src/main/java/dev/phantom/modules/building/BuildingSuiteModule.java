package dev.phantom.modules.building;

import java.util.List;

import dev.phantom.core.building.BlockTally;
import dev.phantom.core.building.Selection;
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

/**
 * Selection, measurement and material counting for builders. Corners are set with the command palette
 * ("Set corner 1/2" on the block you look at). Purely client-side and read-only: it never places or breaks blocks.
 */
public final class BuildingSuiteModule extends Module {
	public static final String ID = "building.suite";
	public static final int MAX_COUNT_VOLUME = 262_144;

	public final BooleanSetting outline = addSetting(new BooleanSetting("outline", "Show selection in world", "Draw the selection box and its corners in the world.", true));
	public final BooleanSetting labels = addSetting(new BooleanSetting("labels", "Size labels", "Show the size of each edge next to the selection.", true));
	public final NumberSetting materials = addSetting(new NumberSetting("materials", "Materials listed", "How many block types the HUD lists after counting.", 5, 1, 12, 1));
	private final HudAnchor anchor = hudAnchor("info", 0.005, 0.6);

	private int[] corner1;
	private int[] corner2;
	private List<BlockTally.Entry> lastCount = List.of();
	private long lastCountTotal;

	public BuildingSuiteModule() {
		super(ModuleDescriptor.builder(ID, "Building Suite", ModuleCategory.BUILDING)
				.description("Select a region with two corners, see its size, volume and diagonal in the world, and count the blocks inside (material list in stacks). Use the command palette: \"Set corner\", \"Count blocks\".")
				.build());
	}

	@Override
	protected void onInitialize() {
		context().services().require(HudManager.class).register(new InfoWidget(this, anchor));
	}

	public void setCorner(int index, int x, int y, int z) {
		if (index == 1) {
			corner1 = new int[] {x, y, z};
		} else {
			corner2 = new int[] {x, y, z};
		}

		lastCount = List.of();
	}

	public void clear() {
		corner1 = null;
		corner2 = null;
		lastCount = List.of();
	}

	public int[] corner(int index) {
		return index == 1 ? corner1 : corner2;
	}

	/** The full selection, or a 1-block selection when only one corner is set, or null. */
	public Selection selection() {
		int[] a = corner1 != null ? corner1 : corner2;
		int[] b = corner2 != null ? corner2 : corner1;
		return a == null ? null : new Selection(a[0], a[1], a[2], b[0], b[1], b[2]);
	}

	public void setCount(BlockTally tally) {
		lastCount = tally.sorted();
		lastCountTotal = tally.total();
	}

	public List<BlockTally.Entry> lastCount() {
		return lastCount;
	}

	private static final class InfoWidget extends HudWidget {
		private final BuildingSuiteModule m;

		InfoWidget(BuildingSuiteModule module, HudAnchor anchor) {
			super("building.suite.info", "Selection", module, anchor);
			this.m = module;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && (m.selection() != null || game.editingHud);
		}

		private String[] lines() {
			Selection s = m.selection();

			if (s == null) {
				return new String[] {"Selection: none"};
			}

			int shown = Math.min(m.lastCount.size(), m.materials.get().intValue());
			String[] out = new String[1 + (shown > 0 ? shown + 1 : 0)];
			out[0] = s.describe();

			if (shown > 0) {
				out[1] = "Blocks: " + String.format(java.util.Locale.ROOT, "%,d", m.lastCountTotal);

				for (int i = 0; i < shown; i++) {
					BlockTally.Entry e = m.lastCount.get(i);
					out[2 + i] = "  " + e.block().replace("minecraft:", "") + "  " + BlockTally.stacks(e.count());
				}
			}

			return out;
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			int w = 0;
			String[] lines = lines();

			for (String l : lines) {
				w = Math.max(w, canvas.textWidth(l));
			}

			return new int[] {w + 12, lines.length * (canvas.lineHeight() + 2) + 6};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.7f));
			canvas.fill(x, y + 3, x + 2, y + height - 3, PhantomTheme.categoryColor(ModuleCategory.BUILDING.name()));
			String[] lines = lines();

			for (int i = 0; i < lines.length; i++) {
				canvas.text(lines[i], x + 6, y + 4 + i * (canvas.lineHeight() + 2), i == 0 ? PhantomTheme.text() : PhantomTheme.textMuted(), false);
			}
		}
	}
}
