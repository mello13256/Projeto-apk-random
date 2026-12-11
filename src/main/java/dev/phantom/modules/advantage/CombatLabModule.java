package dev.phantom.modules.advantage;

import java.util.Locale;

import dev.phantom.core.combat.CombatStats;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;

/** Practice statistics for your own fighting. Read-only: it never attacks, aims or clicks for you. */
public final class CombatLabModule extends Module {
	public static final String ID = "advantage.combat_lab";

	public final BooleanSetting detailed = addSetting(new BooleanSetting("detailed", "Detailed", "Also show accuracy, average/max reach, best combo and totals.", false));
	private final HudAnchor anchor = hudAnchor("stats", 0.5, 0.78);
	private final CombatStats stats = new CombatStats();
	private final java.util.function.LongSupplier clock;

	public CombatLabModule() {
		this(System::currentTimeMillis);
	}

	public CombatLabModule(java.util.function.LongSupplier clock) {
		super(ModuleDescriptor.builder(ID, "Combat Lab", ModuleCategory.ADVANTAGE)
				.description("Your own combat statistics for practice: clicks per second, combo, reach of each hit, accuracy, damage per second. Purely informational, never acts for you, so it needs no authorization.")
				.build());
		this.clock = clock;
	}

	public CombatStats stats() {
		return stats;
	}

	@Override
	protected void onInitialize() {
		context().services().require(HudManager.class).register(new StatsWidget(this, anchor));
	}

	String[] lines() {
		long now = clock.getAsLong();
		String reach = Double.isNaN(stats.lastReach()) ? "–" : String.format(Locale.ROOT, "%.2fm", stats.lastReach());
		String first = String.format(Locale.ROOT, "CPS %d  ·  Combo %d  ·  Reach %s  ·  DPS %.1f", stats.cps(now), stats.combo(), reach, stats.dps(now));

		if (!detailed.get()) {
			return new String[] {first};
		}

		String acc = Double.isNaN(stats.accuracy()) ? "–" : String.format(Locale.ROOT, "%.0f%%", stats.accuracy() * 100);
		String avg = Double.isNaN(stats.averageReach()) ? "–" : String.format(Locale.ROOT, "%.2f", stats.averageReach());
		return new String[] {first,
				String.format(Locale.ROOT, "Accuracy %s  ·  Reach avg %s / max %.2f  ·  Best combo %d", acc, avg, stats.maxReach(), stats.bestCombo()),
				String.format(Locale.ROOT, "Hits %d  ·  Dealt %.1f  ·  Taken %.1f", stats.hits(), stats.damageDealt(), stats.damageTaken())};
	}

	private static final class StatsWidget extends HudWidget {
		private final CombatLabModule m;

		StatsWidget(CombatLabModule module, HudAnchor anchor) {
			super("advantage.combat_lab.stats", "Combat Lab", module, anchor);
			this.m = module;
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			String[] lines = m.lines();
			int w = 0;

			for (String l : lines) {
				w = Math.max(w, canvas.textWidth(l));
			}

			return new int[] {w + 12, lines.length * (canvas.lineHeight() + 2) + 6};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.7f));
			String[] lines = m.lines();

			for (int i = 0; i < lines.length; i++) {
				canvas.text(lines[i], x + 6, y + 4 + i * (canvas.lineHeight() + 2), i == 0 ? PhantomTheme.text() : PhantomTheme.textMuted(), false);
			}
		}
	}
}
