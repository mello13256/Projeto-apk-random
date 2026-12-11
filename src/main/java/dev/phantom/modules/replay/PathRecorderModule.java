package dev.phantom.modules.replay;

import java.util.Locale;

import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.replay.PathRecorder;
import dev.phantom.core.replay.PathRecording;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;

/**
 * Replay Studio, first part: records your route and key events, draws it on the map and in the world,
 * and exports it as JSON. It does not record other entities or the world, so it is not a full replay.
 */
public final class PathRecorderModule extends Module {
	public static final String ID = "replay.path";

	public final BooleanSetting autoStart = addSetting(new BooleanSetting("auto_start", "Record automatically", "Start recording whenever you join a world.", false));
	public final BooleanSetting trail = addSetting(new BooleanSetting("trail", "Trail in the world", "Draw the recent part of the route in the world.", true));
	public final NumberSetting trailLength = addSetting(new NumberSetting("trail_length", "Trail length (points)", "How many of the latest points the in-world trail shows.", 300, 20, 2000, 20));
	private final HudAnchor anchor = hudAnchor("status", 0.5, 0.01);
	private final PathRecorder recorder;

	public PathRecorderModule(PathRecorder recorder) {
		super(ModuleDescriptor.builder(ID, "Path Recorder", ModuleCategory.REPLAY)
				.description("Records the route you walk, fly or sail plus dimension changes and deaths; shows it on PHANTOM > World > Map and as a trail in the world; exports JSON to config/phantom/replays. Palette: \"Start recording\" / \"Stop recording\".")
				.enabledByDefault(true)
				.build());
		this.recorder = recorder;
	}

	public PathRecorder recorder() {
		return recorder;
	}

	@Override
	protected void onInitialize() {
		context().services().require(HudManager.class).register(new StatusWidget(this, anchor));
	}

	private static final class StatusWidget extends HudWidget {
		private final PathRecorderModule m;

		StatusWidget(PathRecorderModule module, HudAnchor anchor) {
			super("replay.path.status", "Recording indicator", module, anchor);
			this.m = module;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && (m.recorder.recording() || game.editingHud);
		}

		private String text() {
			PathRecording r = m.recorder.current();
			return r == null ? "● REC" : String.format(Locale.ROOT, "● REC  %d pts  ·  %.0f m", r.size(), r.distance());
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			return new int[] {canvas.textWidth(text()) + 12, canvas.lineHeight() + 8};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.75f));
			canvas.text(text(), x + 6, y + 4, 0xFFFF5A6E, false);
		}
	}
}
