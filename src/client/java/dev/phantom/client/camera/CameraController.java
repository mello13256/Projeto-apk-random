package dev.phantom.client.camera;

import java.util.List;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import dev.phantom.client.PhantomHooks;
import dev.phantom.core.PhantomCore;
import dev.phantom.core.command.Command;
import dev.phantom.modules.camera.CameraStudioModule;

/** Drives Camera Studio: zoom key, scroll-to-adjust while zoomed, cinematic and perspective commands. */
public final class CameraController {
	private final CameraStudioModule module;
	private final KeyMapping zoomKey;
	private Boolean savedSmooth;

	public CameraController(PhantomCore core, CameraStudioModule module, KeyMapping zoomKey) {
		this.module = module;
		this.zoomKey = zoomKey;
		PhantomHooks.onScroll(amount -> {
			if (!module.zooming() || amount == 0) {
				return false;
			}

			module.factor.set(module.factor.get() * (amount > 0 ? 1.25 : 0.8));
			return true;
		});

		core.commands().register(new Command("camera.cinematic", "Toggle cinematic camera", "Camera", List.of("smooth", "film"), () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.options.smoothCamera = !mc.options.smoothCamera;
			savedSmooth = null;
			core.notifications().info("Cinematic camera", mc.options.smoothCamera ? "On" : "Off");
		}, () -> Minecraft.getInstance().level != null));
		core.commands().register(new Command("camera.perspective", "Cycle perspective", "Camera", List.of("third person", "f5", "view"), () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.options.setCameraType(mc.options.getCameraType().cycle());
		}, () -> Minecraft.getInstance().level != null));
	}

	public void tick(Minecraft mc) {
		module.setZooming(module.isEnabled() && zoomKey.isDown() && mc.gui.screen() == null && mc.player != null);
		PhantomHooks.setZoom(module.tick());

		boolean wantSmooth = module.zooming() && module.cinematic.get();

		if (wantSmooth && savedSmooth == null) {
			savedSmooth = mc.options.smoothCamera;
			mc.options.smoothCamera = true;
		} else if (!wantSmooth && savedSmooth != null) {
			mc.options.smoothCamera = savedSmooth;
			savedSmooth = null;
		}
	}
}
