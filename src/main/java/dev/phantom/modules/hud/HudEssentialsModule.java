package dev.phantom.modules.hud;

import java.util.Locale;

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
import dev.phantom.core.util.Direction8;

/** Compact info panel: FPS, frame time, ping, coordinates, direction, biome, memory. */
public final class HudEssentialsModule extends Module {
	public static final String ID = "hud.essentials";

	public final BooleanSetting showFps = addSetting(new BooleanSetting("show_fps", "FPS", "Frames per second and average frame time.", true));
	public final BooleanSetting showPing = addSetting(new BooleanSetting("show_ping", "Ping", "Latency reported by the server (multiplayer only).", true));
	public final BooleanSetting showCoordinates = addSetting(new BooleanSetting("show_coordinates", "Coordinates", "Block position (X, Y, Z).", true));
	public final BooleanSetting showDirection = addSetting(new BooleanSetting("show_direction", "Direction", "Compass direction and axis you are facing.", true));
	public final BooleanSetting showBiome = addSetting(new BooleanSetting("show_biome", "Biome", "Biome at your position.", false));
	public final BooleanSetting showMemory = addSetting(new BooleanSetting("show_memory", "Memory", "Java heap in use / maximum.", false));
	public final NumberSetting backgroundOpacity = addSetting(new NumberSetting("background_opacity", "Background opacity", "Opacity of the panel background in percent.", 70, 0, 100, 10));
	private final HudAnchor anchor = hudAnchor("panel", 0.005, 0.01);
	private final Panel panel = new Panel(this, anchor);

	public HudEssentialsModule() {
		super(ModuleDescriptor.builder(ID, "HUD Essentials", ModuleCategory.HUD)
				.description("FPS, ping, coordinates, direction, biome and memory in a compact panel.")
				.enabledByDefault(true)
				.build());
	}

	@Override
	protected void onInitialize() {
		context().services().require(HudManager.class).register(panel);
	}

	/** Stateless renderer over the shared snapshot; lines are rebuilt each frame but are tiny. */
	private static final class Panel extends HudWidget {
		private static final int PAD = 4;
		private static final int MAX = 6;
		private final HudEssentialsModule m;
		private final String[] labels = new String[MAX];
		private final String[] values = new String[MAX];
		private int count;
		private int labelW;

		Panel(HudEssentialsModule module, HudAnchor anchor) {
			super("hud.essentials.panel", "Essentials panel", module, anchor);
			this.m = module;
		}

		private void line(String label, String value) {
			labels[count] = label;
			values[count] = value;
			count++;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && game.inWorld;
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			count = 0;

			if (m.showFps.get()) {
				line("FPS", game.fps + String.format(Locale.ROOT, "  %.1f ms", game.frameMillis));
			}

			if (m.showPing.get() && game.pingMillis >= 0) {
				line("PING", game.pingMillis + " ms");
			}

			if (m.showCoordinates.get()) {
				line("XYZ", game.blockX + "  " + game.blockY + "  " + game.blockZ);
			}

			if (m.showDirection.get()) {
				Direction8 dir = Direction8.fromYaw(game.yaw);
				line("DIR", dir.shortName() + "  (" + dir.axes() + ")");
			}

			if (m.showBiome.get() && !game.biome.isEmpty()) {
				line("BIOME", game.biome);
			}

			if (m.showMemory.get()) {
				line("MEM", (game.memoryUsedBytes() >> 20) + " / " + (game.memoryMaxBytes() >> 20) + " MB");
			}

			if (count == 0) {
				return new int[] {0, 0};
			}

			labelW = 0;
			int valueW = 0;

			for (int i = 0; i < count; i++) {
				labelW = Math.max(labelW, canvas.textWidth(labels[i]));
				valueW = Math.max(valueW, canvas.textWidth(values[i]));
			}

			int lineH = canvas.lineHeight() + 2;
			return new int[] {PAD * 2 + 2 + labelW + 6 + valueW, PAD * 2 + count * lineH - 2};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			float opacity = (float) (m.backgroundOpacity.get() / 100.0);

			if (opacity > 0) {
				canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), opacity));
			}

			canvas.fill(x, y + 1, x + 2, y + height - 1, PhantomTheme.accent());
			int lineH = canvas.lineHeight() + 2;

			for (int i = 0; i < count; i++) {
				int ty = y + PAD + i * lineH;
				canvas.text(labels[i], x + 2 + PAD, ty, PhantomTheme.textMuted(), false);
				canvas.text(values[i], x + 2 + PAD + labelW + 6, ty, PhantomTheme.text(), false);
			}
		}
	}
}
