package dev.phantom.modules.camera;

import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;

/**
 * Zoom (hold the Zoom key, default C) with smooth transitions, plus palette commands for cinematic camera
 * and perspective. Changes only the local view: field of view is divided, nothing about the world is revealed.
 */
public final class CameraStudioModule extends Module {
	public static final String ID = "camera.studio";

	public final NumberSetting factor = addSetting(new NumberSetting("factor", "Zoom factor", "How much the Zoom key magnifies.", 4, 1.5, 12, 0.5));
	public final NumberSetting speed = addSetting(new NumberSetting("speed", "Transition speed", "How fast zoom eases in and out (1 = instant).", 0.35, 0.05, 1, 0.05));
	public final BooleanSetting cinematic = addSetting(new BooleanSetting("cinematic", "Smooth mouse while zoomed", "Use the cinematic camera while zoomed, so aiming at distant things is steadier.", true));

	private double current = 1;
	private boolean zooming;

	public CameraStudioModule() {
		super(ModuleDescriptor.builder(ID, "Camera Studio", ModuleCategory.CAMERA)
				.description("Hold the Zoom key (default C) to zoom smoothly. Palette commands: toggle cinematic camera, cycle perspective.")
				.enabledByDefault(true)
				.build());
	}

	public void setZooming(boolean value) {
		zooming = value;
	}

	public boolean zooming() {
		return zooming;
	}

	/** Advances the zoom animation one client tick and returns the current magnification (≥ 1). */
	public double tick() {
		double target = zooming ? factor.get() : 1;
		double s = speed.get();
		current += (target - current) * s;

		if (Math.abs(current - target) < 0.01) {
			current = target;
		}

		return current;
	}

	public double magnification() {
		return current;
	}
}
