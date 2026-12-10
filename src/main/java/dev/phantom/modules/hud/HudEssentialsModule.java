package dev.phantom.modules.hud;

import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.EnumSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.util.FrameCounter;

/**
 * FPS, frame time, coordinates and facing. Pure state + settings; drawing lives in the client
 * layer ({@code HudEssentialsRenderer}), which reads this module.
 */
public final class HudEssentialsModule extends Module {
	public static final String ID = "hud.essentials";

	public enum Corner {
		TOP_LEFT("Top left"),
		TOP_RIGHT("Top right"),
		BOTTOM_LEFT("Bottom left"),
		BOTTOM_RIGHT("Bottom right");

		private final String label;

		Corner(String label) {
			this.label = label;
		}

		public String label() {
			return label;
		}

		public boolean right() {
			return this == TOP_RIGHT || this == BOTTOM_RIGHT;
		}

		public boolean bottom() {
			return this == BOTTOM_LEFT || this == BOTTOM_RIGHT;
		}
	}

	public final BooleanSetting showFps = addSetting(new BooleanSetting("show_fps", "FPS", "Frames per second and frame time.", true));
	public final BooleanSetting showCoordinates = addSetting(new BooleanSetting("show_coordinates", "Coordinates", "Block position (X, Y, Z).", true));
	public final BooleanSetting showDirection = addSetting(new BooleanSetting("show_direction", "Direction", "Compass direction and axis you are facing.", true));
	public final EnumSetting<Corner> corner = addSetting(new EnumSetting<>("corner", "Position", "Screen corner for the panel.", Corner.TOP_LEFT, Corner::label));
	public final NumberSetting backgroundOpacity = addSetting(new NumberSetting("background_opacity", "Background opacity", "Opacity of the panel background in percent.", 70, 0, 100, 10));

	private final FrameCounter frames = new FrameCounter();

	public HudEssentialsModule() {
		super(ModuleDescriptor.builder(ID, "HUD Essentials", ModuleCategory.HUD)
				.description("FPS, frame time, coordinates and direction in a compact panel.")
				.enabledByDefault(true)
				.build());
	}

	public FrameCounter frames() {
		return frames;
	}

	@Override
	protected void onEnable() {
		frames.reset();
	}
}
